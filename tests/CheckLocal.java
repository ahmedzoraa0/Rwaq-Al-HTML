package com.localpages.shelf;
import java.io.*;
import java.util.*;
import java.nio.charset.*;
import java.util.zip.*;
public class CheckLocal {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String html="<html>\r\n<head></head><body>العربية ✦</body></html>";
  for(String charset:new String[]{"UTF-8","UTF-16LE","UTF-16BE"}){
   byte[] bytes=("\uFEFF"+html).getBytes(charset);
   CodeFile page=new CodeFile(bytes);
   check(html.equals(page.text)&&Arrays.equals(bytes,page.encode(html)));
   String changed=CodeFile.insert(page.text,"<style>sample</style>");
   check(changed.contains("<style>sample</style>\n</head>"));
   check(new CodeFile(page.encode(changed)).text.equals(changed));
  }
  try{new CodeFile(new byte[]{(byte)255,1});throw new AssertionError();}catch(IOException expected){}
  try{CodeFile.read(new ByteArrayInputStream(new byte[CodeFile.MAX+1]));throw new AssertionError();}catch(IOException expected){}
  check(Resources.safe("الدليل/أداة.html")&&!Resources.safe("../escape.html")&&!Resources.safe("/root")&&!Resources.safe("foo\\bar"));
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(ZipOutputStream zip=new ZipOutputStream(bytes)){
   zip.putNextEntry(new ZipEntry("../bad.html"));zip.write(1);zip.closeEntry();
  }
  try{Catalog.unpack(new ByteArrayInputStream(bytes.toByteArray()),new File("test"));throw new AssertionError();}catch(IOException expected){}
  check(!new File("bad.html").exists());
  System.out.println("PASS encoding, font insertion, invalid and oversized data, paths, ZIP containment");
 }
}
