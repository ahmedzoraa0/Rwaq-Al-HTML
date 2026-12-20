package com.localpages.shelf;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;

import org.json.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.security.MessageDigest;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;

final class Catalog {
 static String id(String s){
  try{byte[] b=MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));StringBuilder x=new StringBuilder();for(int i=0;i<12;i++)x.append(String.format(Locale.US,"%02x",b[i]&255));return x.toString();}catch(Exception e){throw new IllegalStateException(e);}
 }
 static String str(InputStream in,int max)throws IOException{
  try(InputStream s=in;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while(o.size()<max&&(n=s.read(b,0,Math.min(max-o.size(),8192)))>0)o.write(b,0,n);return o.toString("UTF-8");}
 }
 static String ext(String s){return s.substring(s.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);}
 static String dir(String s){int i=s.lastIndexOf('/');return i<0?"":s.substring(0,i);}
 static String name(String s){return s.substring(s.lastIndexOf('/')+1);}
 static String relative(String from,String ref){
  ref=ref.replace((char)92,'/').trim().split("[?#]",2)[0];
  if(ref.isEmpty()||ref.startsWith("//")||ref.contains(":")||ref.contains("\\"))return null;
  String s=(ref.startsWith("/")||dir(from).isEmpty()?"":dir(from)+"/")+Resources.decode(ref);
  LinkedList<String> parts=new LinkedList<>();
  for(String part:s.split("/")){if(part.equals("..")){if(!parts.isEmpty())parts.removeLast();}else if(!part.equals(".")&&!part.isEmpty())parts.add(part);}
  return String.join("/",parts);
 }
 static class Doc {
  final String path,root,id;final long size,modified;final Uri uri;final File file;
  String title="",favicon="";byte[] embedded;
  Doc(String r,String p,Uri u,File f,long s,long m){root=r;path=p;id=id(r+"/"+p);uri=u;file=f;size=s;modified=m;}
  InputStream open()throws IOException{InputStream in=file!=null?new FileInputStream(file):Shelf.app.getContentResolver().openInputStream(uri);if(in==null)throw new FileNotFoundException();return in;}
  boolean html(){String e=ext(path);return e.equals("html")||e.equals("htm")||e.equals("xhtml");}
  JSONObject json()throws Exception{return new JSONObject().put("id",id).put("root",root).put("path",path).put("title",title).put("size",size).put("date",modified).put("ico",favicon);}
 }
 static final Pattern TITLE=Pattern.compile("(?is)<title\\b[^>]*>(.{1,512}?)</title\\s*>");
 static final Pattern LINK=Pattern.compile("(?is)<link\\b[^>]{1,60000}>");
 static final Pattern ICON=Pattern.compile("(?i)\\brel\\s*=\\s*['\"]?[^>]*?\\bicon\\b");
 static final Pattern HREF=Pattern.compile("(?i)\\bhref\\s*=\\s*['\"]?([^'\"\\s>]+)");
 static final Pattern RESOURCE=Pattern.compile("(?is)(?:<(?:img|script|audio|video|source|link|iframe)\\b[^>]{0,2048}?\\s(?:src|href)\\s*=\\s*|url\\(\\s*)(?:\"([^\"]+)\"|'([^']+)'|([^\\s'\"<>)]+))");
 final Map<String,Doc> files=new LinkedHashMap<>(),byId=new HashMap<>();
 final Resources.Index paths=new Resources.Index(files);
 final ArrayList<Doc> pages=new ArrayList<>();
 final JSONArray warnings=new JSONArray(),roots=new JSONArray();
 final HashMap<String,String> labels=new HashMap<>();
 String primary="";
 int count;
 boolean limit;
 Catalog(){}
 void add(Doc d){files.put(d.root+"/"+d.path,d);byId.put(d.id,d);paths.add(d);if(d.html())pages.add(d);}
 void scan(JSONArray list,Catalog old)throws Exception{
  for(int i=0;i<list.length();i++){
   JSONObject r=list.getJSONObject(i);String k=r.getString("id"),label=r.getString("label");
   if(i==0)primary=k;
   roots.put(new JSONObject().put("id",k).put("label",label).put("zip",r.has("zip")));labels.put(k,label);
   count=0;limit=false;
   try{if(r.has("single")){
     Uri source=Uri.parse(r.getString("uri"));
     try(Cursor c=Shelf.app.getContentResolver().query(source,new String[]{Document.COLUMN_DISPLAY_NAME,Document.COLUMN_SIZE},null,null,null)){
      if(c==null||!c.moveToFirst())throw new FileNotFoundException();
      String display=c.getString(0);
      if(display==null||display.trim().isEmpty())display=label;
      if(display==null||display.trim().isEmpty())throw new FileNotFoundException();
      add(new Doc(k,display,source,null,c.isNull(1)?-1:c.getLong(1),0));
     }
    }else if(r.has("zip"))walk(k,null,new File(Shelf.app.getFilesDir(),"imports/"+k),"",0);
    else {Uri u=Uri.parse(r.getString("uri"));walk(k,DocumentsContract.buildDocumentUriUsingTree(u,DocumentsContract.getTreeDocumentId(u)),null,"",0);}
   }catch(Exception e){warnings.put("تعذرت قراءة "+label+"، أعد اختيار المجلد.");}
   if(limit)warnings.put("بعض عناصر "+label+" لم تُفحص. الحد ٥٠ ألف عنصر أو ٤٠ مستوى لكل مجلد رئيسي.");
  }
  for(Doc d:pages){
   Doc before=old.byId.get(d.id);
   if(before!=null&&d.modified>0&&before.modified==d.modified&&before.size==d.size){d.title=before.title;d.favicon=before.favicon;d.embedded=before.embedded;continue;}
   try{
    String head=str(d.open(),65536);
    Matcher t=TITLE.matcher(head);
    if(t.find())d.title=android.text.Html.fromHtml(t.group(1).replace("<","&lt;"),0).toString().trim().replaceAll("\\s+"," ");
    Matcher l=LINK.matcher(head);while(l.find()){String tag=l.group();Matcher h=HREF.matcher(tag);if(ICON.matcher(tag).find()&&h.find()){String href=h.group(1);
     if(href.startsWith("data:image/")&&href.contains(";base64,")){
      try{d.embedded=android.util.Base64.decode(href.substring(href.indexOf(',')+1),0);break;}catch(Exception ignore){}
     }
     String f=relative(d.path,href);if(f!=null&&icon(d,f))break;}}
    if(d.embedded==null&&d.favicon.isEmpty()&&!icon(d,relative(d.path,"favicon.ico")))icon(d,"favicon.ico");
   }catch(Exception e){if(warnings.length()<8)warnings.put("تعذرت قراءة عنوان "+d.path);}
  }
 }
 boolean icon(Doc d,String p){Doc f=paths.resolve(d.root,p,d.path);if(f==null||f.size>524288||!ext(p).matches("png|jpe?g|ico|webp|gif|svg|avif"))return false;d.favicon=f.id;return true;}
 void walk(String root,Uri u,File local,String prefix,int depth)throws Exception{
  if(depth>40||count>=50000){limit=true;return;}
  if(local!=null){File[] ls=local.listFiles();if(ls==null)throw new IOException();for(File f:ls){
   if(++count>50000){limit=true;break;}String path=prefix+f.getName();
   if(f.isDirectory())walk(root,null,f,path+"/",depth+1);else add(new Doc(root,path,null,f,f.length(),f.lastModified()));
  }return;}
  String[] cols={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED};
  ArrayList<Doc> dirs=new ArrayList<>();
  try(Cursor c=Shelf.app.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(u,DocumentsContract.getDocumentId(u)),cols,null,null,null)){
   if(c==null)throw new IOException();
   while(c.moveToNext()){
    if(++count>50000){limit=true;break;}
    String n=c.getString(1);if(n==null||n.trim().isEmpty()||n.contains("/")||n.equals(".")||n.equals(".."))continue;
    Doc d=new Doc(root,prefix+n,DocumentsContract.buildDocumentUriUsingTree(u,c.getString(0)),null,c.isNull(3)?-1:c.getLong(3),c.getLong(4));
    if(Document.MIME_TYPE_DIR.equals(c.getString(2)))dirs.add(d);else add(d);
   }
  }
  for(Doc d:dirs){if(count>=50000){limit=true;break;}try{walk(root,d.uri,null,d.path+"/",depth+1);}catch(Exception e){if(warnings.length()<8)warnings.put("تعذر فتح "+d.path);}}
 }
 static final Pattern FAMILY=Pattern.compile("(?i)font-family\\s*:\\s*([^;{}<>]{1,256})");
 static final Pattern DECLARED=Pattern.compile("(?is)@font-face\\s*\\{[^}]{0,4096}?font-family\\s*:\\s*([^;}]{1,128})");
 static final Pattern GOOGLE=Pattern.compile("(?i)[?&]family=([^&'\"<>\\s]+)");
 static void names(Set<String> dest,String names,boolean lower){
  for(String name:names.split("[,|]")){
   name=name.split("[:!]",2)[0].replace("'","").replace("\"","").trim();
   if(dest.size()>=64||name.isEmpty()||name.length()>80||name.contains("(")||name.matches("(?i)(sans-serif|serif|system-ui|monospace|inherit|initial|cursive|fantasy|revert|unset)"))continue;
   dest.add(lower?name.toLowerCase(Locale.ROOT):name);
  }
 }
 JSONObject inspectFonts(Doc page)throws Exception{
  LinkedHashSet<String> names=new LinkedHashSet<>(),embedded=new LinkedHashSet<>(),missing=new LinkedHashSet<>();
  ArrayDeque<Doc> queue=new ArrayDeque<>();queue.add(page);
  HashSet<String> visited=new HashSet<>();
  int budget=4*1024*1024;
  while(!queue.isEmpty()&&visited.size()<50&&budget>0){
   Doc d=queue.remove();if(!visited.add(d.id))continue;
   String data=str(d.open(),Math.min(budget,512*1024));budget-=data.getBytes(StandardCharsets.UTF_8).length;
   Matcher family=FAMILY.matcher(data);while(family.find())names(names,family.group(1),false);
   Matcher css=DECLARED.matcher(data);while(css.find())names(embedded,css.group(1),true);
   Matcher google=GOOGLE.matcher(data);while(google.find())names(names,Uri.decode(google.group(1).replace('+',' ')),false);
   Matcher links=RESOURCE.matcher(data);
   while(links.find()){
    String path=relative(d.path,links.group(1)!=null?links.group(1):links.group(2)!=null?links.group(2):links.group(3));
    if(path==null||path.isEmpty())continue;
    Doc child=paths.resolve(d.root,path,d.path);
    if(child!=null&&ext(path).equals("css")&&queue.size()<100)queue.add(child);
    if(child==null&&ext(path).matches("ttf|woff2?|otf")&&missing.size()<50)missing.add(path);
   }
  }
  return new JSONObject().put("names",new JSONArray(names)).put("embedded",new JSONArray(embedded)).put("missing",new JSONArray(missing));
 }
 JSONArray check(Doc d)throws Exception{
  LinkedHashSet<String> missing=new LinkedHashSet<>();HashSet<String> seen=new HashSet<>();ArrayDeque<Doc> q=new ArrayDeque<>();q.add(d);
  int budget=4*1024*1024;
  while(!q.isEmpty()&&seen.size()<80&&missing.size()<100&&budget>0){
   Doc f=q.poll();if(!seen.add(f.id))continue;
   String data=str(f.open(),Math.min(budget,512*1024));budget-=data.getBytes(StandardCharsets.UTF_8).length;
   Matcher m=RESOURCE.matcher(data);
   while(m.find()&&missing.size()<100){
    String path=relative(f.path,m.group(1)!=null?m.group(1):m.group(2)!=null?m.group(2):m.group(3));if(path==null||path.isEmpty())continue;
    Doc a=paths.resolve(f.root,path,f.path);if(a==null){missing.add(path);}else if(ext(path).equals("css")&&q.size()<100)q.add(a);
   }
  }
  return new JSONArray(missing);
 }
 static void delete(File f){if(f.isDirectory()){File[] l=f.listFiles();if(l!=null)for(File x:l)delete(x);}f.delete();}
 static void unpack(InputStream input,File dst)throws IOException{
  long sum=0;int count=0;boolean html=false;
  if(!dst.mkdirs())throw new IOException();
  try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(input))){
   ZipEntry e;byte[] b=new byte[32768];
   while((e=z.getNextEntry())!=null){
    String n=e.getName().replace('\\','/');
    if(++count>20000||n.startsWith("/")||n.length()>1024||n.split("/").length>40||Arrays.asList(n.split("/")).contains(".."))throw new IOException();
    File f=new File(dst,n);if(!f.getCanonicalPath().startsWith(dst.getCanonicalPath()+"/")||f.isFile())throw new IOException();
    if(e.isDirectory()){f.mkdirs();continue;}f.getParentFile().mkdirs();
    if(ext(n).matches("html|htm|xhtml"))html=true;
    try(OutputStream o=new FileOutputStream(f)){int r;while((r=z.read(b))!=-1){if((sum+=r)>536870912)throw new IOException();o.write(b,0,r);}}
   }
   if(!html)throw new IOException();
  }catch(Exception e){delete(dst);throw new IOException(e);}
 }
}
