package edu.stanford.openjarvis.android.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.ResearchSource
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisColors
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import kotlinx.coroutines.delay

private sealed class MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock()
    data class CodeBlock(val language: String, val code: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class ListItem(val bullet: String, val text: String) : MdBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock()
    data object Divider : MdBlock()
    data class Paragraph(val text: String) : MdBlock()
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // Fenced code block
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++ // consume closing fence
            blocks.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Horizontal rule
        if (trimmed.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))) {
            blocks.add(MdBlock.Divider)
            i++
            continue
        }

        // Heading
        val headingMatch = Regex("^(#{1,4})\\s+(.*)$").find(trimmed)
        if (headingMatch != null) {
            blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            val qLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                qLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(MdBlock.Quote(qLines.joinToString("\n")))
            continue
        }

        // Table
        if (trimmed.contains("|") && i + 1 < lines.size && lines[i + 1].trim().matches(Regex("^[|\\s:-]+$"))) {
            val headers = trimmed.trim('|').split('|').map { it.trim() }
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|")) {
                rows.add(lines[i].trim().trim('|').split('|').map { it.trim() })
                i++
            }
            blocks.add(MdBlock.Table(headers, rows))
            continue
        }

        // Bullet or numbered list
        val bulletMatch = Regex("^([-*+])\\s+(.*)$").find(trimmed)
        val numMatch = Regex("^(\\d+\\.)\\s+(.*)$").find(trimmed)
        if (bulletMatch != null) {
            blocks.add(MdBlock.ListItem("•", bulletMatch.groupValues[2]))
            i++
            continue
        }
        if (numMatch != null) {
            blocks.add(MdBlock.ListItem(numMatch.groupValues[1], numMatch.groupValues[2]))
            i++
            continue
        }

        // Paragraph (group consecutive normal lines)
        val para = mutableListOf<String>()
        while (i < lines.size) {
            val l = lines[i].trim()
            if (l.isEmpty() || l.startsWith("```") || l.startsWith("#") || l.startsWith(">") ||
                l.matches(Regex("^([-*+]|\\d+\\.)\\s+.*")) || l.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))
            ) break
            para.add(lines[i])
            i++
        }
        blocks.add(MdBlock.Paragraph(para.joinToString("\n")))
    }
    return blocks
}

