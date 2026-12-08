package com.burnos.app.domain.note

import kotlinx.serialization.Serializable

/**
 * Ported & adapted from Nirikshak01/Ekagra Notes module (NoteModels.kt).
 */
@Serializable
enum class NoteType {
    NOTE,
    CHECKLIST,
    JOURNAL,
}

@Serializable
enum class BlockType {
    PARAGRAPH,
    H1,
    H2,
    H3,
    BULLET,
    NUMBERED,
    TODO,
    QUOTE,
    CODE,
    DIVIDER,
}

enum class NoteTagColor(
    val id: String,
    val label: String,
    val backgroundArgb: Long,
    val borderArgb: Long,
) {
    GREEN("green", "Green", 0xFFD7F0DF, 0xFFAAD6B8),
    PINK("pink", "Pink", 0xFFF9D8E2, 0xFFE3ACBE),
    PURPLE("purple", "Purple", 0xFFE7DCF9, 0xFFC7B4E6),
    BLUE("blue", "Blue", 0xFFD6E7FA, 0xFFA9C8EC),
    YELLOW("yellow", "Yellow", 0xFFF9EFC4, 0xFFDFCE89),
    ORANGE("orange", "Orange", 0xFFFCDFC7, 0xFFE6B68F),
    TEAL("teal", "Teal", 0xFFD1F0EE, 0xFF9ED5D1),
    GRAY("gray", "Gray", 0xFFE5E5E0, 0xFFC8C8C0),
    ;

    companion object {
        const val TEXT_ARGB: Long = 0xFF141414

        fun colorForTag(tag: String): NoteTagColor {
            val idx = (tag.lowercase().hashCode() and 0x7FFFFFFF) % entries.size
            return entries[idx]
        }
    }
}

@Serializable
data class NoteBlock(
    val id: String,
    val type: BlockType = BlockType.PARAGRAPH,
    val text: String = "",
    val checked: Boolean = false,
    val language: String? = null,
)

@Serializable
data class NoteDocument(
    val id: String,
    val title: String,
    val type: NoteType = NoteType.NOTE,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val blocks: List<NoteBlock> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)
