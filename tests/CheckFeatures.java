package com.localpages.shelf;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import static com.localpages.shelf.CheckLocal.check;
import static com.localpages.shelf.SafeSave.Result;

public final class CheckFeatures {
 interface Job {void run()throws Exception;}
 static void reject(Job job)throws Exception{
  try{job.run();throw new AssertionError("expected rejection");}catch(IOException expected){}
 }
 static void updates()throws Exception{
  check(Release.newer("v1.0.10","1.0.9"));
  check(Release.newer("2.0.0","1.99.99"));
  check(!Release.newer("v1.0.1","1.0.1"));
  check(!Release.newer("1.9.9","1.10.0"));
  for(String tag:new String[]{"v1.1","1.2.0-beta","1.2.0+test","2.0.0/..","999999999999.0.0"})
   reject(()->Release.newer(tag,"1.0.1"));
  String name="Riwaq-1.0.2.apk",url="https://github.com/"+Release.REPO+"/releases/download/1.0.2/"+name;
  String hash="sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
  Release r=new Release("1.0.2",name,url,3,hash);
  reject(()->new Release("1.0.2",name,url,3,""));
  reject(()->new Release("1.0.2",name,url,0,hash));
  reject(()->new Release("1.0.2",name,url+"?fake",3,hash));
  reject(()->new Release("1.0.2","Riwaq-1.0.2-ci.apk",url,3,hash));
  check(Release.allowed(new URL("https://release-assets.githubusercontent.com/download")));
  for(String bad:new String[]{"http://github.com","https://github.com.invalid","https://user@github.com","https://github.com:8080"})
   check(!Release.allowed(new URL(bad)));
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  int[] last={0};
  r.transfer(new ByteArrayInputStream("abc".getBytes()),out,n->last[0]=n);
  check(out.toString().equals("abc")&&last[0]==100);
  for(String value:new String[]{"ab","abcd","abd"})
   reject(()->r.transfer(new ByteArrayInputStream(value.getBytes()),out,n->{}));
  System.out.println("PASS production APK selection, versions, HTTPS redirects, size, digest, truncation");
 }
 static class Target implements SafeSave.Target {
  int writes,failures;
  Target(int failures){this.failures=failures;}
  public void check(byte[] data)throws IOException{if(failures<0)throw new IOException();}
  public void write(byte[] data)throws IOException{if(++writes<=failures)throw new IOException();}
 }
 static void save()throws Exception{
  byte[] old={1,2,3},next={4};
  Target ok=new Target(0),blocked=new Target(-1);
  check(SafeSave.update(blocked,old,next)==Result.CANCELLED&&blocked.writes==0);
  check(SafeSave.update(ok,old,next)==Result.SAVED);
  check(SafeSave.verify(()->{throw new IOException();},next)==Result.UNVERIFIED);
  check(SafeSave.verify(()->old,next)==Result.UNVERIFIED&&ok.writes==1);
  check(SafeSave.update(new Target(1),old,next)==Result.RESTORED);
  check(SafeSave.update(new Target(2),old,next)==Result.RECOVER);
  File base=Files.createTempDirectory("riwaq").toFile(),draft=new File(base,"draft");
  SafeSave.atomic(draft,old);SafeSave.atomic(draft,next);
  check(Files.readAllBytes(draft.toPath()).length==1);
  for(int i=0;i<7;i++){SafeSave.snapshot(base,"file",old);Thread.sleep(5);}
  check(SafeSave.history(base,"file").length==5);
  Catalog.delete(base);
  System.out.println("PASS save interruption, verification failure, rollback, atomic drafts and five snapshots");
 }
 static void preview()throws Exception{
  Portable p=new Portable((path,limit)->{
   switch(path){
    case "site/css/style.css":return "body{background:url(../a%20b.png)} @font-face{src:url('../x.woff2')}".getBytes();
    case "site/a b.png":case "site/x.woff2":case "site/app.js":return new byte[]{1,2,3};
    default:throw new AssertionError(path);
   }
  });
  String source="<link href='css/style.css'><img src='a b.png'><img src='https://other/img.png'><script src='app.js'></script><img src='secret.txt'>";
  String html=p.build(source,"site/index.html");
  check(p.embedded==5&&html.contains("data:image/png;base64,AQID")&&html.contains("https://other/img.png")
    &&html.contains("data:text/javascript;base64,AQID")&&html.contains("secret.txt"));
  String css=new String(Base64.getDecoder().decode(html.substring(html.indexOf(',')+1,html.indexOf("'>"))),StandardCharsets.UTF_8);
  check(css.contains("data:font/woff2;base64,AQID")&&css.contains("data:image/png;base64,AQID"));
  reject(()->p.build("<base href='https://other/'>"+source,"site/index.html"));
  System.out.println("PASS embedded CSS, nested font, image, script, remote and unrelated file exclusions");
 }
 public static void main(String[] args)throws Exception{updates();save();preview();}
}
