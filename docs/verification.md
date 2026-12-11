# Doğrulama

Bu dosya önceki **boş iskelet** tesliminin kaydıdır. Güncel işlevsel video
sürümünün sonuçları [video-verification.md](video-verification.md) dosyasındadır.

Kontrol tarihi: 2026-11-01. Bu kayıt yalnızca gerçekten çalıştırılan kontrolleri
başarılı olarak belirtir. Boş sınıflara davranış testi eklenmemiştir.

## Sonuçlar

| Kontrol | Sonuç |
|---|---|
| Gradle Wrapper JAR SHA-256 | Resmî versions/current değeriyle eşleşti |
| JDK 17 arşiv SHA-256 | Sağlayıcının metadata değeriyle eşleşti |
| 48 doğrudan sürümlü dependency POM'u | Resmî depolarda bulundu |
| 8 sürümsüz dependency alias'ı | Compose/OkHttp BOM yönetiminde |
| TOML ve 17 manifest/resource XML dosyası | Ayrıştırıldı |
| 18 ürün modülü, bağımlılık yönleri | Döngü ve feature-to-feature kenarı yok |
| common/model/innertube JVM sınırları | Android import/manifest/Android plugin yok |
| Ürün kaynakları | Java dosyası ve yasak marka adı yok |
| SDK olmadan :core:innertube:build | BUILD SUCCESSFUL; son komut 19 saniye, 13 görev; test görevi NO-SOURCE |
| Tüm modüllerde ktlintFormat | BUILD SUCCESSFUL; 103 görev |
| Android assembleDebug | BUILD SUCCESSFUL; son sade komut 3 saniye, 500 görev up-to-date, configuration cache yeniden kullanıldı |
| Release APK ve cihaz/emülatör testi | Çalıştırılmadı, doğrulanmadı |

SDK'sız komutta ANDROID_HOME ve ANDROID_SDK_ROOT ortam değişkenleri kaldırılmış,
local.properties kullanılmamış ve yalnızca JVM convention projesi yapılandırılmıştır.
Araçlar geçici .scaffold klasöründe tutulmuştur; uygulama kaynaklarına dahil değildir.

İlk başarılı Android derlemesi 6 dakika 25 saniyede 508 görevle tamamlandı
(419 çalıştırıldı, 79 cache, 10 up-to-date). Biçimlendirme sonrası hiçbir ek
Gradle seçeneği olmadan `gradlew.bat assembleDebug` tekrar başarıyla çalıştı.
Hilt ve Room'un KSP görevleri gerçek derlemede çalıştı; bu sonuç boş iskeletin
derleme uyumunu doğrular, gelecekteki uygulama davranışını doğrulamaz.

Oluşan APK'lar:

- app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
- app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk
- app/build/outputs/apk/debug/app-x86_64-debug.apk
- app/build/outputs/apk/debug/app-universal-debug.apk

## assembleDebug çalıştırma adımları

1. JDK 17 kurun ve JAVA_HOME değerini bu JDK'ya yönlendirin.
2. Android SDK Manager'da katalogdaki SDK Platform'u kurun. Şu anki açık seçim
   `platforms;android-37.0` paketidir. API 37 minor SDK'ları için güncel SDK Manager
   kullanın. AGP'nin gerektirdiği Build Tools ve platform-tools paketlerini kurun.
3. SDK lisanslarını SDK Manager üzerinden kabul edin.
4. ANDROID_HOME veya local.properties/sdk.dir ile SDK yolunu tanımlayın.
5. Proje kökünde Windows'ta `.\gradlew.bat assembleDebug`, Linux/macOS'ta
   `chmod +x gradlew` ardından `./gradlew assembleDebug` çalıştırın.
6. SDK'sız JVM kontrolü için `./gradlew :core:innertube:build` çalıştırın.

Bu oturumda ağ el sıkışması beklemelerini sınırlamak için Android denemesinde
`-Dorg.gradle.internal.http.connectionTimeout=10000`,
`-Dorg.gradle.internal.http.socketTimeout=15000` ve
`-Djava.net.preferIPv4Stack=true` komut seçenekleri de kullanılmıştır.
Bunlar proje ayarlarına eklenmemiştir.

## VERIFY listesi

- compileSdk = 37: SDK artifacti yayımlanmış; en güncel kararlı OS/API hedefi
  iddiası, SDK kurulum sayfasındaki Preview ifadesi nedeniyle kesinleştirilmedi.
- targetSdk = 37: aynı kararlı hedef teyidi gerekiyor.
- compileSdkMinor = 0: 37.0 paketi açıkça seçildi; repository listesinde bulunan
  37.1/37.2 sürümlerinden hangisinin son kararlı minor API olduğu teyit edilmeli.

Üçüncü taraf kütüphane/plugin sürümleri tahmin edilmedi. Metadata ve kaynak
bağlantıları docs/versions.md içindedir. Sürüm yayımlanma kontrolü, tüm araç
birleşiminin derleme veya çalışma zamanı doğrulamasının yerine geçmez.

## Bilerek ertelenenler

- InnerTube endpoint hostları ve gerçek browse/search/next/player/queue istekleri.
- SAPISIDHASH, stream URL imza/n-param çözümü ve herhangi bir JS motoru.
- WebView giriş akışı, CookieManager okuma ve oturum uygulaması.
- Tink anahtar yönetimi ve şifreli DataStore serializer'ları.
- Room entity/DAO/gerçek veritabanı, schema dosyaları ve repository uygulamaları.
- ExoPlayer, MediaSession, DataSource ve SimpleCache kurulumu.
- Gerçek UI, feature navigation bağlantıları ve WorkManager işleri.
- baselineprofile modülü, release imzalama ve dağıtım yapılandırması.

## Uygulama kararları ve inceleme

Boş dizinde Git deposu bulunmadığı için verilen çalışma köküne yazıldı; commit,
branch, push veya yayın yapılmadı. Derleme ayarları ve placeholder'lar için
uygulamayı tekrar eden birim testleri yerine gerçek Gradle ve yapısal kontroller
kullanıldı. Kapsam dışı iş mantığı eklenmedi.

AGP built-in Kotlin ile KGP'nin ortak üst classloader'da bulunması gerektiğinden
Android kapsamına koşullu AGP buildscript classpath'i eklendi. JVM kapsamı bu
artifacti ve Android convention projesini yüklemez. Serialization ve ktlint'in
görebildiği KGP sürümü kök plugin alias'larıyla katalogdan seçilir.

Zorunlu uppercase PLACEHOLDER paketi ve yorumdan oluşan rezerv dosyalar için
ktlint'in package-name ve no-empty-file kuralları yalnızca kaynak Kotlin
dosyalarında devre dışı bırakıldı. Diğer ktlint kuralları açıktır.

İstenen app.namespace/applicationId kökü tek Gradle özelliğinden yönetilir.
Kotlin paketleri de değiştirilecekse IDE refactor işlemi gerekir; manifestteki
tam sınıf adları README'de açıklanmıştır. Sadece kimlik değişikliği mevcut sınıf
çözümlemesini bozmaz.

Bağımsız salt-okunur inceleme önemli bir yapısal sorun bulmadı. Açıkça verilen
-PjvmOnly=true seçeneğinin karma görev isteğine üstün gelmesiyle ilgili belge
ifadesi düzeltildi. Ertelenmiş inceleme bulgusu yoktur.
