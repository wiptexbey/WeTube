package dev.PLACEHOLDER.app.data.library

import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionCsvTest {
    @Test
    fun readsUnicodeQuotedTitlesAndDeduplicates() {
        val csv = "\uFEFFKanal Kimliği,Kanal URL'si,Kanal Başlığı\r\n" +
            "$firstId,https://example.org,\"İsim, \"\"kanal\"\"\"\r\n" +
            "$firstId,,Yinelenen\r\n" +
            "$secondId,,\"İki\nsatır\""

        assertEquals(
            mapOf(firstId to "İsim, \"kanal\"", secondId to "İki\nsatır"),
            parseSubscriptionCsv(csv),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFilesWithoutChannelIds() {
        parseSubscriptionCsv("a,b,c\r\ninvalid,url,name")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnterminatedFields() {
        parseSubscriptionCsv("id,url,name\n$firstId,,\"unfinished")
    }

    private companion object {
        val firstId = "UC" + "a".repeat(22)
        val secondId = "UC" + "b".repeat(22)
    }
}
