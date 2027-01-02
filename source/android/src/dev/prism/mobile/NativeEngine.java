package dev.prism.mobile;
import android.content.Context;
import java.io.File;
import org.json.JSONObject;
final class NativeEngine {
    static { System.loadLibrary("prism_mobile"); }
    static native String init(String internal,String transfer);
    static native String command(String json);
    private static boolean ready;
    static synchronized void ensure(Context ctx) {
        if(ready) return;
        File ext=ctx.getExternalFilesDir("transfers");
        if(ext==null) ext=new File(ctx.getFilesDir(),"transfers");
        try {
            JSONObject r=new JSONObject(init(ctx.getFilesDir().getAbsolutePath(), ext.getAbsolutePath()));
            if(!r.optBoolean("ok")) throw new IllegalStateException(r.optString("error"));
            TorrentEngine.get(ctx);ready=true;
        } catch(Exception e){throw new IllegalStateException("Prism download engine could not initialize",e);}
    }
    static JSONObject call(JSONObject j) {
        try {
            TorrentEngine t=TorrentEngine.current();String op=j.optString("op"),id=j.optString("id");
            if(t!=null){
                if(op.equals("add")&&(TorrentEngine.magnet(j.optString("url"))||TorrentEngine.imported(j.optString("url"))))return t.add(j);
                if(TorrentEngine.id(id))return t.command(j);
                if(op.equals("pauseAll"))t.pauseAll();
                if(op.equals("concurrency"))t.concurrency(j.optInt("value",2));
            }
            JSONObject r=new JSONObject(command(j.toString()));
            return t!=null&&op.equals("list")&&r.optBoolean("ok")?t.merge(r):r;
        }
        catch(Throwable e){return error(e.getMessage());}
    }
    static JSONObject op(String op) {JSONObject j=new JSONObject();try{j.put("op",op);}catch(Exception ignored){}return j;}
    static JSONObject error(String msg){JSONObject j=new JSONObject();try{j.put("ok",false);j.put("error",msg==null?"Unexpected error":msg);}catch(Exception ignored){}return j;}
    static JSONObject job(String id) {
        if(TorrentEngine.id(id)&&TorrentEngine.current()!=null)return TorrentEngine.current().job(id);
        org.json.JSONArray a=call(op("list")).optJSONArray("jobs");
        if(a!=null) for(int i=0;i<a.length();i++){JSONObject j=a.optJSONObject(i);if(j!=null&&id.equals(j.optString("id")))return j;}
        return null;
    }
}
