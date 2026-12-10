package com.rolesencia.diceroller.domain.apariencia

import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin.CLASICOS
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin.GEMAS
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin.METALES
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin.TEMATICOS
import com.rolesencia.diceroller.domain.apariencia.ColorArgb.BLANCO
import com.rolesencia.diceroller.domain.apariencia.ColorArgb.NEGRO
import com.rolesencia.diceroller.domain.dados.TipoDado

/**
 * Referencia de skins de color. Cada una indica el color del cuerpo y una tinta (números o
 * símbolos) que contraste: casi siempre negro o blanco. El test `CatalogoSkinsTest` exige un
 * contraste WCAG de 4,5 o más en todas, así que ninguna skin del catálogo es ilegible.
 *
 * Tipos de skin futuros (degradados, materiales, texturas, imágenes): ver SKINS.md.
 */
object CatalogoSkins {

    /**
     * Ambiente donde se lanza (ver [PaletasAmbiente]): la pantalla lo fija según la torre o la
     * superficie de la bandeja elegida, y la skin "Por tipo" toma sus colores de ahí.
     */
    @Volatile
    var ambienteActivo: String = PaletasAmbiente.BANDEJA_LONA

    /**
     * Colores de la skin "Por tipo": cada tipo de dado con un color bien distinto, que además
     * contrasta con el ambiente donde se lanza.
     */
    fun colorPorTipo(tipo: TipoDado): Long = PaletasAmbiente.porTipo(ambienteActivo, tipo)

    val POR_TIPO = SkinDado("por_tipo", "Un color por tipo", CategoriaSkin.POR_TIPO, cuerpo = null, tinta = BLANCO)

    /** Orden de los colores en [setsPorTipo]. */
    private val ORDEN_SET = listOf(
        TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.D12, TipoDado.D20,
        TipoDado.D100_DECENAS, TipoDado.FATE
    )

    private fun set(id: String, nombre: String, tinta: Long, vararg colores: Long) = SkinDado(
        id, nombre, CategoriaSkin.POR_TIPO, cuerpo = null, tinta = tinta,
        porTipo = ORDEN_SET.zip(colores.toList()).toMap()
    )

    /**
     * F3 (03/12): sets de un color por tipo que no cambian con el ambiente. Pedido textual de una
     * tester: los colores actuales le parecen *"chillones"* y propone paletas *"unicornio pastel,
     * oscura, joyas (rubí, zafiro, esmeralda…), elementos (aire, fuego, agua, piedra), degradado de
     * grises"*. Colores en orden d4, d6, d8, d10, d12, d20, d%, dF. Si en algún tipo la tinta no
     * contrasta, el dibujo usa negro o blanco ([SkinDado.tintaEfectiva]).
     * Pastel y Grises son gratis; Oscura, Joyas y Elementos, Pro ([com.rolesencia.diceroller.domain.pro.ReglasPro]).
     */
    val setsPorTipo: List<SkinDado> = listOf(
        set("set_pastel", "Pastel", NEGRO, 0xFFF4A6C6L, 0xFFC3A6F0L, 0xFF9FD3F2L, 0xFFA8E6C8L, 0xFFF7E39AL, 0xFFF8BE9AL, 0xFFD9B8F5L, 0xFF9EE6E0L),
        set("set_oscura", "Oscura", BLANCO, 0xFF6B1E2EL, 0xFF1F2E55L, 0xFF1F4A33L, 0xFF4A2457L, 0xFF2A2A2EL, 0xFF5A3E22L, 0xFF173F47L, 0xFF3A4048L),
        set("set_joyas", "Joyas", BLANCO, 0xFFB0102EL, 0xFF1F4FBFL, 0xFF0F8A55L, 0xFF7A3FB5L, 0xFFE0A21AL, 0xFF2DB3B0L, 0xFF6E1424L, 0xFFE8C33AL),
        set("set_elementos", "Elementos", BLANCO, 0xFFD8431BL, 0xFF7A5A34L, 0xFFCFE6F2L, 0xFF2E8B3AL, 0xFF7B4FC9L, 0xFF1E7FCBL, 0xFFF2C230L, 0xFF3A3A46L),
        set("set_grises", "Grises", NEGRO, 0xFFF2F2F2L, 0xFFD0D0D0L, 0xFFA8A8A8L, 0xFF808080L, 0xFF5A5A5AL, 0xFF333333L, 0xFFBCBCBCL, 0xFF6E6E6EL)
    )

