# WeTube yayın hazırlığı

## Kimlik ve imza

Genel dağıtım kimliği `dev.wetube.app` şeklindedir. Mevcut deneme kurulumu
`dev.PLACEHOLDER.app.debug` olarak kalır. Yayın paketi ayrı kurulur; deneme
veritabanı silinmez ve otomatik olarak yeni pakete taşınmış sayılmaz.

APK'nın güncellenebilmesi için gelecek sürümlerde aynı yayın anahtarı korunmalıdır.
Anahtar ve parolaların şifreli, bağımsız bir yedeğini saklayın; kaynak depoya veya
APK'ya eklemeyin. Yerel imza dosyasının biçimi:

```properties
storeFile=/private/path/wetube-release.p12
storePassword=<local secret>
keyAlias=wetube
keyPassword=<local secret>
```

Dosyayı `WETUBE_SIGNING_PROPERTIES` ortam değişkeniyle veya
`-Pwetube.signingProperties=/private/path/release.properties` ile seçin.
Windows varsayılanı `%LOCALAPPDATA%/WeTube/Signing/release.properties` dosyasıdır.
CI için aynı bilgiler `WETUBE_KEYSTORE_FILE`, `WETUBE_KEYSTORE_PASSWORD`,
`WETUBE_KEY_ALIAS`, `WETUBE_KEY_PASSWORD` ortam değişkenleriyle verilebilir.

## Derleme ve bilgisayar kontrolleri

JDK ve SDK kurulu ortamda testler:

```sh
./gradlew :app:testDebugUnitTest :feature:search:testDebugUnitTest :core:common:test :core:model:test :core:innertube:test :core:data:testDebugUnitTest :core:media:testDebugUnitTest :core:extractor:testDebugUnitTest :core:ui:testDebugUnitTest
python3 scripts/verify_migrations.py
```

Üretilmiş sınıfların varyantlar arasında karışmaması için release ayrı çağrıdır:

```sh
./gradlew :app:kspReleaseKotlin --rerun :app:compileReleaseJavaWithJavac --rerun :app:assembleRelease --max-workers=2 --no-parallel --no-daemon '-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8'
python3 scripts/verify_release.py --apk app/build/outputs/apk/release/app-universal-release.apk --build-tools /path/to/android-sdk/build-tools/36.0.0
```

İmza yapılandırılmamışsa çıktı `app-universal-release-unsigned.apk` olur. CI'daki
`--allow-unsigned` yalnızca derleme kontrolüdür; yayın onayı değildir. İş akışı
otomatik GitHub Release yayımlamaz ve özel imza anahtarı yüklemez.

Doğrulayıcı; paket kimliğini, debug/test bayraklarını, çeviri kaynaklarını,
imza sertifikasını ve yanlışlıkla paketlenmiş özel anahtar dosyalarını denetler.
İmzalı APK için doğrulama JSON'u ve SHA-256 dosyası oluşturur. Bir APK'nın
imzalanmış olması tek başına uygulama davranışının doğrulandığı anlamına gelmez.

## Video bağlantılarını açma

Android 12 ve üzeri sürümlerde üçüncü taraf web adreslerinin uygulamada açılması
kullanıcının onayına bağlıdır. WeTube'un uygulama bilgileri → Varsayılan olarak aç
bölümünden desteklenen bağlantılara izin verin. YouTube bağlantıları otomatik
üstleniyorsa aynı bölümden YouTube'un otomatik açma tercihini kapatın. WeTube'a
gelen geçerli video bağlantısı Android'in seçim penceresinde YouTube ve WeTube
seçeneklerini sunar; YouTube kurulu değilse doğrudan WeTube açılır.

APK güncellemesi başka telefonların varsayılan uygulama tercihini kendiliğinden
değiştirmez. Bağlantının iki seçeneğini ayrı ayrı ve art arda açarak doğrulayın.

## Son cihaz kabul listesi

Aşağıdakiler gerçek yayın APK'sında doğrulanmadan sürüm tamamlanmış sayılmaz:

- Temiz kurulum, yeniden açılış ve bir sonraki aynı imzalı sürüme veri kaybetmeden güncelleme.
- İlk akış, yenileme, uzun aşağı/yukarı kaydırma ve müzik/oyun/rulet geçişleri.
- Normal/dikey/canlı video, 720p/1080p, kalite değişimi, kuyruk ve önceki/sonraki video.
- Arka plan, bildirim, kilit ekranı, kulaklık ve resim içinde resim kapatma.
- Wi-Fi kesilmesi/geri gelmesi; mobil bağlantı ve açılmayan içerikte toparlanma.
- İndirmeyi durdurma/devam/iptal, uygulamayı yeniden açınca devam ve çevrimdışı altyazı.
- Yerel profil ve gerçek GmsCore hesabında giriş/çıkış; desteklenen yazma işlemlerinin kaynak hesapta görülmesi.
- Küçük ve düşük bellekli en az bir cihazda akıcılık, bellek ve uzun oynatma.

Bu liste bilgisayardaki birim testleri veya SQLite şema kontrolü ile geçmiş
sayılmaz. Son durum ve ölçümler `release-verification.md` dosyasında tutulur.

Resmî temel: [Android imzalama](https://developer.android.com/studio/publish/app-signing)
ve [yayın hazırlığı](https://developer.android.com/studio/publish/preparing).
