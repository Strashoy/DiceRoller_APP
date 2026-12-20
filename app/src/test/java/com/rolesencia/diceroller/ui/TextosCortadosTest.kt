package com.rolesencia.diceroller.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.discord.ConfigDiscord
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.Notacion
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ModoDecision
import com.rolesencia.diceroller.ui.components.HojaAjustes
import com.rolesencia.diceroller.ui.components.HojaHistorial
import com.rolesencia.diceroller.ui.components.HojaLicencias
import com.rolesencia.diceroller.ui.components.HojaParametros
import com.rolesencia.diceroller.ui.components.ObjetivoPro
import com.rolesencia.diceroller.ui.components.SelectorSistema
import com.rolesencia.diceroller.ui.components.ofertaDadoDice
import com.rolesencia.diceroller.ui.components.textosProbadorDadoDice
import com.rolesencia.diceroller.ui.components.titulo
import com.rolesencia.diceroller.ui.skins.CreadorSkin
import com.rolesencia.diceroller.ui.skins.HojaSkins
import com.rolesencia.diceroller.ui.theme.DiceRollerTheme
import com.rolesencia.pro.ui.BarraProbador
import com.rolesencia.pro.ui.HojaVentaPro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Detector de textos cortados (13/12): abre cada hoja sin teléfono, con la letra de Android de verdad, y
 * pregunta a Compose dónde terminó cada renglón. Corre en el ancho más chico (320 dp), en los dos idiomas.
 *
 * Un texto está mal si ([cortes]):
 * - se salió de su lugar, o terminó en "…";
 * - un renglón termina en medio de una palabra ("Aguamarin-a"). Esto Compose no lo cuenta como error;
 * - un marco se dibuja encima ([tapadoPorMarco]). El texto entra en su lugar, pero no se lee entero.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class TextosCortadosTest(private val idioma: String, private val letra: Float) {

    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun casos() = listOf("es", "en").flatMap { i -> listOf(1f, 1.15f).map { arrayOf<Any>(i, it) } }
    }

    @get:Rule val regla = createAndroidComposeRule<ComponentActivity>()

    private var actual by mutableStateOf<(@Composable () -> Unit)?>(null)

    private fun revisar(nombre: String = "", conPuntos: Boolean = false, contenido: @Composable () -> Unit) {
        if (actual == null) {
            RuntimeEnvironment.setQualifiers("$idioma-w320dp-h4000dp-xxhdpi")
            RuntimeEnvironment.setFontScale(letra)
            regla.activityRule.scenario.recreate()
            regla.setContent { DiceRollerTheme { key(actual) { actual?.invoke() } } }
        }
        actual = contenido
        regla.waitForIdle()
        val textos = regla.textos()
        assertTrue("no se midió ningún texto", textos.size > 2)
        println("$idioma $letra: ${textos.size} textos")
        assertEquals(nombre, emptyList<String>(), textos.mapNotNull { (nodo, texto) -> texto.corte() ?: texto.tapadoPorMarco(nodo) }.filterNot { conPuntos && it.startsWith("termina en …") })
    }

    @Test fun tirada() = CatalogoSistemas.todos.forEach { s ->
        revisar(s.id) { HojaParametros(ParametrosTirada(objetivo = s.campoObjetivo?.porDefecto), true, s.campoObjetivo, true, {}, {}, {}, {}, {}, {}) }
    }

    /** También con cada nombre marcado, que va en negrita y ocupa más. */
    @Test fun sets() = listOf("por_tipo", "aguamarina", "pergamino", "esmeralda", "turquesa", "cristal", "zafiro_cristal").forEach { id ->
        revisar(id) { HojaSkins(CatalogoSkins.porId(id), emptyList(), "d20", { false }, {}, {}, {}, {}, {}, {}) }
    }

    @Test fun sistemas() = revisar { SelectorSistema(CatalogoSistemas.todos.first(), {}, true, {}, {}) }

    @Test fun ajustes() = revisar {
        HojaAjustes(
            ModoDecision.FISICA_REAL, true, {}, emptyList(), false, emptyMap(), {}, {}, null, hayTorre = false, MaterialMesa.entries.first(), {},
            audio = true, {}, vibracion = true, {}, pantallaEncendida = true, {}, pantallaCompleta = true, {}, voz = true, {}, agitar = true, {},
            zurdo = false, {}, ConfigDiscord(habilitado = true), null, {}, {}, {}
        )
    }

    // La línea de fluidez con el nombre de lugar más largo, con límite y sin límite.
    @Test fun fluidez() = listOf(18, null).forEach { n ->
        revisar("fluidez $n") { com.rolesencia.diceroller.ui.components.FilaFluidez(n, "Castillo de piedra") {} }
    }

    @Test fun licencias() = revisar { HojaLicencias {} }

    @Test fun creador() = revisar { CreadorSkin(null, CatalogoSkins.POR_TIPO, 0, {}, {}) }

    @Test fun historial_y_guardadas() {
        val ahora = System.currentTimeMillis()
        val entradas = CatalogoSistemas.todos.mapIndexed { i, s ->
            val pool = s.tiradaSugerida()
            val p = ParametrosTirada(5, s.campoObjetivo?.porDefecto)
            val v = s.evaluar(pool.map { ResultadoDado(it, it.tipo.maximo) }, p)
            EntradaHistorial(ahora - 3_600_000L * (i + 1), s.id, Notacion.de(pool, 5), pool.joinToString(" · ") { "${it.tipo.maximo}" }, v.nivel, v.titulo, v.detalle, pool, p)
        }
        val guardadas = CatalogoSistemas.todos.map { TiradaGuardada("Espada larga ${it.id.length}${it.id.take(2)}", it.id, it.tiradaSugerida(), ParametrosTirada(5)) }
        listOf(0, 1).forEach { pestana ->
            // Lucas, 11/12: qué se tiró y qué salió, un renglón cada uno; los muy largos terminan en "…".
            revisar("pestaña $pestana", conPuntos = true) { HojaHistorial(entradas, guardadas, "1d20 + 5", "1d20 + 5", true, { true }, {}, { true }, {}, {}, {}, pestanaInicial = pestana) }
        }
    }

    @Test fun venta_y_probador() = listOf("madera", "castillo", "cuero").forEach { id ->
        revisar("venta $id") { HojaVentaPro(ofertaDadoDice(ObjetivoPro.Torre(id), 40), "US$ 3,99", {}, {}, {}, precioSinDescuento = "US$ 6,99") }
        // 15/12: la tienda no respondió. En vez del precio, el aviso con "Reintentar".
        revisar("venta sin tienda $id") { HojaVentaPro(ofertaDadoDice(ObjetivoPro.Torre(id)), null, {}, {}, {}, sinProducto = true, onReintentar = {}) }
        revisar("probador $id") { BarraProbador(ObjetivoPro.Torre(id).titulo(LocalContext.current), {}, {}, {}, false, textos = textosProbadorDadoDice()) }
    }
}

