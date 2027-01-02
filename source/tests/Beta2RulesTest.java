package dev.prism.mobile;
import java.nio.file.*;
import java.util.*;
public class Beta2RulesTest {
 static int passes=0;
 static void ok(boolean value,String name){if(!value)throw new AssertionError(name);passes++;System.out.println("PASS "+name);}
 public static void main(String[] args)throws Exception{
  Set<String> rules=BrowserRules.parseDomains(new String(Files.readAllBytes(Paths.get(args[0])),java.nio.charset.StandardCharsets.UTF_8));
  ok(rules.size()>=200,"bundled advertising and tracking host rules");
  ok(BrowserRules.isBlocked("https://ad.doubleclick.net/pagead/ads","example.com",rules,Collections.emptySet(),true),"subdomain advertising filter");
  ok(BrowserRules.isBlocked("https://cdn.example.com/js/prebid.min.js","example.com",rules,Collections.emptySet(),true),"advertising script filter");
  ok(!BrowserRules.isBlocked("https://example.com/readme/adapter.zip","example.com",rules,Collections.emptySet(),true),"do not block normal downloads by a substring");
  ok(!BrowserRules.isBlocked("https://notdoubleclick.net/a","example.com",rules,Collections.emptySet(),true),"correct suffix matching");
  ok(!BrowserRules.isBlocked("https://ad.doubleclick.net/x","news.example.com",rules,Collections.singleton("example.com"),true),"per-site exception covers subdomains");
  ok(!BrowserRules.isBlocked("https://ad.doubleclick.net/x","example.com",rules,Collections.emptySet(),false),"global off disables blocking");
  ok(BrowserRules.parseDomains("ads.test.com\nBAD:443\nhttps://test.org\n ads.test.com\n").equals(Collections.singleton("ads.test.com")),"custom host validation and deduplication");
  ok(BrowserRules.address("example.org/file.zip").equals("https://example.org/file.zip"),"address normalization");
  ok(BrowserRules.address("android release") .startsWith("https://www.google.com/search?q="),"Google search encoding");
  ok(BrowserRules.valid("https://example.org/file.zip?token=a%2Bb&part=2#frag"),"signed URL preserved");
  for(String u:Arrays.asList("javascript:alert(1)","file:///data/local","content://media/","intent://app","data:text/html,x","https://prism.local/index.html","https://capture.prism.local/","https://user:password@example.org/"))ok(!BrowserRules.valid(u),"reject unsafe or app-private navigation: "+u.split(":")[0]);
  ok(ReleaseVersion.parse("v1.0.0-beta.10").compareTo(ReleaseVersion.parse("1.0.0-beta.2"))>0,"numeric beta ordering");
  ok(ReleaseVersion.parse("1.0.0").compareTo(ReleaseVersion.parse("1.0.0-beta.99"))>0,"stable newer than beta");
  ok(ReleaseVersion.parse("1.1.0-alpha.1").compareTo(ReleaseVersion.parse("1.0.9"))>0,"minor version ordering");
  ok(ReleaseVersion.parse("upstream-prism") == null,"reject unrelated release tags");
  System.out.println("Total "+passes+" passed; "+rules.size()+" unique host rules");
 }
}
