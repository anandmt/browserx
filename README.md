# BrowserX

*A browser that lives where you code.* Built by **Anand Tiwari**. Free and open source (MIT).

IntelliJ plugin: embedded Chromium (JCEF) browser tool window for previewing local web apps.

- Tabs: new / close / pin / reopen closed (Ctrl+Alt+Shift+T), `target=_blank` opens new tab, persisted per project
- Back / forward / reload / home, address bar (URL or search), zoom, find in page, DevTools (separate window), console panel, screen-size emulation (desktop / tablet / phone presets or custom W×H, scaled to fit the panel, rotate), open in system browser
- Reload on save (folder + extensions configurable), timer refresh
- Run configuration starts → tool window opens; first `http://localhost:<port>` printed by the process is loaded (retries up to 60s while server boots)

Settings: *Settings → Tools → BrowserX*. Requires IDE 2025.3.1+ (JCEF module).

## Try it (step by step)

You need: Java 21 and Python 3 (macOS: `java -version`, `python3 --version`). No IntelliJ setup needed, Gradle downloads a test IDE.

### 1. Start the sandbox IDE
```
git clone https://github.com/anandmt/browserx
cd browserx
./gradlew runIde
```
First run downloads a lot (5–10 min). A second IntelliJ window opens; this is a throwaway "sandbox" IDE with BrowserX installed. Your real IntelliJ is untouched.

### 2. Make a tiny web project (in the sandbox IDE)
1. **New Project → Empty Project**, name `demo`, Create.
2. Right-click project root → **New → File** → `index.html`:
   ```html
   <h1>Hello BrowserX</h1>
   <a href="https://example.com" target="_blank">open in new tab</a>
   <script>console.log("hi from page")</script>
   ```

### 3. Add a run configuration that serves it on port 6140
1. **Run → Edit Configurations… → + → Shell Script**.
2. Execute: **Script text**, text: `python3 -u -m http.server 6140`
3. Working directory: the `demo` folder. OK.

### 4. Check each feature
| Do this | Expect |
|---|---|
| Click Run ▶ | BrowserX opens on the right, loads `http://localhost:6140/` |
| Edit `index.html`, save (Cmd+S) | Page reloads |
| Click the link | Opens in a new tab |
| Right-click a tab → Pin / Close; then ↺ (Reopen Closed Tab) | Pin moves tab left, closed tab comes back |
| Type `kotlin flows` in address bar + Enter | Google search |
| Zoom − / reset / + | Page zooms |
| 🔍 Find, type `Hello`, Enter | Text highlighted |
| Console button | Shows `hi from page` |
| DevTools button | Chrome DevTools window |
| Screen Size button → `HD 1366 × 768` | Whole 1366×768 screen fits the panel (scaled), no horizontal cut-off; size + % shown above it |
| Rotate button | Width and height swap |
| Screen Size → Custom…, type `1280x800` | Custom size; remembered per project |
| Settings → Tools → BrowserX → "Refresh every 5 s" | Page reloads on a timer |
| Close sandbox IDE, `./gradlew runIde` again | Tabs restored |

Stop with ■ in the Run panel. Close the sandbox window when done.

### 5. Install into your real IntelliJ (optional)
```
./gradlew buildPlugin
```
In IntelliJ (2025.3.1+): **Settings → Plugins → ⚙ → Install Plugin from Disk…** → pick `build/distributions/browserx-0.1.0.zip` → Restart.

### Troubleshooting
- Tool window says "JCEF is not supported": IDE runs on a JDK without JCEF. **Help → Find Action → Choose Boot Java Runtime** → pick a JetBrains Runtime with JCEF.
- Nothing opens on Run: check Settings → Tools → BrowserX → "Open browser when a run configuration starts".
- Port busy: change `6140` in the run config; BrowserX follows whatever URL the process prints.
