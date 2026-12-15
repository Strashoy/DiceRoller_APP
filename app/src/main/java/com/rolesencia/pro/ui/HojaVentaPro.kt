package com.rolesencia.pro.ui

import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Un beneficio contado como lo que se vive con la app, no como una función. */
data class BeneficioPro(
    val titulo: String,
    /** Gate Visual punto 8: 3 beneficios de 6 palabras o menos, con ícono. El detalle es opcional. */
    val icono: ImageVector? = null,
    val detalle: String? = null
)

/**
 * El contenido de la hoja de venta. Cada app arma el suyo; el orden lo pone el kit (investigación del
 * 29/11): título que promete un resultado → qué se tocó → beneficios → precio con ancla →
 * tranquilidad (pago único) → botón → por qué apoyar → salidas.
 */
data class OfertaPro(
    val etiqueta: String,
    val titulo: String,
    /** Nombra lo que se tocó: "Desbloqueá {…} y todo lo Pro." */
    val bajada: String,
    val beneficios: List<BeneficioPro>,
    /** "Pago único. Sin suscripción…": lo que tranquiliza antes del botón. */
    val tranquilidad: String,
    /** Por qué apoyar, sin prometer contenido futuro. null = no se muestra. */
    val porQue: String? = null,
    val comprar: String = "Comprar Pro",
    val ahoraNo: String = "Ahora no",
    val restaurar: String = "¿Ya lo compraste? Restaurar",
    val etiquetaDescuento: String? = null,
    val cargandoPrecio: String = "Cargando precio…",
    /** Aviso de que la hoja sigue abajo (se ve mientras queda contenido por scrollear). */
    val masAbajo: String = "Deslizá para ver más",
    val pagoPendiente: String = "Pago en proceso…",
    val ayudaPendiente: String = "Cuando Google lo confirme, el Pro se activa solo.",
    val sinProducto: String = "No disponible por ahora",
    /** Qué hacer cuando la tienda no responde (15/12): la pantalla que cobra no puede ser un cuadro gris. */
    val sinProductoDetalle: String? = null,
    val reintentar: String = "Reintentar"
)

/** Sin precio después de esta espera, la hoja deja de decir "Cargando…" y explica qué pasa. */
private const val ESPERA_PRECIO_MS = 8_000L

