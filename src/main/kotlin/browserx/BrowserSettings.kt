package browserx

import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.project.Project
import com.intellij.ui.dsl.builder.*

class BrowserSettings(private val project: Project) : BoundConfigurable("BrowserX") {
    override fun createPanel() = panel {
        val s = BrowserState.get(project).state
        group("General") {
            row("Home / app URL:") { textField().columns(COLUMNS_LARGE).bindText({ s.homeUrl ?: "" }, { s.homeUrl = it }) }
            row("Search URL (%s = query):") { textField().columns(COLUMNS_LARGE).bindText({ s.searchUrl ?: "" }, { s.searchUrl = it }) }
        }
        group("Run Configurations") {
            row { checkBox("Open browser when a run configuration starts").bindSelected(s::openOnRun) }
            row { checkBox("Follow local URL printed by the process (e.g. http://localhost:6140)").bindSelected(s::followRunUrl) }
        }
        group("Live Reload") {
            row { checkBox("Reload on file save").bindSelected(s::reloadOnSave) }
            row("Watch folder (empty = project root):") {
                textFieldWithBrowseButton(FileChooserDescriptorFactory.createSingleFolderDescriptor(), project)
                    .columns(COLUMNS_LARGE).bindText({ s.watchDir ?: "" }, { s.watchDir = it })
            }
            row("File extensions:") { textField().columns(COLUMNS_LARGE).bindText({ s.watchExtensions ?: "" }, { s.watchExtensions = it }) }
            row {
                checkBox("Refresh every").bindSelected(s::timerEnabled)
                intTextField(1..86400).columns(5).bindIntText(s::timerSeconds)
                label("seconds")
            }
        }
    }

    override fun apply() {
        super.apply()
        BrowserState.get(project).state.intIncrementModificationCount()
        BrowserPanel.get(project)?.restartTimer()
    }
}
