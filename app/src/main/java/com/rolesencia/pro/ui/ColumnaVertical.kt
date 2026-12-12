package com.rolesencia.pro.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Desde este ancho de ventana (tablets y plegables abiertos) los controles van en una columna. */
internal const val ANCHO_PANTALLA_GRANDE = 600f

/** La proporción de un teléfono: la columna mide el alto de la ventana dividido esto. */
private const val ALTO_SOBRE_ANCHO = 1.9f

/** En pantallas bajas (tablet chica acostada, plegable cuadrado) la columna no baja de acá. */
private const val ANCHO_MINIMO = 400f

/**
 * Cuánto queda libre a cada lado, en dp, para que los controles ocupen una columna centrada con
 * proporción de teléfono. 0 en los teléfonos: ahí los controles usan todo el ancho, como siempre.
 *
 * Una app pensada en vertical no puede contar con `screenOrientation="portrait"`: desde Android 16, y
 * apuntando a la API 37 sin forma de evitarlo, el sistema lo ignora en pantallas de 600 dp o más. Con
 * la tablet acostada los botones se estiraban de punta a punta. La columna da lo mismo que el vertical
 * en cualquier versión; el fondo se sigue pintando en toda la ventana, así no quedan franjas vacías.
 */
internal fun margenDeColumna(ancho: Float, alto: Float): Float {
    if (ancho < ANCHO_PANTALLA_GRANDE) return 0f
    val columna = (alto / ALTO_SOBRE_ANCHO).coerceIn(ANCHO_MINIMO, ancho)
    return (ancho - columna) / 2f
}

/** El margen de [margenDeColumna] para la ventana actual. */
@Composable
fun margenDeColumna(): Dp {
    val ventana = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { margenDeColumna(ventana.width.toDp().value, ventana.height.toDp().value).dp }
}
