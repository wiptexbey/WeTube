package dev.PLACEHOLDER.app.navigation

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import dev.PLACEHOLDER.app.designsystem.theme.DefaultAccentArgb
import dev.PLACEHOLDER.app.designsystem.theme.DefaultSurfaceArgb
import dev.PLACEHOLDER.app.designsystem.theme.ThemeMode

internal val defaultTabs = listOf("home", "subscriptions", "you")
internal enum class ButtonGroup(val label: String, vararg val buttons: String) {
    TOOLBAR("Üst menü", "notifications", "search", "account"),
    SEARCH("Arama", "search", "voice"),
    VIDEO("Video işlemleri", "like", "share", "download", "save", "more"),
    SHORTS("Shorts", "like", "comments", "share", "save"),
    PLAYBACK("Oynatma", "previous", "play", "next"),
    PLAYER_TOP("Oynatıcı üst menüsü", "back", "undo", "more"),
    TABS("Alt menü", *defaultTabs.toTypedArray()),
}
private const val GRAPHITE_ACCENT = 0xFFEF6B62.toInt()

internal data class ThemePalette(val accent: Int, val surfaceTint: Int?)

internal val themePalettes = listOf(
    "Viyole" to ThemePalette(DefaultAccentArgb, DefaultSurfaceArgb),
    "Grafit" to ThemePalette(GRAPHITE_ACCENT, null),
    "Okyanus" to ThemePalette(0xFF5CB8E6.toInt(), 0xFF33516F.toInt()),
    "Adaçayı" to ThemePalette(0xFF92C3A2.toInt(), 0xFF476151.toInt()),
    "Erik" to ThemePalette(0xFFC6A4E8.toInt(), 0xFF60466E.toInt()),
    "Pembe" to ThemePalette(0xFFF29BC3.toInt(), 0xFF6E3554.toInt()),
    "Turuncu" to ThemePalette(0xFFF4AA72.toInt(), 0xFF714528.toInt()),
    "Sarı" to ThemePalette(0xFFF4D877.toInt(), 0xFF665620.toInt()),
    "Mor" to ThemePalette(0xFFBA94F5.toInt(), 0xFF422963.toInt()),
    "Fuşya" to ThemePalette(0xFFEF89E8.toInt(), 0xFF692669.toInt()),
    "Kiraz" to ThemePalette(0xFFFF8E9D.toInt(), 0xFF701F3D.toInt()),
    "Kiremit" to ThemePalette(0xFFEFA68C.toInt(), 0xFF643728.toInt()),
    "Bakır" to ThemePalette(0xFFD6A378.toInt(), 0xFF63442E.toInt()),
    "Kum" to ThemePalette(0xFFDEC39B.toInt(), 0xFF685338.toInt()),
    "Limon" to ThemePalette(0xFFD7E784.toInt(), 0xFF49551F.toInt()),
    "Fıstık" to ThemePalette(0xFFB5D77F.toInt(), 0xFF3D5927.toInt()),
    "Zümrüt" to ThemePalette(0xFF71D6AB.toInt(), 0xFF205740.toInt()),
    "Turkuaz" to ThemePalette(0xFF73DDD9.toInt(), 0xFF26585A.toInt()),
    "Buz" to ThemePalette(0xFFB0DCFF.toInt(), 0xFF36556F.toInt()),
    "Kobalt" to ThemePalette(0xFF8DA9FF.toInt(), 0xFF283C7A.toInt()),
)

