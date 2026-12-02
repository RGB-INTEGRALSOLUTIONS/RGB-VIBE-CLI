package com.rgbintegral.vibecli.data

/**
 * Resultado de la ejecución de un comando en Termux.
 *
 * @property stdout Salida estándar devuelta por Termux (puede estar
 * truncada desde el inicio si superó el límite de Termux).
 * @property stderr Salida de error devuelta por Termux.
 * @property exitCode Código de salida del comando; -1 si Termux no
 * devolvió ninguno.
 * @property termuxErr Código de error interno de Termux (campo "err" del
 * paquete de resultados). El valor -1, equivalente a
 * [android.app.Activity.RESULT_OK], significa que no hubo error interno.
 * @property termuxErrMsg Mensaje de error interno de Termux (campo "errmsg").
 * @property error Error propio de RGB VIBE CLI al preparar o esperar la
 * ejecución (Termux no instalado, permiso faltante, tiempo agotado, etc.).
 * Es nulo cuando la ejecución se lanzó y Termux devolvió un resultado.
 * @property durationMs Tiempo total de la ejecución en milisegundos,
 * medido desde que se lanzó el comando hasta que llegó el resultado.
 * @property truncated Indica si Termux truncó la salida porque la longitud
 * original superaba lo devuelto.
 */
data class ExecutionResult(
    val stdout: String = "",
    val stderr: String = "",
    val exitCode: Int = -1,
    val termuxErr: Int = -1,
    val termuxErrMsg: String = "",
    val error: String? = null,
    val durationMs: Long = 0L,
    val truncated: Boolean = false
) {
    /**
     * Indica si la ejecución fue correcta: no hubo error propio de la app,
     * Termux no informó de ningún error interno y el comando terminó
     * con código de salida 0.
     */
    val isSuccess: Boolean get() = error == null && termuxErr == -1 && exitCode == 0
}
