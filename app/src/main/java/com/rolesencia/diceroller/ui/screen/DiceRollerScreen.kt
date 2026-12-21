package com.rolesencia.diceroller.ui.screen

import com.rolesencia.diceroller.domain.rendimiento.LugarFluidez
import com.rolesencia.pro.ui.EstiloPro
import com.rolesencia.pro.ui.LocalEstiloPro
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import com.rolesencia.diceroller.domain.reglas.MesaInicial
import com.rolesencia.diceroller.ui.texto.notacion
import com.rolesencia.diceroller.ui.components.resTorre
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import com.rolesencia.diceroller.ui.components.HojaLicencias
import com.rolesencia.pro.dominio.AvisoTienda
import androidx.compose.ui.platform.LocalContext
import com.rolesencia.diceroller.ui.components.titulo
import com.rolesencia.diceroller.ui.components.textosProbadorDadoDice
import com.rolesencia.diceroller.ui.components.ofertaDadoDice
import com.rolesencia.pro.ui.Candado
import com.rolesencia.pro.ui.HojaVentaPro
import com.rolesencia.pro.ui.BarraProbador
import com.rolesencia.pro.ui.margenDeColumna
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.activity.compose.BackHandler
import com.rolesencia.diceroller.BuildConfig
import com.rolesencia.diceroller.ui.theme.ConAmbiente
import com.rolesencia.diceroller.ui.components.BotonGema
import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.PaletasAmbiente
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.BorderStroke
import com.rolesencia.diceroller.ui.components.estiloCentradoEnCirculo
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.rolesencia.diceroller.ui.components.barrasOcultas
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowInsetsControllerCompat
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.texto.Traductor
import com.rolesencia.diceroller.ui.texto.rememberTraductor
import com.rolesencia.diceroller.ui.texto.texto
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.sensorial.AgitarParaLanzar
import com.rolesencia.diceroller.sensorial.FeedbackTactil
import com.rolesencia.diceroller.sensorial.rememberLectorVoz
import com.rolesencia.diceroller.tirada.Gesto
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.diceroller.ui.components.CarruselDados
import com.rolesencia.diceroller.ui.components.LetraConTope
import com.rolesencia.diceroller.ui.components.altoMarcador
import com.rolesencia.diceroller.ui.components.HojaAjustes
import com.rolesencia.diceroller.ui.components.HojaHistorial
import com.rolesencia.diceroller.ui.components.ObjetivoPro
import com.rolesencia.diceroller.domain.historial.Avisos
import com.rolesencia.diceroller.domain.historial.NombreGuardada
import com.rolesencia.diceroller.ui.components.HojaParametros
import com.rolesencia.diceroller.ui.components.SelectorSistema
import com.rolesencia.diceroller.ui.components.SolapaDados
import com.rolesencia.diceroller.ui.components.resumenParametros
import com.rolesencia.diceroller.ui.mesa3d.MesaDados3D
import com.rolesencia.diceroller.ui.skins.CreadorSkin
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.toArgb
import com.rolesencia.diceroller.ui.mesa3d.PedidoFoto
import com.rolesencia.diceroller.ui.mesa3d.AnticipoFoto
import com.rolesencia.diceroller.ui.mesa3d.TarjetaTirada
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalConfiguration
import com.rolesencia.diceroller.domain.reglas.Veredicto
import com.rolesencia.diceroller.domain.reglas.totalFueraDelTitulo
import com.rolesencia.diceroller.ui.components.FilaAtajos
import com.rolesencia.diceroller.ui.theme.DarkBlueFantasia
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.NaranjaCostoso
import com.rolesencia.diceroller.ui.theme.RojoSobreOscuro
import com.rolesencia.diceroller.ui.theme.VerdeExito
import com.rolesencia.diceroller.ui.theme.colorDe
import com.rolesencia.diceroller.ui.viewmodel.AvisoDiscord
import com.rolesencia.diceroller.ui.viewmodel.avisoDiscord
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerUiState
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerViewModel
import com.rolesencia.diceroller.ui.viewmodel.Suma
import com.rolesencia.diceroller.ui.viewmodel.mesaOcupada

/**
 * Pantalla única, a pantalla completa: la mesa 3D ocupa todo y la interfaz flota encima.
 *
 * Cómo se reparte (de arriba hacia abajo, ver capítulo 12 de la bitácora):
 * - Barra superior: sistema de juego, dónde se lanza (bandeja o torre) y ajustes.
 * - Marcador (HUD): el veredicto de la tirada, o una pista de qué hacer.
 * - La mesa, encuadrada en el área que no tapa la interfaz.
 * - Barra inferior, en la zona del pulgar: fichas de los dados y, debajo, Tirada · LANZAR · Dados.
 * Lo que se usa poco (modo de decisión, sonido, pantalla) vive en hojas inferiores.
 */
