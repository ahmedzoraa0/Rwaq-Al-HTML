package com.localpages.shelf;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.graphics.*;
import android.webkit.*;
import java.io.*;
import java.util.concurrent.*;
import org.json.*;
import java.util.*;

public class Shelf extends Application{
 static Shelf app;static SharedPreferences prefs;static volatile Catalog library=new Catalog();
 static final Http http=new Http();static final ExecutorService io=Executors.newSingleThreadExecutor();
 static final Handler main=new Handler(Looper.getMainLooper());
 public void onCreate(){super.onCreate();app=this;prefs=getSharedPreferences("shelf",MODE_PRIVATE);}
 static JSONArray roots(){try{return new JSONArray(prefs.getString("roots","[]"));}catch(Exception e){return new JSONArray();}}
 static JSONObject config(){try{return new JSONObject(prefs.getString("config","{}"));}catch(Exception e){return new JSONObject();}}
 static int port(){int p=config().optInt("port",8734);return (p<1024||p>65535)?8734:p;}
 static String route(Catalog.Doc d){return "/"+(d.root.equals(library.primary)?"":"_r/"+d.root+"/")+Uri.encode(d.path,"/");}
 static String base(){return "http://127.0.0.1:"+port();}
 static void scan(boolean full)throws Exception{Catalog next=new Catalog();next.scan(roots(),full?new Catalog():library);library=next;}
 static File thumb(String id){return new File(app.getFilesDir(),"thumb-"+id+".jpg");}
 static void toast(String s){main.post(()->android.widget.Toast.makeText(app,s,android.widget.Toast.LENGTH_LONG).show());}
 static void inset(View v){v.setOnApplyWindowInsetsListener((view,w)->{
  if(Build.VERSION.SDK_INT>=30){android.graphics.Insets z=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());view.setPadding(z.left,z.top,z.right,z.bottom);}
  else view.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());
  return w;
 });}
 static void secure(WebView v){WebSettings s=v.getSettings();s.setAllowContentAccess(false);s.setAllowFileAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setCacheMode(WebSettings.LOAD_NO_CACHE);CookieManager.getInstance().setAcceptThirdPartyCookies(v,false);}
 static WebResourceResponse error(){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",Collections.emptyMap(),new ByteArrayInputStream("الملف غير موجود".getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
 static void stopServer(){http.stop();app.stopService(new Intent(app,LocalService.class));}
}