    private fun s(id: String, nombre: String, categoria: CategoriaSkin, cuerpo: Long, tinta: Long, borde: Long? = null) =
        SkinDado(id, nombre, categoria, cuerpo, tinta, borde)

    /** Los colores más comunes de dados, con tinta negra o blanca según cuál se lea mejor. */
    val clasicos: List<SkinDado> = listOf(
        s("marfil", "Marfil", CLASICOS, 0xFFF3EEDFL, NEGRO),
        s("blanco", "Blanco", CLASICOS, 0xFFFAFAFAL, NEGRO),
        s("negro", "Negro", CLASICOS, 0xFF1C1C1CL, BLANCO),
        s("gris", "Gris", CLASICOS, 0xFF616161L, BLANCO),
        s("rojo", "Rojo", CLASICOS, 0xFFC62828L, BLANCO),
        s("naranja", "Naranja", CLASICOS, 0xFFF57C00L, NEGRO),
        s("amarillo", "Amarillo", CLASICOS, 0xFFF9D71CL, NEGRO),
        s("lima", "Verde lima", CLASICOS, 0xFF9CCC65L, NEGRO),
        s("verde", "Verde", CLASICOS, 0xFF2E7D32L, BLANCO),
        s("turquesa", "Turquesa", CLASICOS, 0xFF26A69AL, NEGRO),
        s("celeste", "Celeste", CLASICOS, 0xFF4FC3F7L, NEGRO),
        s("marino", "Azul marino", CLASICOS, 0xFF1A237EL, BLANCO),
        s("violeta", "Violeta", CLASICOS, 0xFF6A1B9AL, BLANCO),
        s("lavanda", "Lavanda", CLASICOS, 0xFFB39DDBL, NEGRO),
        s("rosa", "Rosa", CLASICOS, 0xFFF48FB1L, NEGRO),
        s("fucsia", "Fucsia", CLASICOS, 0xFFC2185BL, BLANCO),
        s("marron", "Marrón", CLASICOS, 0xFF5D4037L, BLANCO),
        s("beige", "Beige", CLASICOS, 0xFFD7C4A3L, NEGRO)
    )

    val gemas: List<SkinDado> = listOf(
        s("rubi", "Rubí", GEMAS, 0xFF9B111EL, BLANCO, 0xFF4A0008L),
        s("esmeralda", "Esmeralda", GEMAS, 0xFF046307L, BLANCO, 0xFF012A03L),
        s("zafiro", "Zafiro", GEMAS, 0xFF0F52BAL, BLANCO, 0xFF06275AL),
        s("amatista", "Amatista", GEMAS, 0xFF7E57C2L, BLANCO, 0xFF3E2370L),
        s("topacio", "Topacio", GEMAS, 0xFFFFC87CL, NEGRO, 0xFFB07A2AL),
        s("jade", "Jade", GEMAS, 0xFF00A86BL, NEGRO, 0xFF00573AL),
        s("aguamarina", "Aguamarina", GEMAS, 0xFF7FFFD4L, NEGRO, 0xFF2E9C7FL)
    )

    val metales: List<SkinDado> = listOf(
        s("oro", "Oro", METALES, 0xFFD4AF37L, NEGRO, 0xFF8C6D1FL),
        s("plata", "Plata", METALES, 0xFFC0C0C0L, NEGRO, 0xFF7A7A7AL),
        s("cobre", "Cobre", METALES, 0xFFB87333L, NEGRO, 0xFF6E4019L),
        s("oro_rosa", "Oro rosa", METALES, 0xFFB76E79L, NEGRO, 0xFF6E3A42L),
        s("hierro", "Hierro", METALES, 0xFF434B4DL, BLANCO, 0xFF1F2324L)
    )

