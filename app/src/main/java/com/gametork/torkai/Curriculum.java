package com.gametork.torkai;
final class Curriculum {
    static final int DIALOGUE_TOPICS=12;
    static final String[] TOPICS={
        "Türkçe konuşma", "İletişim", "Diyalog", "Etkin dinleme", "Konuşma analizi", "Edimbilim", "Söz edimi", "Türkçe dil bilgisi", "Soru cevap", "Conversational turn-taking", "Cooperative principle", "Natural language processing",
        "HTML", "CSS", "JavaScript", "Python programming language", "Java programming language", "Kotlin programming language", "Software testing", "Debugging", "Android software development", "WebGL", "Three.js", "Data structure", "Algorithm", "Database", "Computer security", "3D modeling", "Polygon mesh", "Blender software", "UV mapping", "Texture mapping", "glTF", "Skeletal animation", "Procedural modeling", "Color theory", "Digital painting", "Image composition", "Lighting in computer graphics", "Typography", "Pixel art", "Computer graphics", "Image generation", "Game design", "Godot game engine", "Game physics", "Game AI", "Game optimization", "Level design", "Procedural generation", "Animation", "User interface design", "Shader", "Mathematics", "Physics", "Chemistry", "Biology", "Astronomy", "Geography", "History", "Economics", "Psychology", "Music theory", "Linguistics", "Engineering", "Environmental science", "Statistics", "Machine learning", "Ethics", "Art history"};
    static String topic(int index){return TOPICS[Math.floorMod(index,TOPICS.length)];}
    static String language(int index){return Math.floorMod(index,TOPICS.length)<9?"tr":"en";}
    static final String[][] PAIRS={
        {"merhaba","Merhaba. Bugün ne hakkında konuşmak istersin?"},
        {"selam","Selam. Nasıl gidiyor?"},
        {"naber","Senden naber? Günün nasıl geçiyor?"},
        {"ne haber","Buradayım, seninle sohbet edebiliriz. Senden ne haber?"},
        {"nee","Hangi kısmı anlaşılmadı? Daha açık anlatayım."},
        {"napıyon","Seninle sohbet ediyorum. Sen ne yapıyorsun?"},
        {"muhabbet edelim","Olur. Bugün neler yaptın?"},
        {"canım sıkkın","Ne oldu? İstersen anlat."},
        {"günaydın","Günaydın. Bugün için bir planın var mı?"},
        {"iyi akşamlar","İyi akşamlar. Günün nasıl geçti?"},
        {"nasılsın","Çalışıyorum. Sen nasılsın?"},
        {"iyiyim","Güzel. Bugün ne yapmak istersin?"},
        {"çok iyiyim","Güzel. Bugün neler yaptın?"},
        {"yorgunum","Yoğun bir gün mü geçirdin? İstersen konuşabiliriz."},
        {"canım sıkılıyor","İstersen bir oyun fikri geliştirebilir veya başka bir konuda konuşabiliriz."},
        {"teşekkür ederim","Rica ederim."},
        {"teşekkürler","Rica ederim."},
        {"sağ ol","Rica ederim."},
        {"görüşürüz","Görüşürüz."},
        {"iyi geceler","İyi geceler."},
        {"sen kimsin","Ben Tork AI. Yerel hafızası ve deneysel sinir ağı olan bir asistanım."},
        {"anlamadım","Hangi kısmı anlaşılmadı? Daha açık anlatmayı deneyebilirim."},
        {"emin misin","Emin olmadığım konularda kaynakları kontrol etmem gerekir."},
        {"bana yardım eder misin","Elbette. Hangi konuda yardıma ihtiyacın var?"},
        {"ne yapıyorsun","Öğrenme görevlerimi ve sohbeti yönetiyorum."},
        {"bir şey soracağım","Sorabilirsin."},
        {"tamam","Peki."},
        {"özür dilerim","Sorun değil."},
        {"selam nasılsın","Selam. İyiyim demek yerine çalıştığımı söyleyebilirim; sen nasılsın?"},
        {"bugün ne yaptın","Öğrenme merkezinden araştırma ve eğitim geçmişimi görebilirsin."},
        {"bugün çok yoruldum","Bugün seni en çok ne yordu?"},
        {"biraz sohbet edelim","Olur. Bugün nasıl geçti?"},
        {"ne hakkında konuşalım","İstersen gününden, oyunlardan veya aklındaki bir konudan konuşabiliriz."},
        {"bunu tekrar anlat","Hangi kısmı tekrar açıklamamı istersin?"},
        {"daha kısa anlat","Hangi açıklamayı kısaltmamı istersin?"},
        {"beni anladın mı","Anladığımdan emin olmak için isteğini kendi sözlerinle tekrar yazabilirsin."},
        {"bilmiyorsan söyle","Emin olmadığım bir konuda kesinmiş gibi konuşmam."},
        {"bir fikrim var","Anlat, birlikte değerlendirelim."}
    };
    static String examples(){StringBuilder b=new StringBuilder();for(String[] p:PAIRS)b.append("soru: ").append(p[0]).append("\ncevap: ").append(p[1]).append('\n');return b.toString();}
}
