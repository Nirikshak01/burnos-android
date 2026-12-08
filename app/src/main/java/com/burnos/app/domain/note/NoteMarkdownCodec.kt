package com.burnos.app.domain.note

import java.util.UUID

/**
 * CommonMark/GFM-subset Markdown <-> NoteBlock converter adapted from Nirikshak01/Ekagra.
 */
object NoteMarkdownCodec {
    private val orderedRegex = Regex("""^\d+\.\s+(.*)$""")
    private val todoOpenRegex = Regex("""^[-*]\s+\[\s]\s+(.*)$""")
    private val todoDoneRegex = Regex("""^[-*]\s+\[[xX]]\s+(.*)$""")
    private val dividerRegex = Regex("""^(\*{3,}|-{3,}|_{3,})$""")

    fun importMarkdown(markdown: String): List<NoteBlock> {
        val lines = markdown.replace("\r\n", "\n").lines()
        val blocks = mutableListOf<NoteBlock>()
        var i = 0
        while (i < lines.size) {
            val raw = lines[i]
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                i++
                continue
            }
            if (trimmed.startsWith("```")) {
                val lang = trimmed.removePrefix("```").trim().ifEmpty { null }
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines += lines[i]
                    i++
                }
                i++
                blocks += NoteBlock(
                    id = UUID.randomUUID().toString(),
                    type = BlockType.CODE,
                    text = codeLines.joinToString("\n"),
                    language = lang,
                )
                continue
            }
            when {
                dividerRegex.matches(trimmed) -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.DIVIDER)
                }
                trimmed.startsWith("### ") -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.H3, text = trimmed.removePrefix("### ").trim())
                }
                trimmed.startsWith("## ") -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.H2, text = trimmed.removePrefix("## ").trim())
                }
                trimmed.startsWith("# ") -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.H1, text = trimmed.removePrefix("# ").trim())
                }
                todoDoneRegex.matches(trimmed) -> {
                    val m = todoDoneRegex.matchEntire(trimmed)!!
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.TODO, text = m.groupValues[1], checked = true)
                }
                todoOpenRegex.matches(trimmed) -> {
                    val m = todoOpenRegex.matchEntire(trimmed)!!
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.TODO, text = m.groupValues[1], checked = false)
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.BULLET, text = trimmed.drop(2).trim())
                }
                orderedRegex.matches(trimmed) -> {
                    val m = orderedRegex.matchEntire(trimmed)!!
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.NUMBERED, text = m.groupValues[1])
                }
                trimmed.startsWith("> ") -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.QUOTE, text = trimmed.removePrefix("> ").trim())
                }
                else -> {
                    blocks += NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.PARAGRAPH, text = trimmed)
                }
            }
            i++
        }
        return blocks.ifEmpty { listOf(NoteBlock(id = UUID.randomUUID().toString(), type = BlockType.PARAGRAPH)) }
    }

    fun exportMarkdown(title: String, blocks: List<NoteBlock>): String {
        val sb = StringBuilder()
        if (title.isNotBlank()) {
            sb.append("# ").append(title.trim()).append("\n\n")
        }
        var numIdx = 1
        blocks.forEach { block ->
            if (block.type != BlockType.NUMBERED) numIdx = 1
            when (block.type) {
                BlockType.PARAGRAPH -> sb.append(block.text).append("\n\n")
                BlockType.H1 -> sb.append("# ").append(block.text).append("\n\n")
                BlockType.H2 -> sb.append("## ").append(block.text).append("\n\n")
                BlockType.H3 -> sb.append("### ").append(block.text).append("\n\n")
                BlockType.BULLET -> sb.append("- ").append(block.text).append("\n")
                BlockType.NUMBERED -> {
                    sb.append("${numIdx++}. ").append(block.text).append("\n")
                }
                BlockType.TODO -> {
                    val mark = if (block.checked) "x" else " "
                    sb.append("- [").append(mark).append("] ").append(block.text).append("\n")
                }
                BlockType.QUOTE -> sb.append("> ").append(block.text).append("\n\n")
                BlockType.CODE -> {
                    sb.append("```").append(block.language.orEmpty()).append("\n")
                    sb.append(block.text).append("\n```\n\n")
                }
                BlockType.DIVIDER -> sb.append("---\n\n")
            }
        }
        return sb.toString().trim()
    }

    fun buildPreview(blocks: List<NoteBlock>): String =
        blocks.asSequence()
            .filter { it.type != BlockType.DIVIDER && it.text.isNotBlank() }
            .take(3)
            .joinToString("\n") { b ->
                when (b.type) {
                    BlockType.TODO -> "${if (b.checked) "☑" else "☐"} ${b.text}"
                    BlockType.BULLET -> "• ${b.text}"
                    else -> b.text
                }
            }
}
