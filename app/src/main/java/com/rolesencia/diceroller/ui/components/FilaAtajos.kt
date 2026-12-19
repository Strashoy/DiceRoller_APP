package com.rolesencia.diceroller.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.rolesencia.diceroller.ui.texto.notacionVisible
import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.historial.IndicioHistorial
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento

/**
 * Atajos en la franja del pulgar, encima de los dados: lo que se repite durante una partida queda a
 * **un toque** y sin estirar la mano.
 *
 * - **Historial** siempre primero y en el mismo lugar (antes era un ícono arriba de todo).
 * - Las **tiradas guardadas** ("Espada larga"): tocar una la carga y la lanza.
 * - El botón **↻**: alterna con la tirada anterior del mismo sistema, sin lanzar.
 * - Si todavía no hay ninguna guardada, un atajo que lleva a guardar la mesa actual.
 *
 * Tocar un atajo lanza de inmediato, igual que "Otra vez" y "Lanzar" en la hoja del historial.
 */
@Composable
fun FilaAtajos(
    guardadas: List<TiradaGuardada>,
    habilitado: Boolean,
    onHistorial: () -> Unit,
    /** Cuántas tiradas hay en el historial (el contador del chip). */
    tiradasEnHistorial: Int,
    /** La persona todavía no abrió el historial: el chip se resalta hasta que lo haga. */
    resaltarHistorial: Boolean,
    onGuardar: () -> Unit,
    onLanzarGuardada: (TiradaGuardada) -> Unit,
    /** Botón ↻: hay otra tirada del mismo sistema a la que volver. */
    puedeAlternar: Boolean,
    onAlternar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val estadoFila = rememberLazyListState()
    val colores = AssistChipDefaults.assistChipColors(
        containerColor = Color.Black.copy(alpha = 0.5f),
        labelColor = Ivory,
        leadingIconContentColor = Ivory,
        disabledContainerColor = Color.Black.copy(alpha = 0.3f),
        disabledLabelColor = Ivory.copy(alpha = 0.45f),
        disabledLeadingIconContentColor = Ivory.copy(alpha = 0.45f)
    )
    val acento = LocalAcento.current
    val historial: @Composable () -> Unit = {
        val contador = IndicioHistorial.contador(tiradasEnHistorial)
        // Mientras no lo abrió, el contador late y el borde toma el acento: "acá queda todo".
        // La animación solo existe mientras late (19/12): antes corría siempre y obligaba a redibujar
        // la pantalla entera, mesa incluida, 60 veces por segundo aunque no hubiera nada que mostrar.
        // Se lee dentro de graphicsLayer: cambia la transparencia sin recomponer.
        val latiendo = resaltarHistorial && habilitado && contador != null
        val latido = if (!latiendo) null else rememberInfiniteTransition(label = "latidoHistorial").animateFloat(
            initialValue = 1f, targetValue = 0.35f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "latido"
        )
        val descHistorial = if (contador != null) stringResource(R.string.ui_desc_historial_n, contador) else stringResource(R.string.ui_desc_historial)
        AssistChip(
            onClick = onHistorial,
            enabled = habilitado,
            label = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_historial), fontWeight = FontWeight.SemiBold)
                    if (contador != null) {
                        Box(
                            Modifier
                                .padding(start = 8.dp)
                                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                .graphicsLayer {
                                    // Igual que .alpha(): recorta solo cuando no es opaco.
                                    val valor = latido?.value ?: 1f
                                    alpha = valor
                                    clip = valor != 1f
                                }
                                .background(acento, CircleShape)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(contador, color = Color.Black, fontWeight = FontWeight.Bold, style = estiloCentradoEnCirculo(12.sp)) }
                    }
                }
            },
            // El ícono en el acento, como la ★ de Guardar (Lucas, 11/12).
            leadingIcon = { Icon(painterResource(R.drawable.ic_historial), contentDescription = null, tint = if (habilitado) acento else Ivory.copy(alpha = 0.45f), modifier = Modifier.size(18.dp)) },
            colors = colores,
            border = if (resaltarHistorial) AssistChipDefaults.assistChipBorder(habilitado, borderColor = acento, borderWidth = 2.dp)
            else AssistChipDefaults.assistChipBorder(habilitado, borderColor = Ivory.copy(alpha = 0.25f)),
            modifier = Modifier.semantics {
                contentDescription = descHistorial
            }
        )
    }
    val alternar: @Composable () -> Unit = {
        val activo = habilitado && puedeAlternar
        val descAlternar = stringResource(R.string.ui_alternar)
        // 40 dp de ancho (no 48): con 48 no entraban Historial, ↻ y Guardar en 320 dp. La zona táctil
        // es de 40 × 48: la caja ocupa todo el alto de la fila y el dibujo es de 32.
        Box(
            Modifier
                .size(width = 40.dp, height = ALTO_ATAJOS)
                .clickable(enabled = activo, onClick = onAlternar)
                .semantics { contentDescription = descAlternar },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(width = 40.dp, height = 32.dp)
                    .background(Color(0xFF080A0E).copy(alpha = if (activo) 0.85f else 0.45f), RoundedCornerShape(8.dp))
                    // C3 (11/12): borde y signo del acento, como el resto de los controles.
                    .border(BorderStroke(1.dp, acento.copy(alpha = if (activo) 0.78f else 0.25f)), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Marfil (Lucas, 11/12): el símbolo solo, sin texto que lo acompañe, va en blanco. Es un vector
                // centrado: el carácter «↻» venía de otra fuente y quedaba por debajo de la línea media.
                Icon(painterResource(R.drawable.ic_alternar), contentDescription = null, tint = Ivory.copy(alpha = if (activo) 1f else 0.35f), modifier = Modifier.size(20.dp))
            }
        }
    }
    val guardar: @Composable (Modifier) -> Unit = { margen ->
        val descGuardar = stringResource(R.string.ui_guardar_esta_tirada)
        // "★ Guardar": siempre visible, borde del acento como las guardadas. Con texto desde el 03/12:
        // la ★ sola no se entendía (NN/g: los íconos llevan etiqueta visible). 48 dp de zona táctil.
        Surface(
            onClick = onGuardar,
            enabled = habilitado,
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = if (habilitado) 0.5f else 0.3f),
            border = BorderStroke(1.dp, acento.copy(alpha = if (habilitado) 0.7f else 0.25f)),
            modifier = Modifier
                // Relleno interno de 8 (no 12): si no, Historial, ↻ y Guardar no entraban juntos en 320 dp (11/12).
                .then(margen)
                .minimumInteractiveComponentSize()
                .height(32.dp)
                .semantics { contentDescription = descGuardar }
        ) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("★", color = if (habilitado) acento else Ivory.copy(alpha = 0.45f), fontSize = 15.sp)
                Text(
                    stringResource(R.string.ui_guardar),
                    color = if (habilitado) Ivory else Ivory.copy(alpha = 0.45f),
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
    // Sin tiradas guardadas (lo habitual): Historial, ↻ y Guardar repartidos con el mismo aire entre
    // sí (Lucas, 11/12). Antes ↻ iba pegado a Historial y todo el sobrante quedaba antes de Guardar.
    if (guardadas.isEmpty()) {
        Row(
            modifier.fillMaxWidth().height(ALTO_ATAJOS).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            historial()
            alternar()
            guardar(Modifier)
        }
        return
    }
    // La fila desliza; la ★ de guardar queda fija a la derecha, fuera de la fila, así nunca se va de
    // pantalla ni la pisan los atajos (antes era el último ítem y con historial quedaba escondida).
    Row(
        modifier.fillMaxWidth().height(ALTO_ATAJOS),
        verticalAlignment = Alignment.CenterVertically
    ) {
    LazyRow(
        Modifier
            .weight(1f)
            .height(ALTO_ATAJOS)
            // Degradado en el borde derecho mientras quedan atajos a la derecha: el que asoma se lee
            // como "sigue", no como un corte. Al llegar al final desaparece.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (estadoFila.canScrollForward) {
                    val ancho = BORDE_DEGRADADO.toPx()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Black, Color.Transparent),
                            startX = size.width - ancho, endX = size.width
                        ),
                        topLeft = Offset(size.width - ancho, 0f),
                        size = Size(ancho, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
            },
        state = estadoFila,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        // Sin relleno al final: el aire hasta la ★ lo pone la ★ (8 dp, igual que entre atajos).
        contentPadding = PaddingValues(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "historial") { historial() }
        // ↻ (11/12): alterna con la tirada anterior, sin lanzar. Va segundo para que nunca se vaya de
        // pantalla aunque haya muchas guardadas.
        item(key = "alternar") { alternar() }
        // Las guardadas llevan el borde del acento del ambiente: son "las mías".
        items(guardadas, key = { "g:" + it.nombre }) { tirada ->
            ChipGuardada(tirada.nombre, habilitado, acento, onClick = { onLanzarGuardada(tirada) })
        }
    }
        // 8 dp de aire a la izquierda, igual que entre atajos.
        guardar(Modifier.padding(start = 8.dp, end = 16.dp))
    }
}

