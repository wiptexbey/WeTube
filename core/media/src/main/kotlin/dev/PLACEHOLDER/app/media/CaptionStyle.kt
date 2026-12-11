package dev.PLACEHOLDER.app.media

val captionFontFamilies = linkedMapOf(
    "sans" to "sans-serif", "light" to "sans-serif-light", "medium" to "sans-serif-medium",
    "condensed" to "sans-serif-condensed", "thin" to "sans-serif-thin", "black" to "sans-serif-black",
    "serif" to "serif", "mono" to "monospace", "cursive" to "cursive", "casual" to "casual",
)

data class CaptionStyle(
    val font: String = "sans",
    val size: Int = 18,
    val textColor: Long = 0xFFFFFFFF,
    val backgroundColor: Long = 0xFF000000,
    val backgroundOpacity: Float = 0.6f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val edge: String = "outline",
    val textOpacity: Float = 1f,
) {
    fun validated() = copy(
        font = font.takeIf { it in captionFontFamilies } ?: "sans",
        size = size.coerceIn(12, 32),
        textColor = textColor and 0xFFFFFFFFL or 0xFF000000L,
        backgroundColor = backgroundColor and 0xFFFFFFFFL or 0xFF000000L,
        backgroundOpacity = if (backgroundOpacity.isFinite()) backgroundOpacity.coerceIn(0f, 1f) else 0.6f,
        edge = edge.takeIf { it in listOf("none", "outline", "shadow") } ?: "outline",
        textOpacity = if (textOpacity.isFinite()) textOpacity.coerceIn(.25f, 1f) else 1f,
    )
}
