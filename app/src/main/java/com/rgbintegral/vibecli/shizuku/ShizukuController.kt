package com.rgbintegral.vibecli.shizuku

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import rikka.shizuku.Shizuku

/**
 * Controlador de la integración con Shizuku para RGB VIBE CLI.
 *
 * Shizuku permite ejecutar comandos con privilegios elevados sin root
 * directo. Este controlador no ejecuta comandos: solo observa si Shizuku
 * está instalado, si su servicio está en ejecución y si esta app tiene el
 * permiso, y permite solicitar ese permiso.
 *
 * Estados posibles (ver [ShizukuStatus]):
 * - NOT_INSTALLED: Shizuku no está instalado en el dispositivo.
 * - NOT_RUNNING: Shizuku está instalado, pero su servicio no está en
 *   ejecución (hay que iniciarlo desde la app de Shizuku).
 * - NO_PERMISSION: el servicio está en ejecución, pero esta app aún no
 *   tiene el permiso; se puede solicitar con [requestPermission].
 * - READY: el servicio está en ejecución y esta app tiene el permiso.
 * - PERMISSION_DENIED_PERMANENTLY: el permiso fue denegado de forma
 *   permanente y hay que concederlo a mano desde los ajustes de Shizuku.
 *
 * Regla de seguridad: ningún método de Shizuku se llama cuando el binder
 * no está vivo, porque esos métodos lanzan [IllegalStateException].
 * Todas las llamadas están protegidas con [Shizuku.pingBinder] y
 * bloques try/catch, y cualquier fallo queda registrado en español en
 * [ShizukuState.lastError].
 */
class ShizukuController(private val context: Context) {

    companion object {
        /** Código de solicitud usado al pedir el permiso de Shizuku. */
        const val REQUEST_CODE = 1001

        /** Paquete de la app de Shizuku. */
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    }

    private val _state = MutableStateFlow(computeState())
    /** Estado actual de Shizuku, observable como flujo de estado. */
    val state: StateFlow<ShizukuState> = _state

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refresh()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        refresh(lastError = "El servicio de Shizuku se detuvo.")
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == REQUEST_CODE) refresh()
    }

    /**
     * Empieza a observar Shizuku: registra los listeners de binder y de
     * resultado del permiso (en el hilo principal, que es el
     * comportamiento por defecto de Shizuku) y actualiza el estado.
     */
    fun start() {
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                lastError = "No se pudo empezar a observar Shizuku: ${e.message ?: "error desconocido"}"
            )
            return
        }
        refresh()
    }

    /** Deja de observar Shizuku: elimina los tres listeners registrados. */
    fun stop() {
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
        } catch (e: Exception) {
            // El listener ya no estaba registrado o Shizuku no responde.
        }
        try {
            Shizuku.removeBinderDeadListener(binderDeadListener)
        } catch (e: Exception) {
            // El listener ya no estaba registrado o Shizuku no responde.
        }
        try {
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        } catch (e: Exception) {
            // El listener ya no estaba registrado o Shizuku no responde.
        }
    }

    /**
     * Vuelve a consultar el estado de Shizuku y actualiza el flujo.
     * Si el servicio se detuvo, [lastError] explica lo ocurrido en español.
     */
    fun refresh(lastError: String? = null) {
        _state.value = computeState(lastError)
    }

    /**
     * Solicita el permiso de Shizuku. Solo hace algo cuando el servicio
     * está en ejecución y el permiso aún no está concedido; en cualquier
     * otro caso no hace nada.
     */
    fun requestPermission() {
        val current = _state.value
        if (!current.binderAlive || current.permissionGranted) return
        try {
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (e: IllegalStateException) {
            _state.value = current.copy(
                lastError = "No se pudo solicitar el permiso de Shizuku: el servicio no está disponible."
            )
        } catch (e: Exception) {
            _state.value = current.copy(
                lastError = "No se pudo solicitar el permiso de Shizuku: ${e.message ?: "error desconocido"}"
            )
        }
    }

    /** Indica si la app de Shizuku está instalada en el dispositivo. */
    fun isInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Calcula el estado actual de Shizuku. Nunca llama a los métodos de
     * Shizuku que necesitan el binder cuando este no está vivo.
     */
    private fun computeState(lastError: String? = null): ShizukuState {
        val installed = isInstalled()
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }

        var permissionGranted = false
        var permissionPermanentlyDenied = false
        var error: String? = lastError

        if (binderAlive) {
            permissionGranted = try {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (e: IllegalStateException) {
                error = "Shizuku no respondió a la comprobación del permiso: el servicio no está disponible."
                false
            } catch (e: Exception) {
                error = "No se pudo comprobar el permiso de Shizuku: ${e.message ?: "error desconocido"}"
                false
            }
            if (!permissionGranted) {
                permissionPermanentlyDenied = try {
                    Shizuku.shouldShowRequestPermissionRationale()
                } catch (e: Exception) {
                    false
                }
            }
        }

        return ShizukuState(
            installed = installed,
            binderAlive = binderAlive,
            permissionGranted = permissionGranted,
            permissionPermanentlyDenied = permissionPermanentlyDenied,
            lastError = error
        )
    }
}
