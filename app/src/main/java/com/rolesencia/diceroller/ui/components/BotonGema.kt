package com.rolesencia.diceroller.ui.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.ui.theme.PiedraInactiva
import kotlinx.coroutines.delay

/**
 * El botón principal: una gema del color de la torre montada en un engaste de metal (Lucas, 11/12).
 *
 * La tabla (la cara de arriba) es más clara que las facetas, para que las letras negras no queden sobre un
 * tono que tira a negro. En vez de un halo afuera, la luz de la gema rebota en el metal del aro.
 *
 * El aro no se mueve nunca y la luz viene siempre de arriba a la izquierda, como en los dados: es contra esa
 * referencia quieta que se nota cuánto baja la gema. Suelta sobresale y le hace sombra al aro; apretada queda
 * en el fondo, tapada por el borde de abajo y a la sombra del de arriba. Con [trabado] (la mesa ocupada) se
 * queda abajo y salta al soltarse.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BotonGema(
    habilitado: Boolean,
    trabado: Boolean,
    texto: String,
    textoTrabado: String,
    subtitulo: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    etiquetaClick: String,
    etiquetaLongClick: String,
    modifier: Modifier = Modifier
) {
    val acento = LocalAcento.current
    // Una sola animación para ida y vuelta: 0 lista, 1 trabada. El texto se funde ("LANZAR" negro en
    // "Rodando…" claro y al revés), la gema se oscurece y se apaga la luz del aro, todo junto (Lucas, 11/12).
    val trabada by animateFloatAsState(if (trabado) 1f else 0f, tween(CAMBIO_MS), label = "gemaTrabada")
    // Sin dados en la mesa: apagada y quieta.
    val apagada by animateFloatAsState(if (!habilitado && !trabado) 1f else 0f, tween(CAMBIO_MS), label = "gemaApagada")
    val color = lerp(lerp(acento, Color.Black, 0.40f * trabada), lerp(acento, PiedraInactiva, 0.82f), apagada)
    val tinta = lerp(Color.Black, Ivory.copy(alpha = 0.6f), apagada)
    val brillo = (1f - trabada) * (1f - apagada)

    // Un toque corto igual llega al fondo: el dedo se da por levantado recién cuando la gema terminó de bajar.
    val toques = remember { MutableInteractionSource() }
    var dedo by remember { mutableStateOf(false) }
    LaunchedEffect(toques) {
        toques.interactions.collect {
            when (it) {
                is PressInteraction.Press -> dedo = true
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    delay(BAJADA_MS + 30L)
                    dedo = false
                }
            }
        }
    }
    val abajo = dedo || trabado
    val hundido = remember { Animatable(if (abajo) 1f else 0f) }
    LaunchedEffect(abajo) {
        if (abajo) hundido.animateTo(1f, tween(BAJADA_MS))
        else hundido.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }

    Box(
        modifier
            .drawBehind {
                engaste(acento)
                luzEnElAro(acento, brillo * (1f - 0.55f * hundido.value.coerceIn(0f, 1f)), hundido.value.coerceIn(-0.15f, 1f))
                gemaEngastada(acento, color, brillo, hundido.value.coerceIn(-0.15f, 1f))
            }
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
            .height(64.dp)
            .widthIn(min = 132.dp),
        contentAlignment = Alignment.Center
    ) {
        // El texto va tallado en la gema: baja y se aleja con ella. Los dos rótulos ocupan el mismo lugar,
        // así el botón no cambia de ancho al fundirse uno en otro.
        Box(
            Modifier.graphicsLayer {
                val h = hundido.value.coerceIn(-0.15f, 1f)
                val escala = 0.95f - 0.05f * h
                scaleX = escala
                scaleY = escala
                translationY = desplazamiento(h) + 0.35f.dp.toPx()
            },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .graphicsLayer { alpha = 1f - trabada }
                    .then(if (trabado) Modifier.clearAndSetSemantics { } else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Con subtítulo, las dos líneas van juntas: con el interlineado normal el título pisa la faceta de arriba.
                Text(
                    texto, color = tinta, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1,
                    lineHeight = if (subtitulo != null) 20.sp else TextUnit.Unspecified
                )
                // Sube un poco: así el bloque de las dos líneas queda con el mismo aire arriba y abajo en la cara.
                if (subtitulo != null) Text(
                    subtitulo, color = tinta, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.offset(y = (-1.5).dp)
                )
            }
            Text(
                textoTrabado,
                color = TintaTrabada,
                fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .graphicsLayer { alpha = trabada }
                    .then(if (trabado) Modifier else Modifier.clearAndSetSemantics { })
            )
        }
    }
}

private const val CAMBIO_MS = 220
private const val BAJADA_MS = 90
private const val TABLA_CLARA = 0.30f
private val CORTE = 15.dp
/** La tinta de "Rodando…" sobre la gema oscurecida. */
internal val TintaTrabada = Color(0xFFFAECD6)
private val Metal = Color(0xFF2E323C)

