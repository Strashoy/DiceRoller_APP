package com.rolesencia.diceroller.ui.skins

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.ui.components.BotonSecundario
import com.rolesencia.diceroller.ui.components.ChipOpcion
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.apariencia.MuestrasEstilo
import androidx.compose.material3.TextButton
import com.rolesencia.pro.ui.Candado
import com.rolesencia.pro.ui.margenDeColumna
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.rolesencia.diceroller.domain.apariencia.ColoresPropios
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import kotlin.math.roundToInt
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.ColorArgb
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.IdeaSkin
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.ui.mesa3d.Fuentes
import androidx.compose.ui.text.font.FontFamily
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.apariencia.coloresDesdeImagen
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.pro.ReglasPro
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.ui.mesa3d.IconoDado3D
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento
import kotlinx.coroutines.launch

/** Qué color está editando el selector HSL. */
/** [titulo] es el recurso del texto; COLOR2 usa el nombre que le da cada estilo (Vetas, Brillos…). */
private enum class Objetivo(@StringRes val titulo: Int?) { CUERPO(R.string.cr_objetivo_cuerpo), TINTA(R.string.cr_objetivo_numeros), BORDE(R.string.cr_objetivo_aristas), COLOR2(null) }

/** Cómo estaban los colores antes de aplicar una idea o una paleta, para poder deshacer. */
private data class ColoresAntes(
    val cuerpo: Long, val tinta: Long, val borde: Long, val tintaAuto: Boolean, val bordeAuto: Boolean, val color2: Long
)

/** Pestañas del creador (29/11): cada herramienta en su página; el dado queda siempre a la vista. */
private enum class Pestana(@StringRes val titulo: Int) {
    ESTILO(R.string.cr_pestana_estilo), TIPOGRAFIA(R.string.cr_pestana_tipografia), COLOR(R.string.cr_pestana_color),
    IDEAS(R.string.cr_pestana_ideas), IMAGEN(R.string.cr_pestana_imagen), OPCIONES(R.string.cr_pestana_opciones)
}

/**
 * Creador de skins. Herramientas, de la más directa a la más creativa:
 *  1. Editor de color (tono, saturación, luz y código hex) para cuerpo, números y aristas.
 *  2. Números y aristas automáticos: negro/blanco legible y cuerpo oscurecido.
 *  3. Ideas de armonía (complementario, tríada, pastel, neón, metálico…) a partir del color elegido.
 *  4. Colores tomados de una imagen (selector de fotos): tocar un color de la paleta o usarla entera.
 * Siempre muestra el contraste de los números, para que el dado se pueda leer en la mesa.
 */
