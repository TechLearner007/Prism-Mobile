package dev.prism.mobile;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONObject;

/** Remote web content stays in a separate bridge-free WebView. The trusted local shell owns controls. */
final class BrowserPanel {
    private final MainActivity activity;
    private final FrameLayout parent;
    private final android.content.SharedPreferences prefs;
    private WebView view;
    private volatile String url="", title="", pageHost="";
    private volatile boolean loading=false, enabled=false, blocking=true, back=false, forward=false;
    private final AtomicInteger blocked=new AtomicInteger();
    private final Set<String> builtIn;
    private volatile Set<String> domains, allow;
    private volatile String custom;
    private boolean laidOut=false;
    BrowserPanel(MainActivity a,FrameLayout p){
        activity=a;parent=p;prefs=a.getSharedPreferences("prism-browser",Context.MODE_PRIVATE);
        Set<String> base=new HashSet<>();
        try(InputStream in=a.getAssets().open("block-domains.txt");BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)base.addAll(BrowserRules.parseDomains(line));}catch(Exception ignored){}
        builtIn=Collections.unmodifiableSet(base);custom=prefs.getString("customDomains","");setCustom(custom,false);
        allow=new HashSet<>(prefs.getStringSet("allowSites",Collections.emptySet()));
    }
    void config(boolean enable,boolean block){
        boolean changed=blocking!=block;blocking=block;enabled=enable;
        if(!enabled){destroy();return;}
        if(changed&&view!=null&&!url.isEmpty())view.reload();
    }
    private void ensure(){
        if(view!=null||!enabled)return;
        view=new WebView(activity);
        view.setFocusable(true);view.setFocusableInTouchMode(true);
        view.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN&&!v.hasFocus())v.requestFocus();
            return false;
        });
        view.setBackgroundColor(Color.TRANSPARENT);view.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings w=view.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);
        w.setAllowFileAccess(false);w.setAllowContentAccess(false);
        w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);w.setJavaScriptCanOpenWindowsAutomatically(false);
        w.setSupportMultipleWindows(true);
        if(Build.VERSION.SDK_INT>=26)w.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,false);
        view.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,android.os.Message result){return false;}
            @Override public void onPermissionRequest(PermissionRequest r){r.deny();}
            @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback c){c.invoke(origin,false,false);}
            @Override public void onReceivedTitle(WebView v,String t){title=t==null?"":t;}
        });
        view.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){String link=r.getUrl().toString();if(TorrentEngine.magnet(link)){if(r.isForMainFrame()&&r.hasGesture())offerDownload(link);return true;}return !BrowserRules.valid(link);}
            @Override public boolean shouldOverrideUrlLoading(WebView v,String s){if(TorrentEngine.magnet(s)){offerDownload(s);return true;}return !BrowserRules.valid(s);}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                String u=r.getUrl().toString();
                if("prism.local".equals(BrowserRules.host(u))||"capture.prism.local".equals(BrowserRules.host(u)))return denied();
                if(r.isForMainFrame())return null;
                if(BrowserRules.isBlocked(u,pageHost,domains,allow,blocking)){blocked.incrementAndGet();return denied();}
                return null;
            }
            @Override public void onPageStarted(WebView v,String u,android.graphics.Bitmap icon){if("about:blank".equals(u))return;url=u;pageHost=BrowserRules.host(u);loading=true;blocked.set(0);title="";updateNavigation();}
            @Override public void onPageFinished(WebView v,String u){if("about:blank".equals(u))return;url=u;pageHost=BrowserRules.host(u);loading=false;updateNavigation();if(blocking&&!siteAllowed())cosmetic(v);}
            @Override public void onReceivedSslError(WebView v,SslErrorHandler handler,android.net.http.SslError error){handler.cancel();loading=false;}
            @Override public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError e){if(req.isForMainFrame())loading=false;}
        });
        view.setDownloadListener((u,ua,disposition,mime,len)->offerDownload(u));
        view.setOnLongClickListener(v->{
            WebView.HitTestResult hit=view.getHitTestResult();
            if(hit==null)return false;String link=hit.getExtra();
            if(!BrowserRules.valid(link)&&!TorrentEngine.magnet(link))return false;
            if(hit.getType()!=WebView.HitTestResult.SRC_ANCHOR_TYPE&&hit.getType()!=WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE&&hit.getType()!=WebView.HitTestResult.IMAGE_TYPE)return false;
            new AlertDialog.Builder(activity).setTitle("Link options").setItems(new String[]{"Review download in SpectraDown","Copy link","Open link here"},(d,i)->{if(i==0)offerDownload(link);else if(i==1){ClipboardManager c=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);c.setPrimaryClip(ClipData.newPlainText("Link",link));}else if(TorrentEngine.magnet(link))offerDownload(link);else navigate(link);}).show();return true;
        });
        view.setVisibility(View.GONE);parent.addView(view,new FrameLayout.LayoutParams(1,1));
    }
    private static WebResourceResponse denied(){return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
    // Conservative ad slots only; no extraction, credentials or network interception.
    private void cosmetic(WebView v){
        String css="ins.adsbygoogle,[data-ad-client],[data-ad-slot],[data-google-query-id],iframe[src*=doubleclick],iframe[src*=googlesyndication],#taboola-below-article-thumbnails,.OUTBRAIN{display:none!important}";
        v.evaluateJavascript("(function(){if(!document.getElementById('prism-ad-style')){var s=document.createElement('style');s.id='prism-ad-style';s.textContent="+JSONObject.quote(css)+";(document.head||document.documentElement).appendChild(s)}})()",null);
    }
    void navigate(String raw){
        if(!enabled)return;String u=BrowserRules.address(raw);if(u.isEmpty())return;ensure();url=u;pageHost=BrowserRules.host(u);loading=true;blocked.set(0);view.loadUrl(u);
    }
    void action(String op){
        if(!enabled)return;
        if("home".equals(op)){if(view!=null){view.stopLoading();view.loadUrl("about:blank");}url="";title="";pageHost="";blocked.set(0);loading=false;back=false;forward=false;hide();return;}
        if(view==null)return;
        if("back".equals(op)&&view.canGoBack())view.goBack();
        else if("forward".equals(op)&&view.canGoForward())view.goForward();
        else if("reload".equals(op))view.reload();
        else if("stop".equals(op)){view.stopLoading();loading=false;}
        else if("capture".equals(op))offerDownload(url);
        else if("toggleSite".equals(op)&&!pageHost.isEmpty()){
            Set<String> next=new HashSet<>(allow);boolean permitted=siteAllowed();if(permitted){for(String a:new HashSet<>(next))if(BrowserRules.domainMatches(pageHost,a))next.remove(a);}else next.add(pageHost);
            allow=next;prefs.edit().putStringSet("allowSites",next).apply();view.reload();
        }
    }
    private void offerDownload(String u){
        if(!enabled)return;
        if(u==null||(!BrowserRules.valid(u)&&!TorrentEngine.magnet(u))){new AlertDialog.Builder(activity).setTitle("Unsupported download").setMessage("This browser link is not a direct HTTP(S) URL. Blob, data, authenticated POST requests and protected streams need their own browser workflow.").setPositiveButton("OK",null).show();return;}
        new AlertDialog.Builder(activity).setTitle("Review in SpectraDown").setMessage(TorrentEngine.magnet(u)?"Review this magnet link in SpectraDown? Torrent peers can see your IP and exchange data.":"Send this direct URL to the download manager? Browser cookies and login sessions are not transferred.").setNegativeButton("Cancel",null).setPositiveButton("Review",(d,w)->{hide();activity.browserDownload(u);}).show();
    }
    void setCustom(String raw,boolean reload){custom=raw==null?"":raw.substring(0,Math.min(raw.length(),65536));Set<String> next=new HashSet<>(builtIn);next.addAll(BrowserRules.parseDomains(custom));domains=Collections.unmodifiableSet(next);prefs.edit().putString("customDomains",custom).apply();if(reload&&view!=null&&!url.isEmpty())view.reload();}
    void clearData(){
        if(view!=null){view.stopLoading();view.clearHistory();view.clearCache(true);}
        CookieManager.getInstance().removeAllCookies(null);CookieManager.getInstance().flush();
        action("home");
    }
    private boolean siteAllowed(){for(String a:allow)if(BrowserRules.domainMatches(pageHost,a))return true;return false;}
    private void updateNavigation(){if(view!=null){back=view.canGoBack();forward=view.canGoForward();}}
    JSONObject state(){
        JSONObject o=new JSONObject();try{o.put("ok",true).put("url",url).put("title",title).put("loading",loading).put("back",back).put("forward",forward).put("blocked",blocked.get()).put("blocking",blocking).put("siteAllowed",siteAllowed()).put("domainCount",domains.size()).put("custom",custom);}catch(Exception e){}return o;
    }
    void layout(boolean visible,int x,int y,int width,int height){
        if(!visible||!enabled||url.isEmpty()||view==null||width<=0){hide();return;}
        if(height<=0){if(view.hasFocus()&&view.getVisibility()==View.VISIBLE)return;hide();return;}
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(width,height);p.leftMargin=x;p.topMargin=y;
        ViewGroup.LayoutParams old=view.getLayoutParams();
        if(!(old instanceof FrameLayout.LayoutParams)||old.width!=width||old.height!=height||((FrameLayout.LayoutParams)old).leftMargin!=x||((FrameLayout.LayoutParams)old).topMargin!=y)view.setLayoutParams(p);
        if(view.getVisibility()!=View.VISIBLE){view.setVisibility(View.VISIBLE);view.onResume();}
        laidOut=true;
    }
    void hide(){if(view!=null&&view.getVisibility()==View.VISIBLE){view.clearFocus();view.setVisibility(View.GONE);view.onPause();activity.restoreShellFocus();}laidOut=false;}
    boolean handleBack(){if(view!=null&&laidOut&&view.canGoBack()){view.goBack();return true;}return false;}
    void pause(){if(view!=null)view.onPause();}
    void resume(){if(view!=null&&laidOut)view.onResume();}
    void destroy(){if(view!=null){view.stopLoading();parent.removeView(view);view.destroy();view=null;}url="";title="";pageHost="";loading=false;back=false;forward=false;blocked.set(0);laidOut=false;}
}
