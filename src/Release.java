package com.localpages.shelf;

import java.io.*;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Only accept the universal, signed production APK for the exact stable tag. */
final class Release {
 static final String REPO="ahmedzoraa0/Rwaq-Al-HTML";
 static final String LATEST="https://api.github.com/repos/"+REPO+"/releases/latest";
 final String version,url,digest;
 final long size;

 static String version(String tag)throws IOException{
  if(!tag.matches("v?[0-9]{1,9}\\.[0-9]{1,9}\\.[0-9]{1,9}"))throw new IOException();
  return tag.startsWith("v")?tag.substring(1):tag;
 }
 static boolean newer(String tag,String current)throws IOException{
  String[] a=version(tag).split("\\."),b=version(current).split("\\.");
  for(int i=0;i<3;i++){
   int delta=Integer.parseInt(a[i])-Integer.parseInt(b[i]);
   if(delta!=0)return delta>0;
  }
  return false;
 }
 Release(String tag,String name,String link,long bytes,String hash)throws IOException{
  version=version(tag);
  url="https://github.com/"+REPO+"/releases/download/"+tag+"/"+name;
  if(!name.equals("Riwaq-"+version+".apk")||!url.equals(link)||bytes<=0||bytes>128L*1024*1024
     ||!hash.matches("sha256:[0-9a-f]{64}"))throw new IOException();
  size=bytes;digest=hash.substring(7);
 }
 static boolean allowed(URL url){
  String host=url.getHost().toLowerCase(Locale.ROOT);
  return url.getProtocol().equals("https")&&url.getUserInfo()==null&&(url.getPort()==-1||url.getPort()==443)
   &&(host.equals("github.com")||host.equals("release-assets.githubusercontent.com")
    ||host.equals("objects.githubusercontent.com")||host.equals("github-releases.githubusercontent.com"));
 }
 void transfer(InputStream in,OutputStream out,IntConsumer progress)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");
  byte[] buf=new byte[32768];long total=0;int previous=-1;
  for(int n;(n=in.read(buf))!=-1;){
   total+=n;
   if(total>size)throw new IOException();
   md.update(buf,0,n);out.write(buf,0,n);
   int percent=(int)(total*100/size);
   if(percent!=previous){progress.accept(percent);previous=percent;}
  }
  StringBuilder hex=new StringBuilder();
  for(byte b:md.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
  if(total!=size||!digest.contentEquals(hex))throw new IOException();
 }
}
