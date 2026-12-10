package com.burnos.app.data.llm

import android.content.Context
import com.burnos.app.data.prefs.ProviderType
import java.time.LocalDate

/** Raised when a generated OpenUI system prompt asset is missing, empty, or unreadable. */
class PromptAssetUnavailableException(message: String) : IllegalStateException(message)

/**
 * Loads the OpenUI system prompt generated in CI from the app's exported component library.
 * Missing assets raise a clear error instead of silently degrading to a weak fallback prompt.
 */
class SystemPromptLoader(private val context: Context) {
    fun promptAssetName(providerType: ProviderType): String = when (providerType) {
        ProviderType.OPENUI_GATEWAY -> CLOUD_PROMPT_ASSET
        ProviderType.CUSTOM_OPENAI -> FULL_PROMPT_ASSET
    }

    fun isPromptAssetAvailable(providerType: ProviderType): Boolean = isPromptAssetAvailable(
        promptAssetName(providerType),
    )

    fun isPromptAssetAvailable(assetName: String): Boolean = runCatching {
        context.assets.open(assetName).use { it.readBytes().isNotEmpty() }
    }.getOrDefault(false)

    fun loadForProvider(providerType: ProviderType): String =
        loadForAsset(promptAssetName(providerType))

    fun loadForAsset(assetName: String): String {
        val raw = runCatching {
            context.assets.open(assetName).bufferedReader().use { it.readText() }
        }.getOrNull()?.trim()

        if (raw.isNullOrEmpty()) {
            throw PromptAssetUnavailableException(
                "OpenUI prompt asset '$assetName' is missing or empty. Rebuild the app or reinstall the latest build."
            )
        }

        return raw.replace(CURRENT_DATE_PLACEHOLDER, LocalDate.now().toString())
    }

    companion object {
        const val CLOUD_PROMPT_ASSET = "openui-prompt-cloud.txt"
        const val FULL_PROMPT_ASSET = "openui-prompt-full.txt"
        const val CURRENT_DATE_PLACEHOLDER = "{{CURRENT_DATE}}"
    }
}