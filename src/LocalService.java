package com.localpages.shelf;
import android.app.*;
import android.content.*;
import android.os.*;
public class LocalService extends Service{
 static final String CH="local";
 public IBinder onBind(Intent i){return null;}
 final Runnable idle=new Runnable(){public void run(){if(!Shelf.http.running()||(Shelf.config().optBoolean("idle",true)&&Shelf.http.idle())){Shelf.http.stop();stopSelf();}else Shelf.main.postDelayed(this,60000);}};
 public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&"stop".equals(intent.getAction())){Shelf.http.stop();stopSelf();return START_NOT_STICKY;}
  try{
   NotificationManager m=getSystemService(NotificationManager.class);m.createNotificationChannel(new NotificationChannel(CH,"الخادم المحلي",NotificationManager.IMPORTANCE_LOW));
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
   PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,LocalService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
   startForeground(8734,new Notification.Builder(this,CH).setContentTitle(getString(R.string.app_name)+" · الخادم يعمل").setContentText(Shelf.base()).setSmallIcon(R.drawable.stat).setOngoing(true).setContentIntent(open).addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.stat),"إيقاف",stop).build()).build());
   Shelf.main.removeCallbacks(idle);Shelf.main.postDelayed(idle,60000);
  }catch(Exception e){Shelf.http.stop();stopSelf();Shelf.toast("تعذّر إبقاء الخادم في الخلفية، جرّب المتصفح الداخلي.");}
  return START_NOT_STICKY;
 }
 @Override public void onTimeout(int startId,int fgsType){Shelf.http.stop();stopSelf();}
 @Override public void onDestroy(){Shelf.main.removeCallbacks(idle);super.onDestroy();}
}
