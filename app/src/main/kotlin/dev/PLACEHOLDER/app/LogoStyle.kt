package dev.PLACEHOLDER.app

internal enum class LogoStyle(val path: String) {
    OPEN_SOURCE("M230,319A69,69 0,1 1,282 319L266,279.54A26.5,26.5 0,1 0,246 279.54Z");

    fun svg(color: Int): String {
        val hex = (color and 0xFFFFFF).toString(16).padStart(6, '0')
        return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512"><rect x="65" y="123" width="382" height="265" rx="65" fill="#$hex"/><path fill="#FFFFFF" d="$path"/></svg>"""
    }
}
