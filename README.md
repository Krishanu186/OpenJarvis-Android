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

## Phase 8 — Google Account & Gmail Integration

Open **Google & Gmail** in the navigation drawer to connect your existing Google account using official **OAuth 2.0 Authorization Code + PKCE (RFC 8252 loopback)**.

### Security & Scopes
- Never asks for or stores your Google password inside the app.
- Uses a system browser login with CSRF `state` verification and `S256` PKCE challenge.
- Requests minimal scopes only: `openid email profile https://www.googleapis.com/auth/gmail.modify`.
- Stores OAuth tokens encrypted at rest via Android Keystore (`AES/GCM/NoPadding`) in `SecureTokenStore`.
- Supports one-tap **Reconnect** and **Disconnect** (revokes token via `https://oauth2.googleapis.com/revoke` and clears local encrypted storage).

### Gmail Features
- View **Inbox** and **Sent** messages
- Read full email threads (plain-text & HTML-stripped fallback, attachment list)
- Search emails via Gmail query syntax
- Compose new emails & reply with proper `threadId`, `In-Reply-To`, and `References` headers
- Star/unstar, mark read/unread, archive, and move to trash

### Google Subscription & Billing Breakdown (Verified Dec 2026)
- **Gmail API**: **Free** for personal Google accounts within standard quotas — no billing account or paid subscription required (create a free OAuth 2.0 Client ID in Google Cloud Console).
- **Consumer Google AI Subscriptions vs. API Access**:
  - **Google AI Plus**: Does not include Gemini API credits.
  - **Google AI Pro ($19.99/mo)** / **Ultra 5x ($99.99/mo)** / **Ultra 20x ($199.99/mo)**: Consumer app quotas are not directly exposed to third-party OAuth apps; however, they include monthly **Gemini Developer API credits** (Pro: **$10/mo**, Ultra 5x: **$40/mo**, Ultra 20x: **$100/mo**, valid 12 months), which must be manually claimed in Google AI Studio (requires a primary personal `@gmail.com` account and typically an initial **$5 Prepay billing deposit**).
  - **Gemini API Free Tier**: Available separately in Google AI Studio.
- OpenJarvis Android **never** creates paid subscriptions or triggers billing automatically.

---

## Phase 9 — On-Device Local LLM (`llama.cpp` v1.2.0 ARM64)

### Root Cause Diagnosis
Previously, OpenJarvis Android only sent `POST /v1/models/pull` requests to a remote OpenJarvis/Ollama host server. It had **no** on-device GGUF downloader, **no** `.gguf` importer, **no** integrity verifier, and **no** bundled `llama.cpp` Android native runtime — which caused local LLM installation to fail offline.

### Embedded ARM64 Runtime & Model Support
- **Native Runtime**: `app/src/main/cpp/openjarvis_llama.cpp` compiled against `ggml-org/llama.cpp` tag **`v1.2.0`** via Android NDK `27.2.12479018` + CMake `3.22.1` into `lib/arm64-v8a/libopenjarvis_llama.so`.
  - Uses `LLAMA_LOAD_MODE_MMAP` for RAM-efficient loading (verified on 8 GB RAM / 256 GB / Android 16 ARM64 devices such as Vivo V80 5G).
  - True UTF-8 `jbyteArray` → `String` token streaming (safe for emojis under CheckJNI), `abort_callback` instant cancellation, rolling stop-string detection (`<|im_end|>`, `<|endoftext|>`), and `llama_memory_clear` between turns.
- **Verified Model Spec**: `Qwen/Qwen2.5-0.5B-Instruct-GGUF` (`qwen2.5-0.5b-instruct-q4_k_m.gguf`)
  - URL: `https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf`
  - Exact size: **491,400,032 bytes** (~468.6 MiB)
  - SHA-256: `74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db`
- **Resumable Download & SAF Import**: Supports HTTP `Range` pause/resume with free-space checks, binary GGUF header validation (`GGUF` magic, version 1–3, tensor/KV counts), SHA-256 verification, and **Import `.gguf`** to reuse an existing model from Downloads or Termux shared storage without re-downloading.
- **Optional Termux Bridge**: Can also stream from a local Termux `llama-server` (`http://127.0.0.1:8080/v1/chat/completions`).
- **Strict Offline Guarantee**: When **On-Device** or **Termux** mode is selected, OpenJarvis Android **never** silently falls back to cloud or remote server AI on error; exact diagnostics are shown in the UI.

---

## Build, Test & Release

### Prerequisites
- JDK 17+
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`)
- Gradle 8.8+ (or Android Studio)
- *(Optional for embedded ARM64 runtime)* Android NDK `27.2.12479018`, CMake `3.22.1`, and `ggml-org/llama.cpp` `v1.2.0` cloned at `third_party/llama.cpp`

> When `third_party/llama.cpp/CMakeLists.txt` is present (as in GitHub Actions CI), Gradle automatically compiles and bundles `lib/arm64-v8a/libopenjarvis_llama.so`. Local JVM/Compose builds without NDK still succeed cleanly.

### Run Unit Tests
```bash
gradle testDebugUnitTest
```

### Build Debug APK
```bash
# Optional: include embedded ARM64 llama.cpp runtime
git clone --depth 1 --branch v1.2.0 https://github.com/ggml-org/llama.cpp.git third_party/llama.cpp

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
