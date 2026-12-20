package com.rolesencia.pro.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Textos del probador. Cada app pone los suyos (por ejemplo, "Tirar con ella" en Dado Dice). */
data class TextosProbador(
    val subtitulo: String = "Vista previa · Pro",
    val probar: String = "Probarlo una vez",
    val agotado: String = "Ya lo probaste hoy",
    val ayudaAgotado: String = "Mirarlo es ilimitado. Mañana podés volver a probarlo.",
    val verPro: String = "Ver Pro",
    val volver: String = "Volver"
)

/**
 * Barra del probador (Dado Dice, opción A, 29/11). La app muestra lo bloqueado aplicado a lo del
 * usuario, **sin aplicarlo**, y esta barra va abajo, en lugar de los controles. Primero se mira;
 * la venta ([HojaVentaPro]) se pide con "Ver Pro".
 *
 * @param onProbar null = no hay prueba para esto.
 * @param probarAgotado ya se usó la prueba de hoy (`dominio.RegistroPruebas`).
 */
@Composable
fun BarraProbador(
    titulo: String,
    onVerPro: () -> Unit,
    onVolver: () -> Unit,
    onProbar: (() -> Unit)?,
    probarAgotado: Boolean,
    modifier: Modifier = Modifier,
    /** Debajo de los botones mientras se puede probar: cuántas pruebas quedan (torres, 20/12). */
    nota: String? = null,
    textos: TextosProbador = TextosProbador()
) {
    val c = coloresPro()
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(IconoCandado, contentDescription = null, tint = c.acento, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(textos.subtitulo, fontSize = 12.sp, color = c.texto.copy(alpha = 0.65f))
            }
            TextButton(onClick = onVolver) { Text(textos.volver, color = c.texto) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onProbar != null) {
                OutlinedButton(
                    onClick = onProbar, enabled = !probarAgotado,
                    // Sin esto el borde y el texto de Material, muy tenues, lo hacían parecer apagado (11/12).
                    border = BorderStroke(1.dp, c.texto.copy(alpha = if (probarAgotado) 0.15f else 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = c.texto),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (probarAgotado) textos.agotado else textos.probar, textAlign = TextAlign.Center, fontSize = 13.sp, maxLines = 2)
                }
            }
            Button(
                onClick = onVerPro,
                colors = ButtonDefaults.buttonColors(containerColor = c.acento, contentColor = c.textoSobreAcento),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text(textos.verPro, fontWeight = FontWeight.Bold) }
        }
        if (probarAgotado) Text(textos.ayudaAgotado, fontSize = 12.sp, color = c.texto.copy(alpha = 0.6f))
        else if (nota != null && onProbar != null) Text(nota, fontSize = 12.sp, color = c.texto.copy(alpha = 0.6f))
    }
}
