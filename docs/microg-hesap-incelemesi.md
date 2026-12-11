# microG hesap bağlantısı incelemesi

19 Kasım 2026

## Kaynaklarda doğrulananlar

- ReVanced GmsCore AccountAuthenticator, isteği çağıran paket ve imzayla AuthManager’a geçiriyor. AuthManager OAuth isteğinde bu kimliği kullanıyor. AccountAuthenticator bazı istisnalarda hata Bundle’ı yerine null döndürüyor; istemci yalnızca zaman aşımı görebiliyor.
- microG #3278 kaydında kayıtlı olmayan paket/SHA-1 için OAuth reddi açıkça görülüyor. Bu, WeTube telefonunda aynı hata gözlendiği anlamına gelmez.
- ReVanced’ın kimlik değiştirme mekanizması PackageSpoofUtils ve yamalı istemci entegrasyonu kullanıyor. microG’yi kurmuş olmak bağımsız bir uygulamaya otomatik OAuth kaydı sağlamıyor.
- Velune LoginScreen WebView/CookieManager oturumu kullanıyor; aynı uygulamadaki InnerTube istemcisi SAPISIDHASH gönderiyor. Bu yöntem microG tokenını YouTube Data API’ye vermekle eşdeğer değil. WeTube’a bu alternatif web oturumu uygulanmadı.

Kaynaklar:
- https://github.com/ReVanced/GmsCore/blob/master/play-services-core/src/main/java/org/microg/gms/auth/loginservice/AccountAuthenticator.java
- https://github.com/ReVanced/GmsCore/blob/master/play-services-core/src/main/java/org/microg/gms/auth/AuthManager.java
- https://github.com/ReVanced/GmsCore/blob/master/play-services-base/core/src/main/kotlin/org/microg/gms/common/PackageSpoofUtils.kt
- https://github.com/microg/GmsCore/issues/3278
- https://github.com/nikhilvishwakarma00/Velune/blob/main/app/src/main/kotlin/com/nikhil/yt/ui/screens/LoginScreen.kt
- https://developer.android.com/reference/android/accounts/AccountManager

## Uygulanan düzeltme

- Girişte arka plan getAuthToken çağrısı ve ayrı izin ekranı başlatıp tekrar sorgulama kaldırıldı.
- Android’in Activity alan etkileşimli getAuthToken çağrısı kullanılıyor. Aynı istek izin ekranı boyunca açık kalıyor ve gerçek sonuç callback’inden token alınıyor. Elle tekrar sorgulayan prompt state’leri silindi.
- Kullanıcı etkileşimine 120 saniye sınır tanındı; iptal edildiğinde bekleyen AccountManagerFuture iptal ediliyor. Arka plan token yenilemesi ekran açmıyor.
- Seçilen sağlayıcı/hesap eşleşmesi ve kanal API doğrulaması korunuyor. Token alınmadan ve API kabul etmeden hesap bağlandı gösterilmiyor.
- Zaman aşımı artık kesin olarak bildirim sorunu diye açıklanmıyor. Sağlayıcı açıklama döndürürse kayıt reddi ile yeniden hesap doğrulaması ayrılıyor; bilinmeyen hata gövdesi kullanıcıya gösterilmiyor.
- Başka uygulamanın paket/imzası taklit edilmedi; gömülü kimlik bilgisi veya GMS SDK bağımlılığı eklenmedi.

## Doğrulama sınırları

Bağlı cihazdaki mevcut son günlüklerde incelenen microG etiketleri için giriş hata kaydı yoktu. Yeni hesap işlemi başlatılmadı; parola, e-posta veya token çıktıya yazılmadı. Bu nedenle cihazdaki asıl hata kesinleşmedi. Etkileşimli izin akışı ve gerçek hesap bağlantısı telefonda doğrulanmadı. Paket/imza kaydı gerçekten reddediliyorsa bu değişiklik kaydı oluşturmaz; uygulamanın kendi yetkilendirme kaydı veya ayrı web-oturumu entegrasyonu gerekir. Sadece süreyi uzatmak bu engeli çözmez.

## İkinci inceleme: RVX paket/imza eşlemesi

Önceki inceleme bağımsız WeTube kimliğiyle yapılan isteği ele alıyordu ve RVX manifest eşlemesini uygulamamıştı. RVX’in güncel destek yaması incelenerek eksik alanlar bulundu ve bu sürüme eklendi:

