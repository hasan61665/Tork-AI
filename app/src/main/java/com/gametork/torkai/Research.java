package com.gametork.torkai;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import java.util.Locale;

final class Research {
    static final String[] TOPICS=Curriculum.TOPICS;
    // Fixed official documentation targets; downloaded content is treated only as text.
    static String officialUrl(String topic){String q=topic.toLowerCase(Locale.ROOT);
        if(q.contains("html"))return "https://developer.mozilla.org/en-US/docs/Web/HTML";
        if(q.contains("javascript"))return "https://developer.mozilla.org/en-US/docs/Web/JavaScript";
        if(q.contains("css"))return "https://developer.mozilla.org/en-US/docs/Web/CSS";
        if(q.contains("webgl"))return "https://developer.mozilla.org/en-US/docs/Web/API/WebGL_API";
        if(q.contains("python"))return "https://docs.python.org/3/tutorial/index.html";
        if(q.contains("godot")||q.contains("game physics")||q.contains("oyun fizi"))return "https://docs.godotengine.org/en/stable/tutorials/physics/index.html";
        if(q.contains("three.js"))return "https://threejs.org/docs/";
        if(q.contains("blender")||q.contains("mesh")||q.contains("model")||q.contains("uv mapping"))return "https://docs.blender.org/manual/en/latest/modeling/index.html";
        if(q.contains("kotlin"))return "https://kotlinlang.org/docs/home.html";
        if(q.contains("android"))return "https://developer.android.com/guide";
        if(q.contains("gltf"))return "https://www.khronos.org/gltf/";
        return null;
    }
    static JSONObject official(String topic)throws Exception{String u=officialUrl(topic);if(u==null)return null;Document doc=Jsoup.connect(u).userAgent("TorkAI/0.2 learning prototype").timeout(12000).maxBodySize(1000000).followRedirects(false).get();Element main=doc.selectFirst("main, article, [role=main]");if(main==null)main=doc.body();main.select("script,style,nav,footer,header,aside").remove();String content=main.text().trim();if(content.length()<80)throw new IOException("Belge metni yetersiz");return new JSONObject().put("title",doc.title()).put("text",content.substring(0,Math.min(8000,content.length()))).put("url",u);}
    static JSONObject fetch(String topic,String lang)throws Exception{
        String endpoint="https://"+lang+".wikipedia.org/w/api.php?action=query&generator=search&gsrnamespace=0&gsrlimit=5&gsrsearch="+URLEncoder.encode(topic,"UTF-8")+"&prop=extracts%7Cinfo&exintro=1&explaintext=1&inprop=url&format=json&formatversion=2";
        HttpsURLConnection c=(HttpsURLConnection)new URL(endpoint).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","TorkAI/0.2 (Android personal learning prototype)");
        try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());String raw;try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>512000)throw new IOException("Yanıt çok büyük");out.write(buf,0,n);}raw=new String(out.toByteArray(),StandardCharsets.UTF_8);}JSONObject q=new JSONObject(raw).optJSONObject("query");if(q==null)throw new IOException("Kaynak yok");JSONArray pages=q.optJSONArray("pages");if(pages==null||pages.length()==0)throw new IOException("Kaynak yok");JSONObject p=null;int score=0;for(int i=0;i<pages.length();i++){JSONObject candidate=pages.getJSONObject(i);int s=ChatRouter.score(topic,candidate.optString("title"),candidate.optString("extract"));if(s>score){score=s;p=candidate;}}if(p==null)throw new IOException("Konuyla eşleşen başlık bulunamadı");String t=p.optString("extract").trim();if(t.length()<40)throw new IOException("Yetersiz kaynak");if(t.length()>8000)t=t.substring(0,8000);String url=p.getString("fullurl");if(!url.startsWith("https://"+lang+".wikipedia.org/"))throw new IOException("Kaynak alan adı geçersiz");return new JSONObject().put("title",p.getString("title")).put("text",t).put("url",url);}
        finally{c.disconnect();}
    }
}
