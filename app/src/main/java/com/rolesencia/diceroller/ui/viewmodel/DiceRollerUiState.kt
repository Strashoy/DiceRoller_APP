package com.rolesencia.diceroller.ui.viewmodel

import com.rolesencia.diceroller.domain.historial.Alternar
import com.rolesencia.diceroller.domain.historial.MesaArmada
import com.rolesencia.diceroller.domain.historial.MemoriaAlternar
import androidx.annotation.StringRes
import com.rolesencia.diceroller.R
import com.rolesencia.pro.dominio.AvisoTienda
import com.rolesencia.pro.dominio.EstadoTienda
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.data.discord.EstadoDiscord
import com.rolesencia.diceroller.data.discord.FaseDiscord
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.discord.ConfigDiscord
import com.rolesencia.diceroller.domain.discord.EnvioDiscord
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.pro.EstadoPro
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.SistemaReglas
import com.rolesencia.diceroller.domain.reglas.Veredicto
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.sensorial.EstadisticasSonido
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ConfigMesa
import com.rolesencia.diceroller.tirada.DadoVisual
import com.rolesencia.diceroller.tirada.MetricasSesion
import com.rolesencia.diceroller.tirada.ModoDecision
import com.rolesencia.diceroller.tirada.SesionTirada

/** Mediciones de la última tirada, para comparar los dos modos. */
data class MetricasTirada(
    val sesion: MetricasSesion,
    /** Del toque a tener la sesión lista (crear cuerpos; en el modo 2 incluye la pre-simulación). */
    val preparacionMs: Long?,
    /** Del toque en "Lanzar" (o el fin del gesto) al primer cuadro con dados en movimiento. */
    val latenciaPrimerMovimientoMs: Long?,
    /** Del toque al veredicto final. */
    val duracionTotalMs: Long?,
    val rondas: Int,
    val sonido: EstadisticasSonido
)

