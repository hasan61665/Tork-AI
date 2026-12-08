package com.gametork.torkai;
import android.app.ActivityManager;
import android.content.Context;
import android.os.StatFs;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

final class ModelCenter {
 static final String BASE="https://huggingface.co/litert-community/Gemma3-1B-IT";
 static final String[] NAMES={"Gemma 3 1B · Q4 · önerilen (555 MB)","Gemma 3 1B · Q8 · daha ağır (1,07 GB)"};
 static final String[] FILES={"Gemma3-1B-IT_multi-prefill-seq_q4_ekv2048.task","Gemma3-1B-IT_multi-prefill-seq_q8_ekv2048.task"};
 static final long[] EXPECTED={555000000L,1070000000L};
 static ActivityManager.MemoryInfo memory(Context c){ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);return m;}
 static String device(Context c){ActivityManager.MemoryInfo m=memory(c);return String.format(Locale.US,"Fiziksel RAM: %.1f GB · Boş RAM: %.1f GB\nBoş depolama: %.1f GB\nÖneri: %s",m.totalMem/1e9,m.availMem/1e9,new StatFs(c.getFilesDir().getPath()).getAvailableBytes()/1e9,m.totalMem<6e9?"Q4 (bellek sınırlı)":"Q4, Q8 isteğe bağlı");}
 static boolean lowMemory(Context c){ActivityManager.MemoryInfo m=memory(c);return m.lowMemory||m.availMem<850000000L;}
 static String url(int i){return BASE+"/resolve/main/"+FILES[i];}
 static boolean allowed(String host){return host!=null&&(host.equals("huggingface.co")||host.endsWith(".huggingface.co")||host.equals("hf.co")||host.endsWith(".hf.co")||host.equals("huggingfaceusercontent.com")||host.endsWith(".huggingfaceusercontent.com"));}
 static void download(Context c,int index,String token,BooleanSupplier stop,IntConsumer progress)throws Exception{
  if(index<0||index>=FILES.length)throw new IOException("Geçersiz model");
  long free=new StatFs(c.getFilesDir().getPath()).getAvailableBytes();if(free<EXPECTED[index]+300000000L)throw new IOException("Yeterli boş depolama yok");
  File temp=new File(c.getFilesDir(),"catalog-download.task");try{
   URL u=new URL(url(index));HttpsURLConnection conn=null;
   try{
    for(int hop=0;hop<8;hop++){if(stop.getAsBoolean())throw new InterruptedIOException("İptal");if(!"https".equals(u.getProtocol())||!allowed(u.getHost())||u.getUserInfo()!=null)throw new IOException("Beklenmeyen indirme alan adı");conn=(HttpsURLConnection)u.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(20000);conn.setReadTimeout(30000);if(u.getHost().equals("huggingface.co")&&!token.isEmpty())conn.setRequestProperty("Authorization","Bearer "+token);int code=conn.getResponseCode();if(code>=300&&code<400){String next=conn.getHeaderField("Location");conn.disconnect();conn=null;if(next==null)throw new IOException("Yönlendirme hatası");u=new URL(u,next);continue;}if(code!=200)throw new IOException("HTTP "+code+"; lisansı kabul et ve okuma yetkili Hugging Face anahtarını kontrol et.");break;}
    if(conn==null||conn.getResponseCode()!=200)throw new IOException("İndirme bağlantısı kurulamadı");
    long total=conn.getContentLengthLong(),done=0;if(total>1500000000L)throw new IOException("Dosya sınırı");
    try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(temp)){byte[] b=new byte[65536];int n,last=-1;while((n=in.read(b))!=-1){if(stop.getAsBoolean())throw new InterruptedIOException("İptal");done+=n;if(done>1500000000L)throw new IOException("Dosya sınırı");out.write(b,0,n);int p=(int)Math.min(99,done*100/Math.max(1,total>0?total:EXPECTED[index]));if(p!=last){progress.accept(p);last=p;}}out.getFD().sync();}if(done<300000000L||(total>0&&done!=total))throw new IOException("Eksik model dosyası");
   }finally{if(conn!=null)conn.disconnect();}
   if(stop.getAsBoolean())throw new InterruptedIOException("İptal");LocalAssistant.installFile(c,temp);progress.accept(100);
  }finally{temp.delete();}
 }
}
