package com.gametork.torkai;
import android.app.*;
import android.content.Context;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Limited offline procedural tools. No arbitrary downloaded code is executed. */
final class CreativeTools {
 static File dir(Context c){File f=new File(c.getFilesDir(),"outputs");f.mkdirs();return f;}
 static File file(Context c,String name)throws IOException{if(!name.matches("[a-z0-9_-]+\\.(html|svg|obj)"))throw new IOException("Geçersiz dosya adı");return new File(dir(c),name);}
 static String[] names(Context c){String[] result=dir(c).list((d,n)->n.matches("[a-z0-9_-]+\\.(html|svg|obj)"));if(result==null)return new String[0];Arrays.sort(result,Collections.reverseOrder());return result;}
 static String create(Context c,String request){String q=ChatRouter.normal(request);if(!(q.contains("oluştur")||q.contains("uret")||q.contains("üret")||q.contains("yaz")||q.contains("yap")))return null;String ext,body,kind;
  if(q.contains("html")&&q.contains("oyun")){ext="html";kind="dokunmatik hedef oyunu";body=GAME;}
  else if(q.contains("html")){ext="html";kind="HTML sayfa başlangıç şablonu";body=PAGE;}
  else if(q.contains("svg")){ext="svg";kind="prosedürel vektör manzara";body=SVG;}
  else if(q.contains("obj")&&(q.contains("küp")||q.contains("kup"))){ext="obj";kind="UV koordinatlı küp modeli";body=OBJ;}
  else return null;
  String name="tork_"+System.currentTimeMillis()+"."+ext;
  try(FileOutputStream out=new FileOutputStream(file(c,name))){out.write(body.getBytes(StandardCharsets.UTF_8));out.getFD().sync();return "Dosyayı oluşturdum: "+name+"\nİçerik: "+kind+". Bu, yerel üretim aracı şablonudur; özgün yapay zekâ tasarımı değildir. Yan menü → Üretilen dosyalar bölümünden önizleyebilir ve dışa aktarabilirsin.";}catch(Exception e){return "Dosya üretilemedi: "+e.getMessage();}
 }
 static void preview(Activity a,String name){try{File f=file(a,name);String content=new String(java.nio.file.Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8);if(name.endsWith(".obj")){TextView t=new TextView(a);t.setTextIsSelectable(true);t.setText(content);new AlertDialog.Builder(a).setTitle(name).setView(t).setPositiveButton("Kapat",null).show();return;}WebView w=new WebView(a);w.getSettings().setJavaScriptEnabled(name.endsWith(".html"));w.getSettings().setAllowFileAccess(false);w.getSettings().setAllowContentAccess(false);w.getSettings().setBlockNetworkLoads(true);w.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView view,android.webkit.WebResourceRequest r){return true;}});w.loadDataWithBaseURL(null,content,name.endsWith(".svg")?"image/svg+xml":"text/html","UTF-8",null);new AlertDialog.Builder(a).setTitle(name).setView(w).setPositiveButton("Kapat",(d,i)->w.destroy()).setOnCancelListener(d->w.destroy()).show();}catch(Exception e){Toast.makeText(a,String.valueOf(e.getMessage()),Toast.LENGTH_LONG).show();}}
 static final String PAGE="<!doctype html><html lang='tr'><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Tork AI</title><style>body{font:18px system-ui;background:#171717;color:white;padding:24px}button{padding:12px}</style><h1>Merhaba!</h1><p>Tork AI HTML başlangıç sayfası.</p><button id='b'>Tıkla</button><script>let n=0;document.getElementById('b').onclick=e=>e.target.textContent='Tıklama: '+(++n)</script></html>";
 static final String GAME="<!doctype html><html lang='tr'><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Hedef Oyunu</title><style>body{margin:0;background:#151c26;color:white;font:20px system-ui;overflow:hidden}#field{position:relative;height:75vh;background:#203049;overflow:hidden}#target{position:absolute;width:58px;height:58px;border:0;border-radius:50%;background:#58d5b3}header{padding:12px}button{touch-action:manipulation}</style><header>Skor: <span id='s'>0</span> | Süre: <span id='t'>30</span> <button id='reset'>Başlat</button></header><div id='field'><button id='target' aria-label='Hedef'></button></div><script>const field=document.getElementById('field'),target=document.getElementById('target'),score=document.getElementById('s'),time=document.getElementById('t');let n=0,left=30,timer;function move(){target.style.left=Math.random()*Math.max(0,field.clientWidth-58)+'px';target.style.top=Math.random()*Math.max(0,field.clientHeight-58)+'px'}function start(){clearInterval(timer);n=0;left=30;score.textContent=n;time.textContent=left;target.disabled=false;move();timer=setInterval(()=>{time.textContent=--left;if(left<=0){clearInterval(timer);target.disabled=true}},1000)}target.onclick=()=>{if(left>0){score.textContent=++n;move()}};document.getElementById('reset').onclick=start;start()</script></html>";
 static final String SVG="<svg xmlns='http://www.w3.org/2000/svg' width='1024' height='768' viewBox='0 0 1024 768'><defs><linearGradient id='sky' x2='0' y2='1'><stop stop-color='#142e57'/><stop offset='1' stop-color='#9ccfdf'/></linearGradient></defs><rect width='1024' height='768' fill='url(#sky)'/><circle cx='770' cy='180' r='95' fill='#f2d39a'/><path d='M0 600L250 250 480 560 700 300 1024 620V768H0Z' fill='#354a62'/><path d='M0 660L320 470 550 640 820 450 1024 650V768H0Z' fill='#1c353a'/></svg>";
 static final String OBJ="# Tork AI procedural cube\nv -1 -1 -1\nv 1 -1 -1\nv 1 1 -1\nv -1 1 -1\nv -1 -1 1\nv 1 -1 1\nv 1 1 1\nv -1 1 1\nvt 0 0\nvt 1 0\nvt 1 1\nvt 0 1\nf 4/1 3/2 2/3 1/4\nf 5/1 6/2 7/3 8/4\nf 1/1 2/2 6/3 5/4\nf 2/1 3/2 7/3 6/4\nf 3/1 4/2 8/3 7/4\nf 4/1 1/2 5/3 8/4\n";
}