data class DiceRollerUiState(
    val estaCargando: Boolean = true,

    // Configuración de la tirada
    val sistema: SistemaReglas = CatalogoSistemas.INICIAL,
    val pool: List<DadoEnMesa> = CatalogoSistemas.INICIAL.tiradaSugerida(),
    val parametros: ParametrosTirada = ParametrosTirada(),

    // Modo de decisión del número (cada uno en su apartado)
    val modo: ModoDecision = ModoDecision.FISICA_REAL,
    /** Sólo modo predeterminado: elegir a mano el número de cada dado (si no, se sortea). */
    val elegirValores: Boolean = false,
    val valoresElegidos: Map<Int, Int> = emptyMap(),

    // Mesa 3D
    val mesa: ConfigMesa = ConfigMesa(),
    val materialMesa: MaterialMesa = MaterialMesa.LONA,
    /** Torre de dados elegida ("madera", "castillo", "cuero"); null = lanzar sobre la bandeja. */
    val modeloTorre: String? = null,
    /** Tirada en curso: la mesa 3D la avanza cuadro a cuadro. */
    val sesion: SesionTirada? = null,
    /** Dados quietos sobre la mesa (antes de lanzar o después de terminar). */
    val dadosEnMesa: List<DadoVisual> = emptyList(),
    /** Calculando la pre-simulación (sólo modo predeterminado). */
    val preparando: Boolean = false,

    // Estado del juego
    val estaRodando: Boolean = false,
    val resultados: List<ResultadoDado> = emptyList(),
    val veredicto: Veredicto? = null,
    val metricas: MetricasTirada? = null,

    // Apariencia: con qué skin se agregan los dados nuevos
    val skinActual: SkinDado = CatalogoSkins.POR_TIPO,
    val skinsPersonalizadas: List<SkinDado> = emptyList(),
    /**
     * Skin de los dados ESPECIALES (estrés, hambre, miedo), aparte de la de los normales (03/12): así
     * la mesa mezcla colores. null = los especiales usan [skinActual].
     */
    val skinEspecial: SkinDado? = null,
    /** Los dados nuevos se agregan como ESPECIALES (Hambre, Miedo…). */
    val especialSiguiente: Boolean = false,
    /**
     * Prendido: cada sistema que propone sets (V5, Daggerheart…) pone los suyos al elegirlo. Apagado: el
     * set elegido a mano queda fijo en todos los sistemas (15/12). Elegir un set ya no lo apaga.
     */
    val skinsDelSistema: Boolean = true,
    /**
     * Sistema en el que se eligió un set a mano (15/12): ahí gana el elegido aunque [skinsDelSistema] esté
     * prendido. Al cambiar de sistema se borra y vuelven los sets del sistema nuevo.
     */
    val setAManoEn: String? = null,

    // Pro (dd-4): qué puede usar la persona. Los candados de la pantalla leen esto.
    val estadoPro: EstadoPro = EstadoPro(),
    /** dd-3: precio, oferta y compra según Google Play (kit Pro). */
    val tienda: EstadoTienda = EstadoTienda(),
    /** Aviso de la tienda para mostrar una vez (compra lista, pago pendiente, error, restaurar). */
    val avisoTienda: AvisoTienda? = null,
    /** Cuántos dados van fluidos en este teléfono, en la bandeja y en la torre (medido con las tiradas, 20/12). */
    val fluidez: Map<String, com.rolesencia.diceroller.domain.rendimiento.EstadoFluidez> = emptyMap(),
    /** Aviso pendiente al sumar el dado N+1: el N. Sale una vez por apertura de la app. */
    val avisoFluidez: Int? = null,
    /** Se quitaron dados porque no entraban en el lugar (20/12): aviso con «Deshacer». */
    val excesoLugar: ExcesoLugar? = null,
    /** La última tirada fue "Probar en una tirada" con esta skin (para ofrecer Pro junto al resultado). */
    val skinEnPrueba: SkinDado? = null,
    /**
     * La última tirada fue "Tirar con ella" con una torre Pro (29/11): la tirada y su resultado usan
     * esta torre y su mesa, pero la torre elegida ([modeloTorre]) no cambia y no se guarda nada.
     * Se borra con la próxima tirada o el próximo cambio de mesa, como [skinEnPrueba].
     */
    val torreEnPrueba: TorreEnPrueba? = null,
    /**
     * Torre Pro elegida para probar y todavía sin lanzar (20/12, decisión de Lucas): la mesa ya la muestra con su tope,
     * los dados se pueden cambiar y la prueba se gasta recién al lanzar. La torre elegida ([modeloTorre]) no cambia.
     */
    val pruebaTorre: String? = null,
    /** Se acaba de gastar la última tirada de prueba del cupo inicial de una torre: al terminar, la hoja Pro (una vez). */
    val ventaTrasPrueba: Boolean = false,
    /**
     * Se lanzó la última tirada de prueba posible de esta torre (20/12, Lucas): el resultado queda en ella con
     * «Castillo · probada», y la mesa vuelve a la torre propia cuando la cámara deja la toma de arriba.
     */
    val torreProbada: String? = null,
    /** Tiradas de prueba de hoy (clave → día): una por skin o torre por día (29/11). */
    val pruebasPro: Map<String, Long> = emptyMap(),
    /** Colores guardados con el "+" del creador (29/11). */
    val coloresPropios: List<Long> = emptyList(),
    /**
     * Lo bloqueado que se ve detrás de la hoja Pro (29/11): **solo se dibuja**. Nunca toca la skin, el
     * pool ni la torre reales, no se guarda y se borra al cerrar la hoja. Null = la mesa real.
     */
    val vistaPrevia: VistaPrevia? = null,

    // Ajustes (mismos que el Lanzador Legendario)
    val audioHabilitado: Boolean = true,
    val vibracionHabilitada: Boolean = true,
    val pantallaEncendida: Boolean = true,
    /** Modo inmersivo: oculta las barras del sistema (vuelven deslizando desde el borde). */
    val pantallaCompleta: Boolean = true,
    /** Leer el veredicto en voz alta (como el "speech" de Dice by PCalc). */
    val vozHabilitada: Boolean = false,
    /** Agitar el teléfono lanza los dados, como sacudir un cubilete. */
    val agitarHabilitado: Boolean = true,
    /** Controles para zurdos: los botones de los costados de LANZAR cambian de lado. */
    val manoIzquierda: Boolean = false,
    /** Veces que se mostró "cómo quitar un dado" (se muestra sólo las primeras). */
    val pistasQuitar: Int = 0,
    /** Veces que se mostró "Repetiste esta tirada · Guardar" ([PistaGuardar]). */
    val pistasGuardar: Int = 0,
    /** Mostrar esa pista cuando terminen de rodar los dados. */
    val pistaGuardar: Boolean = false,
    /** La persona ya tocó el botón de skin de la solapa: deja de latir. */
    val selectorSkinDescubierto: Boolean = false,

    // Historial (más reciente primero) y tiradas frecuentes guardadas con nombre
    val historial: List<EntradaHistorial> = emptyList(),
    val tiradasGuardadas: List<TiradaGuardada> = emptyList(),
    /** Lo que recuerda el botón ↻ (no se guarda: vale mientras la app está abierta). */
    val memoriaAlternar: MemoriaAlternar? = null,

    // Discord: publicar cada tirada en el canal de la mesa
    val discord: ConfigDiscord = ConfigDiscord(),
    val estadoDiscord: EstadoDiscord = EstadoDiscord(),
    /**
     * Tirada (por su instante) que espera la foto de la mesa para publicarse con ella. La mesa 3D la
     * entrega cuando la cámara termina de bajar a la toma cenital.
     */
    val fotoPedida: Long? = null,
    /** La imagen pedida es la tirada animada (GIF) y no sólo la foto del resultado. */
    val fotoAnimada: Boolean = false,
    /**
     * La imagen de la tirada en curso, pedida al empezar (12/12): con Discord y Resultado predeterminado
     * el resultado ya se conoce y la mesa la arma mientras los dados caen. Vive hasta la próxima tirada.
     */
    val anticipo: AnticipoDiscord? = null,
    /** Por qué la última tirada no se publicó aunque Discord esté encendido. */
    val noPublicada: MotivoNoPublicada? = null,
    /** Resultado del botón "Enviar prueba" de Ajustes. */
    val pruebaDiscord: PruebaDiscord? = null,
    /** Discord rechazó el webhook y se apagó el envío: falta avisarle al usuario. */
    val avisoWebhookInvalido: Boolean = false
) {
    /**
     * La skin con que entra un dado a la mesa según su rol: la del sistema (si la propone y los sets
     * del sistema están activados) o la elegida por el usuario.
     */
    fun skinPara(rol: RolDado, enSistema: SistemaReglas = sistema): SkinDado =
        (if (mandaElSistema(enSistema.id)) CatalogoSkins.sugeridaPara(enSistema.id, rol == RolDado.ESPECIAL) else null)
            ?: if (rol == RolDado.ESPECIAL) skinEspecial ?: skinActual else skinActual

    /** El sistema pone su set: interruptor prendido y sin un set elegido a mano en ese sistema. */
    fun mandaElSistema(sistemaId: String = sistema.id): Boolean = skinsDelSistema && setAManoEn != sistemaId

    /**
     * La skin que se ve en la solapa y en los dados inactivos del carrusel: la misma con la que
     * entrarían a la mesa. La normal, salvo con "Agregar como especial" prendido.
     */
    val mesaArmada: MesaArmada get() = MesaArmada(sistema.id, pool, parametros)

    /** Adónde lleva el botón ↻, o null si no hay otra tirada del mismo sistema. */
    val destinoAlternar: MesaArmada? get() = Alternar.destino(historial, mesaArmada, memoriaAlternar)

    val skinParaAgregar: SkinDado get() = skinPara(if (especialSiguiente) RolDado.ESPECIAL else RolDado.NORMAL)

    companion object {
        val MAX_DADOS = com.rolesencia.diceroller.BuildConfig.TOPE_DADOS
        /** Tiradas de prueba de cada torre Pro antes de pasar a una por día (decisión de Lucas, 20/12). */
        const val PRUEBAS_INICIALES_TORRE = 3
    }
}