- app.revanced.android.gms.SPOOFED_PACKAGE_NAME
- app.revanced.android.gms.SPOOFED_PACKAGE_SIGNATURE
- app.revanced.MICROG_PACKAGE_NAME

Eşleme hedefi ve SHA-1 değeri RVX kaynak dosyasından doğrulandı. SHA-1 ayrıca daha önce incelenen APK’nın 24–32 API imza kaydıyla eşleşiyor. Bunlar gizli anahtar değildir. Bu alanlar GmsCore’un hesap isteğinde kullandığı kimliği değiştirir; WeTube’un applicationId’si ve APK imzası değişmez. GMS SDK eklenmedi.

Kaynaklar:
- https://github.com/anddea/revanced-patches/blob/main/patches/src/main/kotlin/app/morphe/patches/shared/gms/GmsCoreSupportPatch.kt
- https://github.com/anddea/revanced-patches/blob/main/patches/src/main/kotlin/app/morphe/patches/youtube/utils/gms/GmsCoreSupportPatch.kt

Derleme başarılı; mevcut hesap testleri güncel/passed. Son APK’nın binary manifestindeki alanlar ayrıca kontrol edildi. Bu, sunucunun hesabı veya YouTube Data API erişimini kabul ettiğinin testi değildir. Gerçek giriş kullanıcı tarafından denenmelidir; geliştirici giriş başlatmadı.

## Kullanıcıdan doğrulanan hata ve yerel hesap uçlarına geçiş

Kullanıcı paket/imza eşlemesinden sonra “GmsCore izin verdi, ancak hesap API’si WeTube için etkin değil” mesajını bildirdi. Bu mesaj yalnızca geçici microG tokenı ile Data API çağrısında accessNotConfigured alınan dalda üretiliyor. Dolayısıyla bu denemede token alınmış; hata sonraki hesap API’sinde. Önceki “uygulama kaydı” açıklaması giriş ve Data API hizmet kaydını yeterince ayırmıyordu.

Bu sürümde microG oturumu public youtube/v3 API’sinden ayrıldı:
- YouTube.js AccountManager’ın OAuth için kullandığı TV istemcisi ve account/accounts_list ile etkin profil doğrulanıyor. İsimsiz, oturumsuz veya belirsiz çok hesaplı yanıtla oturum kaydedilmiyor.
- microG kapsamı YouTube.js OAuth2 kaynağında doğrulanan http://gdata.youtube.com kapsamına geçirildi; eski Data API kapsamı bu yolda kullanılmıyor. Yeni izin istenebilir.
- microG abonelikleri ve oynatma listeleri browse ile, sayfalama döngüsü ve üst sınır korunarak okunuyor. Kanal sahipleri yanlışlıkla abonelik sayılmıyor.
- Abonelik, beğeni, listeye video ekleme ve üst düzey yorum gönderme microG oturumunda yerel hesap uçlarına yönlendirildi. OAuth kaydı bulunan bağımsız Data API oturumunun mevcut yolu korunuyor.
- Beğeni durumu okunamıyorsa varsayım yapılıp işlem gönderilmiyor. Yorum yanıtı için gerekli sunucu parametresi henüz taşınmadığından microG yolunda açık desteklenmiyor mesajı gösteriliyor; başarı taklit edilmiyor.

Ek kaynaklar:
- https://github.com/LuanRT/YouTube.js/blob/main/src/core/managers/AccountManager.ts
- https://github.com/LuanRT/YouTube.js/blob/main/src/core/managers/InteractionManager.ts
- https://github.com/LuanRT/YouTube.js/blob/main/src/core/managers/PlaylistManager.ts
- https://github.com/LuanRT/YouTube.js/blob/main/src/utils/Constants.ts
- https://github.com/LuanRT/YouTube.js/blob/main/src/core/OAuth2.ts
- https://github.com/LuanRT/YouTube.js/blob/main/protos/misc/params.proto

Saf JVM testleri profil doğrulama, yanlış/anonim profil reddi, abonelik ayrıştırması, devam belirteci, bilinmeyen beğeni durumu ve yorum parametrelerini kapsıyor. Gerçek hesapla servis uyumu ve cihazda giriş henüz doğrulanmadı; kullanıcı adına giriş veya yazma işlemi yapılmadı.

## Hesap kütüphanesi ve arayüz bütünleştirme

