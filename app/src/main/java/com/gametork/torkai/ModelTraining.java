package com.gametork.torkai;
import android.content.Context;
import java.io.*;
import java.util.Locale;
final class ModelTraining {
    static synchronized TinyModel load(Context c)throws IOException {File f=new File(c.getFilesDir(),"model.bin");try(InputStream in=f.exists()?new FileInputStream(f):c.getAssets().open("model.bin")){return TinyModel.load(in);}}
    static synchronized String train(Context c,String data){try{if(data.length()<300)return "Model eğitimi için henüz yeterli metin yok.";String corpus=data.substring(0,Math.min(data.length(),16000));int cut=corpus.length()*4/5;String train=corpus.substring(0,cut),validation=corpus.substring(cut);TinyModel model=load(c);double before=model.loss(validation);ByteArrayOutputStream backup=new ByteArrayOutputStream();model.save(backup);model.train(train,1000,System.nanoTime(),.003f);double after=model.loss(validation);if(!Double.isFinite(after)||after>=before)return "Deneysel eğitim reddedildi: ayrılmış metin kaybı iyileşmedi.";File current=new File(c.getFilesDir(),"model.bin"),tmp=new File(c.getFilesDir(),"model.tmp");try(FileOutputStream out=new FileOutputStream(new File(c.getFilesDir(),"model.bak"))){out.write(backup.toByteArray());}try(FileOutputStream out=new FileOutputStream(tmp)){model.save(out);out.getFD().sync();}if(!tmp.renameTo(current))throw new IOException("Ağırlık kaydedilemedi");return String.format(Locale.US,"Deneysel eğitim kaydedildi. Ayrılmış metin kaybı %.3f → %.3f. Bu, sohbet doğruluğu ölçümü değildir.",before,after);}catch(Exception e){return "Eğitim hatası: "+e.getMessage();}}
}
