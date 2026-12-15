package com.rolesencia.diceroller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento

/**
 * El botón de segunda importancia. El de Material trae un borde de 1,48:1 y el texto al 70 %: estando activo
 * parecía apagado (11/12). Este da 4,3:1 y deja el aspecto tenue solo para cuando de verdad no se puede tocar.
 */
@Composable
internal fun BotonSecundario(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    OutlinedButton(
        onClick = onClick, modifier = modifier, enabled = enabled,
        // 15/12: el borde es el del ambiente (colorScheme.outline, 3,8:1 o más), ya no el gris azul fijo.
        border = BorderStroke(1.dp, if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ivory),
        content = content
    )

/** Una opción de un grupo. Elegida se ve como los dados elegidos de la mesa: fondo suave y borde del color de la torre. */
@Composable
internal fun ChipOpcion(
    selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true, trailingIcon: (@Composable () -> Unit)? = null
) {
    val acento = LocalAcento.current
    FilterChip(
        selected = selected, onClick = onClick, label = label, modifier = modifier, enabled = enabled, trailingIcon = trailingIcon,
        colors = FilterChipDefaults.filterChipColors(
            labelColor = Ivory.copy(alpha = 0.85f),
            selectedContainerColor = acento.copy(alpha = 0.16f), selectedLabelColor = Ivory
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled, selected = selected,
            borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = acento.copy(alpha = 0.85f), selectedBorderWidth = 1.5.dp
        )
    )
}