@Composable
fun CreadorSkin(
    inicial: SkinDado?,
    base: SkinDado,
    cantidadPersonalizadas: Int,
    onGuardar: (SkinDado) -> Unit,
    onCerrar: () -> Unit,
    /** Con Pro no hay candados. Sin Pro, lo Pro lleva candado pero se puede elegir y guardar (28/11). */
    proComprado: Boolean = false,
    // Opciones de la mesa (29/11): antes eran casillas del menú de skins, antes de "Crear skin".
    // Se aplican al instante, sin "Guardar".
    especial: Boolean = false,
    onToggleEspecial: () -> Unit = {},
    skinsDelSistema: Boolean = true,
    onToggleSkinsDelSistema: () -> Unit = {},
    /** Colores guardados con el "+" (29/11): van después de los prearmados, en todas las skins. */
    coloresPropios: List<Long> = emptyList(),
    onAgregarColor: (Long) -> Unit = {},
    onQuitarColor: (Long) -> Unit = {}
) {
    val partida = inicial ?: base
    val nombrePorDefecto = stringResource(R.string.cr_mi_skin_n, cantidadPersonalizadas + 1)
    val nombreVacio = stringResource(R.string.cr_mi_skin)
    var nombre by remember { mutableStateOf(inicial?.nombre ?: nombrePorDefecto) }
    var cuerpo by remember { mutableStateOf(partida.cuerpoPara(TipoDado.D6)) }
    var tintaManual by remember { mutableStateOf(partida.tinta) }
    var bordeManual by remember { mutableStateOf(partida.bordePara(TipoDado.D6)) }
    var tintaAuto by remember { mutableStateOf(inicial == null) }
    var bordeAuto by remember { mutableStateOf(inicial?.borde == null) }
    var objetivo by remember { mutableStateOf(Objetivo.CUERPO) }
    var estilo by remember { mutableStateOf(partida.estilo) }
    var color2 by remember { mutableStateOf(partida.color2Para(TipoDado.D6)) }
    var tipografia by remember { mutableStateOf(partida.tipografia) }
    var imagenes by remember { mutableStateOf(partida.imagenes) }
    val idSkin = remember { inicial?.id ?: "mia_${System.currentTimeMillis()}" }
    var paleta by remember { mutableStateOf<ResultadoPaleta?>(null) }
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    val tinta = if (tintaAuto) ColorArgb.tintaLegible(cuerpo) else tintaManual
    val borde = if (bordeAuto) ColorArgb.mezclar(cuerpo, 0xFF000000L, 0.45f) else bordeManual
    val borrador = SkinDado(
        id = idSkin,
        nombre = nombre.ifBlank { nombreVacio },
        categoria = CategoriaSkin.PERSONALIZADAS,
        cuerpo = cuerpo, tinta = tinta, borde = if (bordeAuto) null else borde,
        estilo = estilo, color2 = if (estilo.etiquetaColor2 != null) color2 else null,
        tipografia = tipografia, imagenes = if (estilo == EstiloSkin.IMAGEN) imagenes else emptyList()
    )

    // Deshacer (revisión de Lucas, 29/11): una idea o la paleta de una imagen pisan cuerpo, números y
    // aristas de golpe, y el color armado en la pestaña Color se perdía. Se guarda cómo estaba y el pie
    // ofrece volver. Editar un color a mano después confirma lo aplicado.
    var antesDeAplicar by remember { mutableStateOf<Pair<String, ColoresAntes>?>(null) }
    fun aplicarConDeshacer(nombre: String, nuevoCuerpo: Long, nuevaTinta: Long, nuevoBorde: Long, nuevoColor2: Long? = null) {
        antesDeAplicar = nombre to ColoresAntes(cuerpo, tintaManual, bordeManual, tintaAuto, bordeAuto, color2)
        cuerpo = nuevoCuerpo; tintaManual = nuevaTinta; bordeManual = nuevoBorde
        tintaAuto = false; bordeAuto = false
        if (nuevoColor2 != null) color2 = nuevoColor2
    }
    fun deshacer() {
        val (_, a) = antesDeAplicar ?: return
        cuerpo = a.cuerpo; tintaManual = a.tinta; bordeManual = a.borde; tintaAuto = a.tintaAuto; bordeAuto = a.bordeAuto
        color2 = a.color2
        antesDeAplicar = null
    }

    fun asignar(color: Long) {
        antesDeAplicar = null
        when (objetivo) {
            Objetivo.CUERPO -> cuerpo = color
            Objetivo.TINTA -> { tintaManual = color; tintaAuto = false }
            Objetivo.BORDE -> { bordeManual = color; bordeAuto = false }
            Objetivo.COLOR2 -> color2 = color
        }
    }
    val colorObjetivo = when (objetivo) { Objetivo.CUERPO -> cuerpo; Objetivo.TINTA -> tinta; Objetivo.BORDE -> borde; Objetivo.COLOR2 -> color2 }
    val selectorImagenesCara = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) scope.launch { imagenes = guardarImagenesSkin(contexto, uris, idSkin) }
    }

    val selectorImagen = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { paleta = extraerPaleta(contexto, uri) }
    }

    val pestanas = Pestana.entries
    val paginas = rememberPagerState { pestanas.size }
    val contraste = ColorArgb.contraste(cuerpo, tinta)

    val margen = margenDeColumna()
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = margen).fillMaxSize()) {
                // Arriba, fijo: el nombre y el dado. Al cambiar de pestaña o scrollear, el dado no se va (29/11).
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.cr_titulo), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LocalAcento.current)
                    OutlinedTextField(nombre, { nombre = it.take(24) }, label = { Text(stringResource(R.string.cr_nombre)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    // Vista previa en 3D con la misma malla y pintor que la mesa.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf(TipoDado.D6, TipoDado.D20, TipoDado.D10, TipoDado.D12).forEach {
                            IconoDado3D(it, RolDado.NORMAL, Modifier.size(64.dp), borrador)
                        }
                    }
                    Text(
                        stringResource(
                            R.string.cr_contraste, "%.1f".format(contraste),
                            stringResource(if (contraste >= 4.5) R.string.cr_contraste_bien else if (contraste >= 3) R.string.cr_contraste_justo else R.string.cr_contraste_poco)
                        ),
                        color = if (contraste >= 4.5) Color(0xFF35CE8D) else Color(0xFFFFB020),
                        fontSize = 14.sp
                    )
                }

                // Pestañas a la vista y tocables: deslizar también cambia de página, pero sobre un slider
                // gana el slider (por eso no alcanza con deslizar: se puede tocar).
                ScrollableTabRow(selectedTabIndex = paginas.currentPage, edgePadding = 8.dp) {
                    pestanas.forEachIndexed { i, pestana ->
                        Tab(
                            selected = paginas.currentPage == i,
                            onClick = { scope.launch { paginas.animateScrollToPage(i) } },
                            text = { Text(stringResource(pestana.titulo)) }
                        )
                    }
                }

                HorizontalPager(paginas, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { pagina ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (pestanas[pagina]) {
                            Pestana.ESTILO -> {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EstiloSkin.entries.forEach { e ->
                                        val tituloEstilo = stringResource(e.resTitulo())
                                        val coloresDeEjemplo = stringResource(R.string.cr_colores_ejemplo, tituloEstilo)
                                        ChipOpcion(selected = estilo == e, onClick = {
                                            val cambio = estilo != e
                                            estilo = e
                                            if (e.etiquetaColor2 == null && objetivo == Objetivo.COLOR2) objetivo = Objetivo.CUERPO
                                            // Elegir un estilo lo muestra con los colores que lo lucen, como una idea, con
                                            // "Deshacer" (Lucas, 29/11): Estilo es la primera pestaña, casi nunca hay colores elegidos.
                                            if (cambio) MuestrasEstilo.muestra(e)?.let { m ->
                                                val borde = ColorArgb.mezclar(m.cuerpo, 0xFF000000L, 0.45f)
                                                aplicarConDeshacer(coloresDeEjemplo, m.cuerpo, m.tinta, borde, m.color2)
                                            }
                                        }, label = { Text(tituloEstilo) },
                                            trailingIcon = if (!proComprado && ReglasPro.esPro(e)) { { Candado() } } else null)
                                    }
                                }
                                // Qué hace el estilo elegido (revisión de Lucas, 29/11).
                                Text(
                                    stringResource(R.string.cr_estilo_explicado, stringResource(estilo.resTitulo()), stringResource(estilo.resExplicacion())),
                                    fontSize = 14.sp, color = Ivory.copy(alpha = 0.85f)
                                )
                                if (estilo == EstiloSkin.IMAGEN) {
                                    BotonSecundario(onClick = {
                                        selectorImagenesCara.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }) { Text(if (imagenes.isEmpty()) stringResource(R.string.cr_elegir_imagenes) else stringResource(R.string.cr_cambiar_imagenes, imagenes.size)) }
                                }
                            }

                            Pestana.TIPOGRAFIA -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Tipografia.entries.forEach { t ->
                                    ChipOpcion(
                                        selected = tipografia == t, onClick = { tipografia = t },
                                        label = { Text(stringResource(t.resTitulo()), fontFamily = FontFamily(Fuentes.de(t))) },
                                        trailingIcon = if (!proComprado && ReglasPro.esPro(t)) { { Candado() } } else null
                                    )
                                }
                            }

                            Pestana.COLOR -> {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Objetivo.entries.forEach { o ->
                                        if (o == Objetivo.COLOR2 && estilo.etiquetaColor2 == null) return@forEach
                                        ChipOpcion(
                                            selected = objetivo == o, onClick = { objetivo = o },
                                            label = { Text(stringResource(o.titulo ?: estilo.resColor2()!!)) }
                                        )
                                    }
                                }
                                EditorColor(colorObjetivo) { asignar(it) }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ColoresPropios.prearmados.forEach { c ->
                                        Circulo(c, seleccionado = c == colorObjetivo) { asignar(c) }
                                    }
                                    // Los del usuario, después de los prearmados; mantener apretado los borra.
                                    coloresPropios.forEach { c ->
                                        Circulo(c, seleccionado = c == colorObjetivo, onLongClick = { onQuitarColor(c) }) { asignar(c) }
                                    }
                                    // El "+" guarda el color que se está editando (sliders o código hex).
                                    CirculoAgregar(ColoresPropios.sePuedeAgregar(coloresPropios, colorObjetivo, ColoresPropios.prearmados)) {
                                        onAgregarColor(colorObjetivo)
                                    }
                                }
                                if (coloresPropios.isNotEmpty()) Text(
                                    stringResource(R.string.cr_borrar_color),
                                    fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(tintaAuto, { tintaAuto = it })
                                    Text(stringResource(R.string.cr_numeros_auto), fontSize = 14.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(bordeAuto, { bordeAuto = it })
                                    Text(stringResource(R.string.cr_aristas_auto), fontSize = 14.sp)
                                }
                            }

                            Pestana.IDEAS -> {
                                Text(stringResource(R.string.cr_ideas_ayuda), fontSize = 14.sp)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IdeaSkin.entries.forEach { idea ->
                                        val tituloIdea = stringResource(idea.resTitulo())
                                        AssistChip(
                                            onClick = {
                                                val c = idea.aplicar(cuerpo)
                                                aplicarConDeshacer(tituloIdea, c.cuerpo, c.tinta, c.borde)
                                            },
                                            label = { Text(tituloIdea) }
                                        )
                                    }
                                }
                            }

                            Pestana.IMAGEN -> {
                                Text(stringResource(R.string.cr_imagen_ayuda), fontSize = 14.sp)
                                BotonSecundario(onClick = {
                                    selectorImagen.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) { Text(stringResource(R.string.cr_elegir_imagen)) }
                                val paletaDeLaImagen = stringResource(R.string.cr_paleta_imagen)
                                paleta?.let { p -> PanelPaleta(p, colorObjetivo, onElegir = { asignar(it) }) {
                                    val c = coloresDesdeImagen(p.dominante, p.muestras.map { it.color })
                                    aplicarConDeshacer(paletaDeLaImagen, c.cuerpo, c.tinta, c.borde)
                                } }
                            }

                            Pestana.OPCIONES -> {
                                Text(
                                    stringResource(R.string.cr_opciones_ayuda),
                                    fontSize = 14.sp, color = Ivory.copy(alpha = 0.7f)
                                )
                                OpcionMesa(stringResource(R.string.cr_especial), stringResource(R.string.cr_especial_detalle), especial, onToggleEspecial)
                                OpcionMesa(stringResource(R.string.cr_skins_sistema), stringResource(R.string.cr_skins_sistema_detalle), skinsDelSistema, onToggleSkinsDelSistema)
                            }
                        }
                    }
                }

                // Abajo, fijo: el aviso Pro y los dos botones.
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    antesDeAplicar?.let { (nombre, _) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.cr_aplicaste, nombre), fontSize = 14.sp, color = Ivory.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
                            TextButton(onClick = { deshacer() }) { Text(stringResource(R.string.ui_deshacer), fontWeight = FontWeight.Bold) }
                        }
                    }
                    if (!proComprado && ReglasPro.usaAlgoPro(borrador)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Candado()
                            Text(
                                stringResource(R.string.cr_usa_pro),
                                fontSize = 14.sp, color = DoradoLegendario
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                        BotonSecundario(onClick = onCerrar) { Text(stringResource(R.string.ui_cancelar)) }
                        Button(onClick = { onGuardar(borrador) }) { Text(stringResource(R.string.cr_guardar_skin)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpcionMesa(titulo: String, detalle: String, activa: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 14.sp)
            Text(detalle, fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f))
        }
        Switch(activa, { onToggle() })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Circulo(color: Long, seleccionado: Boolean, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .background(Color(color), CircleShape)
            .border(if (seleccionado) 3.dp else 1.dp, if (seleccionado) LocalAcento.current else Ivory.copy(alpha = 0.3f), CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    )
}

/** El "+" al final de los colores: guarda el que se está editando. Apagado si ya está en la fila. */
@Composable
private fun CirculoAgregar(activo: Boolean, onClick: () -> Unit) {
    val etiqueta = stringResource(R.string.cr_guardar_color)
    Box(
        Modifier
            .size(30.dp)
            .border(1.5.dp, Ivory.copy(alpha = if (activo) 0.8f else 0.25f), CircleShape)
            .clickable(enabled = activo, onClickLabel = etiqueta, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ivory.copy(alpha = if (activo) 0.9f else 0.3f))
    }
}

/**
 * Tono, saturación y brillo (HSV) con nombre, valor y su franja de color **como pista del propio
 * slider**, más el código hex. Revisión del 29/11: antes los sliders no tenían nombre, la franja era un
 * dibujo aparte (el pulgar no coincidía con el color) y en HSL la saturación no hacía nada cerca del
 * negro o del blanco.
 */
@Composable
private fun EditorColor(color: Long, onCambio: (Long) -> Unit) {
    val inicial = ColorArgb.aHsv(color)
    var h by remember { mutableFloatStateOf(inicial.h) }
    var s by remember { mutableFloatStateOf(inicial.s) }
    var v by remember { mutableFloatStateOf(inicial.v) }
    var ultimo by remember { mutableStateOf(color) }
    var textoHex by remember { mutableStateOf(ColorArgb.hex(color)) }
    if (color != ultimo) {
        // El color cambió desde afuera (otra pestaña, una idea, la imagen): se resincroniza.
        val nuevo = ColorArgb.aHsv(color)
        // Un gris no tiene tono: se conserva el último, así subir la saturación vuelve al color que había.
        if (nuevo.s > 0f) h = nuevo.h
        s = nuevo.s; v = nuevo.v
        ultimo = color
        textoHex = ColorArgb.hex(color)
    }
    fun emitir() {
        val c = ColorArgb.desdeHsv(h, s, v)
        ultimo = c
        textoHex = ColorArgb.hex(c)
        onCambio(c)
    }
    val actual = Color(ColorArgb.desdeHsv(h, s, v))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SliderColor(
            stringResource(R.string.cr_tono), "${h.roundToInt()}°", h, 0f..360f, actual,
            Brush.horizontalGradient((0..6).map { Color(ColorArgb.desdeHsv(it * 60f, 1f, 1f)) })
        ) { h = it; emitir() }
        // Ayuda en el momento (PC-16): por qué mover el tono "no hace nada".
        if (s < 0.05f || v < 0.05f) Text(
            if (v < 0.05f) stringResource(R.string.cr_brillo_cero) else stringResource(R.string.cr_saturacion_cero),
            fontSize = 12.sp, color = Ivory.copy(alpha = 0.7f)
        )
        SliderColor(
            stringResource(R.string.cr_saturacion), "${(s * 100).roundToInt()} %", s, 0f..1f, actual,
            Brush.horizontalGradient(listOf(Color(ColorArgb.desdeHsv(h, 0f, v)), Color(ColorArgb.desdeHsv(h, 1f, v))))
        ) { s = it; emitir() }
        SliderColor(
            stringResource(R.string.cr_brillo), "${(v * 100).roundToInt()} %", v, 0f..1f, actual,
            Brush.horizontalGradient(listOf(Color.Black, Color(ColorArgb.desdeHsv(h, s, 1f))))
        ) { v = it; emitir() }
        OutlinedTextField(
            value = textoHex,
            onValueChange = { t ->
                textoHex = t.take(7)
                ColorArgb.desdeHex(t)?.let { c ->
                    ultimo = c
                    val n = ColorArgb.aHsv(c)
                    if (n.s > 0f) h = n.h
                    s = n.s; v = n.v
                    onCambio(c)
                }
            },
            label = { Text(stringResource(R.string.cr_hex)) },
            singleLine = true
        )
    }
}

/** Un slider de color: nombre y valor arriba; la franja de color es la pista y el pulgar muestra el color actual. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SliderColor(
    nombre: String,
    valorTexto: String,
    valor: Float,
    rango: ClosedFloatingPointRange<Float>,
    colorActual: Color,
    pista: Brush,
    onCambio: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(nombre, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(valorTexto, fontSize = 14.sp, color = Ivory.copy(alpha = 0.7f))
        }
        Slider(
            value = valor,
            onValueChange = onCambio,
            valueRange = rango,
            thumb = {
                Box(
                    Modifier
                        .size(22.dp)
                        .background(colorActual, CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                )
            },
            track = {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pista)
                )
            }
        )
    }
}

@Composable
private fun PanelPaleta(paleta: ResultadoPaleta, actual: Long, onElegir: (Long) -> Unit, onUsarTodo: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Image(
            paleta.miniatura, contentDescription = stringResource(R.string.cr_imagen_referencia),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                paleta.muestras.forEach { m -> Circulo(m.color, seleccionado = m.color == actual) { onElegir(m.color) } }
            }
            Button(onClick = onUsarTodo) { Text(stringResource(R.string.cr_usar_paleta)) }
        }
    }
}
