package com.rolesencia.diceroller.ui.texto

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.texto.Traductor

/** El texto en el idioma del teléfono, dentro de la UI (se actualiza si cambia el idioma). */
@Composable
fun Texto.texto(): String = when (this) {
    is Texto.DeClave -> stringResource(clave.res(), *args.toTypedArray())
    is Texto.Literal -> texto
    is Texto.Plural, is Texto.Unido -> {
        LocalConfiguration.current // se lee para que vuelva a componerse si cambia el idioma
        texto(LocalContext.current)
    }
}

/** Lo mismo fuera de Compose: ViewModel (historial), Discord, voz. */
fun Texto.texto(contexto: Context): String = when (this) {
    is Texto.DeClave -> contexto.getString(clave.res(), *args.toTypedArray())
    is Texto.Literal -> texto
    is Texto.Plural -> contexto.resources.getQuantityString(clave.res(), cantidad, *args.toTypedArray())
    is Texto.Unido -> partes.joinToString(separador) { it.texto(contexto) }
}

/**
 * Un [Traductor] para funciones comunes que arma la UI (marcador, foto de Discord). Se renueva si
 * cambia la configuración, por ejemplo el idioma.
 */
@Composable
fun rememberTraductor(): Traductor {
    val contexto = LocalContext.current
    val configuracion = LocalConfiguration.current
    return remember(contexto, configuracion) { Traductor { it.texto(contexto) } }
}

/** El [Traductor] que recibe el ViewModel. Usa el contexto de la aplicación, nunca una Activity. */
fun traductorDe(contexto: Context): Traductor {
    val app = contexto.applicationContext
    return Traductor { it.texto(app) }
}

/**
 * Único lugar que conoce `R.string` y `R.plurals`. Exhaustivo: una [Clave] sin texto no compila.
 * Las claves marcadas `<plurals>` en [Clave] devuelven `R.plurals` y solo se usan con [Texto.Plural].
 */