/** Tiradas que no van al canal aunque Discord esté encendido. */
enum class MotivoNoPublicada {
    /** El máster la lanzó con "Tirada oculta". */
    OCULTA,
    /** Los números se eligieron a mano (modo predeterminado): no es una tirada, no se publica. */
    VALORES_ELEGIDOS
}

enum class PruebaDiscord(@StringRes val texto: Int) {
    EN_CURSO(R.string.ui_dc_prueba_en_curso),
    LLEGO(R.string.ui_dc_prueba_llego),
    SIN_CONEXION(R.string.ui_dc_prueba_sin_conexion),
    WEBHOOK_INVALIDO(R.string.ui_dc_prueba_webhook_invalido),
    RECHAZADA(R.string.ui_dc_prueba_rechazada)
}

/** Lo que el indicador de la pantalla dice sobre la publicación de la última tirada. */
enum class AvisoDiscord(@StringRes val texto: Int) {
    ENVIANDO(R.string.ui_discord_enviando),
    EN_COLA(R.string.ui_discord_en_cola),
    ENVIADA(R.string.ui_discord_enviada),
    NO_ENVIADA(R.string.ui_discord_no_enviada),
    OCULTA(R.string.ui_discord_oculta),
    VALORES_ELEGIDOS(R.string.ui_discord_valores_elegidos)
}

