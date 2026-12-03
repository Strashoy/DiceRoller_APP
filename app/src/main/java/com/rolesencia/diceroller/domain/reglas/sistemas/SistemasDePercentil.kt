package com.rolesencia.diceroller.domain.reglas.sistemas

import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CampoParametro
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import com.rolesencia.diceroller.domain.reglas.Veredicto
import com.rolesencia.diceroller.domain.reglas.pool

/**
 * La Llamada de Cthulhu 7ª ed.: d100 "bajo" la habilidad.
 * 01 crítico · ≤ 1/5 extremo · ≤ 1/2 difícil · ≤ habilidad normal · pifia en 100 (o 96–100 si habilidad < 50).
 *
 * Se lanza un dado de decenas (d%) + un d10 de unidades. Dados de bonificación/penalización:
 * agregar más d% y elegir Menor (bonificación) o Mayor (penalización).
 */
object LlamadaDeCthulhu : SistemaReglas {
    override val id = "coc"
    override val nombre = Texto.de(Clave.SISTEMA_PERCENTIL)
    override val nombreCorto = Texto.de(Clave.SISTEMA_PERCENTIL)
    override val descripcion = Texto.de(Clave.PCT_REGLAS)
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_HABILIDAD), 1..99, 50, etiquetaCorta = Texto.de(Clave.CAMPO_HABILIDAD_CORTO))

    override fun tiradaSugerida() = pool {
        agregar(TipoDado.D100_DECENAS)
        agregar(TipoDado.D10)
    }

    /** Combina decenas + unidades. "00" + "0" = 100. */
    fun valorPercentil(decenas: Int, unidadD10: Int): Int {
        val unidades = unidadD10 % 10
        val total = decenas + unidades
        return if (total == 0) 100 else total
    }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val unidad = resultados.firstOrNull { it.tipo == TipoDado.D10 }
        val decenas = resultados.filter { it.tipo == TipoDado.D100_DECENAS }
        if (unidad == null || decenas.isEmpty()) return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.PCT_NECESITA))

        val candidatos = decenas.map { it to valorPercentil(it.valor, unidad.valor) }
        val (decenaElegida, tirada) = when (parametros.conservar) {
            Conservar.MAYOR -> candidatos.maxBy { it.second }
            Conservar.MENOR -> candidatos.minBy { it.second }
            Conservar.TODOS -> candidatos.first()
        }
        val habilidad = parametros.objetivo ?: 50
        val pifia = tirada == 100 || (habilidad < 50 && tirada >= 96)
        val (nivel, titulo) = when {
            tirada == 1 -> NivelResultado.EXITO_CRITICO to Clave.RESULTADO_CRITICO
            pifia -> NivelResultado.FALLO_CRITICO to Clave.PCT_PIFIA
            tirada <= habilidad / 5 -> NivelResultado.EXITO_CRITICO to Clave.PCT_EXTREMO
            tirada <= habilidad / 2 -> NivelResultado.EXITO to Clave.PCT_DIFICIL
            tirada <= habilidad -> NivelResultado.EXITO to Clave.PCT_NORMAL
            else -> NivelResultado.FALLO to Clave.RESULTADO_FALLO
        }
        return Veredicto(nivel, Texto.de(titulo), Texto.Literal("$tirada vs $habilidad"), tirada, setOf(decenaElegida.dado.id, unidad.dado.id))
    }
}