Son çalışma ağacında çevrimdışı profil silme, hesap bağlandıktan sonra yeniden açma teklifi, hesap geçmişini ayrı gösterme, yorumlarda avatar/ad ve aynı alanda yazma, aramada odak/klavye değişiklikleri bulundu ve birlikte denetlendi. Profil silme cihaz kütüphanesini/indirilenleri silmez. Yeniden açma onayla Android görevini yeniden oluşturur; süreç zorla öldürülmez. Açılışta hesap kütüphanesi yeniden yüklenir.

Ek düzeltme: browse ve guide istekleri YouTube.js’in ilgili hesap kütüphanesi çağrıları gibi WEB istemcisine ayrıldı; OAuth hesap doğrulaması TV istemcisinde kaldı. Önceki sürümde bütün uçlar TV şeması istiyordu. İstemci sürümleri Constants.ts kaynağında doğrulanan değerlerdir.

Tam çift yönlü eşitleme henüz yok: hesap geçmişinden ilk üç sayfa okunur; WeTube izlemelerinin YouTube geçmişine yazılması, öneri algoritması, microG yorum yanıtları ve yerel liste oluşturma/silme işlemlerinin hesaba aktarılması uygulanmış sayılmaz. Mevcut kaynak bu sınırları hesap ekranında belirtir. Gerçek sunucu yanıtlarıyla abonelik/geçmiş ve işlem eşitleme doğrulanmadı; telefon arayüz testi kullanıcıya bırakıldı.

## Hesap okumalarında 400 ve yorum yerleşimi

Kullanıcı hesap listelerinde 400 bildirdi; elimizde sunucunun ayrıntılı ret gövdesi olmadığı için kesin kök neden doğrulanmış sayılmaz. Tek bir WEB biçimine bağlı okuma yerine Android microG tokenına uygun ANDROID istemcisiyle başlanır. Yalnızca 400 alan okumalarda WEB/TV biçimleri sınırlı denenir. 401/403, ağ hataları ve yazma işlemleri tekrar edilmez. İlk sayfada seçilen istemci devam sayfalarında sabit tutulur; farklı istemcilerin devam belirteçleri karıştırılmaz. İstemci kimliği/sürümü/header/body birlikte oluşturulur. Bu ret/yetkilendirme ayrımı birim testine eklendi.

Yorumlarda avatar solda, isim ve metin sağda; bölücü çizgiler kaldırıldı. Yazma kutusu yuvarlatılmış ve dolgu renkli, yanında erişilebilir gönder ikonu var. Klavye açıldığında alan görünür kalacak şekilde boşluk uygulanır.

Kaynak: https://github.com/LuanRT/YouTube.js/blob/main/src/utils/HTTPClient.ts
Gerçek hesapla 400 hatasının kalktığı ve telefon üzerindeki yorum görünümü henüz doğrulanmadı; kullanıcı giriş/UI testi yapılmadı.

## Hesap önerileri ve yeni izlemelerin gönderilmesi

- Ana sayfa/Tümü, bağlı microG hesabı varken FEwhat_to_watch yanıtından beslenir; yerel keşfet önerileri yerine hesap önerileri gösterilir. Sayfalama, hata ve yükleme durumları bağlıdır. Hesap önerisi alınamazsa anonim akış hesap önerisi gibi sunulmaz. Anonim Shorts rafı hesap ana sayfasından çıkarıldı; ayrı Shorts sekmesi için kişiselleştirme eklenmedi.
- Abonelik ayrıştırması normal guideSectionRenderer kanal bölümlerini de destekler; kişisel kütüphane gibi karma bölümlerdeki kendi kanalını abonelik saymaz. Browse navigateAction yönlendirmeleri parametreleriyle ve üç adım sınırıyla izlenir.
- Gerçek çevrimiçi oynatma üç saniye sürerse, microG oturumu ve geçmiş kaydı açıkken, kimliği doğrulanmış player yanıtından izleme adresleri alınır. Video kimliği kontrol edilir. playback ve varsa watchtime, YouTube.js MediaInfo yöntemindeki parametrelerle gönderilir. Kayıt adresi HTTPS ve izinli YouTube host/path denetiminden geçer; yönlendirmeler takip edilmez. API anahtarı eklenmedi.
- Tekrarlayan oynat/duraklat aynı oturumda tekrar kayıt göndermez; sınır yüz kayıttır. Hesap değişimi önceki hesabın öneri/geçmiş yanıtlarını yeni hesaba taşımaz. Geçmiş duraklatılırsa yeni izleme gönderimi yapılmaz; zaten yola çıkmış HTTP isteği geri alınamaz.
- Bildirimden sonra sunucudaki geçmiş yeniden okunur. Video görünmüyorsa doğrulanmadığı belirtilir. Son izlenen cihaz kayıtları da geçmişte hemen görünür. Ağ/gönderim hatası görünür bir uyarı oluşturur; kalıcı çevrimdışı izleme gönderim kuyruğu eklenmedi.
- Kaynaklar: YouTube.js core/mixins/MediaInfo.ts, core/Actions.ts, core/managers/AccountManager.ts ve src/Innertube.ts.
- Testler: izleme URL’sinde host/path/kimlik sızdırma denetimi, mevcut imzalı parametrelerin korunması, konum/nonce, browse yönlendirme ve abonelik bölümlerinin ayrımı. Gerçek hesapta yazma ve önerilerin YouTube uygulamasıyla eşleşmesi doğrulanmadı; kullanıcı adına canlı hesap testi yapılmadı. Tam özellik eşitliği (yerel listeler/yorum yanıtları/Shorts) hâlâ iddia edilmez.

