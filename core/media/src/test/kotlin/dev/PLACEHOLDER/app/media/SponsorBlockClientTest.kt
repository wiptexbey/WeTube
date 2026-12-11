package dev.PLACEHOLDER.app.media

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class SponsorBlockClientTest {
    @Test fun retriesTemporaryFailureAndCachesAbsenceOfSegments() = runBlocking<Unit> {
        var requests = 0
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(if (++requests == 1) 503 else 404).message("Test response")
                .body("".toResponseBody()).build()
        }.build()
        val client = SponsorBlockClient(http)
        repeat(3) { assertEquals(emptyList<SponsorSegment>(), client.segments("abcdefghijk", false)) }
        assertEquals(2, requests)
    }
}
