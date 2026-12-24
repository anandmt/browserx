package browserx

import com.intellij.openapi.components.*
import com.intellij.openapi.project.Project

class TabState {
    var url: String = ""
    var pinned: Boolean = false
}

/** Per-project tabs, history and settings (stored in workspace file). */
@Service(Service.Level.PROJECT)
@State(name = "BrowserX", storages = [Storage(StoragePathMacros.WORKSPACE_FILE)])
class BrowserState : SimplePersistentStateComponent<BrowserState.S>(S()) {
    class S : BaseState() {
        var tabs by list<TabState>()
        var selected by property(0)
        var history by list<String>()
        var closed by list<String>()

        var homeUrl by string("http://localhost:6140")
        var searchUrl by string("https://www.google.com/search?q=%s")
        var reloadOnSave by property(true)
        var watchDir by string("")
        var watchExtensions by string("html,htm,css,scss,less,js,mjs,ts,jsx,tsx,vue,svelte,json")
        var timerEnabled by property(false)
        var timerSeconds by property(10)
        var openOnRun by property(true)
        var followRunUrl by property(true)
        var viewport by string("")
    }

    fun addHistory(url: String) {
        if (url.isBlank() || url.startsWith("about:") || state.history.lastOrNull() == url) return
        state.history.add(url)
        // ponytail: capped list, move to DB if someone wants searchable history
        if (state.history.size > 500) state.history.removeAt(0)
        state.intIncrementModificationCount()
    }

    companion object {
        fun get(project: Project): BrowserState = project.service()
    }
}
