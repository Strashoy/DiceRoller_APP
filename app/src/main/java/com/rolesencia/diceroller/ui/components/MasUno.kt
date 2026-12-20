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
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.ui.theme.LocalAcento

/** Cuánto dura el «+1» que sube al sumar un dado. */
private const val DURACION_MAS_UNO = 450

/**
 * «+1» que sube desde el dado y se desvanece cada vez que [cantidad] crece (decisión de Lucas, 20/12): confirma la
 * suma, sobre todo si se tocó sin querer. En una ráfaga se reinicia con cada dado. Al bajar no hace nada.
 */
@Composable
internal fun MasUno(cantidad: Int, modifier: Modifier = Modifier) {
    val avance = remember { Animatable(1f) }   // 1 = terminado (no se ve)
    var previa by remember { mutableIntStateOf(cantidad) }
    LaunchedEffect(cantidad) {
        val crecio = cantidad > previa
        previa = cantidad
        if (crecio) {
            avance.snapTo(0f)
            avance.animateTo(1f, tween(DURACION_MAS_UNO, easing = LinearOutSlowInEasing))
        }
    }
    if (avance.value < 1f) {
        Text(
            "+1",
            color = LocalAcento.current,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            // TalkBack ya anuncia la cantidad nueva: el «+1» es solo para la vista.
            modifier = modifier
                .clearAndSetSemantics { }
                .graphicsLayer {
                    translationY = -20.dp.toPx() * avance.value
                    alpha = 1f - avance.value * avance.value
                }
        )
    }
}

/** El círculo de la cantidad da un saltito cuando [cantidad] crece (20/12). */
internal fun Modifier.saltoAlCrecer(cantidad: Int): Modifier = composed {
    val escala = remember { Animatable(1f) }
    var previa by remember { mutableIntStateOf(cantidad) }
    LaunchedEffect(cantidad) {
        val crecio = cantidad > previa
        previa = cantidad
        if (crecio) {
            escala.snapTo(1.3f)
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    graphicsLayer { scaleX = escala.value; scaleY = escala.value }
}
