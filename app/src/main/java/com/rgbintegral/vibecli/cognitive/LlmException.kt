package com.rgbintegral.vibecli.cognitive

/**
 * Error producido por la capa cognitiva al planificar un comando con el modelo.
 *
 * [kind] clasifica el fallo para que la interfaz pueda mostrar un mensaje
 * adecuado en español sin exponer detalles internos innecesarios.
 */
class LlmException(message: String, val kind: LlmErrorKind) : Exception(message)

/**
 * Clasificación de los errores que puede producir [LlmClient].
 */
enum class LlmErrorKind {
    /** El endpoint, el modelo o ambos no están configurados todavía. */
    SIN_CONFIGURAR,

    /** Fallo de red al contactar con el endpoint (sin respuesta del servidor). */
    RED,

    /** El servidor respondió con un código HTTP de error. */
    HTTP,

    /** La respuesta HTTP no tenía la estructura esperada (sin choices ni contenido). */
    RESPUESTA_INVALIDA,

    /** El contenido devuelto por el modelo no es un JSON válido o le falta el comando. */
    JSON_INVALIDO,

    /** La petición superó el tiempo máximo de espera configurado. */
    TIEMPO_AGOTADO
}
