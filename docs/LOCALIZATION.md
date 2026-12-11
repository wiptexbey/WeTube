# Interface languages

English defaults are in `core/ui/src/main/res/values/strings.xml`. Turkish is in
`core/ui/src/main/res/values-tr/strings.xml`. Both catalogs have the same stable keys.
The UI calls `UiText.text(key, arguments...)`; Android selects the translation.
`UiText.source` adapts existing owned status/error messages at their display boundary.
Do not apply it to video titles, channel names, user playlists or comments.
Domain error matching continues using its original values.

The first launch follows the device language with no prompt. Settings → App language
allows System, Türkçe or English. Unsupported languages fall back to English.
Android 13+ also exposes the supported languages in system per-app language settings.
Earlier versions keep the selection locally and recreate the screen after a change.

To add another language:
1. Copy the base catalog to `values-<language>/strings.xml` and translate its values.
2. Preserve all `%1$s`, `%2$s` and other formatting arguments.
3. Add the language code to `app/src/main/res/values/languages.xml` and to
   `app/src/main/res/xml/locales_config.xml`.
No screen needs to change. Language names are generated from their native locale.

For a new UI phrase, add one shared key to both catalogs and use `UiText.text`.
The Turkish source adapter table is only needed for legacy domain messages, not
for newly written UI labels. Language choice also affects extractor requests;
search page caches are separated by language.
