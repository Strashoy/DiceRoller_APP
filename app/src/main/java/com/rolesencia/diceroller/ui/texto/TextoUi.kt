package com.rolesencia.diceroller.ui.texto

import android.content.Context
import androidx.annotation.StringRes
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
}

/** Lo mismo fuera de Compose: ViewModel (historial), Discord, voz. */
fun Texto.texto(contexto: Context): String = when (this) {
    is Texto.DeClave -> contexto.getString(clave.res(), *args.toTypedArray())
    is Texto.Literal -> texto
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

/** Único lugar que conoce `R.string`. Exhaustivo: una [Clave] sin texto no compila. */
@StringRes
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
}
