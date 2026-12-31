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
    static final int PICK=40,MIC=41,LOCAL=43,NOTIFY=44,FOLDER=45;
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
    final DeviceAuth auth=new DeviceAuth(this);
    volatile boolean gated;
    boolean loaded;
    View cover;
    Runnable deferred;
    void hideJournal(){
        gated=true;
        web.setVisibility(View.INVISIBLE);
        if(cover!=null)frame.removeView(cover);
        Skin skin=new Skin(this);
        tint(String.format(Locale.ROOT,"#%06x",skin.bg&0xffffff),skin.dark);
        cover=skin.cover(v->{
            if(!gated||away||auth.active())return;
            auth.prompt("Unlock KeepSake",error->{
                if(error!=null){Toast.makeText(this,error,Toast.LENGTH_SHORT).show();return;}
                // Legacy credential results arrive between onStart and onResume.
                if(!away){gated=false;reveal();}
            });
        });
        frame.addView(cover,new FrameLayout.LayoutParams(-1,-1));
    }
    void reveal(){
        if(gated||destroyed||away||journal==null)return;
        if(cover!=null){frame.removeView(cover);cover=null;}
        web.setVisibility(View.VISIBLE);web.onResume();
        if(!loaded){loaded=true;web.loadUrl("https://"+HOST+"/index.html");}
        else {
            js("window.wake && wake(true)");
        }
        if(deferred!=null){Runnable result=deferred;deferred=null;result.run();}
    }
    void changeLock(int id,boolean enable){
        if(gated||away||auth.active()||pending!=0){reply(id,null,"Try again when the app is open.");return;}
        auth.prompt("Confirm app lock change",error->{
            if(error==null){
                if(!Skin.settings(this).edit().putBoolean("lock",enable).commit())error="Unable to save app lock.";
                Shortcuts.refresh(this);
                if(!away){gated=false;reveal();}
                else if(DeviceAuth.enabled(this))hideJournal();
            }
            reply(id,DeviceAuth.enabled(this),error);
        });
    }


    void donate(int id){
        if(away||gated){reply(id,null,"Unlock KeepSake first.");return;}
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/parvgotnerfed-dev/KeepSake-FOSS/blob/main/donation.md")));
            Welcome.stop(this);
            reply(id,true,null);
        }catch(ActivityNotFoundException e){reply(id,null,"No browser available.");}
    }

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){if(gated)moveTaskToBack(true);else goBack();}
        });
        icons=new LauncherIcons(this);
        DeviceAuth.applyCapture(this,getWindow());
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        frame=new FrameLayout(this);web=new WebView(this);frame.addView(web);setContentView(frame);
        ViewCompat.setOnApplyWindowInsetsListener(frame,(v,insets)->{
            androidx.core.graphics.Insets b=insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    |WindowInsetsCompat.Type.displayCutout()|WindowInsetsCompat.Type.ime());
            v.setPadding(b.left,b.top,b.right,b.bottom);return WindowInsetsCompat.CONSUMED;
        });
        web.setBackgroundColor(Color.TRANSPARENT);tint("#fff7ef",false);
        if(DeviceAuth.enabled(this))hideJournal();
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
                Journal.remove(new File(getCacheDir(),"auto-backup"));LocalBackups.checkSchedule(this);
                // v1.00 stored the skin only inside journal preferences.
                int skin=journal.prefs().optInt("skin");
                Skin.settings(this).edit().putInt("skin",skin).apply();
                Shortcuts.refresh(this);
                runOnUiThread(()->{
                    if(destroyed)return;
                    if(gated)hideJournal();else reveal();
                });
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
                    if(gated&&!Arrays.asList("stop","lock","clear","clock","cancelRec").contains(op)){
                        reply(id,null,"Unlock KeepSake first.");return;
                    }
                    switch(op){
                        case "visit":
                            result=new JSONObject().put("sheet",away?"":Welcome.visit(MainActivity.this,a.optBoolean("home"),java.time.LocalDate.now()));
                            break;
                        case "stopSupport":Welcome.stop(MainActivity.this);break;
                        case "capture":
                            boolean allow=a.getBoolean("allow");
                            if(!Skin.settings(MainActivity.this).edit().putBoolean("captureAllowed",allow).commit())
                                throw new IOException("Unable to save screen capture preference.");
                            runOnUiThread(()->{
                                DeviceAuth.applyCapture(MainActivity.this,getWindow());
                                reply(id,allow,null);
                            });return;
                        case "reminderState":result=Reminders.state(MainActivity.this);break;
                        case "reminderTopics":result=Reminders.selectTopics(MainActivity.this,a.getInt("topics"));break;
                        case "testReminder":result=Reminders.test(MainActivity.this);break;
                        case "reminderSettings":
                            runOnUiThread(()->{
                                if(gated||away){reply(id,null,"Open KeepSake first.");return;}
                                try{
                                    startActivity(Reminders.settings(MainActivity.this,a.optBoolean("timing")));
                                    reply(id,true,null);
                                }catch(ActivityNotFoundException|SecurityException ex){
                                    reply(id,null,"Open KeepSake in Android settings to change this permission.");
                                }
                            });return;
                        case "reminder":
                            if(a.optBoolean("on")&&a.optBoolean("prompt")&&Reminders.needsGrant(MainActivity.this)){
                                runOnUiThread(()->{
                                    if(pending!=0||gated||away){reply(id,null,"Please try again.");return;}
                                    pending=id;request=a;
                                    try{requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY);}
                                    catch(RuntimeException ex){cancel("Check notification access in Android settings.");}
                                });return;
                            }
                            result=Reminders.configure(MainActivity.this,a.optBoolean("on"),a.getInt("minute"));break;
                        case "setLock":runOnUiThread(()->changeLock(id,a.optBoolean("enabled")));return;
                        case "donate":runOnUiThread(()->donate(id));return;
                        case "milestoneBin":result=journal.milestoneBin();break;
                        case "restoreMilestone":journal.restoreMilestone(a.getString("id"));Shortcuts.refresh(MainActivity.this);break;
                        case "taskBin":result=journal.tasks.bin();break;
                        case "restoreTodo":journal.tasks.restore(a.getString("id"));Shortcuts.refresh(MainActivity.this);break;
                        case "boot": result=journal.clock().put("captureAllowed",DeviceAuth.captureAllowed(MainActivity.this)).put("prefs",journal.prefs()).put("launcher",icons.current()).put("locked",DeviceAuth.enabled(MainActivity.this));break;
                        case "pinWidget":runOnUiThread(()->pinWidget(id,a.optString("type")));return;
                        case "widgetHome":runOnUiThread(()->{
                            try{
                                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
                                reply(id,true,null);
                            }catch(Exception e){fail(id,e);}
                        });return;
                        case "icon": result=icons.select(a.getInt("index"));break;
                        case "tasks": result=journal.tasks.change(a);break;
                        case "completion": result=journal.tasks.completion(a.getString("month"));break;
                        case "clock": result=journal.clock();break;
                        case "prefs": journal.set("prefs",a.toString());result=journal.clock();break;
                        case "color":
                            Skin.settings(MainActivity.this).edit().putInt("skin",a.optInt("skin")).apply();
                            runOnUiThread(()->{if(!gated)tint(a.optString("color"),a.optBoolean("dark"));});break;
                        case "autoFolder":
                            runOnUiThread(()->{
                                if(gated||away||pending!=0){reply(id,null,"Finish the open request first.");return;}
                                pending=id;request=a;
                                try{startActivityForResult(LocalBackups.picker(),FOLDER);}
                                catch(Exception ex){cancel("Unable to open the folder picker.");}
                            });return;
                        case "autoOff":LocalBackups.disable(MainActivity.this);result=LocalBackups.state(MainActivity.this);break;
                        case "autoNow":LocalBackups.write(MainActivity.this,null);result=LocalBackups.state(MainActivity.this);break;
                        case "autoState":result=LocalBackups.state(MainActivity.this);break;
                        case "hasAnniversary":result=journal.hasAnniversary();break;
                        case "removeEntry":{
                            String token=journal.removeWithUndo(a.getString("id"),hidden);
                            new android.os.Handler(getMainLooper()).postDelayed(()->io.execute(()->{
                                if(!destroyed)journal.forgetDelete(token);
                            }),8000);
                            result=token;break;
                        }
                        case "undoDelete":journal.undoDelete(a.getString("token"));break;
                        case "list": result=journal.list(a);break;
                        case "open": result=journal.open(a.getString("id"),hidden);break;
                        case "mood": result=journal.mood(a);break;
                        case "save":
                            result=journal.save(a.getJSONObject("page"),hidden,a.optBoolean("fromPrivate"),a.optString("pin"));
                            break;
                        case "removePin": journal.removeEmptyPin(a.optString("pin"));break;
                        case "delete": journal.delete(a.getString("id"),hidden);break;
                        case "unlock": journal.unlock(a.getString("pin"));
                            if(away||gated){journal.lock();throw new IOException("Unlock inside the app.");}break;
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
                    if(op.equals("save")||op.equals("delete")||op.equals("removeEntry")||op.equals("undoDelete")||op.equals("prefs")||(op.equals("tasks")&&!a.optString("op","list").equals("list")))
                        Shortcuts.refresh(MainActivity.this);
                    reply(id,result,"");
                }catch(Exception e){fail(id,e);}
            });
        }
    }
    private void pinWidget(int id,String type){
        Class<?> provider;
        switch(type){
            case "todo":provider=Shortcuts.Todo.class;break;
            case "milestone":provider=Shortcuts.Milestone.class;break;
            case "journal":provider=Shortcuts.Journal.class;break;
            default:reply(id,false,null);return;
        }
        try{
            android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(this);
            boolean requested=manager!=null&&manager.isRequestPinAppWidgetSupported()&&
                manager.requestPinAppWidget(new ComponentName(this,provider),null,null);
            reply(id,requested,null);
        }catch(RuntimeException e){reply(id,false,null);}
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
            ambient.setLooping(a.optBoolean("repeat")||loop.equals("rain")||loop.equals("fire")||loop.equals("forest"));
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
        if(code==NOTIFY&&pending!=0&&request!=null){
            int id=pending,minute=request.optInt("minute",1230);pending=0;request=null;
            boolean granted=grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED;
            io.execute(()->{
                try{reply(id,Reminders.configure(this,granted,minute),null);}
                catch(Exception ex){fail(id,ex);}
            });
            return;
        }
        if(code==MIC&&pending!=0){
            if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)mic();
            else cancel("Allow microphone access to record a voice note.");
        }
    }
    @Override protected void onActivityResult(int code,int status,Intent data){
        super.onActivityResult(code,status,data);
        if(auth.handle(code,status))return;
        if(gated){deferred=()->documentResult(code,status,data);return;}
        documentResult(code,status,data);
    }
    void documentResult(int code,int status,Intent data){
        if(code!=PICK && code!=LOCAL && code!=FOLDER)return;
        if(pending==0)return;
        if(status!=RESULT_OK||data==null){cancel("Cancelled");return;}
        try{
            Uri uri=data.getData();
            if(uri==null||!"content".equals(uri.getScheme())){cancel("Choose a document.");return;}
            if(code==FOLDER){
                int call=pending,days=request.optInt("days");char[] pass=request.optString("pass").toCharArray();
                pending=0;request=null;
                io.execute(()->{
                    try{
                        LocalBackups.configure(this,uri,days,pass);
                        reply(call,LocalBackups.state(this),null);
                    }catch(Exception ex){fail(call,ex);}
                });
                return;
            }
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
                    archive.restore(f,pass);Shortcuts.refresh(this);
                }else{
                    archive.backup(f,pass);
                    try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){Archive.copy(in,out);}
                }
                reply(id,true,"");
            }catch(Exception e){fail(id,e);}
            finally{Arrays.fill(pass,'\0');if(f!=null)f.delete();}
        });
    }
    @Override protected void onStart(){super.onStart();DeviceAuth.applyCapture(this,getWindow());away=false;io.execute(()->Reminders.restoreIfNeeded(getApplicationContext()));if(!auth.active())reveal();}
    @Override protected void onStop(){
        away=true;boolean relock=pending==0;
        if(DeviceAuth.enabled(MainActivity.this))hideJournal();
        js("window.sleepApp && sleepApp("+relock+")");web.onPause();
        io.execute(()->{
            if(ambient!=null&&ambient.isPlaying())ambient.pause();
            if(media!=null){media.stop();media.cancel();}
            if(relock&&journal!=null){journal.backgroundLock();}
        });
        super.onStop();
    }
    @Override protected void onDestroy(){
        destroyed=true;auth.close();web.removeJavascriptInterface("Keep");web.destroy();
        io.execute(()->{if(ambient!=null)ambient.release();if(journal!=null)journal.close();});
        super.onDestroy();
    }
}
