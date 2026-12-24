package browserx

import java.net.URLEncoder

private val LOCAL_URL = Regex("""https?://(?:localhost|127\.0\.0\.1|0\.0\.0\.0|\[::1?]):\d+[^\s'"<>)\]]*""")
private val ANSI = Regex("""\u001B\[[;\d]*[A-Za-z]""")
private val HOSTLIKE = Regex("""^(localhost|\d{1,3}(\.\d{1,3}){3}|\[[\da-fA-F:]+]|[\w-]+(\.[\w-]+)+)(:\d+)?([/?#].*)?$""")

/** Address bar input -> URL. Search terms go to [searchUrl] (with `%s` placeholder). */
fun toUrl(input: String, searchUrl: String): String {
    val s = input.trim()
    if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(s) || s.startsWith("about:") || s.startsWith("file:")) return s
    if (!s.contains(' ') && HOSTLIKE.matches(s)) {
        val local = s.startsWith("localhost") || s.startsWith("127.") || s.startsWith("0.0.0.0") || s.startsWith("[")
        return (if (local) "http://" else "https://") + s
    }
    return searchUrl.replace("%s", URLEncoder.encode(s, Charsets.UTF_8))
}

/** First local dev-server URL in a process output line; 0.0.0.0 / [::] rewritten to localhost. */
fun findLocalUrl(line: String): String? =
    LOCAL_URL.find(ANSI.replace(line, ""))?.value?.trimEnd('.', ',')?.replace("0.0.0.0", "localhost")?.replace("[::]", "localhost")

data class Viewport(val w: Int, val h: Int) {
    override fun toString() = "${w}x$h"
    companion object {
        /** "1280x800", "1280 × 800", "1280,800" -> Viewport; null if junk or out of 100..8000. */
        fun parse(s: String?): Viewport? {
            val m = Regex("""^\s*(\d{3,4})\s*[x×X*, ]\s*(\d{3,4})\s*$""").find(s ?: return null) ?: return null
            val (w, h) = m.destructured.toList().map { it.toInt() }
            return if (w in 100..8000 && h in 100..8000) Viewport(w, h) else null
        }
    }
}

val PRESETS = listOf(
    "Small display 1024 × 768" to Viewport(1024, 768),
    "Laptop 1280 × 800" to Viewport(1280, 800),
    "HD 1366 × 768" to Viewport(1366, 768),
    "Full HD 1920 × 1080" to Viewport(1920, 1080),
    "Tablet 768 × 1024" to Viewport(768, 1024),
    "Phone 390 × 844" to Viewport(390, 844),
)