/**
 * La mesa está ocupada: ruedan los dados, se pre-simula la tirada o se espera la foto de Discord.
 * Mientras dura, la interfaz entera se deshabilita salvo tocar la mesa (ver [interaccionHabilitada]).
 * Así no hay toques que se pierdan en silencio (N1: "Otra vez" no hacía nada al tocarlo en pleno rodaje).
 *
 * La espera de la foto cuenta (si se abre una hoja y se tira de nuevo, la tirada sale sin imagen),
 * pero la del GIF no: puede durar hasta 25 s y dejar la app muerta ese tiempo es peor.
 */
val DiceRollerUiState.mesaOcupada: Boolean
    get() = estaRodando || preparando || (fotoPedida != null && !fotoAnimada)

/** Todo lo que no sea tocar la mesa (lanzar, atajos, hojas, dados, ajustes) sólo responde con la mesa libre. */
val DiceRollerUiState.interaccionHabilitada: Boolean
    get() = !mesaOcupada

/**
 * Qué mostrar junto al resultado: sale de la última tirada del historial, no de un estado aparte,
 * así nunca dice "enviada" sobre una tirada que no es la que está en pantalla.
 */
val DiceRollerUiState.avisoDiscord: AvisoDiscord?
    get() {
        if (!discord.activo || veredicto == null || estaRodando || preparando) return null
        val ultima = historial.firstOrNull() ?: return null
        return when {
            noPublicada == MotivoNoPublicada.OCULTA -> AvisoDiscord.OCULTA
            noPublicada == MotivoNoPublicada.VALORES_ELEGIDOS -> AvisoDiscord.VALORES_ELEGIDOS
            // Mientras se saca la foto todavía no entró en la cola, pero ya está en camino.
            ultima.instante == fotoPedida -> AvisoDiscord.ENVIANDO
            ultima.instante in estadoDiscord.pendientes ->
                if (estadoDiscord.fase == FaseDiscord.REINTENTANDO) AvisoDiscord.EN_COLA else AvisoDiscord.ENVIANDO
            ultima.discord == EnvioDiscord.ENVIADA -> AvisoDiscord.ENVIADA
            ultima.discord == EnvioDiscord.NO_ENVIADA -> AvisoDiscord.NO_ENVIADA
            else -> null
        }
    }

/**
 * Lo que la mesa dibuja mientras la hoja Pro muestra algo bloqueado (29/11). La arma el ViewModel con
 * las mismas reglas que la mesa real (bandeja de la torre, disposición de los dados), pero vive aparte:
 * la mesa real no cambia y no hay nada que revertir al cerrar la hoja.
 */
data class VistaPrevia(
    val mesa: ConfigMesa,
    val modeloTorre: String?,
    val dados: List<DadoVisual>
)

/**
 * Un cambio dejaba más dados de los que se ven en ese lugar ([com.rolesencia.diceroller.tirada.torre.CapacidadLugar]):
 * se quitaron los [quitados] últimos agregados. [lugar] es el id de la torre o null (bandeja). Con [aBandeja] no hay
 * un cambio que deshacer (se abrió la app o cambió la pantalla): el aviso ofrece pasar con todos a la bandeja sola.
 */
data class ExcesoLugar(val lugar: String?, val maximo: Int, val quitados: Int, val aBandeja: Boolean = false)

/** La torre con la que salió una tirada de prueba, y la mesa con el fondo que esa torre necesita. */
data class TorreEnPrueba(val id: String, val mesa: ConfigMesa)

/** Lo que la mesa necesita para armar por adelantado la imagen de Discord de la tirada en curso. */
class AnticipoDiscord(
    val id: Long,
    val sesion: com.rolesencia.diceroller.tirada.predeterminada.SesionResultadoPredeterminado,
    val veredicto: Veredicto,
    val animada: Boolean
)
