package com.localpages.shelf;

import java.io.File;

/** Optional live check using tag, name, URL, bytes, digest from the GitHub release API. */
public final class CheckDownload {
 public static void main(String[] args)throws Exception{
  Release release=new Release(args[0],args[1],args[2],Long.parseLong(args[3]),args[4]);
  GitHub.download(release,new File("downloaded.apk"),p->{});
  System.out.println("PASS GitHub HTTPS download, redirect handling, length and SHA-256");
 }
}
