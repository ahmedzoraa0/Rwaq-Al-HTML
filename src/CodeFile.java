package com.localpages.shelf;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;

final class CodeFile {
 static final int MAX=6*1024*1024;
 static final int EDIT=1024*1024;
 final byte[] raw;
 final Charset encoding;
 final int bom;
 final String text;
 CodeFile(byte[] bytes)throws IOException{
  raw=bytes;
  boolean le=starts(255,254),be=starts(254,255);
  encoding=le?StandardCharsets.UTF_16LE:be?StandardCharsets.UTF_16BE:StandardCharsets.UTF_8;
  bom=le||be?2:starts(239,187,191)?3:0;
  text=encoding.newDecoder().decode(ByteBuffer.wrap(raw,bom,raw.length-bom)).toString();
  if(text.indexOf(0)>=0)throw new IOException();
 }
 boolean starts(int... v){
  if(raw.length<v.length)return false;
  for(int i=0;i<v.length;i++)if((raw[i]&255)!=v[i])return false;
  return true;
 }
 byte[] encode(String value)throws IOException{
  ByteBuffer b=encoding.newEncoder().encode(CharBuffer.wrap(value));
  if(b.remaining()+bom>MAX)throw new IOException();
  byte[] bytes=Arrays.copyOf(raw,b.remaining()+bom);
  b.get(bytes,bom,b.remaining());return bytes;
 }
 static byte[] read(InputStream stream)throws IOException{return read(stream,MAX);}
 static byte[] read(InputStream stream,int max)throws IOException{
  try(InputStream in=stream;ByteArrayOutputStream buf=new ByteArrayOutputStream()){
   byte[] b=new byte[16384];int n;
   while((n=in.read(b))!=-1){if(buf.size()+n>max)throw new IOException();buf.write(b,0,n);}
   return buf.toByteArray();
  }
 }
 static String insert(String text,String css){
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?i)</head\\s*>").matcher(text);
  if(!m.find()){
   m=java.util.regex.Pattern.compile("(?i)<body\\b").matcher(text);
   if(!m.find())return text+"\n"+css;
  }
  return text.substring(0,m.start())+css+"\n"+text.substring(m.start());
 }
}
