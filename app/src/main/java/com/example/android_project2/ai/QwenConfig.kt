package com.example.android_project2.ai

import android.content.Context
import android.content.SharedPreferences

object QwenConfig {
    private const val PREF_NAME = "qwen_ai_prefs"
    private const val KEY_ENDPOINT = "qwen_endpoint"
    private const val KEY_MODEL = "qwen_model"
    private const val KEY_API_KEY = "qwen_api_key"
    private const val KEY_ENABLED = "qwen_enabled"
    private const val KEY_ACTIVE_PRESET = "qwen_active_preset"

    // Presets
    const val PRESET_FREE_CLOUD = "Free Cloud LLM (Instant)"
    const val PRESET_OPENROUTER = "Qwen 2.5 Cloud (OpenRouter)"
    const val PRESET_OLLAMA = "Qwen 2.5 Local (Ollama)"
    const val PRESET_OFFLINE = "On-Device Smart Heuristics"
    const val PRESET_CUSTOM = "Custom Endpoint"

    // Default Endpoints & Models
    const val DEFAULT_FREE_CLOUD_ENDPOINT = "https://text.pollinations.ai/openai/chat/completions"
    const val DEFAULT_OPENROUTER_ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
    const val DEFAULT_OLLAMA_ENDPOINT = "http://10.0.2.2:11434/v1/chat/completions"
    const val DEFAULT_MODEL = "openai"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun getActivePreset(context: Context): String {
        return getPrefs(context).getString(KEY_ACTIVE_PRESET, PRESET_FREE_CLOUD) ?: PRESET_FREE_CLOUD
    }

    fun setActivePreset(context: Context, preset: String) {
        getPrefs(context).edit().putString(KEY_ACTIVE_PRESET, preset).apply()
    }

    fun getEndpoint(context: Context): String {
        return getPrefs(context).getString(KEY_ENDPOINT, DEFAULT_FREE_CLOUD_ENDPOINT)
            ?: DEFAULT_FREE_CLOUD_ENDPOINT
    }

    fun setEndpoint(context: Context, endpoint: String) {
        getPrefs(context).edit().putString(KEY_ENDPOINT, endpoint).apply()
    }

    fun getModel(context: Context): String {
        return getPrefs(context).getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
    }

    fun setModel(context: Context, model: String) {
        getPrefs(context).edit().putString(KEY_MODEL, model).apply()
    }

    fun getApiKey(context: Context): String {
        return getPrefs(context).getString(KEY_API_KEY, "") ?: ""
    }

    fun setApiKey(context: Context, apiKey: String) {
        getPrefs(context).edit().putString(KEY_API_KEY, apiKey).apply()
    }

    fun isEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
}
