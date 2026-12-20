package com.localpages.shelf;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.IntConsumer;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class GitHub {
 private static HttpsURLConnection request(URL url)throws IOException{
  HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
  c.setInstanceFollowRedirects(false);
  c.setUseCaches(false);
  c.setConnectTimeout(12000);c.setReadTimeout(20000);
  c.setRequestProperty("User-Agent","Riwaq-Android");
  return c;
 }
 static Release latest(String current)throws Exception{
  HttpsURLConnection c=request(new URL(Release.LATEST));
  try{
   c.setRequestProperty("Accept","application/vnd.github+json");
   if(c.getResponseCode()!=200)throw new IOException();
   return parse(new JSONObject(new String(CodeFile.read(c.getInputStream(),1024*1024),StandardCharsets.UTF_8)),current);
  }finally{c.disconnect();}
 }
 static Release parse(JSONObject data,String current)throws Exception{
  if(data.getBoolean("draft")||data.getBoolean("prerelease"))return null;
  String tag=data.getString("tag_name");
  if(!Release.newer(tag,current))return null;
  JSONArray assets=data.getJSONArray("assets");
  for(int i=0;i<assets.length();i++){
   JSONObject a=assets.getJSONObject(i);
   String name=a.getString("name");
   if(name.equals("Riwaq-"+Release.version(tag)+".apk")&&"uploaded".equals(a.optString("state")))
    return new Release(tag,name,a.getString("browser_download_url"),a.getLong("size"),a.optString("digest"));
  }
  throw new IOException("No complete release APK");
 }
 static void download(Release r,File part,IntConsumer progress)throws Exception{
  URL next=new URL(r.url);
  for(int redirects=0;redirects<=5&&Release.allowed(next);redirects++){
   HttpsURLConnection c=request(next);
   try{
    c.setRequestProperty("Accept-Encoding","identity");
    int status=c.getResponseCode();
    if(status==301||status==302||status==303||status==307||status==308){
     String location=c.getHeaderField("Location");
     if(location==null)throw new IOException();
     next=new URL(next,location);continue;
    }
    if(status!=200||(c.getContentLengthLong()>=0&&c.getContentLengthLong()!=r.size))throw new IOException();
    try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(part)){
     r.transfer(in,out,progress);
     out.getFD().sync();
    }
    return;
   }finally{c.disconnect();}
  }
  throw new IOException();
 }
}
