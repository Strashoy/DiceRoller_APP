package com.rolesencia.diceroller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.rolesencia.diceroller.domain.apariencia.PaletasAmbiente

/**
 * Ambiente donde se lanza (bandeja o torre). Quien dibuja dados "Por tipo" lo lee para volver a
 * pintarse cuando cambia (los colores salen de [PaletasAmbiente]).
 */
val LocalAmbiente = staticCompositionLocalOf { PaletasAmbiente.BANDEJA_LONA }

/** Color de resaltado del ambiente: dados que deciden la tirada, dados elegidos del carrusel. */
val LocalAcento = staticCompositionLocalOf { Color(PaletasAmbiente.acento(PaletasAmbiente.BANDEJA_LONA)) }

/**
 * Tiñe [content] con el ambiente donde se lanza. Regla de color (Lucas, 15/12, P1-B del análisis con el
 * *Premium App Playbook*): **un fondo y un acento por ambiente.** El acento es para títulos, lo que se toca
 * y lo elegido; el fondo de hojas y paneles es el material de la mesa en oscuro. El dorado queda solo para
 * lo Pro (candados) y el Legendario; el verde y el rojo, para éxito y fallo. Antes (11/12) los títulos
 * eran dorados sobre un azul fijo: al abrir una hoja parecía otra app.
 */
@Composable
fun ConAmbiente(ambiente: String, content: @Composable () -> Unit) {
    val acento = Color(PaletasAmbiente.acento(ambiente))
    val fondo = Color(PaletasAmbiente.fondoHoja(ambiente))
    // Las capas de arriba: el mismo material, un poco más claro cada vez (menús, tarjetas, rieles).
    fun capa(luz: Float) = lerp(fondo, Ivory, luz)
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = acento, onPrimary = Color.Black, surfaceTint = acento,
            // El segmento elegido y los botones de apoyo: el mismo acento, suave.
            secondaryContainer = acento.copy(alpha = 0.20f).compositeOver(fondo), onSecondaryContainer = Ivory,
            surfaceVariant = fondo,
            // Crear set (pantalla entera) y las pestañas toman el mismo material (15/12, punto 1).
            background = fondo, surface = fondo,
            // Bordes de chips, campos y botones contorneados: el acento apagado, no un gris azul fijo (punto 2).
            // Al 60 % del acento el borde da 3,8:1 o más contra el fondo en los 5 ambientes (mínimo 3:1); al 45 %
            // el Castillo quedaba en 2,7:1.
            outline = lerp(fondo, acento, 0.60f),
            surfaceContainer = capa(0.05f),
            surfaceContainerHigh = capa(0.08f),
            surfaceContainerHighest = capa(0.12f),
            outlineVariant = capa(0.20f)
        ),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        CompositionLocalProvider(LocalAmbiente provides ambiente, LocalAcento provides acento, content = content)
    }
}
