package com.rolesencia.diceroller.ui.components

import com.rolesencia.diceroller.ui.texto.notacion
import com.rolesencia.diceroller.ui.texto.notacionVisible
import androidx.compose.ui.res.pluralStringResource
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.rolesencia.diceroller.domain.historial.Avisos
import kotlinx.coroutines.delay
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.rolesencia.diceroller.domain.historial.NombreGuardada
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.rolesencia.diceroller.ui.texto.texto
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.discord.EnvioDiscord
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.NaranjaCostoso
import com.rolesencia.diceroller.ui.theme.RojoSobreOscuro
import com.rolesencia.diceroller.ui.theme.VerdeExito
import com.rolesencia.diceroller.ui.theme.colorDe

/**
 * Historial y tiradas guardadas en una sola hoja, con dos pestañas:
 * - **Historial** (registro de Dice by PCalc, "game log" de D&D Beyond): cada tirada con su
 *   notación, valores y veredicto en color; "Otra vez" la repite tal cual.
 * - **Guardadas** (presets con nombre de PCalc y Dice Roller PRO+): la mesa actual se guarda con un
 *   nombre ("Espada larga") y tocarla la carga y la lanza.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaHistorial(
    historial: List<EntradaHistorial>,
    guardadas: List<TiradaGuardada>,
    notacionActual: String,
    /** Nombre propuesto al guardar (la notación, sin repetir uno existente); vacío si la mesa no tiene dados. */
    nombreSugerido: String,
    habilitado: Boolean,
    onRepetir: (EntradaHistorial) -> Boolean,
    onBorrarHistorial: () -> Unit,
    onLanzarGuardada: (TiradaGuardada) -> Boolean,
    onGuardarActual: (String) -> Unit,
    onBorrarGuardada: (TiradaGuardada) -> Unit,
    onCerrar: () -> Unit,
    /** Tiradas que todavía esperan publicarse en Discord (por su instante). */
    pendientesDiscord: Set<Long> = emptySet(),
    /** 0 = Historial, 1 = Guardadas (el atajo "Guardar esta tirada" abre directo en la segunda). */
    pestanaInicial: Int = 0,
    onRestaurarHistorial: (List<EntradaHistorial>) -> Unit = {},
    onRestaurarGuardada: (TiradaGuardada) -> Unit = {}
) {
    var pestana by remember { mutableIntStateOf(if (pestanaInicial == 1 || (historial.isEmpty() && guardadas.isNotEmpty())) 1 else 0) }
    // Lo último que se borró en esta hoja, para poder deshacerlo sin salir de ella. (Los avisos de la
    // pantalla quedan tapados por la hoja, así que el "Deshacer" va adentro.)
    var historialBorrado by remember { mutableStateOf<List<EntradaHistorial>>(emptyList()) }
    var guardadaBorrada by remember { mutableStateOf<TiradaGuardada?>(null) }
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val alcance = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estadoHoja,
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        OcultarBarrasEnHoja()
        // Con el teclado abierto la hoja sube entera y la lista se achica (en vez de quedar tapada).
        Column(Modifier.imePadding()) {
        PrimaryTabRow(selectedTabIndex = pestana, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Tab(pestana == 0, { pestana = 0 }, text = { Text(stringResource(R.string.ui_historial)) })
            Tab(pestana == 1, { pestana = 1 }, text = { Text(stringResource(R.string.ui_guardadas_n, guardadas.size)) })
        }
        when (pestana) {
            0 -> {
                if (historialBorrado.isNotEmpty()) FilaDeshacer(stringResource(R.string.ui_borraste_historial, historialBorrado.size)) {
                    onRestaurarHistorial(historialBorrado)
                    historialBorrado = emptyList()
                }
                PestanaHistorial(
                    historial, habilitado, pendientesDiscord,
                    onRepetir = { if (onRepetir(it)) onCerrar() },
                    onBorrar = { historialBorrado = historial; onBorrarHistorial() }
                )
            }
            else -> {
                guardadaBorrada?.let { borrada ->
                    FilaDeshacer(stringResource(R.string.ui_borraste_x, borrada.nombre)) {
                        onRestaurarGuardada(borrada)
                        guardadaBorrada = null
                    }
                }
                PestanaGuardadas(
                    guardadas, notacionActual, nombreSugerido, habilitado,
                    onLanzar = { if (onLanzarGuardada(it)) onCerrar() },
                    onGuardar = onGuardarActual,
                    onBorrar = { guardadaBorrada = it; onBorrarGuardada(it) },
                    // Al escribir el nombre la hoja se abre entera: a media altura el teclado tapa el campo.
                    alEnfocarCampo = { alcance.launch { estadoHoja.expand() } }
                )
            }
        }
        }
    }
}

