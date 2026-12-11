package dev.PLACEHOLDER.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal suspend fun pollLiveChat(initial: LiveChatCursor?, read: suspend (LiveChatCursor?) -> LiveChatPage,
    page: (LiveChatPage) -> Unit, failure: (Exception) -> Unit) {
    var cursor = initial
    var failures = 0
    while (true) {
        val wait = try {
            val result = read(cursor)
            cursor = result.cursor
            failures = 0
            page(result)
            if (cursor == null) return
            result.delayMs.coerceIn(2_000, 15_000)
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) {
            failure(error)
            if ((error as? AccountFailure)?.httpStatus in setOf(400, 401, 403)) return
            failures = (failures + 1).coerceAtMost(4)
            (8_000L * failures).coerceAtMost(30_000)
        }
        delay(wait)
    }
}