/** Cuánto sobresale del aro la gema suelta, y cuánto baja del aro apretada. */
private val SOBRESALE = 6.2f.dp
private val FONDO = 5.8f.dp

private fun Density.desplazamiento(hundido: Float): Float = -SOBRESALE.toPx() + (SOBRESALE + FONDO).toPx() * hundido

/** Los ocho vértices de [r] con las esquinas cortadas, desde arriba a la izquierda y en sentido horario. */
private fun octogono(r: Rect, corte: Float): List<Offset> = listOf(
    Offset(r.left + corte, r.top), Offset(r.right - corte, r.top), Offset(r.right, r.top + corte), Offset(r.right, r.bottom - corte),
    Offset(r.right - corte, r.bottom), Offset(r.left + corte, r.bottom), Offset(r.left, r.bottom - corte), Offset(r.left, r.top + corte)
)

private fun camino(puntos: List<Offset>) = Path().apply {
    puntos.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

/** El borde de afuera del aro: se asoma un poco del área del botón. */
private fun DrawScope.aro(): List<Offset> =
    octogono(Rect(-3.5f.dp.toPx(), -1.dp.toPx(), size.width + 3.5f.dp.toPx(), size.height + 2.7f.dp.toPx()), 17.dp.toPx())

private fun DrawScope.rectHueco() = Rect(2.7f.dp.toPx(), 5.2f.dp.toPx(), size.width - 2.7f.dp.toPx(), size.height - 3.5f.dp.toPx())

private fun DrawScope.corteHueco() = 13.8f.dp.toPx()

/**
 * La luz de la gema sobre el metal: nace del contorno de la gema (con sus paredes, si sobresale) y se apaga
 * hacia afuera. Se dibuja antes que la gema, que tapa la mitad de adentro, y nada sale del aro.
 */
private fun DrawScope.luzEnElAro(acento: Color, fuerza: Float, hundido: Float) {
    if (fuerza <= 0.01f) return
    val g = rectGema(hundido)
    val alto = (-desplazamiento(hundido)).coerceAtLeast(0f)
    val contorno = camino(octogono(Rect(g.left, g.top, g.right, g.bottom + alto), corteHueco()))
    val luz = lerp(acento, Color.White, 0.2f)
    clipPath(camino(aro())) {
        for (i in 1..24) drawPath(contorno, luz.copy(alpha = 0.062f * fuerza), style = Stroke((i * 0.65f).dp.toPx(), join = StrokeJoin.Round))
    }
}

/** Dónde está la cara de arriba de la gema: sube o baja con [hundido] y, más lejos, se achica. */
private fun DrawScope.rectGema(hundido: Float): Rect {
    val rHueco = rectHueco()
    val y = desplazamiento(hundido)
    val h = hundido.coerceIn(0f, 1f)
    val mx = 0.45f.dp.toPx() + size.width * 0.03f * h
    val my = 0.45f.dp.toPx() + rHueco.height * 0.015f * h
    return Rect(rHueco.left + mx, rHueco.top + my + y, rHueco.right - mx, rHueco.bottom - my + y)
}

/** Cuánto aclara (+) u oscurece (−) la luz cada faceta, en el orden de [octogono]: viene de arriba a la izquierda. */
private val LUZ_FACETAS = floatArrayOf(0.50f, 0.10f, -0.14f, -0.36f, -0.46f, -0.22f, 0.12f, 0.42f)

/** Lo mismo para las paredes de la gema que sobresale; las tres de arriba no se ven. */
private val LUZ_PAREDES = mapOf(2 to -0.40f, 3 to -0.58f, 4 to -0.66f, 5 to -0.50f, 6 to -0.28f)

private fun tono(color: Color, luz: Float): Color =
    if (luz >= 0f) lerp(color, Color.White, luz) else lerp(color, Color.Black, -luz)

/** Las ocho caras entre dos octógonos. */
private fun DrawScope.facetas(afuera: List<Offset>, adentro: List<Offset>, color: Color, intensidad: Float) {
    for (i in 0 until 8) {
        val j = (i + 1) % 8
        drawPath(camino(listOf(afuera[i], afuera[j], adentro[j], adentro[i])), tono(color, LUZ_FACETAS[i] * intensidad))
    }
}

/** El aro de metal y el pozo. No depende de la animación: es la referencia quieta. */
private fun DrawScope.engaste(acento: Color) {
    val metal = lerp(Metal, acento, 0.16f)
    val afuera = aro()
    val hueco = octogono(rectHueco(), corteHueco())
    drawPath(camino(afuera), metal)
    facetas(afuera, hueco, metal, 0.8f)
    drawPath(camino(afuera), tono(metal, 0.35f), style = Stroke(1.dp.toPx(), join = StrokeJoin.Round))
    drawPath(camino(hueco), lerp(Color.Black, acento, 0.10f))
}

private fun DrawScope.gemaEngastada(acento: Color, color: Color, brillo: Float, hundido: Float) {
    val hueco = octogono(rectHueco(), corteHueco())
    val y = desplazamiento(hundido)
    val r = rectGema(hundido)

    if (y < 0f) {
        sombraSobreElAro(r, -y)
        paredes(r, -y, color)
        tapa(r, color, brillo)
        return
    }
    val fondo = y / FONDO.toPx()
    clipPath(camino(hueco)) {
        tapa(r, tono(color, -0.12f * fondo), brillo)
        // La sombra del borde: cae desde arriba a la izquierda, sobre el pozo y sobre la gema.
        translate(1.5f.dp.toPx(), 3.5f.dp.toPx()) {
            val borde = camino(hueco)
            for (i in 1..8) drawPath(borde, Color.Black.copy(alpha = 0.11f * fondo), style = Stroke((i * 1.9f).dp.toPx(), join = StrokeJoin.Miter))
        }
    }
    // El filo del borde de abajo, que queda por delante de la gema.
    val filo = tono(lerp(Metal, acento, 0.16f), 0.5f).copy(alpha = fondo)
    for (i in 2..5) drawLine(filo, hueco[i], hueco[i + 1], 1.3f.dp.toPx(), StrokeCap.Round)
}

private fun DrawScope.sombraSobreElAro(r: Rect, alto: Float) {
    val fuerza = alto / SOBRESALE.toPx()
    val base = Rect(r.left + 1.dp.toPx(), r.top + alto + 1.dp.toPx(), r.right + 1.dp.toPx(), r.bottom + alto + 1.5f.dp.toPx())
    for (i in 0..4) drawPath(camino(octogono(base.inflate((i * 0.8f).dp.toPx()), corteHueco())), Color.Black.copy(alpha = 0.16f * fuerza))
}

private fun DrawScope.paredes(r: Rect, alto: Float, color: Color) {
    val arriba = octogono(r, corteHueco())
    val abajo = arriba.map { it + Offset(0f, alto) }
    for ((i, luz) in LUZ_PAREDES) {
        val j = (i + 1) % 8
        drawPath(camino(listOf(arriba[i], arriba[j], abajo[j], abajo[i])), tono(color, luz))
    }
}

/** La cara de arriba de la gema, tallada. */
private fun DrawScope.tapa(r: Rect, color: Color, brillo: Float) {
    val bisel = 8.dp.toPx()
    val afuera = octogono(r, corteHueco())
    val rTabla = r.deflate(bisel)
    val corte = corteHueco() - 2.dp.toPx()
    val tabla = octogono(rTabla, corte)
    // Base del mismo color, para que el suavizado no deje ver el fondo entre faceta y faceta.
    drawPath(camino(afuera), color)
    facetas(afuera, tabla, color, 0.45f + 0.55f * brillo)
    val arista = Color.White.copy(alpha = 0.15f + 0.35f * brillo)
    for (i in 0 until 8) drawLine(arista, afuera[i], tabla[i], 1.dp.toPx())
    // La tabla, más clara que las facetas, con un filo oscuro: más marcado abajo a la derecha, lejos de la luz.
    val pTabla = camino(tabla)
    drawPath(pTabla, lerp(color, Color.White, TABLA_CLARA))
    val d = 0.7f.dp.toPx()
    clipPath(pTabla) {
        translate(d * 0.5f, d * 0.5f) { drawPath(pTabla, tono(color, -0.25f).copy(alpha = 0.7f), style = Stroke(2 * d)) }
        translate(-d * 0.5f, -d * 0.5f) { drawPath(pTabla, tono(color, -0.45f).copy(alpha = 0.9f), style = Stroke(2 * d)) }
    }
    // El reflejo: un corte en diagonal sobre la mitad izquierda de la tabla.
    val reflejo = listOf(tabla[0], Offset(r.left + r.width * 0.64f, rTabla.top), Offset(r.left + r.width * 0.40f, rTabla.bottom), tabla[5], tabla[6], tabla[7])
    drawPath(camino(reflejo), Color.White.copy(alpha = 0.12f * brillo))
}
