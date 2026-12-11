package com.rolesencia.diceroller.ui.viewmodel

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.SkinDado

/** Un set propio recién borrado y lo que hace falta para dejarlo como estaba. */
data class SetBorrado(val skin: SkinDado, val posicion: Int, val eraElNormal: Boolean, val eraElEspecial: Boolean)

/** Cómo estaba el set antes de borrarlo, o null si no es uno de los del usuario. */
fun DiceRollerUiState.setABorrar(skin: SkinDado): SetBorrado? {
    val posicion = skinsPersonalizadas.indexOfFirst { it.id == skin.id }
    if (posicion < 0) return null
    return SetBorrado(skinsPersonalizadas[posicion], posicion, skinActual.id == skin.id, skinEspecial?.id == skin.id)
}

fun DiceRollerUiState.sinSet(skin: SkinDado): DiceRollerUiState = copy(
    skinsPersonalizadas = skinsPersonalizadas.filterNot { it.id == skin.id },
    skinActual = if (skinActual.id == skin.id) CatalogoSkins.POR_TIPO else skinActual,
    skinEspecial = skinEspecial?.takeIf { it.id != skin.id }
)

/**
 * "Deshacer" (11/12): el set vuelve a su lugar de la lista y, si estaba en uso, vuelve a estarlo,
 * salvo que mientras tanto se haya elegido otro.
 */
fun DiceRollerUiState.conSetRestaurado(borrado: SetBorrado): DiceRollerUiState {
    if (skinsPersonalizadas.any { it.id == borrado.skin.id }) return this
    val lista = skinsPersonalizadas.toMutableList().apply { add(borrado.posicion.coerceAtMost(size), borrado.skin) }
    return copy(
        skinsPersonalizadas = lista,
        skinActual = if (borrado.eraElNormal && skinActual.id == CatalogoSkins.POR_TIPO.id) borrado.skin else skinActual,
        skinEspecial = if (borrado.eraElEspecial && skinEspecial == null) borrado.skin else skinEspecial
    )
}
