# Tork AI 0.5 — GameTork Studios

Özgün, deneysel Android yapay zekâ projesi. Hazır LLM kullanılmaz. 13.879 parametreli karakter tabanlı sinir ağı, rastgele başlangıç ağırlıklarından eğitilir. Sohbet ekranında yerel kaynak arama ve basit hazır yanıtlar kullanılır; model henüz doğal konuşma, bağımsız oyun/kod/görsel üretimi yapamaz.

## Öğrenme ve hafıza
- Koyu temalı sohbet ve yan menü; öğrenme merkezi, kalıcı hafıza, kod alıştırmaları, danışma kuyruğu, YouTube öğrenme, ayarlar.
- `HTML öğren` gibi bir mesaj, kullanıcı görevini SQLite kuyruğuna ekler. Bilgi bulunamayan sorular da otomatik araştırmaya alınır.
- WorkManager, otomatik konu listesinden yaklaşık 15 dakikalık aralıklarla teknik belgeleri ve Vikipedi metinlerini araştırır. Otomatik görevler ölçümsüz ağda ve düşük olmayan pilde çalışır; elle girilen görevler bağlantı olduğunda çalışabilir. Zamanlama kesin değildir; zorla durdurma ve Android pil kısıtları işleri erteleyebilir. Ağ sorguları üçüncü taraf kaynaklara gönderilir; gizli bilgi yazmayın.
- İlk 12 otomatik konu konuşma ve dil öğrenmesidir; ardından kod, 3D modelleme, resim tasarımı, oyun geliştirme ve genel bilim konuları sırayla işlenir. Başlangıçta yerel, özgün soru-cevap örnekleri kaydedilir. Kalıcı hafıza kaynak metnini, URL ve tarihini saklar. Kaynak sayısı bir doğruluk kanıtı değildir. Danışma kuyruğu eksik veya doğrulanmamış konuları listeler.
- HTML örneği yerel, önceden yazılmış kod üzerinde dört DOM kontrolü yapar; internetten indirilen kodu yürütmez. Genel kod üretimi ve gerçek tarayıcı testleri henüz yoktur.
- İlk 12 araştırma döngüsünde ve sonrasında her dört otomatik araştırma döngüsünde uygun veri varsa deneysel model eğitimi yapılır; ayrılmış metin üzerindeki kayıp iyileşmiyorsa güncelleme reddedilir. Bu, doğruluk veya insan gibi konuşma testi değildir.
- Harici danışma: ChatGPT/Gemini resmi sitesini açar ve soruyu panoya kopyalar. Kullanıcı göndermelidir. Otomatik API sorgusu, harici yanıt çekme veya harici model çıktısıyla eğitim yapılmaz. Yanıtların doğruluğu garanti edilemez.
- YouTube: araştırma konuları için otomatik olarak bir video arama konusu kaydedilir. Kullanıcı ilgili arama bağlantısını açabilir ve kendisine ait/izinli altyazı metnini veya kendi video notlarını kaynak bağlantısı ile içe aktarabilir. Notlar SQLite'ta kalır ve kaynak aramasında kullanılabilir; model eğitimine otomatik dahil edilmez. Otomatik video oynatma, indirme, transkripsiyon ve görüntü analizi yoktur. YouTube captions.download için altyazıyı düzenleme yetkisi gerekir: https://developers.google.com/youtube/data/reference/rest/v3/captions/download
- İnternet içeriği çalıştırılmaz. Bilgiler cihazda tutulur; uygulama verileri silindiğinde yerel hafıza kaybolur.

## Android izinleri ve bildirim
- Otomatik öğrenme varsayılan olarak açıktır. İlk açılışta Android 13 ve üstünde bildirim izni istenir. İnternet, ağ durumu ve açılış bildirimi izinleri normal manifest izinleridir; ayrı kullanıcı istemi gerekmez. Mikrofon, kamera, konum, kişiler ve geniş dosya erişimi bu sürüm için gerekli değildir.
- Bildirim izni açıkken "Tork AI öğreniyor" başlıklı sessiz durum bildirimi yayınlanır. Bildirim yalnızca etkin WorkManager foreground görevi sırasında gösterilir; görev bittiğinde veya durdurulduğunda WorkManager kaldırır. İlk açılışta pil optimizasyonu muafiyeti isteğe bağlı olarak istenir. Uygulama yeniden açıldığında yarım kalmış görev yeniden planlanır.
- Telefon yeniden başlatıldığında görevler yeniden planlanır. Mobil veri varsayılan olarak kapalıdır; ayarlardan açılabilir. Android zorla durdurma, ağ ve pil sınırlamalarını aşmaz. 7/24 kesintisiz çalışma garanti edilmez.

## GitHub APK
1. `Tork-AI` adında bir depo oluşturun (main dalı).
2. Bu arşivin içeriğini, gizli `.github` dizini dahil, deponun köküne yükleyin.
3. Actions > Tork AI APK > Run workflow. Main dalına push da derlemeyi başlatır.
4. Başarılı çalışmada Releases > Tork AI (debug) içinden Tork-AI.apk dosyasını indirin. Alternatif: Actions > Artifacts > Tork-AI-APK. Debug APK'dır; mağaza için ayrıca imzalı release gerekir.

