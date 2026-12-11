package com.rolesencia.diceroller.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.ui.theme.PiedraInactiva

/**
 * El botón principal, tallado como una gema (opción C, Lucas, 11/12): facetas con la luz desde la izquierda,
 * igual que los dados, en el color de la torre. Al apretarlo se hunde; deshabilitado (con los dados rodando)
 * pierde el brillo.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BotonGema(
    habilitado: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    etiquetaClick: String,
    etiquetaLongClick: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val acento = LocalAcento.current
    val color by animateColorAsState(if (habilitado) acento else lerp(acento, PiedraInactiva, 0.82f), tween(220), label = "colorGema")
    val tinta by animateColorAsState(if (habilitado) Color.Black else Ivory.copy(alpha = 0.6f), tween(220), label = "tintaGema")
    val brillo by animateFloatAsState(if (habilitado) 1f else 0f, tween(220), label = "brilloGema")

    // Cada toque hace el recorrido entero, aunque sea corto: baja, y recién entonces vuelve.
    val toques = remember { MutableInteractionSource() }
    val hundido = remember { Animatable(0f) }
    LaunchedEffect(toques) {
        toques.interactions.collect {
            when (it) {
                is PressInteraction.Press -> hundido.animateTo(1f, tween(90))
                is PressInteraction.Release, is PressInteraction.Cancel ->
                    hundido.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    Box(
        modifier
            .graphicsLayer {
                val escala = 1f - 0.05f * hundido.value
                scaleX = escala
                scaleY = escala
                translationY = 2.dp.toPx() * hundido.value
            }
            .drawBehind { resplandor(color, brillo * (1f - 0.8f * hundido.value.coerceIn(0f, 1f))) }
            .clip(CutCornerShape(CORTE))
            .combinedClickable(
                interactionSource = toques,
                indication = null,
                enabled = habilitado,
                role = Role.Button,
                onClickLabel = etiquetaClick,
                onLongClickLabel = etiquetaLongClick,
                onLongClick = onLongClick,
                onClick = onClick
            )
            .drawBehind { gema(color, brillo, hundido.value.coerceIn(0f, 1f)) }
            .height(64.dp)
            .widthIn(min = 132.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides tinta) { content() }
    }
}

private val CORTE = 15.dp

/** Los ocho vértices de un rectángulo con las esquinas cortadas, desde arriba a la izquierda y en sentido horario. */
private fun DrawScope.octogono(margen: Float, corte: Float): List<Offset> {
    val x0 = margen; val y0 = margen; val x1 = size.width - margen; val y1 = size.height - margen
    return listOf(
        Offset(x0 + corte, y0), Offset(x1 - corte, y0), Offset(x1, y0 + corte), Offset(x1, y1 - corte),
        Offset(x1 - corte, y1), Offset(x0 + corte, y1), Offset(x0, y1 - corte), Offset(x0, y0 + corte)
    )
}

private fun camino(puntos: List<Offset>) = Path().apply {
    puntos.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

/** Luz del color de la torre alrededor del botón: trazos cada vez más anchos y tenues. */
private fun DrawScope.resplandor(color: Color, fuerza: Float) {
    if (fuerza <= 0.01f) return
    val borde = camino(octogono(0f, CORTE.toPx()))
    for (i in 1..14) drawPath(borde, color.copy(alpha = 0.022f * fuerza), style = Stroke((i * 1.5f).dp.toPx(), join = StrokeJoin.Round))
}

/** Cuánto aclara (+) u oscurece (−) la luz cada faceta del borde, en el orden de [octogono]: viene de arriba a la izquierda. */
private val LUZ_FACETAS = floatArrayOf(0.50f, 0.10f, -0.14f, -0.36f, -0.46f, -0.22f, 0.12f, 0.42f)

private fun tono(color: Color, luz: Float): Color =
    if (luz >= 0f) lerp(color, Color.White, luz) else lerp(color, Color.Black, -luz)

private fun DrawScope.gema(color: Color, brillo: Float, hundido: Float) {
    // Al hundirse el bisel se angosta y la luz se da vuelta a medias: la tapa queda más abajo que el canto.
    val bisel = (9f - 3f * hundido).dp.toPx()
    val corte = CORTE.toPx()
    val afuera = octogono(0f, corte)
    val adentro = octogono(bisel, corte - 2.dp.toPx())
    val intensidad = (0.35f + 0.65f * brillo) * (1f - 1.35f * hundido)
    val tapa = tono(color, -0.13f * hundido)
    // Base del color del canto, para que el suavizado no deje ver el fondo entre faceta y faceta.
    drawPath(camino(afuera), color)
    for (i in 0 until 8) {
        val j = (i + 1) % 8
        drawPath(camino(listOf(afuera[i], afuera[j], adentro[j], adentro[i])), tono(color, LUZ_FACETAS[i] * intensidad))
    }
    drawPath(camino(adentro), tapa)
    // El reflejo: un corte en diagonal sobre la mitad izquierda de la tapa.
    val reflejo = listOf(adentro[0], Offset(size.width * 0.66f, bisel), Offset(size.width * 0.40f, size.height - bisel), adentro[5], adentro[6], adentro[7])
    drawPath(camino(reflejo), Color.White.copy(alpha = 0.20f * brillo * (1f - 0.7f * hundido)))
    val arista = Color.White.copy(alpha = 0.12f + 0.40f * brillo * (1f - 0.6f * hundido))
    for (i in 0 until 8) drawLine(arista, afuera[i], adentro[i], 1.dp.toPx())
    drawPath(camino(adentro), arista, style = Stroke(1.dp.toPx(), join = StrokeJoin.Round))
}
