export function formatBytes(n?: number|null,digits=1){if(n==null||!Number.isFinite(n))return "—";if(n<1024)return Math.round(n)+" B";let v=n,i=0;const units=["B","KB","MB","GB","TB"];while(v>=1024&&i<4){v/=1024;i++;}return v.toFixed(v>=100?0:digits)+" "+units[i];}
export const formatSpeed=(n?:number|null)=>formatBytes(n??0)+"/s";
export function formatDuration(n?:number|null){if(n==null||!Number.isFinite(n))return "—";let s=Math.max(0,Math.round(n));if(s<60)return s+"s";let m=Math.floor(s/60);if(m<60)return m+"m "+s%60+"s";return Math.floor(m/60)+"h "+m%60+"m";}
