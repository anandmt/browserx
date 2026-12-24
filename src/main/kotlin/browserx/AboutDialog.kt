package browserx

import com.intellij.ide.BrowserUtil
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.util.IconLoader
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import javax.swing.*
import javax.swing.event.HyperlinkEvent

const val REPO_URL = "https://github.com/anandmt/browserx"

class AboutDialog(project: Project?) : DialogWrapper(project) {
    init {
        title = "About BrowserX"
        setOKButtonText("Close")
        init()
    }

    override fun createActions() = arrayOf(okAction)

    override fun createCenterPanel(): JComponent {
        val version = PluginManagerCore.getPlugin(PluginId.getId("com.github.anandmt.browserx"))?.version ?: "dev"
        val muted = UIUtil.getContextHelpForeground().let { "#%02x%02x%02x".format(it.red, it.green, it.blue) }
        val logo = JBLabel(IconLoader.getIcon("/META-INF/pluginIcon.svg", AboutDialog::class.java))
        val text = JEditorPane("text/html", """
            <html><body style='font-family:${UIUtil.getLabelFont().family}'>
            <div style='font-size:20pt'><b>BrowserX</b></div>
            <div style='color:$muted'>Version $version</div>
            <br>
            <div>A browser that lives where you code.<br>
            Preview, reload and inspect your web app without leaving the IDE.</div>
            <br>
            <div style='color:$muted'>Crafted by</div>
            <div style='font-size:13pt'><b>Anand Tiwari</b></div>
            <br>
            <div><a href='$REPO_URL'>GitHub</a> &nbsp;·&nbsp; <a href='$REPO_URL/issues'>Report an issue</a>
            &nbsp;·&nbsp; MIT License</div>
            <br>
            <div style='color:$muted'>Free and open source. Made with ☕ for everyone who has ever Alt-Tabbed to a browser.</div>
            </body></html>""".trimIndent()).apply {
            isEditable = false
            isOpaque = false
            putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true)
            addHyperlinkListener { if (it.eventType == HyperlinkEvent.EventType.ACTIVATED) BrowserUtil.browse(it.url) }
        }
        return JPanel(java.awt.BorderLayout(JBUI.scale(20), 0)).apply {
            border = JBUI.Borders.empty(12, 8)
            add(logo.apply { verticalAlignment = SwingConstants.TOP }, java.awt.BorderLayout.WEST)
            add(text, java.awt.BorderLayout.CENTER)
            preferredSize = JBUI.size(460, 300)
        }
    }
}
