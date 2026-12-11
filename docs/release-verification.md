# WeTube 1.0 doğrulaması

## Son paket — sürüm kodu 33

- Sponsor atlama bildirimi ve geri alma düğmesi 3 saniye görünür.
- İmzalı yayın derlemesi ve APK doğrulaması başarılı.
- USB üzerinden mevcut uygulamanın üzerine kurulum başarılı; cihazda işlevsel
  test yapılmadı.
- SHA-256: `4035dd5ba7934b5f6de08c8cbcdb3a3c7f3119d5cdff924c77b09e7199b32ca4`.
- Ortam dosyaları, yerel hesap verileri ve özel imza anahtarları kaynak dağıtımına
  dahil edilmez.

## Önceki kapsamlı kontrol — sürüm kodu 29

Tarih: 10 Aralık 2026. Bu rapor son bağlantı yönlendirme düzeltmesini kapsar.

## Bilgisayar kontrolleri

- Uygulama birim testleri ve debug derlemesi başarılı.
- Arama, ortak, model, InnerTube, veri, medya, extractor ve UI modül testleri başarılı.
- JUnit sonuçları: 559 kontrol, 542 geçti, 17 atlandı; hata/başarısızlık yok.
  İsteğe bağlı gerçek ağ kontrolleri atlanan testlere dahildir.
- SQLite 1→4, 2→4, 3→4 geçişleri veriyi koruyarak şemayla eşleşti.
- 543 kaynak/yapılandırma/belge dosyasında yüksek güvenli API anahtarı ve özel
  anahtar kalıpları bulunmadı. Bu tarama her tür sırrın yokluğunu kanıtlamaz.
- İmza dosyaları kaynak ağacının dışındadır; .env, imza dosyaları, derleme
  önbellekleri ve APK dosyaları kaynak paylaşımının dışında tutulmalıdır.

## Bağlantı düzeltmesi

MIUI seçim ekranı WeTube hedefini yeniden çözümlerken HTTP filtresi bulunmayan
hedefi açmıyordu. WeTube hedefi için ayrı bir uygulama eylemi ve eşleşen filtre
eklendi. Dış web bağlantıları tek yönlendiricide kalır; yeniden seçim döngüsü
oluşmaz. Aynı bağlantı yeniden geldiğinde yönlendirici yeni isteği işler.
Ana ekran işlediği bağlantıyı tüketir; yeniden oluşturulunca tekrar açmaz.

Telefon: USB bağlantılı M2101K7BG, Android 13. Geçici debug uygulamasında:

- Yerel Android seçim ekranından WeTube açıldı.
- Aynı ekranın YouTube seçeneği YouTube'u açtı.
- YouTube açıkken tekrar gelen bağlantı seçim ekranını tekrar açtı.
- `jNQXAC9IVRw` videosu WeTube'da gerçekten oynadı; medya oturumu oynuyor
  durumunda, konum yaklaşık 6,5 saniye, önbellek 19 saniye olarak gözlendi.
- İlk denenen `aqz-KE-bpKQ` videosu WeTube'da erişim hatası verdi. Her videonun
  oynadığı iddia edilmez; bu kaynak hatası bağlantı seçiminin açılmasından ayrıdır.
- Yalnızca bu görev için yeni kurulmuş debug paketi test sonrasında kaldırıldı.
  Yayın uygulamasının hesabı, veritabanı ve indirmeleri silinmedi.

## İmzalı APK ve son cihaz kontrolü

İmzalı release derlemesi başarılı (9 dakika 28 saniye). Paket `dev.wetube.app`,
sürüm `1.0 (29)`, 897 çeviri kaynağı; debug/test bayrakları kapalıdır.
Önceki yayınla aynı sertifika ve APK imzası doğrulandı.
Sonuçlar dağıtım klasöründeki APK doğrulama JSON'u ve cihaz kabul raporunda tutulur.
Dağıtım yolu: `build/distribution/WeTube-1.0/`.

Kullanıcı 10 Aralık 2026 tarihinde telefondaki testleri kendisinin tamamladığını
ve sorun görmediğini bildirdi. Bu kullanıcı bildirimi son derlenen APK üzerinde
bağımsız bir cihaz testi yapıldığı anlamına gelmez. Talebi doğrultusunda ek
cihaz testi yapılmadı.

## Doğrulanmadı

Bu görevde bütün cihazlar, temiz kurulum, uzun oynatma, hesap senkronizasyonu,
indirmeler, ağ geçişleri ve düşük bellekli cihaz performansı yeniden doğrulanmadı.
Bu nedenle iki bağlantı seçeneğinin kontrolü tüm uygulamanın hatasız olduğu
anlamına gelmez. Kapsamlı kabul listesi [RELEASE.md](RELEASE.md) içindedir.
