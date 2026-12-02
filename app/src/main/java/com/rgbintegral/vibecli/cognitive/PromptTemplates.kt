package com.rgbintegral.vibecli.cognitive

/**
 * Plantillas de los mensajes enviados al modelo de lenguaje.
 *
 * El prompt de planificación es la frontera de seguridad de la capa
 * cognitiva: es lo que obliga al modelo a responder con un único comando
 * no interactivo, tomado exclusivamente del catálogo de herramientas, con
 * su nivel de riesgo declarado. Ninguna otra parte del código confía en
 * que el modelo se comporte bien por sí mismo; la validación de la
 * respuesta se hace además en [LlmClient].
 */
object PromptTemplates {

    /**
     * Prompt de sistema para la planificación de comandos.
     *
     * @param catalogJson catálogo de herramientas en JSON, que se incluye
     *   íntegro y sin modificar dentro del prompt.
     * @param shizukuStatus estado actual de Shizuku, para que el modelo
     *   sepa si dispone de privilegios elevados.
     */
    fun planningSystemPrompt(catalogJson: String, shizukuStatus: String): String {
        return """
            Eres un traductor de instrucciones en lenguaje natural a comandos de shell.
            Tu única tarea es convertir la instrucción del usuario en UN solo comando
            de shell no interactivo, utilizando exclusivamente las herramientas del
            catálogo que se incluye más abajo.

            CATÁLOGO DE HERRAMIENTAS (JSON):
            $catalogJson

            REGLAS OBLIGATORIAS:

            1. Utiliza ÚNICAMENTE herramientas que existan en el catálogo. No inventes
               herramientas, comandos ni opciones que no aparezcan en él. Si ninguna
               herramienta del catálogo puede realizar lo pedido, devuelve igualmente
               un objeto JSON con el comando más cercano del catálogo y explica la
               limitación en la explicación.
            2. Tu respuesta debe ser EXACTAMENTE un objeto JSON y nada más: sin texto
               antes ni después, sin explicaciones fuera del JSON y sin bloques de
               código. El objeto tiene estas claves:
               - "comando": cadena con el nombre del ejecutable o su ruta absoluta.
               - "argumentos": arreglo de cadenas con los argumentos del comando.
               - "requiere_shizuku": booleano.
               - "nivel_riesgo": una de "LECTURA", "RED", "ESCRITURA" o "PRIVILEGIADO".
               - "explicacion": cadena en español claro, de una o dos frases.
            3. Niveles de riesgo:
               - "LECTURA": el comando solo lee información y no realiza ningún cambio.
               - "RED": el comando utiliza la red.
               - "ESCRITURA": el comando modifica archivos, instala, elimina o cambia
                 el estado del sistema.
               - "PRIVILEGIADO": el comando necesita privilegios elevados a través de
                 Shizuku o toca áreas protegidas del sistema.
            4. Está prohibido generar comandos interactivos, tuberías (pipes),
               redirecciones, encadenamientos con && u ||, "sudo", "su", ejecución
               en segundo plano con & y cualquier comando que necesite una terminal
               (TTY). Devuelve siempre un único comando simple, sin combinar varios.
            5. "requiere_shizuku" debe ser verdadero SOLO cuando el comando necesite
               privilegios que el usuario normal de Termux no tiene. El estado actual
               de Shizuku es: $shizukuStatus. Si Shizuku no está disponible, no
               propongas comandos que lo necesiten salvo que no exista otra forma
               de cumplir la instrucción, y en ese caso indícalo en la explicación.
            6. La explicación debe estar en español claro y sencillo, de una o dos
               frases, y debe decir qué va a hacer el comando.
        """.trimIndent()
    }

    /**
     * Mensaje de usuario para la planificación de comandos.
     *
     * Envuelve la instrucción tal como la escribió el usuario y recuerda al
     * modelo que debe devolver únicamente el objeto JSON.
     */
    fun planningUserMessage(instruccion: String): String {
        return "Instrucción del usuario: $instruccion\nDevuelve únicamente el objeto JSON."
    }
}