@Composable
fun DiceRollerScreen(viewModel: DiceRollerViewModel) {
    val state by viewModel.uiState.collectAsState()
    var hoja by remember { mutableStateOf(Hoja.NINGUNA) }
    var pestanaHistorial by remember { mutableIntStateOf(0) }
    var mostrarCreador by remember { mutableStateOf(false) }
    var skinEnEdicion by remember { mutableStateOf<SkinDado?>(null) }
    var abrirSolapa by remember { mutableIntStateOf(0) }
    // Lo que se tocó con candado: abre la hoja Pro. El ViewModel decide (devuelve false si no se puede usar).
    var objetivoPro by remember { mutableStateOf<ObjetivoPro?>(null) }
    // dd-3: el pago de Google necesita la Activity.
    val actividad = LocalContext.current.let { ctx ->
        generateSequence(ctx) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()
    }
    // Opción A (29/11): tocar un candado abre el probador (la mesa con lo bloqueado); "Ver Pro" abre la hoja de venta.
    var ventaAbierta by remember { mutableStateOf(false) }
    // Respuesta de la tienda que se muestra adentro de la hoja de venta (afuera quedaría tapada).
    var mensajeVenta by remember { mutableStateOf<String?>(null) }
    var cerrarSolapa by remember { mutableIntStateOf(0) }
    // La vista previa del probador sigue a objetivoPro. Salir por cualquier camino ("Volver", Atrás,
    // comprar, tirar la prueba, rotar) la borra; nunca se aplicó, así que no hay nada que revertir.
    LaunchedEffect(objetivoPro) {
        when (val o = objetivoPro) {
            is ObjetivoPro.Skin -> viewModel.previsualizarSkin(o.skin)
            is ObjetivoPro.Torre -> viewModel.previsualizarTorre(o.id)
            null -> { viewModel.cerrarVistaPrevia(); ventaAbierta = false }
        }
    }
    // La mesa ocupada (rodando, pre-simulando o sacando la foto) bloquea toda la interfaz salvo tocar la mesa.
    val ocupado = state.mesaOcupada
    // Sólo los dados rodando: el rótulo "Rodando…" y los valores del carrusel no deben depender de la foto.
    val rodando = state.estaRodando || state.preparando
    // Con la hoja Pro abierta la mesa dibuja la vista previa (29/11); la mesa real no cambia.
    val vistaPrevia = state.vistaPrevia
    // Después de "Tirar con ella" con una torre, el resultado queda en esa torre (la elegida no cambia).
    val mesaVisible = vistaPrevia?.mesa ?: state.torreEnPrueba?.mesa ?: state.mesa
    val torreEnPrueba = state.torreEnPrueba
    val modeloVisible = when {
        vistaPrevia != null -> vistaPrevia.modeloTorre
        torreEnPrueba != null -> torreEnPrueba.id
        else -> state.pruebaTorre ?: state.modeloTorre
    }
    val torre = remember(modeloVisible, mesaVisible) { modeloVisible?.let { ModelosTorre.construir(it, mesaVisible) } }
    val vista = LocalView.current
    val contextoTextos = LocalContext.current

    DisposableEffect(state.pantallaEncendida) {
        vista.keepScreenOn = state.pantallaEncendida
        onDispose { vista.keepScreenOn = false }
    }
    ModoInmersivo(state.pantallaCompleta)

    // Voz: lee cada veredicto nuevo (no el último guardado al abrir la app).
    val lector = rememberLectorVoz(state.vozHabilitada)
    val traducir = rememberTraductor()
    val abiertaEn = remember { System.currentTimeMillis() }
    val ultimaTirada = state.historial.firstOrNull()
    LaunchedEffect(ultimaTirada?.instante, lector) {
        if (lector != null && ultimaTirada != null && ultimaTirada.instante > abiertaEn) {
            lector.decir(listOf(ultimaTirada.titulo, ultimaTirada.detalle).map { traducir.traducir(it) }.filter { it.isNotBlank() }.joinToString(". "))
        }
    }

    // Agitar el teléfono = lanzar, sólo con la mesa a la vista y algo para tirar.
    AgitarParaLanzar(
        activo = state.agitarHabilitado && !ocupado && hoja == Hoja.NINGUNA && objetivoPro == null && state.pool.isNotEmpty()
    ) { fuerza ->
        vista.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        viewModel.lanzar(Gesto(Random.nextFloat() * 2f - 1f, -1f, fuerza))
    }

    // Quitar un dado con pulsación larga se puede deshacer (patrón de Material: acción + "Deshacer").
    val avisos = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    /**
     * Quitar dados siempre se puede deshacer. Una ráfaga (mantener el «−» o la tarjeta, 20/12) junta lo que quitó y,
     * al terminar, sale un solo aviso: «Quitaste 7 d6 · Deshacer» devuelve los 7.
     */
    val quitadosJuntos = remember { mutableListOf<DadoEnMesa>() }

    /** Un dado quitado: tic suave (decisión de Lucas, 20/12) y se anota para el «Deshacer». */
    fun anotarQuitado(quitado: DadoEnMesa?, vibrar: Boolean = true) {
        if (quitado == null) return
        quitadosJuntos += quitado
        if (vibrar) FeedbackTactil.ticDado(vista)
    }

    /** Terminó el toque o la ráfaga: un solo aviso con todo lo quitado. */
    fun avisarQuitados() {
        if (quitadosJuntos.isEmpty()) return
        val lista = quitadosJuntos.toList()
        quitadosJuntos.clear()
        alcance.launch {
            avisos.currentSnackbarData?.dismiss()
            val r = avisos.showSnackbar(
                contextoTextos.resources.getQuantityString(R.plurals.ui_quitaste_n, lista.size, lista.size, lista.first().tipo.etiqueta),
                actionLabel = contextoTextos.getString(R.string.ui_deshacer),
                duration = SnackbarDuration.Short
            )
            if (r == SnackbarResult.ActionPerformed) viewModel.restaurarDados(lista)
        }
    }

    /**
     * Terminó de quitar desde el panel de Dados: sin aviso (Lucas, 21/12). El aviso tapaba el último dado del panel y
     * no se podía seguir quitando; ahí el «−» queda a la vista y sumar de nuevo es un toque.
     */
    fun olvidarQuitados() = quitadosJuntos.clear()

    /** Un paso de quitar: si el grupo llegó a 0 después de varios, golpe firme en lugar del tic. */
    fun pasoQuitar(quitado: DadoEnMesa?, quedan: Int): Boolean {
        if (quitado == null) return false
        val llegoACero = quedan == 0 && quitadosJuntos.isNotEmpty()
        anotarQuitado(quitado, vibrar = !llegoACero)
        if (llegoACero) FeedbackTactil.golpeFirme(vista)
        return quedan > 0
    }

    /** Sumar con el lugar lleno: rechazo y «Máximo 30 dados» (o «Castillo: caben 28 dados» si el lugar tiene menos). */
    fun avisarTope() {
        FeedbackTactil.rechazo(vista)
        val tope = viewModel.topeDelLugar()
        val texto = if (viewModel.topeEsElDeLaApp()) {
            contextoTextos.resources.getQuantityString(R.plurals.ui_maximo_dados, tope, tope)
        } else {
            val lugar = (state.pruebaTorre ?: state.modeloTorre)?.let { contextoTextos.getString(resTorre(it)) }
                ?: contextoTextos.getString(R.string.ui_bandeja)
            contextoTextos.resources.getQuantityString(R.plurals.ui_tope_lugar, tope, lugar, tope)
        }
        alcance.launch {
            avisos.currentSnackbarData?.dismiss()
            avisos.showSnackbar(texto, duration = SnackbarDuration.Short)
        }
    }

    /** Un toque que suma: vibra como un botón, o avisa del tope. */
    fun sumarUno(sumar: () -> Suma) {
        when (sumar()) {
            Suma.SUMADO -> FeedbackTactil.clickBoton(vista)
            Suma.TOPE -> avisarTope()
            Suma.NADA -> Unit
        }
    }

    /**
     * Ráfaga de sumar (mantener el dado o el «+» del panel, 20/12). Frena en el tope del lugar y, si empezó por debajo
     * del límite de dados fluidos, también ahí (decisión de Lucas): sale el aviso de fluidez y para seguir hasta el
     * tope se vuelve a mantener. [limiteRafaga] guarda ese límite desde el primer paso hasta que se suelta.
     */
    val limiteRafaga = remember { intArrayOf(-1) }   // -1 = no hay ráfaga; 0 = sin freno de fluidez
    fun pasoSumar(sumar: () -> Suma): Boolean {
        if (limiteRafaga[0] == -1) {
            val limite = viewModel.limiteFluidez()
            limiteRafaga[0] = if (limite != null && viewModel.uiState.value.pool.size < limite) limite else 0
        }
        return when (sumar()) {
            Suma.TOPE -> { avisarTope(); false }
            Suma.NADA -> false
            Suma.SUMADO -> {
                val limite = limiteRafaga[0]
                if (limite > 0 && viewModel.uiState.value.pool.size >= limite) {
                    FeedbackTactil.golpeFirme(vista)
                    viewModel.avisarFrenoFluidez()
                    false
                } else {
                    FeedbackTactil.ticDado(vista)
                    true
                }
            }
        }
    }
    fun finSumar() { limiteRafaga[0] = -1 }

    /** F8 "Reiniciar": la mesa vuelve a la primera instancia del sistema, con "Deshacer" por si fue sin querer. */
    fun avisarLimpiada() {
        val sistemaId = state.sistema.id
        val pool = state.pool
        val parametros = state.parametros
        FeedbackTactil.clickBoton(vista)
        viewModel.limpiarMesa()
        alcance.launch {
            avisos.currentSnackbarData?.dismiss()
            val r = avisos.showSnackbar(
                contextoTextos.getString(R.string.ui_mesa_limpia), actionLabel = contextoTextos.getString(R.string.ui_deshacer),
                duration = SnackbarDuration.Short
            )
            if (r == SnackbarResult.ActionPerformed) viewModel.restaurarMesa(sistemaId, pool, parametros)
        }
    }

    // "Repetiste esta tirada · Guardar" ([PistaGuardar]): cuando los dados terminan de rodar.
    LaunchedEffect(rodando, state.pistaGuardar) {
        if (!rodando && state.pistaGuardar) {
            // En `alcance` y no acá: marcarla vista cambia la clave de este efecto, que se cancelaría
            // y se llevaría el aviso puesto.
            viewModel.pistaGuardarVista()
            alcance.launch {
                avisos.currentSnackbarData?.dismiss()
                val r = avisos.showSnackbar(
                    contextoTextos.getString(R.string.ui_pista_guardar), actionLabel = contextoTextos.getString(R.string.ui_guardar),
                    duration = SnackbarDuration.Long
                )
                if (r == SnackbarResult.ActionPerformed) { pestanaHistorial = 1; hoja = Hoja.HISTORIAL }
            }
        }
    }

    // Discord rechazó el webhook (lo borraron o cambió): el envío ya se apagó; se avisa una vez.
    LaunchedEffect(state.avisoWebhookInvalido) {
        if (state.avisoWebhookInvalido) {
            avisos.currentSnackbarData?.dismiss()
            avisos.showSnackbar(
                contextoTextos.getString(R.string.ui_webhook_invalido),
                duration = SnackbarDuration.Long
            )
            // Recién al cerrarse: marcarlo antes reiniciaría este efecto y cortaría el aviso.
            viewModel.avisoWebhookVisto()
        }
    }

    // Alto real de las barras superpuestas: la cámara encuadra la mesa en lo que queda libre.
    val densidad = LocalDensity.current
    // Se miden por fuera de los márgenes del sistema (recorte de la cámara, barra de gestos): si no,
    // en un teléfono con recorte la mesa quedaba encuadrada 36 dp más arriba de lo que se ve libre.
    var altoSuperior by remember { mutableIntStateOf(0) }
    var altoInferior by remember { mutableIntStateOf(0) }
    // Márgenes de las barras: barras del sistema y recorte de la cámara, pero NO el teclado. Esta
    // pantalla no tiene campos de texto; el teclado sólo aparece dentro de una hoja. Con
    // `safeDrawing` (que lo incluye) la barra inferior crecía con el teclado, a la mesa no le quedaba
    // alto y la app se cerraba al tocar el campo del webhook.
    val margenesBarras = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    // En tablets y plegables abiertos los controles van en una columna centrada; la mesa sigue a sangre.
    val margen = margenDeColumna()
    val areaUtil = with(densidad) { PaddingValues(start = margen, end = margen, top = altoSuperior.toDp(), bottom = altoInferior.toDp()) }

    // Mientras ruedan los dados la interfaz se aparta: lo único que importa es la tirada.
    // Se apartan despacio y vuelven rápido (150 ms) para que no parezca un parpadeo.
    val opacidadControles by animateFloatAsState(
        if (ocupado) 0.4f else 1f, tween(if (ocupado) 350 else 150), label = "controles"
    )
    // Un aviso con "Deshacer" no puede quedar tocable en medio de un rodaje: el toque se perdería.
    LaunchedEffect(ocupado) { if (ocupado) avisos.currentSnackbarData?.dismiss() }

    // Fluidez (20/12): al sumar el dado N+1, una vez por apertura de la app. Solo avisa: no quita ni frena nada.
    LaunchedEffect(state.avisoFluidez) {
        val n = state.avisoFluidez ?: return@LaunchedEffect
        // En otro alcance: marcarlo visto cambia la clave de este efecto y cancelaría el aviso a medio mostrar.
        alcance.launch {
            avisos.currentSnackbarData?.dismiss()
            avisos.showSnackbar(contextoTextos.resources.getQuantityString(R.plurals.ui_fluidez_aviso, n, n), duration = SnackbarDuration.Long)
        }
        viewModel.avisoFluidezVisto()
    }
    // Máximo por lugar (20/12): si un cambio dejaba dados que no se iban a ver, se quitaron; «Deshacer» los devuelve
    // junto con el lugar de antes. Va después del aviso de fluidez y lo reemplaza: este cambia la mesa.
    // Con una hoja abierta (por ejemplo Ajustes, al apagar «Pantalla completa») el aviso quedaría debajo y se perdería
    // «Bandeja»: espera a que se cierre.
    val sinHoja = hoja == Hoja.NINGUNA
    LaunchedEffect(state.excesoLugar, sinHoja) {
        val exceso = state.excesoLugar ?: return@LaunchedEffect
        if (!sinHoja) return@LaunchedEffect
        val lugar = exceso.lugar?.let { contextoTextos.getString(resTorre(it)) } ?: contextoTextos.getString(R.string.ui_bandeja)
        alcance.launch {
            avisos.currentSnackbarData?.dismiss()
            val r = avisos.showSnackbar(
                contextoTextos.resources.getQuantityString(R.plurals.ui_exceso_lugar, exceso.quitados, lugar, exceso.maximo, exceso.quitados),
                actionLabel = contextoTextos.getString(if (exceso.aBandeja) R.string.ui_bandeja else R.string.ui_deshacer),
                duration = SnackbarDuration.Long
            )
            if (r == SnackbarResult.ActionPerformed) viewModel.deshacerExceso() else viewModel.avisoExcesoCerrado()
        }
        viewModel.excesoLugarVisto()
    }
    val torreFluidez = state.torreEnPrueba?.id ?: state.pruebaTorre ?: state.modeloTorre
    val lugarFluidez = LugarFluidez.de(torreFluidez)

    // dd-3: avisos de la tienda (textos de la ficha §3). Con la compra lista se cierra la venta y se
    // aplica lo que se estaba probando: quien compró desde el castillo queda con el castillo.
    LaunchedEffect(state.avisoTienda) {
        val aviso = state.avisoTienda ?: return@LaunchedEffect
        val yaEsPro = aviso == AvisoTienda.COMPRA_LISTA || aviso == AvisoTienda.RESTAURADA
        if (yaEsPro) {
            when (val o = objetivoPro) {
                is ObjetivoPro.Skin -> viewModel.seleccionarSkin(o.skin)
                is ObjetivoPro.Torre -> viewModel.seleccionarLanzamiento(o.id)
                null -> Unit
            }
            objetivoPro = null
            mensajeVenta = null
        }
        val texto = when (aviso) {
            AvisoTienda.COMPRA_LISTA -> contextoTextos.getString(R.string.ui_tienda_compra_lista)
            AvisoTienda.PAGO_PENDIENTE -> contextoTextos.getString(R.string.ui_tienda_pago_pendiente)
            AvisoTienda.ERROR -> contextoTextos.getString(R.string.ui_tienda_error)
            AvisoTienda.RESTAURADA -> contextoTextos.getString(R.string.ui_tienda_restaurada)
            AvisoTienda.NADA_PARA_RESTAURAR -> contextoTextos.getString(R.string.ui_tienda_nada)
        }
        viewModel.avisoTiendaVisto()
        // Con la hoja de venta abierta, la respuesta va adentro de la hoja.
        if (!yaEsPro && ventaAbierta) { mensajeVenta = texto; return@LaunchedEffect }
        avisos.currentSnackbarData?.dismiss()
        avisos.showSnackbar(texto, duration = SnackbarDuration.Long)
    }

    // Después de "Probar en una tirada": el aviso sale cuando los dados terminan de rodar. La skin
    // probada queda en el estado hasta la próxima tirada o cambio de mesa, así que se avisa una vez.
    // Lo que se probó en la última tirada (skin o torre), para el aviso y la venta a un toque.
    val probado: ObjetivoPro? = state.skinEnPrueba?.let { ObjetivoPro.Skin(it) } ?: state.torreEnPrueba?.let { ObjetivoPro.Torre(it.id) }
    LaunchedEffect(rodando, probado) {
        if (!rodando && probado != null) {
            // Se gastó la última tirada de prueba del cupo de la torre (20/12): la hoja Pro, una sola vez.
            if (state.ventaTrasPrueba && probado is ObjetivoPro.Torre) {
                viewModel.ventaTrasPruebaVista()
                avisos.currentSnackbarData?.dismiss()
                mensajeVenta = contextoTextos.getString(R.string.pro_pruebas_terminadas, DiceRollerUiState.PRUEBAS_INICIALES_TORRE)
                objetivoPro = probado
                ventaAbierta = true
                return@LaunchedEffect
            }
            avisos.currentSnackbarData?.dismiss()
            // Última prueba posible de la torre (20/12): se avisa que la mesa vuelve a la torre propia.
            if (state.torreProbada != null) {
                val propia = contextoTextos.getString(nombreCortoEscenario(state.modeloTorre))
                val r = avisos.showSnackbar(
                    contextoTextos.getString(R.string.pro_vuelve_a_propia, propia), actionLabel = contextoTextos.getString(R.string.ui_ver_pro),
                    duration = SnackbarDuration.Long
                )
                if (r == SnackbarResult.ActionPerformed) { objetivoPro = probado; ventaAbierta = true }
                return@LaunchedEffect
            }
            val r = avisos.showSnackbar(
                contextoTextos.getString(R.string.ui_asi_se_ve_con, probado.titulo(contextoTextos)), actionLabel = contextoTextos.getString(R.string.ui_ver_pro),
                duration = SnackbarDuration.Long
            )
            // Después de la tirada de prueba, la venta a un toque: abre el probador con la hoja ya arriba.
            if (r == SnackbarResult.ActionPerformed) { objetivoPro = probado; ventaAbierta = true }
        }
    }

    // Ambiente donde se lanza: define los colores "Por tipo" y el acento de los resaltados.
    val ambiente = PaletasAmbiente.clave(modeloVisible, state.materialMesa == MaterialMesa.MADERA)
    CatalogoSkins.ambienteActivo = ambiente
    ConAmbiente(ambiente) {
    Box(Modifier.fillMaxSize().background(DarkBlueFantasia)) {
        MesaDados3D(
            mesa = mesaVisible,
            material = state.materialMesa,
            sesion = state.sesion,
            dadosQuietos = vistaPrevia?.dados ?: state.dadosEnMesa,
            destacados = state.veredicto?.dadosDestacados.orEmpty(),
            preparando = state.preparando,
            // En el probador la mesa solo se mira: lanzar tiraría con lo real, no con lo que se ve.
            puedeLanzar = !ocupado && objetivoPro == null && state.pool.isNotEmpty(),
            onCuadro = viewModel::onCuadro,
            onSesionTerminada = viewModel::onSesionTerminada,
            onFluidez = viewModel::onFluidez,
            onVistaGeneral = viewModel::volverDeLaPrueba,
            onGesto = viewModel::lanzar,
            onProporcion = viewModel::actualizarProporcionMesa,
            onAlturaEntrada = viewModel::actualizarAlturaEntrada,
            onMantenerDado = { id ->
                val quitado = state.pool.firstOrNull { it.id == id }
                if (quitado != null && !ocupado && objetivoPro == null) {
                    viewModel.quitarDado(id)
                    // La mesa ya vibró al reconocer la pulsación larga: acá no se suma otro golpe.
                    anotarQuitado(quitado, vibrar = false)
                    avisarQuitados()
                }
            },
            modifier = Modifier.fillMaxSize(),
            modelo = torre,
            areaUtil = areaUtil,
            // Probador de skins: la cámara baja a los dados para que la skin se vea de cerca.
            acercarDados = objetivoPro is ObjetivoPro.Skin,
            // Discord: la foto de los dados tal como cayeron (o la tirada animada). La mesa la arma
            // en un hilo de fondo cuando la cámara termina de bajar, y la entrega lista para enviar.
            pedidoFoto = state.fotoPedida?.let { clave ->
                state.veredicto?.let { PedidoFoto(clave, datosTarjeta(it, state, traducir), state.fotoAnimada, anticipo = state.anticipo?.id) }
            },
            anticipo = state.anticipo?.let { a ->
                remember(a.id) { AnticipoFoto(a.id, a.sesion, datosTarjeta(a.veredicto, state, traducir), a.veredicto.dadosDestacados, a.animada) }
            },
            onAdjunto = viewModel::fotoLista
        )

        // --- Arriba: barra + marcador, sobre un degradé que asegura la lectura encima de la mesa ---
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { altoSuperior = it.height }
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)))
                .windowInsetsPadding(margenesBarras.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = margen)
        ) {
            LetraConTope {
                BarraSuperior(
                    state = state,
                    ocupado = ocupado,
                    opacidad = opacidadControles,
                    onSistema = { hoja = Hoja.SISTEMA },
                    onLanzamiento = { id -> if (!viewModel.seleccionarLanzamiento(id) && id != null) objetivoPro = ObjetivoPro.Torre(id) },
                    onAjustes = { hoja = Hoja.AJUSTES }
                )
            }
            // Aire entre las píldoras y la banda (Lucas, 11/12): sin él el filo quedaba a 7 dp y se veía
            // pegado; con 8 más queda a ~15, como la fila de dados respecto de LANZAR.
            Spacer(Modifier.height(8.dp))
            Marcador(state, hayTorre = torre != null)
        }

        // Discord: qué pasó con la publicación de la tirada que está en pantalla. Flota debajo del
        // marcador sin ocupar lugar, para que aparecer y desaparecer no mueva el encuadre de la mesa.
        state.avisoDiscord?.let { aviso ->
            IndicadorDiscord(
                aviso = aviso,
                enCola = state.estadoDiscord.pendientes.size,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = with(densidad) { altoSuperior.toDp() })
            )
        }

        // --- Abajo: zona del pulgar ---
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { altoInferior = it.height }
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                .windowInsetsPadding(margenesBarras.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = margen)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Atajos: historial y tiradas guardadas, a un toque. Los de tiradas recientes (↻) se sacaron el
            // 11/12 (Lucas): confundían (F14) y en 320 dp no entraban junto a "★ Guardar".
            LetraConTope {
                FilaAtajos(
                    guardadas = state.tiradasGuardadas,
                    habilitado = !ocupado,
                    onHistorial = { pestanaHistorial = 0; hoja = Hoja.HISTORIAL },
                    onGuardar = { pestanaHistorial = 1; hoja = Hoja.HISTORIAL },
                    onLanzarGuardada = { FeedbackTactil.clickBoton(vista); viewModel.lanzarGuardada(it) },
                    puedeAlternar = state.destinoAlternar != null,
                    onAlternar = { FeedbackTactil.clickBoton(vista); viewModel.alternarTirada() },
                    modifier = Modifier.alpha(opacidadControles)
                )
            }
            // Fila de dados: «+» y «−» en las esquinas de cada tarjeta (y quitar se puede deshacer).
            CarruselDados(
                pool = state.pool,
                resultados = state.resultados,
                destacados = state.veredicto?.dadosDestacados.orEmpty(),
                estaRodando = rodando,
                habilitado = !ocupado,
                // Cambia también al terminar de cargar las preferencias: la fila se ordena con el pool real.
                sistemaId = if (state.estaCargando) "" else state.sistema.id,
                tipos = state.sistema.tiposDeDado,
                skinActual = state.skinParaAgregar,
                // El consejo «Mantené apretado un dado para quitarlo» ya no sale acá (20/12): la tarjeta no responde
                // al toque y el «−» está a la vista en su esquina.
                onAgregar = { tipo -> sumarUno { viewModel.agregarDado(tipo) } },
                onAgregarComo = { tipo, rol, skin -> sumarUno { viewModel.agregarDadoComo(tipo, rol, skin) } },
                onQuitarDeGrupo = { tipo, rol, skinId ->
                    val quitado = viewModel.quitarDeGrupo(tipo, rol, skinId)
                    val quedan = viewModel.cantidadEnGrupo(tipo, rol, skinId)
                    if (pasoQuitar(quitado, quedan)) quedan else if (quitado != null) 0 else -1
                },
                onQuitarDado = { id ->
                    val quitado = viewModel.uiState.value.pool.firstOrNull { it.id == id }
                    if (quitado != null) {
                        viewModel.quitarDado(id)
                        anotarQuitado(quitado.takeIf { d -> viewModel.uiState.value.pool.none { it.id == d.id } })
                    }
                },
                onFinQuitar = ::avisarQuitados
            )
            // (El espacio hasta los botones de abajo ya está en la fila: el mismo que arriba, ver altoFilaDados.)
            LetraConTope {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // En 66 dp de ancho no entra "+0 · CD 15 · Mayor": el botón muestra lo que más cambia
                    // (el modificador, grande) y debajo el objetivo en corto. TalkBack lee el resumen entero.
                    val campo = state.sistema.campoObjetivo
                    val botonTirada: @Composable RowScope.() -> Unit = {
                        BotonSecundario(
                            icono = R.drawable.ic_parametros,
                            destacado = if (state.sistema.usaModificador) conSignoTirada(state.parametros.modificador) else null,
                            texto = if (campo != null && state.parametros.objetivo != null) "${campo.etiquetaCorta.texto()} ${state.parametros.objetivo}" else stringResource(R.string.ui_tirada),
                            // (Sin modificador ni objetivo el resumen ya es "Tirada": no se lee "Tirada: Tirada".)
                            descripcion = resumenParametros(state.parametros, state.sistema.usaModificador, campo)
                                ?.let { stringResource(R.string.ui_tirada_resumen, it) } ?: stringResource(R.string.ui_tirada),
                            habilitado = !ocupado,
                            modifier = Modifier.weight(1f).alpha(opacidadControles),
                            onClick = { hoja = Hoja.PARAMETROS }
                        )
                    }
                    val botonDados: @Composable RowScope.() -> Unit = {
                        BotonSecundario(
                            icono = R.drawable.ic_dados,
                            texto = stringResource(R.string.ui_dados),
                            descripcion = stringResource(R.string.ui_desc_dados, state.pool.size),
                            habilitado = !ocupado,
                            modifier = Modifier.weight(1f).alpha(opacidadControles),
                            onClick = { abrirSolapa++ }
                        )
                    }
                    if (state.manoIzquierda) botonDados() else botonTirada()
                    BotonLanzar(
                        trabado = ocupado,
                        habilitado = !ocupado && state.pool.isNotEmpty(),
                        conservar = state.parametros.conservar,
                        discordActivo = state.discord.activo,
                        onLanzar = { FeedbackTactil.clickBoton(vista); viewModel.lanzar() },
                        onLanzarCon = viewModel::lanzarCon,
                        onLanzarOculta = viewModel::lanzarOculta
                    )
                    if (state.manoIzquierda) botonTirada() else botonDados()
                }
            }
        }

        // Solapa de dados (Legendario, especiales, skins): se abre con el botón "Dados".
        SolapaDados(
            pool = state.pool,
            habilitado = !ocupado,
            skinActual = state.skinParaAgregar,
            skinsPersonalizadas = state.skinsPersonalizadas,
            especial = state.especialSiguiente,
            nombreEspecial = state.sistema.nombreEspecial?.texto(),
            tipos = state.sistema.tiposDeDado,
            sistemaId = state.sistema.id,
            resaltarSkin = !state.selectorSkinDescubierto,
            onAbrirSelectorSkin = viewModel::marcarSelectorSkinDescubierto,
            onToggleEspecial = viewModel::toggleEspecialSiguiente,
            onAgregar = { tipo -> sumarUno { viewModel.agregarDado(tipo) } },
            onSumarPaso = { tipo -> pasoSumar { viewModel.agregarDado(tipo) } },
            onFinSumar = ::finSumar,
            onQuitarPaso = { tipo ->
                val quitado = viewModel.quitarUnoDeTipo(tipo)
                pasoQuitar(quitado, viewModel.uiState.value.pool.count { it.tipo == tipo })
            },
            onFinQuitar = ::olvidarQuitados,
            onElegirSkin = { skin ->
                if (!viewModel.seleccionarSkin(skin)) { objetivoPro = ObjetivoPro.Skin(skin); cerrarSolapa++ }
            },
            skinBloqueada = { !state.estadoPro.puedeUsar(it, state.sistema.id) },
            onCrearSkin = { skinEnEdicion = null; mostrarCreador = true },
            onEditarSkin = { skinEnEdicion = it; mostrarCreador = true },
            onBorrarSkin = viewModel::borrarSkin,
            onDeshacerBorrarSkin = viewModel::deshacerBorrarSkin,
            solicitudApertura = abrirSolapa,
            solicitudCierre = cerrarSolapa,
            aLaIzquierda = state.manoIzquierda
        )

        SnackbarHost(
            avisos,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = with(densidad) { altoInferior.toDp() - 8.dp }.coerceAtLeast(0.dp))   // el SnackbarHost ya trae 12 dp de margen: pegado a los atajos, sin tapar la mesa
        )

        // Probador (opción A, 29/11): la mesa muestra lo bloqueado; esta capa tapa los controles y
        // ningún toque llega a la mesa. El candado ya avisó que es Pro: acá se mira, y la venta se pide.
        objetivoPro?.let { objetivo ->
            BackHandler(enabled = !ventaAbierta) { objetivoPro = null }
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } })
            BarraProbador(
                titulo = objetivo.titulo(LocalContext.current),
                textos = textosProbadorDadoDice(),
                onVerPro = { ventaAbierta = true },
                onVolver = { objetivoPro = null },
                // Una tirada de prueba por skin o torre por día (opción C). Al tirar se sale del probador.
                onProbar = if (state.pool.isEmpty()) null else when (objetivo) {
                    is ObjetivoPro.Skin -> { { objetivoPro = null; viewModel.probarEnUnaTirada(objetivo.skin) } }
                    is ObjetivoPro.Torre -> { { objetivoPro = null; viewModel.probarTorreEnUnaTirada(objetivo.id) } }
                },
                probarAgotado = when (objetivo) {
                    is ObjetivoPro.Skin -> !viewModel.puedeProbarHoy(objetivo.skin)
                    is ObjetivoPro.Torre -> !viewModel.puedeProbarTorreHoy(objetivo.id)
                },
                // Torres (20/12): 3 tiradas de prueba y después una por día; se gastan al lanzar.
                nota = (objetivo as? ObjetivoPro.Torre)?.let { t ->
                    val quedan = viewModel.quedanPruebasTorre(t.id)
                    if (quedan > 0) LocalContext.current.resources.getQuantityString(
                        R.plurals.pro_quedan_pruebas, quedan, quedan, DiceRollerUiState.PRUEBAS_INICIALES_TORRE
                    ) else stringResource(R.string.pro_prueba_diaria)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = margen)
                    .heightIn(min = with(densidad) { altoInferior.toDp() })
            )
        }

        if (mostrarCreador) {
            CreadorSkin(
                inicial = skinEnEdicion,
                base = state.skinActual,
                cantidadPersonalizadas = state.skinsPersonalizadas.size,
                onGuardar = { viewModel.guardarSkin(it); mostrarCreador = false },
                onCerrar = { mostrarCreador = false },
                proComprado = state.estadoPro.comprado,
                especial = state.especialSiguiente,
                onToggleEspecial = viewModel::toggleEspecialSiguiente,
                skinsDelSistema = state.skinsDelSistema,
                onToggleSkinsDelSistema = viewModel::toggleSkinsDelSistema,
                coloresPropios = state.coloresPropios,
                onAgregarColor = viewModel::agregarColorPropio,
                onQuitarColor = viewModel::quitarColorPropio
            )
        }
    }

    }

    val cerrar = { hoja = Hoja.NINGUNA }
    ConAmbiente(ambiente) {
    when (hoja) {
        Hoja.NINGUNA -> Unit
        Hoja.SISTEMA -> SelectorSistema(
            actual = state.sistema,
            onElegir = viewModel::seleccionarSistema,
            puedeReiniciar = !state.estaCargando && !MesaInicial.estaLimpia(state.sistema, state.pool, state.parametros),
            onReiniciar = { avisarLimpiada() },
            onCerrar = cerrar
        )
        Hoja.HISTORIAL -> HojaHistorial(
            historial = state.historial,
            guardadas = state.tiradasGuardadas,
            notacionActual = notacion(state.pool, if (state.sistema.usaModificador) state.parametros.modificador else 0),
            nombreSugerido = NombreGuardada.sugerido(
                state.pool, notacion(state.pool, if (state.sistema.usaModificador) state.parametros.modificador else 0), state.tiradasGuardadas
            ),
            habilitado = !ocupado,
            pendientesDiscord = state.estadoDiscord.pendientes,
            pestanaInicial = pestanaHistorial,
            onRepetir = viewModel::repetir,
            onBorrarHistorial = viewModel::borrarHistorial,
            onRestaurarHistorial = viewModel::restaurarHistorial,
            onLanzarGuardada = viewModel::lanzarGuardada,
            onGuardarActual = viewModel::guardarTiradaActual,
            onBorrarGuardada = viewModel::borrarTiradaGuardada,
            onRestaurarGuardada = viewModel::restaurarTiradaGuardada,
            onCerrar = cerrar
        )
        Hoja.PARAMETROS -> HojaParametros(
            parametros = state.parametros,
            usaModificador = state.sistema.usaModificador,
            campoObjetivo = state.sistema.campoObjetivo,
            habilitado = !ocupado,
            onModificador = viewModel::cambiarModificador,
            onObjetivo = viewModel::cambiarObjetivo,
            onQuitarObjetivo = viewModel::quitarObjetivo,
            onConservar = viewModel::cambiarConservar,
            onTiradaSugerida = viewModel::restaurarTiradaSugerida,
            onCerrar = cerrar
        )
        Hoja.AJUSTES -> HojaAjustes(
            modo = state.modo,
            habilitado = !ocupado,
            onModo = viewModel::seleccionarModo,
            pool = state.pool,
            elegirValores = state.elegirValores,
            valoresElegidos = state.valoresElegidos,
            onToggleElegir = viewModel::toggleElegirValores,
            onCiclarValor = viewModel::ciclarValor,
            metricas = state.metricas,
            hayTorre = torre != null,
            materialMesa = state.materialMesa,
            onMaterialMesa = viewModel::cambiarMaterialMesa,
            audio = state.audioHabilitado,
            onAudio = viewModel::toggleAudio,
            vibracion = state.vibracionHabilitada,
            onVibracion = viewModel::toggleVibracion,
            pantallaEncendida = state.pantallaEncendida,
            onPantallaEncendida = viewModel::togglePantallaEncendida,
            pantallaCompleta = state.pantallaCompleta,
            onPantallaCompleta = viewModel::togglePantallaCompleta,
            voz = state.vozHabilitada,
            onVoz = viewModel::toggleVoz,
            agitar = state.agitarHabilitado,
            onAgitar = viewModel::toggleAgitar,
            dadosFluidos = state.fluidez[lugarFluidez]?.limite,
            fluidezLugar = torreFluidez?.let { nombreTorre(it) } ?: stringResource(R.string.ui_bandeja),
            onVolverAMedir = viewModel::volverAMedirFluidez,
            zurdo = state.manoIzquierda,
            onZurdo = viewModel::toggleZurdo,
            discord = state.discord,
            pruebaDiscord = state.pruebaDiscord,
            onDiscord = viewModel::cambiarDiscord,
            onProbarDiscord = viewModel::probarDiscord,
            proSimulado = if (BuildConfig.PRUEBAS) state.estadoPro.comprado else null,
            onSimularPro = viewModel::simularPro,
            onLicencias = { hoja = Hoja.LICENCIAS },
            onCerrar = cerrar
        )
        Hoja.LICENCIAS -> HojaLicencias(onCerrar = { hoja = Hoja.AJUSTES })
    }
    }

    // Hoja Pro: solo al tocar algo con candado. "Probar" solo para skins y con dados en la mesa (opción A, 29/11).
    // Hoja de venta: solo desde "Ver Pro" (probador o aviso después de probar). Cerrarla vuelve al probador.
    val objetivoVenta = objetivoPro
    if (objetivoVenta != null && ventaAbierta) {
        // 15/12 (P1-B y P2): la venta también toma el fondo y el acento del ambiente, con el Dado
        // Legendario arriba. El dorado queda para los candados de afuera.
        ConAmbiente(ambiente) {
        CompositionLocalProvider(LocalEstiloPro provides EstiloPro(acento = LocalAcento.current, texto = Ivory, textoSobreAcento = Color.Black)) {
        HojaVentaPro(
            oferta = ofertaDadoDice(objetivoVenta, state.tienda.porcentajeDescuento),
            precio = state.tienda.precio,
            precioSinDescuento = state.tienda.precioSinDescuento,
            pendiente = state.tienda.pendiente,
            sinProducto = state.tienda.sinProducto,
            onComprar = { mensajeVenta = null; actividad?.let { viewModel.comprarPro(it) } },
            onRestaurar = { mensajeVenta = null; viewModel.restaurarPro() },
            onCerrar = { ventaAbierta = false; mensajeVenta = null },
            mensaje = mensajeVenta,
            onReintentar = { mensajeVenta = null; viewModel.reintentarTienda() },
            cabecera = {
                Image(
                    painterResource(R.drawable.pro_dado_legendario), contentDescription = null,
                    modifier = Modifier.size(96.dp).clip(CircleShape).border(2.dp, LocalAcento.current.copy(alpha = 0.5f), CircleShape)
                )
            }
        )
        }
        }
    }
}

