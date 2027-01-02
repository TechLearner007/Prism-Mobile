package dev.prism.mobile;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.webkit.MimeTypeMap;
import java.io.*;
import org.json.*;
import java.util.concurrent.*;

public final class TransferService extends Service {
    static final String CHANNEL="prism-transfers";static final int NOTE=83;
    private final ScheduledExecutorService executor=Executors.newSingleThreadScheduledExecutor();
    private PowerManager.WakeLock lock;
    private boolean started=false;
    private int idleTicks=0;
    @Override public void onCreate(){
        super.onCreate();NativeEngine.ensure(this);
        NotificationManager manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"SpectraDown downloads",NotificationManager.IMPORTANCE_LOW));
        PowerManager power=getSystemService(PowerManager.class);lock=power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PrismMobile:transfer");lock.setReferenceCounted(false);
    }
    private Notification notification(String title,String detail,int percent){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent pause=PendingIntent.getService(this,1,new Intent(this,TransferService.class).setAction("pause"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.spectradown_notification).setContentTitle(title).setContentText(detail).setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true).addAction(android.R.drawable.ic_media_pause,"Pause all",pause);
        if(percent>=0)b.setProgress(100,percent,false);else b.setProgress(0,0,true);return b.build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(Build.VERSION.SDK_INT>=29)startForeground(NOTE,notification("SpectraDown","Managing downloads",-1),ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else startForeground(NOTE,notification("SpectraDown","Managing downloads",-1));
        if(intent!=null&&"pause".equals(intent.getAction()))NativeEngine.call(NativeEngine.op("pauseAll"));
        idleTicks=0;
        if(!started){started=true;lock.acquire(6*60*60*1000L);executor.scheduleWithFixedDelay(this::tick,0,1,TimeUnit.SECONDS);}
        return START_NOT_STICKY;
    }
    private void tick(){
        try{
            JSONObject list=NativeEngine.call(NativeEngine.op("list"));JSONArray jobs=list.optJSONArray("jobs");if(jobs==null)return;
            int active=list.optInt("active"),queued=list.optInt("queued");long speed=0,total=0,got=0;boolean unknown=false;
            String title=active+" active • "+queued+" queued";
            for(int i=0;i<jobs.length();i++){
                JSONObject j=jobs.optJSONObject(i);if(j==null)continue;
                String status=j.optString("status");
                if(status.equals("completed")&&j.isNull("uri"))StorageAccess.publish(this,j);
                if(status.equals("downloading")||status.equals("probing")||status.equals("pausing")||status.equals("finalizing")){
                    speed+=j.optLong("speed");got+=j.optLong("downloaded");
                    if(j.isNull("total"))unknown=true;else total+=j.optLong("total");}
            }
            if(active==0&&queued==0){if(++idleTicks>=2){stopSelf();return;}}else idleTicks=0;
            int pct=(total>0&&!unknown)?(int)Math.min(100,got*100.0/total):-1;
            getSystemService(NotificationManager.class).notify(NOTE,notification(title,String.format(java.util.Locale.US,"%.2f MB/s • SpectraDown",speed/1048576.0),pct));
        }catch(Throwable ignored){}
    }
    @Override public void onTimeout(int startId,int fgsType){NativeEngine.call(NativeEngine.op("pauseAll"));stopSelf();}
    @Override public android.os.IBinder onBind(Intent i){return null;}
    @Override public void onDestroy(){executor.shutdownNow();if(lock!=null&&lock.isHeld())lock.release();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
