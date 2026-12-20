package com.localpages.shelf;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import org.json.*;

public class ArchiveProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 static Uri original(Catalog.Doc d){
  if(d.uri!=null)return d.uri;
  Uri.Builder b=new Uri.Builder().scheme("content").authority(Shelf.app.getPackageName()+".archive").appendPath(d.root);
  for(String p:d.path.split("/"))b.appendPath(p);
  return b.build();
 }
 File lookup(Uri uri)throws FileNotFoundException{
  try{
   String[] parts=uri.getPath().substring(1).split("/",2);
   String id=parts[0],path=parts[1];
   if(id.equals("preview")&&path.matches("[a-f0-9]{24}[.]html")){
    File preview=new File(getContext().getCacheDir(),"previews/"+path);
    if(preview.isFile())return preview;
    throw new FileNotFoundException();
   }
   if(!id.matches("[a-f0-9]{24}")||!Resources.safe(path)||!Catalog.ext(path).matches("html|htm|xhtml"))throw new IOException();
   JSONArray roots=Shelf.roots();
   for(int i=0;i<roots.length();i++){
    JSONObject source=roots.getJSONObject(i);
    if(!source.optBoolean("zip")||!id.equals(source.optString("id")))continue;
    File base=new File(getContext().getFilesDir(),"imports/"+id);
    File f=new File(base,path).getCanonicalFile();
    if(f.getPath().startsWith(base.getCanonicalPath()+"/")&&f.isFile())return f;
   }
  }catch(Exception ignored){}
  throw new FileNotFoundException();
 }
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(lookup(u),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri u,String[] cols,String sel,String[] args,String sort){
  if(cols==null)cols=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor c=new MatrixCursor(cols);
  try{
   File f=lookup(u);MatrixCursor.RowBuilder row=c.newRow();
   for(String k:cols)row.add(OpenableColumns.DISPLAY_NAME.equals(k)?f.getName():OpenableColumns.SIZE.equals(k)?Long.valueOf(f.length()):null);
  }catch(IOException ignored){}
  return c;
 }
 public String getType(Uri u){return "text/html";}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
