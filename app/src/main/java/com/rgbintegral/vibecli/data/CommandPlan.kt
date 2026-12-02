package com.rgbintegral.vibecli.data

/**
 * Plan de ejecución de un comando: qué ejecutar, con qué argumentos,
 * si necesita privilegios de Shizuku y qué nivel de riesgo tiene.
 *
 * @property comando Nombre del ejecutable (por ejemplo, "nmap") o ruta
 * absoluta dentro de Termux (por ejemplo, "/data/data/com.termux/files/usr/bin/nmap").
 * @property argumentos Argumentos que se pasan al ejecutable, sin shell de por medio.
 * @property requiereShizuku Indica si el comando necesita privilegios elevados
 * a través de Shizuku.
 * @property nivelRiesgo Nivel de riesgo del comando, usado para avisar al
 * usuario antes de ejecutarlo.
 * @property explicacion Explicación en español de lo que hace el comando,
 * mostrada al usuario antes y durante la ejecución.
 */
data class CommandPlan(
    val comando: String,
    val argumentos: List<String> = emptyList(),
    val requiereShizuku: Boolean = false,
    val nivelRiesgo: RiskLevel = RiskLevel.LECTURA,
    val explicacion: String = ""
)