private fun Clave.res(): Int = when (this) {
    Clave.RESULTADO_CRITICO -> R.string.resultado_critico
    Clave.RESULTADO_PARCIAL -> R.string.resultado_parcial
    Clave.RESULTADO_FALLO -> R.string.resultado_fallo
    Clave.SISTEMA_FITD -> R.string.sistema_fitd
    Clave.SISTEMA_FITD_CORTO -> R.string.sistema_fitd_corto
    Clave.SISTEMA_FITD_REGLAS -> R.string.sistema_fitd_reglas
    Clave.FITD_EXITO_TOTAL -> R.string.fitd_exito_total
    Clave.FITD_FALTAN_D6 -> R.string.fitd_faltan_d6
    Clave.FITD_DADO_CLAVE -> R.string.fitd_dado_clave
    Clave.RESULTADO_EXITO -> R.string.resultado_exito
    Clave.POOL_PIFIA -> R.string.pool_pifia
    Clave.POOL_EXITO_EXCEPCIONAL -> R.string.pool_exito_excepcional
    Clave.POOL_EXITOS_DE -> R.plurals.pool_exitos_de
    Clave.SISTEMA_POOL_UNOS_RESTAN -> R.string.sistema_pool_unos_restan
    Clave.SISTEMA_POOL_UNOS_RESTAN_CORTO -> R.string.sistema_pool_unos_restan_corto
    Clave.SISTEMA_POOL_10_EXPLOTA -> R.string.sistema_pool_10_explota
    Clave.SISTEMA_POOL_10_EXPLOTA_CORTO -> R.string.sistema_pool_10_explota_corto
    Clave.SISTEMA_POOL_10_DOBLE -> R.string.sistema_pool_10_doble
    Clave.SISTEMA_POOL_10_DOBLE_CORTO -> R.string.sistema_pool_10_doble_corto
    Clave.POOL_REGLAS_BASE -> R.string.pool_reglas_base
    Clave.POOL_REGLAS_DOBLE -> R.string.pool_reglas_doble
    Clave.POOL_REGLAS_UNOS -> R.string.pool_reglas_unos
    Clave.POOL_REGLAS_EXPLOTA -> R.string.pool_reglas_explota
    Clave.POOL_REGLAS_EXCEPCIONAL -> R.string.pool_reglas_excepcional
    Clave.SISTEMA_POOL_HITS -> R.string.sistema_pool_hits
    Clave.SISTEMA_POOL_HITS_CORTO -> R.string.sistema_pool_hits_corto
    Clave.SISTEMA_POOL_6_EXPLOTA -> R.string.sistema_pool_6_explota
    Clave.SISTEMA_POOL_6_EXPLOTA_CORTO -> R.string.sistema_pool_6_explota_corto
    Clave.HITS_REGLAS -> R.string.hits_reglas
    Clave.HITS_REGLA_DEL_SEIS -> R.string.hits_regla_del_seis
    Clave.HITS_GLITCH_CRITICO -> R.string.hits_glitch_critico
    Clave.HITS_EXITO_GLITCH -> R.string.hits_exito_glitch
    Clave.HITS_FALLO_GLITCH -> R.string.hits_fallo_glitch
    Clave.HITS_DE -> R.plurals.hits_de
    Clave.SISTEMA_POOL_RIESGO -> R.string.sistema_pool_riesgo
    Clave.SISTEMA_POOL_RIESGO_CORTO -> R.string.sistema_pool_riesgo_corto
    Clave.RIESGO_REGLAS -> R.string.riesgo_reglas
    Clave.RIESGO_CRITICO -> R.string.riesgo_critico
    Clave.RIESGO_FALLO -> R.string.riesgo_fallo
    Clave.RIESGO_FALLO_TOTAL -> R.string.riesgo_fallo_total
    Clave.SISTEMA_POOL_SEIS -> R.string.sistema_pool_seis
    Clave.SISTEMA_POOL_SEIS_CORTO -> R.string.sistema_pool_seis_corto
    Clave.SEIS_REGLAS -> R.string.seis_reglas
    Clave.SEIS_EXITO_EFECTOS -> R.plurals.seis_exito_efectos
    Clave.SEIS_SEISES -> R.plurals.seis_seises
    Clave.SEIS_UNOS_AL_FORZAR -> R.plurals.seis_unos_al_forzar
    Clave.SEIS_PANICO -> R.string.seis_panico
    Clave.ESPECIAL_HAMBRE -> R.string.especial_hambre
    Clave.ESPECIAL_ESTRES -> R.string.especial_estres
    Clave.ESPECIAL_MIEDO -> R.string.especial_miedo
    Clave.ESPECIAL_DESAFIO -> R.string.especial_desafio
    Clave.CAMPO_DIFICULTAD -> R.string.campo_dificultad
    Clave.CAMPO_DIFICULTAD_CORTO -> R.string.campo_dificultad_corto
    Clave.CAMPO_HABILIDAD -> R.string.campo_habilidad
    Clave.CAMPO_HABILIDAD_CORTO -> R.string.campo_habilidad_corto
    Clave.CAMPO_OPOSICION -> R.string.campo_oposicion
    Clave.CAMPO_OPOSICION_CORTO -> R.string.campo_oposicion_corto
    Clave.CAMPO_EXITOS_NECESARIOS -> R.string.campo_exitos_necesarios
    Clave.CAMPO_EXITOS_NECESARIOS_CORTO -> R.string.campo_exitos_necesarios_corto
    Clave.CAMPO_UMBRAL -> R.string.campo_umbral
    Clave.CAMPO_UMBRAL_CORTO -> R.string.campo_umbral_corto
    Clave.SISTEMA_SUMA -> R.string.sistema_suma
    Clave.SUMA_REGLAS -> R.string.suma_reglas
    Clave.SISTEMA_D20 -> R.string.sistema_d20
    Clave.SISTEMA_D20_CORTO -> R.string.sistema_d20_corto
    Clave.D20_REGLAS -> R.string.d20_reglas
    Clave.D20_NATURAL_20 -> R.string.d20_natural_20
    Clave.D20_NATURAL_1 -> R.string.d20_natural_1
    Clave.FALTA_D20 -> R.string.falta_d20
    Clave.SISTEMA_PBTA -> R.string.sistema_pbta
    Clave.SISTEMA_PBTA_CORTO -> R.string.sistema_pbta_corto
    Clave.PBTA_REGLAS -> R.string.pbta_reglas
    Clave.PBTA_EXITO_COMPLETO -> R.string.pbta_exito_completo
    Clave.SISTEMA_CYPHER -> R.string.sistema_cypher
    Clave.SISTEMA_CYPHER_CORTO -> R.string.sistema_cypher_corto
    Clave.CYPHER_REGLAS -> R.string.cypher_reglas
    Clave.CYPHER_EFECTO_MAYOR -> R.string.cypher_efecto_mayor
    Clave.CYPHER_EFECTO_MENOR -> R.string.cypher_efecto_menor
    Clave.CYPHER_DANIO -> R.string.cypher_danio
    Clave.CYPHER_INTRUSION -> R.string.cypher_intrusion
    Clave.SISTEMA_FATE -> R.string.sistema_fate
    Clave.FATE_REGLAS -> R.string.fate_reglas
    Clave.FATE_EXITO_ESTILO -> R.string.fate_exito_estilo
    Clave.FATE_EMPATE -> R.string.fate_empate
    Clave.FATE_AUMENTOS -> R.plurals.fate_aumentos
    Clave.FATE_8 -> R.string.fate_8
    Clave.FATE_7 -> R.string.fate_7
    Clave.FATE_6 -> R.string.fate_6
    Clave.FATE_5 -> R.string.fate_5
    Clave.FATE_4 -> R.string.fate_4
    Clave.FATE_3 -> R.string.fate_3
    Clave.FATE_2 -> R.string.fate_2
    Clave.FATE_1 -> R.string.fate_1
    Clave.FATE_0 -> R.string.fate_0
    Clave.FATE_M1 -> R.string.fate_m1
    Clave.FATE_M2 -> R.string.fate_m2
    Clave.SISTEMA_DAGGERHEART -> R.string.sistema_daggerheart
    Clave.SISTEMA_DAGGERHEART_CORTO -> R.string.sistema_daggerheart_corto
    Clave.DH_REGLAS -> R.string.dh_reglas
    Clave.DH_FALTAN -> R.string.dh_faltan
    Clave.DH_EXITO_ESPERANZA -> R.string.dh_exito_esperanza
    Clave.DH_EXITO_MIEDO -> R.string.dh_exito_miedo
    Clave.DH_FALLO_ESPERANZA -> R.string.dh_fallo_esperanza
    Clave.DH_FALLO_MIEDO -> R.string.dh_fallo_miedo
    Clave.SISTEMA_IRONSWORN -> R.string.sistema_ironsworn
    Clave.SISTEMA_IRONSWORN_CORTO -> R.string.sistema_ironsworn_corto
    Clave.IS_REGLAS -> R.string.is_reglas
    Clave.IS_NECESITA -> R.string.is_necesita
    Clave.IS_FUERTE -> R.string.is_fuerte
    Clave.IS_DEBIL -> R.string.is_debil
    Clave.IS_FALLO -> R.string.is_fallo
    Clave.IS_COINCIDENCIA -> R.string.is_coincidencia
    Clave.IS_DETALLE -> R.string.is_detalle
    Clave.SISTEMA_PERCENTIL -> R.string.sistema_percentil
    Clave.PCT_REGLAS -> R.string.pct_reglas
    Clave.PCT_NECESITA -> R.string.pct_necesita
    Clave.PCT_EXTREMO -> R.string.pct_extremo
    Clave.PCT_DIFICIL -> R.string.pct_dificil
    Clave.PCT_NORMAL -> R.string.pct_normal
    Clave.PCT_PIFIA -> R.string.pct_pifia
    Clave.SISTEMA_LEGENDARIO -> R.string.sistema_legendario
    Clave.SISTEMA_LEGENDARIO_CORTO -> R.string.sistema_legendario_corto
    Clave.LEG_REGLAS -> R.string.leg_reglas
    Clave.LEG_ATRIBUTO -> R.string.leg_atributo
    Clave.LEG_ATRIBUTO_EXITO -> R.string.leg_atributo_exito
    Clave.LEG_ATRIBUTO_FALLO -> R.string.leg_atributo_fallo
    Clave.LEG_SIN_DADOS -> R.string.leg_sin_dados
    Clave.LEG_EXITO -> R.string.leg_exito
    Clave.LEG_PARCIAL -> R.string.leg_parcial
    Clave.LEG_CAPACIDAD -> R.string.leg_capacidad
    Clave.LEG_FALLO -> R.string.leg_fallo
    Clave.LEG_SIMBOLO_HEPTAGRAMA -> R.string.leg_simbolo_heptagrama
    Clave.LEG_SIMBOLO_YIN_YANG -> R.string.leg_simbolo_yin_yang
    Clave.LEG_SIMBOLO_MEGA -> R.string.leg_simbolo_mega
    Clave.NOTACION_ESPECIAL -> R.string.notacion_especial
    Clave.NOTACION_SIN_DADOS -> R.string.notacion_sin_dados
}

/** La notación ("1d10 + 1d10 especial + 2") con las palabras en el idioma de la app (tanda 4c). */
@Composable
fun notacion(pool: List<DadoEnMesa>, modificador: Int): String =
    Notacion.de(pool, modificador, stringResource(R.string.notacion_especial), stringResource(R.string.notacion_sin_dados))

fun Traductor.notacion(pool: List<DadoEnMesa>, modificador: Int): String =
    Notacion.de(pool, modificador, traducir(Texto.de(Clave.NOTACION_ESPECIAL)), traducir(Texto.de(Clave.NOTACION_SIN_DADOS)))

/**
 * La notación de una tirada del historial, armada de nuevo con sus dados: la guardada quedó en el idioma
 * de ese momento ("especial"), y el historial se muestra en un solo idioma.
 */
@Composable
fun EntradaHistorial.notacionVisible(): String =
    notacion(pool, if (CatalogoSistemas.porId(sistemaId).usaModificador) parametros.modificador else 0)
