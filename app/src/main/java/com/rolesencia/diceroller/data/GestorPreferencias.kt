package com.rolesencia.diceroller.data

import com.rolesencia.diceroller.domain.apariencia.ColoresPropios
import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rolesencia.pro.dominio.RegistroPruebas
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.ColorArgb
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.discord.EnvioDiscord
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.texto.CodecTexto
import com.rolesencia.diceroller.domain.historial.MAX_HISTORIAL_PRO
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ModoDecision
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Misma receta que el Lanzador Legendario (DataStore Preferences), con la mesa generalizada a N dados.
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dice_roller_prefs")

data class PreferenciasGuardadas(
    val sistemaId: String?,
    val pool: List<DadoEnMesa>,
    val skinsPersonalizadas: List<SkinDado>,
    val skinSeleccionada: String?,
    val skinEspecial: String? = null,
    val modificador: Int,
    val objetivo: Int?,
    val conservar: Conservar,
    val modo: ModoDecision,
    val materialMesa: MaterialMesa,
    val modeloTorre: String?,
    val skinsDelSistema: Boolean,
    /** Sistema donde se eligió un set a mano (15/12, ver DiceRollerUiState.setAManoEn). */
    val setAManoEn: String? = null,
    val audioHabilitado: Boolean,
    val vibracionHabilitada: Boolean,
    val pantallaEncendida: Boolean,
    val pantallaCompleta: Boolean = true,
    val vozHabilitada: Boolean = false,
    val agitarHabilitado: Boolean = true,
    val manoIzquierda: Boolean = false,
    val pistasQuitar: Int = 0,
    val pistasGuardar: Int = 0,
    val historialDescubierto: Boolean = false,
    /** Ya tocó el botón de skin de la solapa: deja de latir (05/12). */
    val selectorSkinDescubierto: Boolean = false,
    /** Copia local de la compra Pro. Se lee con el resto pero se guarda aparte ([GestorPreferencias.guardarProComprado]). */
    val proComprado: Boolean = false,
    /** Tiradas de prueba de hoy (id de skin → día). Se guarda aparte ([GestorPreferencias.guardarPruebasPro]). */
    val pruebasPro: Map<String, Long> = emptyMap(),
    /** Colores guardados con el "+" del creador. Se guardan aparte ([GestorPreferencias.guardarColoresPropios]). */
    val coloresPropios: List<Long> = emptyList(),
    // Se leen junto con el resto pero se guardan aparte (guardarHistorial / guardarTiradas):
    // así cambiar un ajuste no reescribe 50 tiradas.
    val historial: List<EntradaHistorial> = emptyList(),
    val tiradasGuardadas: List<TiradaGuardada> = emptyList()
)

class GestorPreferencias(private val context: Context) {

    private companion object {
        val SISTEMA = stringPreferencesKey("sistema_id")
        val POOL = stringPreferencesKey("pool")
        val SKINS = stringPreferencesKey("skins_personalizadas")
        val SKIN_SELECCIONADA = stringPreferencesKey("skin_seleccionada")
        val SKIN_ESPECIAL = stringPreferencesKey("skin_especial")
        val MODIFICADOR = intPreferencesKey("modificador")
        val OBJETIVO = intPreferencesKey("objetivo")
        val CONSERVAR = stringPreferencesKey("conservar")
        val MODO = stringPreferencesKey("modo_decision")
        val MATERIAL = stringPreferencesKey("material_mesa")
        val TORRE = stringPreferencesKey("modelo_torre")
        val SKINS_SISTEMA = booleanPreferencesKey("skins_del_sistema")
        val SET_A_MANO_EN = stringPreferencesKey("set_a_mano_en")
        /**
         * 15/12: hasta la versión 8, elegir un set apagaba "Sets del sistema de juego" sin preguntar. Sin
         * esta marca, el apagado viene de esa regla vieja y no de la persona: se lee prendido una vez.
         */
        val REGLA_SETS_15_12 = booleanPreferencesKey("regla_sets_15_12")
        val AUDIO = booleanPreferencesKey("audio_habilitado")
        val VIBRACION = booleanPreferencesKey("vibracion_habilitada")
        val PANTALLA = booleanPreferencesKey("pantalla_encendida")
        val PANTALLA_COMPLETA = booleanPreferencesKey("pantalla_completa")
        val VOZ = booleanPreferencesKey("voz_habilitada")
        val AGITAR = booleanPreferencesKey("agitar_habilitado")
        val ZURDO = booleanPreferencesKey("mano_izquierda")
        val PISTAS_QUITAR = intPreferencesKey("pistas_quitar")
        val PISTAS_GUARDAR = intPreferencesKey("pistas_guardar")
        val HISTORIAL_DESCUBIERTO = booleanPreferencesKey("historial_descubierto")
        val SELECTOR_SKIN_DESCUBIERTO = booleanPreferencesKey("selector_skin_descubierto")
        /** Formato viejo (textos ya traducidos): se borra al guardar el nuevo. */
        val HISTORIAL_VIEJO = stringPreferencesKey("historial")
        /** 02/12: título y detalle sin traducir, para que el historial salga en un solo idioma. */
        val HISTORIAL = stringPreferencesKey("historial_v2")
        val TIRADAS = stringPreferencesKey("tiradas_guardadas")
        val PRO_COMPRADO = booleanPreferencesKey("pro_comprado")
        val PRUEBAS_PRO = stringPreferencesKey("pruebas_pro")
        val COLORES_PROPIOS = stringPreferencesKey("colores_propios")
        const val SIN_OBJETIVO = Int.MIN_VALUE
    }