    /** Combinaciones con tinta de color: siguen cumpliendo el contraste mínimo. */
    val tematicos: List<SkinDado> = listOf(
        s("rolesencia", "Leyenda", TEMATICOS, 0xFF0D1B2AL, 0xFFFFD700L, 0xFFFFA000L),
        s("hielo", "Hielo", TEMATICOS, 0xFFE3F2FDL, 0xFF0D47A1L, 0xFF90CAF9L),
        s("fuego", "Fuego", TEMATICOS, 0xFFFF6F00L, 0xFF2B0A00L, 0xFFB71C1CL),
        s("elfico", "Bosque élfico", TEMATICOS, 0xFF1B5E20L, 0xFFE6C35CL, 0xFF0B2E0FL),
        s("neon", "Neón", TEMATICOS, 0xFF101018L, 0xFF00E5FFL, 0xFFFF00E5L),
        s("hueso", "Hueso y sangre", TEMATICOS, 0xFFE3DAC9L, 0xFF8B0000L, 0xFF9E9076L),
        s("pergamino", "Pergamino", TEMATICOS, 0xFFF2E8D5L, 0xFF3E2723L, 0xFFA1887FL),
        s("abismo", "Abismo", TEMATICOS, 0xFF0A1A2FL, 0xFF7FDBFFL, 0xFF14365CL),
        s("toxico", "Tóxico", TEMATICOS, 0xFF1B1B1BL, 0xFF76FF03L, 0xFF33691EL),
        s("real", "Realeza", TEMATICOS, 0xFF4A148CL, 0xFFFFD54FL, 0xFF240A45L)
    )

    private fun e(id: String, nombre: String, estilo: EstiloSkin, cuerpo: Long, tinta: Long, color2: Long? = null,
                  borde: Long? = null, tipografia: Tipografia = Tipografia.CLASICA, categoria: CategoriaSkin = CategoriaSkin.ESPECIALES,
                  contorno: Long? = null) =
        SkinDado(id, nombre, categoria, cuerpo, tinta, borde, estilo, color2, tipografia, contorno = contorno)

    /** Un ejemplo (o más) de cada estilo de la hoja de ruta: punto de partida para el creador. */
    val especiales: List<SkinDado> = listOf(
        e("ajedrez", "Ajedrez", EstiloSkin.BICOLOR, 0xFFF3EEDFL, NEGRO, color2 = 0xFF1C1C1CL),
        e("arlequin", "Arlequín", EstiloSkin.BICOLOR, 0xFFC62828L, BLANCO, color2 = 0xFF1A237EL),
        e("atardecer", "Atardecer", EstiloSkin.DEGRADADO, 0xFFB8400AL, BLANCO, color2 = 0xFF6A1B9AL),   // 10/12: variante B, oscura
        e("oceano", "Océano", EstiloSkin.DEGRADADO, 0xFF00707AL, BLANCO, color2 = 0xFF0D2A5CL),   // 10/12: variante B, oscura
        e("rubi_cristal", "Rubí translúcido", EstiloSkin.GEMA, 0xFFD50032L, BLANCO),
        e("zafiro_cristal", "Zafiro translúcido", EstiloSkin.GEMA, 0xFF1E63E9L, BLANCO),
        e("cristal", "Cristal de hielo", EstiloSkin.GEMA, 0xFFB3E5FCL, 0xFF0D2A5CL),
        e("oro_pulido", "Oro pulido", EstiloSkin.METALICO, 0xFFC9A227L, NEGRO, borde = 0xFF6E5410L),
        e("plata_pulida", "Plata pulida", EstiloSkin.METALICO, 0xFFA7ADB2L, NEGRO, borde = 0xFF5E6266L),
        e("cobre_pulido", "Cobre pulido", EstiloSkin.METALICO, 0xFFC27445L, NEGRO, borde = 0xFF5A2E14L),
        e("marmol_blanco", "Mármol blanco", EstiloSkin.MARMOL, 0xFFEDEBE6L, NEGRO, color2 = 0xFF8D8A85L),
        e("marmol_negro", "Mármol negro", EstiloSkin.MARMOL, 0xFF1E1E22L, 0xFFE6C35CL, color2 = 0xFFC9A227L),
        e("galaxia", "Galaxia", EstiloSkin.PURPURINA, 0xFF141A3CL, BLANCO, color2 = 0xFFFFFFFFL),
        e("purpurina_rosa", "Purpurina rosa", EstiloSkin.PURPURINA, 0xFFD81B60L, BLANCO, color2 = 0xFFFFE0F0L),
        e("fantasma", "Fantasma", EstiloSkin.BRILLO_NOCTURNO, 0xFF0B1A12L, 0xFFB9F6CAL, color2 = 0xFF69F0AEL),
        e("brasa", "Brasa", EstiloSkin.BRILLO_NOCTURNO, 0xFF1A0A06L, 0xFFFFCC80L, color2 = 0xFFFF6D00L),
        e("romano", "Senado romano", EstiloSkin.SOLIDO, 0xFFEDE3CEL, 0xFF5D1A1AL, tipografia = Tipografia.ROMANA),
        e("maquina", "Máquina de escribir", EstiloSkin.SOLIDO, 0xFFF3EEDFL, 0xFF212121L, tipografia = Tipografia.TECNICA),
        e("caligrafia", "Caligrafía", EstiloSkin.SOLIDO, 0xFF2E1F12L, 0xFFF3E5C8L, tipografia = Tipografia.MANUSCRITA)
    )

