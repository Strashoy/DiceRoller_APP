package com.rolesencia.diceroller.domain.reglas

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.reglas.sistemas.SumaLibre

/**
 * Botón "Limpiar" (F8). Pedido textual de una tester (03/12): *"pondría un botón de 'limpiar'. O no
 * hay o no encontré. Para llevar dados o modificadores o dificultades a 0 de una"*.
 *
 * Decisión de Lucas (03/12): limpiar es **volver a la primera instancia del sistema**: su tirada
 * sugerida, modificador 0, sin ventaja y el objetivo en su valor inicial (la CD opcional de D&D,
 * sin fijar). Por eso el botón va al lado del selector de sistema. **Excepción: en Suma Libre la
 * mesa queda vacía**, que es lo que pidió la tester ("dados a 0").
 */
object MesaInicial {

    fun parametros(sistema: SistemaReglas): ParametrosTirada =
        ParametrosTirada(objetivo = sistema.campoObjetivo?.inicial)

    /** Los dados que deja "Limpiar", sin skin (la pone el ViewModel). */
    fun dados(sistema: SistemaReglas): List<DadoEnMesa> =
        if (sistema.id == SumaLibre.id) emptyList() else sistema.tiradaSugerida()

    /**
     * Ya no hay nada que limpiar: mismos dados (tipo y rol; la skin y el orden no cuentan) y mismos
     * parámetros. Así el botón sólo aparece cuando sirve.
     */
    fun estaLimpia(sistema: SistemaReglas, pool: List<DadoEnMesa>, parametros: ParametrosTirada): Boolean =
        parametros == parametros(sistema) && firma(pool) == firma(dados(sistema))

    private fun firma(pool: List<DadoEnMesa>) = pool.groupingBy { it.tipo to it.rol }.eachCount()
}
