package com.rolesencia.pro.ui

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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Un beneficio contado como lo que se vive con la app, no como una función. */
data class BeneficioPro(val titulo: String, val detalle: String)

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
    val cargandoPrecio: String = "Cargando precio…"
)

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
    precioSinDescuento: String? = null
) {
    val c = coloresPro()
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(IconoCandado, contentDescription = null, tint = c.acento, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(oferta.etiqueta, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = c.acento)
            }
            Text(oferta.titulo, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.texto, lineHeight = 30.sp)
            Text(oferta.bajada, fontSize = 15.sp, color = c.texto.copy(alpha = 0.85f))

            Spacer(Modifier.height(2.dp))
            oferta.beneficios.forEach { b ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(b.titulo, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.acento)
                    Text(b.detalle, fontSize = 14.sp, color = c.texto.copy(alpha = 0.85f), lineHeight = 19.sp)
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))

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
                    precio ?: oferta.cargandoPrecio,
                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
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
                enabled = precio != null,
                colors = ButtonDefaults.buttonColors(containerColor = c.acento, contentColor = c.textoSobreAcento),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text(oferta.comprar, fontSize = 16.sp, fontWeight = FontWeight.Bold) }

            oferta.porQue?.let { Text(it, fontSize = 12.sp, color = c.texto.copy(alpha = 0.6f)) }
            TextButton(onClick = onCerrar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(oferta.ahoraNo, color = c.texto) }
            if (onRestaurar != null) {
                TextButton(onClick = onRestaurar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(oferta.restaurar, fontSize = 12.sp, color = c.texto.copy(alpha = 0.6f))
                }
            }
        }
    }
}
