package edu.stanford.openjarvis.android.data.model

data class SetupStepMeta(
    val label: String,
    val url: String? = null,
    val urlLabel: String? = null,
)

data class ConnectorInputOption(
    val value: String,
    val label: String,
)

data class ConnectorInputField(
    val name: String,
    val placeholder: String,
    val type: String = "text", // "text" | "password" | "number" | "select"
    val required: Boolean = true,
    val defaultValue: String = "",
    val options: List<ConnectorInputOption> = emptyList(),
)

data class ConnectorMeta(
    val connectorId: String,
    val displayName: String,
    val authType: String,
    val category: String, // "communication" | "documents" | "pim" | "other"
    val description: String,
    val unitLabel: String = "items",
    val macOsOnly: Boolean = false,
    val steps: List<SetupStepMeta> = emptyList(),
    val troubleshooting: List<String> = emptyList(),
    val inputFields: List<ConnectorInputField> = emptyList(),
)

data class CatalogueModel(
    val id: String,
    val size: String,
    val desc: String,
)

data class CloudProviderModel(
    val id: String,
    val desc: String,
)

data class CloudProviderMeta(
    val name: String,
    val envKey: String,
    val models: List<CloudProviderModel>,
)

data class CloudPricing(
    val name: String,
    val inputPerMillion: Double,
    val outputPerMillion: Double,
    val primary: Boolean = false,
)

object OpenJarvisCatalog {

    val CLOUD_PRICING: List<CloudPricing> = listOf(
        CloudPricing("GPT-5.6 Sol", inputPerMillion = 5.00, outputPerMillion = 30.00, primary = true),
        CloudPricing("Claude Fable 5", inputPerMillion = 10.00, outputPerMillion = 50.00, primary = false),
        CloudPricing("Gemini 3.1 Pro", inputPerMillion = 2.00, outputPerMillion = 12.00, primary = false),
    )

    val CATALOGUE_MODELS: List<CatalogueModel> = listOf(
        CatalogueModel("qwen3.5:0.8b", "~1 GB", "Qwen 3.5 0.8B — fast, lightweight"),
        CatalogueModel("qwen3.5:2b", "~2.7 GB", "Qwen 3.5 2B"),
        CatalogueModel("qwen3.5:4b", "~3.4 GB", "Qwen 3.5 4B — recommended default"),
        CatalogueModel("qwen3.5:9b", "~6.6 GB", "Qwen 3.5 9B"),
        CatalogueModel("qwen3.5:27b", "~17 GB", "Qwen 3.5 27B"),
        CatalogueModel("qwen3.5:35b", "~24 GB", "Qwen 3.5 35B"),
        CatalogueModel("qwen3.5:122b", "~81 GB", "Qwen 3.5 122B — largest"),
        CatalogueModel("llama3.3:latest", "~4.9 GB", "Llama 3.3 8B"),
        CatalogueModel("mistral:latest", "~4.1 GB", "Mistral 7B"),
        CatalogueModel("gemma3:latest", "~3.3 GB", "Gemma 3 4B"),
        CatalogueModel("deepseek-r1:7b", "~4.7 GB", "DeepSeek R1 7B"),
        CatalogueModel("phi4:latest", "~9.1 GB", "Phi-4 14B"),
    )

