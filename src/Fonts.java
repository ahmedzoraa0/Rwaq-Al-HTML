package com.localpages.shelf;

import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class Fonts {
 static final int MAX_SIZE=20*1024*1024;
 static final String KEY="imported-fonts";
 private static File directory(){return new File(Shelf.app.getFilesDir(),"font-library");}
 static JSONArray custom(){
  try{return new JSONArray(Shelf.prefs.getString(KEY,"[]"));}catch(Exception e){return new JSONArray();}
 }
 static volatile JSONArray packaged;
 static JSONArray defaults()throws Exception{
  if(packaged==null)packaged=new JSONArray(Catalog.str(Shelf.app.getAssets().open("fonts/families.json"),65536));
  return packaged;
 }
 static JSONArray all()throws Exception{
  JSONArray list=new JSONArray();
  for(JSONArray src:new JSONArray[]{defaults(),custom()})
   for(int i=0;i<src.length();i++)list.put(src.getJSONObject(i));
  return list;
 }
 static String clean(String value){
  String v=value.replaceAll("[^\\p{L}\\p{M}\\p{N} _.-]","").trim();
  return v.substring(0,Math.min(80,v.length()));
 }
 static String embed(JSONObject face)throws Exception{
  String file=face.getString("file");
  if(!file.matches("[a-zA-Z0-9_-]+\\.(woff2|woff|otf|ttf)"))throw new IOException();
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  try(InputStream in=face.optBoolean("custom")?new FileInputStream(new File(directory(),file)):Shelf.app.getAssets().open("fonts/"+file)){
   byte[] b=new byte[8192];int n;
   while((n=in.read(b))>0){if(buf.size()+n>CodeFile.MAX/2)throw new IOException();buf.write(b,0,n);}
  }
  String data=android.util.Base64.encodeToString(buf.toByteArray(),android.util.Base64.NO_WRAP);
  return "<style>@font-face{font-family:'"+clean(face.getString("name"))+"';font-weight:"+face.getString("weight")+";font-style:"+(face.optBoolean("italic")?"italic":"normal")+";font-display:swap;src:url('data:font/"+Catalog.ext(file)+";base64,"+data+"')}</style>";
 }
 static void save(JSONArray list)throws IOException{
  if(!Shelf.prefs.edit().putString(KEY,list.toString()).commit())throw new IOException();
 }
 static synchronized void remove(String file)throws Exception{
  JSONArray a=custom();
  for(int i=0;i<a.length();i++)if(file.equals(a.getJSONObject(i).getString("file"))){
   a.remove(i);save(a);new File(directory(),file).delete();break;
  }
 }
 static synchronized void rename(String file,String name,int weight,boolean italic)throws Exception{
  name=clean(name);
  if(name.isEmpty()||weight<1||weight>1000)throw new IOException();
  JSONArray a=custom();
  for(int i=0;i<a.length();i++){
   JSONObject f=a.getJSONObject(i);if(!file.equals(f.getString("file")))continue;
   f.put("name",name).put("weight",String.valueOf(weight)).put("italic",italic);save(a);return;
  }
  throw new IOException();
 }
 static String fontType(int magic)throws IOException{
  switch(magic){
   case 0x00010000:case 0x74727565:return "ttf";
   case 0x4f54544f:return "otf";
   case 0x774f4646:return "woff";
   case 0x774f4632:return "woff2";
   default:throw new IOException();
  }
 }
 static synchronized void add(Uri uri)throws Exception{
  String display="My Font";
  try(android.database.Cursor c=Shelf.app.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)display=c.getString(0);
  }
  directory().mkdirs();
  File tmp=File.createTempFile("font-",".tmp",directory());
  try{
   java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
   try(InputStream in=Shelf.app.getContentResolver().openInputStream(uri);FileOutputStream o=new FileOutputStream(tmp)){
    byte[] buf=new byte[16384];int n,total=0;
    while((n=in.read(buf))>0){if((total+=n)>MAX_SIZE)throw new IOException();o.write(buf,0,n);digest.update(buf,0,n);}
   }
   String ext;
   try(DataInputStream data=new DataInputStream(new FileInputStream(tmp))){ext=fontType(data.readInt());}
   if(tmp.length()<100)throw new IOException();
   String key=Catalog.id(Arrays.toString(digest.digest()))+"."+ext;
   JSONArray a=custom();
   for(int i=0;i<a.length();i++)if(key.equals(a.getJSONObject(i).getString("file")))return;
   String name=clean(display.replaceFirst("(?i)\\.(ttf|otf|woff2?)$","").replaceFirst("(?i)[-_ ](regular|thin|medium|light|italic|bold|black|semibold|extrabold|variable).*","").replace('_',' '));
   if(name.isEmpty())name="My Font";
   String lower=display.toLowerCase(Locale.ROOT);
   int w=lower.contains("black")?900:lower.contains("extrabold")?800:lower.contains("semibold")?600:lower.contains("bold")?700:lower.contains("medium")?500:lower.contains("light")?300:lower.contains("thin")?100:400;
   a.put(new JSONObject().put("name",name).put("weight",String.valueOf(w)).put("file",key).put("custom",true).put("italic",lower.contains("italic")));
   if(!tmp.renameTo(new File(directory(),key)))throw new IOException();
   save(a);
  }finally{tmp.delete();}
 }
}
