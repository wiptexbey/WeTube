package dev.PLACEHOLDER.app.navigation

internal data class AccountRecoveryHelp(val title: String, val steps: List<String>)
internal fun accountRecoveryHelp(message: String, installed: Boolean): AccountRecoveryHelp? {
    val error = listOf("hata", "bulunamadı", "devre dışı", "görünmüyor", "yanıt", "tamamlamadı", "tamamlanamadı", "tamamlanmadı", "redd", "kabul etmedi", "veremedi", "ulaşılamadı", "etkin değil", "kurup", "yüklenemedi", "kurulamadı", "hazır değil", "tamamlayamadı")
        .any { message.contains(it, ignoreCase = true) }
    if (!error) return null
    if (!installed) return AccountRecoveryHelp("Hesap hizmeti bulunamadı", listOf(
        "Bağlantı seçeneklerinden resmi ReVanced microG sürümünü indir ve kur.",
        "microG içinde hesabını ekleyip WeTube’a dön; kurulumu yeniden kontrol et."))
    if (listOf("API", "uygulama kaydı", "uygulama kimliği").any { message.contains(it, true) })
        return AccountRecoveryHelp("Hesap erişimi reddedildi", listOf(
            "microG’nin güncel ve WeTube ile uyumlu sürümünü kontrol et.",
            "Bu hata uygulama kaydı veya hesap hizmeti desteğiyle ilgilidir; tekrar giriş yapmak tek başına çözmeyebilir."))
    if (message.contains("izin", true) && !message.contains("yanıt", true)) return AccountRecoveryHelp("Hesap izni tamamlanmadı", listOf(
        "Hesabı yeniden seç; açılan izin ekranını telefonda tamamla.",
        "microG bildirimlerini kontrol et; ek doğrulama istenmiş olabilir."))
    return AccountRecoveryHelp("microG bağlantısını kontrol et", listOf(
        "microG’yi açıp hesabının hazır olduğunu ve bekleyen doğrulama olmadığını kontrol et.",
        "Bağlantı seçeneklerinden bildirim iznini aç; Android pil ayarlarında arka planda çalışmasına izin ver.",
        "İnternet bağlantısını kontrol edip yeniden dene. Hizmet görünmüyorsa telefonu yeniden başlat."))
}
