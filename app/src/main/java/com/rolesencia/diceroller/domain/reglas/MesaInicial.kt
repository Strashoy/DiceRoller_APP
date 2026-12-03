package com.rolesencia.diceroller.domain.reglas

import com.rolesencia.diceroller.domain.dados.DadoEnMesa

/**
 * Botón "Limpiar" (F8). Pedido textual de una tester (03/12): *"pondría un botón de 'limpiar'. O no
 * hay o no encontré. Para llevar dados o modificadores o dificultades a 0 de una"*.
 *
 * Limpiar = **mesa sin dados**, modificador 0, sin ventaja y el objetivo en su valor inicial: "a 0"
 * literal no sirve para el objetivo (hay dificultades cuyo rango no incluye el 0, como 5..30),
 * y la CD opcional de D&D queda sin fijar.
 */
object MesaInicial {

    fun parametros(sistema: SistemaReglas): ParametrosTirada =
        ParametrosTirada(objetivo = sistema.campoObjetivo?.inicial)

    /** Ya no hay nada que limpiar: sin dados y con los parámetros de fábrica. Así el botón sólo aparece cuando sirve. */
    fun estaLimpia(sistema: SistemaReglas, pool: List<DadoEnMesa>, parametros: ParametrosTirada): Boolean =
        pool.isEmpty() && parametros == parametros(sistema)
}
