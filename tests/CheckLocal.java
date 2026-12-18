package com.localpages.shelf;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import java.util.*;
class CheckLocal {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 static void zip(String name,boolean good)throws Exception{
  ByteArrayOutputStream data=new ByteArrayOutputStream();
  try(ZipOutputStream z=new ZipOutputStream(data)){z.putNextEntry(new ZipEntry(name));z.write("مرحبا".getBytes("UTF-8"));z.closeEntry();}
  File dest=new File("test-files/check-"+UUID.randomUUID());
  try{Catalog.unpack(new ByteArrayInputStream(data.toByteArray()),dest);check(good);check(new File(dest,name).isFile());}catch(IOException e){check(!good);check(!dest.exists());}finally{Catalog.delete(dest);}
 }
 public static void main(String[] a)throws Exception{
  zip("index.html",true);zip("مجلد/صفحة.xhtml",true);zip("foo/../index.html",false);zip("img.png",false);zip("/img.htm",false);zip("..\\index.html",false);
  check(Arrays.equals(Http.bounds("bytes=0-3",8),new long[]{0,3,1}));check(Arrays.equals(Http.bounds("bytes=-5",8),new long[]{3,7,1}));check(Http.bounds("bytes=8-",8)==null);
  Http first=new Http(),other=new Http();first.start(8734);check(first.running());try{other.start(8734);throw new AssertionError();}catch(IOException good){}first.stop();other.start(8734);other.stop();
  check(Catalog.type("style.css").equals("text/css"));check(Catalog.type("app.mjs").equals("text/javascript"));check(Catalog.type("font.woff2").equals("font/woff2"));
  System.out.println("OK · ZIP, path checks, MIME, range, port conflict, restart");
 }
}
