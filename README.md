# OpenJarvis for Android

Native Android mobile application replicating [OpenJarvis](https://github.com/open-jarvis/OpenJarvis) — *Personal AI, On Personal Devices*.

Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Coroutines & Flow**, **Room (offline-first SQLite)**, **DataStore**, and **OkHttp (REST, SSE streaming, WebSocket, Multipart uploads)**.

---

## Architecture

```text
app/src/main/java/edu/stanford/openjarvis/android/
├── OpenJarvisApp.kt                    # Application container (Room, DataStore, API client)
├── MainActivity.kt                     # Edge-to-edge Activity + dynamic theme & font scaling
├── data/
│   ├── local/
│   │   ├── Database.kt                 # Room DB + ConversationEntity + ConversationDao
│   │   └── SettingsStore.kt            # DataStore Preferences for app/API/memory/speech settings
│   ├── model/
│   │   ├── Models.kt                   # Kotlinx Serialization DTOs matching OpenJarvis API
│   │   └── ConnectorCatalog.kt         # Data sources catalog, model catalogue, cloud pricing
│   ├── remote/
│   │   └── OpenJarvisApiClient.kt      # Full REST + SSE + WebSocket + Multipart OkHttp client
│   └── repository/
│       └── OpenJarvisRepository.kt     # Repository coordinating Room, DataStore, and network
├── viewmodel/
│   └── OpenJarvisViewModel.kt          # MVVM StateFlow state holder for all 7 screens & overlays
├── ui/
│   ├── theme/Theme.kt                  # Exact OpenJarvis light/dark design tokens & typography
│   ├── components/
│   │   ├── HudChrome.kt                # SystemPulseBar, HudBackdrop, HudPanel, OfflineBanner
│   │   ├── MarkdownText.kt             # Compose Markdown + syntax-highlighted code + citation pills
│   │   ├── ChatComponents.kt           # MessageBubble, ToolCallCard, ResearchTimeline, XRayFooter
│   │   └── Overlays.kt                 # ModelPickerDialog, SystemPanelContent, ApprovalsDialog, OptInDialog
│   ├── navigation/
│   │   └── OpenJarvisShell.kt          # Navigation Drawer, Top Bar, ApprovalBell, adaptive SystemPanel
│   └── screens/
│       ├── ChatScreen.kt               # Streaming chat, Deep Research, Mic STT, TTS, SystemPanel
│       ├── DashboardScreen.kt          # Energy Monitoring chart, Cost Comparison, Trace Debugger
│       ├── DataSourcesScreen.kt        # Data Sources, Upload/Paste SAF picker, Channels, Memory
│       ├── AgentsScreen.kt             # Agent grid, Launch Wizard, 8-tab Agent Detail view
│       ├── LogsScreen.kt               # Live monospace session logs with Copy All & Clear
│       ├── SettingsScreen.kt           # Appearance, Connection, Defaults, Memory, Speech, SAF Backup
│       └── GetStartedScreen.kt         # Health check, quick-connect instructions, CLI/Docker guides
└── util/
    ├── OpenJarvisUtils.kt              # Formatting, engine routing, cost calc, Base64url WS auth
    └── AudioHelper.kt                  # Android MediaRecorder (AAC) + MediaPlayer helpers
```

---

## Replicated Screens & Features

| Original OpenJarvis Web/Desktop View | Android Implementation |
|---|---|
| `Layout` + `Sidebar` | `ModalNavigationDrawer` + 3dp `SystemPulseBar` + `OfflineBanner` + theme cycle + chat search |
| `ChatPage` (`ChatArea`, `InputArea`, `SystemPanel`) | Streaming SSE chat, `<think>` tag stripping, Markdown/code copy, `ToolCallCard`, `ResearchTimeline`, `XRayFooter`, Deep Research toggle + live corpus sync count, native mic dictation (`RECORD_AUDIO`), TTS read-aloud & audio briefing player, responsive `SystemPanel` (side pane on ≥ 840dp landscape/tablet, bottom sheet on compact phones) |
| `CommandPalette` | `ModelPickerDialog` with **Installed**, **Download** (catalogue + custom pull), and **Cloud** tabs |
| `ApprovalBell` | Top-bar badge + `ApprovalsDialog` with tier chips, expandable payload JSON, Approve/Deny |
| `DashboardPage` | `EnergyDashboard` (KPI cards + Canvas power line chart), `CostComparison` (Local vs cloud pricing), `TraceDebugger` (step badges & expandable data) |
| `DataSourcesPage` | 3 tabs: **Data Sources** (full catalog, Connect/Disconnect with 409 retry-until-complete, Sync Now, Upload/Paste with Android SAF file picker), **Channels** (SendBlue verify + agent bindings), **Memory** (stats, semantic search, index path, store text) |
| `AgentsPage` | Agent cards grid, Launch Wizard (templates, schedule, tools), and full 8-tab Detail view (**Interact** with WebSocket + SSE, **Overview**, **Data Sources**, **Channels**, **Tasks**, **Memory**, **Learning**, **Logs**) |
| `LogsPage` | Auto-scrolling monospace session log viewer with **Copy All** & **Clear** |
| `SettingsPage` | Theme (Light/Dark/System), Font Size, Time Zone (`X-OpenJarvis-Timezone`), API URL + Bearer API Key (`OPENJARVIS_API_KEY`), Temperature/Max Tokens, Memory settings, Speech STT/TTS/Autoplay toggles + live server probes, SAF JSON Export/Import, 2-tap Clear |
| `GetStartedPage` | Official OpenJarvis logo, live health check, expandable Android/CLI/Docker setup guides |
| `OptInModal` | Leaderboard & optional analytics opt-in modal |

---

## Desktop-to-Mobile Technical Adaptations

1. **Inference Backend**: OpenJarvis's Tauri desktop app bundles a local Ollama sidecar and Rust runtime. On Android smartphones, OpenJarvis Android connects directly to your self-hosted `jarvis serve` instance (LAN, VPN/Tailscale, or HTTPS VPS) while persisting conversations and settings offline via **Room SQLite** and **DataStore**.
2. **macOS-Only Local Connectors**: `iMessage`, `Apple Notes`, and `Apple Contacts` remain visible in the catalog with a `macOS` badge explaining they require a macOS OpenJarvis host server.
3. **Cloud Provider Keys & Auto-Updater**: Desktop key-vault writes (`save_cloud_key`) and Tauri auto-updating are desktop-only. Cloud API keys (`OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `ATLASCLOUD_API_KEY`, `TAVILY_API_KEY`) are managed on your OpenJarvis server.
4. **Native Android Hardware APIs**:
   - Voice dictation uses Android `MediaRecorder` (`m4a`/AAC) with runtime `RECORD_AUDIO` permission.
   - File upload and conversation Export/Import use Android **Storage Access Framework** (`OpenDocument` / `CreateDocument`).
   - OAuth connector flows open in the system browser while polling `/v1/connectors/{id}`.

---

## Connecting to Your OpenJarvis Server

Start OpenJarvis on your host machine bound to your network interface:

```bash
jarvis serve --host 0.0.0.0 --port 8000
```

- **Android Emulator**: use default `http://10.0.2.2:8000`
- **Physical Phone on Same Wi-Fi**: open **Settings → Connection** and set `http://<host-lan-ip>:8000`
- **Protected Server**: enter `OPENJARVIS_API_KEY` in **Settings → Connection** (sent as `Authorization: Bearer <key>` on HTTP/SSE and `openjarvis.key.b64url.<b64>` WebSocket subprotocol)

---

## Build, Test & Release

### Prerequisites
- JDK 17+
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`)
- Gradle 8.8+ (or Android Studio)

### Run Unit Tests
```bash
gradle testDebugUnitTest
```

### Build Debug APK
```bash
gradle assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Install via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Build Signed Release APK
Set signing environment variables and run `assembleRelease` (R8 minification & resource shrinking enabled):

```bash
export OPENJARVIS_KEYSTORE_PATH=/path/to/release.keystore
export OPENJARVIS_KEYSTORE_PASSWORD=your_store_password
export OPENJARVIS_KEY_ALIAS=your_alias
export OPENJARVIS_KEY_PASSWORD=your_key_password

gradle assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

---

## License

Based on [open-jarvis/OpenJarvis](https://github.com/open-jarvis/OpenJarvis) (Stanford SAIL / Hazy Research / Scaling Intelligence Lab), licensed under the **Apache License 2.0**.