    val preferenciasFlow: Flow<PreferenciasGuardadas> = context.dataStore.data
        .catch { e ->
            if (e is IOException) {
                Log.e("GestorPreferencias", "Error leyendo preferencias", e)
                emit(emptyPreferences())
            } else throw e
        }
        .map { p ->
            PreferenciasGuardadas(
                sistemaId = p[SISTEMA],
                pool = decodificarPool(p[POOL].orEmpty(), decodificarSkins(p[SKINS].orEmpty())),
                skinsPersonalizadas = decodificarSkins(p[SKINS].orEmpty()),
                skinSeleccionada = p[SKIN_SELECCIONADA],
                skinEspecial = p[SKIN_ESPECIAL],
                modificador = p[MODIFICADOR] ?: 0,
                objetivo = p[OBJETIVO]?.takeIf { it != SIN_OBJETIVO },
                conservar = p[CONSERVAR]?.let { runCatching { Conservar.valueOf(it) }.getOrNull() } ?: Conservar.TODOS,
                modo = p[MODO]?.let { runCatching { ModoDecision.valueOf(it) }.getOrNull() } ?: ModoDecision.FISICA_REAL,
                materialMesa = p[MATERIAL]?.let { runCatching { MaterialMesa.valueOf(it) }.getOrNull() } ?: MaterialMesa.LONA,
                modeloTorre = p[TORRE]?.takeIf { it.isNotEmpty() },
                skinsDelSistema = if (p[REGLA_SETS_15_12] == true) p[SKINS_SISTEMA] ?: true else true,
                setAManoEn = p[SET_A_MANO_EN]?.takeIf { it.isNotEmpty() },
                audioHabilitado = p[AUDIO] ?: true,
                vibracionHabilitada = p[VIBRACION] ?: true,
                pantallaEncendida = p[PANTALLA] ?: true,
                pantallaCompleta = p[PANTALLA_COMPLETA] ?: true,
                vozHabilitada = p[VOZ] ?: false,
                agitarHabilitado = p[AGITAR] ?: true,
                manoIzquierda = p[ZURDO] ?: false,
                pistasQuitar = p[PISTAS_QUITAR] ?: 0,
                pistasGuardar = p[PISTAS_GUARDAR] ?: 0,
                historialDescubierto = p[HISTORIAL_DESCUBIERTO] ?: false,
                selectorSkinDescubierto = p[SELECTOR_SKIN_DESCUBIERTO] ?: false,
                proComprado = p[PRO_COMPRADO] ?: false,
                pruebasPro = RegistroPruebas.decodificar(p[PRUEBAS_PRO].orEmpty()),
                coloresPropios = ColoresPropios.decodificar(p[COLORES_PROPIOS].orEmpty()),
                historial = decodificarHistorial(p[HISTORIAL].orEmpty(), decodificarSkins(p[SKINS].orEmpty())),
                tiradasGuardadas = decodificarTiradas(p[TIRADAS].orEmpty(), decodificarSkins(p[SKINS].orEmpty()))
            )
        }

