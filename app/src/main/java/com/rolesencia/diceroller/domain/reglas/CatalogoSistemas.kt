package com.rolesencia.diceroller.domain.reglas

import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.sistemas.ConteoExitos
import com.rolesencia.diceroller.domain.reglas.sistemas.CypherSystem
import com.rolesencia.diceroller.domain.reglas.sistemas.D20ContraCd
import com.rolesencia.diceroller.domain.reglas.sistemas.Daggerheart
import com.rolesencia.diceroller.domain.reglas.sistemas.FateCore
import com.rolesencia.diceroller.domain.reglas.sistemas.ForgedInTheDark
import com.rolesencia.diceroller.domain.reglas.sistemas.Ironsworn
import com.rolesencia.diceroller.domain.reglas.sistemas.LlamadaDeCthulhu
import com.rolesencia.diceroller.domain.reglas.sistemas.PoweredByTheApocalypse
import com.rolesencia.diceroller.domain.reglas.sistemas.Rolesencia
import com.rolesencia.diceroller.domain.reglas.sistemas.Shadowrun
import com.rolesencia.diceroller.domain.reglas.sistemas.SumaLibre
import com.rolesencia.diceroller.domain.reglas.sistemas.VampiroV5
import com.rolesencia.diceroller.domain.reglas.sistemas.YearZero
import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto

/** Todos los sistemas que ofrece la app, en el orden en que aparecen en el selector. */
object CatalogoSistemas {

    val MUNDO_DE_TINIEBLAS = ConteoExitos(
        id = "wod", nombre = Texto.de(Clave.SISTEMA_POOL_UNOS_RESTAN), nombreCorto = Texto.de(Clave.SISTEMA_POOL_UNOS_RESTAN_CORTO),
        tipo = TipoDado.D10, umbral = 6, unosRestan = true
    )
    val CRONICAS_DE_LA_OSCURIDAD = ConteoExitos(
        id = "cofd", nombre = Texto.de(Clave.SISTEMA_POOL_10_EXPLOTA), nombreCorto = Texto.de(Clave.SISTEMA_POOL_10_EXPLOTA_CORTO),
        tipo = TipoDado.D10, umbral = 8, explotaCon = 10, excepcional = 5
    )
    val EXALTED = ConteoExitos(
        id = "exalted", nombre = Texto.de(Clave.SISTEMA_POOL_10_DOBLE), nombreCorto = Texto.de(Clave.SISTEMA_POOL_10_DOBLE_CORTO),
        tipo = TipoDado.D10, umbral = 7, dobleCon = 10, dadosIniciales = 7
    )

    /** Con el que arranca la app en una instalación nueva (decisión de Lucas, 27/11/2026). */
    val INICIAL: SistemaReglas = PoweredByTheApocalypse

    val todos: List<SistemaReglas> = listOf(
        // Los tres primeros del selector, por decisión de Lucas (27/11/2026).
        D20ContraCd,
        PoweredByTheApocalypse,
        SumaLibre,
        Rolesencia,
        ForgedInTheDark,
        MUNDO_DE_TINIEBLAS,
        CRONICAS_DE_LA_OSCURIDAD,
        EXALTED,
        VampiroV5,
        Shadowrun(),
        Shadowrun(reglaDelSeis = true),
        YearZero,
        LlamadaDeCthulhu,
        FateCore,
        CypherSystem,
        Daggerheart,
        Ironsworn
    )

    fun porId(id: String?): SistemaReglas = todos.firstOrNull { it.id == id } ?: INICIAL
}
