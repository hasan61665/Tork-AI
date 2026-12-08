package com.gametork.torkai;
import android.content.Context;
import android.net.Uri;
import ai.onnxruntime.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BooleanSupplier;
final class MobileModel {
 static final int SIZE=256,PAD=256,BOS=257,EOS=258;
 static File file(Context c){return new File(c.getFilesDir(),"tork-text.onnx");}
 static boolean ready(Context c){return file(c).isFile();}
 static OrtSession.SessionOptions options()throws OrtException{OrtSession.SessionOptions o=new OrtSession.SessionOptions();o.setIntraOpNumThreads(2);return o;}
 static float[] predict(OrtEnvironment env,OrtSession session,long[][] ids)throws OrtException{
  try(OnnxTensor tensor=OnnxTensor.createTensor(env,ids);OrtSession.Result result=session.run(Collections.singletonMap("input_ids",tensor))){
   Object value=result.get(0).getValue();if(!(value instanceof float[][]))throw new IllegalArgumentException("Model çıkışı [1,259] olmalı");float[][] a=(float[][])value;if(a.length!=1||a[0].length!=259)throw new IllegalArgumentException("Model çıkışı [1,259] olmalı");for(float v:a[0])if(!Float.isFinite(v))throw new IllegalArgumentException("Model sayıları geçersiz");return a[0].clone();
  }
 }
 static synchronized String install(Context c,Uri uri)throws Exception{
  File tmp=new File(c.getFilesDir(),"tork-text.import");try{
   try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("Dosya açılamadı");byte[] b=new byte[65536];long total=0;int n;while((n=in.read(b))!=-1){total+=n;if(total>350L*1024*1024)throw new IOException("350 MB model sınırı");out.write(b,0,n);}out.getFD().sync();}
   OrtEnvironment env=OrtEnvironment.getEnvironment();try(OrtSession.SessionOptions opt=options();OrtSession session=env.createSession(tmp.getAbsolutePath(),opt)){if(!session.getInputNames().contains("input_ids")||!session.getOutputNames().contains("logits"))throw new IOException("Tork model sözleşmesi uyuşmuyor");long[][] ids=new long[1][SIZE];Arrays.fill(ids[0],PAD);ids[0][SIZE-1]=BOS;predict(env,session,ids);}
   if(!tmp.renameTo(file(c)))throw new IOException("Model kaydedilemedi");return "Özgün ONNX model yüklendi. Modelin eğitim kalitesi ayrıca değerlendirilmelidir.";
  }finally{if(tmp.exists())tmp.delete();}
 }
 static synchronized String generate(Context c,String prompt,BooleanSupplier stop)throws Exception{
  OrtEnvironment env=OrtEnvironment.getEnvironment();try(OrtSession.SessionOptions opt=options();OrtSession session=env.createSession(file(c).getAbsolutePath(),opt)){
   ArrayList<Long> history=new ArrayList<>();history.add((long)BOS);for(byte b:prompt.getBytes(StandardCharsets.UTF_8))history.add((long)(b&255));ByteArrayOutputStream out=new ByteArrayOutputStream();Random rng=new Random();long start=System.currentTimeMillis();
   for(int n=0;n<384&&!stop.getAsBoolean()&&System.currentTimeMillis()-start<90000;n++){
    long[][] input=new long[1][SIZE];Arrays.fill(input[0],PAD);int count=Math.min(SIZE,history.size());for(int i=0;i<count;i++)input[0][SIZE-count+i]=history.get(history.size()-count+i);
    float[] logits=predict(env,session,input);Integer[] rank=new Integer[257];for(int i=0;i<256;i++)rank[i]=i;rank[256]=EOS;Arrays.sort(rank,(a,b)->Float.compare(logits[b],logits[a]));double max=logits[rank[0]],sum=0;double[] prob=new double[24];for(int i=0;i<prob.length;i++){prob[i]=Math.exp((logits[rank[i]]-max)/.75);sum+=prob[i];}double pick=rng.nextDouble()*sum;int j=0;while(j<prob.length-1&&(pick-=prob[j])>0)j++;int next=rank[j];if(next==EOS)break;history.add((long)next);out.write(next);
   }
   return new String(out.toByteArray(),StandardCharsets.UTF_8).trim();
  }
 }
}
