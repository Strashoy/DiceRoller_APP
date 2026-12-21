package com.rolesencia.diceroller.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.ui.mesa3d.siluetaIcono
import com.rolesencia.diceroller.ui.theme.FondoQuitar
import com.rolesencia.diceroller.ui.theme.GrisContorno
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento

/**
 * La franja con el "−" que asoma de atrás del dado en el panel Dados (idea de Lucas, 11/12): sale cuando hay
 * al menos uno y se guarda al quitar el último. Solo dibuja; el toque lo pone el panel. Con [mas] dibuja el «+»
 * del otro lado, siempre a la vista (20/12): avisa que tocar el dado suma.
 *
 * No pasa por atrás del dado: se recorta con su silueta, porque detrás de una skin traslúcida se vería el
 * borde cortado. El lienzo ocupa el ancho del panel, con el dado de lado [ladoDado] en el centro.
 */
@Composable
internal fun FranjaQuitar(
    visible: Boolean, tipo: TipoDado, ladoDado: Dp, haciaLaDerecha: Boolean,
    modifier: Modifier = Modifier,
    /** Cuánto está corrido el dado respecto del centro. */
    corrimiento: Dp = 0.dp,
    /** La franja del «+», espejo exacto de la del «−» del otro lado del dado (decisión de Lucas, 20/12). */
    mas: Boolean = false
) {
    val salida by animateFloatAsState(if (visible) 1f else 0f, tween(220), label = "franjaQuitar")
    val acento = LocalAcento.current
    Canvas(modifier) {
        if (salida <= 0f) return@Canvas
        val lado = ladoDado.toPx()
        val centro = Offset(size.width / 2f, size.height / 2f)
        val silueta = siluetaIcono(tipo, Size(lado, lado), Offset(centro.x - lado / 2f + corrimiento.toPx(), centro.y - lado / 2f))
        val alto = ALTO_FRANJA.toPx()
        val trazo = 2.dp.toPx()
        // Cuánto se aleja la punta del centro del dado: guardada queda entera detrás de él. El dado va corrido
        // [corrimiento] a la derecha: queda más cerca de la franja de ese lado y más lejos de la otra. El «+» se corre
        // el doble, y un poco más: entre los dos círculos, el de más aire hasta el dado es el «+» (Lucas, 21/12; antes
        // eran 10 px contra 17 en el A33). La punta nunca queda a menos de [MARGEN_MINIMO] del borde.
        val signo = if (haciaLaDerecha) 1f else -1f
        val compensa = if (mas) signo * 2f * corrimiento.toPx() + AIRE_EXTRA_MAS.toPx() else 0f
        val largo = minOf(centro.x - MARGEN_FRANJA.toPx() + compensa, centro.x - MARGEN_MINIMO.toPx())
        val corrida = (1f - salida) * largo
        fun x(desdeElCentro: Float) = centro.x + signo * (desdeElCentro - corrida)

        clipRect(
            left = if (haciaLaDerecha) centro.x else 0f,
            right = if (haciaLaDerecha) size.width else centro.x
        ) {
            clipPath(silueta, ClipOp.Difference) {
                // La cola de la franja sigue más allá del centro (ahí no se ve), para que no asome su cierre.
                val punta = x(largo - trazo / 2f)
                val cola = x(-alto)
                val esquina = Offset(minOf(punta, cola), centro.y - alto / 2f + trazo / 2f)
                val medida = Size(kotlin.math.abs(punta - cola), alto - trazo)
                val radio = CornerRadius(10.dp.toPx())
                drawRoundRect(Color.Black.copy(alpha = 0.35f), esquina, medida, radio)
                drawRoundRect(acento, esquina, medida, radio, style = Stroke(trazo))
                val boton = Offset(x(largo - alto / 2f), centro.y)
                drawCircle(FondoQuitar, 11.dp.toPx(), boton)
                drawCircle(GrisContorno, 10.5.dp.toPx(), boton, style = Stroke(1.dp.toPx()))
                val medio = 3.5.dp.toPx()
                drawLine(Ivory, boton - Offset(medio, 0f), boton + Offset(medio, 0f), 2.dp.toPx(), StrokeCap.Round)
                if (mas) drawLine(Ivory, boton - Offset(0f, medio), boton + Offset(0f, medio), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

private val ALTO_FRANJA = 32.dp
private val MARGEN_FRANJA = 10.dp
/** Lo más cerca del borde que puede quedar la punta de una franja. */
private val MARGEN_MINIMO = 4.dp
/**
 * Aire de más del «+» hasta el dado respecto del «−». Con el corrimiento compensado quedaba 1-1,3 dp más cerca
 * (perspectiva del dado; medido en el A33 y el Realme, 21/12): 1,5 dp lo deja apenas por encima.
 */
private val AIRE_EXTRA_MAS = 1.5.dp
