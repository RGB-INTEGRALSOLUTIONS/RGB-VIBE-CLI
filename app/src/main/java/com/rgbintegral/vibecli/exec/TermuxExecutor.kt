package com.rgbintegral.vibecli.exec

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.rgbintegral.vibecli.data.CommandPlan
import com.rgbintegral.vibecli.data.ExecutionResult
import com.termux.shared.termux.TermuxConstants
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private typealias RunCommandService = TermuxConstants.TERMUX_APP.RUN_COMMAND_SERVICE
private typealias TermuxService = TermuxConstants.TERMUX_APP.TERMUX_SERVICE

/**
 * Ejecuta comandos en Termux desde RGB VIBE CLI a través del intent
 * `com.termux.RUN_COMMAND` de Termux.
 *
 * Funcionamiento: se envía un intent explícito al servicio
 * `com.termux.app.RunCommandService` de Termux con la ruta del ejecutable,
 * sus argumentos, el directorio de trabajo y un [PendingIntent] de difusión
 * dirigido a [TermuxResultReceiver]. Cuando el comando termina, Termux
 * dispara ese PendingIntent con el paquete de resultados y esta clase
 * lo convierte en un [ExecutionResult].
 *
 * El comando se ejecuta DIRECTAMENTE, sin shell de por medio: no hay
 * tuberías (`|`), redirecciones (`>`, `<`), encadenamientos (`&&`, `;`)
 * ni expansión de variables. El nombre del ejecutable y cada argumento se
 * entregan por separado a Termux, tal como los recibe
 * [RunCommandService.EXTRA_COMMAND_PATH] y
 * [RunCommandService.EXTRA_ARGUMENTS].
 *
 * Todas las ejecuciones usan segundo plano (`EXTRA_BACKGROUND = true`):
 * Termux devuelve la salida estándar y la salida de error por separado.
 * En primer plano Termux devolvería una transcripción combinada y el
 * error estándar sería nulo, por eso esta app nunca usa primer plano.
 *
 * Requisitos previos en Termux:
 * - Termux instalado, versión 0.109 o superior (para capturar resultados).
 * - `allow-external-apps=true` en `~/.termux/termux.properties`.
 * - Permiso `com.termux.permission.RUN_COMMAND` concedido a esta app.
 *
 * Limitaciones de Termux que se reflejan en el resultado: la salida
 * estándar y la de error se truncan desde el inicio a 100 KB combinados
 * y el mensaje de error se trunca desde el final a 25 KB. Cuando eso
 * ocurre, [ExecutionResult.truncated] es verdadero.
 */
@Suppress("DEPRECATION")
class TermuxExecutor(private val context: Context) {

    companion object {
        private const val TERMUX_PACKAGE = "com.termux"
        private const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
        private const val TERMUX_RUN_COMMAND_PERMISSION = "com.termux.permission.RUN_COMMAND"
        private const val TERMUX_PREFIX_BIN = "/data/data/com.termux/files/usr/bin/"
        private const val TIMEOUT_MS = 300_000L

        /** Códigos de solicitud únicos para los PendingIntent de resultado. */
        private val requestCodeCounter = AtomicInteger(0)
    }

