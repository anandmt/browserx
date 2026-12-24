package browserx

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAwareAction

private fun AnActionEvent.withPanel(f: (BrowserPanel) -> Unit) { project?.let { BrowserPanel.show(it, f) } }

class OpenAction : DumbAwareAction() { override fun actionPerformed(e: AnActionEvent) = e.withPanel {} }
class ReloadAction : DumbAwareAction() { override fun actionPerformed(e: AnActionEvent) = e.withPanel { it.current?.reload() } }
class FindAction : DumbAwareAction() { override fun actionPerformed(e: AnActionEvent) = e.withPanel { it.current?.showFind() } }
class ReopenAction : DumbAwareAction() { override fun actionPerformed(e: AnActionEvent) = e.withPanel { it.reopenClosed() } }
class AboutAction : DumbAwareAction() { override fun actionPerformed(e: AnActionEvent) { AboutDialog(e.project).show() } }
