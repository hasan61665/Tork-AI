package com.gametork.torkai;
import android.content.Context;
import android.net.Uri;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import java.io.*;
final class LocalAssistant {
 static File file(Context c){return new File(c.getFilesDir(),"assistant.task");}
 static boolean ready(Context c){return file(c).isFile();}
 static LlmInference open(Context c,File f){return LlmInference.createFromOptions(c,LlmInference.LlmInferenceOptions.builder().setModelPath(f.getAbsolutePath()).setMaxTokens(2048).build());}
 static synchronized String install(Context c,Uri uri)throws Exception{
  File temp=new File(c.getFilesDir(),"assistant-import.task");
  try{
   try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(temp)){
    if(in==null)throw new IOException("Dosya açılamadı");byte[] b=new byte[65536];long size=0;int n;while((n=in.read(b))!=-1){size+=n;if(size>3L*1024*1024*1024)throw new IOException("3 GB dosya sınırı");out.write(b,0,n);}out.getFD().sync();}
   LlmInference model=open(c,temp);model.close();
   if(!temp.renameTo(file(c)))throw new IOException("Model kaydedilemedi");
   return "Yerel model doğrulandı ve kaydedildi. Cihaz üzerinde yanıt üretimi için hazır.";
  }finally{if(temp.exists())temp.delete();}
 }
 static synchronized String reply(Context c,String prompt)throws Exception{
  LlmInference model=open(c,file(c));try{return model.generateResponse(prompt);}finally{model.close();}
 }
}
