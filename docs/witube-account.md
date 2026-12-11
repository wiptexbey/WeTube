# WeTube hesap ve abonelik aktarımı

**GmsCore ile hesap bağla** Android hesap seçicisini açar. Kullanıcı ayrı
kurduğu GmsCore’daki hesabı seçer veya ekler. WeTube seçilen hesap için izin
ister ve kanal profilini doğruladıktan sonra bağlantıyı saklar. İzin geçersiz
olursa **Hesap iznini yeniden ver** düğmesi seçiciyi yeniden açar.
[GmsCore resmî indirme sayfası](https://github.com/ReVanced/GmsCore/releases)
· [Android hesap seçicisi](https://developer.android.com/reference/android/accounts/AccountManager#newChooseAccountIntent(android.accounts.Account,java.util.List%3Candroid.accounts.Account%3E,java.lang.String%5B%5D,java.lang.String,java.lang.String,java.lang.String%5B%5D,android.os.Bundle))

GmsCore hesabın cihaza eklenmesini ve izin talebini yönetir. İncelenen
GmsCore sürümü isteği çağıran uygulamanın paket adı ve imzasıyla işliyor.
Hesap hizmetinin WeTube’a bu kapsamda erişim vereceği canlı hesapta
**doğrulanmadı**. GmsCore kurulumu tek başına bu erişimi garanti etmez.
[ReVanced kimlik doğrulayıcı kaynak kodu](https://github.com/ReVanced/GmsCore/blob/v0.3.13.2.250932/play-services-core/src/main/java/org/microg/gms/auth/loginservice/AccountAuthenticator.java)
· [Veri API yetkilendirme belgesi](https://developers.google.com/youtube/data/guides/authentication)

Bağlı hesapta abonelikleri yenileme, abone olma veya aboneliği kaldırma,
beğeni, yorum ve yanıt gönderme ile oynatma listesine ekleme yolları bulunur.
Bu işlemler için hesabın verdiği izin kullanılır. **Hesap bağlantısını kaldır**
WeTube’daki bağlantıyı siler. GmsCore hesabı Android’de kalır.

**Abonelik dosyasından aktar** seçeneği iki adımı gösterir. Resmî dışa aktarma
ekranında dosyayı oluştur, ardından arşivi açıp abonelik CSV dosyasını seç.
WeTube kanal kimliğini ve görünen adı okur, mevcut takipleri ve bildirim
tercihlerini korur. Kanallar Abonelikler sekmesinde yerel olarak görünür.

**İzleme geçmişini aktar** seçeneği, resmî veri dışa aktarımındaki
`watch-history.json` dosyasından en yeni 100 farklı videoyu yerel geçmişe
ekler. Ana sayfa önerileri yerel izleme geçmişini kullanır. Sağlayıcının
izleme geçmişi ve kişisel öneri akışı Veri API'si üzerinden sunulmaz.

## İsteğe bağlı tarayıcı OAuth yapılandırması

Bu yol, tarayıcı üzerinden dönüşü ayrıca yapılandırılmış derlemeler için
korunur. Android’de özel URI şemasının kabulü sağlayıcıya ve istemci ayarına
bağlıdır. Bu derlemede canlı tarayıcı dönüşü **doğrulanmadı**.

1. Cloud projesinde YouTube Data API v3'ü etkinleştir ve OAuth izin ekranını
   yapılandır. Proje test modundaysa giriş yapacak kullanıcıyı test listesine ekle.
2. APK'nın paket adı ve imza sertifikasının SHA-1 parmak iziyle Android OAuth
   istemcisi oluştur. Debug çeşidi paket adına `.debug` ekler.
3. İstemcinin gelişmiş ayarlarında özel URI şemasına izin ver. Dönüş adresi
   istemci kimliğinin noktayla ayrılmış bileşenleri ters çevrilerek oluşturulur.
   Örnek adres `com.googleusercontent.apps.CLIENT_ID:/oauth2redirect`.
4. Her imza ve paket çeşidi için ilgili açık istemci kimliğiyle APK'yı derle.

```powershell
$env:WETUBE_OAUTH_CLIENT_ID = 'YOUR_ANDROID_CLIENT_ID.apps.googleusercontent.com'
.\gradlew.bat :app:assembleDebug
```

Ortam değişkeni yerine Gradle kullanıcı ayarlarında
`wetube.oauthClientId` özelliği kullanılabilir.

İstemci kimliği boşsa tarayıcı OAuth yolu kapalıdır. Akış PKCE ve durum doğrulaması
kullanır. Yenileme anahtarı Android Keystore ile cihazda şifrelenir. İstemci
gizlisi, API anahtarı, tarayıcı çerezi ve geliştirici sunucusu gerekmez.

[Özel URI şemasının Android ayarı](https://developers.googleblog.com/improving-user-safety-in-oauth-flows-through-new-oauth-custom-uri-scheme-restrictions/)
[Veri API yetkilendirme belgesi](https://developers.google.com/youtube/data/guides/authentication)
