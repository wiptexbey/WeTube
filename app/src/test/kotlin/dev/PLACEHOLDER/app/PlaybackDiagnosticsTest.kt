package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.media.PlaybackDiagnostics
import dev.PLACEHOLDER.app.navigation.diagnosticRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackDiagnosticsTest {
    @Test fun omitsUnknownValuesButReportsZeroDroppedFrames() {
        val snapshot = PlaybackDiagnostics(0, 0, null, null, "mp4a", 30, 0, null, 1_500, null)
        val rows = diagnosticRows(snapshot).toMap()

        assertEquals("0", rows["Atlanan kareler"])
        assertEquals("mp4a", rows["Ses kodeği"])
        assertFalse(rows.containsKey("Görüntü"))
        assertFalse(rows.containsKey("Tahmini bant genişliği"))
        assertFalse(rows.containsKey("İlk kareye kadar"))
    }
}