    val CLOUD_PROVIDERS: List<CloudProviderMeta> = listOf(
        CloudProviderMeta(
            name = "OpenAI",
            envKey = "OPENAI_API_KEY",
            models = listOf(
                CloudProviderModel("gpt-4o", "GPT-4o — fast, multimodal"),
                CloudProviderModel("gpt-4o-mini", "GPT-4o Mini — cheap, fast"),
                CloudProviderModel("o3-mini", "o3-mini — reasoning"),
            ),
        ),
        CloudProviderMeta(
            name = "Anthropic",
            envKey = "ANTHROPIC_API_KEY",
            models = listOf(
                CloudProviderModel("claude-sonnet-4-6", "Claude Sonnet 4.6 — balanced"),
                CloudProviderModel("claude-opus-4-6", "Claude Opus 4.6 — most capable"),
                CloudProviderModel("claude-haiku-4-5", "Claude Haiku 4.5 — fastest"),
            ),
        ),
        CloudProviderMeta(
            name = "Google",
            envKey = "GEMINI_API_KEY",
            models = listOf(
                CloudProviderModel("gemini-3.8-flash", "Gemini 3.8 Flash — fast"),
                CloudProviderModel("gemini-3.1-pro-preview", "Gemini 3.1 Pro Preview — reasoning"),
                CloudProviderModel("gemini-3.1-flash-lite", "Gemini 3.1 Flash Lite — lightweight"),
            ),
        ),
        CloudProviderMeta(
            name = "OpenRouter",
            envKey = "OPENROUTER_API_KEY",
            models = listOf(
                CloudProviderModel("openrouter/auto", "Auto — best model for the task"),
                CloudProviderModel("openrouter/anthropic/claude-sonnet-4.5", "Claude Sonnet 4.5 via OpenRouter"),
                CloudProviderModel("openrouter/deepseek/deepseek-r1-0528", "DeepSeek R1 via OpenRouter"),
            ),
        ),
        CloudProviderMeta(
            name = "Atlas Cloud",
            envKey = "ATLASCLOUD_API_KEY",
            models = listOf(
                CloudProviderModel("atlascloud/openai/gpt-4.1-mini", "GPT-4.1 Mini via Atlas Cloud"),
                CloudProviderModel("atlascloud/deepseek-ai/deepseek-v3.2", "DeepSeek V3.2 via Atlas Cloud"),
                CloudProviderModel("atlascloud/Qwen/Qwen3-235B-A22B-Instruct-2507", "Qwen3 235B via Atlas Cloud"),
            ),
        ),
    )

