package dev.PLACEHOLDER.app

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import dev.PLACEHOLDER.app.common.UiText
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

internal object LanguagePreferences {
    fun selected(context: Context): String = context.getSharedPreferences("app-language", Context.MODE_PRIVATE)
        .getString("code", null) ?: if (Build.VERSION.SDK_INT >= 33) {
        context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags().ifEmpty { "system" }
    } else context.getSharedPreferences("app-language", Context.MODE_PRIVATE).getString("code", "system") ?: "system"

    fun wrap(context: Context): Context {
        val tag = selected(context)
        UiText.preferredLanguage = tag.takeUnless { it == "system" }
        val locale = if (tag == "system") android.content.res.Resources.getSystem().configuration.locales[0] else Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration).apply { setLocales(LocaleList(locale)) }
        return context.createConfigurationContext(config)
    }

    fun install(context: Context) {
        val resources = wrap(context).resources
        val ids = ConcurrentHashMap<String, Int>()
        UiText.resolver = { key, args ->
            val id = ids.getOrPut(key) { resources.getIdentifier(key, "string", context.packageName) }
            if (id == 0) key else if (args.isEmpty()) resources.getString(id) else resources.getString(id, *args)
        }
    }

    fun select(context: Context, code: String) {
        if (code !in setOf("system", "tr", "en", "de", "es")) return
        context.getSharedPreferences("app-language", Context.MODE_PRIVATE).edit().putString("code", code).apply()
        var owner = context
        while (owner is android.content.ContextWrapper && owner !is MainActivity) owner = owner.baseContext
        (owner as? MainActivity)?.applyLanguageChoice()
    }
}
