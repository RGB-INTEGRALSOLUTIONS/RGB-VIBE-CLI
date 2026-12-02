package com.rgbintegral.vibecli.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Tipografía del sistema de diseño (`docs/design/design-system.md`).
 *
 * El sistema de diseño nombra tres familias: Wix Madefor Display (titulares),
 * Instrument Sans (cuerpo y etiquetas) y Source Code Pro (mono). Esas fuentes
 * NO están empaquetadas en la app: el tema usa las familias de sistema con las
 * mismas métricas (tamaño, peso, interlineado y seguimiento) que el documento.
 * Para añadirlas después, coloca los archivos en `res/font` (o usa fuentes
 * descargables) y sustituye [FontFamily.Default] y [FontFamily.Monospace] por
 * las familias correspondientes sin cambiar ninguna métrica de este archivo.
 *
 * Conversión de seguimiento: los valores `em` del documento se convierten a `sp`
 * multiplicando por el tamaño de fuente (p. ej. headline-lg: -0.02em × 22sp = -0.44sp).
 */
val RgbVibeCliTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.44).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.16).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.12.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.66.sp
    )
)

/** Mono 13sp / peso medio / interlineado 20sp (mono-md del sistema de diseño). */
val MonoMd = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp
)

/** Mono 11sp / peso normal / interlineado 17sp (mono-sm del sistema de diseño). */
val MonoSm = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 17.sp,
    letterSpacing = 0.sp
)
