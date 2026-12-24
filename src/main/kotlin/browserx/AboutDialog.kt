package browserx

import com.intellij.ide.BrowserUtil
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.util.IconLoader
import com.intellij.ui.components.ActionLink
import com.intellij.util.IconUtil
import com.intellij.util.ui.JBUI
import java.awt.*
import java.awt.geom.RoundRectangle2D
import javax.swing.*

const val REPO_URL = "https://github.com/anandmt/browserx"

private val INK = Color(0x111317)
private val PAPER = Color(0xF4F1EA)
private val SIGNAL = Color(0xFF5A1F)
private val DIM = Color(0x8A8D93)

/** "Viewfinder" about card: ink stage, crop marks, signed off by the author. */
class AboutDialog(project: Project?) : DialogWrapper(project) {
    init {
        title = "About BrowserX"
        setOKButtonText("Close")
        init()
    }

    override fun createActions() = arrayOf(okAction)

    override fun createCenterPanel(): JComponent {
        val version = PluginManagerCore.getPlugin(PluginId.getId("com.github.anandmt.browserx"))?.version ?: "dev"
        val links = JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(16), 0)).apply {
            isOpaque = false
            add(ActionLink("GitHub") { BrowserUtil.browse(REPO_URL) })
            add(ActionLink("Report an issue") { BrowserUtil.browse("$REPO_URL/issues") })
            add(ActionLink("Changelog") { BrowserUtil.browse("$REPO_URL/commits/main") })
        }
        return JPanel(BorderLayout()).apply {
            add(Card(version), BorderLayout.CENTER)
            add(links.apply { border = JBUI.Borders.empty(10, 4, 0, 0) }, BorderLayout.SOUTH)
        }
    }

    private class Card(private val version: String) : JComponent() {
        private val logo = IconLoader.getIcon("/icons/logo.svg", AboutDialog::class.java)
        init { preferredSize = JBUI.size(480, 340) }

        override fun paintComponent(g0: Graphics) {
            val g = g0.create() as Graphics2D
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            val s = JBUI.scale(1).toFloat()
            val w = width; val h = height

            g.color = INK
            g.fill(RoundRectangle2D.Float(0f, 0f, w.toFloat(), h.toFloat(), 18 * s, 18 * s))

            // dot grid, same texture as the screen-size stage
            g.color = Color(255, 255, 255, 18)
            val step = (12 * s).toInt()
            for (x in step until w step step) for (y in step until h step step) g.fillRect(x, y, 1, 1)

            // viewfinder crop marks
            val m = (18 * s).toInt(); val c = (16 * s).toInt()
            g.color = Color(PAPER.red, PAPER.green, PAPER.blue, 70)
            g.stroke = BasicStroke(1.5f * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            g.drawPolyline(intArrayOf(m, m, m + c), intArrayOf(m + c, m, m), 3)
            g.drawPolyline(intArrayOf(w - m - c, w - m, w - m), intArrayOf(m, m, m + c), 3)
            g.drawPolyline(intArrayOf(w - m, w - m, w - m - c), intArrayOf(h - m - c, h - m, h - m), 3)
            g.drawPolyline(intArrayOf(m + c, m, m), intArrayOf(h - m, h - m, h - m - c), 3)

            // corner readout
            g.font = Font(Font.MONOSPACED, Font.PLAIN, (10 * s).toInt())
            g.color = DIM
            val readout = "v$version  ·  MIT"
            g.drawString(readout, w - m - g.fontMetrics.stringWidth(readout), m + c + (14 * s).toInt())

            val x0 = (40 * s).toInt()
            val big = IconUtil.scale(logo, this, 1.5f)
            big.paintIcon(this, g, x0, (40 * s).toInt())

            // wordmark: Browser + signal X
            var y = (40 * s).toInt() + big.iconHeight + (48 * s).toInt()
            g.font = Font(Font.SANS_SERIF, Font.BOLD, (38 * s).toInt())
            g.color = PAPER
            g.drawString("Browser", x0, y)
            g.color = SIGNAL
            g.drawString("X", x0 + g.fontMetrics.stringWidth("Browser"), y)

            y += (26 * s).toInt()
            g.font = Font(Font.SANS_SERIF, Font.PLAIN, (13 * s).toInt())
            g.color = Color(0xB8BBC2)
            g.drawString("A browser that lives where you code.", x0, y)

            // signature, anchored to the bottom crop marks
            y = h - m - (22 * s).toInt()
            g.color = SIGNAL
            g.fillRect(x0, y - (5 * s).toInt(), (22 * s).toInt(), (2 * s).toInt())
            g.font = Font(Font.SERIF, Font.ITALIC, (22 * s).toInt())
            g.color = PAPER
            g.drawString("Anand Tiwari", x0 + (32 * s).toInt(), y)
            g.font = Font(Font.MONOSPACED, Font.PLAIN, (10 * s).toInt())
            g.color = DIM
            g.drawString("DESIGNED & BUILT BY", x0 + (32 * s).toInt(), y - (26 * s).toInt())
            g.dispose()
        }
    }
}
