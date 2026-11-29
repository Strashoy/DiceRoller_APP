package com.rolesencia.diceroller.ui.components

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory

/**
 * Barra del probador (opción A, 29/11). Al tocar algo con candado la mesa muestra lo bloqueado a
 * pantalla completa (vista previa: nunca se aplica) y abajo aparece esta barra en lugar de los
 * controles: nombre de lo que se prueba, "Ver Pro" (abre la hoja de venta), "Volver" y, para skins,
 * "Tirar con ella" (una tirada de prueba por skin por día).
 *
 * El candado ya avisó que es Pro: quien toca igual sabe que va a encontrar una oferta. Por eso la
 * venta no se esconde, pero tampoco aparece sola: primero se ve, después se vende.
 *
 * @param onTirar null = no hay prueba (torres, o mesa sin dados).
 * @param tirarAgotado ya se probó hoy: el botón se ve apagado y lo dice.
 */
@Composable
fun BarraProbador(
    objetivo: ObjetivoPro,
    onVerPro: () -> Unit,
    onVolver: () -> Unit,
    onTirar: (() -> Unit)?,
    tirarAgotado: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_candado), contentDescription = null, tint = DoradoLegendario, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    objetivo.titulo(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ivory,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text("Vista previa en tu mesa · Pro", fontSize = 12.sp, color = Ivory.copy(alpha = 0.65f))
            }
            TextButton(onClick = onVolver) { Text("Volver", color = Ivory) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onTirar != null) {
                OutlinedButton(
                    onClick = onTirar,
                    enabled = !tirarAgotado,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(
                        if (tirarAgotado) "Ya la probaste hoy" else "Tirar con ella",
                        textAlign = TextAlign.Center, fontSize = 13.sp, maxLines = 2
                    )
                }
            }
            Button(
                onClick = onVerPro,
                colors = ButtonDefaults.buttonColors(containerColor = DoradoLegendario),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Ver Pro", fontWeight = FontWeight.Bold) }
        }
        if (tirarAgotado) Text(
            "Mirarla es ilimitado. Mañana podés volver a tirar con ella.",
            fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f)
        )
    }
}
