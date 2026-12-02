package com.rgbintegral.vibecli.data

/**
 * Nivel de riesgo de un comando o de una herramienta.
 *
 * LECTURA es el nivel por defecto y el menos restrictivo: el comando solo
 * consulta información y no modifica el sistema. RED implica tráfico de red,
 * ESCRITURA modifica archivos o configuración y PRIVILEGIADO requiere
 * permisos elevados (Shizuku o root).
 */
enum class RiskLevel {
    LECTURA,
    RED,
    ESCRITURA,
    PRIVILEGIADO;

    companion object {
        /**
         * Convierte un texto en un [RiskLevel]. La comparación no distingue
         * entre mayúsculas y minúsculas y tolera espacios alrededor.
         * Cualquier valor desconocido, vacío o nulo devuelve [LECTURA].
         */
        fun fromString(value: String?): RiskLevel {
            if (value.isNullOrBlank()) return LECTURA
            return when (value.trim().uppercase()) {
                "LECTURA" -> LECTURA
                "RED" -> RED
                "ESCRITURA" -> ESCRITURA
                "PRIVILEGIADO" -> PRIVILEGIADO
                else -> LECTURA
            }
        }
    }
}
