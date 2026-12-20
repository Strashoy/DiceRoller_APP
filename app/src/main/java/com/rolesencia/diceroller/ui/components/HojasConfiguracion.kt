package com.rolesencia.diceroller.ui.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.BuildConfig

import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.ui.texto.texto
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.discord.ConfigDiscord
import com.rolesencia.diceroller.domain.reglas.CampoParametro
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ModoDecision
import com.rolesencia.diceroller.ui.viewmodel.MetricasTirada
import com.rolesencia.diceroller.ui.viewmodel.PruebaDiscord
import com.rolesencia.pro.ui.HojaInferior

/** Encabezado común de las hojas inferiores. */
@Composable
internal fun TituloHoja(texto: String) {
    Text(
        texto,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = LocalAcento.current,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun Seccion(titulo: String) {
    Text(
        titulo.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    )
}

/**
 * Lo que cambia de una tirada a otra (modificador, dificultad, ventaja). Va en su propia hoja, a un
 * toque del botón de lanzar: es lo que el jugador toca entre tirada y tirada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaParametros(
    parametros: ParametrosTirada,
    usaModificador: Boolean,
    campoObjetivo: CampoParametro?,
    habilitado: Boolean,
    onModificador: (Int) -> Unit,
    onObjetivo: (Int) -> Unit,
    onQuitarObjetivo: () -> Unit,
    onConservar: (Conservar) -> Unit,
    onTiradaSugerida: () -> Unit,
    onCerrar: () -> Unit
) {
    HojaInferior(onCerrar) {
        OcultarBarrasEnHoja()
        TituloHoja(stringResource(R.string.ui_tirada))
        Column(
            // Desliza: en pantallas bajas el último botón quedaba fuera de alcance.
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ControlesParametros(
                parametros = parametros,
                usaModificador = usaModificador,
                campoObjetivo = campoObjetivo,
                onModificador = onModificador,
                onObjetivo = onObjetivo,
                onQuitarObjetivo = onQuitarObjetivo,
                onConservar = onConservar,
                habilitado = habilitado
            )
            BotonSecundario(onClick = { onTiradaSugerida(); onCerrar() }, enabled = habilitado) {
                Text(stringResource(R.string.ui_volver_sugerida))
            }
        }
    }
}

/** Resumen de una línea de los parámetros, para el botón de la barra inferior; null si no hay nada que decir. */
@Composable
fun resumenParametros(parametros: ParametrosTirada, usaModificador: Boolean, campoObjetivo: CampoParametro?): String? {
    val etiqueta = campoObjetivo?.etiqueta?.texto()
    val ventaja = stringResource(R.string.ui_con_ventaja)
    val desventaja = stringResource(R.string.ui_con_desventaja)
    val sin = etiqueta?.let { stringResource(R.string.ui_sin_x_minuscula, it) }
    val partes = buildList {
        if (usaModificador) add(if (parametros.modificador >= 0) "+${parametros.modificador}" else "${parametros.modificador}")
        if (campoObjetivo != null) {
            val objetivo = parametros.objetivo ?: campoObjetivo.inicial
            add(if (objetivo != null) "$etiqueta $objetivo" else sin!!)
        }
        when (parametros.conservar) {
            Conservar.MAYOR -> add(ventaja)
            Conservar.MENOR -> add(desventaja)
            Conservar.TODOS -> Unit
        }
    }
    return if (partes.isEmpty()) null else partes.joinToString(" · ")
}

/**
 * Ajustes que se tocan poco: modo de decisión, mesa, sonido y pantalla. Antes estaban todos
 * apilados debajo de la mesa; ahora la mesa ocupa la pantalla y estos viven detrás del engranaje.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaAjustes(
    modo: ModoDecision,
    habilitado: Boolean,
    onModo: (ModoDecision) -> Unit,
    pool: List<DadoEnMesa>,
    elegirValores: Boolean,
    valoresElegidos: Map<Int, Int>,
    onToggleElegir: () -> Unit,
    onCiclarValor: (Int) -> Unit,
    metricas: MetricasTirada?,
    hayTorre: Boolean,
    materialMesa: MaterialMesa,
    onMaterialMesa: (MaterialMesa) -> Unit,
    audio: Boolean,
    onAudio: () -> Unit,
    vibracion: Boolean,
    onVibracion: () -> Unit,
    pantallaEncendida: Boolean,
    onPantallaEncendida: () -> Unit,
    pantallaCompleta: Boolean,
    onPantallaCompleta: () -> Unit,
    voz: Boolean,
    onVoz: () -> Unit,
    agitar: Boolean,
    onAgitar: () -> Unit,
    zurdo: Boolean,
    onZurdo: () -> Unit,
    discord: ConfigDiscord,
    pruebaDiscord: PruebaDiscord?,
    onDiscord: (ConfigDiscord) -> Unit,
    onProbarDiscord: () -> Unit,
    onCerrar: () -> Unit,
    /** Solo debug: null oculta el interruptor "Simular Pro" (en release siempre es null). */
    proSimulado: Boolean? = null,
    onSimularPro: () -> Unit = {},
    /** "Licencias y créditos": los avisos que piden las licencias de los sistemas (29/11). */
    onLicencias: () -> Unit = {},
    /** Cuántos dados van fluidos en el lugar actual (null = sin límite) y si ese lugar es una torre (20/12). */
    dadosFluidos: Int? = null,
    fluidezEnTorre: Boolean = false,
    onVolverAMedir: () -> Unit = {}
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val alcance = rememberCoroutineScope()
    HojaInferior(onCerrar, estadoHoja) {
        OcultarBarrasEnHoja()
        TituloHoja(stringResource(R.string.ui_ajustes))
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            if (proSimulado != null) {
                Seccion(stringResource(R.string.ui_debug))
                Interruptor(stringResource(R.string.ui_simular_pro), stringResource(R.string.ui_simular_pro_detalle), proSimulado, onSimularPro)
                // Solo en las copias de prueba (20/12): cuadros/s y una barra por cuadro, arriba en el centro.
                val contextoMedidor = LocalContext.current
                Interruptor("Medidor de cuadros", "Cuadros por segundo y lo que tarda cada cuadro, arriba de todo", MedidorCuadros.activo) {
                    MedidorCuadros.alternar(contextoMedidor)
                }
                Interruptor("Guardar GIF de prueba", "Cada tirada arma el GIF como para Discord, sin publicar, en una carpeta que adb puede leer", GifPrueba.activo) {
                    GifPrueba.alternar(contextoMedidor)
                }
            }

            Seccion(stringResource(R.string.ui_discord))
            // A media altura el teclado taparía el campo que se está escribiendo: al enfocarlo, la
            // hoja se abre entera y el campo queda a la vista.
            ApartadoDiscord(discord, pruebaDiscord, onDiscord, onProbarDiscord, alEnfocarCampo = { alcance.launch { estadoHoja.expand() } })

            if (!hayTorre) {
                Seccion(stringResource(R.string.ui_superficie_bandeja))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaterialMesa.entries.forEach { material ->
                        ChipOpcion(
                            selected = materialMesa == material,
                            onClick = { onMaterialMesa(material) },
                            label = { Text(stringResource(if (material == MaterialMesa.LONA) R.string.ui_material_tapete else R.string.ui_material_madera)) }
                        )
                    }
                }
            }

            Seccion(stringResource(R.string.ui_seccion_lanzar))
            Interruptor(stringResource(R.string.ui_agitar), stringResource(R.string.ui_agitar_detalle), agitar, onAgitar)
            FilaFluidez(dadosFluidos, fluidezEnTorre, onVolverAMedir)
            Interruptor(stringResource(R.string.ui_zurdos), stringResource(R.string.ui_zurdos_detalle), zurdo, onZurdo)

            Seccion(stringResource(R.string.ui_seccion_sonido))
            Interruptor(stringResource(R.string.ui_sonido), stringResource(R.string.ui_sonido_detalle), audio, onAudio)
            Interruptor(stringResource(R.string.ui_vibracion), stringResource(R.string.ui_vibracion_detalle), vibracion, onVibracion)
            Interruptor(stringResource(R.string.ui_voz), stringResource(R.string.ui_voz_detalle), voz, onVoz)

            Seccion(stringResource(R.string.ui_seccion_pantalla))
            Interruptor(stringResource(R.string.ui_pantalla_completa), stringResource(R.string.ui_pantalla_completa_detalle), pantallaCompleta, onPantallaCompleta)
            Interruptor(stringResource(R.string.ui_mantener_encendida), stringResource(R.string.ui_mantener_encendida_detalle), pantallaEncendida, onPantallaEncendida)

            // Lo técnico va al final: se toca una vez, si se toca. Antes abría la hoja y empujaba
            // zurdos, agitar y sonido fuera de la vista.
            // Solo en debug (Lucas, 12/12): al usuario no le suma saber quién decide el número, y le quita
            // la ilusión. En la tienda el modo lo decide la app (ModoDecision.efectivo).
            if (BuildConfig.DEBUG) {
                Seccion(stringResource(R.string.ui_seccion_avanzado))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ModoDecision.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = modo == m,
                            onClick = { onModo(m) },
                            enabled = habilitado,
                            shape = SegmentedButtonDefaults.itemShape(i, ModoDecision.entries.size),
                            // Sin el tilde: con él, "Resultado predeterminado" se cortaba en "Resultado".
                            icon = {},
                            label = { Text(stringResource(if (m == ModoDecision.FISICA_REAL) R.string.ui_modo_fisica_real else R.string.ui_modo_predeterminado), maxLines = 2, fontSize = 13.sp, lineHeight = 15.sp, textAlign = TextAlign.Center) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (modo) {
                    ModoDecision.FISICA_REAL -> ApartadoFisicaReal(metricas)
                    ModoDecision.PREDETERMINADO -> ApartadoPredeterminado(
                        pool = pool,
                        elegirValores = elegirValores,
                        valoresElegidos = valoresElegidos,
                        habilitado = habilitado,
                        onToggleElegir = onToggleElegir,
                        onCiclarValor = onCiclarValor,
                        metricas = metricas
                    )
                }
            }

            Seccion(stringResource(R.string.ui_acerca_de))
            val uriHandler = LocalUriHandler.current
            TextButton(
                onClick = { uriHandler.openUri("https://rolesencia.com/privacidad/dado-dice") },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(stringResource(R.string.ui_politica_privacidad))
            }
            TextButton(onClick = onLicencias, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.ui_licencias))
            }
        }
    }
}

