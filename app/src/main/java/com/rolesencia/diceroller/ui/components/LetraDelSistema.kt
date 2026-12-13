package com.rolesencia.diceroller.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * La letra que eligió la persona en el teléfono (hasta 200 % en Android). Regla de Lucas, 13/12:
 *
 * - **Lo que se lee crece siempre**: el resultado y los números de los dados. Su caja crece con la letra
 *   ([altoMarcador], [altoFilaDados]); con un alto fijo, el texto se corta.
 * - **Los botones de la pantalla principal crecen hasta 130 %** ([LetraConTope]): más grandes no entran
 *   juntos sin achicar la mesa, y se reconocen por el lugar y el ícono. En pantallas de menos de 360 dp
 *   (el Realme, 320) el tope es 110 %: con 130 % se cortaban "Guardar" y "DADOS".
 */
internal const val TOPE_LETRA_BOTONES = 1.3f
internal const val TOPE_LETRA_BOTONES_ANGOSTA = 1.1f

/** Los textos de [content] siguen la letra del sistema hasta [topeBotones]. Solo para botones. */
@Composable
fun LetraConTope(content: @Composable () -> Unit) {
    val tope = topeBotones(LocalConfiguration.current.screenWidthDp)
    CompositionLocalProvider(LocalDensity provides LocalDensity.current.conTope(tope), content = content)
}

internal fun topeBotones(anchoDp: Int): Float = if (anchoDp < 360) TOPE_LETRA_BOTONES_ANGOSTA else TOPE_LETRA_BOTONES

internal fun Density.conTope(tope: Float): Density = if (fontScale > tope) Density(density, tope) else this

/**
 * Alto real de un renglón. Desde Android 14 la letra chica crece más que la grande, así que los sp no se
 * pueden sumar en bloque; y Compose agranda el renglón en proporción a su letra, no por su propio valor.
 */
internal fun Density.altoRenglon(letra: TextUnit, renglon: TextUnit): Dp = letra.toDp() * (renglon.value / letra.value)

/** Alto del marcador: el de diseño, o más si la letra del sistema lo pide. No depende de lo que muestre. */
internal fun Density.altoMarcador(): Dp {
    val detalle = altoRenglon(13.sp, 17.sp)
    val conNumero = altoRenglon(40.sp, 42.sp) + altoRenglon(16.sp, 20.sp) + detalle
    val sinNumero = altoRenglon(17.sp, 21.sp) * 2 + detalle * 2
    val veredictoSolo = altoRenglon(28.sp, 32.sp) + detalle * 2
    return maxOf(ALTO_MARCADOR_MINIMO, 16.dp + maxOf(conNumero, sinNumero, veredictoSolo))
}

/** Alto de la fila de dados: franja del "−" (32), separación (6), márgenes (12), dado (40) y su número. */
internal fun Density.altoFilaDados(): Dp = maxOf(ALTO_FILA_DADOS_MINIMO, 90.dp + altoRenglon(12.sp, RENGLON_DADO))

/** Renglón del número o del tipo debajo del dado. Explícito: el heredado del tema (24 sp) no entra. */
internal val RENGLON_DADO = 16.sp

/** Los altos de diseño, con la letra al 100 %. */
internal val ALTO_MARCADOR_MINIMO = 104.dp
internal val ALTO_FILA_DADOS_MINIMO = 108.dp
