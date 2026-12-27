package com.blazeftl.vidsnap;

import android.content.Context;
import android.content.SharedPreferences;
import android.system.Os;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;

class Packs{
  static final String[] CHANNELS={"Stable","Nightly","Master"};
  static final String BASE="https://repo1.maven.org/maven2/io/github/junkfood02/youtubedl-android/";
  static volatile boolean busy;
  static volatile float frac;
  static volatile String error;
  private static List<String[]> list;

  private static synchronized List<String[]> list(Context c){
    if(list==null){
      list=new ArrayList<>();
      String d=new File(c.getApplicationInfo().nativeLibraryDir).getName(),abi=d.equals("arm64")?"arm64-v8a":d.equals("arm")?"armeabi-v7a":d;
      try(Scanner s=new Scanner(c.getAssets().open("engines.txt"),"UTF-8")){
        while(s.hasNext()){
          String[] p={s.next(),s.next(),s.next(),s.next(),s.next(),s.next()};
          if(p[0].endsWith("-"+abi+".zip"))list.add(p);
        }
      }catch(IOException e){}
    }
    return list;
  }
  private static String type(String[] p){return p[0].substring(0,p[0].indexOf('-'));}
  private static File dir(Context c,String type){return new File(c.getNoBackupFilesDir(),"youtubedl-android/packages/"+type);}
  private static SharedPreferences prefs(Context c){return c.getSharedPreferences("youtubedl-android",0);}
  private static void mark(Context c,String type,String sha)throws IOException{
    Files.write(new File(dir(c,type),".ok").toPath(),sha.getBytes(StandardCharsets.UTF_8));
    prefs(c).edit().putString(type+"LibVersion","0").commit();
  }
  private static synchronized boolean has(Context c,String[] p){
    String type=type(p);
    File d=dir(c,type),ok=new File(d,".ok");
    try{
      if(ok.exists())return new String(Files.readAllBytes(ok.toPath()),StandardCharsets.UTF_8).equals(p[1]);
      if(!d.isDirectory()||!p[2].equals(prefs(c).getString(type+"LibVersion",null)))return false;
      mark(c,type,p[1]);
      return true;
    }catch(IOException e){return false;}
  }
  private static boolean script(Context c){return new File(c.getNoBackupFilesDir(),"youtubedl-android/yt-dlp/yt-dlp").length()>100000;}
  static boolean bundled(Context c){return new File(c.getApplicationInfo().nativeLibraryDir,"libpython.zip.so").exists();}
  static boolean libs(Context c){
    if(bundled(c))return true;
    if(list(c).size()!=2)return false;
    for(String[] p:list(c))if(!has(c,p))return false;
    return true;
  }
  static boolean ready(Context c){return bundled(c)||libs(c)&&script(c);}
  static long bytes(Context c){
    long n=script(c)?0:3<<20;
    for(String[] p:list(c))if(!has(c,p))n+=Long.parseLong(p[2]);
    return n;
  }

  static synchronized void install(Context c){
    if(busy)return;
    busy=true;error=null;frac=0;
    Context a=c.getApplicationContext();
    new Thread(()->{
      try{
        if(list(a).size()!=2)throw new IOException("No engines for this device");
        List<String[]> need=new ArrayList<>();
        long total=0,got=0;
        for(String[] p:list(a))if(!has(a,p)){need.add(p);total+=Long.parseLong(p[2]);}
        for(String[] p:need){
          String art=type(p).equals("python")?"library":"ffmpeg",v=a.getString(R.string.ytdl);
          long from=Long.parseLong(p[3]),to=from+Long.parseLong(p[4]),size=Long.parseLong(p[2]);
          HttpURLConnection h=(HttpURLConnection)new URL(BASE+art+"/"+v+"/"+art+"-"+v+".aar").openConnection();
          h.setConnectTimeout(15000);h.setReadTimeout(30000);
          h.setRequestProperty("Accept-Encoding","identity");
          h.setRequestProperty("Range","bytes="+from+"-"+to);
          int code=h.getResponseCode();
          if(code!=206&&code!=200)throw new IOException("HTTP "+code);
          File zip=new File(a.getCacheDir(),p[0]);
          MessageDigest md=MessageDigest.getInstance("SHA-256");
          try(InputStream net=h.getInputStream();OutputStream out=new FileOutputStream(zip)){
            byte[] b=new byte[65536];
            for(long skip=code==200?from:0;skip>0;){
              int n=net.read(b,0,(int)Math.min(b.length,skip));
              if(n<0)throw new EOFException();
              skip-=n;
            }
            InputStream in=p[5].equals("8")?new InflaterInputStream(net,new Inflater(true)):net;
            long left=size;
            for(int n;left>0&&(n=in.read(b,0,(int)Math.min(b.length,left)))>0;){out.write(b,0,n);md.update(b,0,n);left-=n;got+=n;frac=.9f*got/total;}
          }
          StringBuilder hex=new StringBuilder();
          for(byte x:md.digest())hex.append(String.format("%02x",x&255));
          if(!hex.toString().equals(p[1]))throw new IOException("Checksum mismatch");
          File d=dir(a,type(p));
          wipe(d);d.mkdirs();
          unzip(zip,d);
          mark(a,type(p),p[1]);
          zip.delete();
        }
        frac=.95f;
        if(!script(a))prefs(a).edit().clear().putString("pythonLibVersion","0").putString("ffmpegLibVersion","0").commit();
        Ytdl.update(a);
        if(!ready(a))throw new IOException("yt-dlp download failed");
        frac=1;
      }catch(Exception e){error=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}
      busy=false;
    }).start();
  }
  private static void wipe(File f){
    if(!Files.isSymbolicLink(f.toPath())){
      File[] l=f.listFiles();
      if(l!=null)for(File x:l)wipe(x);
    }
    f.delete();
  }
  private static void unzip(File zip,File dir)throws Exception{
    try(ZipFile z=new ZipFile(zip)){
      for(Enumeration<ZipArchiveEntry> e=z.getEntries();e.hasMoreElements();){
        ZipArchiveEntry x=e.nextElement();
        File f=new File(dir,x.getName());
        if(x.isDirectory()){f.mkdirs();continue;}
        f.getParentFile().mkdirs();
        try(InputStream in=z.getInputStream(x)){
          if(x.isUnixSymlink())Os.symlink(new Scanner(in,"UTF-8").useDelimiter("\\A").next(),f.getPath());
          else Files.copy(in,f.toPath());
        }
      }
    }
  }
}
