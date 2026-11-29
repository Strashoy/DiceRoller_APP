package com.rolesencia.diceroller.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory

/** Lo que el usuario tocó con candado: la hoja Pro lo nombra en la bajada. */
sealed interface ObjetivoPro {
    data class Skin(val skin: SkinDado) : ObjetivoPro
    data class Torre(val id: String) : ObjetivoPro
}

/** Nombre de lo que se tocó, para "Desbloqueá {…} y todo lo Pro." y el aviso tras probar. */
fun ObjetivoPro.nombre(): String = when (this) {
    is ObjetivoPro.Skin -> skin.nombre
    is ObjetivoPro.Torre -> "la torre " + ModelosTorre.nombre(id)
}

/**
 * Hoja Pro (P1-04): aparece solo al tocar algo con candado, nunca al abrir la app ni en una tirada.
 * Textos de OUTPUTS/2026-11-27-dado-dice-ficha-play-y-hoja-pro.md §3.
 *
 * @param precio el que devuelve Play Billing (`formattedPrice`); null mientras no está (dd-3) → "Comprar" desactivado.
 * @param onProbar null oculta "Probar en una tirada" (torres, o mesa sin dados).
 * @param onRestaurar null oculta "Restaurar" hasta que exista Billing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaPro(
    objetivo: ObjetivoPro,
    precio: String?,
    onComprar: () -> Unit,
    onProbar: (() -> Unit)?,
    onRestaurar: (() -> Unit)?,
    onCerrar: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_candado), contentDescription = null, tint = DoradoLegendario, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Dado Dice Pro", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario)
            }
            Text("Desbloqueá ${objetivo.nombre()} y todo lo Pro.", fontSize = 15.sp, color = Ivory)

            Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(
                    "Estilos gema, metálico, mármol, purpurina y brillo nocturno",
                    "Una imagen en cada cara",
                    "6 tipografías más",
                    "Torre de castillo y caja de cuero"
                ).forEach { Text("•  $it", fontSize = 14.sp, color = Ivory.copy(alpha = 0.85f)) }
            }

            Text(
                precio ?: "Cargando precio…",
                fontSize = 18.sp, fontWeight = FontWeight.Bold,
                color = if (precio != null) Ivory else Ivory.copy(alpha = 0.5f)
            )
            Text("Pago único, sin suscripción. Es tuyo para siempre.", fontSize = 13.sp, color = Ivory.copy(alpha = 0.7f))

            Spacer(Modifier.height(4.dp))
            // "Comprar" y "Probar" con el mismo peso visual (decidido el 27/11): mismo ancho y alto.
            // Alto mínimo de 48 dp, pero crece si "Probar en una tirada" ocupa dos líneas (A33, 384 dp);
            // IntrinsicSize.Min + fillMaxHeight dejan los dos botones siempre del mismo alto.
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onComprar,
                    enabled = precio != null,
                    colors = ButtonDefaults.buttonColors(containerColor = DoradoLegendario),
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                ) { Text("Comprar Pro", textAlign = TextAlign.Center) }
                if (onProbar != null) {
                    OutlinedButton(
                        onClick = onProbar,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                    ) {
                        Text("Probar en una tirada", textAlign = TextAlign.Center, maxLines = 2, fontSize = 13.sp)
                    }
                }
            }
            TextButton(onClick = onCerrar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Ahora no", color = Ivory) }
            if (onRestaurar != null) {
                TextButton(onClick = onRestaurar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("¿Ya lo compraste? Restaurar", fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f))
                }
            }
        }
    }
}
