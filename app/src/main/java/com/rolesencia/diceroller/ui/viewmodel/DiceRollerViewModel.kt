package com.rolesencia.diceroller.ui.viewmodel

import com.rolesencia.diceroller.data.rendimiento.AlmacenFluidez
import com.rolesencia.diceroller.domain.rendimiento.EstadoFluidez
import com.rolesencia.diceroller.domain.rendimiento.Fluidez
import com.rolesencia.diceroller.domain.rendimiento.LugarFluidez
import com.rolesencia.diceroller.ui.components.GifPrueba
import com.rolesencia.diceroller.domain.historial.PistaGuardar
import com.rolesencia.diceroller.ui.texto.notacion
import com.rolesencia.pro.facturacion.GestorCompraPro
import com.rolesencia.pro.dominio.EstadoTienda
import android.app.Activity
import com.rolesencia.diceroller.domain.apariencia.ColoresPropios
import com.rolesencia.diceroller.domain.texto.Traductor
import com.rolesencia.diceroller.ui.texto.traductorDe
import com.rolesencia.diceroller.sensorial.PerfilAcustico
import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rolesencia.diceroller.data.GestorPreferencias
import com.rolesencia.diceroller.data.PreferenciasGuardadas
import com.rolesencia.diceroller.data.discord.DesenlaceDiscord
import com.rolesencia.diceroller.data.discord.EstadoDiscord
import com.rolesencia.diceroller.data.discord.FaseDiscord
import com.rolesencia.diceroller.data.discord.GestorDiscord
import com.rolesencia.diceroller.data.discord.PublicadorDiscord
import com.rolesencia.diceroller.data.discord.ServicioDiscord
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.discord.AnimacionDiscord
import com.rolesencia.diceroller.domain.discord.ConfigDiscord
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.discord.EnvioDiscord
import com.rolesencia.diceroller.domain.discord.MensajeTirada
import com.rolesencia.diceroller.domain.discord.ResultadoEnvio
import com.rolesencia.diceroller.domain.discord.WebhookDiscord
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.FuenteResultados
import com.rolesencia.diceroller.domain.dados.LanzadorAleatorio
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.limiteHistorial
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.historial.Ventaja
import com.rolesencia.diceroller.domain.pro.EstadoPro
import com.rolesencia.diceroller.domain.reglas.MesaInicial
import com.rolesencia.pro.dominio.RegistroPruebas
import com.rolesencia.diceroller.BuildConfig
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import com.rolesencia.diceroller.fisica.Superficie
import com.rolesencia.diceroller.fisica.TipoEvento
import com.rolesencia.diceroller.sensorial.GestorHaptico
import com.rolesencia.diceroller.sensorial.GestorSonido
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ConfigMesa
import com.rolesencia.diceroller.tirada.DadoVisual
import com.rolesencia.diceroller.tirada.FrameMesa
import com.rolesencia.diceroller.tirada.GeneradorLanzamiento
import com.rolesencia.diceroller.tirada.Gesto
import com.rolesencia.diceroller.tirada.ModoDecision
import com.rolesencia.diceroller.tirada.SesionTirada
import com.rolesencia.diceroller.tirada.SimulacionTirada
import com.rolesencia.diceroller.tirada.fisicareal.SesionFisicaReal
import com.rolesencia.diceroller.tirada.torre.CapacidadLugar
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.diceroller.tirada.torre.RepartoBandeja
import com.rolesencia.diceroller.tirada.predeterminada.PreSimulador
import com.rolesencia.diceroller.tirada.predeterminada.SesionResultadoPredeterminado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.random.Random

