package browserx

import com.intellij.execution.filters.TextConsoleBuilderFactory
import com.intellij.execution.ui.ConsoleView
import com.intellij.execution.ui.ConsoleViewContentType
import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.*
import com.intellij.openapi.application.invokeLater
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.ui.JBSplitter
import com.intellij.ui.SearchTextField
import com.intellij.ui.components.JBTextField
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.util.Alarm
import org.cef.CefSettings
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.*
import java.awt.BorderLayout
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.*

/** One browser tab: toolbar, page, find bar, console. */
class BrowserTab(private val project: Project, private val owner: BrowserPanel, url: String) : JPanel(BorderLayout()), Disposable {
    val browser = JBCefBrowser.createBuilder().setUrl(url).build()
    var pinned = false
    var title = url; private set
    val url: String get() = browser.cefBrowser.url ?: address.text
    /** Retry loads until this time (ms) while a dev server boots. */
    var retryUntil = 0L

    private val address = JBTextField(url)
    private val console: ConsoleView = TextConsoleBuilderFactory.getInstance().createBuilder(project).console
    private val split = JBSplitter(true, 0.75f)
    private val findField = SearchTextField(false)
    private val findBar = JPanel(BorderLayout())
    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)

    init {
        Disposer.register(this, browser)
        Disposer.register(this, console)
        val cef = browser.jbCefClient.cefClient

        cef.addDisplayHandler(object : CefDisplayHandlerAdapter() {
            override fun onAddressChange(b: CefBrowser, f: CefFrame?, u: String) {
                if (b === browser.cefBrowser) invokeLater { address.text = u }
            }
            override fun onTitleChange(b: CefBrowser, t: String?) {
                if (b === browser.cefBrowser) invokeLater { title = t ?: url; owner.updateTitle(this@BrowserTab) }
            }
            override fun onConsoleMessage(b: CefBrowser, level: CefSettings.LogSeverity, msg: String, src: String?, line: Int): Boolean {
                val type = when (level) {
                    CefSettings.LogSeverity.LOGSEVERITY_ERROR, CefSettings.LogSeverity.LOGSEVERITY_FATAL -> ConsoleViewContentType.ERROR_OUTPUT
                    CefSettings.LogSeverity.LOGSEVERITY_WARNING -> ConsoleViewContentType.LOG_WARNING_OUTPUT
                    else -> ConsoleViewContentType.NORMAL_OUTPUT
                }
                console.print("[$level] $msg  ($src:$line)\n", type)
                return false
            }
        })

        cef.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
            override fun onBeforePopup(b: CefBrowser, f: CefFrame?, target: String?, name: String?): Boolean {
                if (target != null) invokeLater { owner.openTab(target, select = true) }
                return true
            }
        })

        cef.addLoadHandler(object : CefLoadHandlerAdapter() {
            override fun onLoadEnd(b: CefBrowser, f: CefFrame, status: Int) {
                if (f.isMain) invokeLater { BrowserState.get(project).addHistory(b.url); owner.save() }
            }
            override fun onLoadError(b: CefBrowser, f: CefFrame, code: CefLoadHandler.ErrorCode, text: String?, failed: String) {
                if (!f.isMain || code == CefLoadHandler.ErrorCode.ERR_ABORTED) return
                invokeLater {
                    if (System.currentTimeMillis() < retryUntil) alarm.addRequest({ browser.loadURL(failed) }, 1000)
                }
            }
        })

        add(toolbar(), BorderLayout.NORTH)
        split.firstComponent = browser.component
        split.secondComponent = null
        add(split, BorderLayout.CENTER)

        findBar.add(findField, BorderLayout.CENTER)
        findBar.add(JButton(AllIcons.Actions.Close).apply { isBorderPainted = false; addActionListener { hideFind() } }, BorderLayout.EAST)
        findBar.isVisible = false
        findField.textEditor.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                when (e.keyCode) {
                    KeyEvent.VK_ENTER -> find(!e.isShiftDown, true)
                    KeyEvent.VK_ESCAPE -> hideFind()
                }
            }
        })
        add(findBar, BorderLayout.SOUTH)

        address.addActionListener { load(toUrl(address.text, BrowserState.get(project).state.searchUrl ?: "")) }
    }

    fun load(u: String) = browser.loadURL(u)
    fun reload() = browser.cefBrowser.reloadIgnoreCache()

    fun showFind() {
        findBar.isVisible = true
        revalidate()
        findField.requestFocusInWindow()
    }

    private fun hideFind() {
        browser.cefBrowser.stopFinding(true)
        findBar.isVisible = false
        revalidate()
    }

    private fun find(forward: Boolean, next: Boolean) {
        val t = findField.text
        if (t.isEmpty()) browser.cefBrowser.stopFinding(true) else browser.cefBrowser.find(t, forward, false, next)
    }

    private fun zoom(delta: Double) {
        val c = browser.cefBrowser
        c.zoomLevel = if (delta == 0.0) 0.0 else c.zoomLevel + delta
    }

    /** Bottom pane toggles the console. */
    private fun toggleBottom(c: JComponent) {
        split.secondComponent = if (split.secondComponent === c) null else c
    }

    // ponytail: fixed iPhone-ish width, add a device list if one size isn't enough
    private val viewport = JPanel(java.awt.GridBagLayout())
    private fun toggleMobile() {
        val page = browser.component
        if (page.parent === viewport) {
            viewport.remove(page); page.preferredSize = null; split.firstComponent = page
        } else {
            page.preferredSize = java.awt.Dimension(390, 844)
            viewport.add(page, java.awt.GridBagConstraints().apply { fill = java.awt.GridBagConstraints.VERTICAL; weighty = 1.0 })
            split.firstComponent = viewport
        }
        split.revalidate()
    }

    private fun act(text: String, icon: Icon, run: () -> Unit) = object : DumbAwareAction(text, null, icon) {
        override fun actionPerformed(e: AnActionEvent) = run()
    }

    private fun toolbar(): JComponent {
        val c = browser.cefBrowser
        val nav = DefaultActionGroup(
            act("Back", AllIcons.Actions.Back) { c.goBack() },
            act("Forward", AllIcons.Actions.Forward) { c.goForward() },
            act("Reload", AllIcons.Actions.Refresh) { reload() },
            act("Home", AllIcons.Nodes.HomeFolder) { load(BrowserState.get(project).state.homeUrl ?: "about:blank") },
        )
        val tools = DefaultActionGroup(
            act("Zoom Out", AllIcons.General.ZoomOut) { zoom(-0.5) },
            act("Reset Zoom", AllIcons.General.ActualZoom) { zoom(0.0) },
            act("Zoom In", AllIcons.General.ZoomIn) { zoom(0.5) },
            act("Find in Page", AllIcons.Actions.Find) { showFind() },
            act("Mobile Viewport", AllIcons.General.LayoutPreviewOnly) { toggleMobile() },
            act("Console", AllIcons.Debugger.Console) { toggleBottom(console.component) },
            act("DevTools", AllIcons.Toolwindows.ToolWindowDebugger) { browser.openDevtools() },
            act("Open in System Browser", AllIcons.Ide.External_link_arrow) { com.intellij.ide.BrowserUtil.browse(url) },
            act("New Tab", AllIcons.General.Add) { owner.openTab(BrowserState.get(project).state.homeUrl ?: "about:blank", select = true) },
            act("Reopen Closed Tab", AllIcons.Actions.Rollback) { owner.reopenClosed() },
        )
        val am = ActionManager.getInstance()
        val left = am.createActionToolbar("BrowserX.Nav", nav, true).apply { targetComponent = this@BrowserTab }
        val right = am.createActionToolbar("BrowserX.Tools", tools, true).apply { targetComponent = this@BrowserTab }
        return JPanel(BorderLayout()).apply {
            add(left.component, BorderLayout.WEST)
            add(address, BorderLayout.CENTER)
            add(right.component, BorderLayout.EAST)
        }
    }

    override fun dispose() {}
}
