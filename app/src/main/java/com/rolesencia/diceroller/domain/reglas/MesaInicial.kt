package com.rolesencia.diceroller.domain.reglas

import com.rolesencia.diceroller.domain.dados.DadoEnMesa

/**
 * "Reiniciar" la mesa (F8). Pedido textual de una tester (03/12): *"pondría un botón de 'limpiar'. O
 * no hay o no encontré. Para llevar dados o modificadores o dificultades a 0 de una"*.
 *
 * Decisión de Lucas (03/12): es **volver a la primera instancia del sistema**: su tirada sugerida,
 * modificador 0, sin ventaja y el objetivo en su valor inicial (la CD opcional de D&D, sin fijar).
 * Por eso vive en la hoja de sistemas, en la fila del sistema elegido.
 */
object MesaInicial {

    fun parametros(sistema: SistemaReglas): ParametrosTirada =
        ParametrosTirada(objetivo = sistema.campoObjetivo?.inicial)

    /** Los dados que deja "Reiniciar", sin skin (la pone el ViewModel). */
    fun dados(sistema: SistemaReglas): List<DadoEnMesa> = sistema.tiradaSugerida()

    /**
     * Ya no hay nada que reiniciar: mismos dados (tipo y rol; la skin y el orden no cuentan) y mismos
     * parámetros. Así el botón sólo aparece cuando sirve.
     */
    fun estaLimpia(sistema: SistemaReglas, pool: List<DadoEnMesa>, parametros: ParametrosTirada): Boolean =
        parametros == parametros(sistema) && firma(pool) == firma(dados(sistema))

    private fun firma(pool: List<DadoEnMesa>) = pool.groupingBy { it.tipo to it.rol }.eachCount()
}