## Sabit abonelik akışı, hesap düğmeleri ve kanal görselleri

- Abonelik video akışı artık her kanal isteği tamamlandığında yayımlanıp yeniden sıralanmıyor. Kanal URL listesi tekilleştirilip sıralanır; bütün sonuçlar toplandıktan sonra tek kez gösterilir. Aynı kanal kümesine tekrar girilmesi yeni istek başlatmaz.
- Video/Shorts ortak abone düğmesi artık çevrimiçi hesap varken hesap aboneliklerini kullanır ve hesap işlemini çağırır. Kanal sayfasındaki ana düğme de aynı durum/işleme bağlandı; ikinci yerel abonelik düğmesinin yarattığı çelişki kaldırıldı. Kanal kimliği belirsiz veya abonelik durumu doğrulanmamışsa yanlışlıkla yerel işlem yapılmaz.
- Eski videoRenderer ve yeni lockupViewModel yanıtlarında kanal adı, UC kimliği, avatar ve video kapağı birbirinden ayrılarak modele taşınır. Avatar için her karta ayrı kanal ağ isteği eklenmedi.
- Üç saniye gerçek oynatma sonrası başlayan izleme aktarımı artık duraklama, tamponlama veya oynatıcıdan çıkışla iptal olmaz. Hesap değişimi ve geçmişin duraklatılması yeni gönderimleri engeller.
- Player yanıtında kayıt adresi bulunmazsa sınırlı diğer istemci biçimleri denenir. İzleme isteklerinin istemci sürümü, User-Agent ve query parametreleri kayıt adresini veren player istemcisiyle eşleşir. Gönderim yinelenmez; doğrulama için yalnızca geçmiş okuması gecikmeli olarak en fazla üç kez tekrarlanır. Sadece HTTP yanıtı alınması kaydın doğrulandığı sayılmaz.
- Yeni testler modern avatar/kanal kimliği ayrımını, yabancı kanal URL’sini ve izleme istemcisi sürüm eşleşmesini kapsar. Sunucuda gerçek izleme kaydı ve cihaz UI davranışı kullanıcı adına denenmedi; bu sonuçlar doğrulanmadı.

## Hesap kütüphanesi ve liste oluşturma

- Beğenilenler (LL), Daha Sonra İzle (WL) ve hesabın oynatma listeleri Sen bölümüne bağlandı. Gizli liste içerikleri anonim extractor yerine kimliği doğrulanmış browse üzerinden açılır. Sayfalama ve yenileme var; yalnızca LL, WL ve açık listenin içerikleri bellekte tutulur.
- Hesap videoları playlistVideoRenderer/list konteynerlerinden ayrıştırılır; önerilen yan videolar liste üyesi sayılmaz. Silme için videoId yerine gerçek setVideoId kullanılır. Bu ayrım ve liste kimliği sınırı birim testine eklendi.
- Kaydet düğmeleri microG hesabı bağlıyken gerçek WL üyeliğini okuyup hesaba ekler/kaldırır. Yerel kayıtlar ve favoriler korunur ve kütüphanede ayrı başlık altında kalır. Beğeni değişimi yüklenmiş hesap beğenileriyle tutarlı tutulur.
- Yeni liste oluşturma alt paneline başlık ve Gizli/Liste dışı/Herkese açık seçimi eklendi. Varsayılan Gizli. Bağlı microG hesabında playlist/create kullanılır; yalnızca geçerli yeni PL kimliği dönünce başarı gösterilir. Video seçiliyse yeni listeye sunucu isteğinde eklenir. Aynı anda iki alt panel açılmaz; hata halinde başlık korunur.
- Cihaz listelerini yeniden adlandırma/silme yerel kalır; hesap listeleri için bu iki işlem eklenmedi.
- Kaynaklar: YouTube.js PlaylistManager.ts, endpoints/CreatePlaylistServiceEndpoint.ts, PlaylistVideo.ts. Yeni bağımlılık veya gömülü anahtar eklenmedi.
- Son derleme ve uygulama birim testleri başarılı: .scaffold/wetube-account-library-final.log. Gerçek hesapta LL/WL erişimi, gizli liste içeriği ve liste oluşturma cihazda doğrulanmadı; kullanıcı adına hesap/UI testi yapılmadı.

