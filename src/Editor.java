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

import android.util.AtomicFile;
public class Editor extends Ui {
 EditText code,search;
 TextView status,name;
 CodeFile original;
 Catalog.Doc doc;
 boolean busy,dirty;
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
  change(code,()->{if(original!=null){dirty=true;state();}});
  io.execute(()->{
   try{
    if(!library.byId.containsKey(id))scan(true);
    Catalog.Doc d=library.byId.get(id);if(d==null||!d.html())throw new IOException();
    CodeFile file=new CodeFile(CodeFile.read(d.open()));
    main.post(()->{
     if(isDestroyed())return;
     doc=d;name.setText(Catalog.name(d.path));code.setText(file.text);original=file;code.setEnabled(true);state();
    });
   }catch(Exception e){main.post(()->{toast("تعذر فتح الملف للتعديل. اختر ملف UTF-8 أو UTF-16 بعلامة ترميز، حتى ٦ ميجابايت.");finish();});}
  });
 }
 void state(){
  status.setText((busy?"جارٍ الحفظ…":dirty?"تعديلات غير محفوظة":"محفوظ")+"  ·  "+original.encoding+"  ·  "+code.length()+" حرف");
  status.setTextColor(dirty?gold:muted);
 }
 void find(){
  String q=search.getText().toString(),s=code.getText().toString();if(q.isEmpty()){search.requestFocus();return;}
  int p=s.indexOf(q,code.getSelectionEnd());if(p<0)p=s.indexOf(q);
  if(p<0){toast("لم نجد هذا النص");return;}code.requestFocus();code.setSelection(p,p+q.length());
 }
 void extra(){
  if(original==null||busy)return;
  options("أدوات المحرّر",new String[]{"حفظ نسخة باسم…","استعادة ما قبل آخر حفظ","تضمين خط","تكبير النص","تصغير النص"},i->{
   switch(i){
    case 0:
     try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/html").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"copy-"+Catalog.name(doc.path)),80);}
     catch(Exception e){toast("تعذر اختيار مكان الحفظ");}break;
    case 1:
     confirm("استعادة النسخة السابقة","ستحل النسخة الاحتياطية محل النص في المحرّر فقط حتى تختار الحفظ.","استعادة",()->work(()->{
      String old=new CodeFile(CodeFile.read(backup().openRead())).text;
      main.post(()->{if(!busy)code.setText(old);});
     },"لا توجد نسخة سابقة متاحة"));break;
    case 2:afterImport();break;
    default:code.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,Math.max(dp(10),Math.min(dp(36),code.getTextSize()+(i==3?dp(2):-dp(2)))));
   }
  });
 }
 @Override void afterImport(){
  if(original==null||busy)return;
  fontList(face->{
   String family=face.optString("name");
   confirm("تضمين "+family,"سيُضاف تعريف الخط داخل الملف. لاستخدامه، تأكد أن خاصية font-family في تصميمك تطلب نفس الاسم. لن يتغير الملف حتى تحفظه.","إضافة",()->work(()->{
    String style=Fonts.embed(face);
    main.post(()->{
     if(isDestroyed()||busy)return;
     String text=code.getText().toString();
     if(text.contains(style)){toast("الخط مضمّن بالفعل");return;}
     String next=CodeFile.insert(text,style);
     try{original.encode(next);}catch(IOException e){toast("حجم الملف بعد التضمين أكبر من الحد");return;}
     int pos=next.indexOf(style);int start=pos>text.length()?text.length():pos;
     code.getText().insert(start,next.substring(start,start+next.length()-text.length()));
     toast("أُضيف تعريف الخط إلى الكود");
    });
   },"تعذر تضمين الخط. راجع حجم ملف الخط."));
  });
 }
 AtomicFile backup(){return new AtomicFile(new File(getFilesDir(),"backups/"+id+".bak"));}
 void keep(byte[] data)throws Exception{
  AtomicFile f=backup();FileOutputStream out=f.startWrite();
  try{out.write(data);f.finishWrite(out);}catch(Exception e){f.failWrite(out);throw e;}
  if(!Arrays.equals(data,CodeFile.read(f.openRead())))throw new IOException();
 }
 void write(byte[] data)throws Exception{
  try(OutputStream out=doc.file!=null?new FileOutputStream(doc.file):getContentResolver().openOutputStream(doc.uri,"wt")){
   if(out==null)throw new IOException();out.write(data);
  }
  if(!Arrays.equals(data,CodeFile.read(doc.open())))throw new IOException();
 }
 void confirmSave(){
  if(original==null||busy)return;
  if(!dirty){toast("لا توجد تعديلات");return;}
  confirm(doc.file==null?"حفظ في الملف الأصلي؟":"حفظ في النسخة المستوردة؟","سيحتفظ رواق بنسخة من المحتوى السابق قبل الحفظ.","حفظ",()->persist(null));
 }
 void persist(Uri copy){
  if(original==null||busy)return;
  if(copy!=null&&copy.equals(doc.uri)){toast("اختر اسمًا جديدًا للنسخة");return;}
  busy=true;code.setEnabled(false);state();
  String text=code.getText().toString();
  io.execute(()->{
   String message="تعذر الحفظ. أعد منح إذن الكتابة أو احفظ نسخة باسم آخر.";
   try{
    byte[] next=original.encode(text);
    if(copy!=null){
     try(OutputStream out=getContentResolver().openOutputStream(copy,"wt")){out.write(next);}
     if(!Arrays.equals(next,CodeFile.read(getContentResolver().openInputStream(copy))))throw new IOException();
     message="تم حفظ نسخة منفصلة. الأصل لم يتغير.";
    }else if(!Arrays.equals(original.raw,CodeFile.read(doc.open()))){
     message="تغيّر الملف خارج المحرّر. احفظ نسخة باسم آخر.";
    }else{
     keep(original.raw);
     try{write(next);}catch(Exception e){
      try{if(!Arrays.equals(CodeFile.read(doc.open()),original.raw))write(original.raw);}
      catch(Exception ignored){message="تعذر التحقق من الأصل. استعد النسخة السابقة من قائمة المحرّر.";}
      throw e;
     }
     CodeFile saved=new CodeFile(next);main.post(()->{original=saved;dirty=false;});
     message="تم الحفظ والتحقق من الملف";
    }
   }catch(Exception e){if(text.getBytes(original.encoding).length>CodeFile.MAX)message="الحجم يتجاوز ٦ ميجابايت";}
   toast(message);main.post(()->{busy=false;code.setEnabled(true);state();});
  });
 }
 @Override protected void onActivityResult(int req,int res,Intent data){
  super.onActivityResult(req,res,data);
  if(req==80&&res==RESULT_OK&&data!=null&&data.getData()!=null)persist(data.getData());
 }
 @Override public void onBackPressed(){
  if(busy)return;
  if(dirty&&!TextUtils.equals(original.text,code.getText()))confirm("تجاهل التعديلات؟","هناك تغييرات لم يتم حفظها.","تجاهل",this::finish);
  else finish();
 }
}