/** "Borraste… · Deshacer": la pauta de Material para lo que se borra de un toque. */
@Composable
internal fun FilaDeshacer(texto: String, onDeshacer: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        TextButton(onClick = onDeshacer, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ui_deshacer), fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun PestanaHistorial(
    historial: List<EntradaHistorial>,
    habilitado: Boolean,
    pendientesDiscord: Set<Long>,
    onRepetir: (EntradaHistorial) -> Unit,
    onBorrar: () -> Unit
) {
    if (historial.isEmpty()) {
        Vacio(stringResource(R.string.ui_historial_vacio_titulo), stringResource(R.string.ui_historial_vacio_texto))
        return
    }
    // Borrar va arriba y fijo: al final de la lista quedaba escondido detrás de todas las tiradas.
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            pluralStringResource(R.plurals.ui_tiradas_n, historial.size, historial.size),
            fontSize = 13.sp, color = Ivory.copy(alpha = 0.7f), modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onBorrar) { Text(stringResource(R.string.ui_borrar_historial)) }
    }
    HorizontalDivider(color = Ivory.copy(alpha = 0.08f))
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
        items(historial, key = { it.instante }) { e ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // El punto de color repite el del marcador: se reconoce de un vistazo cómo salió.
                Box(Modifier.size(12.dp).background(colorDe(e.nivel), CircleShape))
                Column(Modifier.weight(1f)) {
                    // 11/12 (Gate Visual): el título usa todo el ancho; la hora baja a la última línea, junto a
                    // Discord. Al lado del título lo cortaba en 320 dp ("Fallo con Esper…").
                    Text(e.titulo.texto(), color = colorDe(e.nivel), fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    // Qué se tiró y qué salió, una línea cada uno (Lucas, 11/12): juntos en dos líneas, la
                    // suma de los resultados quedaba cortada.
                    Text(e.notacionVisible(), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // Lo que salió, una sola vez: el detalle del sistema ("2 + 5 = 7", ya con el modificador)
                    // y, si el sistema no da detalle, los valores sueltos. Las dos juntas se repetían.
                    val resultados = e.detalle.texto().takeIf { it.isNotBlank() } ?: e.valores
                    Text(resultados, fontSize = 13.sp, color = Ivory.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // Qué pasó con su publicación en Discord (nada, si no se publicó).
                    val discord = when {
                        e.instante in pendientesDiscord -> stringResource(R.string.ui_discord_esperando) to NaranjaCostoso
                        e.discord == EnvioDiscord.ENVIADA -> stringResource(R.string.ui_discord_enviada) to VerdeExito
                        e.discord == EnvioDiscord.NO_ENVIADA -> stringResource(R.string.ui_discord_no_enviada) to RojoSobreOscuro
                        else -> null
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(hace(e.instante), fontSize = 11.sp, color = Ivory.copy(alpha = 0.55f), maxLines = 1)
                        if (discord != null) Text(discord.first, fontSize = 11.sp, color = discord.second, maxLines = 1)
                    }
                }
                TextButton(onClick = { onRepetir(e) }, enabled = habilitado) { Text(stringResource(R.string.ui_otra_vez)) }
            }
            HorizontalDivider(color = Ivory.copy(alpha = 0.08f))
        }
    }
}

