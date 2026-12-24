# BrowserX

IntelliJ plugin: embedded Chromium (JCEF) browser tool window for previewing local web apps.

- Tabs: new / close / pin / reopen closed (Ctrl+Alt+Shift+T), `target=_blank` opens new tab, persisted per project
- Back / forward / reload / home, address bar (URL or search), zoom, find in page, DevTools (separate window), console panel, mobile viewport (390×844), open in system browser
- Reload on save (folder + extensions configurable), timer refresh
- Run configuration starts → tool window opens; first `http://localhost:<port>` printed by the process is loaded (retries up to 60s while server boots)

Settings: *Settings → Tools → BrowserX*. Requires IDE 2025.3.1+ (JCEF module).

```
./gradlew runIde       # sandbox IDE
./gradlew buildPlugin  # build/distributions/browserx-*.zip
```
