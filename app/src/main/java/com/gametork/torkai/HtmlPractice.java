package com.gametork.torkai;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.util.Locale;

/** Only trusted, local examples; no execution of fetched content. */
final class HtmlPractice {
    static String[] run(String topic){String q=topic.toLowerCase(Locale.ROOT);if(!q.contains("html")&&!q.contains("css")&&!q.contains("web"))return null;
        String code="<!doctype html><html lang=\"tr\"><head><meta charset=\"utf-8\"><title>Tork AI</title></head><body><main><h1>Oyun prototipi</h1><button id=\"play\" type=\"button\">Oyna</button><p>Hazır</p></main></body></html>";
        Document d=Jsoup.parse(code);boolean ok=d.title().equals("Tork AI")&&d.select("main > h1").size()==1&&d.select("button#play[type=button]").size()==1&&d.select("html[lang=tr]").size()==1;
        return new String[]{code,ok?"PASS: 4 DOM yapı kontrolü; tarayıcı/JS çalıştırma testi değil.":"FAIL: DOM yapı kontrolü"};
    }
}
