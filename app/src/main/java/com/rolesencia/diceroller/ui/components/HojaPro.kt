package com.rolesencia.diceroller.ui.components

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory

/** Lo que el usuario tocó con candado: el probador lo muestra en la mesa y la hoja de venta lo nombra. */
sealed interface ObjetivoPro {
    data class Skin(val skin: SkinDado) : ObjetivoPro
    data class Torre(val id: String) : ObjetivoPro
}

/** Nombre para una frase: "Desbloqueá {la torre Castillo de piedra} y todo lo Pro." */
fun ObjetivoPro.nombre(): String = when (this) {
    is ObjetivoPro.Skin -> skin.nombre
    is ObjetivoPro.Torre -> "la torre " + ModelosTorre.nombre(id)
}

/** Nombre solo, para el título del probador: "Castillo de piedra". */
fun ObjetivoPro.titulo(): String = when (this) {
    is ObjetivoPro.Skin -> skin.nombre
    is ObjetivoPro.Torre -> ModelosTorre.nombre(id)
}

/**
 * Hoja de venta Pro (P1-04). Se abre **solo** desde "Ver Pro" del probador (opción A, 29/11): primero
 * se ve lo bloqueado en la mesa, después se vende. Se abre entera: es una ventana de venta y necesita
 * espacio (pedido de Lucas, 29/11).
 *
 * **Textos: BORRADOR 29/11** (OUTPUTS/2026-11-29-dado-dice-texto-venta-pro.md). Reemplazan la lista
 * del 27/11; la versión final la decide Lucas (pendiente revisar con el curso Supercombo Storytelling).
 *
 * @param precio el que devuelve Play Billing (`formattedPrice`); null mientras no está (dd-3) → "Comprar" desactivado.
 * @param precioSinDescuento precio normal tachado, solo si Billing devuelve una oferta de lanzamiento (−40 %).
 * @param onRestaurar null oculta "Restaurar" hasta que exista Billing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaPro(
    objetivo: ObjetivoPro,
    precio: String?,
    onComprar: () -> Unit,
    onRestaurar: (() -> Unit)?,
    onCerrar: () -> Unit,
    precioSinDescuento: String? = null
) {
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
                Icon(painterResource(R.drawable.ic_candado), contentDescription = null, tint = DoradoLegendario, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("DADO DICE PRO", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = DoradoLegendario)
            }
            // Título que promete un resultado, no una lista.
            Text("Tu mesa, a tu manera.", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ivory, lineHeight = 30.sp)
            Text("Desbloqueá ${objetivo.nombre()} y todo lo Pro.", fontSize = 15.sp, color = Ivory.copy(alpha = 0.85f))

            Spacer(Modifier.height(2.dp))
            // Beneficios contados como lo que se vive en la partida.
            Beneficio("Cada personaje, sus dados", "Gema, metal, mármol, purpurina o brillo en la oscuridad. Que la paladina y el nigromante no tiren con los mismos.")
            Beneficio("Tus imágenes en cada cara", "El escudo del grupo, la cara del villano, el mapa de la campaña.")
            Beneficio("La tirada importante, con ceremonia", "Soltala por la torre del castillo o la caja de cuero.")
            Beneficio("5 tipografías más", "Desde la técnica hasta la romana, que escribe los números en romanos.")

            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            // Precio con el ancla del lanzamiento (solo si Billing devuelve la oferta).
            Row(verticalAlignment = Alignment.Bottom) {
                if (precioSinDescuento != null && precio != null) {
                    Text(
                        precioSinDescuento, fontSize = 15.sp, color = Ivory.copy(alpha = 0.5f),
                        style = androidx.compose.ui.text.TextStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    precio ?: "Cargando precio…",
                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    color = if (precio != null) Ivory else Ivory.copy(alpha = 0.5f)
                )
                if (precioSinDescuento != null && precio != null) {
                    Spacer(Modifier.width(8.dp))
                    Text("−40 % de lanzamiento", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario)
                }
            }
            Text("Pago único. Sin suscripción y sin anuncios. Es tuyo para siempre.", fontSize = 13.sp, color = Ivory.copy(alpha = 0.75f))

            Button(
                onClick = onComprar,
                enabled = precio != null,
                colors = ButtonDefaults.buttonColors(containerColor = DoradoLegendario),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text("Comprar Pro", fontSize = 16.sp, fontWeight = FontWeight.Bold) }

            // Por qué apoyar: sin prometer contenido futuro (PC-06: lo que se ve es lo que se compra).
            Text(
                "Dado Dice lo hace Rolesencia, un estudio indie de Argentina. Sin anuncios ni suscripciones: esta compra es lo que lo sostiene.",
                fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f)
            )
            TextButton(onClick = onCerrar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Ahora no", color = Ivory) }
            if (onRestaurar != null) {
                TextButton(onClick = onRestaurar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("¿Ya lo compraste? Restaurar", fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun Beneficio(titulo: String, detalle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario)
        Text(detalle, fontSize = 14.sp, color = Ivory.copy(alpha = 0.85f), lineHeight = 19.sp)
    }
}
