package com.localpages.shelf;

import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.system.Os;
import android.system.OsConstants;
import java.io.*;
import java.util.*;
import static com.localpages.shelf.SafeSave.Result;

final class Documents {
 private static final class Descriptor implements SafeSave.Target {
  final FileDescriptor fd;
  Descriptor(FileDescriptor fd){this.fd=fd;}
  public void check(byte[] before)throws Exception{
   if(!OsConstants.S_ISREG(Os.fstat(fd).st_mode)||Os.lseek(fd,0,OsConstants.SEEK_END)!=before.length)
    throw new IOException();
   byte[] buf=new byte[16384];
   for(int at=0;at<before.length;){
    int n=Os.pread(fd,buf,0,Math.min(buf.length,before.length-at),at);
    if(n<=0)throw new IOException();
    for(int j=0;j<n;j++)if(buf[j]!=before[at+j])throw new IOException();
    at+=n;
   }
   Os.fsync(fd);
  }
  public void write(byte[] bytes)throws Exception{
   for(int at=0;at<bytes.length;){
    int count=Os.pwrite(fd,bytes,at,Math.min(bytes.length-at,65536),at);
    if(count<=0)throw new IOException();
    at+=count;
   }
   Os.fsync(fd);
   if(Os.fstat(fd).st_size>bytes.length)Os.ftruncate(fd,bytes.length);
   Os.fsync(fd);
  }
 }
 static Result overwrite(Uri uri,byte[] old,byte[] next){
  Result state=Result.CANCELLED;
  try(ParcelFileDescriptor p=Shelf.app.getContentResolver().openFileDescriptor(uri,"rw")){
   if(p==null)return state;
   state=SafeSave.update(new Descriptor(p.getFileDescriptor()),old,next);
  }catch(Exception e){
   if(state==Result.SAVED)return Result.UNVERIFIED;
   if(state==Result.RESTORED)return Result.RECOVER;
   return state;
  }
  SafeSave.Reader reader=()->CodeFile.read(Shelf.app.getContentResolver().openInputStream(uri));
  if(state==Result.SAVED)return SafeSave.verify(reader,next);
  if(state==Result.RESTORED&&SafeSave.verify(reader,old)!=Result.SAVED)return Result.RECOVER;
  return state;
 }
 static Result save(Catalog.Doc doc,Uri copy,byte[] before,byte[] after)throws Exception{
  if(copy!=null){
   // CREATE_DOCUMENT must yield a new empty destination, even with a different URI alias.
   if(CodeFile.read(Shelf.app.getContentResolver().openInputStream(copy)).length!=0)return Result.CONFLICT;
   return overwrite(copy,new byte[0],after);
  }
  if(!Arrays.equals(before,CodeFile.read(doc.open())))return Result.CONFLICT;
  SafeSave.snapshot(Shelf.app.getFilesDir(),doc.id,before);
  if(doc.file==null)return overwrite(doc.uri,before,after);
  if(!Arrays.equals(before,CodeFile.read(doc.open())))return Result.CONFLICT;
  SafeSave.atomic(doc.file,after);
  return SafeSave.verify(()->CodeFile.read(doc.open()),after);
 }
}
