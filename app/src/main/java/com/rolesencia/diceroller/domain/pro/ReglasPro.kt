package com.rolesencia.diceroller.domain.pro

import com.rolesencia.diceroller.domain.apariencia.FichasV2

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.apariencia.Tipografia

/**
 * El mapa Gratis/Pro de la v1 (WIKI/productos/dado-dice.md §3, cerrado el 26/11 y ajustado el 28/11).
 *
 * **Regla única: el estilo decide.** Una skin es Pro por lo que usa (estilo, tipografía, imagen por
 * cara), nunca por su nombre o su catálogo. Así una skin nueva, venga del catálogo, del creador o de
 * un generador futuro, queda clasificada sola.
 *
 * **Excepción (28/11):** las skins "del sistema" son gratis dentro de su propio sistema, como vidriera
 * de lo Pro. Fuera de él valen como cualquier otra.
 *
 * **29/11:** la tipografía Moderna pasa a gratis, junto con la Clásica (decisión de Lucas).
 *
 * **03/12, segunda excepción:** de los sets de colores por tipo (F3), Lucas eligió "mitad y mitad":
 * Pastel y Grises gratis; Oscura, Joyas y Elementos Pro, aunque sean colores sólidos.
 */
object ReglasPro {

    private val estilosPro = setOf(
        EstiloSkin.GEMA, EstiloSkin.METALICO, EstiloSkin.MARMOL,
        EstiloSkin.PURPURINA, EstiloSkin.BRILLO_NOCTURNO, EstiloSkin.IMAGEN
    )

    /** Torres Pro. La de madera (taberna) y las dos bandejas son gratis. */
    private val torresPro = setOf("castillo", "cuero")

    fun esPro(estilo: EstiloSkin): Boolean = estilo in estilosPro

    private val tipografiasGratis = setOf(Tipografia.CLASICA, Tipografia.MODERNA)

    fun esPro(tipografia: Tipografia): Boolean = tipografia !in tipografiasGratis

    /** La skin usa algo Pro, sin mirar en qué sistema se usa. */
    private val setsPro = setOf("set_oscura", "set_joyas", "set_elementos")

    fun usaAlgoPro(skin: SkinDado): Boolean =
        esPro(skin.estilo) || esPro(skin.tipografia) || skin.imagenes.isNotEmpty() || skin.id in setsPro ||
            // SkinV2 (03/12): una skin del catálogo con ficha del laboratorio es Pro (fuera de su sistema, si es
            // del sistema). Las de laboratorio solo existen en debug y no piden nada.
            (FichasV2.de(skin.id) != null && skin.categoria != CategoriaSkin.LABORATORIO)

    /**
     * Skin que ese sistema propone (para su dado normal o el especial). 10/12 (Lucas): es gratis en
     * su sistema aunque venga del catálogo general y use un material Pro; en los demás sigue siendo Pro.
     */
    fun esDeSuSistema(skin: SkinDado, sistemaId: String): Boolean =
        CatalogoSkins.sugeridaPara(sistemaId, especial = false)?.id == skin.id ||
            CatalogoSkins.sugeridaPara(sistemaId, especial = true)?.id == skin.id

    /** Si hace falta Pro para usar esta skin en este sistema. */
    fun esPro(skin: SkinDado, sistemaId: String): Boolean =
        usaAlgoPro(skin) && !esDeSuSistema(skin, sistemaId)

    /** null es lanzar sobre la bandeja: siempre gratis. */
    fun esProTorre(id: String?): Boolean = id in torresPro
}