/** Alto de la fila: 48 dp de zona táctil, aunque el atajo se vea de 32. */
private val ALTO_ATAJOS = 48.dp

/** Ancho del degradado que avisa que la fila sigue a la derecha. */
private val BORDE_DEGRADADO = 24.dp

/**
 * Atajo de una tirada guardada. El nombre cabe en hasta ~28 letras; si aun así se corta, mantenerlo
 * apretado lo muestra completo (un chip de Material no tiene toque largo, por eso es propio).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChipGuardada(nombre: String, habilitado: Boolean, acento: Color, onClick: () -> Unit) {
    val contexto = LocalContext.current
    val descLanzar = stringResource(R.string.ui_lanzar_x, nombre)
    val tinta = if (habilitado) Ivory else Ivory.copy(alpha = 0.45f)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = if (habilitado) 0.5f else 0.3f),
        border = BorderStroke(1.dp, acento.copy(alpha = if (habilitado) 0.7f else 0.25f)),
        modifier = Modifier
            .widthIn(max = 232.dp)
            .minimumInteractiveComponentSize()   // 48 dp de zona táctil, como los demás chips
            .height(32.dp)
            .semantics { contentDescription = descLanzar }
            .combinedClickable(
                enabled = habilitado,
                onClick = onClick,
                onLongClick = { Toast.makeText(contexto, nombre, Toast.LENGTH_SHORT).show() }
            )
    ) {
        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(nombre, color = tinta, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}