## Kütüphane beklemesi ve boş sonuç düzeltmesi

- Liste okumalarının genel hesap busy kuyruğunu beklemesi kaldırıldı. Sadece ilgili LL/WL/listeye yazma sürerken o listenin okuması engellenir. Oynatma listesi kataloğu ayrı iş ve yüklenme durumuyla ilk sayfayı gösterir; sonraki sayfalar Daha fazla ile gelir. Önceki tüm sayfaları/istemcileri topluca bekleme kaldırıldı.
- Cache yenilemede mevcut içerik korunur. LL/WL yenilenmesi açık özel listenin cache’ini artık düşürmez. Aynı anahtarlı devam eden okumalar birleştirilir; yazma işlemleri ilgili eski okumayı iptal eder ve başarılı eklemede içeriği geçersizleştirir.
- microG erişim anahtarı hesap adıyla bağlı, yalnızca bellekte en fazla 60 saniye tutulur; eşzamanlı yenilemeler Mutex ile tek isteği paylaşır. 401 ve çıkışta cache temizlenir. Hesap eşleşmesi ve süre sınırı birim testiyle kontrol edildi.
- Beğenilenlerin modern seçili sekme/rich-grid ve devam yanıtları okunur; kenar önerileri ana listeye karıştırılmaz. PlaylistPanelVideo ve playlistSetVideoId desteği eklendi.
- Oynatma listelerinde contentId olmayan lockup/compact biçimleri ve watchPlaylistEndpoint kimliği okunur. Browse kimliğindeki VL öneki normalize edilerek VLVL... istekleri önlenir. Opaque liste kimliği ASCII/sınır denetimi korunur; oluşturma yanıtında yeni PL kimliği ayrıca aranır.
- Yeni testler modern beğenilenler gövdesi, yan önerileri dışlama, eksik contentId ve VL normalizasyonu içerir. Cihaz/gerçek hesap yükleme süresi ölçülmedi; canlı hesap/UI testi yapılmadı. Bu nedenle hız üstünlüğü veya tüm hesapların erişimi doğrulanmış sayılmaz.

## Kütüphaneyi önden hazırlama ve gereksiz skeleton

- microG oturumu doğrulandığında veya mevcut oturum açıldığında WL, LL ve liste kataloğunun ilk sayfaları arka planda başlatılır; sekmeye ilk dokunuş beklenmez. Yüklenmiş içerikler ve devam eden aynı istekler yeniden başlatılmaz.
- Geçmiş yüklemesi global hesap busy durumundan ayrıldı. Yerel veya uzak video zaten varsa skeleton eklenmez. İlk uzak geçmiş sayfası, diğer geçmiş sayfaları beklenmeden görünür.
- Beğenilenler ve WL skeleton yalnızca gerçekten istek sürerken ve ekranda gösterecek yerel/uzak video yokken görünür. Varsayılan/yükleme başlatılmamış durum artık sahte skeleton üretmez. Boş geçmiş mesajı yükleme sırasında gösterilmez.
- Yenileme ve devam sayfası yüklenmesi ayrıldı; eldeki içerik yenilenirken altta tekrar yükleniyormuş gibi dönen gösterge çıkarılmaz. Daha fazla istenince yalnızca ilgili gösterge kullanılır.
- LibraryLoadingTest yerel veya uzak içerik varlığında ve istek yokken skeleton gösterilmediğini kontrol eder. Son derleme/test başarılı: .scaffold/wetube-library-preload-final.log. Telefon UI davranışı ve ağ süreleri doğrulanmadı. Bütün arşivin peşinen indirilmesi yerine ilk sayfalar hazırlanır, kalanı sayfalıdır.