private enum class Hoja { NINGUNA, SISTEMA, PARAMETROS, AJUSTES, HISTORIAL, LICENCIAS }

@Composable
private fun BarraSuperior(
    state: DiceRollerUiState,
    ocupado: Boolean,
    opacidad: Float,
    onSistema: () -> Unit,
    onLanzamiento: (String?) -> Unit,
    onAjustes: () -> Unit
) {
    var menuLanzamiento by remember { mutableStateOf(false) }
    // En teléfonos angostos (320 dp) el escenario queda sólo con su ícono: la torre ya se ve en la
    // mesa, y ese lugar lo necesita el nombre del sistema para leerse entero.
    val angosta = LocalConfiguration.current.screenWidthDp < 380
    // Una torre que no es la propia está en la mesa: cuál, y con qué marca (null = la propia, sin marca).
    val previa = state.vistaPrevia?.modeloTorre?.takeIf { it != state.modeloTorre }
    val torreArriba: Pair<String, Int>? = when {
        previa != null -> previa to R.string.ui_lugar_vista_pro
        state.pruebaTorre != null -> state.pruebaTorre to R.string.ui_lugar_prueba
        state.torreProbada != null -> state.torreProbada to R.string.ui_lugar_probada
        state.torreEnPrueba != null -> state.torreEnPrueba.id to R.string.ui_lugar_probada
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).alpha(opacidad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sistema de juego: es lo que define cómo se lee la tirada, por eso va primero y con nombre.
        // Ocupa el espacio libre y usa el nombre corto ("D&D 5e (d20)"); TalkBack lee el completo.
        Box(Modifier.weight(1f)) {
            PildoraSuperior(
                icono = R.drawable.ic_sistema,
                texto = state.sistema.nombreCorto.texto(),
                descripcion = stringResource(R.string.ui_desc_sistema, state.sistema.nombre.texto()),
                habilitado = !ocupado,
                onClick = onSistema
            )
        }
        Box(Modifier.widthIn(max = 170.dp)) {
            PildoraSuperior(
                icono = R.drawable.ic_torre,
                // El botón nombra siempre la torre que se ve en la mesa (21/12, Lucas), con su marca: «Castillo · Pro» en
                // la vista previa de la hoja Pro, «· prueba» mientras se prueba, «· probada» después de la última. Con
                // marca se lee también en 320 dp, donde si no va solo el ícono.
                texto = torreArriba?.let { (id, marca) -> stringResource(marca, stringResource(nombreCortoEscenario(id))) }
                    ?: if (angosta) null else stringResource(nombreCortoEscenario(state.modeloTorre)),
                descripcion = stringResource(R.string.ui_desc_donde_se_lanza,
                    torreArriba?.let { (id, marca) -> stringResource(marca, nombreTorre(id)) }
                        ?: state.modeloTorre?.let { nombreTorre(it) } ?: stringResource(R.string.ui_bandeja)),
                habilitado = !ocupado,
                onClick = { menuLanzamiento = true }
            )
            DropdownMenu(expanded = menuLanzamiento, onDismissRequest = { menuLanzamiento = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_bandeja)) },
                    onClick = { onLanzamiento(null); menuLanzamiento = false }
                )
                ModelosTorre.ids.forEach { id ->
                    val conCandado = !state.estadoPro.puedeUsarTorre(id)
                    DropdownMenuItem(
                        text = { Text(nombreTorre(id), color = if (conCandado) Ivory.copy(alpha = 0.6f) else Color.Unspecified) },
                        trailingIcon = if (conCandado) { { Candado() } } else null,
                        onClick = { onLanzamiento(id); menuLanzamiento = false }
                    )
                }
            }
        }
        // El historial ya no está acá: vive en la fila de atajos, al alcance del pulgar.
        // Ajustes con el mismo vidrio y acento que sistema y torre (C3, Lucas 11/12): todo lo que se toca es parejo.
        PildoraSuperior(
            icono = R.drawable.ic_ajustes,
            texto = null,
            descripcion = stringResource(R.string.ui_ajustes),
            habilitado = !ocupado,
            onClick = onAjustes
        )
    }
}


