package com.rolesencia.diceroller.ui.texto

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
}
