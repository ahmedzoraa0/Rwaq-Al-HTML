package com.localpages.shelf;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
import android.net.Uri;

final class Http {
 private volatile ServerSocket socket;
 volatile long last;
 private final ThreadPoolExecutor pool=new ThreadPoolExecutor(2,8,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(24));
 private final Set<Socket> clients=Collections.synchronizedSet(new HashSet<>());
 boolean running(){ServerSocket s=socket;return s!=null&&!s.isClosed();}
 synchronized void stop(){ServerSocket s=socket;socket=null;if(s!=null)try{s.close();}catch(IOException ignored){}
  synchronized(clients){for(Socket c:clients)try{c.close();}catch(Exception ignored){}clients.clear();}
 }
 synchronized void start(int port)throws IOException{
  last=System.currentTimeMillis();if(running()&&socket.getLocalPort()==port)return;
  stop();ServerSocket s=new ServerSocket();s.setReuseAddress(true);
  try{s.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),port));}catch(IOException e){s.close();throw e;}
  socket=s;
  new Thread(()->{
   while(!s.isClosed())try{
    Socket c=s.accept();clients.add(c);
    try{pool.execute(()->{try(Socket tmp=c){if(s==socket)handle(c);}catch(Exception ignored){}finally{clients.remove(c);last=System.currentTimeMillis();}});}
    catch(RejectedExecutionException e){clients.remove(c);c.close();}
   }catch(IOException e){break;}
  },"local-http").start();
 }
 boolean idle(){return clients.isEmpty()&&System.currentTimeMillis()-last>30*60*1000L;}
 static String line(InputStream in)throws IOException{StringBuilder b=new StringBuilder();int c;while((c=in.read())!=-1&&c!=10){if(c!=13)b.append((char)c);if(b.length()>8192)throw new IOException();}return b.toString();}
 static void head(OutputStream o,String status,String mime,long len,String extra)throws Exception{
  String h="HTTP/1.1 "+status+"\r\nConnection: close\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nReferrer-Policy: no-referrer\r\nCross-Origin-Resource-Policy: same-origin\r\nContent-Type: "+mime+(mime.startsWith("text/")?"; charset=utf-8":"")+"\r\n"+(len<0?"":"Content-Length: "+len+"\r\n")+extra+"\r\n";
  o.write(h.getBytes(StandardCharsets.US_ASCII));
 }
 static void status(OutputStream o,String s,boolean skip)throws Exception{byte[] b=s.getBytes(StandardCharsets.US_ASCII);head(o,s,"text/plain",b.length,"");if(!skip)o.write(b);}
 static long[] bounds(String range,long len){
  if(range==null||!range.startsWith("bytes=")||range.contains(",")||len<0)return new long[]{0,len-1,0};
  try{String[] p=range.substring(6).split("-", -1);if(p.length!=2||len==0)throw new Exception();
   long a=p[0].isEmpty()?Math.max(0,len-Long.parseLong(p[1])):Long.parseLong(p[0]);
   long b=p[0].isEmpty()||p[1].isEmpty()?len-1:Math.min(Long.parseLong(p[1]),len-1);
   if(a<0||a>b)throw new Exception();return new long[]{a,b,1};
  }catch(Exception e){return null;}
 }
 static void advance(InputStream in,long start)throws IOException{while(start>0){long n=in.skip(start);if(n<1){if(in.read()<0)throw new EOFException();n=1;}start-=n;}}
 void handle(Socket c)throws Exception{
  c.setSoTimeout(8000);InputStream in=new BufferedInputStream(c.getInputStream());OutputStream o=c.getOutputStream();
  String[] p=line(in).split(" ");if(p.length<2)return;boolean skip=p[0].equals("HEAD");if(!skip&&!p[0].equals("GET")){status(o,"405 Method Not Allowed",false);return;}
  String host="",range=null,site="";
  for(int i=0;i<100;i++){String h=line(in);if(h.isEmpty())break;int x=h.indexOf(':');if(x<0)continue;
   String k=h.substring(0,x).toLowerCase(Locale.ROOT),v=h.substring(x+1).trim();if(k.equals("host"))host=v;if(k.equals("range"))range=v;if(k.equals("sec-fetch-site"))site=v;
  }
  if(!host.equals("127.0.0.1:"+c.getLocalPort())||site.equals("cross-site")){status(o,"403 Forbidden",skip);return;}
  last=System.currentTimeMillis();
  String path=Uri.decode(p[1].split("\\?",2)[0]);if(!path.startsWith("/")||path.contains("\\")||Arrays.asList(path.split("/")).contains("..")){status(o,"400 Bad Request",skip);return;}
  Catalog cat=Shelf.library;String k=cat.primary;path=path.substring(1);
  if(path.startsWith("_r/")){String[] parts=path.split("/",3);if(parts.length<3){status(o,"404 Not Found",skip);return;}k=parts[1];path=parts[2];}
  Catalog.Doc f=cat.files.get(k+"/"+path);
  if(f==null&&cat.files.containsKey(k+"/"+path+"/index.html")&&!path.endsWith("/")&&!path.isEmpty()){head(o,"302 Found","text/plain",0,"Location: "+p[1].split("\\?",2)[0]+"/\r\n");return;}
  if(f==null&&(path.isEmpty()||path.endsWith("/")))f=cat.files.get(k+"/"+path+"index.html");
  if(f==null&&(path.isEmpty()||path.endsWith("/"))&&cat.labels.containsKey(k)){
   StringBuilder b=new StringBuilder("<!doctype html><html dir=rtl lang=ar><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><style>body{background:#0d141c;color:white;font-family:sans-serif;padding:16px}a{display:block;color:#efbd68;padding:14px;border-bottom:1px solid #314356}</style><h2>رواق الـHTML</h2>");
   for(Catalog.Doc d:cat.pages)if(d.root.equals(k)&&d.path.startsWith(path))b.append("<a href=\"").append(Shelf.route(d)).append("\">").append(android.text.TextUtils.htmlEncode(d.path)).append("</a>");
   byte[] buf=b.toString().getBytes("UTF-8");head(o,"200 OK","text/html",buf.length,"");if(!skip)o.write(buf);return;
  }
  if(f==null){status(o,"404 Not Found",skip);return;}
  long[] r=bounds(range,f.size);if(r==null){head(o,"416 Range Not Satisfiable","text/plain",0,"Content-Range: bytes */"+f.size+"\r\n");return;}
  boolean partial=r[2]==1;long n=f.size<0?-1:r[1]-r[0]+1;
  InputStream input;try{input=f.open();}catch(Exception e){status(o,"404 Not Found",skip);return;}
  try(InputStream file=input){
   head(o,partial?"206 Partial Content":"200 OK",Catalog.type(f.path),n,(f.size>=0?"Accept-Ranges: bytes\r\n":"")+(partial?"Content-Range: bytes "+r[0]+"-"+r[1]+"/"+f.size+"\r\n":""));
   if(skip)return;advance(file,r[0]);byte[] buf=new byte[32768];int got;
   while(n!=0&&(got=file.read(buf,0,n<0?buf.length:(int)Math.min(n,buf.length)))>0){o.write(buf,0,got);if(n>0)n-=got;}
  }
 }
}
