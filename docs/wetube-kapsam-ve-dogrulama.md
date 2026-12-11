# WeTube kapsam ve doğrulama raporu

Bu inceleme YouTube’un Android izleyici deneyimini esas alır. YouTube’daki
özellikler ülkeye, hesaba, cihazına ve yayına göre değişebilir. Tasarımda
görsel hiyerarşi, tutarlı kontroller ve işlevi belli kısa animasyonlar kullanıldı.
[YouTube Android gezinme kılavuzu](https://support.google.com/youtube/answer/2398242?co=GENIE.Platform%3DAndroid)
· [Apple tasarım ilkeleri](https://developer.apple.com/design/human-interface-guidelines/design-principles/)
· [Apple hareket kılavuzu](https://developer.apple.com/design/human-interface-guidelines/motion)

## Bu değişiklikte

- Küçük pencere soldayken sola, sağdayken sağa yapılan dışa hareketle gizlenir.
  İçeri yapılan hareket konumlandırma olarak kalır. Gizleme kısa bir kenara
  çıkış animasyonuyla yapılır. Normal oynatıcı açılırken arka ekranı açığa
  çıkaran tüm sayfa saydamlık animasyonu kaldırıldı. Yön testleri geçti.

- Küçük oynatıcı geçişindeki kapak görseli kaldırıldı. Büyütme, pencerenin
  bulunduğu noktayı korur ve yalnızca ekran sınırları için konumu kısıtlar.
  Baskın yatay hareket videoyu duraklatıp aynı kenara gizler, dikey köşe
  hareketine dönüşmez. Yatay/dikey ayrımı test edildi. Cihazdaki görsel
  geçiş **doğrulanmadı**.

- Sağ alta küçülme, video yüzeyinin ölçüsünü her kare değiştirmek yerine
  çizim katmanında ölçek ve konumla yapılır. Büyütme pencereyi ortalar.
  Küçük pencerede kısa yukarı/aşağı sürükleme ilgili köşeye yönlendirir.
  Kenara gizlenen video duraklar. Aynı kenardaki ok tıklanarak veya içeri
  sürüklenerek geri açılır. Önceden oynuyorsa oynatmaya devam eder.
  Yönlendirme testleri geçti. FPS, kenara gizleme ve cihaz dokunuşları
  **doğrulanmadı**.

- Normal oynatıcı aşağı çekildiğinde video yüzeyi sağ alt küçük pencere
  boyutuna ve konumuna ilerler, ayrıntılar saydamlaşır. Küçük pencerede
  ikinci giriş animasyonu oynatılmaz. Küçük boyut dört köşeye oturur,
  büyütülen pencere ekran sınırları içinde serbest konumlanır. Büyük boyut
  ekranın kullanılabilir genişliğine göre hesaplanır. Kontrol simgeleri
  küçültülürken 44 dp dokunma alanı korunur. Yerleşim testleri geçti.
  Gerçek küçülme ve sürükleme hareketi cihazda **doğrulanmadı**.

- Küçük oynatıcı alt çubuk yerine taşınabilir video penceresidir. Sol üstte
  oynat/duraklat, sağ üstte kapat bulunur. Sürükleyerek konumlandırılabilir,
  çift dokunma ve iki parmakla boyutu değiştirilebilir. Kenara bırakıldığında
  yumuşakça oturur. Ekran dışına çekilince ok düğmesinden geri çağrılabilir.
  Yerleşim testi geçti. Dokunmatik davranış cihazda **doğrulanmadı**.

- Oynatıcı önceki ekranın üzerinde gösterilir. Aşağı sürüklemede alttaki
  ekran ve küçük oynatıcı görünür. Alttaki küçük oynatıcı bu sırada ikinci
  video yüzeyi bağlamaz. Sen ekranındaki beğeniler diğer kütüphane sekmeleri
  gibi gösterilir. Kanal adı sola hizalıdır. Ses/parlaklık hareketi,
  oynatma dokunmasının tükettiği ilk basışı da kabul eder.
  Gerçek dokunma davranışı cihazda **doğrulanmadı**.

- Video ekranında yerel Abone ol düğmesi bulunur. Kanal ekranındaki yerel
  takip de Abone ol olarak adlandırılır. Tam ekranı aşağı çekerek kapatma
  yalnızca alt bölgeden başlatılır. Üst kenar bildirim paneli için bırakılır.
- Tam ekranda orta bölgenin sol yarısında dikey kaydırma sesi, sağ yarısında
  parlaklığı değiştirir. Oynatma ayarlarından kapatılabilir. Parlaklık yalnızca
  uygulama penceresinde değişir ve tam ekrandan çıkınca önceki değere döner.
  Hareket bölgeleri ve seviye sınırları bilgisayar testinde doğrulandı.
  Ses, parlaklık ve bildirim paneli hareketi cihazda **doğrulanmadı**.

- İki parmakla yakınlaştırma 1–4 kat arasında sürekli çalışır. Video
  oranı korunur ve yakınlaştırma sırasında ölçek gösterilir. Ekrana doldurma
  görüntüyü esnetmek yerine kırpar. Canlı yayında sarma desteklenmiyorsa
  zaman çubuğu gizlenir. Kaydırılabilir canlı yayında küçük tutamaçlı ince
  çubuk ve canlı konuma dönüş bulunur. Gerçek cihazdaki davranış **doğrulanmadı**.

- Aşağı sürüklemede tüm oynatıcı sayfası birlikte hareket eder. Aynı hareket
  yükleme ekranında da çalışır. Küçük oynatıcı yukarı sürüklenerek açılır.
  Ayrı açılış yazısı animasyonu kaldırıldı. Cihazdaki hareketler **doğrulanmadı**.

- Oynatıcı aşağı sürüklenirken yüzey parmağı takip eder. Mesafe veya aşağı
  hız yeterliyse kapanır, aksi halde geri döner. Küçük oynatıcı yatay
  sürüklemede hareket eder ve kapanma iptal edilirse geri döner.
  Hareket eşiği testi geçti. Gerçek dokunmatik akıcılığı **doğrulanmadı**.
- Alt menüde dört özel vektör simge ve bunların seçili sürümleri kullanılır.
  Shorts’un seçili simgesi yenilendi. Renk geçişleri kısa animasyonla yapılır.

- Hesap ekranında GmsCore gerektirmeyen cihaz profili oluşturulabilir.
  İsim ve kare kırpılmış fotoğraf uygulamanın özel depolamasında saklanır.
  Kırpma ekranı sürükleme ve iki parmakla yakınlaştırma sunar. Geçmiş ve
  listeler mevcut cihaz kütüphanesinde kalır. Bu profil cihaz içindir,
  YouTube hesap işlemleri ayrı yetkilendirme gerektirir.
- Yerel profil etkinse beğenme Favoriler listesine yazar. Yorum gönderimi
  kapalıdır ve profil oluşturulurken açıklanır. Çevrimiçi hesap seçenekleri
  ayrıca açılır. Profil fotoğrafı ve isim kütüphane yedeğine eklenir.
  İçe aktarma yerel favorileri birleştirir ve profil bilgilerini geri yükler.
- Ana sayfa kategorileri genişletildi. Sağ üst yenileme düğmesi kaldırıldı,
  aşağı çekerek yenileme kullanılabilir.
- Kart önizlemesinde uzun basma titreşimi kapalıdır. Hazır oynatma planı
  varsa önizleme onu yeniden kullanır.

- Açık, koyu ve sistem ekran modları mevcut. Vurgu ve arka plan tonu
  yuvarlak renk seçicisinden ayarlanabiliyor. Önizleme gerçek
  alt menü bileşenini kullanıyor. Vurgu renginin arka planla yeterli kontrastı
  yoksa uygulama rengi okunabilir olacak şekilde ayarlıyor.
- Koyu mor varsayılandır. 20 hazır palet isimsiz renk düğmeleriyle seçilir.
  Hazır paletler arasında geçiş yaparken son özel palet saklanır ve kendi renk
  düğmesinden geri yüklenir. Renk paleti tercihi ekran modu ve alt menü
  ayarlarından bağımsızdır. Seçimler dar ekranda alt satıra geçer.
- Alt menüde üst çizgi kaldırıldı. Düğme sırası, yedi düğme görünümünden
  seçilen stil ve etiket tercihi cihazda saklanıyor. Stil seçimi alt menü
  önizlemesine anında yansır. Etiketler kapatılsa da düğmelerin
  ekran okuyucu adları bulunuyor.
- Düğme düzenleyicisi, sekmeler, üst menü, arama, video işlemleri, Shorts,
  oynatıcı kontrolleri, oynatıcı üst menüsü ve küçük oynatıcı için ayrı
  sıralar tutar. Örnek ekrandaki değişiklikler Kaydet ile uygulanır.
  Kayıtlı sıra normalleştirme testi geçti. Dokunarak sürükleme cihazda **doğrulanmadı**.
- Ayar ve hesap satırları, görünüm seçimleri, üst çubuk ve video işlemleri
  tutarlı düğme yüzeyleri kullanıyor. Hesap ekranı izin ile kanal doğrulama
  adımlarını gösteriyor ve izin beklerken vazgeçilebiliyor. GmsCore yanıtı
  süre sınırını aşarsa yeniden deneme mesajı gösteriliyor. Canlı hesap izni
  cihazda **doğrulanmadı**.
- Bağlı telefondaki Android hesap oturumunda GmsCore hizmetine bağlantı
  görüldü, ancak izin sonucu veya hata dönmedi. WeTube artık sağlayıcının
  döndürdüğü izin ekranını ön planda açıp dönüşte sonucu yeniden ister.
  Yeni akışta gerçek hesap bağlantısı henüz **doğrulanmadı**.
- Ana ekran doğrudan açılır. İçerik gelene kadar
  iskelet kullanılıyor. İlk kartlar gösterilirken iskelet ve kart artık
  üst üste çizilmiyor. Ana sayfada aşağı çekerek yenileme ve sona
  yaklaşınca sayfa yükleme var.
- Açılıştaki otomatik akış isteği üst yenileme göstergesini tetiklemez.
  Video kanal avatarı kaynaktan gelir ve açıklama kapalı açılır. Oynatıcı
  yüklenirken orta oynatma düğmeleri gizlenir. GmsCore anahtarı kanal
  doğrulamasında reddedilirse bir kez yenilenir. Bu davranışlar cihazda
  **doğrulanmadı**.
- Kaynaktan içerik isterken cihaz dili kullanılır. Birden fazla ses dili
  varsa cihazla eşleşen parça, eşleşme yoksa kaynakta işaretlenen özgün
  parça önceliklidir. Elle seçilen dil önceliğini korur. Başlık ve açıklama
  çevirilerinin bulunması kaynağa bağlıdır.
- Video yüzeyini aşağı kaydırmak normal oynatıcıyı mini oynatıcıya indirir.
  Tam ekrandayken tam ekrandan çıkar. Video hazırlanırken de geri dönüş
  hareketi çalışır. Mini oynatıcı aktif videoyu aynı oynatıcıdan alır ve
  yatay kaydırmayla kapatılabilir. Videoya basılı tutmak geçici olarak
  2× oynatır, parmak kalkınca önceki hız geri gelir.
  [YouTube mini oynatıcı davranışı](https://support.google.com/youtube/answer/9162927?co=GENIE.Platform%3DAndroid)
- GmsCore seçeneği Android hesap seçicisinden ayrı kurulan sağlayıcıdaki
  hesabı seçtirir. WeTube seçilen hesapla izin sonucunun eşleştiğini
  kontrol eder ve kanal profili doğrulanınca hesabı bağlar. İzin geçersiz
  olduğunda hesap ekranında yeniden izin istenebilir. Uygulama içindeki
  WebView abonelik giriş yolu kaldırıldı. Uygulama sahibinin Cloud hesabında
  oturum açılmadı. GmsCore sürüm kaynaklarında istek uygulama kimliğiyle
  işleniyor. Sağlayıcının WeTube’a erişim vereceği **doğrulanmadı**.
  Bağlı hesabın tekrar izin istemesi ve GmsCore’un eksik olması durumunda
  hesap ekranı GmsCore indirme bağlantısını gösterir.
  [ReVanced GmsCore](https://github.com/ReVanced/GmsCore)
  · [Android AccountManager](https://developer.android.com/reference/android/accounts/AccountManager)
- Paralel indirmede sonraki parça hata verirse en baştaki kesintisiz,
  doğrulanmış parçalar saklanıyor. Sonraki aktarım bu noktadan devam ediyor.
  Parça doğrulaması ve güvenli son dosya kaydı kullanılıyor. Ağ ve depolama
  hızında gerçek cihaz karşılaştırması **doğrulanmadı**.
- Sistem bağlantı kaybı nedeniyle indirmeyi durdurduğunda iş sıraya dönüyor.
  Kullanıcı bildirimden veya uygulamadan duraklattığında seçim saklanıyor.
  Boyutu ve kaynak doğrulayıcısı bilinen tek bağlantılı aktarım kesilirse
  son yazılan baytlar diske kaydediliyor. Tamamlanmış kayıt ve açıkça
  duraklatılmış kayıt eski bir iş tarafından değiştirilemiyor.
  [WorkManager durdurma ve yeniden deneme](https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/manage-work)
- Tamamlanmış MP4 veya MP3 dosyası yayımlanmadan önce kalite, dosya adı ve
  boyutu geçici olarak kaydedilir. Uygulama son taşıma öncesinde veya taşıma
  ile kütüphane kaydı arasında kapanırsa sonraki çalışma hazır dosyayı
  yeniden indirmeden kullanabilir. Kurtarılan MP4’te altyazı eksikse
  indirme kartındaki **Altyazıları indir** seçeneği kullanılabilir.
- WeTube açılırken bekleyen indirme kayıtları Android’in çalışma kuyruğuyla
  karşılaştırılır. Çalışma kaydı yoksa görev tekrar sıraya alınır. Mevcut
  geçici dosyalar korunur. İptal edilmiş işler duraklatılmış, sonlanmış ama
  kütüphaneye işlenememiş işler yeniden denenebilir olarak gösterilir.
  [WorkManager iş durumları](https://developer.android.com/reference/androidx/work/WorkInfo.State)
- Videonun açıklamasından mevcut altyazılara dayanan transkript açılabiliyor.
  Satıra dokunmak oynatmayı o konuma taşır. Takip açıkken liste mevcut satırı
  gösterir. Çevrimdışı videolarda indirilen altyazılar kullanılır.
  [YouTube transkript davranışı](https://support.google.com/youtube/answer/15930243)
- Arama kutusundaki mikrofon, yalnızca kullanıcı dokunduğunda cihazın ses
  tanıma uygulamasını açar. Dönen metin normal arama alanına iletilir.
  [Android ses tanıma arayüzü](https://developer.android.com/reference/android/speech/RecognizerIntent)
- Normal oynatıcı kaydırma sırasında üstte kalır. Açıklama ve öneriler
  aşağıdaki listede kayar. Öneri kartları ihtiyaç oldukça oluşturulur.
  Yatay ve bölünmüş pencerelerde video yüksekliği sınırlandırılır.
  [Compose liste davranışı](https://developer.android.com/develop/ui/compose/lists)
- Bağlı hesabı olan kullanıcı video yorumlarında yanıt yazabilir. Gönderme
  için aynı hesap izni kullanılır. Canlı hesaba gönderim **doğrulanmadı**.
  [Yorum yanıtı API'si](https://developers.google.com/youtube/data/reference/rest/v3/comments/insert)
- Shorts, varsayılan sesle kaynak uygunsa görüntü ve sesi birlikte taşıyan
  tek bir 360p veya 480p akışla başlar. Ayrı ses dili seçilirse o ses
  korunur. Oynatma ve önbellek aynı akışı seçer. Sıradaki kısa videonun
  başlangıç baytları mevcut video ilk kareyi gösterdikten ve ara belleğe
  alma sona erdikten sonra hazırlanır. Geri kaydırmada son üç oynatma
  planı 90 saniyeye kadar yeniden kullanılabilir. Medya önbelleği 8 MiB
  ile sınırlıdır. Gerçek başlangıç süresi **doğrulanmadı**.
- Yerel DASH kaynağından elle kalite seçildiğinde yalnızca seçilen video
  çözünürlüğü ve ses hazırlanır. Otomatik seçime dönüldüğünde uyarlanabilir
  çözünürlükler geri yüklenir. Elle seçilen yerel DASH akışı sırf ilk kare
  geciktiği için yeniden başlatılmaz. Oynatıcı ayarları seçilen ve oynatılan
  çözünürlük farklıysa ikisini de gösterir. Dikey videoda kalite sınırı
  kısa kenara uygulanır.
  Görüntü seçilen çözünürlükten farklıysa aynı seçeneğe tekrar dokunmak
  uygun kaynak varsa mevcut konumu koruyarak kaliteyi yeniden dener.
  Elle yeniden denemede tek seferlik doğrudan kaynak seçimi, daha sonra
  Otomatik seçildiğinde uyarlanabilir akışa dönülmesini engellemez.
  [Media3 parça seçimi](https://developer.android.com/media/media3/exoplayer/track-selection)
- Oynatıcının ilerleme çubuğu, kaynak bölüm bilgisi sağladığında bölüm
  başlangıçlarını ve sürükleme sırasında hedef bölümün adını gösterir.
  Bölüm adına dokunarak listeden doğrudan başlangıca gidilebilir. Sürükleme
  bırakılana kadar yeni oynatma konumu istenmez. Konum okuması görünür
  kontrollerin ilerleme alanıyla sınırlıdır.
  [YouTube bölüm ve sarma davranışı](https://support.google.com/youtube/answer/12825599?co=GENIE.Platform%3DAndroid)
- Kaynak kare dizisi sağladığında ilerleme çubuğu sürüklenirken hedef
  zamana yakın kare gösterilir. Önizleme yalnızca gerekli görsel sayfasını
  getirir. Aynı sayfadaki kareler tekrar istek göndermeden gösterilir ve
  önizlemeler diske kaydedilmez. Canlı ve çevrimdışı kaynaklar bu görseli
  kullanmaz. [NewPipeExtractor kare dizisi](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.26.5/extractor/src/main/java/org/schabi/newpipe/extractor/stream/Frameset.java)
- Desteklenen videolarda zaman etiketine dokunmak veya ilerleme çubuğundan
  yukarı kaydırmak hassas sarma şeridini açar. Kareler yatay kaydırılır.
  **Bu noktadan oynat** seçilen kareye gider. **Vazgeç** işlemi konumu
  değiştirmez. Şerit aynı anda en çok üç görsel sayfası ister.
  [YouTube hassas sarma davranışı](https://support.google.com/youtube/answer/12825599?co=GENIE.Platform%3DAndroid)
- Canlı yayın açıldığında oynatıcı, kaynağın önerdiği canlı konumdan başlar.
  Geri sarılabilen yayında bu noktadan en az 5 saniye geriye gidildiğinde
  fark ve **Canlıya dön** düğmesi görünür. Oynatma konumu yayın penceresinin
  dışına düşerse oynatıcı bir kez canlı noktadan yeniden başlamayı dener.
  [Media3 canlı yayın ve sarma](https://developer.android.com/media/media3/exoplayer/live-streaming)
- **Oynatma istatistikleri** görüntü boyutu, kare hızı, kodekler, mevcut
  kod çözücünün kare sayaçları, tahmini bant genişliği, tampon süresi ve
  kaynağı hazırlamaya başladıktan sonraki ilk kare süresini gösterir.
  Bilgiler yalnızca panel açıkken saniyede bir okunur.
  [Media3 kare sayaçları](https://developer.android.com/reference/androidx/media3/exoplayer/DecoderCounters)
- Otomatik oynatma açıksa mevcut kuyruk bittiğinde uygun ilk ilgili video
  sıraya eklenir. Gizlenen video veya kanallar, kuyruktaki videolar, Shorts
  ve canlı yayınlar otomatik seçimde atlanır. Bu geçiş çevrimiçi normal
  videolarda ve tekrar kapalıyken çalışır.
- Oynatıcıdaki **Bu andan paylaş** seçeneği mevcut saniyeyi paylaşım
  bağlantısına ekler. WeTube’a paylaşım menüsünden gönderilen veya aramaya
  yapıştırılan zamanlı bağlantılar o konumdan açılır. Bağlantı doğrulanır,
  izleme parametreleri atılır ve canlı yayın konumu kaynağa bırakılır.
  [YouTube zamanlı paylaşım açıklaması](https://support.google.com/youtube/blog/425735532/updating-how-you-share-video-moments)
- Video aramasında süre seçimi ilk sonuçlarda hiç eşleşme bulamazsa
  en fazla iki ek sayfa otomatik yüklenir. Sonraki sayfalar elle istenebilir.
  En yeni sıralaması eklenme tarihi bilinen videoları önce gösterir.
  Süre ve sıralama yüklenmiş sonuçlara uygulanır. Kullanılan çıkarıcı
  sonuç türü filtrelerini destekler.
  [NewPipeExtractor arama filtreleri](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.26.5/extractor/src/main/java/org/schabi/newpipe/extractor/services/youtube/linkHandler/YoutubeSearchQueryHandlerFactory.java)
- **Ayarlar → Geçmiş** bölümünde izleme ve arama kaydı bağımsız olarak
  duraklatılabilir. İzleme seçeneği yeni geçmiş ve devam konumu yazımlarını,
  arama seçeneği yeni sorgu kayıtlarını durdurur. Mevcut geçmiş duraklatma
  sırasında erişilebilir. Arama geçmişi onayla silinebilir. Oynatma kuyruğu
  ve dosyadan yapılan açık içe aktarımlar ayrı işlemlerdir.
- Ana sayfa ve video önerilerinde üç nokta menüsünden tek bir video veya
  bir kanal gizlenebilir. İşlem geri alınabilir, tercihler cihazda saklanır
  ve Ayarlar’dan sıfırlanabilir. Kanal filtresi kaynakta kanal adresi
  bulunan videolarda çalışır. [YouTube öneri kontrolleri](https://support.google.com/youtube/answer/6342839)

## Android uygulaması özellik kapsamı

Ana sayfa, arama veya zamanlı bağlantıdan açılan bir videonun tamamlanmış
MP4 dosyası mevcutsa oynatıcı önce bu dosyayı seçer. Hata sonrası yeniden
deneme çevrimiçi kaynağa geçebilir. Bu giriş yollarından çevrimdışı
oynatma cihazda **doğrulanmadı**.

Normal ve tam ekran oynatıcıda iki parmağı açmak görüntüyü ekrana yayar,
parmakları yaklaştırmak videoyu yeniden ekrana sığdırır. Hareketin tek
parmak hareketleriyle birlikte davranışı cihazda **doğrulanmadı**.

Son kontrolde üç sorun giderildi. Canlı yayında elle kalite seçimi varsa
canlı manifest korunur. GmsCore yeniden bağlama sırasında kanal profili
doğrulanana kadar mevcut erişim durumu korunur. Geçici DNS hatası indirme
yeniden deneme sınırına dahil edilir. GmsCore’un gerçek izin vermesi,
cihazdaki video geçişi ve Android’in indirmeyi yeniden başlatması henüz
**doğrulanmadı**.

| Alan | Bu sürümdeki karşılık | Bekleyen veya sınırlı kısım |
| --- | --- | --- |
| Ana Sayfa | Kategori seçimi, yerel izlemeye göre öneriler, son akış kopyası, kaldığın yerden, yenileme, sayfalama, yerel öneri geri bildirimi ve geri alma | YouTube hesabının kişisel öneri akışı, özel akış düzenleyicisi ve öneri tercihlerinin hesap senkronizasyonu |
| Arama | Öneriler, son sorgular, video/kanal/liste filtreleri, sayfalama, yüklenen videolarda süre ve tarih sıralaması, cihaz destekliyorsa sesli arama | Süre, tarih ve sıralama seçeneklerinin tüm sunucu sonuçlarına uygulanması |
| Videolar | Kanal ve liste bilgileri, açıklama, bölüm işaretleri, altyazı tabanlı transkript, ilgili videolar ve yerel öneri geri bildirimi, zamanlı bağlantıyla paylaşım ve kaydetme | Video notları, ürün kartları ve deneysel araçlar |
| Oynatıcı | Sabit video yüzeyi ve kaydırılabilir ayrıntılar, tam ekran, mini oynatıcı, resim içinde resim, yatay kaydırmayla mini oynatıcıyı kapatma, aşağı kaydırmayla küçültme, çift dokunmayla sarma, bölüm işaretli zaman çubuğu ve bölüm listesi, kaynak sağlarsa sarma karesi ve hassas sarma şeridi, basılı tutarak 2×, sığdır/yakınlaştır ve oynatma istatistikleri | TV’ye gönderme |
| Kalite ve ses | Otomatik kalite, kaynak uygunsa elle 1080p, seçilen ve gerçek çözünürlük göstergesi, hız, ses dili ve altyazı seçimi | 1080p ve HDR desteği kaynak ve cihazla sınırlı |
| Dinleme | Arka plan sesi, sistem medya kontrolleri, kuyruk, önceki/sonraki, tekrar, karıştırma, kuyruk bittiğinde ilgili videoyla otomatik devam, uyku zamanlayıcısı | Donanım ve Android sürümü kombinasyonları cihazda doğrulanmadı |
| Shorts | Dikey kaydırma, tek aktif oynatma, sıradaki video için sınırlı başlangıç önbelleği, geri kaydırmada oynatma planını yeniden kullanma, temel izleyici işlemleri | Shorts kamera, düzenleme, efekt, remix ve YouTube’un kişisel Shorts sıralaması |
| Kanallar ve abonelikler | Kanal sekmeleri, yerel takip, yerel akış ve kanal güncelleme bildirimleri, hesaba bağlı abonelik işlemleri için kaynak kod | Hesaba bağlı işlemlerin cihazda çalışması doğrulanmadı, üyelik ve topluluk gönderileri eksik |
| Yorumlar ve beğeni | Yorum ve yanıt okuma, bağlı hesapla yorum, yanıt ve beğeni gönderme için kaynak kod | Bağlı hesabın canlı doğrulaması ve moderasyon |
| Sen ve kütüphane | Geçmiş, izleme ve arama kaydını ayrı ayrı duraklatma, arama geçmişini temizleme, kaldığın konum, yerel kaydedilenler, favoriler, özel listeler, düzenleme, yedek ve dosyadan aktarım | Satın almalar, geçmiş ve izleme konumunun hesabınla canlı senkronizasyonu, hesaplar arası içeriğin tamamı |
| Hesap | Ayrı GmsCore ile Android hesap seçimi, izin yenileme, yapılandırılabilen tarayıcı OAuth yolu ve dosyadan aktarım | Canlı giriş, dosyasız abonelik okuma, token yenileme ve yazma izinleri gerçek hesapta doğrulanmadı |
| Çevrimdışı | MP4 kalite seçimi, MP3, kuyruk, bildirimden duraklatma, bağlantı geri gelince doğrulanmış baytlardan devam, çevrimdışı altyazı | Erişilemeyen veya korumalı medya, YouTube Premium çevrimdışı lisansları |
| Canlı ve oluşturma | Erişilebilir canlı akışları izleme, kaynak destekliyorsa geriye sarma ve canlıya dönme, kanalda canlı sekmesi | Canlı sohbet, yayın açma, video yükleme/düzenleme, oluşturucu araçları ve analiz |
| Diğer yüzeyler | Bildirim ekranı, yerel SponsorBlock, tema ve alt menü ayarları | Yayıncı üyelikleri, mağaza, ebeveyn denetimleri, aile/kısıtlı hesaplar, deneysel ve bölgesel araçlar |

## Doğrulama

Yorumlar video işlem satırının altındaki ayrı yüzeye döndü. Sen ekranında
Beğenilen videolar kısayolu bulunur. Yerel beğeni durumu veritabanından
izlenir ve video ile Shorts düğmelerinde animasyonla gösterilir.
Arama ve oynatma isteklerinde kaynak nesnesine cihaz dili ayrıca uygulanır.

Debug APK derlemesi başarılı oldu ve APK'nın imzası doğrulandı. Yerel test
raporlarında 114 test geçti. Gerçek ağ testleri Türkçe arama, akış, yorum, kanal,
liste ve medya verisi erişimini içeriyor. Tek bilgisayar ölçümünde ilk
Shorts sayfası 10,3 saniyeden 1,2 saniyeye indi. Telefonda ağ ve tema
değişiklikleri **doğrulanmadı**.
Arama ekranının Hilt bağlaması eksik kalan debug APK açılışta çöküyordu.
Arama modülünün kod üretimi önbelleksiz yeniden çalıştırıldı ve bağlama
uygulama bileşeninde doğrulandı. Güncellenen APK M2101K7BG telefona
kuruldu ve soğuk açılıştan sonra uygulamanın önde kaldığı doğrulandı.
SponsorBlock testinde geçici sunucu hatasından sonra aynı video yeniden
sorgulanır ve bölüm bulunmadığına dair yanıt önbelleğe alınır.
SponsorBlock bölüm aralıklarını yalnızca liste değiştiğinde sıralayıp birleştirir.
Listenin güncellenmesi ve aynı bölümün yeniden atlanmaması test edildi.
Varsayılan atlama kategorisi sponsordur. Ayarlardan giriş ve kapanış
bölümleri de etkinleştirilebilir. Gerçek serviste yeni seçenek **doğrulanmadı**.
Sunucu başta dosya boyutunu bildirmediğinde tamamlanan aktarımın bir sonraki
denemede ağ isteği yapılmadan kullanıldığı test edildi.
Son eklenen testler, elle kalite seçiminde canlı manifestin korunduğunu
ve geçici DNS hatasının sertifika reddinden ayrıldığını doğruluyor.
İndirme testleri, ikinci paralel parça reddedildiğinde veya tek bağlantı
kesildiğinde kaydedilen baytlar yeniden indirilmeden dosyanın tamamlandığını
kontrol ediyor. SQLite üzerinde eski iş kimliğinin, duraklatılmış ve
tamamlanmış kayıtların güncellenmesini engelleyen sorgular denendi. Tema testleri
açık ve koyu uç renklerin kontrastını, uygulama testi alt menü sırasını kontrol ediyor.
Yanıt kapanırken bağlantı koptuğunda tamamen alınan medya parçasının
bir sonraki denemede yeni istek yapılmadan kullanıldığı da test edildi.
İndirme kurtarma testleri dosyaya son adı verilmeden ve verildikten sonra
dosyanın bulunmasını, kalite uyumsuzluğunu ve eksik dosyaların reddini
kontrol ediyor. İşlem sırasında Android uygulamasını kapatarak kurtarma
cihazda **doğrulanmadı**.
Kuyruk kurtarma testi eksik, iptal edilen, sonlanan ve bekleyen işlerin
ayrımını kontrol ediyor. SQLite denemesinde kuyrukta yeni iş kimliği
atanırken indirme ilerlemesinin korunduğu doğrulandı. Android çalışma
kuyruğunun yeniden açılış davranışı cihazda **doğrulanmadı**.
Palet testi hazır renkler arasında geçişin özel paleti ve alt menü tercihlerini
koruduğunu kontrol ediyor. Önizlemenin dar ekranda görünümü cihazda **doğrulanmadı**.
Transkript testleri zaman sırasını, yinelenen kısa satırları ve ileri/geri
sarmada etkin satırın bulunmasını kontrol ediyor.
Oynatıcı yerleşimi testleri dikey ve kısa yatay pencere boyutlarını, yorum
yanıtı testi ise gönderim için kabul edilen yorum kimliklerini kontrol ediyor.
Shorts testleri akış seçiminde ses dili tercihini ve geri kaydırma için
saklanan planların kapasite ve süre sınırlarını kontrol ediyor.
Öneri testleri tek video gizleme, geri alma, kanal adresi varyantları ve
aynı isimli farklı kanalların korunmasını kontrol ediyor.
Hesap testleri seçilen sağlayıcı hesabıyla izin sonucunun eşleşmesini,
izin yenileme durumunda hesap işlemlerinin beklemesini ve API hata
mesajlarının güvenli karşılıklarını kontrol ediyor.
Kalite testleri yatay ve dikey 1080p manifestlerinde yalnızca seçilen video
akışının yer aldığını ve seçilen kaliteyle gerçek çözünürlük farklıysa
ikisinin gösterildiğini kontrol ediyor.
Zaman çubuğu testleri bölüm işaretlerinin sırasını, geçersiz başlangıçların
elenmesini ve bölüm sınırında hedef başlığın değişmesini kontrol ediyor.
Sarma karesi testleri dikdörtgen görsel ızgarasında doğru karenin
seçilmesini ve eksik sayfalarla geçersiz adreslerin atlanmasını kontrol ediyor.
Hassas sarma testi şeridin sürenin veya mevcut sayfaların ötesine uzamadığını
kontrol ediyor.
Canlı yayın testi 5 saniyelik gösterim eşiğini ve kaynak konumu eksikse
gecikmenin gösterilmemesini kontrol ediyor.
Oynatma istatistikleri testi bilinmeyen değerlerin gizlendiğini ve sıfır
düşen kare değerinin gösterildiğini kontrol ediyor. Sayaçların gerçek
cihazda güncellenmesi **doğrulanmadı**.
Otomatik oynatma testi gizlenen ve daha önce kuyruğa eklenen öğelerin
yanı sıra Shorts ve canlı yayınların aday seçiminden çıkarıldığını
kontrol ediyor. Video sonundan gerçek akışa geçiş cihazda **doğrulanmadı**.
Bağlantı testleri kısa bağlantılarda süre birimlerini, zamanlı bağlantının
izleme parametrelerinden arındırılmasını, sıfır saniyeyi, çelişen değerleri
ve sayı taşmasını kontrol ediyor. Android paylaşım menüsünden zamanlı
bağlantıyla gerçek oynatma cihazda **doğrulanmadı**.
Arama testleri süre eşiklerini, tarihi bilinmeyen videoların sırasını ve
kaynağın aynı sayfalama anahtarını tekrar vermesi halinde durmayı kontrol
ediyor. Filtre sonrası otomatik sayfa yüklemesi cihazda **doğrulanmadı**.
Geçmiş testi duraklatma tercihinin ayarlar yeniden yüklendiğinde korunduğunu,
arama ve izlemenin birbirinden bağımsız kaydedilebildiğini kontrol ediyor.
Geçmiş ekranlarının cihazdaki davranışı **doğrulanmadı**.

Video kartları ve normal oynatma kuyruğu yalnızca tamamlanmış MP4
indirmelerini kullanır. MP3 dosyaları İndirilenler ekranından açılabilir.
Bu iki giriş yolunun cihazdaki davranışı **doğrulanmadı**.
Oynatma hatası sonrası yeniden deneme, aynı videonun son oynatma
konumunu kullanır. İlk açılış hatasında bağlantıdaki başlangıç zamanı korunur.
Gerçek oynatma kesintisi sonrası konuma dönme cihazda **doğrulanmadı**.

Dokunma hareketleri, video yüzeyleri,
hesap izinleri, altyazı kaynağından gerçek transkript yükleme, sistem ses
tanıma ekranı, yorum yanıtı gönderimi, kaydırma akıcılığı, ölçülmüş hız ve
pil tüketimi gerçek cihazda **doğrulanmadı**. Öneri menülerinin animasyonu,
geri alma bildirimi ve tercihin yeniden başlatma sonrası yüklenmesi de
cihazda **doğrulanmadı**. Android’in ağ geri geldiğinde indirmeyi yeniden
başlatması ve bildirimden duraklatma cihazda **doğrulanmadı**. Gerçek
1080p açılış süresi, oynatırken kalite geçişi ve bölüm çubuğunun dokunmatik
davranışı cihazda **doğrulanmadı**. Sarma karesinin kaynaktan yüklenmesi ve
ekrandaki konumu cihazda **doğrulanmadı**. Hassas sarma hareketi ve şeridin
gerçek oynatma davranışı da cihazda **doğrulanmadı**. Canlıya dönme ve kayan
yayın penceresinden otomatik kurtarma gerçek yayında **doğrulanmadı**.

### Küçük oynatıcı geçişi — 19 Kasım
- Tam ekran sayfası ve küçük pencere aynı taşınabilir video yüzeyini kullanır; geçişte yüzeyin kaldırılıp yeniden bağlanması önlenir.
- Küçük pencereye dokununca video bulunduğu konum ve boyuttan 280 ms içinde açılır; ayrıntılar geçişle birlikte görünür.
- Pencere konumundan açılma koordinatları için birim testi eklendi.
- Gerçek cihazda görüntü sürekliliği ve animasyon akıcılığı doğrulanmadı; kullanıcı testi gerekir.

### Keşfet açılışı — 19 Kasım
- Önceki oturumun keşfet önizlemesi açılışta gösterilmez; yeni sonuçlar tamamlanana kadar mevcut skeleton görünür.
- Ön plana her dönüşte otomatik yenileme kaldırıldı; mevcut ekran ve akış korunur. Yeni ekran oturumunda ilk yükleme ve elle yenileme korunur.
- Bağlantı tamamen başarısız olursa kayıtlı akış geri dönüş olarak korunur.
- Telefon üzerinde açılış/geri dönüş davranışı doğrulanmadı.

### Küçültmede video yüzeyini koruma — 19 Kasım
- Önceki taşınabilir görünüm düzeltmesi Android TextureView ayrılırken alttaki SurfaceTexture kaybını engellemiyordu.
- Video çıkışı artık SurfaceTexture ve Surface sahipliğini kendisi yönetir; görünüm yeniden bağlandığında aynı çıkış kullanılır, küçültmede oynatıcı çıkışı temizlenmez.
- Gerçek kapatmada çıkış temizlenir; ayrılmış doku serbest bırakılır, bağlı doku Android tarafından bırakılır.
- Yaşam döngüsü için çalışma zamanı kontrolü eklendi. Gerçek cihazda küçültme sırasında kesintisiz görüntü doğrulanmadı; kullanıcı testi gerekir.
