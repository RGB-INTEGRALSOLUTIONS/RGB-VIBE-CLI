package com.rgbintegral.vibecli.data

/**
 * Definición de una herramienta disponible en RGB VIBE CLI: un comando de
 * Termux empaquetado con nombre, descripción y ejemplos, listo para
 * ejecutarse desde la interfaz sin escribir el comando a mano.
 *
 * @property id Identificador único de la herramienta dentro del catálogo
 * (por ejemplo, "nmap-escaneo-rapido").
 * @property nombre Nombre visible de la herramienta.
 * @property comando Nombre del ejecutable o ruta absoluta dentro de Termux.
 * @property descripcion Descripción en español de lo que hace la herramienta.
 * @property argumentosPorDefecto Argumentos que se usan cuando el usuario
 * ejecuta la herramienta sin personalizarla.
 * @property requiereShizuku Indica si la herramienta necesita privilegios
 * elevados a través de Shizuku.
 * @property nivelRiesgo Nivel de riesgo de la herramienta.
 * @property ejemplos Ejemplos de uso en español.
 */
data class ToolDefinition(
    val id: String,
    val nombre: String,
    val comando: String,
    val descripcion: String,
    val argumentosPorDefecto: List<String> = emptyList(),
    val requiereShizuku: Boolean = false,
    val nivelRiesgo: RiskLevel = RiskLevel.LECTURA,
    val ejemplos: List<String> = emptyList()
)

/**
 * Catálogo completo de herramientas, con su versión de esquema.
 * La versión 1 es la primera versión del formato JSON del catálogo.
 */
data class ToolCatalog(
    val version: Int = 1,
    val herramientas: List<ToolDefinition> = emptyList()
)