    suspend fun guardar(prefs: PreferenciasGuardadas) {
        context.dataStore.edit { p ->
            prefs.sistemaId?.let { p[SISTEMA] = it }
            p[POOL] = codificarPool(prefs.pool)
            p[SKINS] = codificarSkins(prefs.skinsPersonalizadas)
            prefs.skinSeleccionada?.let { p[SKIN_SELECCIONADA] = it }
            if (prefs.skinEspecial != null) p[SKIN_ESPECIAL] = prefs.skinEspecial else p.remove(SKIN_ESPECIAL)
            p[MODIFICADOR] = prefs.modificador
            p[OBJETIVO] = prefs.objetivo ?: SIN_OBJETIVO
            p[CONSERVAR] = prefs.conservar.name
            p[MODO] = prefs.modo.name
            p[MATERIAL] = prefs.materialMesa.name
            p[TORRE] = prefs.modeloTorre.orEmpty()
            p[SKINS_SISTEMA] = prefs.skinsDelSistema
            p[SET_A_MANO_EN] = prefs.setAManoEn.orEmpty()
            p[REGLA_SETS_15_12] = true
            p[AUDIO] = prefs.audioHabilitado
            p[VIBRACION] = prefs.vibracionHabilitada
            p[PANTALLA] = prefs.pantallaEncendida
            p[PANTALLA_COMPLETA] = prefs.pantallaCompleta
            p[VOZ] = prefs.vozHabilitada
            p[AGITAR] = prefs.agitarHabilitado
            p[ZURDO] = prefs.manoIzquierda
            p[PISTAS_QUITAR] = prefs.pistasQuitar
            p[PISTAS_GUARDAR] = prefs.pistasGuardar
            p[HISTORIAL_DESCUBIERTO] = prefs.historialDescubierto
            p[SELECTOR_SKIN_DESCUBIERTO] = prefs.selectorSkinDescubierto
        }
    }

    /** El límite según la compra lo aplica el ViewModel; acá sólo el techo técnico. */
    suspend fun guardarHistorial(historial: List<EntradaHistorial>) {
        context.dataStore.edit {
            it[HISTORIAL] = codificarHistorial(historial.take(MAX_HISTORIAL_PRO))
            it.remove(HISTORIAL_VIEJO)
        }
    }

    /** Lo escribe Billing (dd-3) o, en debug, el interruptor "Simular Pro". */
    suspend fun guardarProComprado(comprado: Boolean) {
        context.dataStore.edit { it[PRO_COMPRADO] = comprado }
    }

    /** Una tirada de prueba por skin por día (29/11): solo se guardan las de hoy. */
    suspend fun guardarPruebasPro(registro: Map<String, Long>) {
        context.dataStore.edit { it[PRUEBAS_PRO] = RegistroPruebas.codificar(registro) }
    }

    /** Colores del "+" del creador (29/11). */
    suspend fun guardarColoresPropios(colores: List<Long>) {
        context.dataStore.edit { it[COLORES_PROPIOS] = ColoresPropios.codificar(colores) }
    }

    suspend fun guardarTiradas(tiradas: List<TiradaGuardada>) {
        context.dataStore.edit { it[TIRADAS] = codificarTiradas(tiradas) }
    }
}

/** "D6:N:rojo,D6:N:rojo,LEGENDARIO:N:por_tipo" — tipo, rol y skin de cada dado. */
internal fun codificarPool(pool: List<DadoEnMesa>): String =
    pool.joinToString(",") { "${it.tipo.name}:${if (it.rol == RolDado.ESPECIAL) "E" else "N"}:${it.skin.id}" }

internal fun decodificarPool(texto: String, skins: List<SkinDado> = emptyList()): List<DadoEnMesa> =
    texto.split(",").filter { it.isNotBlank() }.mapIndexedNotNull { i, token ->
        val partes = token.split(":")
        val tipo = runCatching { TipoDado.valueOf(partes[0]) }.getOrNull() ?: return@mapIndexedNotNull null
        DadoEnMesa(
            i, tipo,
            if (partes.getOrNull(1) == "E") RolDado.ESPECIAL else RolDado.NORMAL,
            CatalogoSkins.porId(partes.getOrNull(2), skins)
        )
    }

/**
 * Skins del usuario, una por línea: "id|nombre|cuerpo|tinta|borde|estilo|color2|tipografia|imagenes"
 * (colores en hex; borde y color2 opcionales; imágenes separadas por ";"). Las líneas viejas de
 * 4-5 campos se siguen leyendo.
 */
private val SEPARADOR_SKINS = Char(10).toString()   // salto de línea

internal fun codificarSkins(skins: List<SkinDado>): String = skins.joinToString(SEPARADOR_SKINS) { s ->
    listOf(
        s.id, s.nombre.replace("|", " ").replace(SEPARADOR_SKINS, " "),
        s.cuerpo?.let { ColorArgb.hex(it) }.orEmpty(), ColorArgb.hex(s.tinta), s.borde?.let { ColorArgb.hex(it) }.orEmpty(),
        s.estilo.name, s.color2?.let { ColorArgb.hex(it) }.orEmpty(), s.tipografia.name, s.imagenes.joinToString(";")
    ).joinToString("|")
}

