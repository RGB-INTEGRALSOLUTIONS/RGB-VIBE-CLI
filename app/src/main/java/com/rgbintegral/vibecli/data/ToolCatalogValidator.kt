package com.rgbintegral.vibecli.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Validador y constructor del catálogo de herramientas en formato JSON.
 *
 * Esquema esperado:
 * ```
 * {
 *   "version": 1,
 *   "herramientas": [
 *     {
 *       "id": "nmap-escaneo-rapido",
 *       "nombre": "Escaneo rápido",
 *       "comando": "nmap",
 *       "descripcion": "Escanea los puertos de un equipo.",
 *       "argumentosPorDefecto": ["-F", "192.168.1.1"],
 *       "requiereShizuku": false,
 *       "nivelRiesgo": "RED",
 *       "ejemplos": ["nmap -F 192.168.1.1"]
 *     }
 *   ]
 * }
 * ```
 *
 * Solo son obligatorios "version", "herramientas" y, dentro de cada
 * herramienta, "id", "nombre" y "comando". El resto de los campos son
 * opcionales y usan los valores por defecto de [ToolDefinition].
 * Todos los mensajes de error están en español.
 */
object ToolCatalogValidator {

    private val NIVELES_RIESGO_VALIDOS = setOf("LECTURA", "RED", "ESCRITURA", "PRIVILEGIADO")

    /**
     * Valida el JSON del catálogo y devuelve la lista de errores encontrados.
     * Una lista vacía significa que el JSON es válido.
     */
    fun validate(json: String): List<String> {
        val errores = mutableListOf<String>()

        val raiz: JSONObject
        try {
            raiz = JSONObject(json)
        } catch (e: JSONException) {
            return listOf("El contenido no es un JSON válido: ${e.message ?: "error de sintaxis"}")
        }

        // version: obligatoria, entera e igual a 1 (la única versión del
        // esquema que conoce esta aplicación; cualquier otra se rechaza).
        if (!raiz.has("version")) {
            errores.add("Falta el campo obligatorio \"version\".")
        } else {
            val version = raiz.opt("version")
            val versionEntera = when (version) {
                is Int -> version
                is Long -> if (version in Int.MIN_VALUE..Int.MAX_VALUE) version.toInt() else null
                else -> null
            }
            if (versionEntera == null) {
                errores.add("El campo \"version\" debe ser un número entero.")
            } else if (versionEntera != 1) {
                errores.add("El campo \"version\" debe ser 1, la versión del esquema que conoce esta aplicación.")
            }
        }

        // herramientas: obligatoria, arreglo no vacío.
        if (!raiz.has("herramientas")) {
            errores.add("Falta el campo obligatorio \"herramientas\".")
            return errores
        }
        val herramientas = raiz.opt("herramientas")
        if (herramientas !is JSONArray) {
            errores.add("El campo \"herramientas\" debe ser un arreglo.")
            return errores
        }
        if (herramientas.length() == 0) {
            errores.add("El campo \"herramientas\" no puede estar vacío.")
            return errores
        }

        val idsVistos = mutableSetOf<String>()
        for (i in 0 until herramientas.length()) {
            val indice = i + 1
            val elemento = herramientas.opt(i)
            if (elemento !is JSONObject) {
                errores.add("La herramienta número $indice debe ser un objeto JSON.")
                continue
            }
            validarHerramienta(elemento, indice, idsVistos, errores)
        }

        return errores
    }

