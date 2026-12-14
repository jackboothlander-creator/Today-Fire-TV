package com.household.today;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import org.json.JSONObject;
final class Ota {
 private static final String BASE="https://raw.githubusercontent.com/jackboothlander-creator/Today-Fire-TV/dashboard-live/";
 private final File dir;
 Ota(Context c){dir=new File(c.getFilesDir(),"dashboard");dir.mkdirs();}
 private byte[] get(String name,int limit)throws Exception {
  javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)new URL(BASE+name).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(7000);c.setReadTimeout(7000);
  try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException("Too large");out.write(b,0,n);}return out.toByteArray();
   }
  }finally{c.disconnect();}
 }
 private String hash(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return s.toString();}
 private File current(){return new File(dir,"current.html");}
 private File previous(){return new File(dir,"previous.html");}
 synchronized InputStream open()throws IOException{try{return new android.util.AtomicFile(current()).openRead();}catch(FileNotFoundException e){return null;}}
 synchronized boolean rollback(){File cur=current(),prev=previous();if(!prev.isFile()){try{new android.util.AtomicFile(cur).delete();new File(dir,"paused").createNewFile();return true;}catch(Exception e){return false;}}try{android.util.AtomicFile atomic=new android.util.AtomicFile(cur);FileOutputStream out=atomic.startWrite();try(FileInputStream in=new FileInputStream(prev)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);atomic.finishWrite(out);}catch(Exception e){atomic.failWrite(out);return false;}new File(dir,"paused").createNewFile();return true;}catch(Exception e){return false;}}
 synchronized boolean check(){
  if(new File(dir,"paused").exists())return false;
  try{
   JSONObject m=new JSONObject(new String(get("manifest.json",8192),"UTF-8"));
   if(m.optInt("schema")!=1||!m.optBoolean("approved"))return false;
   String expected=m.getString("sha256");if(!expected.matches("[a-f0-9]{64}"))return false;
   byte[] html=get("index.html",2000000);if(!hash(html).equals(expected))return false;
   String page=new String(html,"UTF-8");if(!page.startsWith("<!doctype html>")||!page.contains("window.todayOpenSettings"))return false;
   File cur=current();if(cur.isFile()){try(FileInputStream in=new FileInputStream(cur);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);if(hash(out.toByteArray()).equals(expected))return false;write(previous(),out.toByteArray());}}
   write(cur,html);return true;
  }catch(Exception e){return false;}
 }
 private void write(File file,byte[] data)throws IOException{android.util.AtomicFile a=new android.util.AtomicFile(file);FileOutputStream out=a.startWrite();try{out.write(data);a.finishWrite(out);}catch(IOException e){a.failWrite(out);throw e;}}
}
