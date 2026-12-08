package com.gametork.torkai;
import java.util.*;
/** Local conversational routing. This is deliberately not presented as generative inference. */
final class ChatRouter {
    static String normal(String s){return s.toLowerCase(new Locale("tr","TR")).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
    static Set<String> terms(String s){
        Set<String> out=new LinkedHashSet<>();
        for(String w:normal(s).split(" "))if(w.length()>2&&!Arrays.asList("nedir","nasıl","bir","için","olan","hakkında","bana","ile","kimdir","anlat","bilgi","ver","öğren","araştır","ne","bu","şu","çok","olarak","mısın","misin","lütfen","et","yap").contains(w))out.add(w);
        return out;
    }
    static String casual(String q,String previous){
        String n=normal(q);
        if(n.matches("(selam|merhaba|selamlar|hey|slm)( (tork|ai|kanka|dostum))*"))return "Selam! Nasıl gidiyor?";
        if(n.matches("(naber|napıyon|naptın|napıyorsun|n apıyon|ne haber|ne var ne yok|nasılsın|nasilsin|nassın|naber kanka|iyi misin|nasıl gidiyor)(.*)?")&&n.split(" ").length<=5)return "Buradayım, seninle sohbet edebiliriz. Senden naber?";
        if(n.matches("(ne+|nee+|ha+|hı+|nasıl yani|ne dedin|anlamadım|anlamadim|ne diyorsun)"))return "Demek istediğim anlaşılmadı galiba. Hangi kısmı açıklayayım?";
        if(n.matches("(iyiyim|iyi|iyidir|fena değil|idare eder|çok iyiyim|gayet iyiyim)(.*)?")&&n.split(" ").length<=4)return "Günün nasıl geçiyor, neler yapıyorsun?";
        if(n.matches("(kötüyüm|üzgünüm|canım sıkılıyor|sıkıldım|canım sıkkın|moralim bozuk|yorgunum)(.*)?")&&n.split(" ").length<=5)return "Ne oldu? İstersen anlat, seni dinliyorum.";
        if(n.matches("(tamam|ok|okey|peki|olur|aynen|evet|hayır|yok|he|hmm|hıhı|doğru|tabii)"))return "Peki. Aklında başka ne var?";
        if(n.matches("(teşekkürler|teşekkür ederim|sağ ol|sağol|eyvallah|tşk|tesekkurler)(.*)?")&&n.split(" ").length<=5)return "Rica ederim.";
        if(n.matches("(görüşürüz|hoşça kal|bay bay|iyi geceler|güle güle)"))return "Görüşürüz, kendine iyi bak.";
        if(n.matches("(konuşalım|sohbet edelim|muhabbet edelim|benimle konuş|biraz sohbet edelim|sohbet etmek istiyorum)"))return "Olur, konuşalım. Bugün neler yaptın?";
        if(n.matches("(ne yapıyorsun|ne yapıyosun|neler yapıyorsun|neyle uğraşıyorsun)"))return "Seninle konuşuyorum. Uygun olduğunda öğrenme görevlerim de çalışıyor.";
        if(n.matches("(sen kimsin|adın ne|ismin ne)"))return "Ben Tork AI. Öğrenmeye çalışan yerel bir asistanım.";
        return null;
    }
    static boolean matchesSource(String query,String title,String body){
        Set<String> q=terms(query),t=terms(title);
        if(q.isEmpty()||t.isEmpty())return false;
        int hits=0;for(String w:q)if(t.contains(w))hits++;
        if(hits==0)return false;
        if(q.size()<=2)return hits==q.size();
        return hits>=2 && hits*2>=q.size();
    }
    static int score(String query,String title,String body){
        if(!matchesSource(query,title,body))return 0;
        Set<String> q=terms(query),t=terms(title),b=terms(body);
        int n=0;for(String w:q){if(t.contains(w))n+=5;else if(b.contains(w))n++;}
        return n;
    }
    static boolean factual(String s){
        String n=normal(s);
        return n.matches(".*\\b(nedir|kimdir|kaç|nerede|ne zaman|nasıl|neden|hangi|bilgi|araştır|açıkla|anlat)\\b.*")&&!terms(n).isEmpty();
    }
}