@Composable
private fun ColumnScope.PestanaGuardadas(
    guardadas: List<TiradaGuardada>,
    notacionActual: String,
    nombreSugerido: String,
    habilitado: Boolean,
    onLanzar: (TiradaGuardada) -> Unit,
    onGuardar: (String) -> Unit,
    onBorrar: (TiradaGuardada) -> Unit,
    alEnfocarCampo: () -> Unit = {}
) {
    // Viene prellenado con la notación: en el caso común basta tocar "Guardar".
    var campo by remember { mutableStateOf(TextFieldValue(nombreSugerido)) }
    val nombre = campo.text
    // Confirmación del guardado (N4): en las pruebas la persona preguntó "¿se guardó?". Se cierra el
    // teclado, se avisa con el nombre y se resalta el ítem nuevo unos segundos.
    var recienGuardada by remember { mutableStateOf<String?>(null) }
    val teclado = LocalSoftwareKeyboardController.current
    val foco = LocalFocusManager.current
    val lista = rememberLazyListState()
    LaunchedEffect(recienGuardada, guardadas.size) {
        val nombreNuevo = recienGuardada ?: return@LaunchedEffect
        val pos = Avisos.posicionDe(guardadas, nombreNuevo)
        if (pos >= 0) lista.animateScrollToItem(pos)
        delay(3500)
        recienGuardada = null
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(stringResource(R.string.ui_guardar_mesa_actual, notacionActual), fontSize = 13.sp, color = Ivory.copy(alpha = 0.75f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = campo,
                onValueChange = { campo = if (it.text.length > NombreGuardada.MAX) campo else it },
                placeholder = { Text(stringResource(R.string.ui_ejemplo_nombre_guardada)) },
                singleLine = true,
                modifier = Modifier.weight(1f).onFocusChanged {
                    if (it.isFocused) {
                        // Al tocar el campo queda todo seleccionado: escribir reemplaza el nombre propuesto.
                        campo = campo.copy(selection = TextRange(0, campo.text.length))
                        alEnfocarCampo()
                    }
                }
            )
            FilledTonalButton(
                onClick = {
                    onGuardar(nombre)
                    recienGuardada = nombre.trim().take(NombreGuardada.MAX)
                    campo = TextFieldValue("")
                    foco.clearFocus()
                    teclado?.hide()
                },
                enabled = nombre.isNotBlank(),
                modifier = Modifier.heightIn(min = 56.dp)
            ) { Text(stringResource(R.string.ui_guardar)) }
        }
    }
    recienGuardada?.let { nuevo ->
        Text(
            stringResource(R.string.ui_guardada_x, Avisos.nombreCorto(nuevo)), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = VerdeExito,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    if (guardadas.isEmpty()) {
        Vacio(stringResource(R.string.ui_guardadas_vacio_titulo), stringResource(R.string.ui_guardadas_vacio_texto))
        return
    }
    // weight(fill = false): con el teclado abierto la lista toma lo que sobra, no se corta.
    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 440.dp), state = lista) {
        items(guardadas, key = { it.nombre }) { t ->
            val nueva = recienGuardada?.equals(t.nombre, ignoreCase = true) == true
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(if (nueva) VerdeExito.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(enabled = habilitado) { onLanzar(t) }
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(t.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        // `nombre` es un Texto: sin .texto() se mostraba su toString() ("Literal(texto=…)").
                        notacion(t.pool, t.parametros.modificador) + " · " + CatalogoSistemas.porId(t.sistemaId).nombre.texto(),
                        fontSize = 12.sp, color = Ivory.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(stringResource(R.string.ui_lanzar), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                val descBorrar = stringResource(R.string.ui_borrar_x, t.nombre)
                IconButton(
                    onClick = { onBorrar(t) },
                    modifier = Modifier.semantics { contentDescription = descBorrar }
                ) { Text("✕", color = Ivory.copy(alpha = 0.6f)) }
            }
            HorizontalDivider(color = Ivory.copy(alpha = 0.08f))
        }
    }
}

@Composable
private fun Vacio(titulo: String, texto: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(texto, fontSize = 13.sp, color = Ivory.copy(alpha = 0.7f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/**
 * "hace 3 min", "ayer"… en el idioma del teléfono; en el primer minuto, "Ahora" (y no "Hace 0 minutos").
 * Antes decía "Recién": una tester mexicana avisó que fuera del Río de la Plata suena raro (02/12).
 * "Recientemente" cortaba el título a 320 dp ("Éxito parc…"), por eso es una palabra corta.
 */
@Composable
private fun hace(instante: Long): String {
    val ahora = System.currentTimeMillis()
    if (ahora - instante < DateUtils.MINUTE_IN_MILLIS) return stringResource(R.string.historial_hace_un_momento)
    return DateUtils.getRelativeTimeSpanString(instante, ahora, DateUtils.MINUTE_IN_MILLIS).toString()
}
