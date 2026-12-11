# WeTube veri kullanımı

WeTube'un geliştirici tarafından işletilen bir arka uç sunucusu veya reklam
SDK'sı yoktur. Video, arama, kapak, kanal, yorum ve hesap istekleri ilgili içerik
hizmetlerine gönderilir. Bu hizmetler bağlantının IP adresini ve istenen
kaynakları görebilir. SponsorBlock açıkken video kimliğinin hash öneki
SponsorBlock hizmetine gönderilir.

Yerel profil, fotoğraf, geçmiş, listeler, tercihler ve çevrimdışı dosyalar cihazda
tutulur. Otomatik Android yedeklemesi kapalıdır. Kullanıcının seçtiği dışa aktarım
ve paylaşım dosyaları kullanıcının seçtiği hedefe gider. Gizli modda izleme ve
arama kayıtları uygulama geçmişine eklenmez; bu mod ağ hizmetlerinden anonimlik
sağlamaz.

Çevrim içi hesap isteğe bağlıdır. Hesap seçimi ve izin alma ayrı GmsCore sağlayıcısı
üzerinden yürür. Bağlı hesapla desteklenen beğeni, liste, abonelik ve izleme
işlemleri ilgili hizmete iletilir. Oturum verileri uygulamanın özel depolamasında
tutulur. Çıkış işlemi WeTube'daki oturumu kaldırır; harici sağlayıcının hesabını
cihazdan silmek ayrı bir işlemdir.

Silme veya temizleme seçenekleri ilgili uygulama ekranlarında bulunur. Uygulamayı
kaldırmak uygulamanın özel verilerini siler; kullanıcı tarafından dışa aktarılan
veya paylaşılan dosyalar ayrıca yönetilir. Hata bildirirken oturum dosyalarını,
çerezleri, anahtarları, hesap parolasını ve doğrulama kodlarını paylaşmayın.
