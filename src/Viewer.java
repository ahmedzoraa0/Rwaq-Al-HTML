package com.localpages.shelf;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static com.localpages.shelf.Shelf.*;
public class Viewer extends Activity {
 WebView web;LinearLayout bar,layout;TextView title; Catalog.Doc doc;boolean full,loaded;String host,initial;
 ValueCallback<Uri[]> choose;
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 TextView btn(String s,String label,View.OnClickListener cb){
  TextView t=new TextView(this);t.setText(s);t.setContentDescription(label);t.setGravity(Gravity.CENTER);t.setTextColor(0xffefbd68);t.setTextSize(23);t.setOnClickListener(cb);bar.addView(t,dp(46),dp(50));return t;
 }
 void fullscreen(boolean value){
  full=value;bar.setVisibility(full?View.GONE:View.VISIBLE);
  getWindow().getDecorView().setSystemUiVisibility(full?View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION:0);layout.requestApplyInsets();
 }
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);doc=library.byId.get(getIntent().getStringExtra("id"));if(doc==null){toast("افتح الصفحة من المكتبة مجددًا.");finish();return;}
  layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);inset(layout);bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);layout.addView(bar,-1,dp(52));
  btn("×","إغلاق",v->finish());title=new TextView(this);title.setTextColor(Color.WHITE);title.setTextSize(15);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setText(doc.title.isEmpty()?Catalog.name(doc.path):doc.title);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  btn("↻","تحديث الصفحة",v->web.reload());btn("⛶","ملء الشاشة",v->{fullscreen(true);toast("للخروج من ملء الشاشة اضغط رجوع");});
  btn("⋮","خيارات",v->new AlertDialog.Builder(this).setItems(new String[]{"فتح في المتصفح الافتراضي","اختيار متصفح آخر","الصفحة الأولى","حفظ معاينة للمكتبة"},(dlg,pos)->{if(pos==2)web.loadUrl(initial);else if(pos==3){capture(true);}else{Intent res=new Intent().putExtra("id",doc.id).putExtra("mode",pos==0?"default":"ask");setResult(RESULT_OK,res);finish();}}).show());
  web=new WebView(this);secure(web);WebSettings settings=web.getSettings();settings.setUseWideViewPort(true);settings.setLoadWithOverviewMode(true);settings.setBuiltInZoomControls(true);settings.setDisplayZoomControls(false);settings.setBlockNetworkLoads(true);
  layout.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(layout);
  String bucket=doc.path.contains("/")?doc.path.substring(0,doc.path.indexOf('/')):doc.path;
  host="p"+Catalog.id(doc.root+"/"+bucket)+".riwaq.invalid";initial="https://"+host+"/"+Uri.encode(doc.path,"/");
  web.setWebViewClient(new WebViewClient(){
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
    Uri u=req.getUrl();if(!"https".equals(u.getScheme())||!host.equals(u.getHost()))return error();
    try{
     String path=u.getPath().substring(1);Catalog.Doc f=library.files.get(doc.root+"/"+path);
     if(f==null)f=library.files.get(doc.root+"/"+path+(path.endsWith("/")?"":"/")+"index.html");
     if(f==null)return error();String type=Catalog.type(f.path);
     Map<String,String> h=new HashMap<>();h.put("Cache-Control","no-store");h.put("X-Content-Type-Options","nosniff");
     h.put("Content-Security-Policy","connect-src 'self' blob: data:; worker-src 'none'; object-src 'none'; frame-src 'self' data: blob:; form-action 'self'");
     long[] r=Http.bounds(req.getRequestHeaders().get("Range"),f.size);if(r==null)return error();
     InputStream stream=f.open();if(f.size>=0){h.put("Accept-Ranges","bytes");h.put("Content-Length",""+(r[1]-r[0]+1));}
     if(r[2]==1){Http.advance(stream,r[0]);h.put("Content-Range","bytes "+r[0]+"-"+r[1]+"/"+f.size);stream=new Limited(stream,r[1]-r[0]+1);}
     return new WebResourceResponse(type,type.startsWith("text/")?"UTF-8":null,r[2]==1?206:200,r[2]==1?"Partial Content":"OK",h,stream);
    }catch(Exception e){return error();}
   }
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
    Uri uri=r.getUrl();if(host.equals(uri.getHost())&&"https".equals(uri.getScheme()))return false;
    if(r.hasGesture()&&r.isForMainFrame()&&("https".equals(uri.getScheme())||"http".equals(uri.getScheme())))new AlertDialog.Builder(Viewer.this).setMessage("فتح الرابط خارج التطبيق؟\n"+uri).setPositiveButton("فتح",(x,y)->{try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(Exception e){toast("لا يوجد متصفح");}}).setNegativeButton("إلغاء",null).show();return true;
   }
   @Override public void onPageFinished(WebView v,String url){loaded=true;if(initial.equals(url)&&config().optBoolean("previews",true))web.postDelayed(()->capture(false),1100);}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onReceivedTitle(WebView v,String t){if(t!=null&&!t.startsWith("https://"))title.setText(t);}
   @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
    if(choose!=null)choose.onReceiveValue(null);choose=cb;
    try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,p.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE),92);}catch(Exception e){choose.onReceiveValue(null);choose=null;}return true;
   }
  });
  fullscreen(getIntent().getBooleanExtra("full",false));web.loadUrl(initial);
 }
 static class Limited extends FilterInputStream{
  long left;Limited(InputStream i,long l){super(i);left=l;}
  public int read()throws IOException{if(left<=0)return -1;int n=super.read();if(n!=-1)left--;return n;}
  public int read(byte[] b,int o,int l)throws IOException{if(left<=0)return -1;int n=super.read(b,o,(int)Math.min(left,l));if(n>0)left-=n;return n;}
 }
 @Override protected void onActivityResult(int c,int result,Intent i){super.onActivityResult(c,result,i);if(c==92&&choose!=null){if(result==RESULT_OK&&i!=null&&i.getClipData()!=null){ClipData a=i.getClipData();Uri[] uris=new Uri[a.getItemCount()];for(int x=0;x<uris.length;x++)uris[x]=a.getItemAt(x).getUri();choose.onReceiveValue(uris);}else choose.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,i));choose=null;}}
 void capture(boolean force){
  if(!loaded||isDestroyed()||web.getWidth()==0||(!force&&!initial.equals(web.getUrl())))return;
  try{
   Bitmap b=Bitmap.createBitmap(384,250,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Color.WHITE);float f=384f/web.getWidth();c.scale(f,f);web.draw(c);File target=thumb(doc.id);
   io.execute(()->{try(FileOutputStream o=new FileOutputStream(target)){b.compress(Bitmap.CompressFormat.JPEG,82,o);if(force)toast("تم حفظ المعاينة");}catch(Exception ignored){}finally{b.recycle();}});
  }catch(Exception ignored){}
 }
 @Override public void onBackPressed(){if(full)fullscreen(false);else if(web!=null&&web.canGoBack())web.goBack();else finish();}
 @Override protected void onPause(){if(web!=null)web.onPause();super.onPause();}
 @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
 @Override protected void onDestroy(){if(choose!=null)choose.onReceiveValue(null);if(web!=null){layout.removeView(web);web.destroy();}super.onDestroy();}
}
