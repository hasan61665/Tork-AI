package com.gametork.torkai;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
final class ExternalEngine {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("own_engine",Context.MODE_PRIVATE);}
 static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false)&&!prefs(c).getString("url","").isEmpty();}
 static String kind(String request){String q=ChatRouter.normal(request);boolean create=q.matches(".*(oluştur|üret|çiz|yap|tasarla|yaz).*");if(create&&(q.contains("3d model")||q.contains("glb")||q.contains("üç boyutlu")))return "mesh";if(create&&(q.contains("görsel")||q.contains("resim")||q.contains("fotoğraf")))return "image";if(create&&(q.contains("kod")||q.contains("html")||q.contains("oyun")||q.contains("python")||q.contains("javascript")||q.contains("css")))return "code";return "chat";}
 static String ask(Context c,String prompt,String mode)throws Exception{
  SharedPreferences p=prefs(c);URL base=new URL(p.getString("url",""));if(!"https".equals(base.getProtocol())||base.getUserInfo()!=null||base.getQuery()!=null||base.getRef()!=null)throw new IOException("Geçerli HTTPS sunucu adresi gerekli");
  String endpoint=base.toString().replaceAll("/+$","")+"/v1/tork";HttpsURLConnection conn=(HttpsURLConnection)new URL(endpoint).openConnection();
  conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(600000);conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json");conn.setRequestProperty("Authorization","Bearer "+p.getString("token",""));
  File temp=null;try{
   byte[] data=new JSONObject().put("prompt",prompt).put("mode",mode).toString().getBytes(StandardCharsets.UTF_8);try(OutputStream out=conn.getOutputStream()){out.write(data);}
   int code=conn.getResponseCode();if(code!=200)throw new IOException("Sunucu HTTP "+code);
   String type=conn.getContentType();boolean media=mode.equals("image")||mode.equals("mesh");
   if(media){String ext=mode.equals("image")?"png":"glb";if(type==null||!(mode.equals("image")?type.startsWith("image/png"):type.startsWith("model/gltf-binary")))throw new IOException("Beklenmeyen dosya biçimi");String name="engine_"+System.currentTimeMillis()+"."+ext;File file=CreativeTools.file(c,name);temp=new File(file.getParentFile(),name+".part");try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(temp)){copy(in,out,40*1024*1024);out.getFD().sync();}if(!temp.renameTo(file))throw new IOException("Dosya kaydedilemedi");return "Açık ağırlıklı üretim modeli dosyayı oluşturdu: "+name+"\nÜretilen dosyalar menüsünden dışa aktarabilirsin.";}
   try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){copy(in,out,512*1024);return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8)).getString("answer");}
  }finally{if(temp!=null&&temp.exists())temp.delete();conn.disconnect();}
 }
 static void copy(InputStream in,OutputStream out,int max)throws IOException{byte[] b=new byte[8192];int n,total=0;while((n=in.read(b))!=-1){total+=n;if(total>max)throw new IOException("Dosya sınırı aşıldı");out.write(b,0,n);}}
}
