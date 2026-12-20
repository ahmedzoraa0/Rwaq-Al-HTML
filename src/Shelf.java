package com.localpages.shelf;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.graphics.*;

import java.io.*;
import java.util.concurrent.*;
import org.json.*;
import java.util.*;

public class Shelf extends Application{
 static Shelf app;static SharedPreferences prefs;static volatile Catalog library=new Catalog();
 static final ExecutorService io=Executors.newSingleThreadExecutor();
 static final ExecutorService images=Executors.newSingleThreadExecutor();
 static final ExecutorService editor=Executors.newSingleThreadExecutor(),analysis=Executors.newSingleThreadExecutor();
 static volatile long scanned;static volatile boolean changed;
 static final Handler main=new Handler(Looper.getMainLooper());
 public void onCreate(){super.onCreate();app=this;prefs=getSharedPreferences("shelf",MODE_PRIVATE);}
 static JSONArray roots(){try{return new JSONArray(prefs.getString("roots","[]"));}catch(Exception e){return new JSONArray();}}
 static JSONObject config(){try{return new JSONObject(prefs.getString("config","{}"));}catch(Exception e){return new JSONObject();}}
 static void scan(boolean full)throws Exception{Catalog next=new Catalog();next.scan(roots(),full?new Catalog():library);library=next;scanned=SystemClock.elapsedRealtime();}
 static void toast(String s){main.post(()->android.widget.Toast.makeText(app,s,android.widget.Toast.LENGTH_LONG).show());}
 static void inset(View v){v.setOnApplyWindowInsetsListener((view,w)->{
  if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());view.setPadding(z.left,z.top,z.right,z.bottom);}
  else view.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());
  return w;
 });}
 static void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception e){throw new IllegalArgumentException(e);}}
 static void save(JSONObject cfg){prefs.edit().putString("config",cfg.toString()).apply();}
 static String version(){try{return app.getPackageManager().getPackageInfo(app.getPackageName(),0).versionName;}catch(Exception ignored){return "";}}
}
