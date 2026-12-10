package com.gametork.developerai;

import android.app.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.lang.Process;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static final int IMPORT_MODEL=11, ATTACH=12, EXPORT=13;
    static final String MODEL_URL="https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/resolve/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf";
    static final int INK=0xff202124, MUTED=0xff696969, BG=0xffffffff;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final ExecutorService io=Executors.newSingleThreadExecutor();
    final String token=UUID.randomUUID().toString();
    volatile boolean busy=false, modelBusy=false;
    volatile Process server;
    volatile HttpURLConnection active;
    int port;
    LinearLayout root, messages, actions;
    ScrollView scroll;
    EditText input;
    TextView status, send, attachmentLabel;
    JSONArray history=new JSONArray(), archive=new JSONArray();
    String attached="", attachedName="", pendingExport="";
    File model;
    final Handler downloadHandler=new Handler(Looper.getMainLooper());
    final Runnable downloadPoll=new Runnable(){public void run(){refreshDownload();downloadHandler.postDelayed(this,1500);}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        model=resolveModel();
        try { history=new JSONArray(getPreferences(0).getString("chat","[]")); archive=new JSONArray(getPreferences(0).getString("archive","[]")); }catch(Exception ignored){}
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        root=new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        setContentView(root);
        LinearLayout bar=row(); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(dp(10),dp(5),dp(10),dp(5));
        bar.addView(button("☰",v->menu()),new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView title=txt("Tork Developer AI",19,INK);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);
        bar.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        bar.addView(button("＋",v->newChat()),new LinearLayout.LayoutParams(dp(48),dp(48))); root.addView(bar);
        status=txt(model.exists()?"Yerel model hazır":"Yerel model indir veya seç",12,MUTED);status.setGravity(Gravity.CENTER);status.setPadding(0,0,0,dp(10));status.setOnClickListener(v->menu());root.addView(status);
        scroll=new ScrollView(this);scroll.setFillViewport(true);messages=new LinearLayout(this);messages.setOrientation(1);messages.setPadding(dp(15),dp(8),dp(15),dp(12));scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        attachmentLabel=txt("",12,MUTED);attachmentLabel.setPadding(dp(20),0,dp(20),0);attachmentLabel.setVisibility(View.GONE);attachmentLabel.setOnClickListener(v->{attached="";attachedName="";attachmentLabel.setVisibility(View.GONE);});root.addView(attachmentLabel);
        LinearLayout composer=row();composer.setGravity(Gravity.BOTTOM);composer.setPadding(dp(4),dp(3),dp(4),dp(3));composer.setBackground(round(0xfff4f4f4,26));
        composer.addView(button("＋",v->pick(ATTACH,"*/*")),new LinearLayout.LayoutParams(dp(44),dp(48)));
        input=new EditText(this);input.setTextColor(INK);input.setHintTextColor(MUTED);input.setHint("Ne geliştirelim?");input.setTextSize(16);input.setBackgroundColor(Color.TRANSPARENT);input.setMaxLines(5);input.setMinHeight(dp(48));input.setPadding(dp(4),dp(10),dp(4),dp(10));composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        send=button("↑",v->submit());send.setTextColor(Color.WHITE);send.setBackground(round(INK,24));composer.addView(send,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(dp(12),dp(5),dp(12),dp(9));root.addView(composer,cp);
        render();
    }
    File resolveModel(){
        File ext=getExternalFilesDir(null);
        File downloaded=ext==null?null:new File(ext,"coder.gguf");
        return downloaded!=null&&downloaded.isFile()?downloaded:new File(getFilesDir(),"coder.gguf");
    }
    @Override protected void onStart(){super.onStart();downloadHandler.removeCallbacks(downloadPoll);downloadPoll.run();}
    @Override protected void onStop(){downloadHandler.removeCallbacks(downloadPoll);super.onStop();}
    SharedPreferences downloadPrefs(){return getSharedPreferences("model_download",MODE_PRIVATE);}
    DownloadManager downloads(){return (DownloadManager)getSystemService(DOWNLOAD_SERVICE);}
    long downloadId(){return downloadPrefs().getLong("id",-1);}
    void clearDownload(long id){
        downloadPrefs().edit().remove("id").remove("name").commit();
        try{downloads().remove(id);}catch(Exception ignored){}
        modelBusy=false;
    }
    void cancelDownload(){
        long id=downloadId();
        if(id<0){toast("Devam eden indirme yok.");return;}
        new AlertDialog.Builder(this).setMessage("Model indirmesi iptal edilsin mi?")
            .setPositiveButton("İptal et",(d,w)->{clearDownload(id);notice(model.exists()?"Yerel model hazır":"İndirme iptal edildi");})
            .setNegativeButton("Devam et",null).show();
    }
    void refreshDownload(){
        long id=downloadId();
        if(id<0)return;
        modelBusy=true;
        try(Cursor cur=downloads().query(new DownloadManager.Query().setFilterById(id))){
            if(cur==null||!cur.moveToFirst()){
                clearDownload(id);model=resolveModel();notice(model.exists()?"Yerel model hazır":"İndirme bulunamadı. Tekrar deneyin.");return;
            }
            int state=cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            long done=cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long total=cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            if(state==DownloadManager.STATUS_SUCCESSFUL){
                File ext=getExternalFilesDir(null);
                if(ext==null)throw new IOException("Model depolama alanı açılamadı");
                String name=downloadPrefs().getString("name","");
                if(!name.matches("coder-download-[0-9]+\\.gguf"))throw new IOException("Geçersiz indirme dosyası");
                File tmp=new File(ext,name), target=new File(ext,"coder.gguf");
                // Renaming within the same directory avoids copying the 1 GB model.
                // Recover if the previous process stopped immediately after renaming.
                File candidate=tmp.isFile()?tmp:target;
                if(!candidate.isFile()||candidate.length()<4||(total>0&&candidate.length()!=total))throw new IOException("Model dosyası eksik");
                try(InputStream in=new FileInputStream(candidate)){
                    if(in.read()!='G'||in.read()!='G'||in.read()!='U'||in.read()!='F')throw new IOException("İndirilen dosya GGUF değil");
                }
                if(candidate.equals(tmp)&&!tmp.renameTo(target))throw new IOException("Model kaydedilemedi");
                model=target;
                clearDownload(id);
                notice("Yerel model hazır");toast("Model indirildi. Çevrimdışı kullanabilirsiniz.");
            }else if(state==DownloadManager.STATUS_FAILED){
                int reason=cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                clearDownload(id);notice("İndirme başarısız ("+reason+")");toast("Model indirilemedi. Tekrar deneyin.");
            }else{
                String progress=total>0?Math.min(100,done*100/total)+"%":(done/1048576)+" MB";
                String prefix=state==DownloadManager.STATUS_PAUSED?"Bağlantı bekleniyor: ":state==DownloadManager.STATUS_PENDING?"İndirme sırada: ":"Model indiriliyor: ";
                notice(prefix+progress);
            }
        }catch(Exception e){
            clearDownload(id);model=resolveModel();notice("Model indirme hatası");toast(e.getMessage());
        }
    }
    int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    LinearLayout row(){LinearLayout a=new LinearLayout(this);a.setOrientation(0);return a;}
    TextView txt(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    TextView button(String s,View.OnClickListener cb){TextView t=txt(s,20,INK);t.setGravity(Gravity.CENTER);t.setOnClickListener(cb);return t;}
    GradientDrawable round(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    void notice(String s){runOnUiThread(()->status.setText(s));}
    void toast(String s){runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show());}
    void save(){getPreferences(0).edit().putString("chat",history.toString()).putString("archive",archive.toString()).apply();}
    void add(String role,String text)throws JSONException{history.put(new JSONObject().put("role",role).put("content",text));save();}
    void render(){
        messages.removeAllViews();
        if(history.length()==0){
            TextView t=txt("Bugün ne geliştirelim?",24,INK);t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(100),0,dp(16));messages.addView(t);
            TextView hint=txt("Oyun oluştur, kod yaz veya bir dosyayı incele.",15,MUTED);hint.setGravity(Gravity.CENTER);messages.addView(hint);
        }
        for(int i=0;i<history.length();i++){JSONObject m=history.optJSONObject(i);if(m!=null)bubble(m.optString("role"),m.optString("content"));}
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
    void bubble(String role,String content){
        boolean user=role.equals("user");
        LinearLayout block=new LinearLayout(this);block.setOrientation(1);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(user?dp(38):0,dp(6),user?0:dp(10),dp(13));messages.addView(block,p);
        if(!user){TextView name=txt("Tork",13,MUTED);name.setPadding(dp(4),0,0,dp(6));block.addView(name);}
        TextView t=txt(content,16,INK);t.setTextIsSelectable(true);t.setPadding(dp(13),dp(10),dp(13),dp(10));t.setLineSpacing(dp(3),1);if(user)t.setBackground(round(0xffeeeeee,19));block.addView(t);
        if(!user){LinearLayout controls=row();controls.addView(small("Kopyala",v->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Tork",content));toast("Kopyalandı");}));
            String html=extractHtml(content);if(html!=null){controls.addView(small("Önizle",v->preview(html)));controls.addView(small("HTML kaydet",v->export(html)));}block.addView(controls);}
    }
    TextView small(String s,View.OnClickListener cb){TextView t=txt(s,13,MUTED);t.setPadding(dp(10),dp(8),dp(10),dp(8));t.setOnClickListener(cb);return t;}
    void newChat(){if(busy){toast("Yanıt tamamlanana kadar bekleyin.");return;}if(history.length()>0){archive.put(history);while(archive.length()>20)archive.remove(0);}history=new JSONArray();attached="";attachedName="";attachmentLabel.setVisibility(View.GONE);save();render();}
    void menu(){
        String[] choices={"Yeni sohbet","Sohbet geçmişi","Ücretsiz Qwen Coder indir (1,07 GB)","Telefondan GGUF model seç","Modeli sil","Kaynak dosya ekle","Hakkında","Model indirmesini iptal et"};
        new AlertDialog.Builder(this).setTitle("Tork Developer AI").setItems(choices,(d,n)->{
            switch(n){case 0:newChat();break;case 1:showHistory();break;case 2:confirmDownload();break;case 3:if(!busy&&!modelBusy)pick(IMPORT_MODEL,"*/*");else toast("İşlem devam ediyor.");break;
            case 4:if(!busy&&!modelBusy)new AlertDialog.Builder(this).setMessage("İndirilen model silinsin mi?").setPositiveButton("Sil",(a,b)->{stopServer();File ext=getExternalFilesDir(null);if(ext!=null)new File(ext,"coder.gguf").delete();new File(getFilesDir(),"coder.gguf").delete();model=resolveModel();notice(model.exists()?"Model silinemedi":"Yerel model indir veya seç");}).setNegativeButton("Vazgeç",null).show();break;
            case 5:pick(ATTACH,"*/*");break;case 6:new AlertDialog.Builder(this).setTitle("Tork Developer AI").setMessage("GameTork Studios\nYerel llama.cpp ve Qwen Coder.\nModel indirildikten sonra internet veya API anahtarı gerekmez.\nİlk sürüm: tam otomatik proje ajanı veya APK derleyicisi değildir.").setPositiveButton("Kapat",null).show();break;case 7:cancelDownload();break;}
        }).show();
    }
    void showHistory(){
        if(busy){toast("Yanıt devam ediyor.");return;}
        if(archive.length()==0){toast("Arşivlenmiş sohbet yok.");return;}
        String[] names=new String[archive.length()];for(int i=0;i<names.length;i++){JSONArray a=archive.optJSONArray(i);String n=a==null?"Sohbet":a.optJSONObject(0).optString("content");names[i]=n.length()>60?n.substring(0,60):n;}
        new AlertDialog.Builder(this).setTitle("Sohbet geçmişi").setItems(names,(d,i)->{JSONArray old=archive.optJSONArray(i);archive.remove(i);if(history.length()>0)archive.put(history);history=old;save();render();}).show();
    }
    void confirmDownload(){
        if(busy||modelBusy||downloadId()>=0){toast("İşlem devam ediyor.");return;}
        if(model.exists()){toast("Model zaten hazır. Yeniden indirmek için önce modeli silin.");return;}
        new AlertDialog.Builder(this).setTitle("Yerel modeli indir").setMessage("Qwen2.5-Coder 1.5B, yaklaşık 1,07 GB. Wi-Fi önerilir. Uygulamayı kapatsanız da indirme Android tarafından sürdürülür. İlerlemeyi bildirim çubuğunda görebilirsiniz.").setPositiveButton("İndir",(d,w)->download()).setNegativeButton("Vazgeç",null).show();
    }
    void download(){
        if(busy||modelBusy||downloadId()>=0)return;
        try{
            File ext=getExternalFilesDir(null);
            if(ext==null)throw new IOException("Depolama alanı kullanılamıyor");
            if(ext.getUsableSpace()<1200000000L)throw new IOException("Model için en az 1,2 GB boş alan gerekiyor");
            stopServer();
            String name="coder-download-"+System.currentTimeMillis()+".gguf";
            DownloadManager.Request request=new DownloadManager.Request(Uri.parse(MODEL_URL));
            request.setTitle("Tork Developer AI — Qwen Coder");
            request.setDescription("Çevrimdışı yapay zekâ modeli indiriliyor");
            request.setMimeType("application/octet-stream");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalFilesDir(this,null,name);
            long id=downloads().enqueue(request);
            if(!downloadPrefs().edit().putLong("id",id).putString("name",name).commit()){
                downloads().remove(id);throw new IOException("İndirme kaydı oluşturulamadı");
            }
            modelBusy=true;
            refreshDownload();
        }catch(Exception e){modelBusy=false;notice("İndirme başlatılamadı");toast(e.getMessage());}
    }
    void copyModel(InputStream in,File tmp,long total)throws IOException{
        if(in==null)throw new IOException("Dosya açılamadı");long n=0,last=0;byte[] b=new byte[65536];try(OutputStream out=new FileOutputStream(tmp)){int r;while((r=in.read(b))!=-1){out.write(b,0,r);n+=r;if(n-last>4*1024*1024){last=n;notice("Model yükleniyor: "+(total>0?(n*100/total)+"%":(n/1048576)+" MB"));}}}
        if(total>0&&n!=total)throw new IOException("Eksik model dosyası");
    }
    void installModel(File tmp)throws IOException{
        try(InputStream f=new FileInputStream(tmp)){if(f.read()!='G'||f.read()!='G'||f.read()!='U'||f.read()!='F')throw new IOException("Geçerli GGUF değil");}
        if(!tmp.renameTo(model))throw new IOException("Model kaydedilemedi");
    }
    void pick(int code,String type){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType(type);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,code);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();
        if(req==IMPORT_MODEL){if(busy||modelBusy)return;modelBusy=true;io.execute(()->{File tmp=new File(model.getParentFile(),"coder.part");try{stopServer();try(InputStream in=getContentResolver().openInputStream(u)){copyModel(in,tmp,-1);}installModel(tmp);notice("Yerel model hazır");}catch(Exception e){tmp.delete();notice("Model yüklenemedi");toast(e.getMessage());}finally{modelBusy=false;}});}
        else if(req==ATTACH){io.execute(()->{try(InputStream in=getContentResolver().openInputStream(u)){byte[] bytes=readLimited(in,24000);String s=new String(bytes,StandardCharsets.UTF_8);if(s.indexOf(0)>=0)throw new IOException("Yalnızca metin kaynak dosyası eklenebilir.");String name="kaynak";try(Cursor c=getContentResolver().query(u,null,null,null,null)){if(c!=null&&c.moveToFirst()){int col=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(col>=0)name=c.getString(col);}}final String f=name;runOnUiThread(()->{attached=s;attachedName=f;attachmentLabel.setText(f+"  ×");attachmentLabel.setVisibility(View.VISIBLE);});}catch(Exception e){toast(e.getMessage());}});}
        else if(req==EXPORT){final String html=pendingExport;io.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(u)){if(out==null)throw new IOException("Dosya açılamadı");out.write(html.getBytes(StandardCharsets.UTF_8));toast("HTML kaydedildi");}catch(Exception e){toast(e.getMessage());}});}
    }
    byte[] readLimited(InputStream in,int limit)throws IOException{if(in==null)throw new IOException("Dosya açılamadı");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new IOException("Dosya çok büyük. Küçük bir kod parçası seç.");out.write(b,0,n);}return out.toByteArray();}
    synchronized void stopServer(){Process p=server;server=null;if(p!=null)p.destroy();}
    void ensureServer()throws Exception{
        if(server!=null&&server.isAlive()&&healthy())return;
        stopServer();try(ServerSocket socket=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=socket.getLocalPort();}
        File binary=new File(getApplicationInfo().nativeLibraryDir,"libtorkserver.so");if(!binary.exists())throw new IOException("Yerel motor APK içinde bulunamadı");
        ProcessBuilder pb=new ProcessBuilder(binary.getAbsolutePath(),"-m",model.getAbsolutePath(),"--host","127.0.0.1","--port",String.valueOf(port),"--api-key",token,"-c","4096","-t",String.valueOf(Math.max(2,Math.min(4,Runtime.getRuntime().availableProcessors()))),"-np","1");
        pb.environment().put("LD_LIBRARY_PATH",getApplicationInfo().nativeLibraryDir);pb.redirectErrorStream(true);
        Process p=pb.start();server=p;StringBuilder logs=new StringBuilder();
        new Thread(()->{try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()))){String l;while((l=r.readLine())!=null){synchronized(logs){if(logs.length()>8000)logs.delete(0,4000);logs.append(l).append('\n');}}}catch(IOException ignored){}},"llama-log").start();
        notice("Yerel model açılıyor…");for(int i=0;i<180;i++){if(!p.isAlive()){synchronized(logs){throw new IOException("Model motoru kapandı: "+logs.substring(Math.max(0,logs.length()-300)));}}if(healthy())return;Thread.sleep(1000);}stopServer();throw new IOException("Model zamanında açılmadı");
    }
    HttpURLConnection connect(String path)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL("http://127.0.0.1:"+port+path).openConnection(Proxy.NO_PROXY);c.setRequestProperty("Authorization","Bearer "+token);c.setConnectTimeout(3000);c.setReadTimeout(180000);return c;}
    boolean healthy(){HttpURLConnection c=null;try{c=connect("/health");c.setReadTimeout(1500);return c.getResponseCode()==200;}catch(Exception e){return false;}finally{if(c!=null)c.disconnect();}}
    void submit(){
        if(busy){HttpURLConnection c=active;if(c!=null)c.disconnect();stopServer();notice("Durduruluyor…");return;}
        if(modelBusy){toast("Model yükleniyor.");return;}if(!model.exists()){confirmDownload();return;}
        String text=input.getText().toString().trim();if(text.isEmpty())return;
        if(!attached.isEmpty())text+="\n\nDosya: "+attachedName+"\n"+attached;
        attached="";attachedName="";attachmentLabel.setVisibility(View.GONE);
        try{add("user",text);}catch(Exception e){toast(e.getMessage());return;}
        input.setText("");((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        busy=true;send.setText("■");render();notice("Yanıt hazırlanıyor…");final JSONArray snapshot=history;
        worker.execute(()->{String answer=null;try{ensureServer();notice("Kod yazılıyor…");
            JSONArray msgs=new JSONArray();msgs.put(new JSONObject().put("role","system").put("content","Sen Tork Developer AI, Türkçe yanıt veren bir yazılım asistanısın. Çalışan kod yaz. HTML oyun istenirse kendi başına çalışabilen tam HTML dosyasını html kod bloğunda ver. Gerçekte yapmadığın işlemleri yaptığını iddia etme. "));
            // Bound context by characters, preserving the most recent user message.
            int start=snapshot.length()-1,chars=0;for(int j=snapshot.length()-1;j>=0;j--){int len=snapshot.getJSONObject(j).optString("content").length();if(j<snapshot.length()-1&&chars+len>7000)break;chars+=len;start=j;}
            for(int j=start;j<snapshot.length();j++){JSONObject m=snapshot.getJSONObject(j);String s=m.getString("content");if(s.length()>10000)s=s.substring(0,10000);msgs.put(new JSONObject().put("role",m.getString("role")).put("content",s));}
            JSONObject body=new JSONObject().put("model","local").put("messages",msgs).put("max_tokens",1536).put("temperature",0.3).put("stream",false);
            HttpURLConnection c=connect("/v1/chat/completions");active=c;c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int code=c.getResponseCode();if(code!=200){String err=new String(readLimited(c.getErrorStream(),16000),StandardCharsets.UTF_8);throw new IOException("HTTP "+code+": "+err);}
            try(InputStream in=c.getInputStream()){JSONObject json=new JSONObject(new String(readLimited(in,500000),StandardCharsets.UTF_8));answer=json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");}
        }catch(Exception e){final String msg=e.getMessage();toast(msg==null?"Yanıt üretilemedi":msg);}finally{HttpURLConnection c=active;active=null;if(c!=null)c.disconnect();final String reply=answer;runOnUiThread(()->{busy=false;send.setText("↑");if(reply!=null){try{add("assistant",reply);}catch(Exception ignored){}render();}notice("Yerel model hazır");});}});
    }
    String extractHtml(String s){
        int a=s.toLowerCase(Locale.ROOT).indexOf("\u0060\u0060\u0060html");if(a>=0){int b=s.indexOf('\n',a),c=b<0?-1:s.indexOf("\u0060\u0060\u0060",b+1);if(b>=0&&c>b)return s.substring(b+1,c);}
        String l=s.toLowerCase(Locale.ROOT);int b=l.indexOf("<!doctype html");if(b<0)b=l.indexOf("<html");int e=l.lastIndexOf("</html>");return b>=0&&e>b?s.substring(b,e+7):null;
    }
    void preview(String html){WebView web=new WebView(this);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}});web.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);
        Dialog dialog=new Dialog(this);LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.addView(small("Kapat",v->dialog.dismiss()));page.addView(web,new LinearLayout.LayoutParams(-1,0,1));dialog.setContentView(page);dialog.setOnDismissListener(d->{web.stopLoading();web.destroy();});dialog.show();dialog.getWindow().setLayout(-1,-1);}
    void export(String html){pendingExport=html;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("text/html");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"tork-oyun.html");startActivityForResult(i,EXPORT);}
    @Override protected void onDestroy(){downloadHandler.removeCallbacks(downloadPoll);stopServer();if(active!=null)active.disconnect();worker.shutdownNow();io.shutdownNow();super.onDestroy();}
}
