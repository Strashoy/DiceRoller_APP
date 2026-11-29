package com.rolesencia.diceroller.ui.components

import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.pro.ui.BeneficioPro
import com.rolesencia.pro.ui.OfertaPro
import com.rolesencia.pro.ui.TextosProbador

/*
 * Adaptador de Dado Dice para el kit Pro (`com.rolesencia.pro`): qué se puede tocar con candado y
 * los textos de la venta y del probador. El comportamiento (probador, hoja, candado, una prueba por
 * día) vive en el kit, que no conoce skins ni torres.
 */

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

/** Nombre solo, para el título del probador y el aviso: "Castillo de piedra". */
fun ObjetivoPro.titulo(): String = when (this) {
    is ObjetivoPro.Skin -> skin.nombre
    is ObjetivoPro.Torre -> ModelosTorre.nombre(id)
}

/** "Tirar con ella" sirve para una skin y para una torre ("la" torre). */
val textosProbadorDadoDice = TextosProbador(
    subtitulo = "Vista previa en tu mesa · Pro",
    probar = "Tirar con ella",
    agotado = "Ya la probaste hoy",
    ayudaAgotado = "Mirarla es ilimitado. Mañana podés volver a tirar con ella."
)

/**
 * Hoja de venta de Dado Dice. **Textos: BORRADOR 29/11** (Grimorio,
 * OUTPUTS/2026-11-29-dado-dice-texto-venta-pro.md); la versión final la decide Lucas.
 */
fun ofertaDadoDice(objetivo: ObjetivoPro, porcentajeDescuento: Int? = null) = OfertaPro(
    etiqueta = "DADO DICE PRO",
    titulo = "Tu mesa, a tu manera.",
    // Opción A elegida por Lucas (29/11): 3 beneficios de 6 palabras o menos con ícono (Gate Visual punto 8);
    // las tipografías van en la bajada.
    bajada = "Desbloqueá ${objetivo.nombre()}, 5 tipografías más y todo lo Pro.",
    beneficios = listOf(
        BeneficioPro("Dados de gema, metal y mármol", IconosDadoDice.gema),
        BeneficioPro("Tus imágenes en cada cara", IconosDadoDice.imagen),
        BeneficioPro("Torres de castillo y cuero", IconosDadoDice.torre)
    ),
    tranquilidad = "Pago único. Sin suscripción y sin anuncios. Es tuyo para siempre.",
    // Sin prometer contenido futuro: lo que se ve es lo que se compra (Poda Radical).
    porQue = "Dado Dice lo hace Rolesencia, un estudio indie de Argentina. Sin anuncios ni suscripciones: esta compra es lo que lo sostiene.",
    // El porcentaje lo da la oferta configurada en Play Console (−40 % de lanzamiento, decidido el 26/11).
    etiquetaDescuento = porcentajeDescuento?.let { "−$it % de lanzamiento" }
)

/** Íconos de los beneficios Pro, dibujados en código (como el candado del kit): gema, imagen y torre. */
object IconosDadoDice {
    private fun icono(nombre: String, trazo: String): ImageVector =
        ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f)
            .addPath(pathData = addPathNodes(trazo), fill = SolidColor(Color.White))
            .build()

    /** Gema facetada: la silueta de un diamante. */
    val gema: ImageVector by lazy { icono("Gema", "M6,3H18L22,9L12,21L2,9ZM8.2,9L12,17.6L15.8,9Z") }

    /** Marco con montañas y sol: una imagen. */
    val imagen: ImageVector by lazy {
        icono("Imagen", "M19,3H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3zM5,17l3.5,-4.5l2.5,3l3.5,-4.5L19,17H5zM8,9.5C8,8.7 8.7,8 9.5,8S11,8.7 11,9.5S10.3,11 9.5,11S8,10.3 8,9.5z")
    }

    /** Torre almenada: la misma silueta que el ícono de "Dónde se lanza". */
    val torre: ImageVector by lazy {
        icono("Torre", "M4,22V8l2,-1V3h2v2h2V3h4v2h2V3h2v4l2,1v14h-6v-5c0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2v5H4z")
    }
}
