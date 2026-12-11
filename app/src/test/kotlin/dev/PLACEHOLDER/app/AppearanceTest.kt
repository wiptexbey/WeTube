package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.defaultTabs
import dev.PLACEHOLDER.app.navigation.Appearance
import dev.PLACEHOLDER.app.navigation.ButtonGroup
import dev.PLACEHOLDER.app.navigation.ThemePalette
import dev.PLACEHOLDER.app.navigation.themePalettes
import dev.PLACEHOLDER.app.navigation.storedPalette
import dev.PLACEHOLDER.app.navigation.normalizeTabOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceTest {
    @Test fun violetMigrationOnlyChangesThePreviousDefault() {
        val previous = ThemePalette(0xFFBA94F5.toInt(), 0xFF422963.toInt())
        assertEquals(Appearance().palette, dev.PLACEHOLDER.app.navigation.migrateVioletDefault(previous, false))
        assertEquals(previous, dev.PLACEHOLDER.app.navigation.migrateVioletDefault(previous, true))
        val custom = ThemePalette(0xFF112233.toInt(), null)
        assertEquals(custom, dev.PLACEHOLDER.app.navigation.migrateVioletDefault(custom, false))
    }

    @Test fun draggingSwapsBothSlotsAndKeepsAllButtons() {
        val order = listOf("like", "share", "download", "save")
        assertEquals(listOf("download", "share", "like", "save"), dev.PLACEHOLDER.app.navigation.swapButtonSlots(order, 0, 2))
        assertEquals(order, dev.PLACEHOLDER.app.navigation.swapButtonSlots(order, -1, 2))
        assertEquals(order, dev.PLACEHOLDER.app.navigation.swapButtonSlots(order, 0, 9))
        assertEquals(order, dev.PLACEHOLDER.app.navigation.swapButtonSlots(order, 1, 1))
    }

    @Test fun retiredScreensReturnToAvailableDestinations() {
        assertEquals("home", dev.PLACEHOLDER.app.navigation.primaryDestination("music"))
        assertEquals("shorts", dev.PLACEHOLDER.app.navigation.primaryDestination("shorts"))
        assertEquals("you", dev.PLACEHOLDER.app.navigation.primaryDestination("musicLists"))
        assertEquals("player", dev.PLACEHOLDER.app.navigation.primaryDestination("player"))
    }
    @Test fun buttonOrdersAreIndependentAndRestoreMissingButtons() {
        val tabs = listOf("you", "home", "music", "subscriptions")
        val appearance = Appearance().withButtons(ButtonGroup.TABS, tabs)
            .withButtons(ButtonGroup.SHORTS, listOf("save", "invalid", "save"))
        assertEquals(listOf("you", "home", "subscriptions"), appearance.tabOrder)
        assertEquals(listOf("save", "like", "comments", "share"), appearance.buttons(ButtonGroup.SHORTS))
        assertEquals(ButtonGroup.VIDEO.buttons.asList(), appearance.buttons(ButtonGroup.VIDEO))
    }
    @Test fun purpleReplacesLegacyDefaultAndKeepsExplicitChoices() {
        val graphite = themePalettes.first { it.first == "Grafit" }.second
        val custom = ThemePalette(0xFF834175.toInt(), 0xFF111040.toInt())
        assertEquals("Viyole", themePalettes.first().first)
        assertEquals(themePalettes.first().second, Appearance().palette)
        assertEquals(Appearance().palette, storedPalette(graphite.accent, graphite.surfaceTint, false))
        assertEquals(graphite, storedPalette(graphite.accent, graphite.surfaceTint, true))
        assertEquals(custom, storedPalette(custom.accent, custom.surfaceTint, false))
    }
    @Test fun presetsPreserveCustomColorsAndTabPreferences() {
        val custom = ThemePalette(0xFF834175.toInt(), 0xFF111040.toInt())
        val oldAppearance = Appearance(accent = custom.accent, surfaceTint = custom.surfaceTint)
        val preset = oldAppearance.withPalette(themePalettes[1].second).withPalette(themePalettes[2].second)

        assertEquals(themePalettes[2].second, preset.palette)
        assertEquals(custom, preset.customPalette)
        assertEquals(custom, preset.withPalette(custom).palette)
    }
    @Test fun removesRetiredTabsAndKeepsMenuOnTheRight() {
        assertEquals(
            defaultTabs,
            normalizeTabOrder(listOf("shorts", "obsolete", "shorts")),
        )
        assertEquals(defaultTabs, normalizeTabOrder(emptyList()))
    }
}