    /**
     * Construye un [ToolCatalog] a partir del JSON. Primero valida el
     * contenido y, si hay errores, lanza [IllegalArgumentException] con
     * todos los errores unidos por punto y coma. Los campos opcionales
     * que falten usan los valores por defecto de [ToolDefinition].
     */
    fun parse(json: String): ToolCatalog {
        val errores = validate(json)
        if (errores.isNotEmpty()) {
            throw IllegalArgumentException(errores.joinToString("; "))
        }

        val raiz = JSONObject(json)
        val version = raiz.optInt("version", 1)
        val herramientasJson = raiz.getJSONArray("herramientas")
        val herramientas = mutableListOf<ToolDefinition>()
        for (i in 0 until herramientasJson.length()) {
            val objeto = herramientasJson.getJSONObject(i)
            herramientas.add(
                ToolDefinition(
                    id = objeto.getString("id"),
                    nombre = objeto.getString("nombre"),
                    comando = objeto.getString("comando"),
                    descripcion = objeto.optString("descripcion", ""),
                    argumentosPorDefecto = leerArregloDeTextos(objeto, "argumentosPorDefecto"),
                    requiereShizuku = objeto.optBoolean("requiereShizuku", false),
                    nivelRiesgo = RiskLevel.fromString(objeto.optString("nivelRiesgo", "LECTURA")),
                    ejemplos = leerArregloDeTextos(objeto, "ejemplos")
                )
            )
        }
        return ToolCatalog(version = version, herramientas = herramientas)
    }

    private fun validarHerramienta(
        objeto: JSONObject,
        indice: Int,
        idsVistos: MutableSet<String>,
        errores: MutableList<String>
    ) {
        val prefijo = "Herramienta número $indice"

        // Campos obligatorios: id, nombre y comando, todos texto no vacío.
        for (campo in listOf("id", "nombre", "comando")) {
            if (!objeto.has(campo)) {
                errores.add("$prefijo: falta el campo obligatorio \"$campo\".")
            } else {
                val valor = objeto.opt(campo)
                if (valor !is String || valor.isBlank()) {
                    errores.add("$prefijo: el campo \"$campo\" debe ser un texto no vacío.")
                }
            }
        }

        // Los ids deben ser únicos.
        val id = objeto.optString("id", "")
        if (id.isNotBlank()) {
            if (!idsVistos.add(id)) {
                errores.add("$prefijo: el id \"$id\" está repetido; los ids deben ser únicos.")
            }
        }

        // descripcion, si está presente, debe ser texto.
        if (objeto.has("descripcion") && objeto.opt("descripcion") !is String) {
            errores.add("$prefijo: el campo \"descripcion\" debe ser un texto.")
        }

        // nivelRiesgo, si está presente, debe ser uno de los valores válidos.
        if (objeto.has("nivelRiesgo")) {
            val nivel = objeto.opt("nivelRiesgo")
            if (nivel !is String || nivel !in NIVELES_RIESGO_VALIDOS) {
                errores.add(
                    "$prefijo: el campo \"nivelRiesgo\" debe ser uno de: " +
                        NIVELES_RIESGO_VALIDOS.joinToString(", ") + "."
                )
            }
        }

        // argumentosPorDefecto y ejemplos, si están presentes, deben ser
        // arreglos de textos.
        validarArregloDeTextos(objeto, "argumentosPorDefecto", prefijo, errores)
        validarArregloDeTextos(objeto, "ejemplos", prefijo, errores)

        // requiereShizuku, si está presente, debe ser booleano.
        if (objeto.has("requiereShizuku") && objeto.opt("requiereShizuku") !is Boolean) {
            errores.add("$prefijo: el campo \"requiereShizuku\" debe ser verdadero o falso.")
        }
    }

    private fun validarArregloDeTextos(
        objeto: JSONObject,
        campo: String,
        prefijo: String,
        errores: MutableList<String>
    ) {
        if (!objeto.has(campo)) return
        val valor = objeto.opt(campo)
        if (valor !is JSONArray) {
            errores.add("$prefijo: el campo \"$campo\" debe ser un arreglo de textos.")
            return
        }
        for (i in 0 until valor.length()) {
            if (valor.opt(i) !is String) {
                errores.add("$prefijo: el campo \"$campo\" debe contener solo textos.")
                return
            }
        }
    }

    private fun leerArregloDeTextos(objeto: JSONObject, campo: String): List<String> {
        val arreglo = objeto.optJSONArray(campo) ?: return emptyList()
        val resultado = mutableListOf<String>()
        for (i in 0 until arreglo.length()) {
            resultado.add(arreglo.optString(i, ""))
        }
        return resultado
    }
}
