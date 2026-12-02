package com.rgbintegral.vibecli.cognitive

import android.content.Context

/**
 * Configuración del endpoint del modelo de lenguaje.
 *
 * La clave de API puede quedar vacía: algunos endpoints locales no exigen
 * autenticación. La URL base y el modelo son obligatorios para que la
 * configuración se considere completa ([isConfigured]).
 *
 * No se incluye aquí ninguna URL ni clave por defecto: el usuario introduce
 * su propio endpoint en Ajustes.
 */
data class LlmSettings(
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val connectTimeoutSeconds: Long = 30,
    val readTimeoutSeconds: Long = 120
) {
    /** Verdadero cuando hay una URL base y un modelo con los que trabajar. */
    val isConfigured: Boolean get() = baseUrl.isNotBlank() && model.isNotBlank()
}

/**
 * Persistencia de [LlmSettings] en preferencias privadas de la aplicación.
 *
 * Los valores se guardan tal como el usuario los introduce; la clave de API
 * nunca se registra en ningún log ni se comparte con ningún otro componente.
 */
class LlmSettingsStore(private val context: Context) {

    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** Lee la configuración guardada, o los valores por defecto si no hay ninguna. */
    fun load(): LlmSettings {
        return LlmSettings(
            baseUrl = preferences.getString(KEY_BASE_URL, "") ?: "",
            apiKey = preferences.getString(KEY_API_KEY, "") ?: "",
            model = preferences.getString(KEY_MODEL, "") ?: "",
            connectTimeoutSeconds = preferences.getLong(
                KEY_CONNECT_TIMEOUT_SECONDS,
                DEFAULT_CONNECT_TIMEOUT_SECONDS
            ),
            readTimeoutSeconds = preferences.getLong(
                KEY_READ_TIMEOUT_SECONDS,
                DEFAULT_READ_TIMEOUT_SECONDS
            )
        )
    }

    /** Guarda la configuración. Los cambios se aplican de forma asíncrona. */
    fun save(settings: LlmSettings) {
        preferences.edit()
            .putString(KEY_BASE_URL, settings.baseUrl)
            .putString(KEY_API_KEY, settings.apiKey)
            .putString(KEY_MODEL, settings.model)
            .putLong(KEY_CONNECT_TIMEOUT_SECONDS, settings.connectTimeoutSeconds)
            .putLong(KEY_READ_TIMEOUT_SECONDS, settings.readTimeoutSeconds)
            .apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "llm_settings"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_MODEL = "model"
        private const val KEY_CONNECT_TIMEOUT_SECONDS = "connect_timeout_seconds"
        private const val KEY_READ_TIMEOUT_SECONDS = "read_timeout_seconds"
        private const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 30L
        private const val DEFAULT_READ_TIMEOUT_SECONDS = 120L
    }
}