internal fun androidx.compose.ui.test.junit4.ComposeTestRule.textos(): List<Pair<SemanticsNode, TextLayoutResult>> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes().flatMap { n ->
            buildList { n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(this) }.map { n to it }
        }

/**
 * Un `Modifier.border` se dibuja por encima de lo que tiene adentro: si el margen es menor que el grosor del
 * marco, tapa el borde del texto. Busca los marcos que rodean al texto y compara sus lados con los de cada renglón.
 */
internal fun TextLayoutResult.tapadoPorMarco(nodo: SemanticsNode): String? {
    if (lineCount == 0) return null
    val x = nodo.layoutInfo.coordinates.positionInRoot().x
    val izquierda = x + (0 until lineCount).minOf { getLineLeft(it) }
    val derecha = x + (0 until lineCount).maxOf { getLineRight(it) }
    generateSequence<LayoutInfo>(nodo.layoutInfo) { it.parentInfo }.flatMap { it.getModifierInfo() }.forEach { info ->
        val marco = info.modifier as? InspectableValue ?: return@forEach
        if (marco.nameFallback != "border") return@forEach
        val grosor = marco.inspectableElements.firstOrNull { it.name == "width" }?.value as? Dp ?: return@forEach
        val px = with(nodo.layoutInfo.density) { grosor.toPx() }
        val inicio = info.coordinates.positionInRoot().x
        if (izquierda < inicio + px - 1f || derecha > inicio + info.coordinates.size.width - px + 1f)
            return "tapado por un marco: «${layoutInput.text.text}»"
    }
    return null
}

/**
 * Dónde se corta el texto, o null si se lee entero. Mide contra el lugar que le dieron: `hasVisualOverflow`
 * no sirve acá, da positivo en casi todos los textos de un renglón.
 */
internal fun TextLayoutResult.corte(): String? {
    val t = layoutInput.text.text
    val lugar = layoutInput.constraints
    if (lineCount == 0) return null
    for (i in 0 until lineCount) {
        val fin = getLineEnd(i)
        if (fin in 1 until t.length && t[fin - 1].isLetter() && t[fin].isLetter())
            return "palabra partida: «${t.take(fin)}|${t.drop(fin)}»"
        if (lugar.hasBoundedWidth && getLineRight(i) - getLineLeft(i) > lugar.maxWidth + 1f) return "más ancho que su lugar: «$t»"
    }
    if (isLineEllipsized(lineCount - 1)) return "termina en …: «$t»"
    if (getLineEnd(lineCount - 1) < t.trimEnd().length) return "faltan renglones: «$t»"
    if (lugar.hasBoundedHeight && multiParagraph.height > lugar.maxHeight + 1f) return "más alto que su lugar: «$t»"
    return null
}
