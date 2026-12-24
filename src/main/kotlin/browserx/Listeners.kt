package browserx

import com.intellij.execution.ExecutionListener
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.invokeLater
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.util.Alarm

/** Debounced reload of the active tab when watched files change. */
@Service(Service.Level.PROJECT)
class ReloadDebouncer(project: Project) : Disposable {
    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)
    private val project = project
    fun request() {
        alarm.cancelAllRequests()
        alarm.addRequest({ BrowserPanel.get(project)?.current?.reload() }, 300)
    }
    override fun dispose() {}
}

class SaveReloadListener(private val project: Project) : BulkFileListener {
    override fun after(events: List<VFileEvent>) {
        val s = BrowserState.get(project).state
        if (!s.reloadOnSave || BrowserPanel.get(project) == null) return
        val root = s.watchDir?.takeIf { it.isNotBlank() } ?: project.guessProjectDir()?.path ?: return
        val exts = (s.watchExtensions ?: "").split(',').map { it.trim().removePrefix(".").lowercase() }.filter { it.isNotEmpty() }.toSet()
        val hit = events.any { e ->
            val p = e.path
            p.startsWith(root.trimEnd('/') + "/") && !p.contains("/node_modules/") && !p.contains("/.git/") &&
                p.substringAfterLast('.', "").lowercase() in exts
        }
        if (hit) project.service<ReloadDebouncer>().request()
    }
}

/** Opens browser on run start and follows the local URL the process prints. */
class RunListener(private val project: Project) : ExecutionListener {
    override fun processStarted(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) {
        val s = BrowserState.get(project).state
        if (!s.openOnRun) return
        invokeLater { BrowserPanel.show(project) }
        if (!s.followRunUrl) return
        handler.addProcessListener(object : ProcessListener {
            private var done = false
            override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
                if (done) return
                val url = findLocalUrl(event.text) ?: return
                done = true
                // ponytail: 60s retry covers slow dev-server boots; make configurable if needed
                invokeLater { BrowserPanel.show(project) { it.follow(url, retryMs = 60_000) } }
            }
        })
    }
}
