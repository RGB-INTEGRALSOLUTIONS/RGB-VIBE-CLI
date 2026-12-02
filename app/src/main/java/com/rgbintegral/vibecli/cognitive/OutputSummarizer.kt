package com.rgbintegral.vibecli.cognitive

import com.rgbintegral.vibecli.data.CommandPlan
import com.rgbintegral.vibecli.data.ExecutionResult

/**
 * Resumen honesto y basado en reglas de la salida de un comando ejecutado.
 *
 * Este resumidor NO es un modelo de lenguaje y nunca inventa contenido:
 * describe únicamente lo que realmente ocurrió según [ExecutionResult],
 * con reglas deterministas. No interpreta el significado de la salida
 * más allá de contar líneas y citar las primeras; cualquier conclusión
 * sobre lo que la salida significa queda en manos del usuario.
 *
 * El parámetro [CommandPlan] forma parte del contrato del resumidor para
 * su uso futuro; el resumen actual se basa solo en el resultado real de
 * la ejecución.
 */
object OutputSummarizer {

    private const val MAX_LINEAS_CITADAS = 6
    private const val MAX_LINEAS_ERROR = 5
    private const val MAX_CARACTERES_POR_LINEA = 200

    /**
     * Resume el resultado de la ejecución de un comando en español claro.
     *
     * - Si hubo un error al lanzar el comando, lo dice tal cual.
     * - Si el comando terminó con errores, indica el código de salida y
     *   cita las primeras líneas de la salida de error.
     * - Si terminó correctamente, indica el número de líneas de la salida
     *   y cita las primeras.
     * - Añade una nota cuando la salida fue recortada y cuando Termux
     *   reportó un error interno.
     */
    @Suppress("UNUSED_PARAMETER")
    fun summarize(result: ExecutionResult, plan: CommandPlan): String {
        val resumen = StringBuilder()

        if (result.error != null) {
            resumen.append("No se pudo ejecutar el comando: ${result.error}")
            appendTermuxNote(resumen, result)
            return resumen.toString()
        }

        if (!result.isSuccess) {
            resumen.append(
                "El comando terminó con errores (código de salida ${result.exitCode})."
            )
            val lineasError = result.stderr
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(MAX_LINEAS_ERROR)
            if (lineasError.isNotEmpty()) {
                resumen.append("\nError:")
                for (linea in lineasError) {
                    resumen.append("\n").append(linea.take(MAX_CARACTERES_POR_LINEA))
                }
            }
            appendTruncatedNote(resumen, result)
            appendTermuxNote(resumen, result)
            return resumen.toString()
        }

        resumen.append("El comando terminó correctamente (código 0).")
        if (result.stdout.isBlank()) {
            resumen.append("\nEl comando no produjo salida.")
        } else {
            val totalLineas = result.stdout.trimEnd().lines().size
            resumen.append("\nLa salida tiene $totalLineas líneas.")
            val lineasCitadas = result.stdout
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(MAX_LINEAS_CITADAS)
            for (linea in lineasCitadas) {
                resumen.append("\n> ").append(linea.take(MAX_CARACTERES_POR_LINEA))
            }
        }
        appendTruncatedNote(resumen, result)
        appendTermuxNote(resumen, result)
        return resumen.toString()
    }

    private fun appendTruncatedNote(resumen: StringBuilder, result: ExecutionResult) {
        if (result.truncated) {
            resumen.append(
                "\nNota: la salida fue recortada por el límite de 100 KB de Termux; " +
                    "consulta el registro completo en el acordeón."
            )
        }
    }

    private fun appendTermuxNote(resumen: StringBuilder, result: ExecutionResult) {
        if (result.termuxErr != -1) {
            val mensaje = result.termuxErrMsg.ifBlank {
                "código ${result.termuxErr}"
            }
            resumen.append("\nTermux reportó un error interno: $mensaje")
        }
    }
}
