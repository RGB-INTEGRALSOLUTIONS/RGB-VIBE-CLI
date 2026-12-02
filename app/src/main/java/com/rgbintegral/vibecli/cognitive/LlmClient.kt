package com.rgbintegral.vibecli.cognitive

import com.rgbintegral.vibecli.data.CommandPlan
import com.rgbintegral.vibecli.data.RiskLevel
import com.rgbintegral.vibecli.data.ToolDefinition
import com.rgbintegral.vibecli.shizuku.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Cliente del modelo de lenguaje para planificar comandos de shell.
 *
 * Envía la instrucción del usuario junto con el catálogo de herramientas a
 * un endpoint compatible con la API de chat completions y convierte la
 * respuesta en un [CommandPlan]. El modelo nunca se ejecuta directamente:
 * el plan resultante debe ser revisado y confirmado por el usuario antes
 * de ejecutarse.
 *
 * Toda la comunicación de red se realiza en [Dispatchers.IO] y la respuesta
 * se cierra siempre con `use {}`.
 *
 * @param okHttpClient cliente HTTP base; se deriva uno nuevo por petición
 *   con los tiempos de espera de [settings].
 * @param settings configuración del endpoint, el modelo y los tiempos de espera.
 */
class LlmClient(
    private val okHttpClient: OkHttpClient,
    private val settings: LlmSettings
) {

    /**
     * Traduce una instrucción en lenguaje natural a un [CommandPlan].
     *
     * @param instruccion lo que el usuario quiere hacer, en sus propias palabras.
     * @param catalogo herramientas disponibles; el modelo solo puede usar estas.
     * @param estadoShizuku estado actual de Shizuku, que se comunica al modelo.
     * @throws LlmException si no hay configuración, si falla la red, si el
     *   servidor devuelve un error HTTP o si la respuesta no es válida.
     */
    suspend fun planCommand(
        instruccion: String,
        catalogo: List<ToolDefinition>,
        estadoShizuku: ShizukuState
    ): CommandPlan = withContext(Dispatchers.IO) {
        if (!settings.isConfigured) {
            throw LlmException(
                "Configura primero el endpoint del modelo en Ajustes: falta la URL base o el modelo.",
                LlmErrorKind.SIN_CONFIGURAR
            )
        }

        val catalogJson = buildCatalogJson(catalogo)
        val url = resolveCompletionsUrl(settings.baseUrl)
        val client = derivedClient()

        val requestBody = buildRequestJson(
            catalogJson = catalogJson,
            estadoShizuku = estadoShizuku,
            instruccion = instruccion,
            includeResponseFormat = true
        )
        val request = buildRequest(url, requestBody, includeAuthorization = true)

        val responseContent = executeRequest(client, request, requestBody, url)
        parsePlan(responseContent)
    }

    /**
     * Construye el catálogo de herramientas en JSON.
     *
     * La estructura es `{"version":1,"herramientas":[...]}` y cada herramienta
     * usa los mismos nombres de campo que [ToolDefinition].
     */
    private fun buildCatalogJson(catalogo: List<ToolDefinition>): String {
        val herramientas = JSONArray()
        for (herramienta in catalogo) {
            val objeto = JSONObject()
            objeto.put("id", herramienta.id)
            objeto.put("nombre", herramienta.nombre)
            objeto.put("comando", herramienta.comando)
            objeto.put("descripcion", herramienta.descripcion)
            objeto.put(
                "argumentosPorDefecto",
                JSONArray(herramienta.argumentosPorDefecto)
            )
            objeto.put("requiereShizuku", herramienta.requiereShizuku)
            objeto.put("nivelRiesgo", herramienta.nivelRiesgo.name)
            objeto.put("ejemplos", JSONArray(herramienta.ejemplos))
            herramientas.put(objeto)
        }
        val catalogoJson = JSONObject()
        catalogoJson.put("version", 1)
        catalogoJson.put("herramientas", herramientas)
        return catalogoJson.toString()
    }

    /**
     * Construye el cuerpo JSON de la petición de chat completions.
     *
     * @param includeResponseFormat si es verdadero se pide explícitamente el
     *   formato de objeto JSON; algunos servidores rechazan ese campo y en
     *   ese caso se reintenta una vez sin él.
     */
    private fun buildRequestJson(
        catalogJson: String,
        estadoShizuku: ShizukuState,
        instruccion: String,
        includeResponseFormat: Boolean
    ): String {
        val mensajes = JSONArray()

        val mensajeSistema = JSONObject()
        mensajeSistema.put("role", "system")
        mensajeSistema.put(
            "content",
            PromptTemplates.planningSystemPrompt(catalogJson, estadoShizuku.status.name)
        )
        mensajes.put(mensajeSistema)

        val mensajeUsuario = JSONObject()
        mensajeUsuario.put("role", "user")
        mensajeUsuario.put("content", PromptTemplates.planningUserMessage(instruccion))
        mensajes.put(mensajeUsuario)

        val peticion = JSONObject()
        peticion.put("model", settings.model)
        peticion.put("messages", mensajes)
        peticion.put("temperature", 0.2)
        if (includeResponseFormat) {
            val formatoRespuesta = JSONObject()
            formatoRespuesta.put("type", "json_object")
            peticion.put("response_format", formatoRespuesta)
        }
        return peticion.toString()
    }

    /**
     * Normaliza la URL base y resuelve la URL del endpoint de chat completions.
     *
     * Si la URL base ya termina en `/chat/completions` se usa tal cual; en
     * caso contrario se añade ese sufijo.
     */
    private fun resolveCompletionsUrl(baseUrl: String): String {
        val normalizada = baseUrl.trim().trimEnd('/')
        return if (normalizada.endsWith("/chat/completions")) {
            normalizada
        } else {
            "$normalizada/chat/completions"
        }
    }

    /**
     * Deriva un cliente HTTP del cliente base con los tiempos de espera de
     * la configuración. El tiempo máximo total de la llamada es la suma del
     * tiempo de conexión y del tiempo de lectura.
     */
    private fun derivedClient(): OkHttpClient {
        return okHttpClient.newBuilder()
            .connectTimeout(settings.connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(settings.readTimeoutSeconds, TimeUnit.SECONDS)
            .callTimeout(
                settings.connectTimeoutSeconds + settings.readTimeoutSeconds,
                TimeUnit.SECONDS
            )
            .build()
    }

    /** Construye la petición POST con el cuerpo JSON y la autenticación. */
    private fun buildRequest(
        url: String,
        requestBody: String,
        includeAuthorization: Boolean
    ): Request {
        val cuerpo = requestBody.toRequestBody(JSON_MEDIA_TYPE)
        val constructor = Request.Builder()
            .url(url)
            .post(cuerpo)
            .header("Content-Type", "application/json")
        if (includeAuthorization && settings.apiKey.isNotBlank()) {
            constructor.header("Authorization", "Bearer ${settings.apiKey}")
        }
        return constructor.build()
    }

    /**
     * Ejecuta la petición y devuelve el contenido del mensaje del modelo.
     *
     * Si el servidor responde 400 y la petición incluía `response_format`,
     * se reintenta una única vez sin ese campo.
     */
    private fun executeRequest(
        client: OkHttpClient,
        request: Request,
        requestBody: String,
        url: String
    ): String {
        return try {
            client.newCall(request).execute().use { respuesta ->
                if (!respuesta.isSuccessful) {
                    val codigo = respuesta.code
                    val cuerpoError = respuesta.body?.string().orEmpty()
                    if (codigo == 400) {
                        val reintento = retryWithoutResponseFormat(client, requestBody, url)
                        if (reintento != null) {
                            return reintento
                        }
                    }
                    throw LlmException(
                        "El servidor del modelo respondió con el código HTTP $codigo: " +
                            cuerpoError.take(MAX_ERROR_BODY_CHARS),
                        LlmErrorKind.HTTP
                    )
                }
                val cuerpo = respuesta.body?.string().orEmpty()
                extractContent(cuerpo)
            }
        } catch (e: SocketTimeoutException) {
            throw LlmException(
                "El modelo no respondió dentro del tiempo de espera configurado.",
                LlmErrorKind.TIEMPO_AGOTADO
            )
        } catch (e: LlmException) {
            throw e
        } catch (e: IOException) {
            throw LlmException(
                "No se pudo contactar con el endpoint del modelo: ${e.message}",
                LlmErrorKind.RED
            )
        }
    }

    /**
     * Reintenta la petición una única vez sin `response_format`.
     *
     * Devuelve el contenido del mensaje si el reintento tiene éxito, o null
     * si el reintento también falla con un código distinto de 2xx. Los
     * errores de red y de tiempo de espera se propagan como [LlmException].
     */
    private fun retryWithoutResponseFormat(
        client: OkHttpClient,
        requestBody: String,
        url: String
    ): String? {
        // La petición original ya incluía response_format; si llegamos aquí es
        // porque el servidor la rechazó con un 400, así que se reconstruye el
        // cuerpo sin ese campo. El cuerpo original no se puede reutilizar
        // porque fue serializado con response_format incluido.
        val cuerpoSinFormato = rebuildRequestJsonWithoutResponseFormat(requestBody)
        val reintento = buildRequest(url, cuerpoSinFormato, includeAuthorization = true)
        return try {
            client.newCall(reintento).execute().use { respuesta ->
                if (!respuesta.isSuccessful) {
                    null
                } else {
                    val cuerpo = respuesta.body?.string().orEmpty()
                    extractContent(cuerpo)
                }
            }
        } catch (e: SocketTimeoutException) {
            throw LlmException(
                "El modelo no respondió dentro del tiempo de espera configurado.",
                LlmErrorKind.TIEMPO_AGOTADO
            )
        } catch (e: LlmException) {
            throw e
        } catch (e: IOException) {
            throw LlmException(
                "No se pudo contactar con el endpoint del modelo: ${e.message}",
                LlmErrorKind.RED
            )
        }
    }

    /**
     * Reconstruye el cuerpo de la petición eliminando `response_format`.
     *
     * El cuerpo original se vuelve a serializar a partir de su JSON, de modo
     * que el modelo, los mensajes y la temperatura se conservan intactos.
     */
    private fun rebuildRequestJsonWithoutResponseFormat(requestBody: String): String {
        return try {
            val peticion = JSONObject(requestBody)
            peticion.remove("response_format")
            peticion.toString()
        } catch (e: JSONException) {
            // Si el cuerpo no se puede volver a leer, se devuelve sin cambios;
            // el servidor volverá a rechazarlo y se informará el error HTTP.
            requestBody
        }
    }

    /**
     * Extrae el contenido del mensaje del modelo a partir del cuerpo de la
     * respuesta de chat completions (`choices[0].message.content`).
     */
    private fun extractContent(cuerpoRespuesta: String): String {
        val respuestaJson = try {
            JSONObject(cuerpoRespuesta)
        } catch (e: JSONException) {
            throw LlmException(
                "La respuesta del servidor no es un JSON válido.",
                LlmErrorKind.RESPUESTA_INVALIDA
            )
        }
        val opciones = respuestaJson.optJSONArray("choices")
        val primerChoice = opciones?.optJSONObject(0)
        val mensaje = primerChoice?.optJSONObject("message")
        val contenido = mensaje?.optString("content").orEmpty().trim()
        if (contenido.isEmpty()) {
            throw LlmException(
                "La respuesta del modelo no incluye ningún contenido.",
                LlmErrorKind.RESPUESTA_INVALIDA
            )
        }
        return contenido
    }

    /**
     * Convierte el contenido devuelto por el modelo en un [CommandPlan].
     *
     * Se eliminan las vallas opcionales de bloque de código (```json ... ```)
     * y los espacios sobrantes antes de interpretar el JSON.
     */
    private fun parsePlan(contenido: String): CommandPlan {
        val jsonLimpio = stripCodeFences(contenido)
        val objeto = try {
            JSONObject(jsonLimpio)
        } catch (e: JSONException) {
            throw LlmException(
                "El modelo no devolvió un objeto JSON válido.",
                LlmErrorKind.JSON_INVALIDO
            )
        }

        val comando = objeto.optString("comando").trim()
        if (comando.isBlank()) {
            throw LlmException(
                "El modelo no devolvió un comando válido.",
                LlmErrorKind.JSON_INVALIDO
            )
        }

        val argumentos = mutableListOf<String>()
        val argumentosJson = objeto.optJSONArray("argumentos")
        if (argumentosJson != null) {
            for (i in 0 until argumentosJson.length()) {
                argumentos.add(argumentosJson.optString(i))
            }
        }

        val requiereShizuku = objeto.optBoolean("requiere_shizuku", false)

        val nivelRiesgo = if (objeto.has("nivel_riesgo")) {
            val textoNivel = objeto.optString("nivel_riesgo").trim()
            if (textoNivel.isEmpty()) {
                RiskLevel.LECTURA
            } else {
                try {
                    RiskLevel.fromString(textoNivel)
                } catch (e: IllegalArgumentException) {
                    throw LlmException(
                        "El modelo devolvió un nivel de riesgo no válido: $textoNivel.",
                        LlmErrorKind.JSON_INVALIDO
                    )
                }
            }
        } else {
            RiskLevel.LECTURA
        }

        val explicacion = objeto.optString("explicacion", "")

        return CommandPlan(
            comando = comando,
            argumentos = argumentos,
            requiereShizuku = requiereShizuku,
            nivelRiesgo = nivelRiesgo,
            explicacion = explicacion
        )
    }

    /**
     * Elimina las vallas opcionales de bloque de código Markdown (```json
     * ... ``` o ``` ... ```) y los espacios en blanco de los extremos.
     */
    private fun stripCodeFences(contenido: String): String {
        var texto = contenido.trim()
        if (texto.startsWith("```")) {
            val saltoDeLinea = texto.indexOf('\n')
            texto = if (saltoDeLinea >= 0) {
                texto.substring(saltoDeLinea + 1)
            } else {
                texto.removePrefix("```").removePrefix("json")
            }
        }
        if (texto.endsWith("```")) {
            texto = texto.removeSuffix("```")
        }
        return texto.trim()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val MAX_ERROR_BODY_CHARS = 300
    }
}