@StringRes
private fun nombreCortoEscenario(id: String?): Int = when (id) {
    null -> R.string.ui_bandeja
    "madera" -> R.string.torre_madera_corto
    "castillo" -> R.string.torre_castillo_corto
    else -> R.string.torre_cuero_corto
}

/** Nombre completo de una torre en el idioma de la app ("Castillo de piedra" / "Stone castle"). */
@Composable
fun nombreTorre(id: String): String = stringResource(resTorre(id))

/** Botón tipo "píldora" translúcido: se lee sobre la mesa sin taparla. */
@Composable
private fun PildoraSuperior(
    @DrawableRes icono: Int,
    /** null = sólo el ícono, en un círculo de 48 dp. */
    texto: String?,
    descripcion: String,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val acento = LocalAcento.current
    FilledTonalButton(
        onClick = onClick,
        enabled = habilitado,
        contentPadding = PaddingValues(horizontal = if (texto == null) 0.dp else 12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = VidrioControl,
            contentColor = Ivory,
            disabledContainerColor = VidrioControl.copy(alpha = 0.5f),
            disabledContentColor = Ivory.copy(alpha = 0.4f)
        ),
        // C3 (Lucas, 11/12): los controles llevan el borde y el ícono del acento de la torre.
        border = BorderStroke(1.2.dp, acento.copy(alpha = if (habilitado) BORDE_CONTROL else 0.3f)),
        // TalkBack lee el nombre completo aunque en pantalla se vea el corto o sólo el ícono.
        modifier = modifier
            .then(if (texto == null) Modifier.size(48.dp) else Modifier.heightIn(min = 48.dp))
            .semantics { contentDescription = descripcion }
    ) {
        Icon(
            painterResource(icono),
            contentDescription = null,
            tint = if (habilitado) acento else acento.copy(alpha = 0.4f),
            modifier = Modifier.size(if (texto == null) 22.dp else 18.dp)
        )
        if (texto != null) {
            Spacer(Modifier.width(8.dp))
            Text(texto, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * LANZAR: un toque lanza; mantenerlo apretado abre ventaja / desventaja / normal y lanza con lo
 * elegido (el botón de tirada de D&D Beyond funciona igual). Si hay ventaja o desventaja activa,
 * el botón lo muestra para que no se olvide.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BotonLanzar(
    /** La mesa ocupada: la gema se queda hundida y dice "Rodando…" hasta que sale el resultado. */
    trabado: Boolean,
    habilitado: Boolean,
    conservar: Conservar,
    discordActivo: Boolean,
    onLanzar: () -> Unit,
    onLanzarCon: (Conservar) -> Unit,
    onLanzarOculta: () -> Unit
) {
    val vista = LocalView.current
    var menu by remember { mutableStateOf(false) }
    val etiquetaLanzar = stringResource(R.string.ui_lanzar)
    val etiquetaElegir = stringResource(R.string.ui_elegir_ventaja)
    Box {
        BotonGema(
            habilitado = habilitado,
            trabado = trabado,
            onClick = onLanzar,
            onLongClick = {
                vista.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                menu = true
            },
            etiquetaClick = etiquetaLanzar,
            etiquetaLongClick = etiquetaElegir,
            texto = stringResource(R.string.ui_lanzar_mayus),
            textoTrabado = stringResource(R.string.ui_rodando),
            subtitulo = when (conservar) {
                Conservar.MAYOR -> stringResource(R.string.ui_con_ventaja)
                Conservar.MENOR -> stringResource(R.string.ui_con_desventaja)
                Conservar.TODOS -> null
            }
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            listOf(
                Conservar.MAYOR to stringResource(R.string.ui_con_ventaja_mayor),
                Conservar.MENOR to stringResource(R.string.ui_con_desventaja_menor),
                Conservar.TODOS to stringResource(R.string.ui_normal)
            ).forEach { (modo, texto) ->
                DropdownMenuItem(
                    text = { Text(if (modo == conservar) "✓ $texto" else texto) },
                    onClick = { menu = false; onLanzarCon(modo) }
                )
            }
            // La tirada del máster detrás de la pantalla: se tira igual pero no va al canal.
            if (discordActivo) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_tirada_oculta)) },
                    onClick = { menu = false; onLanzarOculta() }
                )
            }
        }
    }
}

