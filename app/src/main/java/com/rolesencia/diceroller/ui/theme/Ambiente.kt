package com.rolesencia.diceroller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.rolesencia.diceroller.domain.apariencia.PaletasAmbiente

/**
 * Ambiente donde se lanza (bandeja o torre). Quien dibuja dados "Por tipo" lo lee para volver a
 * pintarse cuando cambia (los colores salen de [PaletasAmbiente]).
 */
val LocalAmbiente = staticCompositionLocalOf { PaletasAmbiente.BANDEJA_LONA }

/** Color de resaltado del ambiente: dados que deciden la tirada, dados elegidos del carrusel. */
val LocalAcento = staticCompositionLocalOf { Color(PaletasAmbiente.acento(PaletasAmbiente.BANDEJA_LONA)) }

/**
 * Tiñe [content] con el ambiente donde se lanza. Regla de color de la app (Lucas, 11/12): **el acento de la
 * torre es para lo que se toca o está elegido; el dorado, para títulos y Pro**. Por eso también es el color
 * primario de Material: botones, pestañas, interruptores y "Deshacer" lo toman solos.
 */
@Composable
fun ConAmbiente(ambiente: String, content: @Composable () -> Unit) {
    val acento = Color(PaletasAmbiente.acento(ambiente))
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = acento, onPrimary = Color.Black, surfaceTint = acento,
            // El segmento elegido y los botones de apoyo: el mismo acento, suave.
            secondaryContainer = acento.copy(alpha = 0.20f).compositeOver(PiedraInactiva), onSecondaryContainer = Ivory
        ),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        CompositionLocalProvider(LocalAmbiente provides ambiente, LocalAcento provides acento, content = content)
    }
}