internal data class Appearance(
    val theme: ThemeMode = ThemeMode.DARK,
    val accent: Int = DefaultAccentArgb,
    val surfaceTint: Int? = DefaultSurfaceArgb,
    val tabOrder: List<String> = defaultTabs,
    val buttonOrders: Map<ButtonGroup, List<String>> = emptyMap(),
    val buttonHighlight: Int? = null,
    val logoTint: Int? = null,
    val launchTint: Int? = null,
    val launchAnimation: Boolean = true,
    val amoled: Boolean = false,
    val launchUsesTheme: Boolean = false,
    val logoStyle: dev.PLACEHOLDER.app.LogoStyle = dev.PLACEHOLDER.app.LogoStyle.OPEN_SOURCE,
    private val savedPalette: ThemePalette? = null,
) {
    val accentColor get() = Color(accent)
    val logoColor get() = Color(if (launchUsesTheme) accent else 0xFF8042F5.toInt())
    val launchBackground get() = if (launchUsesTheme) null else Color(0xFF111213)
    val backgroundTint get() = surfaceTint?.let(::Color)
    val palette get() = ThemePalette(accent, surfaceTint)
    val customPalette get() = palette.takeUnless { current -> themePalettes.any { it.second == current } }
        ?: savedPalette

    fun buttons(group: ButtonGroup): List<String> = if (group == ButtonGroup.TABS) tabOrder
    else buttonOrders[group] ?: group.buttons.asList()

    fun withButtons(group: ButtonGroup, order: List<String>): Appearance {
        val normalized = normalizeButtons(group, order)
        return if (group == ButtonGroup.TABS) copy(tabOrder = normalizeTabOrder(normalized))
        else copy(buttonOrders = buttonOrders + (group to normalized))
    }

    fun withPalette(palette: ThemePalette): Appearance =
        copy(accent = palette.accent, surfaceTint = palette.surfaceTint, savedPalette = customPalette)

    fun withCustomPalette(palette: ThemePalette): Appearance =
        copy(accent = palette.accent, surfaceTint = palette.surfaceTint, savedPalette = palette)

    fun write(prefs: SharedPreferences) {
        val editor = prefs.edit().putString("theme", theme.name).putInt("accent", accent)
            .putBoolean("purpleDefaultApplied", true).putBoolean("violetDefaultApplied", true)
            .putInt("surfaceTint", surfaceTint ?: 0).remove("style").remove("labels")
            .putString("tabs", normalizeTabOrder(tabOrder).joinToString(","))
            .putInt("buttonHighlight", buttonHighlight ?: 0)
            .putInt("logoTint", logoTint ?: 0).putInt("launchTint", launchTint ?: 0)
            .putBoolean("launchAnimation", launchAnimation)
            .putBoolean("amoled", amoled)
            .putBoolean("launchUsesTheme", launchUsesTheme)
            .putBoolean("fixedPurpleBranding", true)
            .putString("logoStyle", logoStyle.name)
        ButtonGroup.entries.filter { it != ButtonGroup.TABS }.forEach { group ->
            editor.putString("buttons.${group.name}", buttonOrders[group]?.joinToString(","))
        }
        val custom = customPalette
        if (custom == null) {
            editor.remove("customAccent").remove("customSurfaceTint")
        } else {
            editor.putInt("customAccent", custom.accent)
                .putInt("customSurfaceTint", custom.surfaceTint ?: 0)
        }
        editor.apply()
    }

    companion object {
        fun read(prefs: SharedPreferences): Appearance {
            val stored = storedPalette(
                prefs.getInt("accent", GRAPHITE_ACCENT),
                prefs.getInt("surfaceTint", 0).takeUnless { it == 0 },
                prefs.getBoolean("purpleDefaultApplied", false),
            )
            val colors = migrateVioletDefault(stored, prefs.getBoolean("violetDefaultApplied", false))
            return Appearance(
                theme = ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.DARK,
                buttonHighlight = prefs.getInt("buttonHighlight", 0).takeUnless { it == 0 },
                logoTint = prefs.getInt("logoTint", 0).takeUnless { it == 0 || !prefs.getBoolean("fixedPurpleBranding", false) },
                launchTint = prefs.getInt("launchTint", 0).takeUnless { it == 0 || !prefs.getBoolean("fixedPurpleBranding", false) },
                launchAnimation = prefs.getBoolean("launchAnimation", true),
                amoled = prefs.getBoolean("amoled", false),
                launchUsesTheme = prefs.getBoolean("launchUsesTheme", false),
                logoStyle = dev.PLACEHOLDER.app.LogoStyle.entries.firstOrNull { it.name == prefs.getString("logoStyle", null) }
                    ?: dev.PLACEHOLDER.app.LogoStyle.OPEN_SOURCE,
                accent = colors.accent,
                surfaceTint = colors.surfaceTint,
                tabOrder = normalizeTabOrder(prefs.getString("tabs", null)?.split(',').orEmpty()),
                buttonOrders = ButtonGroup.entries.mapNotNull { group ->
                    if (group == ButtonGroup.TABS) null else prefs.getString("buttons.${group.name}", null)
                        ?.let { group to normalizeButtons(group, it.split(',')) }
                }.toMap(),
                savedPalette = if (prefs.contains("customAccent")) ThemePalette(
                    prefs.getInt("customAccent", DefaultAccentArgb),
                    prefs.getInt("customSurfaceTint", 0).takeIf { it != 0 },
                ) else null,
            )
        }
    }
}

internal fun storedPalette(accent: Int, tint: Int?, migrated: Boolean): ThemePalette =
    if (!migrated && accent == GRAPHITE_ACCENT && tint == null) themePalettes.first().second
    else ThemePalette(accent, tint)

internal fun normalizeTabOrder(items: List<String>): List<String> =
    (items.filter { it in defaultTabs } + defaultTabs).distinct()

internal fun normalizeButtons(group: ButtonGroup, items: List<String>): List<String> =
    (items.filter { it in group.buttons } + group.buttons).distinct()

internal fun primaryDestination(route: String): String = when (route) {
    "music" -> "home"
    "musicLists" -> "you"
    else -> route
}

internal fun migrateVioletDefault(palette: ThemePalette, migrated: Boolean): ThemePalette =
    if (!migrated && palette == ThemePalette(0xFFBA94F5.toInt(), 0xFF422963.toInt()))
        ThemePalette(DefaultAccentArgb, DefaultSurfaceArgb) else palette
