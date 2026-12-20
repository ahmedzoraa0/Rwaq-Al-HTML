package com.localpages.shelf;

import android.net.Uri;
import java.io.*;

/** Reuse the read-only provider operations, never its HTML path resolution. */
public final class UpdateProvider extends ArchiveProvider {
 static Uri uri(){return Uri.parse("content://"+Shelf.app.getPackageName()+".update/Riwaq.apk");}
 static File apk(){return new File(Shelf.app.getCacheDir(),"Riwaq.apk");}
 @Override File lookup(Uri u)throws FileNotFoundException{
  if(!uri().equals(u)||!apk().isFile())throw new FileNotFoundException();
  return apk();
 }
 @Override public String getType(Uri u){return "application/vnd.android.package-archive";}
}
