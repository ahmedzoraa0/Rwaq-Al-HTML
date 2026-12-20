package com.localpages.shelf;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Preparation, writing and post-commit verification are distinct phases. */
final class SafeSave {
 enum Result { SAVED, UNVERIFIED, CONFLICT, RESTORED, RECOVER, CANCELLED }
 interface Reader {byte[] read() throws Exception;}
 interface Target {
  void check(byte[] old) throws Exception;
  void write(byte[] bytes) throws Exception;
 }
 static Result verify(Reader read,byte[] expected){
  try{if(Arrays.equals(read.read(),expected))return Result.SAVED;}
  catch(Exception unavailable){}
  return Result.UNVERIFIED;
 }
 static Result update(Target target,byte[] before,byte[] after){
  try{target.check(before);}
  catch(Exception e){return Result.CANCELLED;}
  try{target.write(after);return Result.SAVED;}
  catch(Exception interrupted){
   // Only an actual failed write may trigger repair. A delayed read never does.
   try{target.write(before);return Result.RESTORED;}
   catch(Exception failed){return Result.RECOVER;}
  }
 }
 static void atomic(File dest,byte[] data)throws IOException{
  File parent=dest.getParentFile();
  if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException();
  File tmp=File.createTempFile(".rwq-", ".part",parent);
  try{
   try(FileOutputStream stream=new FileOutputStream(tmp)){
    stream.write(data);stream.getFD().sync();
   }
   if(!Arrays.equals(Files.readAllBytes(tmp.toPath()),data))throw new IOException();
   Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{tmp.delete();}
 }
 static File[] history(File base,String id){
  File folder=new File(base,"backups");
  File[] all=folder.listFiles((p,n)->n.equals(id+".bak")||n.startsWith(id+"-")&&n.endsWith(".bak"));
  if(all==null)return new File[0];
  Arrays.sort(all,(a,b)->Long.compare(b.lastModified(),a.lastModified()));return all;
 }
 static File snapshot(File base,String id,byte[] bytes)throws IOException{
  File dst=new File(base,"backups/"+id+"-"+System.currentTimeMillis()+"-"+UUID.randomUUID()+".bak");
  atomic(dst,bytes);
  File[] all=history(base,id);
  for(int i=5;i<all.length;i++)if(!all[i].equals(dst))all[i].delete();
  return dst;
 }
}
