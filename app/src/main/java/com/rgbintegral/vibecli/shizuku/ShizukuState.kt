package com.rgbintegral.vibecli.shizuku

/**
 * Estado de integración con Shizuku, derivado de los datos de [ShizukuState].
 */
enum class ShizukuStatus {
    /** Shizuku no está instalado en el dispositivo. */
    NOT_INSTALLED,

    /** Shizuku está instalado, pero su servicio no está en ejecución. */
    NOT_RUNNING,

    /** El servicio está en ejecución, pero esta app aún no tiene permiso. */
    NO_PERMISSION,

    /** El servicio está en ejecución y esta app tiene el permiso: lista para usar. */
    READY,

    /** El permiso fue denegado de forma permanente y hay que concederlo a mano. */
    PERMISSION_DENIED_PERMANENTLY
}

/**
 * Estado actual de la integración con Shizuku.
 *
 * @property installed Indica si la app de Shizuku está instalada
 * (paquete "moe.shizuku.privileged.api").
 * @property binderAlive Indica si el servicio de Shizuku está en ejecución
 * y su binder responde.
 * @property permissionGranted Indica si esta app tiene el permiso de Shizuku.
 * @property permissionPermanentlyDenied Indica si el permiso fue denegado
 * de forma permanente.
 * @property lastError Último error en español al consultar el estado,
 * o nulo si no hubo error.
 */
data class ShizukuState(
    val installed: Boolean,
    val binderAlive: Boolean,
    val permissionGranted: Boolean,
    val permissionPermanentlyDenied: Boolean,
    val lastError: String? = null
) {
    /** Estado resumido, calculado en este orden de prioridad. */
    val status: ShizukuStatus
        get() = when {
            !installed -> ShizukuStatus.NOT_INSTALLED
            !binderAlive -> ShizukuStatus.NOT_RUNNING
            permissionGranted -> ShizukuStatus.READY
            permissionPermanentlyDenied -> ShizukuStatus.PERMISSION_DENIED_PERMANENTLY
            else -> ShizukuStatus.NO_PERMISSION
        }
}