@Composable
internal fun FilaFluidez(dados: Int?, enTorre: Boolean, onVolverAMedir: () -> Unit) {
    // Línea fija (20/12, decisión de Lucas): cuántos dados mueve fluido este teléfono en el lugar actual.
    var reiniciada by remember { mutableStateOf(false) }
    val lugar = stringResource(if (enTorre) R.string.ui_fluidez_torre else R.string.ui_fluidez_bandeja)
    ListItem(
        headlineContent = { Text(if (dados == null) stringResource(R.string.ui_fluidez_sin_limite, lugar) else stringResource(R.string.ui_fluidez_n, lugar, dados)) },
        // El botón va abajo y no a la derecha: a la derecha, en 320 dp con letra grande, el título quedaba en 4 renglones.
        supportingContent = {
            Column {
                Text(stringResource(if (reiniciada) R.string.ui_fluidez_reiniciada else R.string.ui_fluidez_detalle), fontSize = 12.sp)
                TextButton(onClick = { onVolverAMedir(); reiniciada = true }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)) {
                    Text(stringResource(R.string.ui_fluidez_volver))
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun Interruptor(titulo: String, detalle: String, valor: Boolean, onCambio: () -> Unit) {
    // Toda la fila es el interruptor (antes sólo respondía el control de la derecha): un objetivo
    // grande que alcanza cualquiera de los dos pulgares, y que TalkBack anuncia una sola vez.
    ListItem(
        headlineContent = { Text(titulo) },
        supportingContent = { Text(detalle, fontSize = 12.sp) },
        trailingContent = { Switch(checked = valor, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = valor, role = Role.Switch, onValueChange = { onCambio() })
    )
}
