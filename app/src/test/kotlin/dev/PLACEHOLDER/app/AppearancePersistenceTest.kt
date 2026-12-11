package dev.PLACEHOLDER.app

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import dev.PLACEHOLDER.app.navigation.*
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class AppearancePersistenceTest {
    @Test fun previousBrandingChangesResetToOriginalPurpleWithoutLosingOtherSettings() {
        val prefs = memoryPreferences()
        prefs.edit().putInt("logoTint", 0xFFCC0000.toInt()).putInt("launchTint", 0xFF00FF00.toInt())
            .putBoolean("amoled", true).apply()
        val recovered = Appearance.read(prefs)
        assertEquals(Color(0xFF8042F5), recovered.logoColor)
        assertNull(recovered.launchTint)
        assertTrue(recovered.amoled)
        recovered.copy(logoTint = 0xFF2244CC.toInt()).write(prefs)
        assertEquals(Color(0xFF8042F5), Appearance.read(prefs).logoColor)
    }
    @Test fun launchThemeRequiresExplicitOptInAndPersists() {
        val prefs = memoryPreferences()
        val normal = Appearance(accent = 0xFFCC2222.toInt())
        assertEquals(Color(0xFF8042F5), normal.logoColor)
        assertEquals(Color(0xFF111213), normal.launchBackground)
        val themed = normal.copy(launchUsesTheme = true, amoled = true)
        themed.write(prefs)
        val restored = Appearance.read(prefs)
        assertTrue(restored.launchUsesTheme)
        assertTrue(restored.amoled)
        assertEquals(Color(0xFFCC2222), restored.logoColor)
        assertNull(restored.launchBackground)
        assertEquals(Color(0xFF8042F5), restored.copy(launchUsesTheme = false).logoColor)
    }
    @Test fun saveEditSaveKeepsOrdersAndCustomHighlightIndependent() {
        val prefs = memoryPreferences()
        val first = Appearance(buttonHighlight = 0xFF176AAB.toInt()).withButtons(ButtonGroup.TOOLBAR, listOf("account", "search", "notifications"))
        first.write(prefs)
        val restored = Appearance.read(prefs)
        assertEquals(first.buttons(ButtonGroup.TOOLBAR), restored.buttons(ButtonGroup.TOOLBAR))
        assertEquals(first.buttonHighlight, restored.buttonHighlight)
        val second = restored.withButtons(ButtonGroup.TOOLBAR, listOf("search", "notifications", "account"))
            .withButtons(ButtonGroup.VIDEO, listOf("save", "download", "like", "more", "share"))
        second.write(prefs)
        val again = Appearance.read(prefs)
        assertEquals(second.buttons(ButtonGroup.TOOLBAR), again.buttons(ButtonGroup.TOOLBAR))
        assertEquals(second.buttons(ButtonGroup.VIDEO), again.buttons(ButtonGroup.VIDEO))
        assertEquals(first.buttonHighlight, again.buttonHighlight)
        again.copy(buttonHighlight = null).write(prefs)
        assertNull(Appearance.read(prefs).buttonHighlight)
    }
    @Test fun customHighlightsAlwaysChooseReadableBlackOrWhiteText() {
        assertEquals(Color.Black, highlightForeground(Color.White))
        assertEquals(Color.White, highlightForeground(Color.Black))
        assertEquals(Color.Black, highlightForeground(Color.Yellow))
        assertEquals(Color.White, readableHighlightIcon(Color.Black, Color.Black, Color.White))
        assertEquals(Color.Blue, readableHighlightIcon(Color.Blue, Color.White, Color.Black))
    }

    private fun memoryPreferences(): SharedPreferences {
        val values = mutableMapOf<String, Any?>()
        val editor = Proxy.newProxyInstance(SharedPreferences.Editor::class.java.classLoader, arrayOf(SharedPreferences.Editor::class.java)) { proxy, method, args ->
            when {
                method.name.startsWith("put") -> { values[args!![0] as String] = args[1]; proxy }
                method.name == "remove" -> { values.remove(args!![0]); proxy }
                method.name == "clear" -> { values.clear(); proxy }
                method.name == "commit" -> true
                else -> null
            }
        } as SharedPreferences.Editor
        return Proxy.newProxyInstance(SharedPreferences::class.java.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
            when (method.name) {
                "edit" -> editor
                "contains" -> values.containsKey(args!![0])
                "getAll" -> values.toMap()
                else -> if (method.name.startsWith("get")) values[args!![0]] ?: args[1] else null
            }
        } as SharedPreferences
    }
}