    /** Skins pensadas para los dados de cada sistema (Hambre de V5, Esperanza y Miedo de Daggerheart…). */
    val porSistema: List<SkinDado> = listOf(
        e("v5_hambre", "Riesgo", EstiloSkin.GEMA, 0xFF8E0000L, BLANCO, categoria = CategoriaSkin.SISTEMA),
        e("v5_normal", "Vampiro", EstiloSkin.SOLIDO, 0xFF141012L, 0xFFFF5252L, borde = 0xFF4A0000L, categoria = CategoriaSkin.SISTEMA),
        e("dh_esperanza", "Esperanza", EstiloSkin.METALICO, 0xFFD4AF37L, NEGRO, categoria = CategoriaSkin.SISTEMA),
        e("dh_miedo", "Miedo", EstiloSkin.BRILLO_NOCTURNO, 0xFF1A0A2EL, 0xFFE1BEE7L, color2 = 0xFFB388FFL, categoria = CategoriaSkin.SISTEMA),
        e("yze_base", "Base", EstiloSkin.SOLIDO, 0xFF263238L, BLANCO, categoria = CategoriaSkin.SISTEMA),
        e("yze_estres", "Estrés", EstiloSkin.SOLIDO, 0xFFFFD600L, NEGRO, categoria = CategoriaSkin.SISTEMA),
        e("sr_matriz", "Matriz", EstiloSkin.BRILLO_NOCTURNO, 0xFF07110FL, 0xFFA7FFEBL, color2 = 0xFF00E5FFL, tipografia = Tipografia.TECNICA, categoria = CategoriaSkin.SISTEMA),
        e("coc_mythos", "Mythos", EstiloSkin.MARMOL, 0xFF1B3A2FL, 0xFFE3DAC9L, color2 = 0xFF4DB6ACL, categoria = CategoriaSkin.SISTEMA),
        e("fate_pergamino", "Pergamino antiguo", EstiloSkin.SOLIDO, 0xFFF2E8D5L, 0xFF3E2723L, tipografia = Tipografia.ANTIGUA, categoria = CategoriaSkin.SISTEMA),
        // 10/12 (Lucas): algo de oscuro, número claro y borde del marrón más oscuro del degradado.
        e("pbta_apocalipsis", "Apocalipsis", EstiloSkin.DEGRADADO, 0xFFC77800L, 0xFFFFE7B0L, color2 = 0xFF6D2E00L, categoria = CategoriaSkin.SISTEMA,
            contorno = 0xFF6D2E00L),
        e("fitd_humo", "Humo y acero", EstiloSkin.METALICO, 0xFF5E6870L, BLANCO, categoria = CategoriaSkin.SISTEMA),
        // 03/12, del Laboratorio de dados (ficha completa en el Grimorio: skins-candidatas). Hasta SkinV2
        // pierde la translucidez, las capas y la veta: queda violeta con purpurina magenta.
        e("dado_legendario", "Dado Legendario", EstiloSkin.PURPURINA, 0xFF61307AL, 0xFFFFFFFFL, color2 = 0xFFA22A8AL,
            tipografia = Tipografia.MODERNA, categoria = CategoriaSkin.SISTEMA)
    )

