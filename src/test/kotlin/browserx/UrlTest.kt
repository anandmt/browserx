package browserx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlTest {
    private val g = "https://www.google.com/search?q=%s"

    @Test fun addressBar() {
        assertEquals("http://localhost:6140", toUrl("localhost:6140", g))
        assertEquals("http://127.0.0.1:3000/a", toUrl("127.0.0.1:3000/a", g))
        assertEquals("https://example.com", toUrl("example.com", g))
        assertEquals("https://x.dev/path?q=1", toUrl("https://x.dev/path?q=1", g))
        assertEquals("https://www.google.com/search?q=kotlin+flow", toUrl("kotlin flow", g))
        assertEquals("https://www.google.com/search?q=react", toUrl("react", g))
    }

    @Test fun runOutput() {
        assertEquals("http://localhost:6140/", findLocalUrl("  ➜  Local:   \u001B[36mhttp://localhost:\u001B[1m6140\u001B[22m/\u001B[39m"))
        assertEquals("http://localhost:8080", findLocalUrl("Server listening on http://0.0.0.0:8080."))
        assertEquals("http://127.0.0.1:5000", findLocalUrl("Running on http://127.0.0.1:5000"))
        assertEquals("http://localhost:6140/", findLocalUrl("Serving HTTP on :: port 6140 (http://[::]:6140/) ..."))
        assertNull(findLocalUrl("Compiled successfully https://example.com"))
    }

    @Test fun viewport() {
        assertEquals(Viewport(1280, 800), Viewport.parse("1280x800"))
        assertEquals(Viewport(1024, 768), Viewport.parse(" 1024 × 768 "))
        assertEquals("1366x768", Viewport.parse("1366,768").toString())
        assertNull(Viewport.parse("12x8"))
        assertNull(Viewport.parse("wide"))
        assertNull(Viewport.parse(""))
    }
}
