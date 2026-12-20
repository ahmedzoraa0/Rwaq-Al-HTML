package com.localpages.shelf;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import java.io.*;
import java.util.*;
import java.util.function.*;
import org.json.*;
import static com.localpages.shelf.Shelf.*;
import static android.view.ViewGroup.LayoutParams.*;

import android.provider.*;
import android.database.Cursor;

public class Main extends Ui {
 JSONObject cfg,meta;
 String filter="",query="",pending;
 int tab;
 boolean list;
 GridView grid;
 LinearLayout tabs,empty;
 TextView count,note,update;
 ImageButton toggle;
 EditText search;
 final ArrayList<Catalog.Doc> items=new ArrayList<>();
 final android.util.LruCache<String,Bitmap> icons=new android.util.LruCache<>(64);
 final int[] colors={0xfff2bd66,0xff77d7bc,0xff92b7fb,0xffeda89b,0xffceb2fb,0xff84d6e3,0xffa9d08e};
 final int[] art={R.drawable.ic_code,R.drawable.ic_book,R.drawable.ic_calc,R.drawable.ic_note,R.drawable.ic_globe,R.drawable.ic_image};
 final String[] artKeys={"code","book","calc","note","globe","image"};
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  cfg=config();meta=cfg.optJSONObject("meta");if(meta==null){meta=new JSONObject();put(cfg,"meta",meta);}
  list="list".equals(cfg.optString("view"));pending=token(getIntent());
  LinearLayout page=root(14),header=layout(true);
  ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.mark);mark.setBackground(box(0xff162434,15));
  place(header,mark,44,44,0);place(header,label("  رواق الـHTML",20,fg,true),0,52,1);
  place(header,icon(R.drawable.ic_settings,"الإعدادات",muted,this::settings),44,44,0);
  ImageButton plus=icon(R.drawable.ic_plus,"إضافة ملفات",ink,this::add);plus.setBackground(box(gold,14));place(header,plus,41,41,0);
  place(page,header,-1,60,0);
  update=button("",true,Updates::details);update.setVisibility(View.GONE);
  place(page,update,-1,46,0);
  LinearLayout bar=layout(true);bar.setBackground(box(panel,14));
  place(bar,icon(R.drawable.ic_search,"بحث",muted,()->search.requestFocus()),38,44,0);
  search=field("ابحث بالاسم أو التصنيف…","");search.setPadding(0,0,0,0);
  place(bar,search,0,46,1);
  place(bar,icon(R.drawable.ic_close,"مسح البحث",muted,()->search.setText("")),40,44,0);
  place(page,bar,-1,46,0);
  tabs=layout(true);place(page,tabs,-1,58,0);
  LinearLayout section=layout(true);count=label("",15,fg,true);count.setOnClickListener(v->sources(false));place(section,count,0,44,1);
  place(section,icon(R.drawable.ic_folder,"تصفية حسب المجلد",muted,()->sources(false)),39,44,0);
  place(section,icon(R.drawable.ic_refresh,"تحديث",muted,()->refresh(true)),39,44,0);
  place(section,icon(R.drawable.ic_sort,"ترتيب",muted,()->options("ترتيب الصفحات",new String[]{"الاسم","آخر فتح","آخر تعديل","الحجم"},i->{put(cfg,"order",i);save(cfg);render();})),39,44,0);
  toggle=icon(R.drawable.ic_list,"قائمة أو شبكة",gold,()->{list=!list;put(cfg,"view",list?"list":"grid");save(cfg);render();});
  place(section,toggle,39,44,0);place(page,section,-1,44,0);
  note=label("جارٍ قراءة الملفات…",13,gold,false);note.setMaxLines(2);note.setOnClickListener(v->sources(true));page.addView(note);
  grid=new GridView(this);grid.setHorizontalSpacing(dp(10));grid.setVerticalSpacing(dp(10));grid.setClipToPadding(false);grid.setPadding(0,dp(6),0,dp(20));
  grid.setVerticalScrollBarEnabled(false);grid.setAdapter(adapter);
  grid.setOnItemClickListener((a,v,i,id)->open(items.get(i),mode(items.get(i))));
  grid.setOnItemLongClickListener((a,v,i,id)->{menu(items.get(i));return true;});
  place(page,grid,-1,0,1);
  empty=layout(false);empty.setGravity(Gravity.CENTER);place(page,empty,-1,0,1);
  change(search,()->{main.removeCallbacks(applySearch);main.postDelayed(applySearch,150);});
  render();
 }
 String token(Intent i){
  String p=i.getStringExtra("pin");i.removeExtra("pin");
  return p!=null&&p.matches("[a-f0-9-]{36}")?prefs.getString("pin."+p,null):null;
 }
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);pending=token(i);}
 @Override protected void onResume(){super.onResume();
  if(changed||scanned==0||pending!=null||SystemClock.elapsedRealtime()-scanned>=60000)refresh(changed);
  else {note.setText(library.warnings.optString(0,""));note.setVisibility(note.length()==0?View.GONE:View.VISIBLE);render();}
  Updates.resume(this);}
 @Override protected void onPause(){Updates.pause(this);super.onPause();}
 int generation;
 final Runnable applySearch=()->{query=search.getText().toString().trim().toLowerCase(Locale.ROOT);render();};
 @Override protected void onDestroy(){main.removeCallbacks(applySearch);super.onDestroy();}
 void refresh(boolean full){
  int seq=++generation;
  if(full){icons.evictAll();note.setText("جارٍ تحديث الملفات…");note.setVisibility(View.VISIBLE);}
  work(()->{
   changed=false;try{scan(full);}catch(Exception e){scanned=0;throw e;}main.post(()->{
    if(seq!=generation||isDestroyed())return;
    note.setText(library.warnings.optString(0,""));note.setVisibility(note.length()==0?View.GONE:View.VISIBLE);
    render();
    if(pending!=null){
     Catalog.Doc d=library.byId.get(pending);pending=null;
     if(d!=null&&d.html())open(d,mode(d));else toast("تعذر العثور على الصفحة. أعد اختيار المجلد الأصلي.");
    }
   });
  },"تعذرت قراءة المكتبة");
 }
 JSONObject info(Catalog.Doc d){
  JSONObject m=meta.optJSONObject(d.id);return m==null?new JSONObject():m;
 }
 void set(Catalog.Doc d,String k,Object v){
  JSONObject m=info(d);put(m,k,v);put(meta,d.id,m);save(cfg);
 }
 String title(Catalog.Doc d){
  String a=info(d).optString("alias").trim();return a.isEmpty()?d.title.isEmpty()?Catalog.name(d.path):d.title:a;
 }
 void render(){
  Catalog cat=library;
  tabs.removeAllViews();
  String[] labels={"الكل","المفضّلة","الأخيرة"};
  for(int n=0;n<3;n++){
   final int pos=n;TextView t=button(labels[n],n==tab,()->{tab=pos;render();});
   if(n==tab){t.setBackground(box((gold&0x00ffffff)|0x22000000,13));t.setTextColor(gold);}
   place(tabs,t,0,38,1);if(n<2)place(tabs,new View(this),6,1,0);
  }
  items.clear();
  for(Catalog.Doc d:cat.pages){
   JSONObject m=info(d);
   if(!filter.isEmpty()&&!filter.equals(d.root)||tab==1&&!m.optBoolean("fav")||tab==2&&m.optLong("last")==0)continue;
   if((title(d)+" "+d.path+" "+m.optString("tag")).toLowerCase(Locale.ROOT).contains(query))items.add(d);
  }
  int order=tab==2?1:cfg.optInt("order");
  items.sort((a,b)->{
   JSONObject x=info(a),y=info(b);int n=tab==2?0:Boolean.compare(y.optBoolean("pin"),x.optBoolean("pin"));
   if(n!=0)return n;
   switch(order){
    case 1:return Long.compare(y.optLong("last"),x.optLong("last"));
    case 2:return Long.compare(b.modified,a.modified);
    case 3:return Long.compare(b.size,a.size);
    default:return title(a).compareToIgnoreCase(title(b));
   }
  });
  count.setText((filter.isEmpty()?"الصفحات":cat.labels.get(filter))+"  ·  "+items.size());
  toggle.setImageResource(list?R.drawable.ic_grid:R.drawable.ic_list);
  grid.setNumColumns(list?1:Math.max(2,getResources().getConfiguration().screenWidthDp/165));
  adapter.notifyDataSetChanged();boolean none=items.isEmpty();
  empty.setVisibility(none?View.VISIBLE:View.GONE);grid.setVisibility(none?View.GONE:View.VISIBLE);
  if(none){
   empty.removeAllViews();ImageView img=new ImageView(this);img.setImageResource(R.drawable.mark);
   place(empty,img,86,86,0);boolean first=roots().length()==0;
   empty.addView(label(first?"صفحاتك في مكان واحد":"لا توجد صفحات هنا",19,fg,true));
   TextView hint=label(first?"اختر مجلدًا أو ملفات HTML من هاتفك":"جرّب تغيير البحث أو المجلد",14,muted,false);hint.setGravity(Gravity.CENTER);
   place(empty,hint,-1,45,0);
   place(empty,button(first?"اختيار مجلد":"عرض الكل",true,()->{if(first)pick(1);else{filter="";tab=0;search.setText("");render();}}),200,46,0);
   place(empty,new View(this),1,9,0);place(empty,button("اختيار ملفات",false,()->pick(2)),200,46,0);
  }
 }
 int color(Catalog.Doc d){return colors[Math.floorMod(info(d).optInt("color",d.id.hashCode()),colors.length)];}
 int symbol(Catalog.Doc d){return art[Math.max(0,Arrays.asList(artKeys).indexOf(info(d).optString("icon")))];}
 Bitmap bitmap(Catalog.Doc d){
  if(Arrays.asList(artKeys).contains(info(d).optString("icon")))return null;
  try{
   byte[] b=d.embedded;
   if(b==null){
    Catalog.Doc f=library.byId.get(d.favicon);if(f==null)return null;
    b=CodeFile.read(f.open(),524288);
   }
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(b,0,b.length,o);
   if(o.outWidth<1||o.outHeight<1)return null;
   o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>180)o.inSampleSize*=2;
   o.inJustDecodeBounds=false;return BitmapFactory.decodeByteArray(b,0,b.length,o);
  }catch(Exception e){return null;}
 }
 void logo(Catalog.Doc d,ImageView v){
  int c=color(d);v.setBackground(box(c,14));v.setImageResource(symbol(d));v.setColorFilter(0xff152537);v.setPadding(dp(9),dp(9),dp(9),dp(9));
  String key=d.id+"-"+d.modified+info(d).optString("icon");v.setTag(key);
  if(d.embedded==null&&d.favicon.isEmpty())return;
  Consumer<Bitmap> apply=b->{if(b!=null&&key.equals(v.getTag())){v.clearColorFilter();v.setBackground(null);v.setPadding(0,0,0,0);v.setImageBitmap(b);}};
  Bitmap b=icons.get(key);if(b!=null)apply.accept(b);else images.execute(()->{
   if(isDestroyed())return;
   Bitmap a=bitmap(d);if(a!=null){icons.put(key,a);main.post(()->apply.accept(a));}
  });
 }
 BaseAdapter adapter=new BaseAdapter(){
  public int getCount(){return items.size();}
  public Object getItem(int p){return items.get(p);}
  public long getItemId(int p){return p;}
  public View getView(int p,View previous,ViewGroup parent){
   Catalog.Doc d=items.get(p);JSONObject m=info(d);
   LinearLayout card=layout(list),tools=layout(true),body=layout(false);
   card.setLayoutParams(new AbsListView.LayoutParams(-1,dp(list?84:146)));
   GradientDrawable surface=box(panel,18);surface.setStroke(1,line);card.setBackground(surface);
   card.setPadding(dp(10),dp(10),dp(8),dp(10));
   ImageView im=new ImageView(Main.this);logo(d,im);
   boolean fav=m.optBoolean("fav");
   ImageButton star=icon(fav?R.drawable.ic_marked:R.drawable.ic_star,"المفضلة",fav?gold:muted,()->{set(d,"fav",!fav);render();});
   ImageButton more=icon(R.drawable.ic_more,"خيارات "+title(d),muted,()->menu(d));
   star.setFocusable(false);more.setFocusable(false);
   if(!list){place(tools,im,42,42,0);place(tools,new View(Main.this),0,1,1);place(card,tools,-1,46,0);}
   else {place(card,im,44,44,0);place(card,new View(Main.this),10,1,0);}
   place(tools,star,36,42,0);place(tools,more,31,42,0);
   TextView name=label((m.optBoolean("pin")?"◆  ":"")+title(d),16,fg,true);name.setMaxLines(list?1:2);
   place(body,name,-1,list?31:51,0);
   String tag=m.optString("tag");
   place(body,label(tag.isEmpty()?d.path:tag+"  ·  "+d.path,12,muted,false),-1,23,0);
   place(card,body,list?0:-1,list?-1:0,1);if(list)place(card,tools,-2,-1,0);
   return card;
  }
 };

 Intent probe(){
  // Package manager lookup only. This intent is never launched.
  return new Intent(Intent.ACTION_VIEW,Uri.parse("https://example.invalid/")).addCategory(Intent.CATEGORY_BROWSABLE);
 }
 Map<String,String> browsers(){
  Map<String,String> result=new LinkedHashMap<>();PackageManager pm=getPackageManager();
  for(ResolveInfo r:pm.queryIntentActivities(probe(),PackageManager.MATCH_DEFAULT_ONLY|PackageManager.MATCH_ALL)){
   if(r.activityInfo.exported&&!r.activityInfo.packageName.equals(getPackageName()))result.put(r.activityInfo.packageName,r.loadLabel(pm).toString());
  }
  return result;
 }
 String mode(Catalog.Doc d){
  String value=d==null?"":info(d).optString("mode");
  if(value.isEmpty()||value.equals("inherit")||value.equals("global"))value=cfg.optString("mode","default");
  return value.isEmpty()||value.equals("internal")?"default":value;
 }
 String method(String key){
  if(key.equals("default"))return "متصفح الهاتف الافتراضي";
  if(key.equals("ask"))return "اختيار عند كل فتح";
  return browsers().getOrDefault(key,"غير متاح");
 }
 void choose(Catalog.Doc d){
  Map<String,String> names=new LinkedHashMap<>();
  if(d!=null)names.put("","اتباع إعداد المكتبة");
  names.put("default",method("default"));names.put("ask",method("ask"));names.putAll(browsers());
  ArrayList<String> keys=new ArrayList<>(names.keySet());
  String now=d!=null?info(d).optString("mode"):mode(null);
  String[] options=names.values().toArray(new String[0]);
  show(dialog(d==null?"فتح الصفحات باستخدام":"متصفح هذه الصفحة").setSingleChoiceItems(options,keys.indexOf(now),(box,i)->{
   if(d!=null)set(d,"mode",keys.get(i));else{put(cfg,"mode",keys.get(i));save(cfg);}
   box.dismiss();
  }));
 }
 static Intent view(Catalog.Doc doc,String pkg,String mime){
  Uri u=ArchiveProvider.original(doc);
  Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(u,mime).setPackage(pkg);
  i.setClipData(ClipData.newRawUri(Catalog.name(doc.path),u));
  return i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
 }
 Intent compatible(Catalog.Doc doc,String pkg){
  for(String type:Catalog.ext(doc.path).equals("xhtml")?new String[]{"application/xhtml+xml","text/html"}:new String[]{"text/html"}){
   Intent i=view(doc,pkg,type);
   if(i.resolveActivity(getPackageManager())!=null)return i;
  }
  return null;
 }
 void open(Catalog.Doc d,String requested){
  Map<String,String> apps=browsers();
  if(requested.equals("default")){
   ResolveInfo result=getPackageManager().resolveActivity(probe(),PackageManager.MATCH_DEFAULT_ONLY);
   requested=result==null?"ask":result.activityInfo.packageName;
   if(!apps.containsKey(requested))requested="ask";
  }
  if(!requested.equals("ask")&&apps.containsKey(requested)){
   Intent i=compatible(d,requested);
   if(i!=null){
    try{startActivity(i);set(d,"last",System.currentTimeMillis());return;}
    catch(RuntimeException ignored){apps.remove(requested);}
   }
  }
  ArrayList<String> keys=new ArrayList<>(),labels=new ArrayList<>();
  for(String pkg:apps.keySet())if(compatible(d,pkg)!=null){keys.add(pkg);labels.add(apps.get(pkg));}
  if(keys.isEmpty()){
   show(dialog("تعذّر فتح الصفحة").setMessage("لم نجد متصفحًا يقبل ملفات HTML المحلية من مدير الملفات. جرّب متصفحًا آخر يدعم فتح الملفات من أندرويد.").setNegativeButton("حسنًا",null));return;
  }
  options(requested.equals("ask")?"فتح باستخدام":"المتصفح غير متاح لهذا الملف، اختر غيره",labels.toArray(new String[0]),i->open(d,keys.get(i)));
 }
 void pin(Catalog.Doc d){
  ShortcutManager sm=getSystemService(ShortcutManager.class);
  if(sm==null||!sm.isRequestPinShortcutSupported()){toast("واجهة الهاتف لا تدعم تثبيت الاختصارات.");return;}
  images.execute(()->{
   Bitmap b=bitmap(d);
   main.post(()->{
    if(isDestroyed())return;
    try{
     String token=UUID.randomUUID().toString();
     prefs.edit().putString("pin."+token,d.id).apply();
     Intent intent=new Intent(this,Launch.class).setAction(Intent.ACTION_VIEW).putExtra("pin",token);
     Bitmap image=Bitmap.createBitmap(180,180,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);
     canvas.drawColor(b==null?color(d):Color.WHITE);
     if(b==null){Drawable icon=getDrawable(symbol(d)).mutate();icon.setTint(0xff152537);icon.setBounds(42,42,138,138);icon.draw(canvas);}
     else canvas.drawBitmap(b,null,new Rect(34,34,146,146),new Paint(Paint.FILTER_BITMAP_FLAG));
     ShortcutInfo shortcut=new ShortcutInfo.Builder(this,"html-"+d.id).setShortLabel(title(d)).setIntent(intent).setIcon(Icon.createWithAdaptiveBitmap(image)).build();
     if(!sm.requestPinShortcut(shortcut,null))toast("لم تقبل واجهة الهاتف إضافة الاختصار");
    }catch(Exception ex){toast("تعذر تثبيت الاختصار");}
   });
  });
 }
 void menu(Catalog.Doc d){
  JSONObject m=info(d);
  options(title(d),new String[]{"فتح باستخدام…","إضافة إلى الشاشة الرئيسية","تعديل كود HTML","متصفح الصفحة  ·  "+method(mode(d)),"تخصيص الاسم والتصنيف والأيقونة",m.optBoolean("pin")?"إلغاء التثبيت في المكتبة":"تثبيت أعلى المكتبة","الخطوط والملفات المرتبطة","مكان الملف","فتح مع الصور والخطوط"},i->{
   switch(i){
    case 0:open(d,"ask");break;
    case 1:pin(d);break;
    case 2:startActivity(new Intent(this,Editor.class).putExtra("id",d.id));break;
    case 3:choose(d);break;
    case 4:customize(d);break;
    case 5:set(d,"pin",!m.optBoolean("pin"));render();break;
    case 6:inspect(d);break;
    case 8:preview(d);break;
    case 7:show(dialog("مكان الملف").setMessage(library.labels.get(d.root)+"\n"+d.path+"\n\n"+(d.file==null?Uri.decode(d.uri.toString()):"نسخة مستوردة من الأرشيف")).setNegativeButton("إغلاق",null));break;
   }
  });
 }
 void customize(Catalog.Doc d){
  JSONObject m=info(d);LinearLayout l=layout(false);l.setPadding(dp(18),dp(12),dp(18),0);
  EditText name=field("اسم العرض",m.optString("alias")),tag=field("التصنيف",m.optString("tag"));
  place(l,name,-1,50,0);place(l,tag,-1,50,0);
  Spinner s=new Spinner(this);
  s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"أيقونة الصفحة","كود","كتاب","حاسبة","ملاحظات","ويب","صورة"}));
  s.setSelection(Arrays.asList(artKeys).indexOf(m.optString("icon"))+1);place(l,s,-1,50,0);
  LinearLayout row=layout(true);int[] sel={Math.floorMod(m.optInt("color",d.id.hashCode()),colors.length)};
  for(int n=0;n<colors.length;n++){
   final int pos=n;TextView t=button(sel[0]==n?"✓":"",false,()->{
    ((TextView)row.getChildAt(sel[0])).setText("");sel[0]=pos;((TextView)row.getChildAt(pos)).setText("✓");
   });t.setBackground(box(colors[n],18));t.setTextColor(Color.BLACK);place(row,t,0,36,1);
  }
  l.addView(row);
  show(dialog("تخصيص الصفحة").setView(l).setPositiveButton("حفظ",(box,i)->{
   set(d,"alias",name.getText().toString());set(d,"tag",tag.getText().toString());set(d,"color",sel[0]);
   int n=s.getSelectedItemPosition();set(d,"icon",n<=0?"":artKeys[n-1]);render();
  }));
 }
 void preview(Catalog.Doc d){
  Catalog cat=library;
  confirm("فتح نسخة مضمّنة","للمشروعات الموثوقة فقط. سيقرأ رواق ملفات CSS وJavaScript والصور والخطوط المشار إليها من نفس المجلد المختار أو الأرشيف، ويمرّر نسخة مؤقتة إلى المتصفح. قد تختلف بيانات المتصفح عن الأصل.","فتح النسخة",()->{
   toast("جارٍ تجهيز الصفحة…");
   analysis.execute(()->{
    try{
     Catalog.Doc copy=Portable.preview(cat,d,getCacheDir());
     main.post(()->{if(!isDestroyed()&&!isFinishing()&&hasWindowFocus())open(copy,mode(d));else if(!isDestroyed()&&!isFinishing())confirm("النسخة جاهزة","فتح النسخة في المتصفح؟","فتح",()->open(copy,mode(d)));});
    }catch(Exception e){toast("تعذّر تضمين المرفقات. اختر مجلد المشروع أو ملف ZIP وتحقّق من حجم الملفات ومساراتها.");}
   });
  });
 }
 void inspect(Catalog.Doc d){
  Catalog c=library;
  analysis.execute(()->{try{
   JSONObject report=c.inspectFonts(d);JSONArray missing=c.check(d),families=report.getJSONArray("names");
   StringBuilder text=new StringBuilder("الخطوط المذكورة في الكود\n");
   if(families.length()==0)text.append("لم يظهر اسم خط محدد");
   for(int i=0;i<families.length();i++)text.append(families.optString(i)).append("\n");
   text.append("\nملفات لم يجدها رواق في المجلد المختار\n");
   if(missing.length()==0)text.append("لا توجد مراجع مفقودة ظاهرة");
   for(int i=0;i<missing.length();i++)text.append(missing.optString(i)).append("\n");
   text.append("\n\nالفحص تقديري ومحدود الحجم. إذا لم تظهر المرفقات في المتصفح، اختر «فتح مع الصور والخطوط».");
   main.post(()->show(dialog("فحص الصفحة").setMessage(text).setNegativeButton("إغلاق",null)));
  }catch(Exception e){toast("تعذر فحص الملف");}});
 }
 void settings(){
  options("رواق الـHTML  ·  "+version(),new String[]{"المتصفح  ·  "+method(mode(null)),"إدارة الملفات والمجلدات","مكتبة الخطوط","المظهر","تصدير إعدادات المكتبة","استعادة الإعدادات","التحقق من وجود تحديثات"},i->{
   switch(i){
    case 0:choose(null);break;
    case 1:sources(true);break;
    case 2:fontList(null);break;
    case 3:options("المظهر",new String[]{"حسب الهاتف","داكن","فاتح"},k->{put(cfg,"theme",new String[]{"auto","dark","light"}[k]);save(cfg);recreate();});break;
    case 6:Updates.check(true);break;
    case 4:pick(4);break;
    case 5:confirm("استعادة الإعدادات","سيتم استبدال تفضيلات العرض والتصنيفات والمفضلة بالإعدادات المحفوظة.","اختيار ملف",()->pick(5));break;
   }
  });
 }
 void sources(boolean manage){
  JSONArray roots=roots();String[] names=new String[roots.length()+1];names[0]=manage?"＋ إضافة مصدر":"كل الصفحات";
  for(int i=0;i<roots.length();i++)names[i+1]=roots.optJSONObject(i).optString("label");
  options(manage?"اختر مصدرًا لإزالته":"عرض صفحات من",names,i->{
   if(i==0){if(manage)add();else{filter="";render();}return;}
   JSONObject r=roots.optJSONObject(i-1);
   if(!manage){filter=r.optString("id");render();return;}
   confirm("إزالة "+names[i],r.has("zip")?"سيتم حذف النسخة المستوردة بما فيها أي تعديلات. الأرشيف الأصلي لن يتغير.":"سيتم إلغاء الوصول وإزالة الصفحات من المكتبة. ملفات الهاتف ستظل كما هي.","إزالة",()->{
    roots.remove(i-1);prefs.edit().putString("roots",roots.toString()).apply();
    if(r.has("uri")){
     Uri u=Uri.parse(r.optString("uri"));
     for(UriPermission p:getContentResolver().getPersistedUriPermissions())if(u.equals(p.getUri()))try{getContentResolver().releasePersistableUriPermission(u,1|(p.isWritePermission()?2:0));}catch(Exception ignored){}
    }else io.execute(()->Catalog.delete(new File(getFilesDir(),"imports/"+r.optString("id"))));
    filter="";refresh(true);
   });
  });
 }
 void add(){options("إضافة إلى المكتبة",new String[]{"مجلد بكل صفحاته","ملف HTML أو أكثر","استيراد نسخة من ZIP"},i->pick(i+1));}
 void pick(int n){
  Intent i;
  if(n==1)i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
  else if(n==4)i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Riwaq.json");
  else i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,n==2);
  if(n<=2)i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
  try{startActivityForResult(i,n);}catch(Exception e){toast("تعذر فتح مدير الملفات");}
 }
 void addRoot(JSONObject r){
  JSONArray roots=roots();for(int i=0;i<roots.length();i++)if(roots.optJSONObject(i).optString("id").equals(r.optString("id")))roots.remove(i);
  roots.put(r);prefs.edit().putString("roots",roots.toString()).apply();
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req==Updates.PERMISSION)return;
  if(req==70||res!=RESULT_OK||data==null)return;
  work(()->{
   int failures=0;
   for(Uri u:uris(data)){
    try{
    if(u==null||!"content".equals(u.getScheme()))throw new IOException();
    if(req==4){
     try(OutputStream out=getContentResolver().openOutputStream(u,"wt")){out.write(new JSONObject().put("riwaq",1).put("config",config()).toString().getBytes("UTF-8"));}
     toast("تم تصدير الإعدادات");return;
    }
    if(req==5){
     JSONObject b=new JSONObject(Catalog.str(getContentResolver().openInputStream(u),4194304));
     if(b.getInt("riwaq")!=1)throw new IOException();
     JSONObject incoming=b.getJSONObject("config");main.post(()->{save(incoming);recreate();});return;
    }
    String key=Catalog.id(u.toString()),label;
    JSONObject r=new JSONObject();
    if(req==1)label=Catalog.name(DocumentsContract.getTreeDocumentId(u).replace(':','/'));
    else try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
     if(c==null||!c.moveToFirst())throw new IOException();label=c.getString(0);
    }
    if(label==null||label.trim().isEmpty()){if(req==2)throw new IOException();label="الرئيسي";}
    if(req==3){
     File stage=new File(getFilesDir(),"imports/stage-"+UUID.randomUUID());
     java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
     try(InputStream in=new java.security.DigestInputStream(getContentResolver().openInputStream(u),md)){Catalog.unpack(in,stage);}
     key=Catalog.id("zip:"+android.util.Base64.encodeToString(md.digest(),android.util.Base64.NO_WRAP));
     File dest=new File(getFilesDir(),"imports/"+key);
     if(dest.isDirectory())Catalog.delete(stage);else if(!stage.renameTo(dest)){Catalog.delete(stage);throw new IOException();}
     r.put("zip",true);
    }else{
     if(req==2&&!Catalog.ext(label).matches("html|htm|xhtml")){toast("تم تجاهل ملف غير متوافق");continue;}
     try{getContentResolver().takePersistableUriPermission(u,data.getFlags()&3);}catch(SecurityException e){getContentResolver().takePersistableUriPermission(u,1);}
     r.put("uri",u.toString());if(req==2)r.put("single",true);
    }
    r.put("label",label.isEmpty()?"الرئيسي":label).put("id",key);
    main.post(()->addRoot(r));
    }catch(Exception failure){
     if(req==4||req==5)throw failure;
     failures++;
    }
   }
   if(failures>0)toast("تعذّرت إضافة "+failures+" من العناصر المحددة.");
   main.post(()->{filter="";tab=0;search.setText("");refresh(true);});
  },"تعذر الوصول إلى الملف. أعد اختياره من مدير الملفات.");
 }
}