internal fun decodificarSkins(texto: String): List<SkinDado> = texto.lines().filter { it.isNotBlank() }.mapNotNull { linea ->
    val p = linea.split("|")
    if (p.size < 4) return@mapNotNull null
    SkinDado(
        id = p[0], nombre = p[1], categoria = CategoriaSkin.PERSONALIZADAS,
        cuerpo = ColorArgb.desdeHex(p[2]) ?: return@mapNotNull null,
        tinta = ColorArgb.desdeHex(p[3]) ?: return@mapNotNull null,
        borde = p.getOrNull(4)?.let { ColorArgb.desdeHex(it) },
        estilo = p.getOrNull(5)?.let { runCatching { EstiloSkin.valueOf(it) }.getOrNull() } ?: EstiloSkin.SOLIDO,
        color2 = p.getOrNull(6)?.let { ColorArgb.desdeHex(it) },
        tipografia = p.getOrNull(7)?.let { runCatching { Tipografia.valueOf(it) }.getOrNull() } ?: Tipografia.CLASICA,
        imagenes = p.getOrNull(8)?.split(";")?.filter { it.isNotBlank() }.orEmpty()
    )
}

// --- Historial y tiradas guardadas: una por línea, campos separados por "|" ---

private fun limpio(texto: String) = texto.replace("|", "/").replace(SEPARADOR_SKINS, " ")

private fun codificarParametros(p: ParametrosTirada) = "${p.modificador};${p.objetivo ?: ""};${p.conservar.name}"

private fun decodificarParametros(texto: String): ParametrosTirada {
    val p = texto.split(";")
    return ParametrosTirada(
        modificador = p.getOrNull(0)?.toIntOrNull() ?: 0,
        objetivo = p.getOrNull(1)?.toIntOrNull(),
        conservar = p.getOrNull(2)?.let { runCatching { Conservar.valueOf(it) }.getOrNull() } ?: Conservar.TODOS
    )
}

/**
 * "instante|sistemaId|notación|valores|nivel|título|detalle|pool|parámetros|discord".
 * Título y detalle van con [CodecTexto] (sin traducir); el nombre del sistema sale del catálogo.
 */
internal fun codificarHistorial(historial: List<EntradaHistorial>): String = historial.joinToString(SEPARADOR_SKINS) { e ->
    listOf(
        e.instante.toString(), e.sistemaId, limpio(e.notacion), limpio(e.valores),
        e.nivel.name, CodecTexto.codificar(e.titulo), CodecTexto.codificar(e.detalle), codificarPool(e.pool), codificarParametros(e.parametros),
        e.discord?.name.orEmpty()
    ).joinToString("|")
}

internal fun decodificarHistorial(texto: String, skins: List<SkinDado> = emptyList()): List<EntradaHistorial> =
    texto.lines().filter { it.isNotBlank() }.mapNotNull { linea ->
        val p = linea.split("|")
        if (p.size < 10) return@mapNotNull null
        EntradaHistorial(
            instante = p[0].toLongOrNull() ?: return@mapNotNull null,
            sistemaId = p[1], notacion = p[2], valores = p[3],
            nivel = runCatching { NivelResultado.valueOf(p[4]) }.getOrNull() ?: NivelResultado.NEUTRO,
            titulo = CodecTexto.decodificar(p[5]) ?: return@mapNotNull null,
            detalle = CodecTexto.decodificar(p[6]) ?: return@mapNotNull null,
            pool = decodificarPool(p[7], skins),
            parametros = decodificarParametros(p[8]),
            discord = p[9].takeIf { it.isNotEmpty() }?.let { runCatching { EnvioDiscord.valueOf(it) }.getOrNull() }
        )
    }

/** "nombre|sistemaId|pool|parámetros" */
internal fun codificarTiradas(tiradas: List<TiradaGuardada>): String = tiradas.joinToString(SEPARADOR_SKINS) { t ->
    listOf(limpio(t.nombre), t.sistemaId, codificarPool(t.pool), codificarParametros(t.parametros)).joinToString("|")
}

internal fun decodificarTiradas(texto: String, skins: List<SkinDado> = emptyList()): List<TiradaGuardada> =
    texto.lines().filter { it.isNotBlank() }.mapNotNull { linea ->
        val p = linea.split("|")
        if (p.size < 4) return@mapNotNull null
        TiradaGuardada(p[0], p[1], decodificarPool(p[2], skins), decodificarParametros(p[3]))
    }
