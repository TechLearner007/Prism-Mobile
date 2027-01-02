package dev.prism.mobile;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Manual HTTPS GET to a tiny manifest in the Android port's own repository. */
final class UpdateClient {
    private static final long CACHE_MS=15*60*1000L, MAX_BACKOFF=60*60*1000L;
    final String repo,version;
    private final SharedPreferences cache;
    UpdateClient(Context ctx){
        Properties p=new Properties();try(InputStream in=ctx.getAssets().open("release.properties")){p.load(in);}catch(Exception ignored){}
        String ownerRepo=p.getProperty("repo","");
        repo=ownerRepo.equals("TechLearner007/Prism-Mobile")?ownerRepo:"";
        version=p.getProperty("version","1.0.0-beta.4");
        cache=ctx.getSharedPreferences("spectradown-update-manifest",Context.MODE_PRIVATE);
    }
    String releases(){return repo.isEmpty()?"":"https://github.com/"+repo+"/releases";}
    JSONObject info(){JSONObject j=new JSONObject();try{j.put("ok",true).put("repo",repo).put("version",version).put("page",releases());}catch(Exception ignored){}return j;}
    boolean allowedRelease(String u){return !repo.isEmpty()&&UpdateManifestRules.release(repo,u);}
    boolean allowedApk(String u){return !repo.isEmpty()&&UpdateManifestRules.apk(repo,u);}
    private JSONObject parse(String text) throws Exception{
        JSONObject m=new JSONObject(text); String tag=m.getString("tag"),apk=m.getString("apk"),page=m.getString("page"),sha=m.getString("sha256");
        ReleaseVersion current=ReleaseVersion.parse(version),latest=ReleaseVersion.parse(tag);
        if(m.optInt("schema")!=1||!repo.equals(m.optString("repo"))||!"dev.prism.mobile".equals(m.optString("package"))||!"arm64-v8a".equals(m.optString("abi"))||latest==null||current==null||!allowedApk(apk)||!allowedRelease(page)||!UpdateManifestRules.matchesTag(repo,tag,apk,page)||!sha.matches("[A-Fa-f0-9]{64}"))throw new IOException("Invalid update manifest");
        return info().put("available",latest.compareTo(current)>0).put("tag",tag).put("apk",apk).put("page",page).put("sha256",sha.toLowerCase(Locale.ROOT));
    }
    private JSONObject fallback(String error,long now){
        try{
            String old=cache.getString("manifest","");
            if(!old.isEmpty())return parse(old).put("cached",true).put("warning",error+" — showing the last successful check.");
        }catch(Exception ignored){}
        try{return info().put("ok",false).put("error",error);}catch(Exception ignored){return info();}
    }
    synchronized JSONObject check(){
        long now=System.currentTimeMillis();HttpURLConnection c=null;
        try{
            if(repo.isEmpty())throw new IOException("The Android-port update repository is not configured.");
            long last=cache.getLong("last",0),retry=cache.getLong("retry",0);
            if(last>0&&now>=last&&now-last<CACHE_MS){try{return parse(cache.getString("manifest","")).put("cached",true);}catch(Exception ignored){}}
            if(retry>now&&retry-now<=MAX_BACKOFF)return fallback("Update check temporarily backed off. Try again later or open Releases",now);
            c=(HttpURLConnection)new URL("https://raw.githubusercontent.com/"+repo+"/main/update.json").openConnection();
            c.setRequestMethod("GET");c.setConnectTimeout(10000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","SpectraDown-Android/"+version);
            int status=c.getResponseCode();
            if(status!=200){
                long backoff=5*60*1000L;
                if(status==403||status==405||status==429)backoff=15*60*1000L;
                try{long seconds=Long.parseLong(c.getHeaderField("Retry-After"));backoff=Math.max(backoff,Math.min(MAX_BACKOFF,Math.max(0,seconds)*1000));}catch(Exception ignored){}
                cache.edit().putLong("retry",now+backoff).apply();
                return fallback("Update manifest unavailable (HTTP "+status+"). Open the official Releases page to check manually",now);
            }
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>32768)throw new IOException("Update manifest too large");bytes.write(b,0,n);}}
            String raw=new String(bytes.toByteArray(),StandardCharsets.UTF_8);
            JSONObject result=parse(raw);cache.edit().putString("manifest",raw).putLong("last",now).remove("retry").apply();return result;
        }catch(Exception e){cache.edit().putLong("retry",now+5*60*1000L).apply();return fallback("Could not check the update manifest. Open the official Releases page or try again later",now);}
        finally{if(c!=null)c.disconnect();}
    }
}
