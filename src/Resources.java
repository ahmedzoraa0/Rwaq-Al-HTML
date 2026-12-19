package com.localpages.shelf;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.net.URLDecoder;
import java.util.regex.*;

/** Maps browser paths to entries in one already-authorized catalog. */
final class Resources {
 static String fold(String s){
  return Normalizer.normalize(s,Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
 }
 static boolean safe(String path){
  if(path==null||path.startsWith("/")||path.indexOf('\\')>=0||path.indexOf(0)>=0)return false;
  for(String p:path.split("/"))if(p.equals("..")||p.equals("."))return false;
  return true;
 }
 static String decode(String s){
  try{return URLDecoder.decode(s.replace("+","%2B"),"UTF-8");}
  catch(Exception e){return s;}
 }
 static final class Index{
  private final Map<String,Catalog.Doc> exact;
  private final Map<String,Catalog.Doc> fallback=new HashMap<>();
  Index(Map<String,Catalog.Doc> exact){this.exact=exact;}
  void add(Catalog.Doc f){
   String key=fold(f.root+"/"+f.path);
   if(fallback.containsKey(key))fallback.put(key,null);
   else fallback.put(key,f);
  }
  Catalog.Doc file(String root,String p){
   String key=root+"/"+p;
   Catalog.Doc d=exact.get(key);
   return d!=null?d:fallback.get(fold(key));
  }
  Catalog.Doc match(String root,String p){
   if(!safe(p))return null;
   Catalog.Doc d=file(root,p);
   if(d!=null)return d;
   String prefix=p.isEmpty()||p.endsWith("/")?p:p+"/";
   for(String index:new String[]{"index.html","index.htm","index.xhtml"}){
    d=file(root,prefix+index);if(d!=null)return d;
   }
   return null;
  }
  Catalog.Doc resolve(String root,String p,String context){
   if(root==null||!safe(p))return null;
   Catalog.Doc d=match(root,p);if(d!=null)return d;
   if(p.contains("%")){
    d=match(root,decode(p));if(d!=null)return d;
   }
   // Some projects use /assets/... inside a nested folder or a ZIP wrapper.
   if(context!=null&&safe(context)&&!p.isEmpty()){
    String base=Catalog.dir(context);
    while(!base.isEmpty()){
     d=match(root,base+"/"+p);if(d!=null)return d;
     base=Catalog.dir(base);
    }
   }
   return null;
  }
 }

}
