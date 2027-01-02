package dev.prism.mobile;
import java.net.URI;
import java.net.URLEncoder;
import java.util.*;
/** Local browser filtering; no proxy, TLS interception, or script bridge. */
public final class BrowserRules {
    private BrowserRules() {}
    static String host(String raw) {
        try {String h=new URI(raw).getHost(); return h==null?"":h.toLowerCase(Locale.ROOT).replaceAll("\\.$","");}catch(Exception e){return "";}
    }
    static boolean valid(String raw) {
        try {URI u=new URI(raw);String scheme=u.getScheme();String h=host(raw);return ("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme))&&!h.isEmpty()&&u.getRawUserInfo()==null&&!"prism.local".equals(h)&&!"capture.prism.local".equals(h)&&u.getPort()<=65535;}catch(Exception e){return false;}
    }
    static String address(String raw) {
        String s=raw==null?"":raw.trim();
        if(s.isEmpty()||s.length()>8192)return "";
        if(valid(s))return s;
        if(s.matches("(?i)^[a-z][a-z0-9+.-]*:.*")&&!s.matches("(?i)^[^/\\s]+:\\d+(?:/.*)?$"))return "";
        if(!s.contains(" ")&&!s.contains("\n")&&(s.contains(".")||s.equals("localhost"))&&valid("https://"+s))return "https://"+s;
        try{return "https://www.google.com/search?q="+URLEncoder.encode(s,"UTF-8");}catch(Exception e){return "";}
    }
    static boolean domainMatches(String host,String domain){return host.equals(domain)||host.endsWith("."+domain);}
    static Set<String> parseDomains(String raw){
        Set<String> out=new HashSet<>();
        if(raw==null)return out;
        for(String line:raw.split("[\\s,]+")){
            String s=line.trim().toLowerCase(Locale.ROOT);if(s.length()>253)continue;
            if(s.matches("[a-z0-9](?:[a-z0-9.-]*[a-z0-9])?\\.[a-z0-9-]+")&&!s.contains("..")&&out.size()<5000)out.add(s);
        }
        return out;
    }
    static boolean isBlocked(String raw,String pageHost,Set<String> domains,Set<String> allow,boolean enabled){
        if(!enabled||pageHost==null||pageHost.isEmpty())return false;
        String h=host(raw);if(h.isEmpty())return false;
        for(String a:allow)if(domainMatches(pageHost,a))return false;
        // Do not block the explicitly navigated document; this routine is for subresources.
        for(String d:domains)if(domainMatches(h,d))return true;
        String path;try{path=new URI(raw).getPath();}catch(Exception e){return false;}
        if(path==null)return false;
        path=path.toLowerCase(Locale.ROOT);
        // Narrow known advertising-script patterns. Not generic /ad or substring "ads".
        return path.matches(".*(?:/pagead/|/gampad/|/adsbygoogle\\.js|/prebid(?:\\.min)?\\.js|/amazon-adsystem/|/advertising/ads\\.js|/adserver/servead).*");
    }
}