    /**
     * Skin sugerida para un dado de un sistema según su rol, o null si el sistema no propone una.
     * Con la opción "Skins del sistema" activada, los dados se agregan con estas skins.
     *
     * 10/12: las prioridades 1 que Lucas marcó en la página de curaduría. Pueden ser del catálogo
     * general (no solo de la categoría Sistema) y son gratis en su sistema ([ReglasPro.esDeSuSistema]).
     * Los que no tenían prioridad 1, elegidos por los dados oficiales investigados
     * (OUTPUTS/2026-12-10-dado-dice-guia-colores-rpg.md): Vampiro (negro + Hambre roja), Daggerheart
     * (Esperanza dorada + Miedo oscuro) y Shadowrun con la regla del 6 (Matriz) ya coincidían; Cthulhu
     * pasa a Bosque élfico (verde y oro, como los de Q-Workshop, y su prioridad 2) y Cypher a Topacio
     * (el ámbar de Numenera, sin repetir los rojos de Blades y Vampiro). d20 usa Océano (su prioridad 2)
     * hasta que Rubí hechizado, del laboratorio, pase al catálogo publicado.
     */
    fun sugeridaPara(sistemaId: String, especial: Boolean): SkinDado? {
        val id = when (sistemaId) {
            "v5" -> if (especial) "v5_hambre" else "v5_normal"
            "daggerheart" -> if (especial) "dh_miedo" else "dh_esperanza"
            "yze" -> if (especial) "yze_estres" else "brasa"
            "ironsworn" -> if (especial) "plata_pulida" else "purpurina_rosa"   // especial = Desafío
            "shadowrun" -> "fantasma"
            "shadowrun_edge" -> "sr_matriz"
            "coc" -> "elfico"
            "cypher" -> "topacio"
            "fate" -> "ajedrez"
            "pbta" -> "cristal"
            "fitd" -> "rojo"
            "d20" -> "oceano"
            "suma" -> "por_tipo"
            "wod" -> "marmol_blanco"
            "cofd" -> "marmol_negro"
            "exalted" -> "abismo"
            "rolesencia" -> "dado_legendario"   // todos los dados del sistema, el dL y el de Atributo
            else -> null
        }
        return id?.let { i -> predefinidas.firstOrNull { it.id == i } }
    }

    val predefinidas: List<SkinDado> = listOf(POR_TIPO) + setsPorTipo + clasicos + especiales + gemas + metales + tematicos + porSistema

    /**
     * Reducción primaria del catálogo (05/12, Lucas; análisis en el Grimorio, `2026-12-04-dado-dice-poda-de-skins.md` §4.1 y §4.3).
     * Estas skins casi repetían a otra (ΔE2000 < 10 en el cuerpo, o el mismo nombre) y dejan de verse en el selector.
     * Su id viejo sigue funcionando: la skin activa, `skin_especial` y lo guardado pasan a usar la que queda.
     * Todas eran gratis y la que queda también. Pergamino no se junta con Pergamino antiguo: ese usa la tipografía
     * Antigua, que es Pro fuera de Fate, y le pondría candado a quien hoy la usa gratis.
     */
    val alias: Map<String, String> = mapOf(
        "perla" to "marfil",
        "onix" to "negro",
        "granate" to "rubi",
        "azul" to "zafiro",
        "bosque" to "esmeralda",
        "citrino" to "amarillo",
        "bronce" to "cobre",
        "vampiro" to "v5_normal"
    )

    /** Busca entre las predefinidas (resolviendo los alias) y las del usuario; si no existe, vuelve a "Por tipo". */
    fun porId(id: String?, personalizadas: List<SkinDado> = emptyList()): SkinDado {
        val real = alias[id] ?: id
        return predefinidas.firstOrNull { it.id == real } ?: personalizadas.firstOrNull { it.id == id }
            ?: FichasV2.laboratorio.firstOrNull { it.id == id } ?: POR_TIPO
    }
}
