package com.burnos.app.data.showcase

import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class ShowcaseSpec(
    val id: String,
    val title: String,
    val shortChip: String,
    val prompt: String,
    val assetPath: String,
)

class ShowcaseRepository(private val context: Context) {
    val demos: List<ShowcaseSpec> = listOf(
        ShowcaseSpec(
            id = "travel",
            title = "Weekend in Goa",
            shortChip = "Goa trip under ₹10k",
            prompt = "Plan my weekend in Goa under ₹10,000 with stays and budget",
            assetPath = "showcase/travel.openui",
        ),
        ShowcaseSpec(
            id = "anime",
            title = "Trending Anime",
            shortChip = "Trending anime",
            prompt = "Show me the latest trending anime",
            assetPath = "showcase/anime.openui",
        ),
        ShowcaseSpec(
            id = "study",
            title = "OS Exam + Focus Timer",
            shortChip = "Study schedule",
            prompt = "Make me a study schedule for OS exam with a 25-minute deep study timer",
            assetPath = "showcase/study.openui",
        ),
        ShowcaseSpec(
            id = "note",
            title = "Sprint Architecture Note",
            shortChip = "Create a note",
            prompt = "Create a note for BurnOS sprint architecture with action items",
            assetPath = "showcase/note.openui",
        ),
        ShowcaseSpec(
            id = "research",
            title = "Research Paper Explainer",
            shortChip = "Explain Transformers",
            prompt = "Explain Attention Is All You Need (arXiv:1706.03762) with quiz",
            assetPath = "showcase/research.openui",
        ),
    )

    fun loadSource(spec: ShowcaseSpec): String =
        context.assets.open(spec.assetPath).bufferedReader().use { it.readText() }

    /**
     * Emits cumulative OpenUI Lang text chunks so the Offline Showcase runs through
     * the exact same streaming renderer pipeline as live LLM SSE output.
     */
    fun streamSimulated(spec: ShowcaseSpec, chunkSize: Int = 28, delayMs: Long = 22L): Flow<String> = flow {
        val full = loadSource(spec)
        var offset = 0
        while (offset < full.length) {
            val next = (offset + chunkSize).coerceAtMost(full.length)
            emit(full.substring(0, next))
            offset = next
            if (offset < full.length) {
                delay(delayMs)
            }
        }
    }
}
