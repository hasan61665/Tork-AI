package com.gametork.torkai;
import org.json.*;
import java.util.*;
final class ConversationMemory {
 static String context(JSONArray chat,String prompt){StringBuilder b=new StringBuilder();for(int i=Math.max(0,chat.length()-8);i<chat.length();i++){JSONObject m=chat.optJSONObject(i);if(m!=null)b.append(m.optBoolean("user")?"soru: ":"cevap: ").append(m.optString("text")).append('\n');}return b.append("soru: ").append(prompt).toString();}
 static String reply(JSONArray chat,String q){String n=ChatRouter.normal(q);if(n.matches("(az önce|biraz önce|en son) (ne dedim|ne söyledim|ne yazdım)|önceki mesajım neydi")){for(int i=chat.length()-2;i>=0;i--){JSONObject m=chat.optJSONObject(i);if(m!=null&&m.optBoolean("user"))return "Önceki mesajında “"+m.optString("text")+"” demiştin.";}return "Bu sohbette önceki mesajını bulamadım.";}
 if(n.matches("(adım ne|benim adım ne|ismim ne|benim ismim ne)")){for(int i=chat.length()-2;i>=0;i--){JSONObject m=chat.optJSONObject(i);if(m==null||!m.optBoolean("user"))continue;String t=m.optString("text").trim();java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("(?iu)^(?:benim )?(?:adım|ismim)\\s+([\\p{L}][\\p{L} -]{0,35})[.!]?$").matcher(t);if(matcher.matches())return "Bu sohbette adının "+matcher.group(1)+" olduğunu söylemiştin.";}return "Bu sohbette adını henüz söylemedin.";}
 return null;}
}
