package dev.prism.mobile;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.util.*;
import java.util.regex.*;

public class MainActivity extends Activity {
    private static final String ORIGIN="https://prism.local/";
    private WebView web;
    private FrameLayout root;
    private BrowserPanel browser;
    private UpdateClient updates;
    private volatile JSONObject updateResult;
    private volatile boolean checkingUpdate=false;
    private String pendingUrl="";

    private boolean loaded=false;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        try {NativeEngine.ensure(this);}catch(Throwable e){new android.app.AlertDialog.Builder(this).setTitle("SpectraDown").setMessage("Unable to initialize the native engine: "+e.getMessage()).setPositiveButton("Close",(d,w)->finish()).show();return;}
        web=new WebView(this);
        web.setBackgroundColor(Color.rgb(7,8,11));
        web.setFocusable(true);web.setFocusableInTouchMode(true);web.setOnTouchListener((v,e)->{if(e.getActionMasked()==android.view.MotionEvent.ACTION_DOWN&&!v.hasFocus())v.requestFocus();return false;});
        root=new FrameLayout(this);root.setDescendantFocusability(android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS);root.setBackgroundColor(Color.rgb(7,8,11));root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
        if(Build.VERSION.SDK_INT>=35) root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
        root.requestApplyInsets();
        browser=new BrowserPanel(this,root);updates=new UpdateClient(this);
        WebSettings ws=web.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        ws.setSupportMultipleWindows(false);
        web.addJavascriptInterface(new Bridge(),"PrismAndroid");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
            @Override public boolean shouldOverrideUrlLoading(WebView w,String url){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest request){
                Uri uri=request.getUrl();
                if(!"https".equals(uri.getScheme())||!"prism.local".equals(uri.getHost()))return new WebResourceResponse("text/plain","utf-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                String path=uri.getPath();
                if(path==null||path.equals("/"))path="/index.html";
                if(path.contains("..")||path.contains("\\"))return new WebResourceResponse("text/plain","utf-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                try{
                    String n=path.substring(1);
                    String mime=n.endsWith(".js")?"text/javascript":n.endsWith(".html")?"text/html":n.endsWith(".css")?"text/css":n.endsWith(".woff2")?"font/woff2":n.endsWith(".svg")?"image/svg+xml":n.endsWith(".png")?"image/png":"application/octet-stream";
                    return new WebResourceResponse(mime,mime.startsWith("text/")?"UTF-8":null,getAssets().open("ui/"+n));
                }catch(Exception e){return new WebResourceResponse("text/plain","utf-8",404,"Not Found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
            }
            @Override public void onPageFinished(WebView w,String u){loaded=true;flushLink();}
        });
        StorageAccess.retryAll(this);
        capture(getIntent());
        web.loadUrl(ORIGIN+"index.html");
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);capture(i);flushLink();}
    private void capture(Intent i) {
        if(i==null)return;
        String text=null;
        if(Intent.ACTION_SEND.equals(i.getAction())){
            text=i.getStringExtra(Intent.EXTRA_TEXT);
            if(text==null&&i.getParcelableExtra(Intent.EXTRA_STREAM)!=null){Uri file=(Uri)i.getParcelableExtra(Intent.EXTRA_STREAM);importTorrent(file);return;}
        }
        else if(Intent.ACTION_VIEW.equals(i.getAction())&&i.getData()!=null&&"magnet".equalsIgnoreCase(i.getData().getScheme()))text=i.getDataString();
        else if(Intent.ACTION_VIEW.equals(i.getAction())&&i.getData()!=null&&"content".equals(i.getData().getScheme())){importTorrent(i.getData());return;}
        else if(Intent.ACTION_VIEW.equals(i.getAction())&&i.getData()!=null&&"prism-mobile".equals(i.getData().getScheme())&&"capture".equals(i.getData().getHost()))text=i.getData().getQueryParameter("url");
        if(text!=null){
            Matcher m=Pattern.compile("(?i)(?:(?:https?|ftps?)://|magnet:\\?)[^\\s<>\\\"']+").matcher(text);
            if(m.find()){pendingUrl=m.group();}
            else Toast.makeText(this,"No direct download link found",Toast.LENGTH_SHORT).show();
        }
    }
    private void importTorrent(Uri uri){
        if(uri==null)return;
        new Thread(()->{try{String token=TorrentEngine.get(this).importDocument(uri);runOnUiThread(()->{pendingUrl=token;flushLink();});}
        catch(Throwable e){runOnUiThread(()->Toast.makeText(this,"Could not open torrent: "+e.getMessage(),Toast.LENGTH_LONG).show());}},"torrent-import").start();
    }
    private void chooseTorrent(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(i,24);}catch(Exception e){Toast.makeText(this,"Torrent file picker unavailable",Toast.LENGTH_LONG).show();}
    }
    void browserDownload(String link){pendingUrl=link;flushLink();}
    private void flushLink(){if(loaded&&!pendingUrl.isEmpty()&&web!=null){final String link=pendingUrl;pendingUrl="";if(browser!=null)browser.hide();web.evaluateJavascript("window.prismCapture ? window.prismCapture("+JSONObject.quote(link)+") : (window.__incomingPrism = "+JSONObject.quote(link)+")",null);}}
    private void foreground(){runOnUiThread(()->{try{startForegroundService(new Intent(this,TransferService.class));}catch(Exception e){NativeEngine.call(NativeEngine.op("pauseAll"));Toast.makeText(this,"Android prevented background transfer; downloads paused",Toast.LENGTH_LONG).show();}});}
    void restoreShellFocus(){if(web!=null&&!web.hasFocus())web.requestFocus();}
    private void chooseFolder(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(i,23);}catch(Exception e){Toast.makeText(this,"Folder picker unavailable",Toast.LENGTH_LONG).show();}
    }
    private void exportFile(String id){
        JSONObject j=NativeEngine.job(id);if(j==null||!"completed".equals(j.optString("status")))return;
        if(!j.isNull("uri")){
            if(j.optBoolean("torrent")){
                org.json.JSONArray files=j.optJSONArray("files");
                if(files!=null&&files.length()>1){String[] labels=new String[files.length()];for(int n=0;n<labels.length;n++)labels[n]=files.optJSONObject(n).optString("path");
                    new android.app.AlertDialog.Builder(this).setTitle("Open torrent file").setItems(labels,(d,n)->openUri(files.optJSONObject(n).optString("uri"))).show();return;}
            }
            try{Uri u=Uri.parse(j.getString("uri"));Intent view=new Intent(Intent.ACTION_VIEW);view.setData(u);view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(view);}
            catch(Exception e){Toast.makeText(this,"No compatible file viewer, or access is unavailable",Toast.LENGTH_LONG).show();}
        }else if(!StorageAccess.info(this).optBoolean("ready"))chooseFolder();
        else {JSONObject r=StorageAccess.retry(this,id);Toast.makeText(this,r.optBoolean("ok")?"Saving file…":r.optString("error"),Toast.LENGTH_SHORT).show();}
    }
    private void openUri(String value){try{Intent view=new Intent(Intent.ACTION_VIEW);view.setData(Uri.parse(value));view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(view);}catch(Exception e){Toast.makeText(this,"No compatible file viewer",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==24){if(result==RESULT_OK&&data!=null)importTorrent(data.getData());return;}
        if(request!=23||result!=RESULT_OK||data==null||data.getData()==null)return;
        try{StorageAccess.choose(this,data);Toast.makeText(this,"Download folder selected",Toast.LENGTH_SHORT).show();}
        catch(Exception e){Toast.makeText(this,"Folder permission failed: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    private final class Bridge{
        @JavascriptInterface public String command(String raw) {
            try{
                JSONObject j=new JSONObject(raw);String op=j.optString("op");
                if(op.equals("list"))return StorageAccess.annotate(MainActivity.this,NativeEngine.call(j)).toString();
                if(op.equals("chooseTorrent")){runOnUiThread(()->chooseTorrent());return "{\"ok\":true}";}
                if(op.equals("torrentReview"))return TorrentEngine.get(MainActivity.this).review(j.optString("url")).toString();
                if(op.equals("storageInfo"))return StorageAccess.info(MainActivity.this).toString();
                if(op.equals("chooseFolder")){runOnUiThread(()->chooseFolder());return "{\"ok\":true}";}
                if(op.equals("defaultFolder")){StorageAccess.useDefault(MainActivity.this);return "{\"ok\":true}";}
                if(op.equals("deleteJob"))return StorageAccess.delete(MainActivity.this,j.optString("id"),j.optBoolean("keep")).toString();
                if(op.equals("deleteState"))return StorageAccess.deleteState(j.optString("id")).toString();
                if(StorageAccess.busy(j.optString("id")))return NativeEngine.error("Download is being deleted").toString();
                if(op.equals("retrySave"))return StorageAccess.retry(MainActivity.this,j.optString("id")).toString();
                if(op.equals("remove"))return NativeEngine.error("Use the confirmed delete action").toString();
                if(op.equals("open")){runOnUiThread(()->exportFile(j.optString("id")));return "{\"ok\":true}";}
                if(op.equals("clipboard")) {
                    final java.util.concurrent.FutureTask<String> task=new java.util.concurrent.FutureTask<>(()->{ClipboardManager c=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);return c.hasPrimaryClip()?c.getPrimaryClip().getItemAt(0).coerceToText(MainActivity.this).toString():"";});runOnUiThread(task);
                    return new JSONObject().put("ok",true).put("text",task.get(2,java.util.concurrent.TimeUnit.SECONDS)).toString();
                }
                if(op.equals("theme")){boolean light=j.optBoolean("light");runOnUiThread(()->{if(root!=null)root.setBackgroundColor(light?Color.rgb(230,232,239):Color.rgb(7,8,11));getWindow().setStatusBarColor(light?Color.rgb(230,232,239):Color.rgb(7,8,11));getWindow().setNavigationBarColor(light?Color.rgb(230,232,239):Color.rgb(7,8,11));getWindow().getDecorView().setSystemUiVisibility(light?(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR):0);});return "{\"ok\":true}";}
                // Only trusted, packaged local UI has this bridge; the remote browser has none.
                if(op.equals("browserConfig")){runOnUiThread(()->browser.config(j.optBoolean("enabled"),j.optBoolean("block",true)));return "{\"ok\":true}";}
                if(op.equals("browserState"))return browser.state().toString();
                if(op.equals("browserNavigate")){String address=j.optString("address");if(TorrentEngine.magnet(address)){runOnUiThread(()->browserDownload(address));return "{\"ok\":true}";}if(BrowserRules.address(address).isEmpty())return NativeEngine.error("Enter an HTTP(S) address or search term").toString();runOnUiThread(()->browser.navigate(address));return "{\"ok\":true}";}
                if(op.equals("browserAction")){runOnUiThread(()->browser.action(j.optString("action")));return "{\"ok\":true}";}
                if(op.equals("browserCustom")){runOnUiThread(()->browser.setCustom(j.optString("domains"),true));return "{\"ok\":true}";}
                if(op.equals("browserClear")){runOnUiThread(()->browser.clearData());return "{\"ok\":true}";}
                if(op.equals("browserLayout")){runOnUiThread(()->{
                    double scale=web.getWidth()/Math.max(1.0,j.optDouble("viewport",1));
                    browser.layout(j.optBoolean("visible"),(int)Math.round(j.optDouble("x")*scale),(int)Math.round(j.optDouble("y")*scale),(int)Math.round(j.optDouble("w")*scale),(int)Math.round(j.optDouble("h")*scale));
                });return "{\"ok\":true}";}
                if(op.equals("releaseInfo"))return updates.info().toString();
                if(op.equals("checkUpdate")){
                    synchronized(MainActivity.this){if(checkingUpdate)return "{\"ok\":true}";checkingUpdate=true;}
                    new Thread(()->{try{updateResult=updates.check();}finally{checkingUpdate=false;}},"github-release-check").start();
                    return "{\"ok\":true}";
                }
                if(op.equals("updateState")){
                    if(checkingUpdate)return "{\"ok\":true,\"checking\":true}";
                    return updateResult==null?"{\"ok\":true,\"idle\":true}":updateResult.toString();
                }
                if(op.equals("openUpdate")){
                    String u=j.optString("url");if(!updates.allowedRelease(u))return NativeEngine.error("Not an official Android-port release URL").toString();
                    runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){Toast.makeText(MainActivity.this,"No browser available",Toast.LENGTH_SHORT).show();}});return "{\"ok\":true}";
                }
                // No arbitrary native command, filesystem browsing or untrusted web bridge is exposed.
                if(op.equals("published"))return NativeEngine.error("Not available").toString();
                JSONObject r=NativeEngine.call(j);
                if(r.optBoolean("ok")&&(op.equals("add")||op.equals("resume")||op.equals("restart")))foreground();
                return r.toString();
            }catch(Exception e){return NativeEngine.error(e.getMessage()).toString();}
        }
    }
    @Override public void onBackPressed(){if(browser!=null&&browser.handleBack())return;if(web!=null)web.evaluateJavascript("window.prismBack ? window.prismBack() : false",r->{if(!"true".equals(r))moveTaskToBack(true);});else super.onBackPressed();}
    @Override protected void onPause(){if(browser!=null)browser.pause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(browser!=null)browser.resume();}
    @Override protected void onDestroy(){if(browser!=null)browser.destroy();if(web!=null){web.removeJavascriptInterface("PrismAndroid");web.destroy();}super.onDestroy();}
}