class DiceRollerViewModel(
    private val gestorSonido: GestorSonido,
    private val gestorHaptico: GestorHaptico,
    private val gestorPreferencias: GestorPreferencias,
    private val gestorDiscord: GestorDiscord,
    private val publicador: PublicadorDiscord,
    /** Convierte los textos del dominio (nombre del sistema, veredicto) al idioma del teléfono. */
    private val traductor: Traductor,
    /** dd-3: la compra única `pro_unlock` (kit Pro). null en pruebas sin Google Play. */
    private val tienda: GestorCompraPro? = null,
    /** Sorteo de los números en el modo predeterminado (cuando no se eligen a mano). */
    private val sorteo: FuenteResultados = LanzadorAleatorio(),
    /** Cuántos dados van fluidos en este teléfono (20/12). null en pruebas: se mide igual, sin guardar. */
    private val almacenFluidez: AlmacenFluidez? = null
) : ViewModel() {

    /** El aviso de fluidez sale una vez por apertura de la app (decisión de Lucas, 20/12). */
    private var avisoFluidezMostrado = false

    private val _uiState = MutableStateFlow(DiceRollerUiState())
    val uiState: StateFlow<DiceRollerUiState> = _uiState.asStateFlow()

    // Medición de la tirada en curso
    private var instanteToque = 0L
    private var instantePrimerMovimiento: Long? = null
    private var instanteSesionLista: Long? = null
    private var rondas = 0
    private val acumulados = ArrayList<ResultadoDado>()
    private var ultimaVibracion = 0L
    private var proporcionMesa = 1.2f
    /** Altura (cm) desde la que se sueltan los dados en cada torre, informada por la mesa 3D. */
    private val alturasEntrada = HashMap<String, Float>()

    // Discord: datos de la tirada en curso. Los "pendientes" los deja quien pide la tirada y
    // [lanzar] los toma al arrancar, así nunca quedan colgados para una tirada posterior.
    private var ocultaPendiente = false
    private var ocultaEnCurso = false
    /** Cuándo se pidió la imagen de Discord, para medir cuánto se la espera. */
    private var instantePedidoFoto = 0L
    private var etiquetaPendiente: String? = null
    private var etiquetaEnCurso: String? = null
    /** "Probar en una tirada": la skin con que sale el próximo lanzamiento, y solo ese. */
    private var pruebaPendiente: SkinDado? = null
    /** "Tirar con ella" con una torre Pro: la torre de la próxima tirada, y solo esa (29/11). */
    /** Mensaje armado que espera la foto de la mesa, y el plazo después del cual sale sin ella. */
    private var mensajeEnEspera: MensajeTirada? = null
    private var plazoFoto: Job? = null

    init {
        almacenFluidez?.let { a -> _uiState.update { it.copy(fluidez = a.leer()) } }
        viewModelScope.launch {
            val prefs = gestorPreferencias.preferenciasFlow.first()
            val sistema = CatalogoSistemas.porId(prefs.sistemaId)
            _uiState.update {
                val estadoPro = EstadoPro(comprado = prefs.proComprado)
                val skinActual = estadoPro.limpiarSkin(CatalogoSkins.porId(prefs.skinSeleccionada, prefs.skinsPersonalizadas), sistema.id)
                val skinEspecial = prefs.skinEspecial?.let { id -> CatalogoSkins.porId(id, prefs.skinsPersonalizadas) }
                    ?.takeIf { s -> estadoPro.puedeUsar(s, sistema.id) }
                val pool = estadoPro.limpiarPool(prefs.pool.ifEmpty { sistema.tiradaSugerida() }, sistema.id, skinActual)
                val torre = estadoPro.limpiarTorre(prefs.modeloTorre)
                it.copy(
                    estadoPro = estadoPro,
                    pruebasPro = prefs.pruebasPro,
                    coloresPropios = prefs.coloresPropios,
                    estaCargando = false,
                    sistema = sistema,
                    pool = pool,
                    modeloTorre = torre,
                    skinsDelSistema = prefs.skinsDelSistema,
                    setAManoEn = prefs.setAManoEn,
                    mesa = mesaPara(pool.size, torre),
                    dadosEnMesa = disposicion(pool, mesaPara(pool.size, torre), torre),
                    parametros = ParametrosTirada(
                        modificador = prefs.modificador,
                        objetivo = prefs.objetivo ?: sistema.campoObjetivo?.inicial,
                        conservar = prefs.conservar
                    ),
                    modo = prefs.modo,
                    skinsPersonalizadas = prefs.skinsPersonalizadas,
                    skinActual = skinActual,
                    skinEspecial = skinEspecial,
                    materialMesa = prefs.materialMesa,
                    audioHabilitado = prefs.audioHabilitado,
                    vibracionHabilitada = prefs.vibracionHabilitada,
                    pantallaEncendida = prefs.pantallaEncendida,
                    pantallaCompleta = prefs.pantallaCompleta,
                    vozHabilitada = prefs.vozHabilitada,
                    agitarHabilitado = prefs.agitarHabilitado,
                    manoIzquierda = prefs.manoIzquierda,
                    pistasQuitar = prefs.pistasQuitar,
                    pistasGuardar = prefs.pistasGuardar,
                    selectorSkinDescubierto = prefs.selectorSkinDescubierto,
                    historial = prefs.historial,
                    tiradasGuardadas = prefs.tiradasGuardadas
                )
            }
            recortarSiNoEntran()
            // Discord, recién con el historial cargado: los desenlaces que llegan se anotan en él.
            val discord = gestorDiscord.configFlow.first()
            _uiState.update { it.copy(discord = discord) }
            publicador.configurar(discord)
            launch { publicador.estado.collect { onEstadoDiscord(it) } }
            launch { publicador.desenlaces.collect { onDesenlaceDiscord(it) } }
            // dd-3: la tienda, recién con las preferencias cargadas (la copia local de la compra ya está).
            tienda?.let { t ->
                launch { t.estado.collect { onEstadoTienda(it) } }
                launch { t.avisos.collect { aviso -> _uiState.update { it.copy(avisoTienda = aviso) } } }
                t.conectar()
            }
        }
    }

    private fun guardar() {
        val s = _uiState.value
        viewModelScope.launch {
            gestorPreferencias.guardar(
                PreferenciasGuardadas(
                    sistemaId = s.sistema.id,
                    pool = s.pool,
                    modificador = s.parametros.modificador,
                    objetivo = s.parametros.objetivo,
                    conservar = s.parametros.conservar,
                    modo = s.modo,
                    skinsPersonalizadas = s.skinsPersonalizadas,
                    skinSeleccionada = s.skinActual.id,
                    skinEspecial = s.skinEspecial?.id,
                    materialMesa = s.materialMesa,
                    modeloTorre = s.modeloTorre,
                    skinsDelSistema = s.skinsDelSistema,
                    setAManoEn = s.setAManoEn,
                    audioHabilitado = s.audioHabilitado,
                    vibracionHabilitada = s.vibracionHabilitada,
                    pantallaEncendida = s.pantallaEncendida,
                    pantallaCompleta = s.pantallaCompleta,
                    vozHabilitada = s.vozHabilitada,
                    agitarHabilitado = s.agitarHabilitado,
                    manoIzquierda = s.manoIzquierda,
                    pistasQuitar = s.pistasQuitar,
                    pistasGuardar = s.pistasGuardar,
                    selectorSkinDescubierto = s.selectorSkinDescubierto
                )
            )
        }
    }

    private val ocupado: Boolean get() = _uiState.value.mesaOcupada

    /**
     * Cambia la mesa, limpia resultados y vuelve a acomodar los dados; nada cambia mientras ruedan.
     * También es el control Pro de la mesa: después de cada cambio, los dados con una skin que no se
     * puede usar en este sistema y una torre Pro sin compra vuelven a lo gratis ([EstadoPro]).
     */
    private fun editarMesa(cambio: (DiceRollerUiState) -> DiceRollerUiState) {
        if (ocupado) return
        val previo = _uiState.value
        val antes = previo.pool.size
        val lugarAntes = lugarFluidez()
        mesaAntesDelExceso = null
        fluidezTrasExceso = null
        actualizarMesa { estado -> sinExceso(estado, cambio(estado)) }
        if (_uiState.value.excesoLugar != null) mesaAntesDelExceso = previo
        revisarAvisoFluidez(antes, _uiState.value.pool.size, cambioDeLugar = lugarFluidez() != lugarAntes)
    }

    /** Cuántos dados se ven en ese lugar en este teléfono, sin pasar el tope ([CapacidadLugar]). */
    private fun maximoEn(torre: String?): Int = CapacidadLugar.maximo(torre, proporcionMesa, DiceRollerUiState.MAX_DADOS)

    /** La mesa de antes del último cambio que quitó dados (para «Deshacer»). */
    private var mesaAntesDelExceso: DiceRollerUiState? = null

    /**
     * Máximo por lugar (20/12, decisión de Lucas): un dado que no se ve es un error. Si el cambio deja más dados de los
     * que entran en el lugar (por ejemplo, pasar de la torre de madera con 36 al castillo, que en 320 dp muestra 28),
     * se quitan los últimos agregados y se avisa con «Deshacer», que vuelve al lugar y a los dados de antes.
     */
    private fun sinExceso(antes: DiceRollerUiState, despues: DiceRollerUiState): DiceRollerUiState {
        val torre = lugarDe(despues)
        val maximo = maximoEn(torre)
        if (despues.pool.size <= maximo || despues.pool.size <= antes.pool.size && torre == lugarDe(antes)) {
            return despues.copy(excesoLugar = null)
        }
        return despues.copy(pool = despues.pool.take(maximo), excesoLugar = ExcesoLugar(torre, maximo, despues.pool.size - maximo))
    }

    /** Donde esperan los dados: la torre en prueba sin lanzar, o la elegida (null = bandeja). */
    private fun lugarDe(s: DiceRollerUiState): String? = s.pruebaTorre ?: s.estadoPro.limpiarTorre(s.modeloTorre)

    /**
     * «Deshacer» del aviso de dados quitados: vuelven el lugar, el sistema y los dados de antes (y se sale de la torre
     * en prueba si se había entrado con ese cambio). Si el aviso era [ExcesoLugar.aBandeja], es «Bandeja»: los mismos
     * dados de antes, en la bandeja sola.
     */
    fun deshacerExceso() {
        fluidezTrasExceso = null   // vuelve el lugar de antes: el aviso de fluidez no sale ni se gasta
        val antes = mesaAntesDelExceso ?: return
        mesaAntesDelExceso = null
        if (ocupado) return
        actualizarMesa {
            it.copy(sistema = antes.sistema, pool = antes.pool, parametros = antes.parametros, modeloTorre = antes.modeloTorre,
                pruebaTorre = antes.pruebaTorre, excesoLugar = null)
        }
    }

    /**
     * Caso 1 del tope (20/12, decisión de Lucas): al abrir la app o al cambiar la forma de la pantalla, los dados esperan
     * como si nunca se hubieran lanzado (el resultado ya quedó en el historial al terminar la tirada). Si así tampoco
     * entran en el lugar, se quitan los que sobran; no hay un cambio que deshacer, así que el aviso ofrece «Bandeja»:
     * los mismos dados en la bandeja sola, que siempre tiene más lugar.
     */
    private fun recortarSiNoEntran() {
        if (ocupado) return
        val s = _uiState.value
        val lugar = lugarDe(s)
        val maximo = maximoEn(lugar)
        if (s.pool.size <= maximo) return
        val aBandeja = lugar != null && s.pool.size <= maximoEn(null)
        mesaAntesDelExceso = if (aBandeja) s.copy(modeloTorre = null, pruebaTorre = null) else null
        fluidezTrasExceso = null
        actualizarMesa { it.copy(pool = it.pool.take(maximo), excesoLugar = ExcesoLugar(lugar, maximo, s.pool.size - maximo, aBandeja)) }
    }

    fun excesoLugarVisto() = _uiState.update { it.copy(excesoLugar = null) }

    /**
     * Límite de fluidez que espera a que se cierre el aviso de dados quitados (opción A de Lucas, 20/12): si salían
     * los dos en el mismo cambio, «Se quitaron N» tapaba al de fluidez y este se perdía.
     */
    private var fluidezTrasExceso: Int? = null

    /** Se cerró el aviso de dados quitados sin «Deshacer»: ahora sale el de fluidez, si quedó esperando. */
    fun avisoExcesoCerrado() {
        val limite = fluidezTrasExceso ?: return
        fluidezTrasExceso = null
        if (avisoFluidezMostrado) return
        avisoFluidezMostrado = true
        _uiState.update { it.copy(avisoFluidez = limite) }
    }

    private fun actualizarMesa(cambio: (DiceRollerUiState) -> DiceRollerUiState) {
        _uiState.update { anterior ->
            val cambiado = cambio(anterior)
            val pro = cambiado.estadoPro
            val nuevo = cambiado.copy(
                skinActual = pro.limpiarSkin(cambiado.skinActual, cambiado.sistema.id),
                skinEspecial = cambiado.skinEspecial?.takeIf { pro.puedeUsar(it, cambiado.sistema.id) },
                // En un sistema sin dados especiales el interruptor no se ve: que no quede prendido.
                especialSiguiente = cambiado.especialSiguiente && cambiado.sistema.nombreEspecial != null,
                pool = pro.limpiarPool(cambiado.pool, cambiado.sistema.id, cambiado.skinActual),
                modeloTorre = pro.limpiarTorre(cambiado.modeloTorre),
                skinEnPrueba = null,
                torreEnPrueba = null,
                torreProbada = null,
                vistaPrevia = null
            )
            val lugar = nuevo.pruebaTorre ?: nuevo.modeloTorre
            val mesa = mesaPara(nuevo.pool.size, lugar)
            nuevo.copy(
                mesa = mesa,
                resultados = emptyList(),
                veredicto = null,
                valoresElegidos = ModoDecision.conservarElegidos(nuevo.valoresElegidos, nuevo.pool),
                dadosEnMesa = disposicion(nuevo.pool, mesa, lugar)
            )
        }
        guardar()
    }

    // --- SISTEMA Y PARÁMETROS ---
    private fun skinPara(estado: DiceRollerUiState, sistema: SistemaReglas, rol: RolDado): SkinDado =
        estado.skinPara(rol, sistema)

    /** Ver [conSistema]. */
    fun seleccionarSistema(sistema: SistemaReglas) = editarMesa { it.conSistema(sistema) }

    fun cambiarModificador(delta: Int) = editarMesa {
        it.copy(parametros = it.parametros.copy(modificador = (it.parametros.modificador + delta).coerceIn(-20, 20)))
    }

    fun cambiarObjetivo(delta: Int) = editarMesa { estado ->
        val campo = estado.sistema.campoObjetivo ?: return@editarMesa estado
        // Sin objetivo fijado (la CD opcional de D&D), el primer toque lo pone en su valor habitual.
        val actual = estado.parametros.objetivo
        val nuevo = if (actual == null) campo.porDefecto else (actual + delta).coerceIn(campo.rango.first, campo.rango.last)
        estado.copy(parametros = estado.parametros.copy(objetivo = nuevo))
    }

    /** "Sin CD": se tira sin juzgar y el marcador muestra sólo el total (sólo si el sistema lo permite). */
    fun quitarObjetivo() = editarMesa { estado ->
        if (estado.sistema.campoObjetivo?.opcional != true) return@editarMesa estado
        estado.copy(parametros = estado.parametros.copy(objetivo = null))
    }

    /**
     * Ventaja, desventaja o normal desde la hoja "Tirada". Hace lo mismo que el menú de LANZAR, sin
     * lanzar: en el sistema d20 también agrega o quita el segundo d20.
     */
    fun cambiarConservar(modo: Conservar) = editarMesa {
        it.copy(
            pool = Ventaja.ajustarPool(it.sistema.id, it.pool, modo, it.skinPara(RolDado.NORMAL)),
            parametros = it.parametros.copy(conservar = modo)
        )
    }

    // --- DADOS EN LA MESA ---
    /** Agrega un dado con la skin elegida y, si está marcado, como especial. */
    fun agregarDado(tipo: TipoDado): Suma = sumar { estado ->
        val rol = if (estado.especialSiguiente) RolDado.ESPECIAL else RolDado.NORMAL
        DadoEnMesa(0, tipo, rol, skinPara(estado, estado.sistema, rol))
    }

    /** Agrega un dado replicando exactamente [rol] y [skin] (ej. al tocar una tarjeta específica del carrusel). */
    fun agregarDadoComo(tipo: TipoDado, rol: RolDado, skin: SkinDado): Suma = sumar { DadoEnMesa(0, tipo, rol, skin) }

    /**
     * Suma el dado que arma [nuevo] (con un id libre), si entra en el lugar ([maximoEn]). Devuelve qué pasó, para que
     * la pantalla avise del tope y la ráfaga sepa cuándo frenar (20/12).
     */
    private fun sumar(nuevo: (DiceRollerUiState) -> DadoEnMesa): Suma {
        if (ocupado) return Suma.NADA
        val antes = _uiState.value.pool.size
        if (antes >= maximoEn(lugarDe(_uiState.value))) return Suma.TOPE
        editarMesa { estado ->
            if (estado.pool.size >= maximoEn(lugarDe(estado))) return@editarMesa estado
            val id = (estado.pool.maxOfOrNull { it.id } ?: -1) + 1
            estado.copy(pool = estado.pool + nuevo(estado).copy(id = id))
        }
        return if (_uiState.value.pool.size > antes) Suma.SUMADO else Suma.NADA
    }

    /** Cuántos dados entran en el lugar donde esperan ahora (bandeja o torre), para el aviso del tope. */
    fun topeDelLugar(): Int = maximoEn(lugarDe(_uiState.value))

    /** Si el tope del lugar es el de la app ([DiceRollerUiState.MAX_DADOS]) o uno menor porque no se verían todos. */
    fun topeEsElDeLaApp(): Boolean = topeDelLugar() >= DiceRollerUiState.MAX_DADOS

    /** Hasta cuántos dados van fluidos en el lugar de ahora, o null si no hay límite medido. */
    fun limiteFluidez(): Int? = _uiState.value.fluidez[lugarFluidez()]?.limite

    /**
     * La ráfaga de sumar frenó en el límite de fluidez (20/12, decisión de Lucas): sale ya el aviso de siempre, que
     * explica por qué frenó. Cuenta como el aviso de esta apertura, así que al seguir sumando no se repite.
     */
    fun avisarFrenoFluidez() {
        if (avisoFluidezMostrado) return
        val limite = limiteFluidez() ?: return
        avisoFluidezMostrado = true
        _uiState.update { it.copy(avisoFluidez = limite) }
    }

    fun quitarDado(id: Int) = editarMesa { estado -> estado.copy(pool = estado.pool.filterNot { it.id == id }) }

    /** Quita el último dado agregado del grupo `(tipo, rol, skinId)` y lo devuelve (null si no quedaba ninguno). */
    fun quitarDeGrupo(tipo: TipoDado, rol: RolDado, skinId: String): DadoEnMesa? {
        val quitado = dadoAQuitarEnGrupo(tipo, rol, skinId) ?: return null
        quitarDado(quitado.id)
        return quitado.takeIf { d -> _uiState.value.pool.none { it.id == d.id } }
    }

    /** Cuántos dados quedan en el grupo `(tipo, rol, skinId)`. */
    fun cantidadEnGrupo(tipo: TipoDado, rol: RolDado, skinId: String): Int =
        _uiState.value.pool.count { it.tipo == tipo && it.rol == rol && it.skin.id == skinId }

    /** Quita el último dado agregado de ese tipo, prefiriendo uno con el rol que se está agregando. */
    fun quitarUnoDeTipo(tipo: TipoDado): DadoEnMesa? {
        val aQuitar = dadoAQuitar(_uiState.value, tipo) ?: return null
        editarMesa { estado -> estado.copy(pool = estado.pool - aQuitar) }
        return aQuitar.takeIf { d -> _uiState.value.pool.none { it.id == d.id } }
    }

    /** Qué dado quitaría [quitarUnoDeTipo] (para ofrecer "Deshacer"). */
    fun dadoAQuitar(tipo: TipoDado): DadoEnMesa? = dadoAQuitar(_uiState.value, tipo)

    /** Qué dado quitaría dentro del grupo exacto `(tipo, rol, skinId)` (para ofrecer "Deshacer"). */
    fun dadoAQuitarEnGrupo(tipo: TipoDado, rol: RolDado, skinId: String): DadoEnMesa? =
        _uiState.value.pool.lastOrNull { it.tipo == tipo && it.rol == rol && it.skin.id == skinId }

    private fun dadoAQuitar(estado: DiceRollerUiState, tipo: TipoDado): DadoEnMesa? {
        val rol = if (estado.especialSiguiente) RolDado.ESPECIAL else RolDado.NORMAL
        val delTipo = estado.pool.filter { it.tipo == tipo }
        return delTipo.lastOrNull { it.rol == rol } ?: delTipo.lastOrNull()
    }

    /** "Deshacer" tras quitar un dado: vuelve tal cual estaba (tipo, rol y skin). */
    fun restaurarDado(dado: DadoEnMesa) = restaurarDados(listOf(dado))

    /** "Deshacer" tras una ráfaga de quitar: vuelven todos, tal cual estaban, mientras entren en el lugar. */
    fun restaurarDados(dados: List<DadoEnMesa>) = editarMesa { estado ->
        var pool = estado.pool
        val maximo = maximoEn(lugarDe(estado))
        for (dado in dados) {
            if (pool.size >= maximo) break
            val id = if (pool.any { it.id == dado.id }) (pool.maxOfOrNull { it.id } ?: -1) + 1 else dado.id
            pool = pool + dado.copy(id = id)
        }
        estado.copy(pool = pool)
    }

    fun restaurarTiradaSugerida() = editarMesa { estado ->
        estado.copy(pool = estado.sistema.tiradaSugerida().map { it.copy(skin = skinPara(estado, estado.sistema, it.rol)) })
    }

    /** F8 "Limpiar": la mesa como recién elegido el sistema ([MesaInicial]). Se puede deshacer. */
    fun limpiarMesa() = editarMesa { estado ->
        estado.copy(
            pool = MesaInicial.dados(estado.sistema).map { it.copy(skin = skinPara(estado, estado.sistema, it.rol)) },
            parametros = MesaInicial.parametros(estado.sistema)
        )
    }

    /** "Deshacer" tras limpiar: vuelve la mesa de antes, si sigue el mismo sistema. */
    fun restaurarMesa(sistemaId: String, pool: List<DadoEnMesa>, parametros: ParametrosTirada) = editarMesa { estado ->
        if (estado.sistema.id != sistemaId) estado else estado.copy(pool = pool, parametros = parametros)
    }

    // --- SKINS ---
    /** Elegir un set de la lista: ver [conSetElegido]. */
    fun seleccionarSkin(skin: SkinDado): Boolean {
        // Sin Pro, una skin Pro no se elige: la pantalla muestra el candado y "Probar en una tirada".
        if (!_uiState.value.let { it.estadoPro.puedeUsar(skin, it.sistema.id) }) return false
        _uiState.update { it.conSetElegido(skin) }
        guardar()
        return true
    }

    fun toggleSkinsDelSistema() {
        _uiState.update { it.copy(skinsDelSistema = !it.skinsDelSistema) }
        guardar()
    }

    fun toggleEspecialSiguiente() {
        _uiState.update { it.copy(especialSiguiente = !it.especialSiguiente) }
    }

    /** "Guardar set" del creador: ver [conSetGuardado]. */
    fun guardarSkin(skin: SkinDado) {
        _uiState.update { it.conSetGuardado(skin) }
        guardar()
    }

    /** El "+" del creador: guarda el color que armó el usuario (29/11). */
    fun agregarColorPropio(color: Long) = cambiarColoresPropios(
        ColoresPropios.agregar(_uiState.value.coloresPropios, color, ColoresPropios.prearmados)
    )

    /** Mantener apretado un color propio lo borra. */
    fun quitarColorPropio(color: Long) = cambiarColoresPropios(ColoresPropios.quitar(_uiState.value.coloresPropios, color))

    private fun cambiarColoresPropios(colores: List<Long>) {
        if (colores == _uiState.value.coloresPropios) return
        _uiState.update { it.copy(coloresPropios = colores) }
        viewModelScope.launch { gestorPreferencias.guardarColoresPropios(colores) }
    }

    /** El último set propio que se borró, para poder deshacerlo. */
    private var setBorrado: SetBorrado? = null

    fun borrarSkin(skin: SkinDado) {
        setBorrado = _uiState.value.setABorrar(skin) ?: return
        _uiState.update { it.sinSet(skin) }
        guardar()
    }

    fun deshacerBorrarSkin() {
        val borrado = setBorrado ?: return
        setBorrado = null
        _uiState.update { it.conSetRestaurado(borrado) }
        guardar()
    }

    // --- MODO DE DECISIÓN ---
    fun seleccionarModo(modo: ModoDecision) = editarMesa { it.copy(modo = modo, metricas = null) }

    fun toggleElegirValores() = editarMesa { it.copy(elegirValores = !it.elegirValores) }

    /** Pasa al siguiente valor posible del dado (sólo modo predeterminado con valores elegidos). */
    fun ciclarValor(id: Int) {
        if (ocupado) return
        _uiState.update { estado ->
            val dado = estado.pool.firstOrNull { it.id == id } ?: return@update estado
            val valores = dado.tipo.valoresCaras.distinct().sorted()
            val actual = estado.valoresElegidos[id] ?: valores.last()
            val siguiente = valores[(valores.indexOf(actual) + 1) % valores.size]
            estado.copy(valoresElegidos = estado.valoresElegidos + (id to siguiente))
        }
    }

    // --- MESA ---

    /** La bandeja según la cantidad de dados; con torre, con fondo suficiente para la torre y la salida. */
    private fun mesaPara(cantidad: Int, torre: String?): ConfigMesa = CapacidadLugar.mesa(cantidad, torre, proporcionMesa)

    /** Dados esperando el lanzamiento: en fila sobre la bandeja, o dentro de la bandeja de la torre. */
    private fun disposicion(pool: List<DadoEnMesa>, mesa: ConfigMesa, torre: String?): List<DadoVisual> =
        GeneradorLanzamiento.disposicionInicial(pool, mesa, torre?.let { ModelosTorre.construir(it, mesa).zonaBandeja })

    /** Bandeja (null) o una de las torres de dados. */
    fun seleccionarLanzamiento(torre: String?): Boolean {
        if (!_uiState.value.estadoPro.puedeUsarTorre(torre)) return false
        editarMesa { it.copy(modeloTorre = torre, pruebaTorre = null) }
        return true
    }
    fun cambiarMaterialMesa(material: MaterialMesa) {
        _uiState.update { it.copy(materialMesa = material) }
        guardar()
    }

    /** La mesa 3D informa desde qué altura un dado queda fuera de la pantalla, sobre la torre. */
    fun actualizarAlturaEntrada(idTorre: String, altura: Float) {
        alturasEntrada[idTorre] = altura
    }

    /** La mesa 3D informa su proporción; la bandeja física se adapta a ella y a la cantidad de dados. */
    fun actualizarProporcionMesa(altoSobreAncho: Float) {
        if (abs(proporcionMesa - altoSobreAncho) < 0.01f) return
        proporcionMesa = altoSobreAncho
        if (ocupado) return
        _uiState.update {
            val lugar = it.pruebaTorre ?: it.modeloTorre
            val mesa = mesaPara(it.pool.size, lugar)
            it.copy(mesa = mesa, dadosEnMesa = disposicion(it.pool, mesa, lugar))
        }
        recortarSiNoEntran()
    }

    // --- AJUSTES ---
    fun toggleAudio() {
        _uiState.update { it.copy(audioHabilitado = !it.audioHabilitado) }
        guardar()
    }

    fun toggleVibracion() {
        _uiState.update { it.copy(vibracionHabilitada = !it.vibracionHabilitada) }
        guardar()
    }

    fun toggleVoz() {
        _uiState.update { it.copy(vozHabilitada = !it.vozHabilitada) }
        guardar()
    }

    /** Se mostró la pista de cómo quitar un dado: se cuenta para no repetirla siempre. */
    fun registrarPistaQuitar() {
        _uiState.update { it.copy(pistasQuitar = it.pistasQuitar + 1) }
        guardar()
    }

    /** Se mostró "Repetiste esta tirada · Guardar": se cuenta para no repetirla siempre. */
    fun pistaGuardarVista() {
        _uiState.update { it.copy(pistaGuardar = false, pistasGuardar = it.pistasGuardar + 1) }
        guardar()
    }

    fun toggleZurdo() {
        _uiState.update { it.copy(manoIzquierda = !it.manoIzquierda) }
        guardar()
    }

    fun toggleAgitar() {
        _uiState.update { it.copy(agitarHabilitado = !it.agitarHabilitado) }
        guardar()
    }

    fun togglePantallaCompleta() {
        _uiState.update { it.copy(pantallaCompleta = !it.pantallaCompleta) }
        guardar()
    }

    fun togglePantallaEncendida() {
        _uiState.update { it.copy(pantallaEncendida = !it.pantallaEncendida) }
        guardar()
    }

    // --- TIRADAS RÁPIDAS: ventaja, historial y tiradas guardadas ---

    /**
     * Pulsación larga en LANZAR: elegir ventaja, desventaja o normal y lanzar en el mismo gesto
     * (como el menú del botón de tirada de D&D Beyond). En el sistema d20 agrega o quita el segundo d20.
     */
    fun lanzarCon(conservar: Conservar) {
        if (ocupado) return
        editarMesa { estado ->
            estado.copy(
                pool = Ventaja.ajustarPool(estado.sistema.id, estado.pool, conservar, estado.skinPara(RolDado.NORMAL)),
                parametros = estado.parametros.copy(conservar = conservar)
            )
        }
        lanzar()
    }

    /** Deja la mesa como en una tirada anterior o guardada (sistema, dados y parámetros). */
    private fun cargar(sistemaId: String, pool: List<DadoEnMesa>, parametros: ParametrosTirada) = editarMesa {
        it.copy(
            sistema = CatalogoSistemas.porId(sistemaId),
            pool = pool.mapIndexed { i, d -> d.copy(id = i) },
            parametros = parametros
        )
    }

    /** Botón ↻: alterna con la tirada anterior sin lanzar (ver [com.rolesencia.diceroller.domain.historial.Alternar]). */
    fun alternarTirada(): Boolean {
        if (ocupado) return false
        val estado = _uiState.value
        val destino = estado.destinoAlternar ?: return false
        val antes = estado.mesaArmada
        cargar(destino.sistemaId, destino.pool, destino.parametros)
        _uiState.update { it.copy(memoriaAlternar = com.rolesencia.diceroller.domain.historial.MemoriaAlternar(it.mesaArmada, antes)) }
        return true
    }

    /** "Otra vez": repite una tirada del historial tal cual (D&D Beyond, Roll20). */
    fun repetir(entrada: EntradaHistorial): Boolean {
        if (ocupado || entrada.pool.isEmpty()) return false
        cargar(entrada.sistemaId, entrada.pool, entrada.parametros)
        lanzar()
        return true
    }

    /** Tocar una tirada guardada la carga y la lanza (presets de Dice by PCalc). */
    fun lanzarGuardada(tirada: TiradaGuardada): Boolean {
        if (ocupado || tirada.pool.isEmpty()) return false
        cargar(tirada.sistemaId, tirada.pool, tirada.parametros)
        etiquetaPendiente = tirada.nombre   // en Discord se lee "Espada larga: Éxito · 19"
        lanzar()
        return true
    }

    // --- DISCORD ---

    /** "Tirada oculta" del menú de LANZAR: se tira como siempre pero no se publica (la del máster). */
    fun lanzarOculta() {
        if (ocupado || _uiState.value.pool.isEmpty()) return
        ocultaPendiente = true
        lanzar()
    }

    // --- PRO ---

    /**
     * "Probar en una tirada": lanza una vez con todos los dados en esa skin, sin cambiar la elegida ni
     * los dados de la mesa. Es una marca de un solo lanzamiento, como la Tirada oculta: no se guarda.
     * El resultado queda a la vista con la skin probada hasta el próximo cambio de mesa.
     */
    fun probarEnUnaTirada(skin: SkinDado): Boolean {
        val s = _uiState.value
        if (ocupado || s.pool.isEmpty()) return false
        // Una tirada de prueba por skin por día (29/11, opción C). La vista previa sigue siendo ilimitada.
        val hoy = hoy()
        if (!RegistroPruebas.puedeProbar(s.pruebasPro, skin.id, hoy)) return false
        val registro = RegistroPruebas.registrar(s.pruebasPro, skin.id, hoy)
        _uiState.update { it.copy(pruebasPro = registro, vistaPrevia = null) }
        viewModelScope.launch { gestorPreferencias.guardarPruebasPro(registro) }
        pruebaPendiente = skin
        lanzar()
        return true
    }

    /** Si hoy todavía se puede probar esta skin (el probador apaga "Tirar con ella" si no). */
    fun puedeProbarHoy(skin: SkinDado): Boolean = RegistroPruebas.puedeProbar(_uiState.value.pruebasPro, skin.id, hoy())

    /**
     * "Tirar con ella" con una torre Pro: una tirada real por esa torre, una vez por día (29/11). Desde el 20/12
     * (decisión de Lucas) no lanza: entra en la torre ([DiceRollerUiState.pruebaTorre]) con su tope, su recorte y
     * «Deshacer»; los dados se pueden cambiar y la prueba se gasta recién al lanzar ([lanzar]). Elegir otro lugar sale
     * sin gastarla. La torre elegida no cambia y no se guarda nada.
     */
    fun probarTorreEnUnaTirada(id: String): Boolean {
        val s = _uiState.value
        if (ocupado || s.pool.isEmpty() || s.estadoPro.puedeUsarTorre(id)) return false
        if (!puedeProbarTorreHoy(id)) return false
        editarMesa { it.copy(pruebaTorre = id) }
        return true
    }

    fun puedeProbarTorreHoy(id: String): Boolean =
        RegistroPruebas.puedeProbar(_uiState.value.pruebasPro, claveTorre(id), hoy(), DiceRollerUiState.PRUEBAS_INICIALES_TORRE)

    /** Cuántas del cupo inicial le quedan a esa torre (0: ya va una por día). */
    fun quedanPruebasTorre(id: String): Int = RegistroPruebas.quedan(_uiState.value.pruebasPro, claveTorre(id), DiceRollerUiState.PRUEBAS_INICIALES_TORRE)

    fun ventaTrasPruebaVista() = _uiState.update { it.copy(ventaTrasPrueba = false) }

    /**
     * La cámara deja el resultado de la última tirada de prueba (20/12, Lucas): justo antes, la mesa vuelve a la
     * torre propia, con los dados esperando. El resultado sigue arriba y en el historial.
     */
    fun volverDeLaPrueba() {
        val s = _uiState.value
        if (s.torreProbada == null || ocupado) return
        val mesa = mesaPara(s.pool.size, s.modeloTorre)
        _uiState.update { it.copy(torreProbada = null, torreEnPrueba = null, mesa = mesa, dadosEnMesa = disposicion(it.pool, mesa, it.modeloTorre)) }
    }

    /** Las torres comparten el registro con las skins: la clave no choca con ningún id de skin. */
    private fun claveTorre(id: String) = "torre:$id"

    private fun hoy(): Long {
        val ahora = System.currentTimeMillis()
        return RegistroPruebas.diaLocal(ahora, java.util.TimeZone.getDefault().getOffset(ahora))
    }

    // --- VISTA PREVIA DETRÁS DE LA HOJA PRO (29/11) ---
    // Lo bloqueado se dibuja en la mesa, pero nunca se aplica: skin, pool y torre reales no cambian
    // y no se guarda nada. Cerrar la hoja (o cerrarse la app) no tiene nada que revertir.

    /** Los dados de la mesa, pintados con [skin]. Mientras ruedan no hay vista previa. */
    fun previsualizarSkin(skin: SkinDado) {
        val s = _uiState.value
        if (ocupado) return
        val base = s.vistaPrevia
        val dados = (base?.dados ?: s.dadosEnMesa).map { it.copy(dado = it.dado.copy(skin = skin)) }
        _uiState.update { it.copy(vistaPrevia = VistaPrevia(base?.mesa ?: s.mesa, base?.modeloTorre ?: s.modeloTorre, dados)) }
    }

    /** La mesa con la torre [id] y los dados en su bandeja, como quedaría al elegirla. */
    fun previsualizarTorre(id: String) {
        val s = _uiState.value
        if (ocupado) return
        val mesa = mesaPara(s.pool.size, id)
        _uiState.update { it.copy(vistaPrevia = VistaPrevia(mesa, id, disposicion(s.pool, mesa, id))) }
    }

    fun cerrarVistaPrevia() {
        if (_uiState.value.vistaPrevia != null) _uiState.update { it.copy(vistaPrevia = null) }
    }

    /** Lo llama Billing al confirmar o revocar la compra (dd-3) y el interruptor de debug. */
    fun aplicarCompraPro(comprado: Boolean) {
        if (_uiState.value.estadoPro.comprado == comprado) return
        _uiState.update { it.copy(estadoPro = EstadoPro(comprado)) }
        viewModelScope.launch { gestorPreferencias.guardarProComprado(comprado) }
        // Al dejar de ser Pro, la mesa vuelve a lo gratis (si está ocupada, en el próximo cambio). Al
        // comprar no hay nada que limpiar, y así no se borra el resultado que está en pantalla.
        if (!comprado) editarMesa { it }
    }

    // --- TIENDA (dd-3) ---

    /**
     * Lo que dice Google Play manda sobre la copia local: comprado da el Pro; "confirmado que no"
     * (reembolso) lo quita. Sin respuesta (null) se sigue con la copia local, así la app funciona sin
     * conexión. En las copias de prueba no se quita, para que "Simular Pro" siga sirviendo.
     */
    private fun onEstadoTienda(estado: EstadoTienda) {
        _uiState.update { it.copy(tienda = estado) }
        when (estado.comprado) {
            true -> aplicarCompraPro(true)
            false -> if (!BuildConfig.PRUEBAS) aplicarCompraPro(false)
            null -> Unit
        }
    }

    fun comprarPro(actividad: Activity) { tienda?.comprar(actividad) }

    fun restaurarPro() { tienda?.restaurar() }

    /** "Reintentar" de la hoja de venta cuando la tienda no respondió: vuelve a pedir el precio. */
    fun reintentarTienda() { tienda?.conectar() }

    /** Al volver a la app: un pago pendiente pudo confirmarse o la compra pudo reembolsarse. */
    fun refrescarCompras() { tienda?.refrescar() }

    fun avisoTiendaVisto() { _uiState.update { it.copy(avisoTienda = null) } }

    /** Interruptor "Simular Pro" de Ajustes: solo en las copias de prueba (debug y medición), para probar lo Pro sin comprar. */
    fun simularPro() {
        if (!BuildConfig.PRUEBAS) return
        aplicarCompraPro(!_uiState.value.estadoPro.comprado)
    }

    fun cambiarDiscord(config: ConfigDiscord) {
        val limpia = config.copy(webhook = config.webhook.trim(), jugador = config.jugador.take(WebhookDiscord.MAX_NOMBRE))
        _uiState.update { it.copy(discord = limpia, pruebaDiscord = null) }
        publicador.configurar(limpia)
        viewModelScope.launch { gestorDiscord.guardarConfig(limpia) }
    }

    /** "Enviar prueba": manda un mensaje al canal para confirmar que el webhook funciona. */
    fun probarDiscord() {
        val config = _uiState.value.discord
        if (!config.activo || _uiState.value.pruebaDiscord == PruebaDiscord.EN_CURSO) return
        _uiState.update { it.copy(pruebaDiscord = PruebaDiscord.EN_CURSO) }
        viewModelScope.launch {
            val resultado = when (publicador.probar(config)) {
                ResultadoEnvio.Enviado -> PruebaDiscord.LLEGO
                is ResultadoEnvio.Reintentar -> PruebaDiscord.SIN_CONEXION
                ResultadoEnvio.WebhookInvalido -> PruebaDiscord.WEBHOOK_INVALIDO
                is ResultadoEnvio.Rechazado -> PruebaDiscord.RECHAZADA
            }
            _uiState.update { it.copy(pruebaDiscord = resultado) }
        }
    }

    fun avisoWebhookVisto() = _uiState.update { it.copy(avisoWebhookInvalido = false) }

    private fun onEstadoDiscord(estado: EstadoDiscord) {
        _uiState.update { it.copy(estadoDiscord = estado) }
        if (estado.fase != FaseDiscord.WEBHOOK_INVALIDO) return
        // Discord dijo que el webhook ya no existe: se apaga el envío y se avisa una vez.
        val apagada = _uiState.value.discord.copy(habilitado = false)
        _uiState.update { it.copy(discord = apagada, avisoWebhookInvalido = true) }
        publicador.configurar(apagada)
        viewModelScope.launch { gestorDiscord.guardarConfig(apagada) }
    }

    /** Anota en el historial cómo terminó la publicación de una tirada. */
    private fun onDesenlaceDiscord(desenlace: DesenlaceDiscord) {
        val marca = if (desenlace.enviada) EnvioDiscord.ENVIADA else EnvioDiscord.NO_ENVIADA
        if (_uiState.value.historial.none { it.instante == desenlace.instante && it.discord != marca }) return
        _uiState.update { s ->
            s.copy(historial = s.historial.map { if (it.instante == desenlace.instante) it.copy(discord = marca) else it })
        }
        val historial = _uiState.value.historial
        viewModelScope.launch { gestorPreferencias.guardarHistorial(historial) }
    }

    /** Publica la tirada recién terminada, salvo que sea oculta o con los números elegidos a mano. */
    private fun publicarEnDiscord() {
        val s = _uiState.value
        val gifPrueba = GifPrueba.enUso
        if (!s.discord.activo && !gifPrueba) return
        val entrada = s.historial.firstOrNull() ?: return
        val motivo = when {
            ocultaEnCurso -> MotivoNoPublicada.OCULTA
            ModoDecision.valoresElegidos(s.modo, s.elegirValores, BuildConfig.DEBUG) -> MotivoNoPublicada.VALORES_ELEGIDOS
            else -> null
        }
        if (motivo != null) {
            _uiState.update { it.copy(noPublicada = motivo) }
            return
        }
        val mensaje = MensajeTirada(
            instante = entrada.instante,
            titulo = traductor.traducir(entrada.titulo),
            detalle = traductor.traducir(entrada.detalle),
            notacion = entrada.notacion,
            valores = entrada.valores,
            sistema = traductor.traducir(CatalogoSistemas.porId(entrada.sistemaId).nombre),
            nivel = entrada.nivel,
            total = s.veredicto?.total,
            etiqueta = etiquetaEnCurso,
            // Opción D (29/11): la tirada de prueba sale sellada; lo que se comparte hace de vidriera.
            probando = s.skinEnPrueba?.nombre ?: s.torreEnPrueba?.let { ModelosTorre.nombre(it.id) }
        )
        if (!s.discord.conFoto && !gifPrueba) {
            publicador.publicar(mensaje)
            return
        }
        // Con foto: la mesa tarda cerca de un segundo en llegar a la toma cenital. Se la espera un
        // plazo corto; si no llega (se tiró de nuevo, se abrió una hoja, la app quedó en segundo
        // plano), la tirada sale igual, sin imagen.
        soltarEspera(publicar = true)
        mensajeEnEspera = mensaje
        // La tirada animada: siempre, o sólo en los críticos y las pifias, según lo elegido en Ajustes.
        val animada = animadaPara(entrada.nivel)
        instantePedidoFoto = System.nanoTime()
        _uiState.update { it.copy(fotoPedida = mensaje.instante, fotoAnimada = animada) }
        plazoFoto = viewModelScope.launch {
            delay(if (animada) PLAZO_ANIMACION_MS else PLAZO_FOTO_MS)
            soltarEspera(publicar = true)
        }
    }

    /** Si la imagen de Discord de una tirada de este [nivel] va animada, según lo elegido en Ajustes. */
    private fun animadaPara(nivel: NivelResultado): Boolean = if (GifPrueba.enUso) true else when (_uiState.value.discord.animacion) {
        AnimacionDiscord.SIEMPRE -> true
        AnimacionDiscord.CRITICOS -> nivel == NivelResultado.EXITO_CRITICO || nivel == NivelResultado.FALLO_CRITICO
        AnimacionDiscord.NUNCA -> false
    }

    /**
     * Con Discord y foto, la imagen de la tirada se pide al empezar (12/12): el Resultado predeterminado
     * ya sabe qué salió, así que la mesa la arma mientras los dados caen. No se anticipa si la tirada no
     * se va a publicar (oculta, valores elegidos) o si hay dados que explotan (el resultado final
     * depende de rondas que todavía no se tiraron).
     */
    private fun anticipoDiscord(sesion: SesionResultadoPredeterminado): AnticipoDiscord? {
        val s = _uiState.value
        if (!GifPrueba.enUso && (!s.discord.activo || !s.discord.conFoto)) return null
        if (ocultaEnCurso) return null
        if (ModoDecision.valoresElegidos(s.modo, s.elegirValores, BuildConfig.DEBUG)) return null
        val ronda = sesion.resultados()
        val siguienteId = (ronda.maxOfOrNull { it.dado.id } ?: -1) + 1
        if (s.sistema.dadosExplosivos(ronda, siguienteId).isNotEmpty()) return null
        val veredicto = s.sistema.evaluar(ronda, s.parametros)
        return AnticipoDiscord(System.nanoTime(), sesion, veredicto, animadaPara(veredicto.nivel))
    }

    /** La mesa entregó la imagen de la tirada [clave]: la tarjeta en JPEG, o el GIF si [animado]; null si falló. */
    fun fotoLista(clave: Long, imagen: ByteArray?, animado: Boolean) {
        val mensaje = mensajeEnEspera?.takeIf { it.instante == clave } ?: return
        Log.d(TAG, "Imagen de Discord (${if (animado) "GIF" else "foto"}${if (_uiState.value.anticipo != null) ", anticipada" else ""}): " +
            "${(System.nanoTime() - instantePedidoFoto) / 1_000_000} ms después de asentarse los dados")
        plazoFoto?.cancel()
        mensajeEnEspera = null
        viewModelScope.launch {
            val guardada = imagen != null && gestorDiscord.guardarImagen(clave, imagen)
            // GIF de prueba sin Discord configurado: queda guardado y no se publica.
            if (_uiState.value.discord.activo) publicador.publicar(mensaje, conImagen = guardada, animada = guardada && animado)
            _uiState.update { if (it.fotoPedida == clave) it.copy(fotoPedida = null) else it }
        }
    }

    /** Deja de esperar la foto; [publicar]: el mensaje que esperaba sale sin imagen. */
    private fun soltarEspera(publicar: Boolean) {
        plazoFoto?.cancel()
        plazoFoto = null
        val mensaje = mensajeEnEspera
        mensajeEnEspera = null
        if (mensaje != null && publicar && _uiState.value.discord.activo) publicador.publicar(mensaje)
        _uiState.update { if (it.fotoPedida != null) it.copy(fotoPedida = null) else it }
    }

    /** Se tocó el botón de skin de la solapa: deja de latir (y no vuelve a hacerlo). */
    fun marcarSelectorSkinDescubierto() {
        if (_uiState.value.selectorSkinDescubierto) return
        _uiState.update { it.copy(selectorSkinDescubierto = true) }
        guardar()
    }

    /** Guarda la mesa actual con un nombre; si el nombre ya existe, la reemplaza. */
    fun guardarTiradaActual(nombre: String) {
        val limpio = nombre.trim().take(40)
        if (limpio.isEmpty()) return
        _uiState.update { s ->
            val nueva = TiradaGuardada(limpio, s.sistema.id, s.pool, s.parametros)
            s.copy(tiradasGuardadas = s.tiradasGuardadas.filterNot { it.nombre.equals(limpio, ignoreCase = true) } + nueva)
        }
        val lista = _uiState.value.tiradasGuardadas
        viewModelScope.launch { gestorPreferencias.guardarTiradas(lista) }
    }

    fun borrarTiradaGuardada(tirada: TiradaGuardada) {
        _uiState.update { s -> s.copy(tiradasGuardadas = s.tiradasGuardadas - tirada) }
        val lista = _uiState.value.tiradasGuardadas
        viewModelScope.launch { gestorPreferencias.guardarTiradas(lista) }
    }

    /** "Deshacer" tras borrar una guardada (vuelve al final de la lista). */
    fun restaurarTiradaGuardada(tirada: TiradaGuardada) {
        _uiState.update { s ->
            if (s.tiradasGuardadas.any { it.nombre.equals(tirada.nombre, ignoreCase = true) }) s
            else s.copy(tiradasGuardadas = s.tiradasGuardadas + tirada)
        }
        val lista = _uiState.value.tiradasGuardadas
        viewModelScope.launch { gestorPreferencias.guardarTiradas(lista) }
    }

    fun borrarHistorial() {
        _uiState.update { it.copy(historial = emptyList()) }
        viewModelScope.launch { gestorPreferencias.guardarHistorial(emptyList()) }
    }

    /** "Deshacer" tras borrar el historial: vuelve lo borrado, debajo de lo que se haya tirado después. */
    fun restaurarHistorial(borrado: List<EntradaHistorial>) {
        _uiState.update { s ->
            val nuevas = s.historial.map { it.instante }.toSet()
            s.copy(historial = (s.historial + borrado.filterNot { it.instante in nuevas }).take(limiteHistorial(s.estadoPro.comprado)))
        }
        val historial = _uiState.value.historial
        viewModelScope.launch { gestorPreferencias.guardarHistorial(historial) }
    }

    // --- LANZAMIENTO ---

    /** Botón "Lanzar" (sin gesto) o deslizamiento sobre la mesa (con dirección y fuerza). */
    fun lanzar(gesto: Gesto? = null) {
        val s = _uiState.value
        if (ocupado || s.pool.isEmpty()) return
        // Si la tirada anterior esperaba su foto, ya no la va a tener: sale ahora, antes que esta.
        soltarEspera(publicar = true)
        ocultaEnCurso = ocultaPendiente
        ocultaPendiente = false
        etiquetaEnCurso = etiquetaPendiente
        etiquetaPendiente = null
        val prueba = pruebaPendiente
        pruebaPendiente = null
        // La prueba de torre se gasta acá, al lanzar, no al entrar (20/12).
        val pruebaTorre = s.pruebaTorre?.takeUnless { s.estadoPro.puedeUsarTorre(it) }
        // Después de lanzar (20/12, opción B de Lucas): si queda otra prueba se sigue probando en esa torre; si no,
        // queda «probada» hasta que la cámara deja el resultado ([volverDeLaPrueba]).
        var sigueProbando: String? = null
        var probada: String? = null
        if (pruebaTorre != null) {
            val clave = claveTorre(pruebaTorre)
            val registro = RegistroPruebas.registrarContando(s.pruebasPro, clave, hoy())
            if (RegistroPruebas.puedeProbar(registro, clave, hoy(), DiceRollerUiState.PRUEBAS_INICIALES_TORRE)) sigueProbando = pruebaTorre
            else probada = pruebaTorre
            // Gastó la última del cupo inicial: al terminar la tirada se abre la hoja Pro, una sola vez.
            val ultima = RegistroPruebas.usadas(registro, clave) == DiceRollerUiState.PRUEBAS_INICIALES_TORRE
            _uiState.update { it.copy(pruebasPro = registro, ventaTrasPrueba = ultima) }
            viewModelScope.launch { gestorPreferencias.guardarPruebasPro(registro) }
        }
        instanteToque = System.nanoTime()
        instantePrimerMovimiento = null
        instanteSesionLista = null
        rondas = 0
        acumulados.clear()
        gestorSonido.reiniciarEstadisticas()
        _uiState.update {
            it.copy(
                estaRodando = true, resultados = emptyList(), veredicto = null, metricas = null, noPublicada = null, anticipo = null,
                skinEnPrueba = prueba, vistaPrevia = null,
                torreEnPrueba = pruebaTorre?.let { TorreEnPrueba(it, mesaPara(s.pool.size, it)) },
                pruebaTorre = sigueProbando,
                torreProbada = probada
            )
        }
        // En una prueba ruedan los mismos dados con la skin probada; el pool (y lo que va al historial) no cambia.
        val dados = if (prueba == null) s.pool else s.pool.map { it.copy(skin = prueba) }
        iniciarRonda(dados, obstaculos = emptyList(), gesto = gesto, primeraRonda = true)
    }

    private fun iniciarRonda(dados: List<DadoEnMesa>, obstaculos: List<DadoVisual>, gesto: Gesto?, primeraRonda: Boolean) {
        val s = _uiState.value
        val semilla = Random.nextLong()
        // Con torre los dados se sueltan por arriba y la torre es parte del escenario físico.
        // En una tirada de prueba de torre se usan esa torre y su mesa; la elegida no cambia.
        val mesa = s.torreEnPrueba?.mesa ?: s.mesa
        val torre = (s.torreEnPrueba?.id ?: s.modeloTorre)?.let { ModelosTorre.construir(it, mesa) }
        val impulsos = if (torre != null) GeneradorLanzamiento.impulsosTorre(
            dados, torre, Random(semilla), alturasEntrada[torre.id] ?: torre.alturaCaida
        )
        else GeneradorLanzamiento.impulsos(dados, mesa, gesto, Random(semilla))
        // Reparto en la bandeja (20/12): con muchos dados salen en abanico y la bandeja se inclina un poco.
        val escenario = torre?.escenarioFisico(RepartoBandeja.para(torre.id, dados.size))
        val simulacion = SimulacionTirada(dados, impulsos, obstaculos, mesa, semilla, escenario = escenario)
        when (ModoDecision.efectivo(s.modo, s.discord.activo || GifPrueba.enUso, BuildConfig.DEBUG)) {
            // Modo 1: la sesión arranca ya; la mesa la avanza en vivo cuadro a cuadro.
            ModoDecision.FISICA_REAL -> {
                val sesion = SesionFisicaReal(simulacion)
                if (primeraRonda) instanteSesionLista = System.nanoTime()
                _uiState.update { it.copy(sesion = sesion) }
            }

            // Modo 2: primero se decide el número y se pre-simula todo (fuera del hilo de UI).
            ModoDecision.PREDETERMINADO -> {
                val deseados = if (primeraRonda && ModoDecision.valoresElegidos(s.modo, s.elegirValores, BuildConfig.DEBUG)) {
                    dados.associate { d -> d.id to (s.valoresElegidos[d.id] ?: d.tipo.maximo) }
                } else {
                    sorteo.lanzar(dados).associate { it.dado.id to it.valor }
                }
                _uiState.update { it.copy(preparando = true) }
                viewModelScope.launch {
                    val grabacion = withContext(Dispatchers.Default) { PreSimulador.grabar(simulacion) }
                    Log.d(TAG, "Pre-simulación: ${grabacion.milisegundosCalculo} ms para ${grabacion.duracion} s")
                    if (primeraRonda) instanteSesionLista = System.nanoTime()
                    val sesion = SesionResultadoPredeterminado(dados, grabacion, deseados, Random(semilla))
                    val anticipo = if (primeraRonda) anticipoDiscord(sesion) else null
                    _uiState.update { it.copy(preparando = false, sesion = sesion, anticipo = anticipo) }
                }
            }
        }
    }

    /** La mesa 3D avisa cada cuadro dibujado: se mide la latencia y suenan/vibran los choques. */
    fun onCuadro(frame: FrameMesa, instanteCuadroNanos: Long) {
        if (instantePrimerMovimiento == null && frame.dados.any { !it.enReposo }) {
            instantePrimerMovimiento = instanteCuadroNanos
        }
        if (frame.eventos.isEmpty()) return
        val s = _uiState.value
        // Cada lugar suena distinto: la torre de madera aguda y seca, la caja de cuero apagada.
        val perfil = PerfilAcustico.para(s.torreEnPrueba?.id ?: s.modeloTorre, s.materialMesa)
        if (s.audioHabilitado) gestorSonido.reproducir(frame.eventos, perfil, (s.torreEnPrueba?.mesa ?: s.mesa).ancho / 2f)
        if (s.vibracionHabilitada) {
            val golpe = frame.eventos
                .filter { it.tipo == TipoEvento.IMPACTO && (it.superficie == Superficie.PARED || it.velocidad > 150f) }
                .maxOfOrNull { it.velocidad }
            val ahora = SystemClock.uptimeMillis()
            if (golpe != null && ahora - ultimaVibracion > 50) {
                ultimaVibracion = ahora
                gestorHaptico.vibrarImpacto(golpe, velocidadMaxima = 250f)
            }
        }
    }

    // --- FLUIDEZ (20/12): cuántos dados mueve fluido este teléfono, medido con las tiradas reales ---

    /** Bandeja o torre: se miden aparte porque la torre cuesta mucho más dibujarla. */
    private fun lugarFluidez(s: DiceRollerUiState = _uiState.value): String =
        LugarFluidez.de(s.torreEnPrueba?.id ?: s.pruebaTorre ?: s.modeloTorre)

    /**
     * La mesa manda el tiempo entre cuadros de la caída: solo con la cámara quieta, sin el paso a la vista de arriba,
     * el corte al lanzar ni la vuelta a la torre. Se mide solo la primera ronda (las explosiones relanzan menos dados).
     */
    fun onFluidez(intervalosMs: List<Float>) {
        if (rondas != 0) return
        val s = _uiState.value
        // Copias de prueba: los cuadros crudos de cada caída, para revisar la medición contra tiradas reales.
        if (BuildConfig.PRUEBAS) {
            val sitio = s.torreEnPrueba?.id ?: s.modeloTorre ?: "bandeja-${s.materialMesa.name.lowercase()}"
            val linea = "FluidezCrudo ${lugarFluidez(s)} ${s.pool.size} $sitio " + intervalosMs.joinToString(",") { "%.1f".format(java.util.Locale.ROOT, it) }
            Log.d(TAG, linea)
            almacenFluidez?.anotarCaida(linea)
        }
        val cps = Fluidez.cuadrosPorSegundo(intervalosMs) ?: return
        val lugar = lugarFluidez(s)
        val antes = s.fluidez[lugar] ?: EstadoFluidez()
        val despues = Fluidez.registrar(antes, s.pool.size, cps, DiceRollerUiState.MAX_DADOS)
        Log.d(TAG, "Fluidez $lugar: ${s.pool.size} dados a ${"%.1f".format(cps)} cuadros/s → límite ${despues.limite ?: "sin límite"}")
        if (despues == antes) return
        _uiState.update { it.copy(fluidez = it.fluidez + (lugar to despues)) }
        almacenFluidez?.guardar(lugar, despues)
    }

    /**
     * Avisa una vez por apertura: al sumar el dado N+1, o al pasar a un lugar donde los dados de la mesa ya superan su
     * límite (decisión de Lucas, 20/12: si no, quien pasa de la bandeja al castillo con 30 dados no se entera).
     */
    private fun revisarAvisoFluidez(antes: Int, despues: Int, cambioDeLugar: Boolean = false) {
        if (avisoFluidezMostrado) return
        val s = _uiState.value
        val estado = s.fluidez[lugarFluidez(s)] ?: return
        val avisar = if (cambioDeLugar) Fluidez.superaLimite(estado, despues) else Fluidez.cruzaLimite(estado, antes, despues)
        if (!avisar) return
        // Con el aviso de dados quitados en pantalla, el de fluidez espera a que se cierre ([avisoExcesoCerrado]).
        if (s.excesoLugar != null) { fluidezTrasExceso = estado.limite; return }
        avisoFluidezMostrado = true
        _uiState.update { it.copy(avisoFluidez = estado.limite) }
    }

    fun avisoFluidezVisto() = _uiState.update { it.copy(avisoFluidez = null) }

    /** «Volver a medir» en Ajustes: borra lo medido en el lugar actual; se mide de nuevo con las próximas tiradas. */
    fun volverAMedirFluidez() {
        val lugar = lugarFluidez()
        _uiState.update { it.copy(fluidez = it.fluidez + (lugar to EstadoFluidez())) }
        almacenFluidez?.guardar(lugar, EstadoFluidez())
    }

    /** La mesa avisa que la sesión terminó: o se relanzan explosiones o se evalúa. */
    fun onSesionTerminada(sesion: SesionTirada) {
        val s = _uiState.value
        if (sesion !== s.sesion) return
        val ronda = sesion.resultados()
        acumulados += ronda
        rondas++
        val estadoFinal = sesion.estadoFinal()
        val siguienteId = (acumulados.maxOfOrNull { it.dado.id } ?: -1) + 1
        val extra = if (rondas < 20) s.sistema.dadosExplosivos(ronda, siguienteId) else emptyList()

        if (extra.isNotEmpty()) {
            _uiState.update { it.copy(sesion = null, dadosEnMesa = estadoFinal) }
            iniciarRonda(extra, obstaculos = estadoFinal, gesto = null, primeraRonda = false)
            return
        }

        val fin = System.nanoTime()
        val metricas = MetricasTirada(
            sesion = sesion.metricas(),
            preparacionMs = instanteSesionLista?.let { (it - instanteToque) / 1_000_000 },
            latenciaPrimerMovimientoMs = instantePrimerMovimiento?.let { (it - instanteToque) / 1_000_000 },
            duracionTotalMs = (fin - instanteToque) / 1_000_000,
            rondas = rondas,
            sonido = gestorSonido.estadisticas()
        )
        Log.d(TAG, "Tirada ${metricas.sesion.modo}: primer movimiento ${metricas.latenciaPrimerMovimientoMs} ms")
        _uiState.update {
            val veredicto = it.sistema.evaluar(acumulados, it.parametros)
            val entrada = EntradaHistorial(
                instante = System.currentTimeMillis(),
                sistemaId = it.sistema.id,
                notacion = traductor.notacion(it.pool, if (it.sistema.usaModificador) it.parametros.modificador else 0),
                valores = Notacion.valores(acumulados),
                nivel = veredicto.nivel,
                titulo = veredicto.titulo,
                detalle = veredicto.detalle,
                pool = it.pool,
                parametros = it.parametros
            )
            it.copy(
                sesion = null,
                estaRodando = false,
                dadosEnMesa = estadoFinal,
                resultados = acumulados.toList(),
                veredicto = veredicto,
                metricas = metricas,
                historial = (listOf(entrada) + it.historial).take(limiteHistorial(it.estadoPro.comprado))
            ).let { n -> n.copy(pistaGuardar = PistaGuardar.mostrar(n.historial, n.tiradasGuardadas, n.sistema, n.pistasGuardar)) }
        }
        val historial = _uiState.value.historial
        viewModelScope.launch { gestorPreferencias.guardarHistorial(historial) }
        // Primero queda guardada en el teléfono; publicarla es un paso aparte que puede esperar a la red.
        publicarEnDiscord()
    }

    override fun onCleared() {
        super.onCleared()
        gestorSonido.liberarMemoria()
        tienda?.desconectar()
    }

    private companion object {
        const val TAG = "DiceRoller"
        /** Cuánto se espera la foto de la mesa antes de publicar la tirada sin ella. */
        const val PLAZO_FOTO_MS = 3_000L
        /** La animación hay que dibujarla y codificarla: se le da más tiempo. */
        const val PLAZO_ANIMACION_MS = 25_000L
    }
}

class DiceRollerViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DiceRollerViewModel::class.java)) {
            val app = context.applicationContext
            @Suppress("UNCHECKED_CAST")
            val discord = ServicioDiscord.obtener(app)
            return DiceRollerViewModel(
                GestorSonido(app), GestorHaptico(app), GestorPreferencias(app), discord.gestor, discord.publicador,
                traductorDe(app), GestorCompraPro(app, PRODUCTO_PRO), almacenFluidez = AlmacenFluidez(app)
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

/** Id exacto del producto de compra única en Play Console (dd-3). */
const val PRODUCTO_PRO = "pro_unlock"

/** Qué pasó al tocar para sumar un dado: se sumó, ya estaba en el tope del lugar o la mesa estaba ocupada. */
enum class Suma { SUMADO, TOPE, NADA }
