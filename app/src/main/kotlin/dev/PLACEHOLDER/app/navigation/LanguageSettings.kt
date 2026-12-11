package dev.PLACEHOLDER.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import dev.PLACEHOLDER.app.LanguagePreferences
import dev.PLACEHOLDER.app.common.UiText
import dev.PLACEHOLDER.app.R
import java.util.Locale

@Composable
internal fun LanguageSettings() {
    val context = LocalContext.current
    val selected = LanguagePreferences.selected(context)
    for (code in context.resources.getStringArray(R.array.app_language_codes)) {
        val label = if (code == "system") UiText.source("Cihaz dili") else Locale.forLanguageTag(code).getDisplayName(Locale.forLanguageTag(code)).replaceFirstChar { it.titlecase(Locale.forLanguageTag(code)) }
        WiSettingRow(headlineContent = { Text(dev.PLACEHOLDER.app.common.UiText.source(label)) },
            trailingContent = { if (selected == code || (selected != "system" && Locale.forLanguageTag(selected).language == code)) Text("✓") },
            modifier = Modifier.clickable { if (selected != code) LanguagePreferences.select(context, code) })
    }
}
