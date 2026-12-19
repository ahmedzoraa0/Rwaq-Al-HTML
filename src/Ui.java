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

abstract class Ui extends Activity {
 int bg=0xff0d141c,panel=0xff192430,fg=0xfff0f4f8,muted=0xffa4b3c4,gold=0xffefbd68,ink=0xff201b12,line=0xff283747;
 boolean light;
 @Override public void onCreate(Bundle b){
  String theme=config().optString("theme","auto");
  light="light".equals(theme)||("auto".equals(theme)&&(getResources().getConfiguration().uiMode&48)==16);
  if(light){
   setTheme(android.R.style.Theme_Material_Light_NoActionBar);
   bg=0xfff6f6f3;panel=Color.WHITE;fg=0xff152537;muted=0xff586775;line=0xffdfe4e7;gold=0xff925708;ink=Color.WHITE;
  }
  super.onCreate(b);
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  if(light)getWindow().getDecorView().setSystemUiVisibility(16|8192);
 }
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable box(int color,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
 }
 LinearLayout layout(boolean horizontal){
  LinearLayout l=new LinearLayout(this);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  l.setOrientation(horizontal?0:1);l.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);return l;
 }
 LinearLayout root(int pad){
  FrameLayout outer=new FrameLayout(this);outer.setBackgroundColor(bg);
  if(Build.VERSION.SDK_INT>=35)inset(outer);
  LinearLayout l=layout(false);l.setGravity(Gravity.TOP);l.setPadding(dp(pad),dp(6),dp(pad),dp(6));
  outer.addView(l,MATCH_PARENT,MATCH_PARENT);setContentView(outer);return l;
 }
 void place(LinearLayout l,View v,int w,int h,float weight){
  l.addView(v,new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight));
 }
 TextView label(String s,int size,int color,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
  t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);t.setEllipsize(TextUtils.TruncateAt.END);t.setMaxLines(1);
  return t;
 }
 TextView button(String s,boolean active,Runnable f){
  TextView t=label(s,14,active?ink:muted,true);t.setGravity(Gravity.CENTER);
  t.setBackground(box(active?gold:panel,13));t.setOnClickListener(v->f.run());return t;
 }
 ImageButton icon(int id,String name,int color,Runnable f){
  ImageButton i=new ImageButton(this);i.setContentDescription(name);i.setImageResource(id);i.setColorFilter(color);
  i.setBackgroundResource(android.R.drawable.list_selector_background);i.setOnClickListener(v->f.run());return i;
 }
 EditText field(String prompt,String value){
  EditText t=new EditText(this);t.setHint(prompt);t.setHintTextColor(muted);t.setSingleLine();t.setTextSize(15);
  t.setTextColor(fg);t.setText(value);t.setPadding(dp(10),0,dp(10),0);t.setBackground(box(panel,12));return t;
 }
 void change(EditText e,Runnable action){
  e.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(Editable s){action.run();}
  });
 }
 AlertDialog.Builder dialog(String title){return new AlertDialog.Builder(this).setTitle(title).setNegativeButton("إلغاء",null);}
 void show(AlertDialog.Builder builder){
  if(isFinishing()||isDestroyed())return;
  AlertDialog d=builder.create();d.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);d.show();
 }
 void options(String title,String[] names,IntConsumer f){show(dialog(title).setItems(names,(d,i)->f.accept(i)));}
 void confirm(String title,String msg,String yes,Runnable f){show(dialog(title).setMessage(msg).setPositiveButton(yes,(d,i)->f.run()));}
 void work(Job job,String error){
  io.execute(()->{try{job.run();}catch(Exception e){toast(error);}});
 }
 interface Job{void run()throws Exception;}
 List<Uri> uris(Intent data){
  ArrayList<Uri> result=new ArrayList<>();ClipData clip=data.getClipData();
  if(clip!=null){for(int i=0;i<clip.getItemCount();i++)result.add(clip.getItemAt(i).getUri());}
  else if(data.getData()!=null)result.add(data.getData());return result;
 }
 void fontList(Consumer<JSONObject> pick){
  try{
   JSONArray a=Fonts.all();String[] names=new String[a.length()+1];names[0]="＋  استيراد خطوط من الهاتف";
   for(int i=0;i<a.length();i++){
    JSONObject f=a.getJSONObject(i);
    names[i+1]=f.optString("name")+"   ·   "+f.optString("weight")+(f.optBoolean("italic")?" مائل":"")+(f.optBoolean("custom")?"  • خاص":"");
   }
   options(pick==null?"مكتبة الخطوط":"تضمين خط في الكود",names,i->{
    if(i==0){
     try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true),70);}
     catch(Exception e){toast("تعذر فتح مدير الملفات");}return;
    }
    JSONObject f=a.optJSONObject(i-1);
    if(pick!=null){pick.accept(f);return;}
    if(!f.optBoolean("custom")){
     show(dialog(f.optString("name")).setMessage("متاح دون اتصال. من محرّر الكود اختر «تضمين خط» ثم حدّد الوزن المطلوب. استخدم نفس الاسم في font-family.").setNegativeButton("حسنًا",null));return;
    }
    LinearLayout l=layout(false);l.setPadding(dp(20),dp(8),dp(20),dp(8));
    EditText n=field("اسم العائلة",f.optString("name")),w=field("الوزن",f.optString("weight"));
    w.setInputType(InputType.TYPE_CLASS_NUMBER);CheckBox it=new CheckBox(this);it.setText("مائل");it.setChecked(f.optBoolean("italic"));
    place(l,n,-1,48,0);place(l,w,-1,48,0);l.addView(it);String file=f.optString("file");
    show(dialog("خصائص الخط").setView(l).setPositiveButton("حفظ",(d,k)->{
     try{Fonts.rename(file,n.getText().toString(),Integer.parseInt(w.getText().toString()),it.isChecked());fontList(null);}catch(Exception e){toast("راجع الاسم والوزن من ١ إلى ١٠٠٠");}
    }).setNeutralButton("إزالة",(d,k)->confirm("إزالة الخط","سيُحذف من مكتبة رواق فقط.","إزالة",()->{try{Fonts.remove(file);fontList(null);}catch(Exception e){toast("تعذرت الإزالة");}})));
   });
  }catch(Exception e){toast("تعذرت قراءة مكتبة الخطوط");}
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req==70&&res==RESULT_OK&&data!=null)work(()->{
   for(Uri u:uris(data))Fonts.add(u);
   main.post(this::afterImport);
  },"اختر خطًا بصيغة TTF أو OTF أو WOFF أو WOFF2 لا يتجاوز ٢٠ ميجابايت.");
 }
 void afterImport(){fontList(null);}
}
