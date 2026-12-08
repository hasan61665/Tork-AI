package com.gametork.torkai;
import android.content.Context;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
final class TransformerTraining {
 static synchronized AttentionModel load(Context c)throws IOException{File file=new File(c.getFilesDir(),"attention-v1.bin");try(InputStream in=file.exists()?new FileInputStream(file):c.getAssets().open("attention-v1.bin")){return AttentionModel.load(in);}}
 static synchronized String train(Context c,String corpus,BooleanSupplier stop){
  try{
   if(corpus.length()<500)return "Dil modeli için veri yetersiz.";
   int cut=corpus.length()*4/5;String training=corpus.substring(0,cut),validation=corpus.substring(cut);
   AttentionModel m=load(c);java.util.List<String[]> pairs=DialoguePairs.parse(corpus),trainPairs=new java.util.ArrayList<>(),testPairs=new java.util.ArrayList<>();for(String[] p:pairs){if(Math.floorMod(ChatRouter.normal(p[0]).hashCode(),5)==0)testPairs.add(p);else trainPairs.add(p);}boolean supervised=trainPairs.size()>=12&&testPairs.size()>=3;
   double before=supervised?DialoguePairs.average(m,testPairs):m.loss(validation);
   if(supervised){m.trainDialogue(trainPairs,480,System.nanoTime(),.003f,stop);}else m.train(training,320,System.nanoTime(),.003f,stop);
   if(stop.getAsBoolean())return "Eğitim durduruldu; önceki model korundu.";double after=supervised?DialoguePairs.average(m,testPairs):m.loss(validation);
   if(!Double.isFinite(after)||after>=before)return String.format(Locale.US,"Yeni ağırlıklar reddedildi (%.3f → %.3f).",before,after);
   File file=new File(c.getFilesDir(),"attention-v1.bin"),temp=new File(c.getFilesDir(),"attention-v1.tmp");try(FileOutputStream stream=new FileOutputStream(temp)){m.save(stream);stream.getFD().sync();}if(stop.getAsBoolean()){temp.delete();return "Eğitim durduruldu.";}if(!temp.renameTo(file))throw new IOException("Ağırlık kaydedilemedi");
   return String.format(Locale.US,"Dikkat modeli güncellendi: %.3f → %.3f. Ayrılmış veri kaybı; insan düzeyinde sohbet garantisi değildir.",before,after);
  }catch(CancellationException e){return "Eğitim durduruldu; ağırlıklar korundu.";}catch(Exception e){return "Dil modeli hatası: "+e.getMessage();}
 }
}
