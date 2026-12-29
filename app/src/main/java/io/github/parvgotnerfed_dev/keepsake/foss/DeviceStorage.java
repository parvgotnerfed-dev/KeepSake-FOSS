package io.github.parvgotnerfed_dev.keepsake.foss;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Android Keystore wraps a per-install data key. Portable backups never depend on it. */
final class DeviceStorage {
    private final byte[] key;
    DeviceStorage(Context ctx) throws Exception {
        String alias="KeepSake.local.v1";
        SharedPreferences prefs=ctx.getSharedPreferences("local-key",0);
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        String stored=prefs.getString("wrapped",null);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        if(stored==null){
            KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            cipher.init(Cipher.ENCRYPT_MODE,gen.generateKey());
            key=Seal.random(32);
            String wrapped=Journal.b64(cipher.getIV())+":"+Journal.b64(cipher.doFinal(key));
            if(!prefs.edit().putString("wrapped",wrapped).commit())throw new IOException("Cannot store local key.");
        }else{
            String[] parts=stored.split(":");
            cipher.init(Cipher.DECRYPT_MODE,store.getKey(alias,null),new GCMParameterSpec(128,Journal.bytes(parts[0])));
            key=cipher.doFinal(Journal.bytes(parts[1]));
        }
    }
    byte[] encrypt(byte[] raw)throws IOException{return Seal.transform(raw,key,true);}
    byte[] decrypt(byte[] raw)throws IOException{return Seal.transform(raw,key,false);}
    String protect(String value){
        try{return Journal.b64(encrypt(value.getBytes(StandardCharsets.UTF_8)));}
        catch(IOException e){throw new IllegalStateException(e);}
    }
    String read(String value){
        try{return new String(decrypt(Journal.bytes(value)),StandardCharsets.UTF_8);}
        catch(IOException e){throw new IllegalStateException(e);}
    }
    void saveWall(InputStream in,File f)throws IOException{
        try(OutputStream out=new FileOutputStream(f)){Seal.encrypt(in,out,key);}
    }
    InputStream openWall(File f)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(InputStream in=new FileInputStream(f)){Seal.decrypt(in,out,key);}
        return new ByteArrayInputStream(out.toByteArray());
    }
    void clear(){Arrays.fill(key,(byte)0);}
}
