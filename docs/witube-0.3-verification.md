# WiTube 0.3.0 doğrulama

7 Kasım 2026

## Apple tasarım ilkeleri uygulaması

- **Amaç ve sadelik.** İndir, Kaydet ve Yorumlar oynatıcıda görünür. Paylaşım
  ve listeye ekleme aynı yerdeki ikincil menüde bulunur.
- **Kullanıcı kontrolü.** Başarısız açılışta geri dönülebilir ve aynı video
  yeniden denenebilir. Çevrimdışı denemede yerel dosya kullanılır. İndirmeyi
  silmeden önce hangi kopyanın kaldırılacağı gösterilir.
- **Sorumluluk.** Hesap ekranı web oturumunun cihazda açıldığını, Ayarlar ise
  videoların İndir seçeneğiyle diske kaydedildiğini açıklar.
- **Tanıdıklık ve esneklik.** Alt gezinme ayrıntı ekranında geldiğin sekmeyi
  işaretler. İşlem düğmeleri dar alanda alt satıra iner. Ayar anahtarları
  birer ekran okuyucu denetimi, video yükleme ve hatalar sesli geri bildirim
  olarak sunulur.
- **Özen ve keyif.** Kısa oynatma geçişleri ve görsel yükleme göstergeleri
  durum değişikliklerine bağlıdır. Cihazdaki etkileşim ve ekran okuyucu
  davranışı doğrulanmadı.

[Apple Design Principles](https://developer.apple.com/design/human-interface-guidelines/design-principles)

## Shorts ve hareket güncellemesi

Shorts ayrı bir dikey oynatma ekranı kullanıyor. Kaydırma sırasında komşu
kapaklar gösteriliyor ve yeni video, kaydırma yerleşince açılıyor. Tek
oynatma yüzeyi sayfa değişiminde yerinde kalıyor. Alt sekmelerde kısa ölçek
ve renk geçişi, Shorts'ta ise kapak geçişi ve hareketli kontrol grubu var.
Son kaynakla debug ve optimize APK derlemeleri başarılı. Kayıt
`.scaffold/witube-shorts-motion-final.log` dosyasında.

Bir sonraki cihaz kontrolünde önce Shorts'u art arda iki yönde kaydır. Sonra
hızlı kaydırma sonrasında son görünen videonun sesini ve görüntüsünü, dokunarak
duraklatmayı ve normal oynatıcıya dönmeyi kontrol et. Bu turda telefon
kullanılmadı. Cihazdaki görünüm ve kaydırma akıcılığı doğrulanmadı.

## Arayüz ve hesap güncellemesi

- Güncel debug ve optimized APK'lar aynı kaynakla derlendi. Son Gradle
  çalıştırması başarılı, APK imzaları doğrulandı. 39 birim testi geçti.
  Derleme kaydı `.scaffold/witube-polish-final.log` dosyasında.
- Son kaynakta geri gezinme ve liste konumu korunur. Ana Sayfa konu seçimi
  akışı yerinde değiştirir. Video kartları kaynak sağladığında kanal görseli
  ve yayın zamanını gösterir.
- Canlı içerik koşusunda 7 test geçti. Genel Shorts akışının ilk ve ikinci
  sayfası 48'er kayıt döndürdü. Bu test içerik kaynağını kapsar. Shorts
  oynatıcı etkileşimleri telefonda doğrulanmadı.
- Hesap işlemleri tarayıcı oturumunda açılır. WiTube içinde oturum açma ve
  otomatik senkronizasyon kapsamı açık. Hesap sayfalarının gerçek cihazda
  açılması doğrulanmadı.

## Önceki 0.3.0 masaüstü koşusu

- Güncel debug APK `app/build/outputs/apk/debug/app-universal-debug.apk`.
  Aynı sürüm numaralı optimized paket daha erken üretildi ve kanal yüklemeleri
  için eklenen son yedeği içermiyor. İki APK'nın imzası `apksigner verify` ile
  doğrulandı. `ktlintCheck` modül kontrolleri geçti.
- Model, URL ayrıştırma, arama, kütüphane ve medya testleri için son çalıştırma
  sonuçları 39 test, 0 başarısız. Kayıtlar `.scaffold/witube-resume-final.log` ve
  modüllerin Gradle test
  raporlarında. Kütüphane testleri CSV ayrıştırma, yedek biçimi ve çevrimdışı
  indirme seçimi dahil olmak üzere yerel davranışları kapsar.
- Son canlı test koşusunda 7 test geçti. Arama, öneri, oynatma kaynağı çözümleme,
  genel akış, oynatma listesi, kanal sekmeleri ve yorum/yanıt sorguları gerçek
  içerikle çalıştırıldı. Blender kanalının Video, Shorts ve Canlı sekmeleri
  sırasıyla 30, 35 ve 30 kayıt döndürdü. Kayıt
  `.scaffold/witube-live-final.log` dosyasında.
- Canlı Shorts sorgusu iki sayfada da kaynak tarafından kısa video olarak
  işaretlenmiş sonuç döndürmedi. Shorts oynatma doğrulanmadı.
- İlk arama ve önbellek isabeti için karşılaştırılabilir süre ölçümü doğrulanmadı.

## Telefon

Bu aşamada cihaz aranmadı ve APK yüklenmedi. Görsel yerleşim, 1080p, arka plan
sesi, kilit ekranı ve bildirim kontrolleri, PiP, SponsorBlock'un oynatıcıdaki
davranışı, indirmede Android MP4 birleştirme, tarayıcı girişinin cihazda
açılması ve CSV'nin gerçek cihazdan seçilmesi doğrulanmadı.

Hesap menüsünün kapsamı [hesap ve abonelik aktarımı](witube-account.md)
dosyasında. 0.2.0 cihaz testleri [önceki raporda](witube-0.2-verification.md).
