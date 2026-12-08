package com.burnos.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.burnos.app.data.security.KeyCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "burnos_settings")

enum class ProviderType(val label: String, val defaultBaseUrl: String, val defaultModel: String) {
    OPENUI_GATEWAY(
        label = "OpenUI Gateway",
        defaultBaseUrl = "https://api.thesys.dev/v1",
        defaultModel = "google/gemini-3.6-flash-free",
    ),
    CUSTOM_OPENAI(
        label = "Custom OpenAI-Compatible",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
    ),
}

data class AppSettings(
    val providerType: ProviderType = ProviderType.OPENUI_GATEWAY,
    val gatewayModel: String = ProviderType.OPENUI_GATEWAY.defaultModel,
    val customBaseUrl: String = ProviderType.CUSTOM_OPENAI.defaultBaseUrl,
    val customModel: String = ProviderType.CUSTOM_OPENAI.defaultModel,
    val hasGatewayKey: Boolean = false,
    val hasCustomKey: Boolean = false,
    val darkMode: Boolean = false,
    val activeSessionId: String? = null,
    val profileName: String = "Local Profile",
    val onboardingCompleted: Boolean = false,
) {
    val activeBaseUrl: String
        get() = when (providerType) {
            ProviderType.OPENUI_GATEWAY -> ProviderType.OPENUI_GATEWAY.defaultBaseUrl
            ProviderType.CUSTOM_OPENAI -> customBaseUrl.trim().trimEnd('/')
        }

    val activeModel: String
        get() = when (providerType) {
            ProviderType.OPENUI_GATEWAY -> gatewayModel.trim()
            ProviderType.CUSTOM_OPENAI -> customModel.trim()
        }

    val hasActiveKey: Boolean
        get() = when (providerType) {
            ProviderType.OPENUI_GATEWAY -> hasGatewayKey
            ProviderType.CUSTOM_OPENAI -> hasCustomKey
        }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val PROVIDER_TYPE = stringPreferencesKey("provider_type")
        val GATEWAY_MODEL = stringPreferencesKey("gateway_model")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val ENCRYPTED_GATEWAY_KEY = stringPreferencesKey("enc_gateway_key")
        val ENCRYPTED_CUSTOM_KEY = stringPreferencesKey("enc_custom_key")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACTIVE_SESSION_ID = stringPreferencesKey("active_session_id")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val provider = prefs[Keys.PROVIDER_TYPE]
            ?.let { runCatching { ProviderType.valueOf(it) }.getOrNull() }
            ?: ProviderType.OPENUI_GATEWAY
        val hasAnyKey = !prefs[Keys.ENCRYPTED_GATEWAY_KEY].isNullOrEmpty() ||
            !prefs[Keys.ENCRYPTED_CUSTOM_KEY].isNullOrEmpty()
        AppSettings(
            providerType = provider,
            gatewayModel = prefs[Keys.GATEWAY_MODEL] ?: ProviderType.OPENUI_GATEWAY.defaultModel,
            customBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: ProviderType.CUSTOM_OPENAI.defaultBaseUrl,
            customModel = prefs[Keys.CUSTOM_MODEL] ?: ProviderType.CUSTOM_OPENAI.defaultModel,
            hasGatewayKey = !prefs[Keys.ENCRYPTED_GATEWAY_KEY].isNullOrEmpty(),
            hasCustomKey = !prefs[Keys.ENCRYPTED_CUSTOM_KEY].isNullOrEmpty(),
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            activeSessionId = prefs[Keys.ACTIVE_SESSION_ID],
            profileName = prefs[Keys.PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "Local Profile",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: hasAnyKey,
        )
    }

    suspend fun setProviderType(type: ProviderType) {
        context.settingsDataStore.edit { it[Keys.PROVIDER_TYPE] = type.name }
    }

    suspend fun setGatewayModel(model: String) {
        context.settingsDataStore.edit { it[Keys.GATEWAY_MODEL] = model.trim() }
    }

    suspend fun setCustomProvider(baseUrl: String, model: String) {
        context.settingsDataStore.edit {
            it[Keys.CUSTOM_BASE_URL] = baseUrl.trim().trimEnd('/')
            it[Keys.CUSTOM_MODEL] = model.trim()
        }
    }

    suspend fun saveApiKey(providerType: ProviderType, rawKey: String) {
        val trimmed = rawKey.trim()
        val encrypted = if (trimmed.isEmpty()) "" else KeyCrypto.encrypt(trimmed)
        context.settingsDataStore.edit { prefs ->
            when (providerType) {
                ProviderType.OPENUI_GATEWAY -> {
                    if (encrypted.isEmpty()) prefs.remove(Keys.ENCRYPTED_GATEWAY_KEY)
                    else prefs[Keys.ENCRYPTED_GATEWAY_KEY] = encrypted
                }
                ProviderType.CUSTOM_OPENAI -> {
                    if (encrypted.isEmpty()) prefs.remove(Keys.ENCRYPTED_CUSTOM_KEY)
                    else prefs[Keys.ENCRYPTED_CUSTOM_KEY] = encrypted
                }
            }
        }
    }

    suspend fun getDecryptedApiKey(providerType: ProviderType): String {
        val prefs = context.settingsDataStore.data.first()
        val enc = when (providerType) {
            ProviderType.OPENUI_GATEWAY -> prefs[Keys.ENCRYPTED_GATEWAY_KEY]
            ProviderType.CUSTOM_OPENAI -> prefs[Keys.ENCRYPTED_CUSTOM_KEY]
        } ?: return ""
        return KeyCrypto.decrypt(enc)
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setActiveSessionId(sessionId: String?) {
        context.settingsDataStore.edit { prefs ->
            if (sessionId.isNullOrBlank()) prefs.remove(Keys.ACTIVE_SESSION_ID)
            else prefs[Keys.ACTIVE_SESSION_ID] = sessionId
        }
    }

    suspend fun setProfileName(name: String) {
        val cleaned = name.trim().ifEmpty { "Local Profile" }
        context.settingsDataStore.edit { it[Keys.PROFILE_NAME] = cleaned }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
