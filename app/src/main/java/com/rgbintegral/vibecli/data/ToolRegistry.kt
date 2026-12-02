package com.rgbintegral.vibecli.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

/**
 * Registro del catálogo de herramientas de RGB VIBE CLI.
 *
 * Al crearse, carga el catálogo desde el archivo privado "tools.json" del
 * almacenamiento interno de la app cuando existe y es válido. Si no existe
 * o no es válido, carga las herramientas por defecto desde
 * "assets/tools.json" y las guarda en el archivo privado.
 *
 * Toda la lectura y escritura de archivos se hace en [Dispatchers.IO].
 * Las operaciones que modifican el catálogo son funciones suspendidas y
 * están serializadas con un [Mutex] para que dos escrituras no se pisen.
 */
class ToolRegistry(private val context: Context) {

    companion object {
        private const val ARCHIVO_CATALOGO = "tools.json"
        private const val ARCHIVO_TEMPORAL = "tools.json.tmp"
        private const val RECURSO_POR_DEFECTO = "tools.json"
    }

    private val _tools = MutableStateFlow<List<ToolDefinition>>(emptyList())

    /** Catálogo actual de herramientas, observable como flujo de estado. */
    val tools: StateFlow<List<ToolDefinition>> = _tools

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            mutex.withLock {
                _tools.value = cargarCatalogoInicial()
            }
        }
    }

    /**
     * Importa un catálogo desde su representación JSON. Primero lo valida
     * con [ToolCatalogValidator]; si hay errores, los devuelve SIN cambiar
     * el catálogo actual. Si es válido, sustituye el catálogo, lo guarda
     * en el archivo privado y actualiza el flujo. Devuelve una lista vacía
     * cuando la importación fue correcta.
     */
    suspend fun importJson(json: String): List<String> {
        val errores = ToolCatalogValidator.validate(json)
        if (errores.isNotEmpty()) return errores
        val catalogo = ToolCatalogValidator.parse(json)
        withContext(Dispatchers.IO) {
            mutex.withLock {
                persistir(catalogo)
                _tools.value = catalogo.herramientas
            }
        }
        return emptyList()
    }

    /**
     * Serializa el catálogo actual a JSON con sangría de 2 espacios.
     * Lee únicamente el valor en memoria, por lo que no hace E/S.
     */
    fun exportJson(): String {
        val catalogo = ToolCatalog(version = 1, herramientas = _tools.value)
        val raiz = JSONObject()
        raiz.put("version", catalogo.version)
        val herramientas = JSONArray()
        for (herramienta in catalogo.herramientas) {
            val objeto = JSONObject()
            objeto.put("id", herramienta.id)
            objeto.put("nombre", herramienta.nombre)
            objeto.put("comando", herramienta.comando)
            objeto.put("descripcion", herramienta.descripcion)
            objeto.put("argumentosPorDefecto", JSONArray(herramienta.argumentosPorDefecto))
            objeto.put("requiereShizuku", herramienta.requiereShizuku)
            objeto.put("nivelRiesgo", herramienta.nivelRiesgo.name)
            objeto.put("ejemplos", JSONArray(herramienta.ejemplos))
            herramientas.put(objeto)
        }
        raiz.put("herramientas", herramientas)
        return raiz.toString(2)
    }

    /**
     * Restablece el catálogo a las herramientas por defecto de
     * "assets/tools.json", guardándolas en el archivo privado y
     * actualizando el flujo.
     */
    suspend fun restoreDefaults() {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val catalogo = cargarDesdeAssets()
                persistir(catalogo)
                _tools.value = catalogo.herramientas
            }
        }
    }

    /**
     * Añade una herramienta nueva o sustituye la que tenga el mismo id,
     * y después guarda el catálogo y actualiza el flujo.
     */
    suspend fun upsert(tool: ToolDefinition) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val actual = _tools.value.toMutableList()
                val indice = actual.indexOfFirst { it.id == tool.id }
                if (indice >= 0) {
                    actual[indice] = tool
                } else {
                    actual.add(tool)
                }
                val catalogo = ToolCatalog(version = 1, herramientas = actual)
                persistir(catalogo)
                _tools.value = actual
            }
        }
    }

    /**
     * Elimina del catálogo la herramienta con el id indicado (si existe),
     * y después guarda el catálogo y actualiza el flujo.
     */
    suspend fun delete(id: String) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val actual = _tools.value.filter { it.id != id }
                if (actual.size == _tools.value.size) return@withLock
                val catalogo = ToolCatalog(version = 1, herramientas = actual)
                persistir(catalogo)
                _tools.value = actual
            }
        }
    }

    /** Devuelve la herramienta con el id indicado, o nulo si no existe. */
    fun getById(id: String): ToolDefinition? = _tools.value.firstOrNull { it.id == id }

    /**
     * Carga inicial: archivo privado si existe y es válido; en caso
     * contrario, herramientas por defecto desde los assets, que además
     * se guardan en el archivo privado. Se ejecuta en [Dispatchers.IO].
     */
    private fun cargarCatalogoInicial(): List<ToolDefinition> {
        val archivo = File(context.filesDir, ARCHIVO_CATALOGO)
        if (archivo.exists()) {
            try {
                val json = archivo.readText()
                if (ToolCatalogValidator.validate(json).isEmpty()) {
                    return ToolCatalogValidator.parse(json).herramientas
                }
            } catch (e: IOException) {
                // Archivo ilegible: se continúa con las herramientas por defecto.
            } catch (e: IllegalArgumentException) {
                // JSON inválido: se continúa con las herramientas por defecto.
            }
        }
        val catalogo = cargarDesdeAssets()
        try {
            persistir(catalogo)
        } catch (e: IOException) {
            // Si no se puede persistir, el catálogo en memoria sigue siendo válido.
        }
        return catalogo.herramientas
    }

    /** Lee y valida el catálogo por defecto desde "assets/tools.json". */
    private fun cargarDesdeAssets(): ToolCatalog {
        val json = context.assets.open(RECURSO_POR_DEFECTO).bufferedReader().use { it.readText() }
        val errores = ToolCatalogValidator.validate(json)
        if (errores.isNotEmpty()) {
            throw IllegalStateException(
                "El catálogo por defecto de assets/tools.json no es válido: " +
                    errores.joinToString("; ")
            )
        }
        return ToolCatalogValidator.parse(json)
    }

    /**
     * Guarda el catálogo en el archivo privado de forma casi atómica:
     * escribe primero en un archivo temporal y después lo renombra
     * sobre el archivo definitivo.
     */
    private fun persistir(catalogo: ToolCatalog) {
        val raiz = JSONObject()
        raiz.put("version", catalogo.version)
        val herramientas = JSONArray()
        for (herramienta in catalogo.herramientas) {
            val objeto = JSONObject()
            objeto.put("id", herramienta.id)
            objeto.put("nombre", herramienta.nombre)
            objeto.put("comando", herramienta.comando)
            objeto.put("descripcion", herramienta.descripcion)
            objeto.put("argumentosPorDefecto", JSONArray(herramienta.argumentosPorDefecto))
            objeto.put("requiereShizuku", herramienta.requiereShizuku)
            objeto.put("nivelRiesgo", herramienta.nivelRiesgo.name)
            objeto.put("ejemplos", JSONArray(herramienta.ejemplos))
            herramientas.put(objeto)
        }
        raiz.put("herramientas", herramientas)
        val json = raiz.toString(2)

        val archivo = File(context.filesDir, ARCHIVO_CATALOGO)
        val temporal = File(context.filesDir, ARCHIVO_TEMPORAL)
        temporal.writeText(json)
        if (!temporal.renameTo(archivo)) {
            temporal.delete()
            throw IOException("No se pudo guardar el catálogo de herramientas.")
        }
    }
}
