package com.localpages.shelf;

import android.content.Intent;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import static com.localpages.shelf.Shelf.*;

/** All state changes happen on the main thread. Network and package checks have their own worker. */
final class Updates {
 static final int PERMISSION=91;
 private static final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static final long INTERVAL=4*60*60*1000L;
 private static Main screen;
 private static Release offer;
 private static long nextCheck;
 private static boolean checking,manual,downloading,ready,installRequested;
 private static int percent;
 private static final String PENDING="install.pending";
 private static final Runnable timed=()->check(false);

 static void resume(Main owner){
  screen=owner;
  if(resumePermission())return;
  render();
  if(installRequested){install();return;}
  if(manual&&!checking){manual=false;details();}
  check(false);
 }
 static void pause(Main owner){
  if(screen==owner){screen=null;main.removeCallbacks(timed);}
 }
 private static void schedule(){
  main.removeCallbacks(timed);
  if(screen!=null)main.postDelayed(timed,Math.max(1000,nextCheck-SystemClock.elapsedRealtime()));
 }
 private static void render(){
  if(screen==null)return;
  String label=null;
  if(downloading)label=percent==100?"جارٍ التحقق من التحديث…":"جارٍ تنزيل التحديث  ·  "+percent+"٪";
  else if(offer!=null)label=(ready?"تثبيت الإصدار ":"تحديث متاح  ·  ")+offer.version+(ready?"":"  ·  عرض");
  else if(checking&&manual)label="جارٍ البحث عن تحديثات…";
  screen.update.setVisibility(label==null?View.GONE:View.VISIBLE);
  screen.update.setText(label);
  screen.update.setEnabled(!checking&&!downloading);
 }
 static void check(boolean user){
  if(screen==null)return;
  if(!"com.localpages.shelf".equals(app.getPackageName())){
   if(user)toast("التحديث متاح في النسخة الرسمية فقط.");
   return;
  }
  if(downloading){if(user)toast("يجري تجهيز التحديث");return;}
  if(!user&&SystemClock.elapsedRealtime()<nextCheck){schedule();return;}
  manual|=user;
  if(checking){render();return;}
  checking=true;render();
  worker.execute(()->{
   try{
    Release r=GitHub.latest(version());
    main.post(()->complete(r,true));
   }catch(Exception e){main.post(()->complete(null,false));}
  });
 }
 private static void complete(Release result,boolean ok){
  checking=false;
  nextCheck=SystemClock.elapsedRealtime()+(ok?INTERVAL:15*60*1000L);
  if(ok){
   if(result==null||offer==null||!result.digest.equals(offer.digest)){
    ready=false;
    if(result==null||offer!=null)UpdateProvider.apk().delete();
   }
   offer=result;
  }
  schedule();render();
  if(!manual)return;
  if(!ok){manual=false;toast("تعذّر فحص التحديثات. تحقق من الاتصال أو أعد المحاولة لاحقًا.");}
  else if(result==null){manual=false;toast("لديك أحدث إصدار  ·  "+version());}
  else if(screen!=null){manual=false;details();}
 }
 static void details(){
  Release r=offer;
  if(screen==null||r==null||downloading||checking)return;
  String size=String.format(Locale.US,"%.1f",r.size/1048576.0);
  String info="إصدارك الحالي "+version()+"\nالإصدار الجديد "+r.version+"  ·  "+size+" م.ب\n\n"
   +"سيطلب أندرويد تأكيد التثبيت. لن تحتاج إلى حذف التطبيق.";
  screen.show(screen.dialog("تحديث رواق الـHTML").setMessage(info)
   .setNegativeButton("لاحقًا",null)
   .setPositiveButton(ready?"تثبيت":"تنزيل وتثبيت",(d,i)->{if(offer==r)prepare(r,false);}));
 }
 private static void prepare(Release r,boolean cachedOnly){
  if(screen==null||downloading||checking)return;
  downloading=true;percent=ready?100:0;render();
  worker.execute(()->{
   File dst=UpdateProvider.apk(),part=new File(app.getCacheDir(),"download.apk");
   try{
    boolean cached=false;
    if(dst.isFile()){
     try(FileInputStream in=new FileInputStream(dst)){
      r.transfer(in,new OutputStream(){
       public void write(int b){}
       public void write(byte[] b,int off,int len){}
      },p->{});cached=true;
     }catch(Exception invalid){dst.delete();}
    }
    if(!cached){
     if(cachedOnly)throw new IOException();
     GitHub.download(r,part,p->main.post(()->{percent=p;render();}));
     verify(part,r);
     if(!part.renameTo(dst))throw new IOException();
    }else verify(dst,r);
    main.post(()->{downloading=false;ready=true;installRequested=true;render();install();});
   }catch(Exception e){
    dst.delete();
    main.post(()->{
     downloading=false;ready=false;render();schedule();
     toast("تعذّر تنزيل التحديث أو التحقق منه. لم يتم التثبيت. اضغط على التحديث للمحاولة مجددًا.");
    });
   }finally{part.delete();}
  });
 }
 private static long code(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
 private static Signature[] signers(PackageInfo p){
  return Build.VERSION.SDK_INT>=28?p.signingInfo.getApkContentsSigners():p.signatures;
 }
 private static void verify(File apk,Release r)throws Exception{
  PackageManager pm=app.getPackageManager();
  int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
  PackageInfo current=pm.getPackageInfo(app.getPackageName(),flags);
  PackageInfo candidate=pm.getPackageArchiveInfo(apk.getPath(),flags);
  if(candidate==null||!current.packageName.equals(candidate.packageName)||!r.version.equals(candidate.versionName)
     ||code(candidate)<=code(current)||!Release.newer(r.version,current.versionName)
     ||candidate.applicationInfo.minSdkVersion>Build.VERSION.SDK_INT)throw new IOException();
  Signature[] trusted=signers(current),actual=signers(candidate);
  if(trusted==null||trusted.length==0||!Arrays.equals(trusted,actual))throw new IOException();
 }
 private static void install(){
  if(screen==null)return;
  installRequested=false;schedule();
  try{
   if(!app.getPackageManager().canRequestPackageInstalls()){
    screen.show(screen.dialog("السماح بتحديث رواق").setMessage("فعّل «السماح من هذا المصدر» لرواق في إعدادات أندرويد، ثم ارجع لتأكيد التثبيت.")
     .setPositiveButton("فتح الإعدادات",(d,i)->{
      if(screen==null)return;
      try{
       // Android can kill this process immediately when the user grants this permission.
       String pending=System.currentTimeMillis()+"|"+offer.version+"|"+offer.size+"|"+offer.digest;
       prefs.edit().putString(PENDING,pending).apply();
       screen.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:"+app.getPackageName())),PERMISSION);
      }catch(RuntimeException e){prefs.edit().remove(PENDING).apply();toast("افتح إعدادات الهاتف واسمح لرواق بتثبيت التطبيقات.");}
     }));
    return;
   }
   screen.startActivity(new Intent(Intent.ACTION_VIEW)
    .setDataAndType(UpdateProvider.uri(),"application/vnd.android.package-archive")
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }catch(RuntimeException e){toast("تعذّر فتح مثبّت أندرويد. راجع إذن التثبيت ثم حاول مجددًا.");}
 }
 private static boolean resumePermission(){
  String pending=prefs.getString(PENDING,null);
  if(pending==null||screen==null)return false;
  prefs.edit().remove(PENDING).apply();
  try{
   String[] parts=pending.split("[|]");
   long age=System.currentTimeMillis()-Long.parseLong(parts[0]);
   if(age<0||age>600000||!Release.newer(parts[1],version())||!UpdateProvider.apk().isFile())return false;
   String name="Riwaq-"+parts[1]+".apk";
   String url="https://github.com/"+Release.REPO+"/releases/download/"+parts[1]+"/"+name;
   offer=new Release(parts[1],name,url,Long.parseLong(parts[2]),"sha256:"+parts[3]);
   ready=true;nextCheck=SystemClock.elapsedRealtime()+INTERVAL;
   render();schedule();
   if(app.getPackageManager().canRequestPackageInstalls())prepare(offer,true);
   else toast("التحديث جاهز. يمكنك السماح بالتثبيت لاحقًا.");
   return true;
  }catch(Exception invalid){return false;}
 }
}
