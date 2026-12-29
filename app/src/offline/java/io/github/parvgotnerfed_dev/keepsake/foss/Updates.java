package io.github.parvgotnerfed_dev.keepsake.foss;

import org.json.*;

// F-Droid manages updates. This variant never contacts a release server.
final class Updates {
    private final MainActivity app;
    Updates(MainActivity app){this.app=app;}
    void run(int id,String op,String tag)throws JSONException{
        if(op.equals("updates"))app.reply(id,new JSONObject().put("offline",true),null);
        else app.reply(id,null,"Use your F-Droid client to update.");
    }
}
