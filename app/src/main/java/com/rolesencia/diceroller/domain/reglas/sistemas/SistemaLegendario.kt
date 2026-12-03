package com.rolesencia.diceroller.domain.reglas.sistemas

import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CampoParametro
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import com.rolesencia.diceroller.domain.reglas.Veredicto
import com.rolesencia.diceroller.domain.reglas.pool

/** Símbolo del d12 legendario (portado de `DadoLogica.kt` del Lanzador Legendario). */
enum class SimboloLegendario(val rango: IntRange, val nombre: Texto) {
    HEPTAGRAMA(1..7, Texto.de(Clave.LEG_SIMBOLO_HEPTAGRAMA)),
    YING_YANG(8..9, Texto.de(Clave.LEG_SIMBOLO_YIN_YANG)),
    MEGA(10..12, Texto.de(Clave.LEG_SIMBOLO_MEGA));

    companion object {
        fun de(valor: Int): SimboloLegendario = entries.first { valor in it.rango }
    }
}

/**
 * Reglas de Rolesencia (port directo de `ReglasJuego.calcularJuicio`).
 * Dado Legendario = [TipoDado.LEGENDARIO] (por compatibilidad, también un d12 ESPECIAL).
 * El primer otro dado de la mesa es el de Atributo (d4/d6/d8/d10).
 * [ParametrosTirada.objetivo] = dificultad; 3 = tirada enfrentada.
 */
object Rolesencia : SistemaReglas {
    const val DIFICULTAD_ENFRENTADA = 3

    override val id = "rolesencia"
    // dd-7: provisorio hasta que Mito Editorial confirme si su licencia cubre usar "Leyenda".
    override val nombre = Texto.de(Clave.SISTEMA_LEGENDARIO)
    override val nombreCorto = Texto.de(Clave.SISTEMA_LEGENDARIO_CORTO)
    override val descripcion = Texto.de(Clave.LEG_REGLAS)
    override val campoObjetivo = CampoParametro(Texto.de(Clave.CAMPO_DIFICULTAD), 3..10, 4, etiquetaCorta = Texto.de(Clave.CAMPO_DIFICULTAD_CORTO))

    /** El Legendario más un dado de Atributo (d4 a d10). */
    override val tiposDeDado = listOf(TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.LEGENDARIO)

    override fun tiradaSugerida() = pool {
        agregar(TipoDado.LEGENDARIO)
        agregar(TipoDado.D6)
    }

    override fun evaluar(resultados: List<ResultadoDado>, parametros: ParametrosTirada): Veredicto {
        val legendario = resultados.firstOrNull { it.tipo == TipoDado.LEGENDARIO }
            ?: resultados.firstOrNull { it.esEspecial && it.tipo == TipoDado.D12 }
        val atributo = resultados.firstOrNull { it !== legendario && it.tipo != TipoDado.LEGENDARIO }
        val dificultad = parametros.objetivo ?: 4
        val enfrentada = dificultad == DIFICULTAD_ENFRENTADA

        val textoAtributo = atributo?.let {
            when {
                enfrentada -> Texto.de(Clave.LEG_ATRIBUTO, it.valor)
                it.valor >= dificultad -> Texto.de(Clave.LEG_ATRIBUTO_EXITO, it.valor)
                else -> Texto.de(Clave.LEG_ATRIBUTO_FALLO, it.valor)
            }
        }

        if (legendario == null) {
            if (atributo == null) return Veredicto(NivelResultado.NEUTRO, Texto.de(Clave.LEG_SIN_DADOS))
            val nivel = when {
                enfrentada -> NivelResultado.NEUTRO
                atributo.valor >= dificultad -> NivelResultado.EXITO
                else -> NivelResultado.FALLO
            }
            val titulo = when (nivel) {
                NivelResultado.EXITO -> Texto.de(Clave.RESULTADO_EXITO)
                NivelResultado.FALLO -> Texto.de(Clave.RESULTADO_FALLO)
                else -> Texto.Literal("${atributo.valor}")
            }
            return Veredicto(nivel, titulo, textoAtributo ?: Texto.VACIO, atributo.valor, setOf(atributo.dado.id))
        }

        val simbolo = SimboloLegendario.de(legendario.valor)
        val carasAtributo = atributo?.tipo?.maximo
        val (nivel, titulo) = when (simbolo) {
            SimboloLegendario.MEGA -> NivelResultado.EXITO_CRITICO to Texto.de(Clave.LEG_EXITO)
            SimboloLegendario.YING_YANG -> NivelResultado.EXITO_PARCIAL to Texto.de(Clave.LEG_PARCIAL)
            SimboloLegendario.HEPTAGRAMA -> when {
                // Sin dado de Atributo en la mesa, la app se calla (como en el original).
                carasAtributo == null -> NivelResultado.NEUTRO to Texto.VACIO
                enfrentada -> NivelResultado.NEUTRO to Texto.Literal("$carasAtributo")
                carasAtributo >= dificultad -> NivelResultado.EXITO to Texto.de(Clave.LEG_CAPACIDAD)
                else -> NivelResultado.FALLO_CRITICO to Texto.de(Clave.LEG_FALLO)
            }
        }
        // Corto a propósito: con número y titular, el marcador le da un solo renglón al detalle
        // ("Legendario: 2 (HEPTAGRAMA) · Atributo: 5 (éxito)" se cortaba en 384 dp).
        // "Heptagrama (3) · Atributo 5: éxito" / "Heptagram (3) · Attribute 5: success".
        val conValor = Texto.unido(listOf(simbolo.nombre, Texto.Literal(" (${legendario.valor})")), separador = "")
        val detalle = Texto.unido(listOfNotNull(conValor, textoAtributo))
        return Veredicto(nivel, titulo, detalle, legendario.valor, setOf(legendario.dado.id))
    }
}
