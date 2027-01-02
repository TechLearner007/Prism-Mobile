package dev.prism.mobile;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.webkit.MimeTypeMap;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Only app-owned staging files and document URIs granted by the Android picker are used. */
final class StorageAccess {
    private static final Object IO_LOCK = new Object();
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    private static final Set<String> deleting = ConcurrentHashMap.newKeySet();
    private static final Set<String> saving = ConcurrentHashMap.newKeySet();
    private static final Map<String,String> errors = new ConcurrentHashMap<>();
    private static final Map<String,JSONObject> deletionResults = new ConcurrentHashMap<>();
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("spectradown-storage",Context.MODE_PRIVATE);}
    private static Uri tree(Context c){String t=prefs(c).getString("tree","");return t.isEmpty()?null:Uri.parse(t);}
    private static JSONObject success(){JSONObject o=new JSONObject();try{o.put("ok",true);}catch(Exception ignored){}return o;}
    private static JSONObject with(String op,String id) throws JSONException {return NativeEngine.op(op).put("id",id);}
    private static String msg(Exception e){return e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}
    private static boolean hasGrant(Context c,Uri tree){
        for(UriPermission p:c.getContentResolver().getPersistedUriPermissions())
            if(p.getUri().equals(tree)&&p.isReadPermission()&&p.isWritePermission())return true;
        return false;
    }
    static JSONObject info(Context c){
        JSONObject o=success();try{
            Uri t=tree(c);boolean custom=t!=null;
            boolean ready=custom?hasGrant(c,t):Build.VERSION.SDK_INT>=29;
            o.put("custom",custom).put("ready",ready).put("location",custom?prefs(c).getString("label","Selected folder"):"Downloads/SpectraDown")
             .put("hint",ready?"Completed files are saved outside Android/data.":"Choose a writable folder to save completed files.");
        }catch(Exception e){return NativeEngine.error(msg(e));}return o;
    }
    static void choose(Context c,Intent data) throws Exception {
        Uri t=data.getData();if(t==null||!DocumentsContract.isTreeUri(t))throw new IOException("Select a folder");
        int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if((flags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)==0||(flags&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new IOException("Read and write access required");
        c.getContentResolver().takePersistableUriPermission(t,flags);
        if(!hasGrant(c,t))throw new IOException("Folder permission was not saved");
        String label=DocumentsContract.getTreeDocumentId(t);
        prefs(c).edit().putString("tree",t.toString()).putString("label",label).commit();
        retryAll(c);
    }
    static void useDefault(Context c){prefs(c).edit().remove("tree").remove("label").commit();retryAll(c);}
    static void retryAll(Context c){
        Context app=c.getApplicationContext();errors.clear();
        WORK.execute(()->{JSONArray jobs=NativeEngine.call(NativeEngine.op("list")).optJSONArray("jobs");
            if(jobs!=null)for(int i=0;i<jobs.length();i++){JSONObject j=jobs.optJSONObject(i);if(j!=null)publish(app,j);}
        });
    }
    static JSONObject retry(Context c,String id){
        JSONObject j=NativeEngine.job(id);
        if(j==null||!"completed".equals(j.optString("status"))||!j.isNull("uri"))return NativeEngine.error("No unsaved completed file");
        if(!info(c).optBoolean("ready"))return NativeEngine.error("Choose a writable folder first");
        errors.remove(id);Context app=c.getApplicationContext();WORK.execute(()->publish(app,j));return success();
    }
    static JSONObject annotate(Context c,JSONObject list){
        JSONArray jobs=list.optJSONArray("jobs");if(jobs!=null)for(int i=0;i<jobs.length();i++){
            JSONObject j=jobs.optJSONObject(i);if(j==null)continue;String id=j.optString("id");
            try{j.put("deleting",deleting.contains(id)).put("saving",saving.contains(id));
                if(errors.containsKey(id))j.put("saveError",errors.get(id));
                if("completed".equals(j.optString("status"))&&j.isNull("uri")&&!info(c).optBoolean("ready"))
                    j.put("saveError","Choose a writable download folder");
            }catch(Exception ignored){}
        }try{list.put("storage",info(c));}catch(Exception ignored){}return list;
    }
    static boolean busy(String id){return deleting.contains(id);}
    private static String mime(String name){
        int dot=name.lastIndexOf('.');String ext=dot>=0?name.substring(dot+1).toLowerCase(Locale.ROOT):"";
        if(ext.equals("torrent"))return "application/x-bittorrent";String t=MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);return t==null?"application/octet-stream":t;
    }
    private static String safePart(String name){
        name=name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim();
        return name.isEmpty()||name.equals(".")||name.equals("..")?"_":name;
    }
    private static Uri directory(Context c,Uri tree,Uri parent,String name)throws Exception{
        ContentResolver resolver=c.getContentResolver();
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(parent));
        String[] cols={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE};
        try(Cursor cur=resolver.query(children,cols,null,null,null)){
            if(cur!=null)while(cur.moveToNext())if(name.equals(cur.getString(1))&&DocumentsContract.Document.MIME_TYPE_DIR.equals(cur.getString(2)))return DocumentsContract.buildDocumentUriUsingTree(tree,cur.getString(0));
        }
        Uri result=DocumentsContract.createDocument(resolver,parent,DocumentsContract.Document.MIME_TYPE_DIR,name);if(result==null)throw new IOException("Could not create torrent folder");return result;
    }
    /** Export each verified torrent file, preserving its directory hierarchy. */
    private static void publishTorrent(Context c,JSONObject initial)throws Exception{
        String id=initial.getString("id");TorrentEngine engine=TorrentEngine.current();JSONObject j=engine.job(id);if(j==null||!j.isNull("uri"))return;
        JSONArray files=j.getJSONArray("files");if(files.length()==0)throw new IOException("No torrent files to save");
        Uri t=tree(c);boolean media=t==null;String collection=safePart(j.optString("name","Torrent"))+" - "+id.substring(id.length()-8);
        for(int n=0;n<files.length();n++){
            JSONObject entry=files.getJSONObject(n);if(!entry.isNull("uri"))continue;
            if(deleting.contains(id))throw new IOException("Save interrupted");
            String relative=entry.getString("path");File f=engine.staging(id,relative);
            if(f.length()!=entry.getLong("size"))throw new IOException("Torrent file size mismatch");
            String[] segments=relative.split("/");String name=safePart(segments[segments.length-1]),type=mime(name);Uri dest=null;boolean registered=false;
            try{
                if(media){
                    if(Build.VERSION.SDK_INT<29)throw new IOException("Choose a folder");
                    String parent=Environment.DIRECTORY_DOWNLOADS+"/SpectraDown";
                    if(files.length()>1){parent+="/"+collection;for(int i=0;i<segments.length-1;i++)parent+="/"+safePart(segments[i]);}
                    ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,name);v.put(MediaStore.Downloads.MIME_TYPE,type);v.put(MediaStore.Downloads.RELATIVE_PATH,parent);v.put(MediaStore.Downloads.IS_PENDING,1);
                    dest=c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
                }else{
                    if(!hasGrant(c,t))throw new IOException("Folder access revoked. Choose it again.");
                    Uri parent=DocumentsContract.buildDocumentUriUsingTree(t,DocumentsContract.getTreeDocumentId(t));
                    if(files.length()>1){parent=directory(c,t,parent,collection);for(int i=0;i<segments.length-1;i++)parent=directory(c,t,parent,safePart(segments[i]));}
                    dest=DocumentsContract.createDocument(c.getContentResolver(),parent,type,name);
                }
                if(dest==null)throw new IOException("Could not create torrent output");
                try(InputStream in=new FileInputStream(f);OutputStream out=c.getContentResolver().openOutputStream(dest,"w")){
                    if(out==null)throw new IOException("Cannot open destination");byte[] b=new byte[256*1024];int len;while((len=in.read(b))!=-1){if(deleting.contains(id)||Thread.currentThread().isInterrupted())throw new IOException("Save interrupted");out.write(b,0,len);}out.flush();
                }
                if(media){ContentValues done=new ContentValues();done.put(MediaStore.Downloads.IS_PENDING,0);if(c.getContentResolver().update(dest,done,null,null)<=0)throw new IOException("Could not finalize torrent file");}
                engine.recordUri(id,n,dest.toString());registered=true;f.delete();
            }finally{if(dest!=null&&!registered)try{deleteUri(c,dest);}catch(Exception ignored){}}
        }
    }
    static void publish(Context c,JSONObject initial){
        String id=initial.optString("id");if(!"completed".equals(initial.optString("status"))||!initial.isNull("uri")||deleting.contains(id)||errors.containsKey(id)||!info(c).optBoolean("ready")||!saving.add(id))return;
        synchronized(IO_LOCK){
            Uri dest=null;boolean registered=false;
            try{
                JSONObject j=NativeEngine.job(id);
                if(j==null||!j.isNull("uri")||deleting.contains(id)||!"completed".equals(j.optString("status")))return;
                if(j.optBoolean("torrent")){publishTorrent(c,j);errors.remove(id);return;}
                File file=new File(j.getString("path"));
                if(!file.isFile())throw new IOException("Completed file is not present in staging");
                String name=j.getString("name"),type=mime(name);Uri t=tree(c);
                boolean media=t==null;
                if(media){
                    if(Build.VERSION.SDK_INT<29)throw new IOException("Choose a folder");
                    ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,name);v.put(MediaStore.Downloads.MIME_TYPE,type);
                    v.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/SpectraDown");v.put(MediaStore.Downloads.IS_PENDING,1);
                    dest=c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
                }else{
                    if(!hasGrant(c,t))throw new IOException("Folder access revoked. Choose it again.");
                    Uri parent=DocumentsContract.buildDocumentUriUsingTree(t,DocumentsContract.getTreeDocumentId(t));
                    dest=DocumentsContract.createDocument(c.getContentResolver(),parent,type,name);
                }
                if(dest==null)throw new IOException("Could not create destination file");
                try(InputStream in=new FileInputStream(file);OutputStream out=c.getContentResolver().openOutputStream(dest,"w")){
                    if(out==null)throw new IOException("Cannot open destination");
                    byte[] buffer=new byte[256*1024];int n;while((n=in.read(buffer))!=-1){if(deleting.contains(id)||Thread.currentThread().isInterrupted())throw new IOException("Save interrupted");out.write(buffer,0,n);}out.flush();
                }
                if(media){ContentValues done=new ContentValues();done.put(MediaStore.Downloads.IS_PENDING,0);if(c.getContentResolver().update(dest,done,null,null)<=0)throw new IOException("Could not finalize public file");}
                JSONObject result=NativeEngine.call(with("published",id).put("uri",dest.toString()));
                if(!result.optBoolean("ok"))throw new IOException(result.optString("error","Could not record saved file"));
                registered=true;file.delete();errors.remove(id);
            }catch(Exception e){
                if(dest!=null&&!registered)try{deleteUri(c,dest);}catch(Exception ignored){}
                if(!deleting.contains(id))errors.put(id,"Save failed: "+msg(e));
            }finally{saving.remove(id);}
        }
    }
    private static void deleteUri(Context c,Uri u) throws Exception{
        if(!"content".equals(u.getScheme()))throw new IOException("Unsupported saved-file address");
        ContentResolver r=c.getContentResolver();
        if(DocumentsContract.isDocumentUri(c,u)){
            boolean done=false;
            try{done=DocumentsContract.deleteDocument(r,u);}catch(FileNotFoundException e){return;}
            if(!done)throw new IOException("Folder provider did not delete the file");
        }else{
            if(!"media".equals(u.getAuthority()))throw new IOException("Unknown file provider");
            if(r.delete(u,null,null)<=0){
                try(Cursor cursor=r.query(u,new String[]{"_id"},null,null,null)){
                    if(cursor==null||cursor.moveToFirst())throw new IOException("Saved file could not be deleted");
                }
            }
        }
    }
    static JSONObject delete(Context c,String id,boolean keep){
        JSONObject j=NativeEngine.job(id);
        if(j==null)return NativeEngine.error("Download not found");
        if(keep&&(!"completed".equals(j.optString("status"))||j.isNull("uri")))return NativeEngine.error("File is not yet saved outside the app");
        if(!deleting.add(id))return NativeEngine.error("Deletion already in progress");
        deletionResults.remove(id);Context app=c.getApplicationContext();
        WORK.execute(()->{
            JSONObject result;
            synchronized(IO_LOCK){
                try{
                    // Wait for cancellation to finish before removing private segmented files.
                    JSONObject fresh=NativeEngine.job(id);
                    if(fresh==null)throw new IOException("Download not found");
                    if(fresh.optBoolean("torrent")){
                        if(!keep){JSONArray files=fresh.optJSONArray("files");if(files!=null)for(int n=0;n<files.length();n++){JSONObject f=files.optJSONObject(n);if(f!=null&&!f.isNull("uri"))deleteUri(app,Uri.parse(f.getString("uri")));}}
                        TorrentEngine.current().remove(id);errors.remove(id);result=success();
                    }else{
                    if(!"completed".equals(fresh.optString("status"))){
                        JSONObject cancel=NativeEngine.call(with("cancel",id));
                        if(!cancel.optBoolean("ok"))throw new IOException(cancel.optString("error"));
                        long deadline=SystemClock.elapsedRealtime()+30000;
                        while(SystemClock.elapsedRealtime()<deadline){
                            fresh=NativeEngine.job(id);if(fresh==null)throw new IOException("Download not found");
                            if(Arrays.asList("cancelled","paused","failed","completed").contains(fresh.optString("status")))break;
                            Thread.sleep(150);
                        }
                        fresh=NativeEngine.job(id);
                        if(fresh==null||!Arrays.asList("cancelled","paused","failed","completed").contains(fresh.optString("status")))throw new IOException("Transfer is still stopping. Try again.");
                    }
                    if(!keep&&!fresh.isNull("uri"))deleteUri(app,Uri.parse(fresh.getString("uri")));
                    JSONObject removed=NativeEngine.call(with("remove",id));
                    if(!removed.optBoolean("ok"))throw new IOException(removed.optString("error"));
                    File dir=app.getExternalFilesDir("transfers");if(dir==null)dir=new File(app.getFilesDir(),"transfers");
                    if(new File(dir,id).exists()||new File(new File(app.getFilesDir(),"transfers"),id).exists())throw new IOException("Download entry removed, but temporary data could not be cleared");
                    errors.remove(id);result=success();
                    }
                }catch(Exception e){result=NativeEngine.error(msg(e));}
            }
            deletionResults.put(id,result);deleting.remove(id);
        });return success();
    }
    static JSONObject deleteState(String id){
        JSONObject result=deletionResults.remove(id);if(result!=null)return result;
        JSONObject o=success();try{o.put("pending",deleting.contains(id));}catch(Exception ignored){}return o;
    }
}
