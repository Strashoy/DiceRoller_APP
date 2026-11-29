package com.rolesencia.diceroller.ui.components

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
    bajada = "Desbloqueá ${objetivo.nombre()} y todo lo Pro.",
    beneficios = listOf(
        BeneficioPro("Cada personaje, sus dados", "Gema, metal, mármol, purpurina o brillo en la oscuridad. Que la paladina y el nigromante no tiren con los mismos."),
        BeneficioPro("Tus imágenes en cada cara", "El escudo del grupo, la cara del villano, el mapa de la campaña."),
        BeneficioPro("La tirada importante, con ceremonia", "Soltala por la torre del castillo o la caja de cuero."),
        BeneficioPro("5 tipografías más", "Desde la técnica hasta la romana, que escribe los números en romanos.")
    ),
    tranquilidad = "Pago único. Sin suscripción y sin anuncios. Es tuyo para siempre.",
    // Sin prometer contenido futuro: lo que se ve es lo que se compra (Poda Radical).
    porQue = "Dado Dice lo hace Rolesencia, un estudio indie de Argentina. Sin anuncios ni suscripciones: esta compra es lo que lo sostiene.",
    // El porcentaje lo da la oferta configurada en Play Console (−40 % de lanzamiento, decidido el 26/11).
    etiquetaDescuento = porcentajeDescuento?.let { "−$it % de lanzamiento" }
)
