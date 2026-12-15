package com.rolesencia.diceroller.ui.viewmodel

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.reglas.MesaInicial
import com.rolesencia.diceroller.domain.reglas.SistemaReglas

/**
 * Cambiar de sistema arma su tirada sugerida. 15/12: con "Sets del sistema de juego" prendido, el sistema
 * nuevo pone sus sets aunque en el anterior se haya elegido uno a mano; apagado, sigue el elegido.
 */
fun DiceRollerUiState.conSistema(nuevo: SistemaReglas): DiceRollerUiState {
    val estado = copy(setAManoEn = setAManoEn?.takeIf { it == nuevo.id })
    return estado.copy(
        sistema = nuevo,
        pool = nuevo.tiradaSugerida().map { d -> d.copy(skin = estado.skinPara(d.rol, nuevo)) },
        parametros = MesaInicial.parametros(nuevo)
    )
}

/**
 * Elegir un set a mano gana sobre los del sistema de juego en el sistema abierto (15/12: hasta cambiar de
 * sistema; antes apagaba "Sets del sistema de juego" para siempre y había que volver a prenderlo) y repinta
 * en el acto los dados que ya están en la mesa (P1-15). Solo cambia el color: no los mueve ni borra el
 * resultado de la última tirada. El Legendario sigue dorado y los especiales conservan las aristas rojas,
 * porque eso lo decide el dibujo según tipo y rol, no el set. No mira el Pro: eso lo decide quien llama.
 */
fun DiceRollerUiState.conSetElegido(skin: SkinDado): DiceRollerUiState {
    // 03/12: con "Agregar como especial" prendido, el set es el de los especiales y sólo repinta esos; si
    // no, el de los normales. El otro rol se queda con el color que tenía (si lo ponía el sistema, ese set
    // pasa a ser el suyo), así la mesa mezcla colores.
    val id = sistema.id
    val sistemaManda = mandaElSistema()
    val nuevo = if (especialSiguiente) copy(
        skinEspecial = skin,
        skinActual = (if (sistemaManda) CatalogoSkins.sugeridaPara(id, false) else null) ?: skinActual
    ) else copy(
        skinActual = skin,
        skinEspecial = (if (sistemaManda) CatalogoSkins.sugeridaPara(id, true) else null) ?: skinEspecial
    )
    val pintar: (DadoEnMesa) -> Boolean = if (especialSiguiente) { d -> d.rol == RolDado.ESPECIAL }
        else { d -> d.rol == RolDado.NORMAL || nuevo.skinEspecial == null }
    val listo = nuevo.copy(setAManoEn = id)
    if (mesaOcupada) return listo
    return listo.copy(
        pool = pool.map { if (pintar(it)) it.copy(skin = skin) else it },
        dadosEnMesa = dadosEnMesa.map { if (pintar(it.dado)) it.copy(dado = it.dado.copy(skin = skin)) else it }
    )
}

/**
 * "Guardar set" del creador (11/12): guarda (o reemplaza, si ya existe el id) y lo elige igual que si se
 * tocara en la lista. Antes solo lo guardaba, y con "Sets del sistema de juego" prendido ganaba el del
 * sistema: el set nuevo no se veía. Uno con algo Pro se guarda igual, pero sin Pro no se elige: queda en
 * "Mis sets" con candado (28/11).
 */
fun DiceRollerUiState.conSetGuardado(skin: SkinDado): DiceRollerUiState {
    val conLista = copy(skinsPersonalizadas = skinsPersonalizadas.filterNot { it.id == skin.id } + skin)
    return if (estadoPro.puedeUsar(skin, sistema.id)) conLista.conSetElegido(skin) else conLista
}