private fun buildInlineAnnotatedString(
    text: String,
    colors: OpenJarvisColors,
    sourcesByRef: Map<Int, ResearchSource>,
): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("""(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`|\[[^\]]+\]\([^)]+\)|\[(\d+)\])""")
    var cursor = 0
    for (m in pattern.findAll(text)) {
        if (m.range.first > cursor) append(text.substring(cursor, m.range.first))
        val token = m.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.text)) {
                    append(token.removeSurrounding("**"))
                }
            }
            token.startsWith("*") && token.endsWith("*") -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.removeSurrounding("*"))
                }
            }
            token.startsWith("`") && token.endsWith("`") -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = colors.codeBg,
                        fontSize = 13.sp,
                        color = colors.accent,
                    )
                ) {
                    append(" ${token.removeSurrounding("`")} ")
                }
            }
            token.startsWith("[") && token.contains("](") -> {
                val close = token.indexOf("](")
                val label = token.substring(1, close)
                val url = token.substring(close + 2, token.length - 1)
                pushStringAnnotation(tag = "URL", annotation = url)
                withStyle(SpanStyle(color = colors.accent, textDecoration = TextDecoration.Underline)) {
                    append(label)
                }
                pop()
            }
            m.groupValues[2].isNotEmpty() -> {
                val ref = m.groupValues[2].toIntOrNull()
                val src = ref?.let { sourcesByRef[it] }
                if (src != null) {
                    if (!src.url.isNullOrBlank()) pushStringAnnotation(tag = "URL", annotation = src.url)
                    withStyle(
                        SpanStyle(
                            color = colors.accent,
                            background = colors.accentSubtle,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        )
                    ) {
                        append(" [$ref] ")
                    }
                    if (!src.url.isNullOrBlank()) pop()
                } else {
                    append(token)
                }
            }
            else -> append(token)
        }
        cursor = m.range.last + 1
    }
    if (cursor < text.length) append(text.substring(cursor))
}

@Composable
fun OpenJarvisMarkdown(
    text: String,
    modifier: Modifier = Modifier,
    sources: List<ResearchSource> = emptyList(),
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val blocks = remember(text) { parseMarkdownBlocks(text) }
    val sourcesByRef = remember(sources) { sources.associateBy { it.ref } }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineMedium
                        2 -> MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp)
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = block.text,
                        style = style,
                        color = colors.text,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                is MdBlock.CodeBlock -> CodeBlockView(language = block.language, code = block.code)
                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.bgSecondary.copy(alpha = 0.6f))
                            .padding(vertical = 6.dp, horizontal = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(colors.accent),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = buildInlineAnnotatedString(block.text, colors, sourcesByRef),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
                is MdBlock.ListItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = block.bullet,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                        )
                        val annotated = remember(block.text, colors, sourcesByRef) {
                            buildInlineAnnotatedString(block.text, colors, sourcesByRef)
                        }
                        @Suppress("DEPRECATION")
                        ClickableText(
                            text = annotated,
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.text),
                            onClick = { offset ->
                                annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                                    openExternalUrl(context, it.item)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                is MdBlock.Table -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
                    ) {
                        Row(modifier = Modifier.background(colors.bgSecondary)) {
                            block.headers.forEach { h ->
                                Text(
                                    text = h,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.width(120.dp).padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                        block.rows.forEach { r ->
                            HorizontalDivider(color = colors.border)
                            Row {
                                r.forEach { cell ->
                                    Text(
                                        text = cell,
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.width(120.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                MdBlock.Divider -> HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 4.dp))
                is MdBlock.Paragraph -> {
                    val annotated = remember(block.text, colors, sourcesByRef) {
                        buildInlineAnnotatedString(block.text, colors, sourcesByRef)
                    }
                    @Suppress("DEPRECATION")
                    ClickableText(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                        onClick = { offset ->
                            annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let {
                                openExternalUrl(context, it.item)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun CodeBlockView(language: String, code: String, modifier: Modifier = Modifier) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .background(colors.codeBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgTertiary)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = language.ifBlank { "code" },
                color = colors.textTertiary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        copyToClipboard(context, "code", code)
                        copied = true
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = "Copy code",
                    tint = if (copied) colors.success else colors.textTertiary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = if (copied) "Copied" else "Copy",
                    color = if (copied) colors.success else colors.textTertiary,
                    fontSize = 11.sp,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            Text(
                text = highlightCode(code, colors),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = colors.text,
            )
        }
    }
}

private fun highlightCode(code: String, colors: OpenJarvisColors): AnnotatedString = buildAnnotatedString {
    val keywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "for", "while",
        "when", "import", "package", "def", "from", "async", "await", "const", "let", "function",
        "export", "try", "catch", "finally", "true", "false", "null", "None", "True", "False",
    )
    val tokenRegex = Regex("""(#[^\n]*|//[^\n]*|"[^"\n]*"|'[^'\n]*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_]\w*\b)""")
    var last = 0
    for (m in tokenRegex.findAll(code)) {
        if (m.range.first > last) append(code.substring(last, m.range.first))
        val tok = m.value
        when {
            tok.startsWith("//") || tok.startsWith("#") -> withStyle(SpanStyle(color = colors.synComment)) { append(tok) }
            tok.startsWith("\"") || tok.startsWith("'") -> withStyle(SpanStyle(color = colors.synString)) { append(tok) }
            tok.first().isDigit() -> withStyle(SpanStyle(color = colors.synNumber)) { append(tok) }
            tok in keywords -> withStyle(SpanStyle(color = colors.synKeyword, fontWeight = FontWeight.Medium)) { append(tok) }
            else -> append(tok)
        }
        last = m.range.last + 1
    }
    if (last < code.length) append(code.substring(last))
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cb?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
