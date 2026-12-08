package com.burnos.app.data.llm

import android.content.Context
import com.burnos.app.data.prefs.ProviderType
import java.time.LocalDate

class SystemPromptLoader(private val context: Context) {
    fun loadForProvider(providerType: ProviderType): String {
        val assetName = when (providerType) {
            ProviderType.OPENUI_GATEWAY -> "openui-prompt-cloud.txt"
            ProviderType.CUSTOM_OPENAI -> "openui-prompt-full.txt"
        }
        val raw = runCatching {
            context.assets.open(assetName).bufferedReader().use { it.readText() }
        }.getOrElse {
            FALLBACK_PROMPT
        }
        return raw.replace("{{CURRENT_DATE}}", LocalDate.now().toString())
    }

    companion object {
        private const val FALLBACK_PROMPT =
            "You are BurnOS. Output pure OpenUI Lang starting with root = Stack([hdr, ...]). Today is {{CURRENT_DATE}}."
    }
}
