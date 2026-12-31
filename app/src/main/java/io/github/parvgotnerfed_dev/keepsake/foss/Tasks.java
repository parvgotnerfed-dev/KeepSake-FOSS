package io.github.parvgotnerfed_dev.keepsake.foss;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import org.json.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;

/** Date-scoped tasks, separate from journal entries and streaks. Called on the journal worker. */
final class Tasks {
    private final SQLiteDatabase db;
    private final DeviceStorage storage;
    Tasks(SQLiteDatabase db,DeviceStorage storage) {
        this.storage=storage;
        db.execSQL("CREATE TABLE IF NOT EXISTS task_bin(id TEXT PRIMARY KEY,day TEXT,label TEXT,done INTEGER,priority TEXT,removed INTEGER)");

        this.db=db;
        db.execSQL("CREATE TABLE IF NOT EXISTS tasks(id TEXT PRIMARY KEY,day TEXT NOT NULL,label TEXT NOT NULL,done INTEGER NOT NULL DEFAULT 0 CHECK(done IN (0,1)))");
        addPriority(db,"tasks");
        db.execSQL("CREATE INDEX IF NOT EXISTS tasks_by_day ON tasks(day)");
    }

    static void addPriority(SQLiteDatabase db,String table){
        try(Cursor c=db.rawQuery("SELECT * FROM "+table+" LIMIT 0",null)){
            if(c.getColumnIndex("priority")>=0)return;
        }
        db.execSQL("ALTER TABLE "+table+" ADD COLUMN priority TEXT NOT NULL DEFAULT ''");
    }
    static String priority(JSONObject task)throws IOException{
        String value=task.optString("priority","");
        switch(value){
            case "":case "URGENT":case "HIGH":case "MEDIUM":case "LOW":return value;
            default:throw new IOException("Unknown priority.");
        }
    }
    static int color(String value){
        switch(value){
            case "URGENT":return 0xffff2737;
            case "HIGH":return 0xffff871c;
            case "MEDIUM":return 0xffffcf21;
            case "LOW":return 0xff92969f;
            default:return 0;
        }
    }

    JSONObject row(Cursor c) throws JSONException {
        JSONObject item=new JSONObject().put("id",c.getString(0)).put("day",c.getString(1))
                .put("label",storage.read(c.getString(2))).put("done",c.getInt(3)==1);
        if(c.getColumnIndex("priority")>=0)item.put("priority",c.getString(c.getColumnIndexOrThrow("priority")));
        return item;
    }

    private static String label(JSONObject task)throws Exception{
        String label=task.getString("label").trim();
        if(label.isEmpty()||label.length()>500)throw new IOException("Enter a task of 1 to 500 characters.");
        return label;
    }
    void insert(String id,JSONObject task) throws Exception {
        db.execSQL("INSERT INTO tasks(id,day,label,done,priority) VALUES(?,?,?,?,?)",new Object[]{
                Journal.checked(id),LocalDate.parse(task.getString("day")).toString(),storage.protect(label(task)),task.optBoolean("done")?1:0,priority(task)});
    }

    JSONArray change(JSONObject a) throws Exception {
        String day=LocalDate.parse(a.getString("day")).toString();
        switch(a.optString("op","list")) {
            case "add": insert(Journal.uuid(),a);break;
            case "edit":
                String id=Journal.checked(a.getString("id"));
                String old;
                try(Cursor c=db.rawQuery("SELECT label FROM tasks WHERE id=? AND day=?",new String[]{id,day})){
                    if(!c.moveToFirst()||!storage.read(old=c.getString(0)).equals(a.getString("previous")))
                        throw new IOException("This task changed. Open it again.");
                }
                android.content.ContentValues values=new android.content.ContentValues();
                values.put("label",storage.protect(label(a)));values.put("priority",priority(a));
                if(db.update("tasks",values,"id=? AND day=? AND label=? AND priority=?",new String[]{
                        id,day,old,a.getString("oldPriority")})!=1)
                    throw new IOException("This task changed. Open it again.");
                break;
            case "tick":
                db.execSQL("UPDATE tasks SET done=? WHERE id=? AND day=?",new Object[]{
                        a.getBoolean("done")?1:0,Journal.checked(a.getString("id")),day});
                break;
            case "remove":
                move(Journal.checked(a.getString("id")),day,false);
                break;
            case "list": break;
            default: throw new IOException("Unknown task action.");
        }
        JSONArray out=new JSONArray();
        try(Cursor c=db.rawQuery("SELECT id,day,label,done,priority FROM tasks WHERE day=? ORDER BY rowid",new String[]{day})){
            while(c.moveToNext())out.put(row(c));
        }
        return out;
    }

    // Move the existing ciphertext atomically. Restoring never overwrites an active task.
    private void move(String id,String day,boolean restore)throws IOException{
        db.beginTransaction();
        try{
            if(restore){
                db.execSQL("INSERT INTO tasks(id,day,label,done,priority) SELECT id,day,label,done,priority FROM task_bin WHERE id=?",new Object[]{id});
                if(db.delete("task_bin","id=?",new String[]{id})!=1)throw new IOException("Task no longer in the bin.");
            }else{
                db.execSQL("INSERT INTO task_bin(id,day,label,done,priority,removed) SELECT id,day,label,done,priority,? FROM tasks WHERE id=? AND day=?",
                        new Object[]{System.currentTimeMillis(),id,day});
                if(db.delete("tasks","id=? AND day=?",new String[]{id,day})!=1)throw new IOException("Task no longer available.");
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }
    void restore(String id)throws Exception{move(Journal.checked(id),null,true);}
    JSONArray bin()throws JSONException{
        JSONArray out=new JSONArray();
        try(Cursor c=db.rawQuery("SELECT id,day,label,done,priority,removed FROM task_bin ORDER BY removed DESC,rowid DESC",null)){
            while(c.moveToNext())out.put(row(c).put("removed",c.getLong(5)));
        }
        return out;
    }

    JSONObject completion(String month) throws Exception {
        YearMonth m=YearMonth.parse(month);
        try(Cursor c=db.rawQuery("SELECT COUNT(*),COALESCE(SUM(done),0) FROM tasks WHERE day BETWEEN ? AND ?",
                new String[]{m.atDay(1).toString(),m.atEndOfMonth().toString()})){
            c.moveToFirst();
            return new JSONObject().put("total",c.getInt(0)).put("done",c.getInt(1));
        }
    }
}
