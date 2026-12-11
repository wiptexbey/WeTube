package dev.PLACEHOLDER.app

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun <T> retryAccountRead(block: () -> T): T {
    try { return block() }
    catch (cancelled: CancellationException) { throw cancelled }
    catch (error: Exception) {
        val retry = error is IOException || (error is AccountFailure && !error.rejectedGmsToken && error.httpStatus in setOf(408, 429, 500, 502, 503, 504))
        if (!retry) throw error
        currentCoroutineContext().ensureActive()
        delay(if (error is AccountFailure && error.httpStatus == 429) 750 else 300)
        return block()
    }
}

internal fun feedLoadMessage(error: String, hasContent: Boolean): String = when {
    error.contains("izin", true) || error.contains("izni", true) || error.contains("oturum", true) || error.contains("yetki", true) ->
        "Hesap bağlantısını kontrol et. Gerekirse hesap menüsünden izni yenile."
    hasContent -> "Şu anda yenilenemedi. Kayıtlı içerik gösteriliyor."
    else -> "İçeriğe şu anda ulaşılamıyor. Bağlantını kontrol edip yeniden dene."
}

internal fun libraryContinuation(previous: String?, next: String?, more: Boolean, existing: Set<String>, received: Set<String>): String? =
    next?.takeUnless { more && (it == previous || received.none { id -> id !in existing }) }