/**
 * Píldora chica con el estado de la publicación en Discord. El punto de color acompaña al texto
 * (verde: llegó; ámbar: espera o no se publica; rojo claro: no se envió), nunca lo reemplaza.
 */
@Composable
private fun IndicadorDiscord(aviso: AvisoDiscord, enCola: Int, modifier: Modifier = Modifier) {
    val color = when (aviso) {
        AvisoDiscord.ENVIADA -> VerdeExito
        AvisoDiscord.NO_ENVIADA -> RojoSobreOscuro
        else -> NaranjaCostoso
    }
    // Si hay más tiradas esperando además de la que está en pantalla, se dice cuántas.
    val texto = stringResource(aviso.texto).let { if (aviso == AvisoDiscord.EN_COLA && enCola > 1) stringResource(R.string.ui_discord_en_cola_n, it, enCola) else it }
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.6f),
        contentColor = Ivory,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(texto, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Botón de los costados de LANZAR. Arriba va el ícono, o [destacado] si lo hay (el modificador, que es
 * lo que se mira antes de tirar); el [contador] se muestra como insignia sobre el ícono, con el acento
 * del ambiente, igual que los contadores del carrusel.
 */
@Composable
private fun BotonSecundario(
    @DrawableRes icono: Int,
    texto: String,
    descripcion: String,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destacado: String? = null
) {
    val acento = LocalAcento.current
    FilledTonalButton(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = VidrioControl,
            contentColor = Ivory,
            disabledContainerColor = VidrioControl.copy(alpha = 0.5f),
            disabledContentColor = Ivory.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.2.dp, acento.copy(alpha = if (habilitado) BORDE_CONTROL else 0.3f)),
        modifier = modifier.height(64.dp).semantics { contentDescription = descripcion }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Arriba, una caja del mismo alto para el valor o el ícono: así los rótulos de Tirada y Dados
            // quedan a la misma altura. Dados sin contador (Lucas, 11/12): los dados ya se ven en la fila.
            Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
                if (destacado != null) {
                    Text(destacado, fontWeight = FontWeight.Black, maxLines = 1, style = estiloCentradoEnCirculo(22.sp))
                } else {
                    Icon(painterResource(icono), contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }
            // Rótulo de instrumento (C3): mayúsculas espaciadas en el acento, distinto del valor de arriba.
            Text(
                texto.uppercase(),
                color = if (habilitado) acento else acento.copy(alpha = 0.4f),
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Fondo de los controles: vidrio oscuro que se lee sobre cualquier torre. */
private val VidrioControl = Color(0xFF080A0E).copy(alpha = 0.8f)

/** Opacidad del borde de acento de los controles (1,2 dp). */
private const val BORDE_CONTROL = 0.78f

private fun conSignoTirada(n: Int) = if (n >= 0) "+$n" else "−${-n}"

/**
 * Marcador: el veredicto en grande, con el color de su nivel. Tiene altura fija para que aparecer y
 * desaparecer no cambie el área de la mesa. Antes de la primera tirada muestra una pista de uso, y
 * TalkBack anuncia cada veredicto nuevo (región "viva").
 */
@Composable
private fun Marcador(state: DiceRollerUiState, hayTorre: Boolean) {
    val traducir = rememberTraductor()
    // Feedback 02/12 ("¿cómo elijo la dificultad?"): el marcador dice dónde se fija y, si está fijada, cuál es.
    val campo = state.sistema.campoObjetivo
    val pistaObjetivo = if (campo != null && state.parametros.objetivo == null) stringResource(R.string.ui_pista_fijar_objetivo, campo.etiqueta.texto()) else null
    val contenido = when {
        state.preparando -> ContenidoMarcador(titulo = stringResource(R.string.ui_presimulando))
        state.estaRodando -> ContenidoMarcador(titulo = stringResource(R.string.ui_rodando), detalle = stringResource(R.string.ui_toca_la_mesa))
        state.veredicto != null -> contenidoDe(state.veredicto, traducir)
        state.pool.isEmpty() -> ContenidoMarcador(titulo = stringResource(R.string.ui_mesa_vacia), detalle = stringResource(R.string.ui_mesa_vacia_pista))
        // Las primeras veces, la pista de uso; después, la tirada en notación ("1d20 + 5").
        state.historial.size < 3 && hayTorre -> ContenidoMarcador(
            titulo = stringResource(R.string.ui_listo_para_lanzar),
            detalle = pistaObjetivo ?: stringResource(R.string.ui_pista_torre)
        )
        state.historial.size < 3 -> ContenidoMarcador(
            titulo = stringResource(R.string.ui_listo_para_lanzar),
            detalle = pistaObjetivo ?: stringResource(R.string.ui_pista_bandeja)
        )
        else -> ContenidoMarcador(
            titulo = notacion(state.pool, if (state.sistema.usaModificador) state.parametros.modificador else 0),
            detalle = pistaObjetivo ?: state.parametros.objetivo?.takeIf { campo != null }
                ?.let { stringResource(R.string.ui_detalle_con_objetivo, state.sistema.nombre.texto(), campo!!.etiqueta.texto(), it) }
                ?: state.sistema.nombre.texto()
        )
    }
    AnimatedContent(
        targetState = contenido,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
        label = "marcador",
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { altoMarcador() })
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) { c ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Banda de lado a lado (Lucas, 11/12): el resultado no usa el lenguaje de los botones (ni
            // contorno cerrado ni borde del acento). Detrás del texto es oscura y pareja, porque la cámara
            // cenital pone piedra de tono medio justo ahí (sin placa se midió 1,15:1 para "Fallo" sobre el
            // castillo); desde el borde del texto se desvanece hasta los costados, con filos del nivel.
            BandaResultado(color = c.colorTitulo) {
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (c.numero != null) {
                        Text(
                            c.numero,
                            color = c.colorNumero,
                            fontSize = 40.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Black,
                            // Gate Visual punto 6: cifras de ancho fijo, el total no "baila" al cambiar.
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                    if (c.titulo != null) {
                        Text(
                            c.titulo,
                            color = c.colorTitulo,
                            // Junto al número es una etiqueta; solo, es el titular.
                            fontSize = when {
                                c.numero != null -> 16.sp
                                c.esVeredicto -> 28.sp
                                else -> 17.sp
                            },
                            // Junto al número va en 16 sp: con el renglón de 32 del titular le robaba
                            // alto al detalle y se cortaban las letras que bajan ("Kev die" por "Key die").
                            lineHeight = when {
                                c.numero != null -> 20.sp
                                c.esVeredicto -> 32.sp
                                else -> 21.sp
                            },
                            fontWeight = if (c.esVeredicto && c.numero == null) FontWeight.Black else FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            // La notación de una mesa cargada ("1d20 + 1d12 + 1d10 + 1d8 + 2d6") necesita dos renglones.
                            maxLines = if (c.esVeredicto) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (c.detalle != null) {
                        Text(
                            c.detalle,
                            color = Ivory.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                            maxLines = if (c.numero != null && c.titulo != null) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Banda del marcador: pareja en el ancho de [content] (lo que antes ocupaba la placa) y desde ahí se
 * desvanece con una curva suave hasta los bordes de la pantalla. Arriba y abajo lleva un filo de 1,5 dp
 * del [color] del nivel, que se desvanece igual.
 */
@Composable
private fun BandaResultado(color: Color, content: @Composable () -> Unit) {
    var anchoNucleo by remember { mutableIntStateOf(0) }
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                if (anchoNucleo == 0) return@drawBehind
                val paradas = perfilBanda(size.width, anchoNucleo.toFloat())
                fun brocha(c: Color) = Brush.horizontalGradient(*paradas.map { (x, a) -> x to c.copy(alpha = c.alpha * a) }.toTypedArray())
                drawRect(brocha(FondoBanda))
                val filo = FILO_BANDA.toPx()
                val brochaFilo = brocha(color.copy(alpha = 0.92f))
                drawRect(brochaFilo, size = Size(size.width, filo))
                drawRect(brochaFilo, topLeft = Offset(0f, size.height - filo), size = Size(size.width, filo))
            },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.onSizeChanged { anchoNucleo = it.width }) { content() }
    }
}

/** Fondo de la banda: el mismo vidrio oscuro de los controles, un poco más denso. */
private val FondoBanda = Color(0xFF06080C).copy(alpha = 0.8f)

/** Grosor del filo de la banda (Lucas eligió el medio entre 0,75, 1,5 y 3 dp, 11/12). */
private val FILO_BANDA = 1.5.dp

/**
 * Paradas (posición 0..1, opacidad) de la banda: 1 dentro del núcleo centrado de [nucleo] px y, afuera,
 * una curva suave (smoothstep) hasta 0 en cada borde de un ancho total de [ancho] px.
 */
internal fun perfilBanda(ancho: Float, nucleo: Float, pasos: Int = 8): List<Pair<Float, Float>> {
    val a = ((ancho - nucleo) / 2f / ancho).coerceIn(0f, 0.5f)
    val izquierda = (0..pasos).map { i ->
        val t = i / pasos.toFloat()
        (a * t) to t * t * (3 - 2 * t)
    }
    val derecha = izquierda.reversed().map { (x, o) -> (1f - x) to o }
    return izquierda + derecha
}

/** Lo que se escribe sobre la foto de la tirada: lo mismo que muestra el marcador. */
private fun datosTarjeta(veredicto: Veredicto, state: DiceRollerUiState, traducir: Traductor): TarjetaTirada.Datos {
    val c = contenidoDe(veredicto, traducir)
    val notacion = traducir.notacion(state.pool, if (state.sistema.usaModificador) state.parametros.modificador else 0)
    return TarjetaTirada.Datos(
        numero = c.numero,
        etiqueta = c.titulo,
        color = (if (c.titulo != null) c.colorTitulo else c.colorNumero).toArgb(),
        // Opción D (29/11): la tarjeta de una tirada de prueba lo dice primero (el pie se recorta al final).
        pie = listOfNotNull(
            (state.skinEnPrueba?.nombre ?: state.torreEnPrueba?.let { ModelosTorre.nombre(it.id) })?.let { "Probando $it · Dado Dice Pro" },
            notacion,
            traducir.traducir(state.sistema.nombreCorto)
        ).joinToString(" · ")
    )
}

private data class ContenidoMarcador(
    /** El total, grande. Siempre en marfil salvo que sea lo único que se muestra. */
    val numero: String? = null,
    val colorNumero: Color = Ivory,
    val titulo: String? = null,
    val colorTitulo: Color = Ivory,
    val detalle: String? = null,
    val esVeredicto: Boolean = false
)

/**
 * Cómo se lee un veredicto de un vistazo: **el número manda**. "Éxito" con total 19 se muestra como
 * un 19 grande en marfil y "Éxito" debajo, en su color. Si el título ya es el número ("54"), va solo;
 * si el sistema no da un total (el Dado Legendario), el título es el titular.
 */
private fun contenidoDe(veredicto: Veredicto, traducir: Traductor): ContenidoMarcador {
    val color = colorDe(veredicto.nivel)
    val titulo = traducir.traducir(veredicto.titulo)
    val detalle = traducir.traducir(veredicto.detalle).takeIf { it.isNotBlank() }
    val aparte = totalFueraDelTitulo(titulo, veredicto.total)
    return when {
        aparte != null -> ContenidoMarcador("$aparte", Ivory, titulo, color, detalle, esVeredicto = true)
        titulo.matches(Regex("""[+−-]?\d+""")) -> ContenidoMarcador(titulo, color, detalle = detalle, esVeredicto = true)
        else -> ContenidoMarcador(titulo = titulo, colorTitulo = color, detalle = detalle, esVeredicto = true)
    }
}

/**
 * Modo inmersivo "pegajoso" recomendado por Android para juegos: oculta barra de estado y de
 * navegación; vuelven un momento deslizando desde el borde y se esconden solas.
 */
@Composable
private fun ModoInmersivo(activo: Boolean) {
    val vista = LocalView.current
    SideEffect { barrasOcultas = activo }
    DisposableEffect(activo) {
        val ventana = vista.context.buscarActivity()?.window
        val control = ventana?.let { WindowCompat.getInsetsController(it, vista) }
        fun aplicar() {
            if (control == null) return
            control.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (activo) control.hide(WindowInsetsCompat.Type.systemBars())
            else control.show(WindowInsetsCompat.Type.systemBars())
        }
        aplicar()
        // Al cerrarse una hoja (otra ventana) la principal recupera el foco con las barras a la vista: se ocultan de nuevo.
        val observador = android.view.ViewTreeObserver.OnWindowFocusChangeListener { conFoco -> if (conFoco) aplicar() }
        vista.viewTreeObserver.addOnWindowFocusChangeListener(observador)
        onDispose {
            vista.viewTreeObserver.removeOnWindowFocusChangeListener(observador)
            control?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}
