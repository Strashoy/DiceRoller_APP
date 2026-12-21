package com.rolesencia.diceroller.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rolesencia.diceroller.ui.theme.Ivory
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.ui.theme.LocalAcento

/** Alto del renglón del «+1» (explícito: el del tema, 24 sp, lo alejaba del círculo de la cantidad). */
internal val ALTO_MAS_MENOS_UNO = 14.dp

/** Cuánto dura el «+1» o el «−1». */
private const val DURACION_MAS_UNO = 450

/**
 * «+1» al sumar un dado y «−1» al quitarlo (decisión de Lucas, 20/12): sube un poco y se desvanece. Confirma el cambio,
 * sobre todo si se tocó sin querer. En una ráfaga se reinicia con cada dado. [subida] es cuánto sube.
 */
@Composable
internal fun MasMenosUno(cantidad: Int, modifier: Modifier = Modifier, subida: Dp = 4.dp) {
    val avance = remember { Animatable(1f) }   // 1 = terminado (no se ve)
    var previa by remember { mutableIntStateOf(cantidad) }
    var signo by remember { mutableStateOf("+1") }
    LaunchedEffect(cantidad) {
        val cambio = cantidad - previa
        previa = cantidad
        if (cambio != 0) {
            signo = if (cambio > 0) "+1" else "−1"
            avance.snapTo(0f)
            avance.animateTo(1f, tween(DURACION_MAS_UNO, easing = LinearOutSlowInEasing))
        }
    }
    if (avance.value < 1f) {
        Text(
            signo,
            color = if (signo == "+1") LocalAcento.current else Ivory,
            fontSize = 13.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            softWrap = false,
            // TalkBack ya anuncia la cantidad nueva: el «+1» es solo para la vista.
            modifier = modifier
                .clearAndSetSemantics { }
                .graphicsLayer {
                    translationY = -subida.toPx() * avance.value
                    alpha = 1f - avance.value * avance.value
                }
        )
    }
}

/** El círculo de la cantidad da un saltito cuando [cantidad] cambia: crece al sumar, se achica al quitar (20/12). */
internal fun Modifier.saltoAlCambiar(cantidad: Int): Modifier = composed {
    val escala = remember { Animatable(1f) }
    var previa by remember { mutableIntStateOf(cantidad) }
    LaunchedEffect(cantidad) {
        val cambio = cantidad - previa
        previa = cantidad
        if (cambio != 0) {
            escala.snapTo(if (cambio > 0) 1.3f else 0.75f)
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    graphicsLayer { scaleX = escala.value; scaleY = escala.value }
}
