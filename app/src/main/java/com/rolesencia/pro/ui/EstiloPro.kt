package com.rolesencia.pro.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * # Kit Pro (núcleo reutilizable, 29/11/2026)
 *
 * Todo lo que está en `com.rolesencia.pro` **no conoce a ninguna app**: ni skins ni torres ni el `R`
 * de Dado Dice. Cada app pone sus reglas (qué es Pro), sus textos y sus colores; el kit pone el
 * comportamiento probado en Dado Dice:
 *
 * - [Candado]: marca lo que necesita Pro (avisa la fricción antes del toque).
 * - [BarraProbador]: el probador. Lo bloqueado se ve aplicado a lo del usuario, **sin aplicarse**.
 * - [HojaVentaPro]: la hoja de venta entera, solo si se pide ("Ver Pro").
 * - `dominio.RegistroPruebas`: una prueba por cosa por día.
 *
 * Patrones que la app tiene que respetar (no son código, son reglas):
 * 1. **La vista previa vive aparte del estado real** y se borra al salir del probador. Nunca se
 *    aplica y se revierte: si nunca se aplicó, no hay nada que pueda quedar colgado.
 * 2. **Un solo control de limpieza**: cada cambio y el arranque pasan lo Pro sin compra a lo gratis.
 * 3. Mientras se prueba, la pantalla real no se puede usar (la capa del probador se lleva los toques).
 *
 * Para usarlo en otra app (FotoXPress): copiar el paquete `com.rolesencia.pro` (o sacarlo a un
 * módulo de Gradle cuando lo usen dos apps) y dar [EstiloPro] en el tema.
 * Investigación y checklist: Grimorio, WIKI/estrategia/paywall-contextual-y-pruebas.md.
 */
data class EstiloPro(
    /** Candado, títulos y botón de compra. Sin definir: el `primary` del tema. */
    val acento: Color = Color.Unspecified,
    /** Texto sobre la hoja y la barra. Sin definir: el `onSurface` del tema. */
    val texto: Color = Color.Unspecified,
    /** Texto sobre el botón de compra. Sin definir: negro (los acentos suelen ser claros). */
    val textoSobreAcento: Color = Color.Unspecified
)

/** La app lo da una vez, en su tema: `CompositionLocalProvider(LocalEstiloPro provides EstiloPro(...))`. */
val LocalEstiloPro = staticCompositionLocalOf { EstiloPro() }

/** Colores ya resueltos contra el tema de Material. */
internal data class ColoresPro(val acento: Color, val texto: Color, val textoSobreAcento: Color)

@Composable
internal fun coloresPro(): ColoresPro {
    val e = LocalEstiloPro.current
    return ColoresPro(
        acento = e.acento.takeOrElse { MaterialTheme.colorScheme.primary },
        texto = e.texto.takeOrElse { MaterialTheme.colorScheme.onSurface },
        textoSobreAcento = e.textoSobreAcento.takeOrElse { Color.Black }
    )
}

/** El candado dibujado en código: el kit no depende de recursos de ninguna app. */
val IconoCandado: ImageVector by lazy {
    ImageVector.Builder("Candado", 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(
            "M12,2C9.24,2 7,4.24 7,7v3H6c-1.1,0 -2,0.9 -2,2v8c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2v-8" +
                "c0,-1.1 -0.9,-2 -2,-2h-1V7c0,-2.76 -2.24,-5 -5,-5zM9,7c0,-1.66 1.34,-3 3,-3s3,1.34 3,3v3H9V7z"
        ),
        fill = SolidColor(Color.White)
    ).build()
}
