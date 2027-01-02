package dev.prism.mobile;

/** Strict own-repository paths; never accepts redirects, credentials or foreign hosts. */
final class UpdateManifestRules {
    private static final String PREFIX="https://github.com/";
    private static boolean clean(String s){return s!=null&&s.length()<2048&&!s.contains("..")&&!s.contains("%")&&!s.contains("\\")&&!s.contains("?")&&!s.contains("#")&&s.matches("[A-Za-z0-9._:/-]+");}
    static boolean release(String repo,String url){
        String base=PREFIX+repo+"/releases";
        return clean(url)&&(url.equals(base)||url.matches(java.util.regex.Pattern.quote(base+"/tag/")+"v?[0-9]+[.][0-9]+[.][0-9]+(?:-(?:alpha|beta|rc)[.][0-9]+)?"));
    }
    static boolean apk(String repo,String url){
        return clean(url)&&url.matches(java.util.regex.Pattern.quote(PREFIX+repo+"/releases/download/")+"v?[0-9]+[.][0-9]+[.][0-9]+(?:-(?:alpha|beta|rc)[.][0-9]+)?/[A-Za-z0-9._-]+-(?:arm64|universal)[.]apk");
    }
    static boolean matchesTag(String repo,String tag,String url,String page){
        return ReleaseVersion.parse(tag)!=null&&page.equals(PREFIX+repo+"/releases/tag/"+tag)&&url.startsWith(PREFIX+repo+"/releases/download/"+tag+"/");
    }
}
