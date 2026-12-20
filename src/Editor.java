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

import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import static com.localpages.shelf.SafeSave.Result;
public class Editor extends Ui {
 EditText code,search;
 TextView status,name;
 CodeFile original;
 Catalog.Doc doc;
 boolean busy,dirty,recovery,offering;
 int revision;
 File draft;
 final Runnable checkpoint=()->{
  if(!dirty||busy||offering)return;
  String text=code.getText().toString();int v=revision;
  editor.execute(()->{
   try{
    SafeSave.atomic(draft,text.getBytes(StandardCharsets.UTF_8));
    main.post(()->{if(revision==v&&dirty&&!busy)status.setText("المسودة محفوظة على الهاتف  ·  "+text.length()+" حرف");});
   }catch(Exception e){toast("تعذّر حفظ المسودة. احفظ نسخة الآن.");}
  });
 };
 @Override protected void onPause(){
  main.removeCallbacks(checkpoint);checkpoint.run();super.onPause();
 }
 void discard(){dirty=false;main.removeCallbacks(checkpoint);editor.execute(()->draft.delete());}
 void restoreDraft(String text){
  offering=true;code.setEnabled(false);
  AlertDialog box=new AlertDialog.Builder(this).setTitle("مسودة غير محفوظة")
   .setMessage("آخر تعديل  "+stamp(draft)+"\nاستعادتها تغيّر نص المحرّر فقط. راجع المحتوى قبل الحفظ.")
   .setPositiveButton("استعادة",(d,i)->{offering=false;code.setEnabled(true);code.setText(text);})
   .setNegativeButton("متابعة بالأصل",(d,i)->{offering=false;code.setEnabled(true);discard();state();})
   .setNeutralButton("لاحقًا",(d,i)->finish()).setCancelable(false).create();
  box.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);box.show();
 }
 String stamp(File f){return DateFormat.getDateTimeInstance().format(new Date(f.lastModified()));}
 void backups(){
  int v=revision;
  editor.execute(()->{
   File[] all=SafeSave.history(getFilesDir(),id);
   String[] names=new String[all.length];
   for(int i=0;i<all.length;i++)names[i]=stamp(all[i])+"  ·  "+all[i].length()+" B";
   main.post(()->{
    if(names.length==0){toast("لا توجد نسخ سابقة");return;}
    options("نسخ ما قبل الحفظ",names,n->confirm("استعادة نسخة","سيحل النص المختار محل نص المحرّر. الأصل لن يتغير حتى تحفظه.","استعادة",()->editor.execute(()->{
     try{
      String value=new CodeFile(CodeFile.read(new FileInputStream(all[n]),CodeFile.EDIT)).text;
      main.post(()->{if(!isDestroyed()&&!busy&&v==revision)code.setText(value);else toast("تغيّر النص، أعد اختيار النسخة");});
     }catch(Exception e){toast("تعذرت قراءة النسخة");}
    })));
   });
  });
 }
 String id;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);id=getIntent().getStringExtra("id");
  LinearLayout page=root(10),top=layout(true);
  place(top,icon(R.drawable.ic_back,"رجوع",fg,this::onBackPressed),42,46,0);
  name=label("محرّر الكود",16,fg,true);place(top,name,0,46,1);
  place(top,button("حفظ",true,this::confirmSave),62,40,0);
  place(top,icon(R.drawable.ic_more,"خيارات الحفظ والخطوط",fg,this::extra),40,46,0);
  place(page,top,-1,54,0);
  LinearLayout row=layout(true);
  search=field("بحث في الكود","");search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
  search.setOnEditorActionListener((v,i,e)->{find();return true;});
  place(row,search,0,43,1);place(row,icon(R.drawable.ic_search,"النتيجة التالية",gold,this::find),40,44,0);
  place(row,icon(R.drawable.ic_undo,"تراجع",fg,()->code.onTextContextMenuItem(android.R.id.undo)),40,44,0);
  place(row,icon(R.drawable.ic_redo,"إعادة",fg,()->code.onTextContextMenuItem(android.R.id.redo)),40,44,0);
  place(row,icon(R.drawable.ic_type,"تضمين خط",gold,this::afterImport),40,44,0);
  place(page,row,-1,52,0);
  code=new EditText(this);code.setSaveEnabled(false);code.setGravity(Gravity.TOP|Gravity.LEFT);
  code.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);code.setTextDirection(View.TEXT_DIRECTION_LTR);
  code.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  code.setTypeface(Typeface.MONOSPACE);code.setTextSize(14);code.setTextColor(fg);code.setBackground(box(panel,12));
  code.setHorizontallyScrolling(true);code.setVerticalScrollBarEnabled(true);
  code.setPadding(dp(10),dp(12),dp(10),dp(12));code.setEnabled(false);
  place(page,code,-1,0,1);
  status=label("جارٍ قراءة الملف…",12,muted,false);place(page,status,-1,32,0);
  if(id==null||!id.matches("[a-f0-9]{24}")){finish();return;}
  draft=new File(getFilesDir(),"drafts/"+id+".txt");
  code.setFilters(new InputFilter[]{(text,start,end,dest,from,to)->{
   if(dest.length()-(to-from)+end-start<=CodeFile.EDIT)return null;
   toast("التعديل أكبر من حد المحرّر");return dest.subSequence(from,to);
  }});
  change(code,()->{if(original!=null){revision++;dirty=true;state();main.removeCallbacks(checkpoint);main.postDelayed(checkpoint,450);}});
  if(library.byId.containsKey(id))editor.execute(this::load);
  else io.execute(()->{try{if(!library.byId.containsKey(id))scan(false);}catch(Exception ignored){}editor.execute(this::load);});
 }
 void load(){
  try{
   Catalog.Doc d=library.byId.get(id);if(d==null||!d.html())throw new IOException();
   CodeFile file;boolean fallback=false;
   try{
    if(d.size>CodeFile.MAX)throw new IOException();
    file=new CodeFile(CodeFile.read(d.open()));
    if(file.raw.length>CodeFile.EDIT&&!draft.isFile()){
     final String full=file.text;
     main.post(()->{if(!isFinishing()&&!isDestroyed())readOnly(d,full);});
     return;
    }
    if(file.raw.length>CodeFile.EDIT)throw new IOException();
   }catch(Exception failed){
    File[] backups=SafeSave.history(getFilesDir(),id);
    if(!draft.isFile()&&backups.length==0)throw failed;
    file=new CodeFile(new byte[0]);fallback=true;
   }
   String saved=draft.isFile()?new String(CodeFile.read(new FileInputStream(draft)),StandardCharsets.UTF_8):null;
   if(!fallback&&file.text.equals(saved)){draft.delete();saved=null;}
   final String resume=saved;final CodeFile source=file;final boolean recover=fallback;
   main.post(()->{
    if(isDestroyed()||isFinishing())return;
    doc=d;name.setText(Catalog.name(d.path));code.setText(source.text);original=source;recovery=recover;code.setEnabled(true);state();
    if(recover)toast("تعذّرت قراءة الأصل. وضع الاسترداد يسمح بحفظ نسخة جديدة فقط.");
    if(resume!=null)restoreDraft(resume);else if(recover)backups();
   });
  }catch(Exception e){main.post(()->{
   if(isDestroyed()||isFinishing())return;
   show(new AlertDialog.Builder(this).setTitle("تعذر فتح الملف للتعديل").setMessage("تحقق من الإذن والترميز. حد التعديل ١ ميجابايت والعرض ٦ ميجابايت بترميز UTF-8 أو UTF-16 بعلامة ترميز. افتح الملفات الأكبر بمحرّر خارجي.")
    .setPositiveButton("إغلاق",(box,i)->finish()).setOnCancelListener(box->finish()));
  });}
 }
 void readOnly(Catalog.Doc d,String full){
  LinearLayout page=root(10),bar=layout(true);
  place(bar,icon(R.drawable.ic_back,"رجوع",fg,this::finish),42,46,0);
  place(bar,label(Catalog.name(d.path),16,fg,true),0,46,1);
  place(page,bar,-1,54,0);
  place(page,label("للقراءة فقط  ·  الملف أكبر من ١ ميجابايت",14,gold,true),-1,42,0);
  TextView view=new TextView(this);
  view.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);view.setTextDirection(View.TEXT_DIRECTION_LTR);
  view.setTextIsSelectable(true);view.setTextColor(fg);view.setTypeface(Typeface.MONOSPACE);
  view.setPadding(dp(10),dp(10),dp(10),dp(10));
  ScrollView scroll=new ScrollView(this);scroll.addView(view);scroll.setBackground(box(panel,12));
  place(page,scroll,-1,0,1);
  LinearLayout nav=layout(true);int[] pos={0};int chunk=16384;
  TextView counter=label("",13,muted,false);counter.setGravity(Gravity.CENTER);
  Runnable display=()->{
   int a=pos[0]*chunk,b=Math.min(full.length(),a+chunk);
   if(a>0&&Character.isLowSurrogate(full.charAt(a)))a--;
   if(b<full.length()&&Character.isLowSurrogate(full.charAt(b)))b--;
   view.setText(full.substring(a,b));counter.setText((pos[0]+1)+" / "+((full.length()+chunk-1)/chunk));
   scroll.scrollTo(0,0);
  };
  place(nav,button("السابق",false,()->{if(pos[0]>0){pos[0]--;display.run();}}),0,44,1);
  place(nav,counter,0,44,1);
  place(nav,button("التالي",false,()->{if((pos[0]+1)*chunk<full.length()){pos[0]++;display.run();}}),0,44,1);
  place(page,nav,-1,54,0);display.run();
 }
 void state(){
  status.setText((busy?"جارٍ الحفظ…":dirty?"تعديلات غير محفوظة":recovery?"استرداد فقط":"محفوظ")+"  ·  "+original.encoding+"  ·  "+code.length()+" حرف");
  status.setTextColor(dirty?gold:muted);
 }
 void find(){
  String q=search.getText().toString(),s=code.getText().toString();if(q.isEmpty()){search.requestFocus();return;}
  int p=s.indexOf(q,code.getSelectionEnd());if(p<0)p=s.indexOf(q);
  if(p<0){toast("لم نجد هذا النص");return;}code.requestFocus();code.setSelection(p,p+q.length());
 }
 void extra(){
  if(original==null||busy)return;
  options("أدوات المحرّر",new String[]{"حفظ نسخة باسم…","نسخ ما قبل الحفظ","تضمين خط","تكبير النص","تصغير النص"},i->{
   switch(i){
    case 0:
     try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/html").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"copy-"+Catalog.name(doc.path)),80);}
     catch(Exception e){toast("تعذر اختيار مكان الحفظ");}break;
    case 1:backups();break;
    case 2:afterImport();break;
    default:code.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,Math.max(dp(10),Math.min(dp(36),code.getTextSize()+(i==3?dp(2):-dp(2)))));
   }
  });
 }
 @Override void afterImport(){
  if(original==null||busy)return;
  fontList(face->{
   String family=face.optString("name");
   confirm("تضمين "+family,"سيُضاف تعريف الخط داخل الملف. راجع اسم العائلة في font-family قبل الحفظ.","إضافة",()->{
    if(busy)return;
    int v=revision;String text=code.getText().toString();CodeFile base=original;
    editor.execute(()->{
     try{
      String style=Fonts.embed(face);
      if(text.contains(style)){toast("الخط مضمّن بالفعل");return;}
      String next=CodeFile.insert(text,style);
      if(base.encode(next).length>CodeFile.EDIT)throw new IOException();
      int start=Math.min(text.length(),next.indexOf(style));
      String insertion=next.substring(start,start+next.length()-text.length());
      main.post(()->{
       if(isDestroyed()||busy||v!=revision){toast("تغيّر النص، أعد اختيار الخط");return;}
       code.getText().insert(start,insertion);toast("أُضيف تعريف الخط إلى الكود");
      });
     }catch(Exception e){toast("تعذر التضمين. راجع حجم الملف والخط، الحد ١ ميجابايت.");}
    });
   });
  });
 }
 void confirmSave(){
  if(original==null||busy)return;
  if(recovery){toast("استخدم حفظ نسخة باسم");extra();return;}  if(!dirty){toast("لا توجد تعديلات");return;}
  confirm(doc.file==null?"حفظ في الملف الأصلي؟":"حفظ في النسخة المستوردة؟","سيحتفظ رواق بنسخة من المحتوى السابق قبل الحفظ.","حفظ",()->persist(null));
 }
 void persist(Uri copy){
  if(original==null||busy)return;
  if(copy!=null&&copy.equals(doc.uri)){toast("اختر اسمًا جديدًا للنسخة");return;}
  if(copy==null&&recovery)return;
  main.removeCallbacks(checkpoint);busy=true;code.setEnabled(false);state();
  String text=code.getText().toString();
  editor.execute(()->{
   Result result=Result.CANCELLED;CodeFile saved=null;
   try{
    SafeSave.atomic(draft,text.getBytes(StandardCharsets.UTF_8));
    byte[] next=original.encode(text);
    if(next.length>CodeFile.EDIT&&copy==null)throw new IOException();
    saved=new CodeFile(next);
    result=Documents.save(doc,copy,original.raw,next);
    if(copy==null&&result==Result.SAVED)draft.delete();
   }catch(Exception ignored){}
   final CodeFile nextFile=saved;final Result outcome=result;
   main.post(()->done(copy,outcome,nextFile));
  });
 }
 void done(Uri copy,Result result,CodeFile saved){
  if(copy==null&&(result==Result.SAVED||result==Result.UNVERIFIED))changed=true;
  if(result==Result.SAVED&&copy==null){original=saved;dirty=false;}
  busy=false;code.setEnabled(true);state();
  String message;
  switch(result){
   case SAVED:toast(copy==null?"تم حفظ الملف والتحقق منه":"تم حفظ نسخة منفصلة، وما زلت تحرّر الأصل.");return;
   case UNVERIFIED:message="اكتملت الكتابة وتعذّر التحقق من النتيجة. لم نعد الكتابة فوق الملف. راجعه قبل المحاولة من جديد.";break;
   case CONFLICT:message=copy==null?"تغيّر الملف خارج المحرّر. احفظ نسخة باسم آخر.":"اختر ملفًا جديدًا فارغًا للنسخة.";break;
   case RESTORED:message="توقّفت الكتابة فأعدنا المحتوى السابق وتحققنا منه.";break;
   case RECOVER:message="فشلت الكتابة وتعذّر تأكيد الاسترجاع. راجع النسخ المحفوظة قبل تعديل الملف.";break;
   default:message="تعذر الحفظ الآمن. حد التعديل ١ ميجابايت. تحقق من إذن الكتابة أو اختر حفظ نسخة باسم في مجلد آخر.";
  }
  if(copy==null)message+="\n\nستجد النسخ المتاحة في قائمة المحرّر ← نسخ ما قبل الحفظ.";
  show(dialog("مراجعة الحفظ").setMessage(message).setNegativeButton("حسنًا",null));
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req==80&&res==RESULT_OK&&data!=null&&data.getData()!=null)persist(data.getData());
 }
 @Override public void onBackPressed(){
  if(busy)return;
  if(dirty&&!TextUtils.equals(original.text,code.getText()))confirm("تجاهل التعديلات؟","هناك تغييرات لم يتم حفظها.","تجاهل",()->{discard();finish();});
  else {if(dirty)discard();finish();}
 }
}
