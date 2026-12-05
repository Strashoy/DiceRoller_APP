package com.rolesencia.diceroller.domain.apariencia

import com.rolesencia.diceroller.domain.dados.TipoDado

/**
 * Una familia del selector: una idea (material o efecto) con sus variantes de color.
 * [estilo] null = "Letras" (sólidas que se distinguen por la tipografía).
 */
data class FamiliaSkin(val id: String, val estilo: EstiloSkin?, val variantes: List<SkinDado>)

/**
 * Cómo se ordena el catálogo en el selector nuevo (poda del 05/12, opción B de Lucas; análisis en el Grimorio,
 * `2026-12-04-dado-dice-poda-de-skins.md` §3 y §4). No cambia ninguna skin ni lo que es Pro: solo agrupa.
 * Cada skin predefinida aparece en un solo lugar (lo vigila `SelectorCatalogoTest`).
 */
object SelectorCatalogo {

    /** "Un color por tipo" y sus 5 sets: una fila de chips. */
    val porTipo: List<SkinDado> = listOf(CatalogoSkins.POR_TIPO) + CatalogoSkins.setsPorTipo

    /** La grilla de muestras: Clásicos, Gemas y Metales juntos (30 después de los alias). Todas gratis. */
    val colores: List<SkinDado> = CatalogoSkins.clasicos + CatalogoSkins.gemas + CatalogoSkins.metales

    /** Color + tinta de color: chips debajo de la grilla. */
    val combinaciones: List<SkinDado> = CatalogoSkins.tematicos

    /** Los Efectos agrupados por estilo, en el orden del catálogo. Las sólidas con tipografía propia son "Letras". */
    val familias: List<FamiliaSkin> = CatalogoSkins.especiales
        .groupBy { if (it.estilo == EstiloSkin.SOLIDO) null else it.estilo }
        .map { (estilo, skins) -> FamiliaSkin(estilo?.name?.lowercase() ?: "letras", estilo, skins) }

    /** Las del sistema activo (normal y especial), arriba de todo; vacía si el sistema no propone. */
    fun delSistema(sistemaId: String): List<SkinDado> =
        listOfNotNull(CatalogoSkins.sugeridaPara(sistemaId, false), CatalogoSkins.sugeridaPara(sistemaId, true)).distinct()

    /** Las de los demás sistemas, en un bloque plegado. */
    fun deOtrosSistemas(sistemaId: String): List<SkinDado> {
        val propias = delSistema(sistemaId).map { it.id }.toSet()
        return CatalogoSkins.porSistema.filter { it.id !in propias }
    }

    /** La familia de una skin de Efectos, para abrir el selector con esa familia desplegada. */
    fun familiaDe(skin: SkinDado): FamiliaSkin? = familias.firstOrNull { f -> f.variantes.any { it.id == skin.id } }

    /**
     * El dado con el que se muestra cada skin en el selector: el que más se tira en el sistema
     * (Lucas, 05/12: "ves la skin en el dado que vas a tirar"). Sin uno en particular, el d20.
     */
    fun dadoPrincipal(sistemaId: String): TipoDado = when (sistemaId) {
        "pbta", "fitd", "shadowrun", "shadowrun_edge", "yze" -> TipoDado.D6
        "v5", "wod", "cofd", "exalted", "coc", "ironsworn" -> TipoDado.D10
        "daggerheart" -> TipoDado.D12
        "fate" -> TipoDado.FATE
        "rolesencia" -> TipoDado.LEGENDARIO
        else -> TipoDado.D20
    }
}