Yerel derleme: JDK 17, Android SDK 35, Gradle 8.9: `gradle :app:assembleDebug`.

## Modeli yeniden eğitme
```sh
mkdir -p /tmp/tork-classes
javac -encoding UTF-8 -d /tmp/tork-classes app/src/main/java/com/gametork/torkai/TinyModel.java training/Train.java
java -cp /tmp/tork-classes Train training/corpus.txt app/src/main/assets/model.bin
```

## Test durumu
Özgün model eğitimi ve kayıt/yükleme testi yerelde çalıştı (13.879 parametre). Android SDK ve bağımlılıklar bu ortamda bulunmadığı için tam Android derlemesi, ağ ve cihaz testleri gerçekleştirilmedi. GitHub'a henüz gönderilmedi.

## 0.7: Özgün dikkat modeli
Tek başlı nedensel dikkat, 96 karakter bağlam, rastgele başlangıç, tüm ağırlıklar SGD ile eğitilir. GitHub başlangıç eğitimi ve kaydet/yükle testi yapar. Android doğrulama kaybı iyileşirse yeni ağırlıkları saklar; bu sohbet doğruluğunun ölçümü değildir. Normal sohbet henüz generatif değildir; deneysel üretim Sinir ağı deneyi bölümünde. Öğrenilen örnekler yalnızca tam eşleşmede kullanılır. Üretilen dosyalar menüsü HTML şablonu, hedef oyunu, SVG ve OBJ küp oluşturur ve dışa aktarır. Bunlar yerel şablonlardır; genel kod, görsel, 3D ve oyun yapay zekâları henüz yoktur. Öğrenme WorkManager ile Android koşullarına tabidir.

## 0.8
Native launcher icon, supervised dialogue continuation loss, held-out dialogue split, neural ranking of matching learned examples and optional explicitly marked free generation in chat. Free generation is experimental; this model does not achieve general-purpose LLM performance. No hosted API or external model required.

## 0.9: Büyük özgün dil modeli
`training/large/train.py` rastgele ağırlıklı çok katmanlı Transformer eğitimi, GPU/CPU, JSONL soru-cevap, checkpoint, doğrulama ve ONNX karşılaştırma testi sağlar. `python training/large/train.py --data training/corpus.txt --steps 2000 --export` veya Train original Tork model GitHub Actions iş akışı. Çıkan `tork-text.onnx` Android yan menüden içe aktarılır. Model [1,256] int64 UTF-8 byte token girişi ve [1,259] logits çıkışı kullanır. İçe aktarmadan büyük model çalışmaz. Varsayılan küçük model ve yerel öğrenme korunur. Büyük model ağırlıkları bu APK'da hazır bulunmaz ve telefonda eğitilmez. Son model kodunu kaydet özelliği kod bloklarını dosyaya çıkarır; bunlar güvenli kaynak önizleme olarak açılır, çalıştırılmaz. Model performansı veri ve işlem gücüne bağlıdır.

## 1.0: Yardımcı açık ağırlıklı modeller
Özgün Tork modelleri ve yerel WorkManager eğitimi korunur. Gemma 3 1B IT MediaPipe .task dosyasını lisansı kabul ederek https://huggingface.co/litert-community/Gemma3-1B-IT adresinden indirip yerel model menüsüne ekle. Modelin uyumluluğu ve cihaz belleği gerekir. Gemma lisansı Apache değildir. Ayrıca server/ klasöründeki kullanıcı tarafından çalıştırılan HTTPS servisi, Qwen 2.5 Instruct ve Coder, SDXL ve Shap-E kullanır. Servis opsiyoneldir; GPU gerekir, APK içinde değildir. Aktarım ancak kullanıcı açarsa yapılır. Gemma/Qwen ağırlıkları otomatik arka planda eğitilmez; kendi Tork modelinin eğitimi ayrıdır. Üretilen kod otomatik çalıştırılmaz.

## 2.0 mobil profil
Android 15, Snapdragon 6 Gen 3 ve 8 GB fiziksel RAM hedefiyle Q4 Gemma 3 1B (555 MB) önerilir. Q8 (1.07 GB) isteğe bağlı. Modeller merkezi RAM/depolama denetimi, lisans onayı, doğrudan indirme (isteğe bağlı HF read token, saklanmaz), tarayıcıdan indirme, model içe aktarma ve cihazda yanıt testi sunar. İndirme yalnızca uygulama açıkken yapılır; kesilirse baştan başlar. Ortak kaynak hafızası yerel model ve kullanıcı tarafından açıkça etkinleştirilen kendi sunucusu için kullanılır. Aktif sohbet sırasında arka plan görevleri yeni işe başlamaz; düşük RAM durumunda bekler. Java 21 ile önceki MediaPipe derleme hatası giderilmeye çalışıldı. Model kalitesi ve Android cihaz uyumluluğu henüz test edilmedi.