    /**
     * Indica si Termux está instalado. Necesita la entrada `<queries>`
     * correspondiente en el manifiesto para que el PackageManager pueda
     * ver el paquete de Termux.
     */
    fun isTermuxInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    /** Indica si esta app tiene concedido el permiso RUN_COMMAND de Termux. */
    fun isRunCommandPermissionGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            TERMUX_RUN_COMMAND_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Ejecuta el [plan] en Termux y espera su resultado hasta 5 minutos.
     *
     * @param plan Comando a ejecutar, con sus argumentos, nivel de riesgo
     * y explicación.
     * @param workdir Directorio de trabajo dentro de Termux. Si es nulo,
     * se usa el directorio personal de Termux
     * (`/data/data/com.termux/files/home`).
     */
    suspend fun execute(plan: CommandPlan, workdir: String? = null): ExecutionResult {
        val startMs = SystemClock.elapsedRealtime()
        fun elapsed(): Long = SystemClock.elapsedRealtime() - startMs

        if (!isTermuxInstalled()) {
            return ExecutionResult(
                error = "Termux no está instalado. Instala Termux (versión 0.109 o superior) " +
                    "para ejecutar comandos.",
                durationMs = elapsed()
            )
        }
        if (!isRunCommandPermissionGranted()) {
            return ExecutionResult(
                error = "Falta el permiso com.termux.permission.RUN_COMMAND. Concede el permiso " +
                    "a RGB VIBE CLI y activa allow-external-apps=true en " +
                    "~/.termux/termux.properties dentro de Termux.",
                durationMs = elapsed()
            )
        }

        // Ruta del ejecutable: si el comando ya trae una ruta, se usa tal cual;
        // si no, se busca en el directorio de binarios de Termux.
        val commandPath = if (plan.comando.contains("/")) {
            plan.comando
        } else {
            TERMUX_PREFIX_BIN + plan.comando
        }

        val requestCode = requestCodeCounter.incrementAndGet()

        // Intent base del PendingIntent de resultado: explícito hacia
        // TermuxResultReceiver y con el código de solicitud como extra,
        // para que el receptor sepa a qué ejecución pertenece el resultado.
        val resultIntent = Intent(context, TermuxResultReceiver::class.java).apply {
            action = TermuxResultReceiver.ACTION_TERMUX_RESULT
            putExtra(TermuxResultReceiver.EXTRA_REQUEST_CODE, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            resultIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val runIntent = Intent(RunCommandService.ACTION_RUN_COMMAND).apply {
            component = ComponentName(TERMUX_PACKAGE, TERMUX_RUN_COMMAND_SERVICE)
            putExtra(RunCommandService.EXTRA_COMMAND_PATH, commandPath)
            putExtra(RunCommandService.EXTRA_ARGUMENTS, plan.argumentos.toTypedArray())
            putExtra(
                RunCommandService.EXTRA_WORKDIR,
                workdir ?: TermuxConstants.TERMUX_HOME_DIR_PATH
            )
            // EXTRA_BACKGROUND está marcado como obsoleto en TermuxConstants
            // v0.53.0 a favor de EXTRA_RUNNER, pero sigue siendo el extra
            // documentado en la wiki de RUN_COMMAND-Intent y es el que
            // Termux lee para decidir entre sesión de terminal y trabajo
            // en segundo plano. Esta app siempre ejecuta en segundo plano.
            putExtra(RunCommandService.EXTRA_BACKGROUND, true)
            putExtra(RunCommandService.EXTRA_COMMAND_LABEL, "RGB VIBE CLI")
            putExtra(RunCommandService.EXTRA_COMMAND_DESCRIPTION, plan.explicacion)
            putExtra(RunCommandService.EXTRA_PENDING_INTENT, pendingIntent)
        }

        val resultBundle: Bundle?
        val delivered = AtomicBoolean(false)
        try {
            resultBundle = withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    TermuxResultReceiver.register(requestCode) { bundle ->
                        delivered.set(true)
                        if (continuation.isActive) continuation.resume(bundle)
                    }
                    continuation.invokeOnCancellation {
                        TermuxResultReceiver.unregister(requestCode)
                    }
                    try {
                        val started = context.startService(runIntent)
                        if (started == null) {
                            TermuxResultReceiver.unregister(requestCode)
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    IllegalStateException(
                                        "No se encontró el servicio RunCommandService de Termux."
                                    )
                                )
                            }
                        }
                    } catch (e: Exception) {
                        TermuxResultReceiver.unregister(requestCode)
                        if (continuation.isActive) continuation.resumeWithException(e)
                    }
                }
            }
        } catch (e: SecurityException) {
            return ExecutionResult(
                error = "Sin permiso para iniciar el servicio de Termux: ${e.message ?: "acceso denegado"}",
                durationMs = elapsed()
            )
        } catch (e: IllegalArgumentException) {
            return ExecutionResult(
                error = "El comando no es válido para Termux: ${e.message ?: "argumento no válido"}",
                durationMs = elapsed()
            )
        } catch (e: IllegalStateException) {
            return ExecutionResult(
                error = e.message ?: "No se pudo iniciar el servicio de Termux.",
                durationMs = elapsed()
            )
        } catch (e: Exception) {
            return ExecutionResult(
                error = "No se pudo ejecutar el comando en Termux: ${e.message ?: "error desconocido"}",
                durationMs = elapsed()
            )
        } finally {
            TermuxResultReceiver.unregister(requestCode)
        }

        if (resultBundle == null) {
            return if (delivered.get()) {
                ExecutionResult(
                    error = "Termux respondió sin incluir el resultado del comando.",
                    durationMs = elapsed()
                )
            } else {
                ExecutionResult(
                    error = "Tiempo de espera agotado: Termux no devolvió el resultado del comando " +
                        "en 5 minutos.",
                    durationMs = elapsed()
                )
            }
        }

        return parseResultBundle(resultBundle, elapsed())
    }

    /**
     * Convierte el paquete de resultados de Termux en un [ExecutionResult].
     * Las longitudes originales de la salida estándar y de error vienen
     * como texto; si superan lo devuelto, Termux truncó la salida.
     */
    private fun parseResultBundle(bundle: Bundle, durationMs: Long): ExecutionResult {
        val stdout = bundle.getString(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_STDOUT) ?: ""
        val stderr = bundle.getString(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_STDERR) ?: ""
        val exitCode = bundle.getInt(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_EXIT_CODE, -1)
        val termuxErr = bundle.getInt(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_ERR, -1)
        val termuxErrMsg = bundle.getString(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_ERRMSG) ?: ""
        val stdoutOriginalLength = bundle
            .getString(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_STDOUT_ORIGINAL_LENGTH)
            ?.toLongOrNull()
        val stderrOriginalLength = bundle
            .getString(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE_STDERR_ORIGINAL_LENGTH)
            ?.toLongOrNull()
        val truncated = (stdoutOriginalLength != null && stdoutOriginalLength > stdout.length) ||
            (stderrOriginalLength != null && stderrOriginalLength > stderr.length)

        return ExecutionResult(
            stdout = stdout,
            stderr = stderr,
            exitCode = exitCode,
            termuxErr = termuxErr,
            termuxErrMsg = termuxErrMsg,
            durationMs = durationMs,
            truncated = truncated
        )
    }
}
