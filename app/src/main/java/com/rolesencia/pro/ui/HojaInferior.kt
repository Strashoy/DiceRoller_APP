package com.rolesencia.pro.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Velocity

/**
 * La hoja inferior de toda la app: un [ModalBottomSheet] que no se pasa de su tope (12/12).
 *
 * Material 3 acomoda la hoja con un resorte que hereda la velocidad del dedo: un deslizamiento rápido
 * hacia arriba la mandaba entera cientos de píxeles por encima de su lugar, y volvía oscilando. El
 * resorte no se puede cambiar desde afuera (`MotionScheme` es interno en 1.4.0), así que se corrige acá:
 * - [toparArriba] no deja que se dibuje por encima del tope, venga el gesto de la lista, de la manija,
 *   de una barra fija o de la media altura;
 * - [sinImpulsoHaciaArriba] se queda con la velocidad que sobra cuando la hoja ya está en su tope. Sin
 *   eso el resorte seguiría andando sin verse más de un segundo, y mientras anda la hoja se queda con
 *   los toques de la lista.
 *
 * Arrastrar hacia abajo para cerrar y abrir desde media altura quedan como los trae Material.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaInferior(
    onCerrar: () -> Unit,
    estado: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    manija: @Composable () -> Unit = { BottomSheetDefaults.DragHandle() },
    contenido: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        modifier = Modifier.toparArriba(estado),
        sheetState = estado,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        dragHandle = { Box(Modifier.sinImpulsoHaciaArriba()) { manija() } }
    ) {
        Column(Modifier.sinImpulsoHaciaArriba(), content = contenido)
    }
}

/**
 * Baja el dibujo de la hoja lo mismo que se haya pasado de su tope. El tope es el de Material: el alto
 * disponible menos el de la hoja (0 si la hoja lo ocupa entero).
 */
@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.toparArriba(estado: SheetState): Modifier = layout { medible, limites ->
    val hoja = medible.measure(limites)
    val tope = (limites.maxHeight - hoja.height).coerceAtLeast(0).toFloat()
    layout(hoja.width, hoja.height) {
        hoja.placeWithLayer(0, 0) {
            // Antes de la primera medida la hoja todavía no tiene posición y `requireOffset` falla.
            val posicion = try { estado.requireOffset() } catch (_: IllegalStateException) { tope }
            translationY = (tope - posicion).coerceAtLeast(0f)
        }
    }
}

/**
 * El `scrollable` que no se mueve es para lo que no es lista (títulos, manija, barras fijas): así sus
 * arrastres también le llegan a la hoja por el camino de la lista y pasan por [SinImpulsoHaciaArriba].
 */
@Composable
private fun Modifier.sinImpulsoHaciaArriba(): Modifier =
    nestedScroll(SinImpulsoHaciaArriba).scrollable(rememberScrollableState { 0f }, Orientation.Vertical)

private object SinImpulsoHaciaArriba : NestedScrollConnection {
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        if (available.y < 0f) available else Velocity.Zero
}
