package dev.prism.mobile;
public class UpdateManifestRulesTest {
    static int n=0;
    static void ok(boolean r,String label){if(!r)throw new AssertionError(label);n++;System.out.println("PASS "+label);}
    public static void main(String[] args){
        String repo="TechLearner007/Prism-Mobile",base="https://github.com/"+repo+"/releases",tag="v1.0.0-beta.4",apk=base+"/download/"+tag+"/SpectraDown-1.0.0-beta.4-arm64.apk",page=base+"/tag/"+tag;
        ok(UpdateManifestRules.release(repo,base),"manual releases page");
        ok(UpdateManifestRules.release(repo,page),"own release tag");
        ok(UpdateManifestRules.apk(repo,apk),"own ARM64 APK");
        ok(UpdateManifestRules.matchesTag(repo,tag,apk,page),"matching asset and tag");
        ok(!UpdateManifestRules.matchesTag(repo,"v1.0.0-beta.3",apk,page),"mismatched tag");
        ok(!UpdateManifestRules.apk(repo,apk.replace("TechLearner007","other")),"foreign repository rejected");
        ok(!UpdateManifestRules.apk(repo,apk.replace("github.com","github.com.evil.example")),"lookalike host rejected");
        ok(!UpdateManifestRules.apk(repo,apk.replace("https:","http:")),"HTTP rejected");
        ok(!UpdateManifestRules.apk(repo,apk+"?token=abc"),"unexpected query rejected");
        ok(!UpdateManifestRules.apk(repo,apk.replace("arm64","x86")),"wrong ABI rejected");
        ok(!UpdateManifestRules.release(repo,base+"/../../x"),"traversal rejected");
        ok(!UpdateManifestRules.release(repo,base+"%2fetc"),"encoded path rejected");
        ok(ReleaseVersion.parse("v1.0.0-beta.10").compareTo(ReleaseVersion.parse(tag))>0,"numeric beta comparison");
        System.out.println("Total "+n+" passed");
    }
}
