package com.burnos.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burnos.app.data.llm.PromptAssetUnavailableException
import com.burnos.app.data.llm.ProviderType
import com.burnos.app.data.llm.SystemPromptLoader
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SystemPromptLoaderTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val promptLoader = SystemPromptLoader(context)

    @Test
    fun generatedPromptAssetsAreAvailableInCi() {
        assertTrue(promptLoader.isPromptAssetAvailable(ProviderType.OPENUI_GATEWAY))
        assertTrue(promptLoader.isPromptAssetAvailable(ProviderType.CUSTOM_OPENAI))
    }

    @Test
    fun loadsGeneratedPromptWithoutPlaceholderOrFallback() {
        val prompt = promptLoader.loadForProvider(ProviderType.OPENUI_GATEWAY)

        assertTrue(prompt.isNotBlank())
        assertFalse(prompt.contains(SystemPromptLoader.CURRENT_DATE_PLACEHOLDER))
        assertFalse(prompt.contains("pure OpenUI Lang starting"))
    }

    @Test
    fun missingPromptAssetRaisesExplicitUnavailableError() {
        val error = assertThrows(PromptAssetUnavailableException::class.java) {
            promptLoader.loadForAsset("does-not-exist-openui-prompt.txt")
        }

        assertTrue(error.message!!.contains("does-not-exist-openui-prompt.txt"))
        assertFalse(promptLoader.isPromptAssetAvailable("does-not-exist-openui-prompt.txt"))
    }
}