package io.github.parvgotnerfed_dev.keepsake.foss;

import android.Manifest;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.core.view.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends ComponentActivity {
    static final String HOST="appassets.androidplatform.net";
    static final int PICK=40,MIC=41,LOCAL=43;
    static final ExecutorService io=Executors.newSingleThreadExecutor();
    WebView web;
    Journal journal;
    Media media;
    int pending;
    JSONObject request;
    volatile boolean away,destroyed;
    LauncherIcons icons;
    MediaPlayer ambient;
    String loop="";
    FrameLayout frame;

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){if(gated)moveTaskToBack(true);else goBack();}
        });
        icons=new LauncherIcons(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        frame=new FrameLayout(this);web=new WebView(this);frame.addView(web);setContentView(frame);
        unlockButton=new Button(this);unlockButton.setText("Unlock KeepSake");
        unlockButton.setOnClickListener(v->prompt());
        frame.addView(unlockButton,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        hideJournal();queueWidget(getIntent());
        ViewCompat.setOnApplyWindowInsetsListener(frame,(v,insets)->{
            androidx.core.graphics.Insets b=insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    |WindowInsetsCompat.Type.displayCutout()|WindowInsetsCompat.Type.ime());
            v.setPadding(b.left,b.top,b.right,b.bottom);return WindowInsetsCompat.CONSUMED;
        });
        web.setBackgroundColor(Color.TRANSPARENT);tint("#fff7ef",false);
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);s.setAllowContentAccess(false);s.setAllowFileAccess(false);
        s.setBlockNetworkLoads(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);s.setSaveFormData(false);
        web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                Uri u=r.getUrl();
                try{
                    String p=u.getPath(),mime;InputStream stream;
                    if(!"https".equals(u.getScheme())||!HOST.equals(u.getHost())||p==null||p.contains(".."))throw new IOException();
                    if(p.startsWith("/photo/")){mime="image/jpeg";stream=media.preview(p.substring(7));}
                    else if(p.equals("/wall")){mime="image/jpeg";stream=journal.storage.openWall(new File(journal.folder(),"wall.jpg"));}
                    else{
                        if(!p.matches("/([a-z]+[.](js|css|html)|fonts/[a-z-]+[.]ttf)"))throw new IOException();
                        mime=p.endsWith(".js")?"text/javascript":p.endsWith(".css")?"text/css":p.endsWith(".ttf")?"font/ttf":"text/html";
                        stream=getAssets().open(p.substring(1));
                    }
                    return new WebResourceResponse(mime,mime.startsWith("text")?"UTF-8":null,200,"OK",
                            Collections.singletonMap("Cache-Control","no-store"),stream);
                }catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",404,"Missing",null,new ByteArrayInputStream(new byte[0]));}
            }
        });
        web.addJavascriptInterface(new Bridge(),"Keep");
        io.execute(()->{
            try{
                journal=new Journal(this);media=new Media(this,journal);
                runOnUiThread(()->{if(!gated||!lockEnabled())reveal();});
            }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Unable to open journal storage.",Toast.LENGTH_LONG).show());}
        });
    }
    void tint(String hex,boolean dark){
        frame.setBackgroundColor(Color.parseColor(hex));
        WindowInsetsControllerCompat c=WindowCompat.getInsetsController(getWindow(),frame);
        c.setAppearanceLightStatusBars(!dark);c.setAppearanceLightNavigationBars(!dark);
    }
    void js(String code){runOnUiThread(()->{if(!destroyed)web.evaluateJavascript(code,null);});}
    void goBack(){js("window.goBack && goBack()");}
    void reply(int id,Object data,String err){
        js("window.receive && receive("+id+","+JSONObject.quote(err)+","+JSONObject.wrap(data)+")");
    }
    void fail(int id,Exception e){
        String m=e instanceof IOException?e.getMessage():null;
        reply(id,null,m==null||m.length()>150?"Couldn’t complete this action. Check storage or permissions.":m);
    }
    final class Bridge {
        @JavascriptInterface public void call(int id,String op,String json){
            if(destroyed)return;
            io.execute(()->{
                try{
                    JSONObject a=new JSONObject(json);boolean hidden=a.optBoolean("hidden");
                    Object result=true;
                    if(gated&&!op.equals("lock")&&!op.equals("clear")&&!op.equals("stop")){
                        reply(id,null,"Unlock KeepSake first.");return;
                    }
                    switch(op){
                        case "ready":runOnUiThread(()->{ready=true;sendWidget();});break;
                        case "setLock":
                            runOnUiThread(()->{
                                if(gated||authenticating||away){reply(id,null,"Unlock KeepSake first.");return;}
                                changeLock=id;nextLock=a.optBoolean("enabled");prompt();
                            });return;
                        case "donate":runOnUiThread(()->{
                            try{
                                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/parvgotnerfed-dev/KeepSake-FOSS/blob/main/donation.md")));
                                reply(id,true,"");
                            }catch(Exception e){reply(id,null,"No browser available.");}
                        });return;
                        case "boot": result=journal.clock().put("prefs",journal.prefs()).put("launcher",icons.current()).put("locked",lockEnabled());break;
                        case "icon": result=icons.select(a.getInt("index"));break;
                        case "tasks": result=journal.tasks.change(a);break;
                        case "completion": result=journal.tasks.completion(a.getString("month"));break;
                        case "clock": result=journal.clock();break;
                        case "prefs": journal.set("prefs",a.toString());result=journal.clock();break;
                        case "color": runOnUiThread(()->tint(a.optString("color"),a.optBoolean("dark")));break;
                        case "list": result=journal.list(a);break;
                        case "open": result=journal.open(a.getString("id"),hidden);break;
                        case "mood": result=journal.mood(a);break;
                        case "save":
                            result=journal.save(a.getJSONObject("page"),hidden,a.optBoolean("fromPrivate"),a.optString("pin"));
                            break;
                        case "removePin": journal.removeEmptyPin(a.optString("pin"));break;
                        case "delete": journal.delete(a.getString("id"),hidden);break;
                        case "unlock": journal.unlock(a.getString("pin"));
                            if(away){journal.lock();throw new IOException("Unlock inside the app.");}break;
                        case "lock": media.stop();journal.lock();break;
                        case "clear": journal.grants.clear();media.stop();break;
                        case "view":
                            Intent viewer=media.viewer(a.getString("id"));
                            runOnUiThread(()->{
                                try{startActivity(viewer);reply(id,true,"");}
                                catch(Exception ex){reply(id,null,"No viewer for this file.");}
                            });return;
                        case "peak": result=media.recorder==null?0:media.recorder.getMaxAmplitude();break;
                        case "position": result=media.position(a.getString("id"));break;
                        case "play":
                            String track=a.getString("id");
                            result=media.play(track,()->js("window.tapeDone && tapeDone("+JSONObject.quote(track)+")"));
                            break;
                        case "stop": media.stop();break;
                        case "finish": result=media.finish();break;
                        case "cancelRec": media.cancel();break;
                        case "portable":case "record":case "pick":case "backup":runOnUiThread(()->begin(id,op,a));return;
                        case "audio": audio(a);break;
                        case "exit":runOnUiThread(()->moveTaskToBack(true));break;
                        default:throw new IOException("Unavailable action.");
                    }
                    reply(id,result,"");
                }catch(Exception e){fail(id,e);}
            });
        }
    }
    void audio(JSONObject a)throws Exception {
        String name=a.optString("sound","silent");
        if(!name.matches("silent|rain|fire|forest|box|piano|lofi"))return;
        if(!name.equals(loop)){
            if(ambient!=null){ambient.release();ambient=null;}
            loop="silent";
            if(!name.equals("silent")){
                try(AssetFileDescriptor fd=getAssets().openFd("audio/"+name+".ogg")){
                    ambient=new MediaPlayer();ambient.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
                    boolean music=name.equals("piano")||name.equals("box")||name.equals("lofi");
                    ambient.setLooping(!music);
                    if(music)ambient.setOnCompletionListener(p->{
                        if(!destroyed&&ambient==p)js("window.songEnded && songEnded("+JSONObject.quote(name)+")");
                    });
                    ambient.prepare();loop=name;
                }
            }
        }
        if(ambient!=null){
            float v=(float)Math.min(1,Math.max(0,a.optDouble("vol",.35)));
            ambient.setVolume(v,v);
            if(a.optBoolean("playing")&&!away)ambient.start();else if(ambient.isPlaying())ambient.pause();
        }
    }
    void begin(int id,String op,JSONObject a){
        if(pending!=0){reply(id,null,"Finish the open request first.");return;}
        pending=id;request=a;
        try{
            if(op.equals("record")){
                if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);
                else mic();
            }else if(op.equals("pick")){
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType(a.optString("purpose").equals("file")?"*/*":"image/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true),PICK);
            }else{
                boolean restore=a.optBoolean("restore");
                boolean portable=op.equals("portable");request.put("portable",portable);
                Intent file=new Intent(restore?Intent.ACTION_OPEN_DOCUMENT:Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType(portable?"application/zip":restore?"*/*":"application/octet-stream").putExtra(Intent.EXTRA_LOCAL_ONLY,true);
                if(!restore)file.putExtra(Intent.EXTRA_TITLE,portable?"KeepSake.zip":"KeepSake.kps");
                startActivityForResult(file,LOCAL);
            }
        }catch(Exception e){cancel("This device can’t open that request.");}
    }
    void cancel(String why){
        int id=pending;pending=0;request=null;if(id!=0)reply(id,null,why);
    }
    void mic(){
        int id=pending;pending=0;request=null;
        io.execute(()->{
            try{media.record();reply(id,true,"");}
            catch(Exception e){media.cancel();fail(id,e);}
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] grants){
        super.onRequestPermissionsResult(code,perms,grants);
        if(code==MIC&&pending!=0){
            if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)mic();
            else cancel("Allow microphone access to record a voice note.");
        }
    }
    @Override protected void onActivityResult(int code,int status,Intent data){
        super.onActivityResult(code,status,data);
        if(code==CONFIRM){authResult(status==RESULT_OK,"Authentication cancelled.");return;}
        if(gated){deferred=()->documentResult(code,status,data);return;}
        documentResult(code,status,data);
    }
    void documentResult(int code,int status,Intent data){
        if(code!=PICK && code!=LOCAL)return;
        if(pending==0)return;
        if(status!=RESULT_OK||data==null){cancel("Cancelled");return;}
        try{
            Uri uri=data.getData();
            if(uri==null||!"content".equals(uri.getScheme())){cancel("Choose a document.");return;}
            if(code==LOCAL){transfer(uri);return;}
            int id=pending;String purpose=request.optString("purpose");pending=0;request=null;
            io.execute(()->{try{reply(id,media.pick(uri,purpose),"");}catch(Exception ex){fail(id,ex);}});
        }catch(Exception e){cancel("Couldn’t open the file.");}
    }
    void transfer(Uri uri){
        int id=pending;pending=0;
        boolean portable=request.optBoolean("portable");String pin=request.optString("pin");
        boolean restore=request.optBoolean("restore");char[] pass=request.optString("pass").toCharArray();request=null;
        io.execute(()->{
            File f=null;
            try{
                if(portable){
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Cannot write to this location.");
                        new Archive(journal,media.temp).portable(out,pin);
                    }
                    reply(id,true,"");return;
                }
                if(pass.length<12)throw new IOException("Use 12 or more characters.");
                Archive archive=new Archive(journal,media.temp);f=media.tmp(".kps");
                if(restore){
                    try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(f)){Archive.copy(in,out);}
                    archive.restore(f,pass);
                }else{
                    archive.backup(f,pass);
                    try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){Archive.copy(in,out);}
                }
                reply(id,true,"");
            }catch(Exception e){fail(id,e);}
            finally{Arrays.fill(pass,'\0');if(f!=null)f.delete();}
        });
    }
    static final int CONFIRM=54;
    boolean loaded,ready,authenticating;
    volatile boolean gated=true;
    int changeLock;
    boolean nextLock;
    Button unlockButton;
    String destination;
    Runnable deferred;
    CancellationSignal signal;

    boolean lockEnabled(){return getSharedPreferences("security",0).getBoolean("lock",false);}
    void queueWidget(Intent intent){
        String target=intent.getStringExtra("widget");
        if("journal".equals(target)||"todo".equals(target)||"milestone".equals(target))destination=target;
        intent.removeExtra("widget");
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);queueWidget(intent);sendWidget();
    }
    void sendWidget(){
        if(!ready||gated||away||destination==null)return;
        js("widgetOpen("+JSONObject.quote(destination)+")");destination=null;
    }
    void reveal(){
        if(destroyed||away||journal==null)return;
        gated=false;
        unlockButton.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);web.onResume();
        if(!loaded){loaded=true;web.loadUrl("https://"+HOST+"/index.html");}
        else js("window.wake && wake()");
        if(deferred!=null){Runnable job=deferred;deferred=null;job.run();}
        sendWidget();
    }
    void prompt(){
        if(destroyed||away||authenticating)return;
        android.app.KeyguardManager kg=getSystemService(android.app.KeyguardManager.class);
        authenticating=true;
        if(!kg.isDeviceSecure()){authResult(false,"Set a phone screen lock first.");return;}
        try{
            if(Build.VERSION.SDK_INT>=30)biometric();
            else startActivityForResult(kg.createConfirmDeviceCredentialIntent("Unlock KeepSake","Use your screen lock"),CONFIRM);
        }catch(Exception e){authResult(false,"Device authentication is unavailable.");}
    }
    @androidx.annotation.RequiresApi(30)
    void biometric(){
        signal=new CancellationSignal();
        new android.hardware.biometrics.BiometricPrompt.Builder(this)
            .setTitle(changeLock!=0?"Confirm app lock change":"Unlock KeepSake")
            .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG |
                    android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build().authenticate(signal,getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
                @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r){
                    authResult(true,"");
                }
                @Override public void onAuthenticationError(int error,CharSequence reason){authResult(false,reason.toString());}
            });
    }
    void authResult(boolean ok,String reason){
        if(destroyed||!authenticating)return;
        authenticating=false;signal=null;
        if(changeLock!=0){
            int id=changeLock;changeLock=0;
            if(ok&&!getSharedPreferences("security",0).edit().putBoolean("lock",nextLock).commit()){
                ok=false;reason="Could not save this setting.";
            }
            reply(id,lockEnabled(),ok?"":reason);
        }
        if(ok||!lockEnabled()){
            gated=false;
            if(!away)reveal();
        }else if(gated){
            if(!away)Toast.makeText(this,reason,Toast.LENGTH_SHORT).show();
        }
    }
    void hideJournal(){
        gated=true;web.setVisibility(View.INVISIBLE);unlockButton.setVisibility(View.VISIBLE);
    }
    @Override protected void onStart(){super.onStart();away=false;}
    @Override protected void onResume(){
        super.onResume();
        if(authenticating)return;
        if(gated&&lockEnabled())prompt();else reveal();
    }
    @Override protected void onStop(){
        away=true;boolean relock=pending==0;
        if(lockEnabled())hideJournal();
        js("window.sleepApp && sleepApp("+relock+")");web.onPause();
        io.execute(()->{
            if(ambient!=null&&ambient.isPlaying())ambient.pause();
            if(media!=null){media.stop();media.cancel();}
            if(relock&&journal!=null){journal.backgroundLock();}
        });
        super.onStop();
    }
    @Override protected void onDestroy(){
        destroyed=true;if(signal!=null)signal.cancel();web.removeJavascriptInterface("Keep");web.destroy();
        io.execute(()->{if(ambient!=null)ambient.release();if(journal!=null)journal.close();});
        super.onDestroy();
    }
}
