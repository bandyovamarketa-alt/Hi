package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.AiEngineType
import com.example.ai.ComputeBackend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.klubikDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "klubik_preferences"
)

data class KlubikSettings(
    val engineType: AiEngineType = AiEngineType.GEMINI_NANO,
    val activeModelPath: String = "",
    val computeBackend: ComputeBackend = ComputeBackend.CPU,
    val temperature: Float = 0.6f,
    val topK: Int = 20,
    val topP: Float = 0.92f,
    val selectedPersonaId: String = "default",
    val customSystemPrompt: String = "",
    val autoSpeakReplies: Boolean = false,
    val hasCompletedSetupWizard: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ENGINE_TYPE = stringPreferencesKey("engine_type")
        val ACTIVE_MODEL_PATH = stringPreferencesKey("active_model_path")
        val COMPUTE_BACKEND = stringPreferencesKey("compute_backend")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val TOP_K = intPreferencesKey("top_k")
        val TOP_P = floatPreferencesKey("top_p")
        val SELECTED_PERSONA_ID = stringPreferencesKey("selected_persona_id")
        val CUSTOM_SYSTEM_PROMPT = stringPreferencesKey("custom_system_prompt")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val HAS_COMPLETED_SETUP_WIZARD = booleanPreferencesKey("has_completed_setup_wizard")
    }

    val settingsFlow: Flow<KlubikSettings> = context.klubikDataStore.data.map { prefs ->
        val engine = prefs[Keys.ENGINE_TYPE]?.let { raw ->
            runCatching { AiEngineType.valueOf(raw) }.getOrNull()
        } ?: AiEngineType.GEMINI_NANO

        val backend = prefs[Keys.COMPUTE_BACKEND]?.let { raw ->
            runCatching { ComputeBackend.valueOf(raw) }.getOrNull()
        } ?: ComputeBackend.CPU

        KlubikSettings(
            engineType = engine,
            activeModelPath = prefs[Keys.ACTIVE_MODEL_PATH] ?: "",
            computeBackend = backend,
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.6f).coerceIn(0.0f, 1.5f),
            topK = (prefs[Keys.TOP_K] ?: 20).coerceIn(1, 64),
            topP = (prefs[Keys.TOP_P] ?: 0.92f).coerceIn(0.1f, 1.0f),
            selectedPersonaId = prefs[Keys.SELECTED_PERSONA_ID] ?: "default",
            customSystemPrompt = prefs[Keys.CUSTOM_SYSTEM_PROMPT] ?: "",
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: false,
            hasCompletedSetupWizard = prefs[Keys.HAS_COMPLETED_SETUP_WIZARD] ?: false
        )
    }

    suspend fun setEngineType(engineType: AiEngineType) {
        context.klubikDataStore.edit { it[Keys.ENGINE_TYPE] = engineType.name }
    }

    suspend fun setActiveModelPath(path: String) {
        context.klubikDataStore.edit { it[Keys.ACTIVE_MODEL_PATH] = path }
    }

    suspend fun setComputeBackend(backend: ComputeBackend) {
        context.klubikDataStore.edit { it[Keys.COMPUTE_BACKEND] = backend.name }
    }

    suspend fun setSampling(temperature: Float, topK: Int, topP: Float) {
        context.klubikDataStore.edit {
            it[Keys.TEMPERATURE] = temperature
            it[Keys.TOP_K] = topK
            it[Keys.TOP_P] = topP
        }
    }

    suspend fun setSelectedPersona(personaId: String) {
        context.klubikDataStore.edit { it[Keys.SELECTED_PERSONA_ID] = personaId }
    }

    suspend fun setCustomSystemPrompt(prompt: String) {
        context.klubikDataStore.edit { it[Keys.CUSTOM_SYSTEM_PROMPT] = prompt }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        context.klubikDataStore.edit { it[Keys.AUTO_SPEAK_REPLIES] = enabled }
    }

    suspend fun setSetupWizardCompleted(completed: Boolean) {
        context.klubikDataStore.edit { it[Keys.HAS_COMPLETED_SETUP_WIZARD] = completed }
    }
}
