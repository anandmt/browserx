package browserx

import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.Key
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.jcef.JBCefApp
import com.intellij.util.Alarm
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*

const val TOOL_WINDOW_ID = "BrowserX"
private val PANEL = Key.create<BrowserPanel>("BrowserX.panel")

class BrowserToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val cm = toolWindow.contentManager
        if (!JBCefApp.isSupported()) {
            cm.addContent(cm.factory.createContent(JBLabel("JCEF is not supported by this IDE runtime.", SwingConstants.CENTER), "", false))
            return
        }
        val panel = BrowserPanel(project)
        val content = cm.factory.createContent(panel, "", false)
        content.setDisposer(panel)
        cm.addContent(content)
        toolWindow.component.putClientProperty(PANEL, panel)
    }
}

/** Tool window body: tabbed browsers + persistence + timer reload. */
class BrowserPanel(private val project: Project) : JBTabbedPane(), Disposable {
    private val state get() = BrowserState.get(project).state
    private val timer = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)
    private var restoring = true

    val tabs: List<BrowserTab> get() = (0 until tabCount).map { getComponentAt(it) as BrowserTab }
    val current: BrowserTab? get() = selectedComponent as? BrowserTab

    init {
        state.tabs.ifEmpty { listOf(TabState().apply { url = state.homeUrl ?: "about:blank" }) }
            .forEach { openTab(it.url, select = false).pinned = it.pinned }
        tabs.forEach(::updateTitle)
        if (state.selected in 0 until tabCount) selectedIndex = state.selected
        addChangeListener { save() }
        restoring = false
        restartTimer()
    }

    fun openTab(url: String, select: Boolean): BrowserTab {
        val tab = BrowserTab(project, this, url)
        Disposer.register(this, tab)
        addTab(url, tab)
        setTabComponentAt(tabCount - 1, header(tab))
        if (select) selectedComponent = tab
        save()
        return tab
    }

    fun closeTab(tab: BrowserTab) {
        if (tab.pinned) return
        state.closed.add(tab.url)
        if (state.closed.size > 30) state.closed.removeAt(0)
        remove(tab)
        Disposer.dispose(tab)
        if (tabCount == 0) openTab(state.homeUrl ?: "about:blank", select = true)
        save()
    }

    fun reopenClosed() {
        val url = state.closed.removeLastOrNull() ?: return
        openTab(url, select = true)
    }

    fun togglePin(tab: BrowserTab) {
        tab.pinned = !tab.pinned
        // pinned tabs sit left
        val i = indexOfComponent(tab)
        val target = if (tab.pinned) tabs.count { it.pinned && it !== tab } else tabs.count { it.pinned }
        if (i != target) {
            val wasSelected = selectedComponent === tab
            remove(i)
            insertTab(tab.title, null, tab, null, target)
            setTabComponentAt(target, header(tab))
            if (wasSelected) selectedComponent = tab
        }
        updateTitle(tab)
        save()
    }

    fun updateTitle(tab: BrowserTab) {
        val i = indexOfComponent(tab).takeIf { it >= 0 } ?: return
        val h = getTabComponentAt(i) as? JPanel ?: return
        (h.getComponent(0) as JLabel).apply {
            text = tab.title.take(30)
            icon = if (tab.pinned) AllIcons.Actions.PinTab else null
        }
        h.getComponent(1).isVisible = !tab.pinned
        setToolTipTextAt(i, tab.url)
    }

    private fun header(tab: BrowserTab): JPanel {
        val label = JLabel(tab.title)
        val close = JButton(AllIcons.Actions.Close).apply {
            isBorderPainted = false; isContentAreaFilled = false; isFocusable = false
            rolloverIcon = AllIcons.Actions.CloseHovered
            addActionListener { closeTab(tab) }
        }
        return JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply {
            isOpaque = false
            add(label); add(close)
            addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(e: MouseEvent) {
                    when {
                        SwingUtilities.isMiddleMouseButton(e) -> closeTab(tab)
                        SwingUtilities.isLeftMouseButton(e) -> selectedComponent = tab
                    }
                }
                override fun mousePressed(e: MouseEvent) = popup(e)
                override fun mouseReleased(e: MouseEvent) = popup(e)
                private fun popup(e: MouseEvent) {
                    if (!e.isPopupTrigger) return
                    JPopupMenu().apply {
                        add(JMenuItem(if (tab.pinned) "Unpin Tab" else "Pin Tab").apply { addActionListener { togglePin(tab) } })
                        add(JMenuItem("Close Tab").apply { isEnabled = !tab.pinned; addActionListener { closeTab(tab) } })
                        add(JMenuItem("Close Other Tabs").apply { addActionListener { tabs.filter { it !== tab }.forEach(::closeTab) } })
                        add(JMenuItem("Reopen Closed Tab").apply { isEnabled = state.closed.isNotEmpty(); addActionListener { reopenClosed() } })
                    }.show(e.component, e.x, e.y)
                }
            })
        }
    }

    fun save() {
        if (restoring) return
        state.tabs.clear()
        tabs.forEach { t -> state.tabs.add(TabState().apply { url = t.url; pinned = t.pinned }) }
        state.selected = selectedIndex
        state.intIncrementModificationCount()
    }

    fun restartTimer() {
        timer.cancelAllRequests()
        if (!state.timerEnabled || state.timerSeconds <= 0) return
        fun tick() {
            current?.reload()
            timer.addRequest(::tick, state.timerSeconds * 1000L)
        }
        timer.addRequest(::tick, state.timerSeconds * 1000L)
    }

    /** Load [url] into a tab already on the same origin, else a new tab. Retries while server boots. */
    fun follow(url: String, retryMs: Long = 0) {
        val origin = url.split('/').take(3).joinToString("/")
        val tab = tabs.firstOrNull { it.url.startsWith(origin) } ?: current ?: openTab(url, select = true)
        tab.retryUntil = System.currentTimeMillis() + retryMs
        selectedComponent = tab
        tab.load(url)
    }

    override fun dispose() {}

    companion object {
        fun get(project: Project): BrowserPanel? =
            ToolWindowManager.getInstance(project).getToolWindow(TOOL_WINDOW_ID)?.component?.getClientProperty(PANEL) as? BrowserPanel

        /** Show tool window (creating content if needed) then run [then] with the panel. */
        fun show(project: Project, then: (BrowserPanel) -> Unit = {}) {
            val tw = ToolWindowManager.getInstance(project).getToolWindow(TOOL_WINDOW_ID) ?: return
            tw.activate({ get(project)?.let(then) }, false)
        }
    }
}
