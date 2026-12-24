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
