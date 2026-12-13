package com.rolesencia.diceroller.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Opciones en una fila, una elegida. Si todas entran, miden lo mismo. Si alguna no ("Disadvantage" en
 * 320 dp), el ancho se reparte según lo que ocupa cada palabra, en vez de cortarla.
 */
@Composable
internal fun SelectorSegmentado(opciones: List<String>, elegida: Int, habilitado: Boolean = true, onElegir: (Int) -> Unit) {
    val medidor = rememberTextMeasurer()
    val estilo = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)
    val densidad = LocalDensity.current
    // Aire a los costados de cada palabra. Sin el relleno de fábrica (12 dp): en 272 dp no entrarían.
    val aire = 4.dp
    val anchos = remember(opciones, estilo, densidad) {
        opciones.map { with(densidad) { medidor.measure(it, estilo, maxLines = 1).size.width.toDp() } + aire * 2 + 1.dp }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val total = maxWidth
        val parejas = anchos.all { it <= total / opciones.size }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            // Lo que sobra se reparte en partes iguales.
            val sobra = (total - anchos.fold(0.dp) { a, b -> a + b }).coerceAtLeast(0.dp) / opciones.size
            opciones.forEachIndexed { i, texto ->
                SegmentedButton(
                    selected = i == elegida,
                    onClick = { onElegir(i) },
                    enabled = habilitado,
                    shape = SegmentedButtonDefaults.itemShape(i, opciones.size),
                    modifier = if (parejas) Modifier else Modifier.weight((anchos[i] + sobra).value),
                    icon = {},
                    contentPadding = PaddingValues(horizontal = aire),
                    label = { Text(texto, style = estilo, maxLines = 1) }
                )
            }
        }
    }
}