/**
 * Hoja de venta Pro: se abre **entera** y solo cuando se pide ("Ver Pro"). Es una ventana de venta y
 * necesita espacio (Dado Dice, 29/11).
 *
 * @param precio el de la tienda (`formattedPrice`); null mientras no está → el botón queda apagado.
 * @param precioSinDescuento precio normal tachado; solo si la tienda devuelve una oferta.
 * @param onRestaurar null oculta "Restaurar" (por ejemplo, antes de tener Billing).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaVentaPro(
    oferta: OfertaPro,
    precio: String?,
    onComprar: () -> Unit,
    onRestaurar: (() -> Unit)?,
    onCerrar: () -> Unit,
    precioSinDescuento: String? = null,
    /** Hay un pago pendiente: el botón se apaga y se explica. */
    pendiente: Boolean = false,
    /** La tienda respondió que el producto no está: en vez de "Cargando precio…", se dice. */
    sinProducto: Boolean = false,
    /**
     * Respuesta de la tienda mientras la hoja está abierta (error, restaurar sin compra, pago
     * pendiente). Va adentro de la hoja: un aviso de la pantalla quedaría tapado por ella.
     */
    mensaje: String? = null,
    /** Vuelve a pedirle el precio a la tienda. null = sin botón "Reintentar" (queda el de comprar apagado). */
    onReintentar: (() -> Unit)? = null,
    /** Imagen de la app arriba de la oferta (el objeto propio de la marca). */
    cabecera: (@Composable () -> Unit)? = null
) {
    val c = coloresPro()
    // La tienda no responde: dijo que no hay producto (y no se reintentó todavía) o pasó la espera sin precio.
    var intento by remember { mutableIntStateOf(0) }
    var esperaVencida by remember { mutableStateOf(false) }
    LaunchedEffect(precio, intento) {
        esperaVencida = false
        if (precio == null) { delay(ESPERA_PRECIO_MS); esperaVencida = true }
    }
    val sinRespuesta = onReintentar != null && precio == null && !pendiente && (esperaVencida || (sinProducto && intento == 0))
    val desplazamiento = rememberScrollState()
    val fondo = MaterialTheme.colorScheme.surfaceVariant
    HojaInferior(
        onCerrar,
        // Gate Visual punto 8: borde biselado. Una línea de luz del acento en el canto de arriba, como el
        // bisel de un instrumento. Va en el lugar de la manija (lo único que está en el borde de la hoja).
        manija = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .fillMaxWidth(0.88f)
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(c.acento.copy(alpha = 0f), c.acento.copy(alpha = 0.6f), c.acento.copy(alpha = 0f))))
                )
                BottomSheetDefaults.DragHandle()
            }
        }
    ) {
        // Arriba scrollea la oferta; abajo, fijos, el precio, la tranquilidad y "Comprar" (revisión de
        // Lucas, 29/11): el botón de compra nunca queda tapado ni escondido. Si la oferta no entra
        // entera, encima del pie aparece un degradé con "Deslizá para ver más".
        Box(Modifier.weight(1f, fill = false)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(desplazamiento)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                cabecera?.let { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() } }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(IconoCandado, contentDescription = null, tint = c.acento, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(oferta.etiqueta, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = c.acento)
                }
                Text(oferta.titulo, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.texto, lineHeight = 30.sp)
                Text(oferta.bajada, fontSize = 15.sp, color = c.texto.copy(alpha = 0.85f))

                Spacer(Modifier.height(2.dp))
                oferta.beneficios.forEach { b ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        b.icono?.let {
                            Icon(it, contentDescription = null, tint = c.acento, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(b.titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.texto)
                            b.detalle?.let { Text(it, fontSize = 14.sp, color = c.texto.copy(alpha = 0.85f), lineHeight = 19.sp) }
                        }
                    }
                }
                oferta.porQue?.let { Text(it, fontSize = 12.sp, color = c.texto.copy(alpha = 0.6f)) }
                if (onRestaurar != null) {
                    TextButton(onClick = onRestaurar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(oferta.restaurar, fontSize = 12.sp, color = c.texto.copy(alpha = 0.6f))
                    }
                }
            }
            if (desplazamiento.canScrollForward) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(fondo.copy(alpha = 0f), fondo, fondo)))
                        .padding(top = 24.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("⌄", fontSize = 18.sp, color = c.acento, lineHeight = 14.sp)
                    Text(oferta.masAbajo, fontSize = 12.sp, color = c.texto.copy(alpha = 0.75f))
                }
            }
        }

        // Pie fijo: lo que decide la compra siempre a la vista.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HorizontalDivider(Modifier.padding(bottom = 4.dp))
            if (sinRespuesta) {
                // Qué pasó y qué hacer, con la salida a un toque (en vez de un precio gris y "Comprar" apagado).
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(oferta.sinProducto, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.texto)
                    oferta.sinProductoDetalle?.let { Text(it, fontSize = 14.sp, color = c.texto.copy(alpha = 0.8f), lineHeight = 19.sp) }
                }
                Button(
                    onClick = { intento++; onReintentar?.invoke() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.acento, contentColor = c.textoSobreAcento),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text(oferta.reintentar, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                mensaje?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.acento) }
                TextButton(onClick = onCerrar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(oferta.ahoraNo, color = c.texto) }
            } else {
                val conAncla = precioSinDescuento != null && precio != null
                Row(verticalAlignment = Alignment.Bottom) {
                    if (conAncla) {
                        Text(
                            precioSinDescuento!!, fontSize = 15.sp, color = c.texto.copy(alpha = 0.5f),
                            style = TextStyle(textDecoration = TextDecoration.LineThrough)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        precio ?: if (sinProducto) oferta.sinProducto else oferta.cargandoPrecio,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        color = if (precio != null) c.texto else c.texto.copy(alpha = 0.5f)
                    )
                    if (conAncla && oferta.etiquetaDescuento != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(oferta.etiquetaDescuento, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.acento)
                    }
                }
                Text(oferta.tranquilidad, fontSize = 13.sp, color = c.texto.copy(alpha = 0.75f))
                Button(
                    onClick = onComprar,
                    enabled = precio != null && !pendiente,
                    colors = ButtonDefaults.buttonColors(containerColor = c.acento, contentColor = c.textoSobreAcento),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text(if (pendiente) oferta.pagoPendiente else oferta.comprar, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                if (pendiente) Text(oferta.ayudaPendiente, fontSize = 12.sp, color = c.texto.copy(alpha = 0.7f))
                mensaje?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.acento) }
                TextButton(onClick = onCerrar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(oferta.ahoraNo, color = c.texto) }
            }
        }
    }
}