    val SOURCE_CATALOG: List<ConnectorMeta> = listOf(
        ConnectorMeta(
            connectorId = "upload",
            displayName = "Upload / Paste",
            authType = "filesystem",
            category = "other",
            description = "Paste text or upload documents",
            unitLabel = "documents",
            steps = listOf(
                SetupStepMeta("Paste text or upload files (.txt, .md, .pdf, .docx, .csv) to add them to your knowledge base."),
            ),
        ),
        ConnectorMeta(
            connectorId = "gmail_imap",
            displayName = "Gmail",
            authType = "oauth",
            category = "communication",
            description = "Email messages and threads",
            unitLabel = "emails",
            steps = listOf(
                SetupStepMeta(
                    "Enable 2-Step Verification and generate a 16-character App Password (Mail / Other / \"OpenJarvis\"). Use the app password, not your regular Gmail password.",
                    url = "https://myaccount.google.com/apppasswords",
                    urlLabel = "How to get an app password",
                ),
            ),
            troubleshooting = listOf(
                "Don't see App Passwords? Make sure 2-Step Verification is enabled first.",
                "Google Workspace user? Your admin may need to enable App Passwords.",
            ),
            inputFields = listOf(
                ConnectorInputField("email", "you@gmail.com", "text"),
                ConnectorInputField("password", "App password (xxxx xxxx xxxx xxxx)", "password"),
            ),
        ),
        ConnectorMeta(
            connectorId = "imap",
            displayName = "Email (IMAP)",
            authType = "oauth",
            category = "communication",
            description = "Any IMAP mailbox",
            unitLabel = "emails",
            steps = listOf(
                SetupStepMeta("Generate an app password with your email provider (IMAP must be enabled). Known providers are auto-detected."),
            ),
            troubleshooting = listOf(
                "Most providers require an app password rather than your normal password.",
                "Use TLS for implicit TLS (usually port 993), or STARTTLS (usually port 143).",
            ),
            inputFields = listOf(
                ConnectorInputField("email", "you@example.com", "text"),
                ConnectorInputField("password", "App password", "password"),
                ConnectorInputField("host", "IMAP host (optional; auto-detected)", "text", required = false),
                ConnectorInputField("port", "Port (optional; 993 or 143)", "number", required = false),
                ConnectorInputField(
                    name = "security",
                    placeholder = "Connection security",
                    type = "select",
                    defaultValue = "tls",
                    options = listOf(
                        ConnectorInputOption("tls", "TLS (port 993)"),
                        ConnectorInputOption("starttls", "STARTTLS (port 143)"),
                    ),
                ),
            ),
        ),
        ConnectorMeta(
            connectorId = "slack",
            displayName = "Slack",
            authType = "oauth",
            category = "communication",
            description = "Channels, DMs, and group messages",
            unitLabel = "messages",
            steps = listOf(
                SetupStepMeta("Create a Slack App at api.slack.com/apps → OAuth & Permissions → User Token Scopes.", "https://api.slack.com/apps", "Open Slack Apps"),
                SetupStepMeta("Add scopes: channels:history, channels:read, groups:history, groups:read, im:history, im:read, mpim:history, mpim:read, users:read."),
                SetupStepMeta("Install to Workspace and paste the User OAuth Token (xoxp-...)."),
            ),
            inputFields = listOf(ConnectorInputField("token", "xoxp-...", "password")),
        ),
        ConnectorMeta(
            connectorId = "notion",
            displayName = "Notion",
            authType = "oauth",
            category = "documents",
            description = "Pages and databases",
            unitLabel = "pages",
            steps = listOf(
                SetupStepMeta("Create an internal integration in Notion and copy the secret (ntn_...).", "https://www.notion.so/profile/integrations", "Open Notion Integrations"),
                SetupStepMeta("Share top-level pages with OpenJarvis via Connections."),
            ),
            inputFields = listOf(ConnectorInputField("token", "ntn_...", "password")),
        ),
        ConnectorMeta(
            connectorId = "granola",
            displayName = "Granola",
            authType = "oauth",
            category = "documents",
            description = "AI meeting notes",
            unitLabel = "meeting notes",
            steps = listOf(
                SetupStepMeta("Open Granola → Settings → API → Generate API Key."),
            ),
            inputFields = listOf(ConnectorInputField("token", "grn_...", "password")),
        ),
        ConnectorMeta(
            connectorId = "obsidian",
            displayName = "Obsidian",
            authType = "filesystem",
            category = "documents",
            description = "Markdown vault (path on server)",
            unitLabel = "notes",
            steps = listOf(
                SetupStepMeta("Enter the full vault path on your OpenJarvis host machine to index all .md files."),
            ),
            inputFields = listOf(ConnectorInputField("path", "/Users/you/Documents/MyVault", "text")),
        ),
        ConnectorMeta(
            connectorId = "gdrive",
            displayName = "Google Drive",
            authType = "oauth",
            category = "documents",
            description = "Docs, Sheets, and files",
            unitLabel = "files",
            steps = listOf(
                SetupStepMeta("Enable Google Drive API in Google Cloud Console.", "https://console.cloud.google.com/apis/library/drive.googleapis.com", "Enable Drive API"),
                SetupStepMeta("Create Web OAuth credentials and enter Client ID & Client Secret below.", "https://console.cloud.google.com/apis/credentials", "Open Credentials"),
            ),
            inputFields = listOf(
                ConnectorInputField("email", "Client ID (apps.googleusercontent.com)", "text"),
                ConnectorInputField("password", "Client Secret", "password"),
            ),
        ),
        ConnectorMeta(
            connectorId = "gcalendar",
            displayName = "Google Calendar",
            authType = "oauth",
            category = "pim",
            description = "Events and meetings",
            unitLabel = "events",
            steps = listOf(
                SetupStepMeta("Enable Google Calendar API and provide OAuth credentials.", "https://console.cloud.google.com/apis/library/calendar-json.googleapis.com", "Enable Calendar API"),
            ),
            inputFields = listOf(
                ConnectorInputField("email", "Client ID", "text"),
                ConnectorInputField("password", "Client Secret", "password"),
            ),
        ),
        ConnectorMeta(
            connectorId = "gcontacts",
            displayName = "Google Contacts",
            authType = "oauth",
            category = "pim",
            description = "People and contact info",
            unitLabel = "contacts",
            steps = listOf(
                SetupStepMeta("Enable People API and provide OAuth credentials.", "https://console.cloud.google.com/apis/library/people.googleapis.com", "Enable People API"),
            ),
            inputFields = listOf(
                ConnectorInputField("email", "Client ID", "text"),
                ConnectorInputField("password", "Client Secret", "password"),
            ),
        ),
        ConnectorMeta(
            connectorId = "outlook",
            displayName = "Outlook",
            authType = "oauth",
            category = "communication",
            description = "Email only via IMAP",
            unitLabel = "emails",
            steps = listOf(
                SetupStepMeta("Uses password-based IMAP at outlook.office365.com."),
            ),
            inputFields = listOf(
                ConnectorInputField("email", "Email address", "text"),
                ConnectorInputField("password", "App password", "password"),
            ),
        ),
        ConnectorMeta(
            connectorId = "dropbox",
            displayName = "Dropbox",
            authType = "oauth",
            category = "documents",
            description = "Cloud file storage",
            unitLabel = "files",
            steps = listOf(
                SetupStepMeta("Create a Scoped access app with files.metadata.read & files.content.read.", "https://www.dropbox.com/developers/apps/create", "Open Dropbox Console"),
            ),
            inputFields = listOf(ConnectorInputField("token", "Access token (sl.u...)", "password")),
        ),
        ConnectorMeta(
            connectorId = "whatsapp",
            displayName = "WhatsApp",
            authType = "oauth",
            category = "communication",
            description = "WhatsApp messages (Meta Cloud API)",
            unitLabel = "messages",
            steps = listOf(
                SetupStepMeta("Create a Meta Business App, enable WhatsApp, and paste Phone Number ID:Access Token.", "https://developers.facebook.com/apps/", "Open Meta Portal"),
            ),
            inputFields = listOf(ConnectorInputField("token", "Phone Number ID:Access Token", "password")),
        ),
        ConnectorMeta(
            connectorId = "imessage",
            displayName = "iMessage",
            authType = "local",
            category = "communication",
            description = "macOS Messages history (host server)",
            unitLabel = "messages",
            macOsOnly = true,
            steps = listOf(
                SetupStepMeta("Requires a macOS OpenJarvis host server with Full Disk Access granted."),
            ),
        ),
        ConnectorMeta(
            connectorId = "apple_notes",
            displayName = "Apple Notes",
            authType = "local",
            category = "documents",
            description = "macOS Notes app (host server)",
            unitLabel = "notes",
            macOsOnly = true,
            steps = listOf(
                SetupStepMeta("Requires a macOS OpenJarvis host server with Full Disk Access granted."),
            ),
        ),
        ConnectorMeta(
            connectorId = "apple_contacts",
            displayName = "Apple Contacts",
            authType = "local",
            category = "pim",
            description = "macOS Contacts app (host server)",
            unitLabel = "contacts",
            macOsOnly = true,
            steps = listOf(
                SetupStepMeta("Requires a macOS OpenJarvis host server with Full Disk Access granted."),
            ),
        ),
    )

    fun metaFor(connectorId: String): ConnectorMeta? =
        SOURCE_CATALOG.find { it.connectorId == connectorId }

    val COMMON_TIME_ZONES: List<String> = listOf(
        "UTC",
        "America/New_York",
        "America/Chicago",
        "America/Denver",
        "America/Los_Angeles",
        "America/Toronto",
        "America/Sao_Paulo",
        "Europe/London",
        "Europe/Paris",
        "Europe/Berlin",
        "Europe/Amsterdam",
        "Asia/Kolkata",
        "Asia/Dubai",
        "Asia/Singapore",
        "Asia/Tokyo",
        "Asia/Seoul",
        "Asia/Shanghai",
        "Australia/Sydney",
        "Pacific/Auckland",
    )
}
