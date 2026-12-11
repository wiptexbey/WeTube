package dev.PLACEHOLDER.app.extractor
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale
import kotlinx.serialization.json.*
class SourceRequestLocaleTest {
 @Test fun correctsRequestRegionWithoutChangingVideoOrClient() {
  val input="""{"context":{"client":{"clientName":"VISIONOS","hl":"en","gl":""}},"videoId":"public-id"}""".toByteArray()
  val output=Json.parseToJsonElement(localizedSourceBody("https://youtubei.googleapis.com/youtubei/v1/player",input,Locale.forLanguageTag("tr-TR"))!!.toString(Charsets.UTF_8)).jsonObject
  val client=output["context"]!!.jsonObject["client"]!!.jsonObject
  assertEquals("TR",client["gl"]!!.jsonPrimitive.content)
  assertEquals("tr",client["hl"]!!.jsonPrimitive.content)
  assertEquals("VISIONOS",client["clientName"]!!.jsonPrimitive.content)
  assertEquals("public-id",output["videoId"]!!.jsonPrimitive.content)
 }
 @Test fun doesNotTouchOtherHosts() {
  val input="{}".toByteArray()
  assertSame(input,localizedSourceBody("https://example.test/youtubei/v1/player",input,Locale.US))
 }
}
