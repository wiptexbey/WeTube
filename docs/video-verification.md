# Doğrulama — cihaz içi video sürümü

Tarih: 2026-11-01. Önceki boş iskeletin doğrulaması `verification.md` içinde
arşivlenmiştir. Bu rapor gerçek komut çıktıları esas alınarak güncellenir.

## Tamamlanan kontroller

- JDK 17, Gradle 9.8.2, AGP 9.5.0 yerleşik Kotlin, KSP 2.3.13,
  Hilt 2.60.1 ve SDK android-37.0 ile işlevsel debug derlemesi geçti.
  İlk işlevsel derleme: 397 görev, `BUILD SUCCESSFUL`, 6 dakika 40 saniye.
- Modelin 5 ve bağlantı ayrıştırıcının 4 JVM testi geçti.
- İptal edilmiş aramanın yeni sonuçları ezmemesi ve sayfaların tekrarları
  ayıklaması için 2 Android yerel JVM testi geçti.
- Opt-in canlı kontrol `-PliveProbe=true` ile geçti: 1 test, sıfır hata,
  sıfır atlama, yaklaşık 6.5 saniye. Gerçek arama, yayın çözümleme ve seçilen
  medya URL'lerinden Range isteğiyle veri okunması kontrol edildi.
  Bu kontrol video/ses senkronu veya ekranda oynatma testi değildir.
- `ktlintFormat`: 108 görev, başarılı. Son `ktlintCheck` ve inceleme sonrası
  derlemelerin sonucu aşağıdaki son kontrol bölümüne yazılır.
- Bağlı cihaz kontrolü: ADB başarıyla çalıştı, cihaz listesi boş.
- Kaynaklarda `com.google.android.gms` taraması eşleşme vermedi.
- Uygulama geliştirici API anahtarı kullanmaz. `.env` APK'ye aktarılmaz;
  imzalı medya URL'leri Room'a kaydedilmez, loglanmaz. Room yalnızca kanonik
  video bağlantısı, başlık, kanal ve thumbnail metadata'sını tutar.

## Kod incelemesi

İlk release küçültmesi Rhino'nun isteğe bağlı JavaBean JSON dönüştürücüsünün
Android'de olmayan beş `java.beans` sınıfı yüzünden durdu. Rhino 1.8.1 kaynakları,
extractor'ın gerçek JAR bytecode'u ve R8'in `missing_rules.txt` çıktısı incelendi.
Kullanılan yürütme yolu doğrudan Rhino `Context` ve güvenli standart nesneleridir;
masaüstü JSR-223 köprüsü `rhino-engine` bağımlılıktan çıkarıldı. Resmi extractor
README'sinin reflection koruma kuralları ile yalnızca bu beş isteğe bağlı sınıf
için dar `dontwarn` kuralları eklendi. Genel hata bastırma kullanılmadı.
Reflection korumasından sonra R8 ayrıca Rhino'nun JVM JIT yolundaki
`jdk.dynalink` referanslarını bildirdi. Extractor bytecode'u yorumlayıcı modunu
açtığından bu masaüstü JIT paketi kullanılmaz; yalnızca bu pakete yönelik
uyarı kuralı eklendi (resmi istemcinin de kullandığı yaklaşım).
Kaynaklar: https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.26.5
ve https://github.com/mozilla/rhino/tree/Rhino1_8_1_Release

Bağımsız incelemede bulunan bağlantı kopması, iptal edilen controller
bağlantıları ve HLS kalite kısıtı sorunları için düzeltmeler eklendi:
disconnect temizliği, bağlantı Mutex/generation kontrolü, başarısız/terk edilmiş
future serbest bırakma ve hizmette ExoPlayer maksimum video yüksekliği.
Bu davranışların gerçek cihaz testi henüz yapılmadı.
İkinci kaynak incelemesinde önceki üç bulgunun giderildiği ve yeni kritik/önemli
bir somut bulgu görülmediği bildirildi. İncelemeci build veya cihaz testi çalıştırmadı.

## Son kontrol

Son komut: `:app:assembleDebug :app:assembleRelease :core:model:test
:core:innertube:test :feature:search:testDebugUnitTest
:core:extractor:testDebugUnitTest ktlintCheck -PliveProbe=true`.

**BUILD SUCCESSFUL**, 3 dakika 58 saniye; 1118 görev (59 çalıştı, 4 cache,
1055 güncel). R8, release kaynak küçültmesi ve `lintVitalRelease` geçti.
Son test XML'leri toplam **12 test, 0 hata, 0 başarısız, 0 atlanan** gösteriyor:
model 5, URL ayrıştırıcı 4, arama 2, canlı çözümleme 1. Bağımlılık dışlaması
sonrası canlı kontrol ayrıca 8.25 saniyede geçti; son komutta güncel sonuç
yeniden kullanıldı. `ktlintCheck` tüm modüller için başarılı.

Universal debug APK: `app/build/outputs/apk/debug/app-universal-debug.apk`.
Boyut: 33,501,812 bayt. SHA-256:
`42931f0db60b256ee1ab6d2087e6661af433d06e631a561128f7a825d69e493d`.
`apksigner verify --verbose` başarılı, bir imzalayan, APK Signature Scheme v2.
APK arşivinde `.env` dosyası sayısı **0**; DEX dosyalarında
`Lcom/google/android/gms/` referansı sayısı **0**.

Universal release: `app/build/outputs/apk/release/app-universal-release-unsigned.apk`,
3,539,876 bayt. Bu dosya **imzasızdır**, doğrudan kurulum için sunulmaz.
Release'in derlenmesi gerçek cihazdaki R8 çalışma zamanını doğrulamaz.

## Doğrulanmayanlar

- Gerçek telefon veya emülatörde kurulum, arayüzün görsel denetimi, döndürme,
  tam video/ses oynatma ve senkron: **doğrulanmadı**.
- Bildirim/arka plan oynatma, kulaklık kesilmesi, kalite değişiminde konum,
  servis kopması/yeniden bağlanması ve çok varyantlı HLS seçimi cihazda:
  **doğrulanmadı**.
- Soğuk açılış, jank, bellek, batarya ve diğer istemcilerle hız karşılaştırması:
  **doğrulanmadı**. Sabit cache ve sayfalama sınırları ölçülmüş performans
  üstünlüğü anlamına gelmez.
- GitHub Actions workflow'u dosya olarak hazır; uzakta **doğrulanmadı**.
- Release imzalama ve mağaza/F-Droid dağıtımı yapılmadı.
- Hesap girişi, abonelik senkronizasyonu, yorumlar, dosya indirme ve PiP yok.

Bağımlılıkların yayımlanmış sürümleri kaynaklardan doğrulandı; SDK minor sürüm
seçiminin “en son stable” olup olmadığına ilişkin katalogdaki `# VERIFY`
işareti korunuyor. Kullanılan SDK'nın yerel derlemeyi geçmesi bu işareti kaldırmaz.

## Yerel kanıt dosyaları

Git'e alınmayan `.scaffold/video-functional.log`, `video-live-proof.xml`,
`video-format4.log`, ilk iki başarısız küçültme için `video-final.log` /
`video-final2.log` ve başarılı son kontrol için `video-final3.log`;
ilgili modüllerde Gradle test XML'leri.
Arama testi önce olmayan API nedeniyle başarısız oldu, uygulandıktan sonra geçti.
Model/URL testlerinde ilk derleme uygulamadan önce tamamlanmadığından bu iki
test grubu için red-green döngüsünün gözlemlendiği iddia edilmez.
