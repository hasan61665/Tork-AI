package com.gametork.torkai;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
/** OpenAssistant OASST1, Apache-2.0. Turkish human-authored conversation corpus.
 * Imported text is experimental training material only, not a verified factual answer. */
final class DialogueResearch {
    static final String SOURCE="https://huggingface.co/datasets/OpenAssistant/oasst1";
    static int fetch(LearningStore db)throws Exception{
        Map<String,JSONObject> all=new LinkedHashMap<>();
        for(String split:new String[]{"train","validation"}){
            for(int offset=0;offset<600;offset+=100){
                JSONArray rows=page(split,offset);
                for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i).optJSONObject("row");if(row==null||row.optBoolean("deleted")||!"tr".equals(row.optString("lang")))continue;String id=row.optString("message_id");if(!id.isEmpty())all.put(id,row);}
                if(rows.length()<100)break;
            }
        }
        StringBuilder sample=new StringBuilder();int count=0;
        for(JSONObject a:all.values()){
            if(!"assistant".equals(a.optString("role")))continue;
            JSONObject q=all.get(a.optString("parent_id"));
            if(q==null||!"prompter".equals(q.optString("role")))continue;
            String question=q.optString("text").trim(),answer=a.optString("text").trim();
            if(question.length()<3||answer.length()<3||question.length()>500||answer.length()>1400)continue;
            if(question.matches("(?s).*\\b[\\w.+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b.*")||answer.matches("(?s).*\\b[\\w.+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b.*"))continue;
            if(sample.length()+question.length()+answer.length()>45000)break;
            sample.append("soru: ").append(question).append("\ncevap: ").append(answer).append('\n');count++;
        }
        if(count==0)throw new IOException("Türkçe soru-cevap çifti alınamadı");
        db.save("Türkçe sohbet eğitim verisi",new JSONObject().put("title","OpenAssistant OASST1 Türkçe (Apache-2.0)").put("url",SOURCE).put("text",sample.toString()));
        return count;
    }
    private static JSONArray page(String split,int offset)throws Exception{
        String u="https://datasets-server.huggingface.co/filter?dataset=OpenAssistant%2Foasst1&config=default&split="+split+"&where="+URLEncoder.encode("\"lang\"='tr'","UTF-8")+"&offset="+offset+"&length=100";
        HttpsURLConnection c=(HttpsURLConnection)new URL(u).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","TorkAI/0.6");
        try{if(c.getResponseCode()!=200)throw new IOException("Sohbet veri kaynağı HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>3000000)throw new IOException("Yanıt sınırı");out.write(b,0,n);}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8)).getJSONArray("rows");}}finally{c.disconnect();}
    }
}
