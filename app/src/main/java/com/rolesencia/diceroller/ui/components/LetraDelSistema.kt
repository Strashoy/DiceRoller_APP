package com.rolesencia.diceroller.ui.components

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * La letra que eligió la persona en el teléfono (hasta 200 % en Android). Decisión de Lucas, 13/12:
 *
 * - **Toda la app la sigue hasta 115 %** ([limitarLetra]): pantalla, hojas y menús. El diseño está medido al
 *   milímetro y con más se cortaban textos; con menos, quien la agrandó un poco perdía su ajuste.
 *   Los textos se siguen escribiendo en `sp`: el límite es este número, no cada texto.
 * - Los botones de la pantalla principal, en menos de 360 dp (el Realme, 320), hasta 110 % ([LetraConTope]).
 * - La caja de lo que se lee crece con la letra ([altoMarcador], [altoFilaDados]).
 *
 * Al cambiar [TOPE_LETRA], correr `TextosCortadosTest`: dice qué palabras dejan de entrar.
 */
internal const val TOPE_LETRA = 1.15f
internal const val TOPE_LETRA_BOTONES_ANGOSTA = 1.1f

/** Pone el tope a toda la actividad. Va en `attachBaseContext`, antes de que se lea cualquier recurso. */
internal fun Activity.limitarLetra(base: Context) {
    if (base.resources.configuration.fontScale > TOPE_LETRA)
        applyOverrideConfiguration(Configuration().apply { fontScale = TOPE_LETRA })
}

/** Los textos de [content] siguen la letra del sistema hasta [topeBotones]. Solo para botones. */
@Composable
fun LetraConTope(content: @Composable () -> Unit) {
    val tope = topeBotones(LocalConfiguration.current.screenWidthDp)
    CompositionLocalProvider(LocalDensity provides LocalDensity.current.conTope(tope), content = content)
}

internal fun topeBotones(anchoDp: Int): Float = if (anchoDp < 360) TOPE_LETRA_BOTONES_ANGOSTA else TOPE_LETRA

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

/**
 * Alto de la fila de dados: el espacio de arriba y el de abajo ([ESPACIO_ARRIBA_FILA_DADOS], 20/12), los márgenes de
 * la tarjeta (8), el dado (44) y su número. Los botones de las esquinas sobresalen dentro de ese espacio.
 */
internal fun Density.altoFilaDados(): Dp =
    maxOf(ALTO_FILA_DADOS_MINIMO, ESPACIO_ARRIBA_FILA_DADOS + ESPACIO_ABAJO_FILA_DADOS + 52.dp + altoRenglon(12.sp, RENGLON_DADO))

/** Renglón del número o del tipo debajo del dado. Explícito: el heredado del tema (24 sp) no entra. */
internal val RENGLON_DADO = 16.sp

/** Los altos de diseño, con la letra al 100 %. */
internal val ALTO_MARCADOR_MINIMO = 104.dp
internal val ALTO_FILA_DADOS_MINIMO = 92.dp

/**
 * Para nombres de una palabra en celdas angostas: si la palabra no entra, se achica lo justo (hasta 20 %) en
 * vez de partirse ("Aguamarin-a"). Las que entran quedan en su tamaño. El espacio entre letras va en `em`,
 * para que se achique con la letra.
 */
internal data class SinPartirPalabras(private val tamano: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        val tamanos = (100 downTo 80 step 2).map { tamano * (it / 100f) }
        return tamanos.firstOrNull { prueba ->
            val medida = performLayout(constraints, text, prueba)
            (0 until medida.lineCount).none { renglon ->
                val fin = medida.getLineEnd(renglon)
                fin in 1 until text.length && text[fin - 1].isLetter() && text[fin].isLetter()
            }
        } ?: tamanos.last()
    }
}
