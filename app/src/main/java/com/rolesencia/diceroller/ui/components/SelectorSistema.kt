package com.rolesencia.diceroller.ui.components

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import com.rolesencia.diceroller.R
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.ui.texto.texto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.reglas.SistemaReglas

/**
 * Lista de mecánicas de juego con su explicación. Elegir una reemplaza el pool por el sugerido.
 *
 * Es una hoja inferior (no un diálogo): en el teléfono queda al alcance del pulgar, se cierra
 * deslizando hacia abajo o con el gesto "atrás" predictivo, y deja ver la mesa por arriba.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorSistema(
    actual: SistemaReglas,
    onElegir: (SistemaReglas) -> Unit,
    /** F8: la mesa no está como recién elegido el sistema; sin eso no aparece "Reiniciar". */
    puedeReiniciar: Boolean,
    onReiniciar: () -> Unit,
    onCerrar: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        OcultarBarrasEnHoja()
        TituloHoja(stringResource(R.string.ui_sistema_de_juego))
        // El elegido va primero (pedido de Lucas, 03/12); los demás siguen en el orden de siempre.
        val orden = listOf(actual) + CatalogoSistemas.todos.filterNot { it.id == actual.id }
        LazyColumn {
            items(orden, key = { it.id }) { sistema ->
                val elegido = sistema.id == actual.id
                ListItem(
                    headlineContent = {
                        // "Reiniciar" (F8, decisión de Lucas 03/12) va a la altura del nombre del sistema
                        // elegido, que es el primero: vuelve a su primera instancia. La descripción queda
                        // con todo el ancho debajo.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                sistema.nombre.texto(),
                                fontWeight = if (elegido) FontWeight.Black else FontWeight.Normal,
                                color = if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (elegido && puedeReiniciar) {
                                val desc = stringResource(R.string.ui_reiniciar_mesa)
                                FilledTonalButton(
                                    onClick = { onReiniciar(); onCerrar() },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.padding(start = 8.dp).heightIn(min = 48.dp).semantics { contentDescription = desc }
                                ) {
                                    Icon(painterResource(R.drawable.ic_limpiar), contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.ui_reiniciar))
                                }
                            }
                        }
                    },
                    supportingContent = { Text(sistema.descripcion.texto()) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.clickable { onElegir(sistema); onCerrar() }
                )
                HorizontalDivider()
            }
        }
    }
}
