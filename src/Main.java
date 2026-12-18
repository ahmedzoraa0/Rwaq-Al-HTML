package com.localpages.shelf;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.ContentObserver;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.webkit.*;
import android.view.*;
import org.json.*;
import java.io.*;
import java.util.*;
import static com.localpages.shelf.Shelf.*;

public class Main extends Activity{
 WebView web; boolean ready,active,busy,again,fullNext;String pending="",retry="",retryMode="";long lastScan;
 final Runnable refresh=()->{if(active&&config().optBoolean("auto",true))scan(false);};
 final ContentObserver observer=new ContentObserver(main){public void onChange(boolean self){main.removeCallbacks(refresh);main.postDelayed(refresh,1400);}};
 static final String UI="https://library.local.invalid/";
 static final int TREE=41,ZIP=42,EXPORT=43,IMPORT=44;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);web=new WebView(this);secure(web);web.setBackgroundColor(0xff0d141c);inset(web);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    Uri u=r.getUrl();if(!"https".equals(u.getScheme())||!"library.local.invalid".equals(u.getHost()))return error();
    String p=u.getPath();
    try{
     if("/".equals(p)||"/index.html".equals(p))return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));
     if("/app.js".equals(p))return new WebResourceResponse("text/javascript","UTF-8",getAssets().open("app.js"));
     if("/style.css".equals(p))return new WebResourceResponse("text/css","UTF-8",getAssets().open("style.css"));
     if(!r.isForMainFrame()&&p.matches("/(icon|pic)/[a-f0-9]{24}")){
      String id=u.getLastPathSegment();if(p.startsWith("/pic/"))return new WebResourceResponse("image/jpeg",null,new FileInputStream(thumb(id)));
      Catalog.Doc f=library.byId.get(id);if(f!=null&&f.size<=524288&&Catalog.type(f.path).startsWith("image/"))return new WebResourceResponse(Catalog.type(f.path),null,200,"OK",Collections.singletonMap("Content-Security-Policy","default-src 'none'; style-src 'unsafe-inline'; sandbox"),f.open());
     }
    }catch(Exception ignored){}return error();
   }
   @Override public void onPageFinished(WebView v,String s){if(UI.equals(s)){ready=true;send();processPending();}}
  });
  web.addJavascriptInterface(new Bridge(),"Riwaq");setContentView(web);
  receive(getIntent());web.loadUrl(UI);scan(false);
 }
 void receive(Intent i){String token=i.getStringExtra("pin");if(token!=null&&token.matches("[a-f0-9-]{36}"))pending=prefs.getString("pin."+token,"");}
 @Override public void onConfigurationChanged(android.content.res.Configuration newConfig){super.onConfigurationChanged(newConfig);send();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);receive(i);processPending();}
 @Override protected void onResume(){super.onResume();active=true;observe();if(!busy&&System.currentTimeMillis()-lastScan>1000&&config().optBoolean("auto",true))scan(false);else send();}
 void observe(){getContentResolver().unregisterContentObserver(observer);if(!active||!config().optBoolean("auto",true))return;JSONArray a=roots();for(int i=0;i<a.length();i++)try{JSONObject j=a.getJSONObject(i);if(!j.has("uri"))continue;Uri u=Uri.parse(j.getString("uri"));getContentResolver().registerContentObserver(DocumentsContract.buildChildDocumentsUriUsingTree(u,DocumentsContract.getTreeDocumentId(u)),true,observer);}catch(Exception ignored){}}
 @Override protected void onPause(){active=false;main.removeCallbacks(refresh);getContentResolver().unregisterContentObserver(observer);super.onPause();}
 @Override public void onDestroy(){ready=false;web.removeJavascriptInterface("Riwaq");web.destroy();super.onDestroy();}
 @Override public void onBackPressed(){if(!ready){super.onBackPressed();return;}web.evaluateJavascript("back()",s->{if(!"true".equals(s))moveTaskToBack(true);});}
 void js(String f,Object val){if(ready&&!isDestroyed())web.evaluateJavascript(f+"("+String.valueOf(val).replace("\u2028","\\u2028").replace("\u2029","\\u2029")+")",null);}
 void send(){
  if(!ready||isDestroyed())return;
  try{Catalog lib=library;JSONArray a=new JSONArray();for(Catalog.Doc d:lib.pages){File t=thumb(d.id);a.put(d.json().put("thumb",t.lastModified()));}
   js("sync",new JSONObject().put("pages",a).put("roots",lib.roots).put("warnings",lib.warnings).put("cfg",config()).put("busy",busy).put("on",http.running()).put("base",base()).put("name",getString(R.string.app_name)).put("systemLight",(getResources().getConfiguration().uiMode&48)==16));
  }catch(Exception e){toast("تعذر عرض المكتبة");}
 }
 void processPending(){if(!ready||busy||pending.isEmpty())return;String id=pending;pending="";Catalog.Doc d=library.byId.get(id);if(d!=null)open(id,"internal",true);else toast("الصفحة غير متاحة. تحقق من مجلدها.");}
 void scan(boolean full){
  if(busy){again=true;fullNext|=full;return;}busy=true;send();
  io.execute(()->{try{Shelf.scan(full);}catch(Exception e){toast("تعذر فحص المجلدات");}main.post(()->{busy=false;lastScan=System.currentTimeMillis();if(isDestroyed())return;if(again){again=false;boolean next=fullNext;fullNext=false;scan(next);return;}observe();send();processPending();});});
 }
 class Bridge{
  @JavascriptInterface public void action(String cmd,String json){
   main.post(()->{if(isDestroyed())return;try{dispatch(cmd,new JSONObject(json));}catch(Exception e){toast("تعذّر تنفيذ الطلب. تأكد من توفر التطبيق أو الملف.");}});
  }
 }
 void dispatch(String cmd,JSONObject j)throws Exception{
  String id=j.optString("id");Catalog.Doc d=library.byId.get(id);
  switch(cmd){
   case "prefs":{
    int before=port();prefs.edit().putString("config",j.getJSONObject("data").toString()).apply();
    if(before!=port()){stopServer();send();}
    observe();break;
   }
   case "tree":startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION),TREE);break;
   case "zip":case "import":startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),cmd.equals("zip")?ZIP:IMPORT);break;
   case "export":startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Riwaq-backup.json"),EXPORT);break;
   case "remove":removeRoot(id);break;
   case "scan":scan(true);break;
   case "start":retry="";startLocal(()->send());break;
   case "stop":stopServer();send();break;
   case "retry":if(retry.isEmpty())startLocal(()->send());else open(retry,retryMode,false);break;
   case "browsers":browsers(j.optString("for"));break;
   case "open":open(id,j.optString("mode"),false);break;
   case "copy":{
    String v=base()+(d==null?"":route(d));getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("HTML",v));toast(http.running()?"تم نسخ الرابط":"تم النسخ. شغّل الخادم قبل استخدام الرابط.");break;
   }
   case "check":if(d!=null){Catalog current=library;io.execute(()->{try{JSONArray a=current.check(d);main.post(()->js("report",a));}catch(Exception e){main.post(()->js("report","null"));}});}break;
   case "thumb":if(d!=null){thumb(id).delete();send();}break;
   case "pin":if(d!=null)pin(d,j);break;
   case "light":boolean light=j.optBoolean("value");int bg=light?0xfff7f7f5:0xff0d141c;getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);web.setBackgroundColor(bg);getWindow().getDecorView().setSystemUiVisibility(light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);break;
  }
 }
 void pin(Catalog.Doc d,JSONObject j){
  ShortcutManager manager=getSystemService(ShortcutManager.class);
  if(!manager.isRequestPinShortcutSupported()){toast("واجهة الهاتف لا تدعم إضافة اختصارات من التطبيق.");return;}
  String token=UUID.randomUUID().toString();prefs.edit().putString("pin."+token,d.id).apply();
  Intent i=new Intent(this,Launch.class).setAction(Intent.ACTION_VIEW).putExtra("pin",token);
  Icon icon=Icon.createWithResource(this,R.mipmap.ic_launcher);
  try{
   String image=j.optString("png");if(image.length()<200000&&image.contains(",")){byte[] bytes=android.util.Base64.decode(image.substring(image.indexOf(',')+1),0);Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(b!=null)icon=Icon.createWithBitmap(b);}
  }catch(Exception ignored){}
  ShortcutInfo info=new ShortcutInfo.Builder(this,"html-"+d.id).setShortLabel(j.optString("title",d.path)).setIcon(icon).setIntent(i).build();
  if(!manager.requestPinShortcut(info,null))toast("تعذرت إضافة الاختصار");
 }
 void removeRoot(String id)throws Exception{
  JSONArray a=roots();
  for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);if(!id.equals(r.getString("id")))continue;
   a.remove(i);prefs.edit().putString("roots",a.toString()).apply();
   stopServer();
   if(r.has("uri"))try{getContentResolver().releasePersistableUriPermission(Uri.parse(r.getString("uri")),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
   else io.execute(()->Catalog.delete(new File(getFilesDir(),"imports/"+id)));
   for(Catalog.Doc f:library.pages)if(f.root.equals(id))thumb(f.id).delete();scan(false);break;
  }
 }
 void addRoot(JSONObject j)throws Exception{
  JSONArray a=roots();for(int i=0;i<a.length();i++)if(a.getJSONObject(i).getString("id").equals(j.getString("id"))){toast("المجلد موجود، تم تجديد الإذن.");scan(true);return;}
  a.put(j);prefs.edit().putString("roots",a.toString()).apply();scan(false);
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);if(req==91&&res==RESULT_OK&&data!=null){open(data.getStringExtra("id"),data.getStringExtra("mode"),false);return;}if(res!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();
  try{
   if(req==TREE){
    getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
    String path=DocumentsContract.getTreeDocumentId(u),label=Catalog.name(path.replace(':','/'));
    addRoot(new JSONObject().put("id",Catalog.id(u.toString())).put("uri",u.toString()).put("label",label.isEmpty()?"الرئيسي":label));return;
   }
   if(req==ZIP)toast("جارٍ استيراد المشروع…");
   io.execute(()->{try{
    if(req==ZIP){
     String label="مشروع ZIP";
     try(android.database.Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())label=c.getString(0);}
     File stage=new File(getFilesDir(),"imports/stage-"+UUID.randomUUID());
     java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
     try(InputStream in=new java.security.DigestInputStream(getContentResolver().openInputStream(u),md)){Catalog.unpack(in,stage);}
     String key=Catalog.id("zip:"+android.util.Base64.encodeToString(md.digest(),android.util.Base64.NO_WRAP));
     File dest=new File(getFilesDir(),"imports/"+key);
     if(dest.isDirectory())Catalog.delete(stage);else if(!stage.renameTo(dest)){Catalog.delete(stage);throw new IOException();}
     JSONObject r=new JSONObject().put("id",key).put("label",label).put("zip",true);
     main.post(()->{try{addRoot(r);}catch(Exception e){toast("تعذر تسجيل المشروع");}});
    }else if(req==EXPORT){
     JSONObject backup=new JSONObject().put("riwaq",1).put("config",config());
     try(OutputStream out=getContentResolver().openOutputStream(u,"wt")){out.write(backup.toString(2).getBytes("UTF-8"));}toast("تم تصدير إعدادات المكتبة");
    }else if(req==IMPORT){
     JSONObject backup=new JSONObject(Catalog.str(getContentResolver().openInputStream(u),4*1024*1024));if(backup.getInt("riwaq")!=1)throw new IOException();
     JSONObject cfg=backup.getJSONObject("config");if(cfg.optJSONObject("meta")==null)throw new IOException();
     main.post(()->{stopServer();prefs.edit().putString("config",cfg.toString()).apply();observe();send();toast("تمت استعادة الإعدادات والتسميات");});
    }
   }catch(Exception e){toast(req==ZIP?"تعذّر الاستيراد. اختر ZIP سليمًا فيه صفحات HTML وحجمه بعد الفك أقل من ٥١٢ ميجابايت.":"تعذرت قراءة أو كتابة النسخة الاحتياطية.");}});
  }catch(Exception e){toast("تعذر الاحتفاظ بإذن المجلد. أعد اختياره.");}
 }
 Intent link(String url){return new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE);}
 Map<String,String> browserList(){
  Map<String,String> out=new LinkedHashMap<>();PackageManager pm=getPackageManager();
  for(ResolveInfo r:pm.queryIntentActivities(link(base()+"/"),PackageManager.MATCH_DEFAULT_ONLY)){String key=r.activityInfo.packageName;if(r.activityInfo.exported&&!key.equals(getPackageName()))out.put(key,r.loadLabel(pm).toString());}return out;
 }
 void browsers(String target)throws Exception{JSONArray a=new JSONArray();for(Map.Entry<String,String> e:browserList().entrySet())a.put(new JSONObject().put("pkg",e.getKey()).put("name",e.getValue()));js("browsers",new JSONObject().put("target",target).put("apps",a));}
 void startLocal(Runnable then){
  int p=port();io.execute(()->{try{http.start(p);main.post(()->{
   if(isDestroyed()||port()!=p){http.stop();return;}
   try{startForegroundService(new Intent(this,LocalService.class));then.run();if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!prefs.getBoolean("asked",false)){prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},70);}}
   catch(Exception ex){http.stop();send();toast("تعذر تشغيل الخدمة. جرّب المتصفح الداخلي.");}
  });}catch(IOException e){main.post(()->{send();js("portError",p);});}});
 }
 void open(String id,String mode,boolean shortcut){
  Catalog.Doc d=library.byId.get(id);if(d==null||!d.html()){toast("الصفحة غير متاحة، حدّث القائمة.");return;}
  if("internal".equals(mode)){
   startActivityForResult(new Intent(this,Viewer.class).putExtra("id",id).putExtra("full",shortcut||config().optBoolean("full",false)),91);js("opened",JSONObject.quote(id));return;
  }
  if((mode.equals("default")||mode.equals("ask"))&&browserList().isEmpty()){toast("لم يُعثر على متصفح خارجي. اختَر المتصفح الداخلي.");return;}
  if(!mode.equals("default")&&!mode.equals("ask")&&!browserList().containsKey(mode)){toast("المتصفح المختار لم يعد متاحًا، اختَر متصفحًا آخر.");return;}
  retry=id;retryMode=mode;
  startLocal(()->{
   Intent view=link(base()+route(d));
   if("ask".equals(mode)){
    view=Intent.createChooser(view,"فتح باستخدام");
   }else if(!"default".equals(mode)){
    view.setPackage(mode);
   }
   try{startActivity(view);js("opened",JSONObject.quote(id));retry="";}catch(Exception e){toast("تعذّر فتح المتصفح. اختَر المتصفح الداخلي أو متصفحًا آخر.");}send();
  });
 }
}
