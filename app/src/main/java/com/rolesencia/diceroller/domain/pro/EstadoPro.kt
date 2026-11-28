package com.rolesencia.diceroller.domain.pro

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa

/**
 * Qué puede usar la persona. [comprado] es la copia local de la compra `pro_unlock`: la fuente de
 * verdad es Play Billing (dd-3), que la confirma o la corrige al abrir la app.
 *
 * "Probar en una tirada" no vive acá: es una marca de un solo lanzamiento en el ViewModel (como la
 * Tirada oculta) y no se guarda, así que cerrar la app a mitad de una prueba no deja nada colgado.
 */
data class EstadoPro(val comprado: Boolean = false) {

    fun puedeUsar(skin: SkinDado, sistemaId: String): Boolean = comprado || !ReglasPro.esPro(skin, sistemaId)

    fun puedeUsarTorre(id: String?): Boolean = comprado || !ReglasPro.esProTorre(id)

    /**
     * El único control de la mesa: cada dado con una skin que no se puede usar en este sistema pasa a
     * [respaldo] si esa sí se puede, y si no a "Un color por tipo". Cubre todos los caminos por los que
     * llega una skin Pro (historial, tiradas guardadas, cambio de sistema, dejar de ser Pro).
     */
    fun limpiarPool(pool: List<DadoEnMesa>, sistemaId: String, respaldo: SkinDado): List<DadoEnMesa> {
        if (comprado) return pool
        val reemplazo = if (puedeUsar(respaldo, sistemaId)) respaldo else CatalogoSkins.POR_TIPO
        return pool.map { if (puedeUsar(it.skin, sistemaId)) it else it.copy(skin = reemplazo) }
    }

    /** La skin elegida si se puede usar en este sistema; si no, "Un color por tipo". */
    fun limpiarSkin(skin: SkinDado, sistemaId: String): SkinDado =
        if (puedeUsar(skin, sistemaId)) skin else CatalogoSkins.POR_TIPO

    /** La torre si se puede usar; si no, la bandeja. */
    fun limpiarTorre(id: String?): String? = if (puedeUsarTorre(id)) id else null
}
