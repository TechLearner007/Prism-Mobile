package dev.prism.mobile;
import java.util.regex.*;
/** Numeric release and beta/RC ordering; rejects unrelated tags. */
final class ReleaseVersion implements Comparable<ReleaseVersion>{
    private final int a,b,c,stage,n;
    private ReleaseVersion(int a,int b,int c,int stage,int n){this.a=a;this.b=b;this.c=c;this.stage=stage;this.n=n;}
    static ReleaseVersion parse(String tag){
        if(tag==null)return null;Matcher m=Pattern.compile("^v?(\\d{1,6})\\.(\\d{1,6})\\.(\\d{1,6})(?:-(alpha|beta|rc)\\.(\\d{1,6}))?$").matcher(tag);
        if(!m.matches())return null;String s=m.group(4);int stage=s==null?3:s.equals("rc")?2:s.equals("beta")?1:0;
        return new ReleaseVersion(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),stage,m.group(5)==null?0:Integer.parseInt(m.group(5)));
    }
    public int compareTo(ReleaseVersion o){int[] x={a,b,c,stage,n},y={o.a,o.b,o.c,o.stage,o.n};for(int i=0;i<x.length;i++){int cmp=Integer.compare(x[i],y[i]);if(cmp!=0)return cmp;}return 0;}
}
