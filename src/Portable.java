package com.localpages.shelf;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Create a bounded, read-only preview without granting a browser directory access. */
final class Portable {
 interface Lookup { byte[] read(String path,int limit)throws IOException; }
 static final int LIMIT=12*1024*1024;
 private static final Pattern TAG=Pattern.compile("(?is)<(?:img|link|source|input|script)\\b[^>]{1,16384}>");
 private static final Pattern ATTR=Pattern.compile("(?i)\\s(?:src|href)\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)'|([^\\s>]+))");
 private static final Pattern CSS=Pattern.compile("(?i)(?:url\\(\\s*|@import\\s+)(?:\"([^\"]{1,2048})\"|'([^']{1,2048})'|([^'\")\\s;]{1,2048}))");
 private final Lookup lookup;
 private final Set<String> stack=new HashSet<>();
 private int remaining=8*1024*1024, references;
 int embedded,missing;
 Portable(Lookup lookup){this.lookup=lookup;}
 private String mime(String path){
  switch(Catalog.ext(path)){
   case "js":return "text/javascript";
   case "css":return "text/css;charset=utf-8";
   case "png":case "gif":case "webp":case "avif":return "image/"+Catalog.ext(path);
   case "jpeg":case "jpg":return "image/jpeg";
   case "svg":return "image/svg+xml";
   case "ico":return "image/x-icon";
   case "ttf":case "otf":case "woff":case "woff2":return "font/"+Catalog.ext(path);
   default:return null;
  }
 }
 private String resource(String from,String ref)throws IOException{
  if(ref.length()>2048)return null;
  String path=Catalog.relative(from,ref.replace("&amp;","&"));
  if(path==null||!Resources.safe(path)||stack.contains(path))return null;
  String type=mime(path);
  if(type==null)return null;
  if(++references>512||stack.size()>=5)throw new IOException();
  byte[] bytes=lookup.read(path,remaining);
  if(bytes==null){missing++;return null;}
  remaining-=bytes.length;
  if(type.startsWith("text/css")){
   stack.add(path);
   String css=replace(new CodeFile(bytes).text,CSS,path);
   stack.remove(path);
   bytes=css.getBytes(StandardCharsets.UTF_8);
  }
  if(bytes.length>LIMIT*3/4)throw new IOException();
  embedded++;
  int hash=ref.indexOf('#');
  String suffix=hash>=0&&ref.substring(hash).matches("#[a-zA-Z0-9_.-]+")?ref.substring(hash):"";
  return "data:"+type+";base64,"+Base64.getEncoder().encodeToString(bytes)+suffix;
 }
 private String replace(String source,Pattern pattern,String from)throws IOException{
  Matcher m=pattern.matcher(source);StringBuilder out=new StringBuilder();int start=0;
  while(m.find()){
   int group=pattern==TAG?0:m.start(1)>=0?1:m.start(2)>=0?2:3;
   String value=pattern==TAG?replace(m.group(),ATTR,from):resource(from,m.group(group));
   if(value==null)continue;
   if((long)out.length()+m.start(group)-start+value.length()>LIMIT)throw new IOException();
   out.append(source,start,m.start(group)).append(value);start=m.end(group);
  }
  if(out.length()+source.length()-start>LIMIT)throw new IOException();
  return out.append(source,start,source.length()).toString();
 }
 String build(String html,String path)throws IOException{
  if(Pattern.compile("(?i)<base\\s+[^>]*href\\s*=").matcher(html).find())throw new IOException();
  return replace(replace(html,CSS,path),TAG,path);
 }
 static Catalog.Doc preview(Catalog cat,Catalog.Doc page,File cache)throws Exception{
  Portable p=new Portable((path,max)->{
   Catalog.Doc d=cat.paths.file(page.root,path);
   if(d==null)return null;
   return CodeFile.read(d.open(),max);
  });
  CodeFile input=new CodeFile(CodeFile.read(page.open(),2*1024*1024));
  String text=p.build(input.text,page.path);
  if(p.embedded==0)throw new IOException();
  File dir=new File(cache,"previews");
  File[] old=dir.listFiles();
  if(old!=null)for(File f:old)if(f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
  File file=new File(dir,page.id+".html");
  SafeSave.atomic(file,("\ufeff"+text).getBytes(StandardCharsets.UTF_8));
  if(p.missing>0)Shelf.toast("بعض المرفقات غير متاحة. راجع مجلد المشروع.");
  return new Catalog.Doc(page.root,page.path,android.net.Uri.parse("content://"+Shelf.app.getPackageName()+".archive/preview/"+file.getName()),null,file.length(),file.lastModified());
 }
}
