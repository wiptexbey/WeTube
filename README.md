# WeTube

[APK indir](https://github.com/wiptexbey/WeTube/releases/latest) ·
[Kaynak kodu](https://github.com/wiptexbey/WeTube) ·
[Gizlilik](docs/PRIVACY.md)

GPL-3.0-only lisanslı, Kotlin ve Jetpack Compose ile geliştirilmiş Android video
istemcisi (Android 8.0 ve üzeri). Ana Sayfa, Abonelikler ve Sen bölümlerini; arama, kanal ve liste
sayfalarını, yerel profilleri, geçmişi, beğenilenleri, indirmeleri ve arka planda
oynatmayı içerir. Ana sayfada Tümü, Müzik, Oyun ve Rulet filtreleri bulunur.
Çevrim içi hesap bağlantısı isteğe bağlıdır ve ayrı kurulan GmsCore kullanır.

Uygulama geliştirici sunucusu gerektirmez. Keşfet, kaynak hizmetin sunduğu
sonuçları yerel tercihlerle sıralar; kaynak hizmetin özel öneri algoritmasının
aynısı olduğu iddia edilmez. Desteklenmeyen hesap işlemleri başarıyla yapılmış
gibi sunulmaz. Topluluk gönderileri ve yanıtlar okunabilir; topluluk beğenisi,
oy verme ve yorumlara beğeni/yanıt gönderme etkin değildir.

[Yayın durumu ve kontroller](docs/RELEASE.md) · [Veri kullanımı](docs/PRIVACY.md)

Bu proje Google/YouTube ile bağlantılı değildir.

## Gereksinimler

- JDK 21 ve JAVA_HOME (Gradle daemon toolchain); uygulama JVM 17 hedefiyle derlenir.
- Android Studio veya Android SDK command-line tools.
- Katalogdaki compileSdk/compileSdkMinor değerlerine karşılık gelen SDK Platform
  (mevcut seçim android-37.0), SDK Build Tools ve platform-tools.
- Bağımlılıkları indirmek için internet erişimi.

SDK yolunu ANDROID_HOME ortam değişkeni veya izlenmeyen local.properties içindeki
sdk.dir ile tanımlayın. Windows yollarında ters eğik çizgileri kaçırın veya `/`
kullanın. SDK Manager üzerinden gerekli lisansları kabul edin.

## Derleme

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat :app:assembleOptimized
.\gradlew.bat :core:innertube:build
```

Linux/macOS:

```bash
chmod +x gradlew
./gradlew assembleDebug
./gradlew :core:innertube:build
```

İkinci komut Android SDK olmadan çalışacak şekilde yalnızca JVM modüllerini seçer.
Birden fazla görev verilirse hepsinin tam `:core:common:`, `:core:model:` veya
`:core:innertube:` yoluyla belirtilmesi gerekir. Genel `build`/`assembleDebug`
komutları ve IDE senkronizasyonu tüm Android modüllerini içerir. Gerekirse açıkça
`-PjvmOnly=true` kullanılabilir; bu modda Android görevleri bulunmaz.

Debug APK'ları app/build/outputs/apk/debug altında oluşturulur. arm64-v8a,
armeabi-v7a, x86_64 ve universal APK yapılandırılmıştır. Release küçültme açıktır;
özel imzalama anahtarları kaynak depoya dahil edilmez.

`optimized` varyantı release küçültmesi kullanır ve mevcut deneme kurulumunu
güncellemek için `.debug` paket kimliğiyle yerel debug imzasını korur. Yalnızca
yerel cihaz denemesi içindir; üretim imzası değildir. Çıktı:
`app/build/outputs/apk/optimized/app-universal-optimized.apk`.

Genel dağıtım için `:app:assembleRelease` kullanılır. Yayın kimliği
`dev.wetube.app`, deneme kimliği `dev.PLACEHOLDER.app.debug` olarak ayrıdır.
İmza dosyası `WETUBE_SIGNING_PROPERTIES` ile belirtilir; Windows'taki varsayılan
konum `%LOCALAPPDATA%/WeTube/Signing/release.properties` dosyasıdır. Bu dosya ve
anahtar APK'ya veya kaynak depoya eklenmez. Yapılandırma yoksa derleme imzasızdır;
`scripts/verify_release.py` imzasız APK'yı dağıtım için kabul etmez.

Testler ile release üretimini ayrı Gradle çağrılarında çalıştırın. Tam komutlar,
imza ortam değişkenleri ve yapılmayan cihaz kontrolleri [yayın belgesindedir](docs/RELEASE.md).


## Modüller

- app: Application, Activity, ekran koordinasyonu ve DI kökü.
- core/common, core/model, core/innertube: Android SDK kullanmayan JVM modülleri.
- Diğer core modülleri: ağ/oturum/depolama/veritabanı/medya/UI sınırları.
- core/extractor: cihaz içi yayın çözümleme adaptörü; NewPipeExtractor bağımlılığı.
- core/database: Room entity/DAO ve yerel kütüphane.
- core/media: tek MediaSession/ExoPlayer, birleşik video-ses kaynakları ve cache.
- feature/search: iptal edilebilir, sayfalı arama durumu ve yarış durumu testleri.
- Diğer feature modülleri sonraki ekran ayrıştırmaları için hazır sınırlar içerir.
  Mevcut ekranlar ve tarayıcıya açılan hesap menüsü app içinde birleştirilmiştir.
- build-logic/convention: yedi Android convention plugin'i.
- build-logic/jvm-convention: app.jvm.library; Android eklentisi çözümlemez.

Feature modülleri birbirine bağlı değildir. InnerTube katmanı Hilt bilmez;
DI bağlantısı core/extractor ve core/data modüllerindedir. Room schema export
yolu core/database/schemas'dır. Pure JVM InnerTube modülü model import etmez.

## Kimlik ve sürümler

applicationId ve tüm Android namespace kökleri gradle.properties içindeki tek
app.namespace özelliğinden gelir. Uygulama adı yalnızca app_name string kaynağındadır.
Namespace değişikliği Kotlin paketlerini otomatik yeniden yazmaz. Kaynak paketleri
de değiştirilecekse IDE'nin Rename Package refactor işlemiyle paketleri ve manifestteki
tam sınıf adlarını birlikte güncelleyin. Tam sınıf adları sayesinde yalnızca
applicationId/namespace değiştirmek mevcut sınıf çözümlemesini bozmaz.

Tüm bağımlılık/plugin sürümleri gradle/libs.versions.toml içindedir. Wrapper'ın
bootstrap properties dosyası zorunlu dağıtım URL'sini ve checksum'u içerir;
Gradle sürümünü katalogdan değiştirdikten sonra `./gradlew wrapper` çalıştırın
ve yeni dağıtımın distributionSha256Sum değerini resmî kaynaktan güncelleyin.
Gradle'ın yerleşik kotlin-dsl eklentisi Wrapper'ın gömülü sürümünü kullanır.

[Sürüm kaynakları](docs/versions.md) ve [gerçek doğrulama sonuçları](docs/verification.md)
ayrı kaydedilir. Sürümün yayımlanmış olması, tüm araç birleşiminin derlendiği
anlamına gelmez. VERIFY işaretleri kontrol edilmeden sürüm uyumu varsayılmamalıdır.

## Sunucusuz çalışma ve gizli bilgiler

Geliştirici backend'i, resmi Data API anahtarı veya `.env` gerekmez. İstekler
kullanıcının telefonundan içerik servisine ve yayın CDN'ine gider. Tamamen cihazda
çalışma internetsiz video erişimi anlamına gelmez. APK içine veya BuildConfig'e
gizli değer aktarılmaz. `.env`, imzalama dosyaları, yerel SDK ve analiz çıktıları
gitignore kapsamındadır. Android APK içine konan bir `.env` gizli kalmaz;
ileride özel bir servis anahtarı gerekirse sunucusuz istemcide korunamaz.

Kaydedilenler yalnızca metadata ve bağlantı saklar. Geçmiş en fazla 100 kayıt
tutar; kaydedilen videolar otomatik silinmez. Sayfalı arama 200 sonuçla, çözümleme
eşzamanlılığı iki görevle, HTTP yanıtı 16 MiB ile sınırlıdır. Yayın cache'i 128 MB,
HTTP cache'i 32 MB sınırındadır. Kalite seçimi varsayılan 720p tavanı kullanır;
daha düşük çözünürlük yoksa en küçük mevcut akış seçilir. Bu ölçülmüş bir hız
veya pil tüketimi üstünlüğü iddiası değildir.

## Açık kaynak yaklaşımı

[NewPipe](https://github.com/TeamNewPipe/NewPipe) cihaz içi çözümleme yaklaşımı,
[LibreTube](https://github.com/libre-tube/LibreTube) alternatif istemci mimarisi
için incelendi. Uygulamalarının kaynakları veya özgün APK'dan kod kopyalanmadı.
[NewPipeExtractor v0.27.1](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1)
GPL uyumlu bir kütüphane bağımlılığı olarak kullanılıyor. Java/Rhino içeren bu
üçüncü taraf bağımlılık, kendi Kotlin kaynaklarımızdan ayrıdır. Yalnızca ilgili
artifact grubu için JitPack ve Android NIO desugaring eklendi. Bu seçim önceki
boş iskeletin JS motoru kullanmama kararını işlevsel video aşamasında değiştirir.

Hesap girişi, kişiselleştirilmiş abonelikler, indirme ve çevrimdışı video,
yorumlar, PiP, sponsor bölümü atlama ve baseline profile henüz uygulanmadı.
Servis protokolü değişiklikleri ve doğrulama istemleri erişimi bozabilir.
İmzalı release ve F-Droid dağıtımı için lisans, bağımlılık ve cihaz testleri gerekir.

## Testler

```powershell
.\gradlew.bat :core:model:test :core:innertube:test
.\gradlew.bat :feature:search:testDebugUnitTest
.\gradlew.bat :core:extractor:testDebugUnitTest -PliveProbe=true
.\gradlew.bat assembleDebug assembleRelease ktlintCheck
```

Canlı test ağ kullanır; varsayılan olarak atlanır. İmzalı yayın bağlantılarını
ve gizli değerleri test loglarına yazmaz. Güncel sonuçlar [Doğrulama](docs/video-verification.md)
dosyasındadır. Son yayın kontrolleri [yayın doğrulaması](docs/release-verification.md)
dosyasındadır. `DELIVERY.md` önceki boş iskeletin
arşiv görüntüsüdür; güncel kaynak dosyaları esas alınmalıdır.
