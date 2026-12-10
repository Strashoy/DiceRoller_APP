package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.pro.EstadoPro
import com.rolesencia.diceroller.domain.pro.ReglasPro
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fija el mapa Gratis/Pro de la v1 (WIKI/productos/dado-dice.md §3). Si cambia el mapa, cambia este test. */
class ReglasProTest {

    private val gratis = EstadoPro(comprado = false)
    private val pro = EstadoPro(comprado = true)

    @Test
    fun estilos_gratis_y_pro() {
        val estilosGratis = EstiloSkin.entries.filterNot { ReglasPro.esPro(it) }.toSet()
        assertEquals(setOf(EstiloSkin.SOLIDO, EstiloSkin.BICOLOR, EstiloSkin.DEGRADADO), estilosGratis)
    }

    @Test
    fun solo_clasica_y_moderna_son_gratis() {
        assertEquals(listOf(Tipografia.CLASICA, Tipografia.MODERNA), Tipografia.entries.filterNot { ReglasPro.esPro(it) })
    }

    @Test
    fun torres_castillo_y_cuero_son_pro_madera_y_bandeja_gratis() {
        assertFalse(ReglasPro.esProTorre(null))
        assertFalse(ReglasPro.esProTorre("madera"))
        assertTrue(ReglasPro.esProTorre("castillo"))
        assertTrue(ReglasPro.esProTorre("cuero"))
        assertFalse(gratis.puedeUsarTorre("castillo"))
        assertTrue(pro.puedeUsarTorre("cuero"))
        assertEquals(null, gratis.limpiarTorre("cuero"))
        assertEquals("madera", gratis.limpiarTorre("madera"))
    }

    @Test
    fun catalogos_de_colores_solidos_son_todos_gratis() {
        val catalogos = listOf(CatalogoSkins.POR_TIPO) + CatalogoSkins.clasicos + CatalogoSkins.gemas +
            CatalogoSkins.metales + CatalogoSkins.tematicos
        val conAlgoPro = catalogos.filter { ReglasPro.usaAlgoPro(it) }.map { it.id }
        assertEquals(emptyList<String>(), conAlgoPro)
    }

    @Test
    fun skins_del_sistema_que_usan_algo_pro() {
        val conAlgoPro = CatalogoSkins.porSistema.filter { ReglasPro.usaAlgoPro(it) }.map { it.id }.toSet()
        assertEquals(
            setOf("v5_hambre", "dh_esperanza", "dh_miedo", "sr_matriz", "coc_mythos", "fate_pergamino", "fitd_humo", "dado_legendario"),
            conAlgoPro
        )
    }

    @Test
    fun cada_skin_del_sistema_pertenece_a_un_sistema_del_catalogo() {
        // Si un sistema cambia de id, su skin dejaría de ser gratis en él sin que nadie lo note.
        // 10/12: estas dejaron de ser la propuesta de su sistema (prioridades 1 de Lucas) y siguen en el catálogo.
        val retiradas = setOf("yze_base", "fitd_humo", "fate_pergamino", "pbta_apocalipsis", "coc_mythos")
        CatalogoSkins.porSistema.filter { it.id !in retiradas }.forEach { skin ->
            assertTrue(skin.id, CatalogoSistemas.todos.any { ReglasPro.esDeSuSistema(skin, it.id) })
        }
    }

    @Test
    fun skin_del_sistema_es_gratis_en_su_sistema_y_pro_fuera() {
        // 10/12: una skin del catálogo general (mármol, Pro) elegida para un sistema es gratis solo en él.
        val marmol = CatalogoSkins.porId("marmol_blanco")
        assertTrue(gratis.puedeUsar(marmol, "wod"))
        assertFalse(gratis.puedeUsar(marmol, "d20"))
        assertTrue(pro.puedeUsar(marmol, "d20"))
        // El especial también: Riesgo (gema) es del dado especial de V5.
        assertTrue(gratis.puedeUsar(CatalogoSkins.porId("v5_hambre"), "v5"))
    }

    @Test
    fun skin_propia_con_algo_pro_es_pro_en_cualquier_sistema() {
        val propia = SkinDado("mia", "Mía", CategoriaSkin.PERSONALIZADAS, cuerpo = 0xFF000000L, tinta = 0xFFFFFFFFL,
            tipografia = Tipografia.ROMANA)
        assertFalse(gratis.puedeUsar(propia, "fitd"))
        val conImagen = propia.copy(tipografia = Tipografia.CLASICA, imagenes = listOf("cara1.png"))
        assertTrue(ReglasPro.usaAlgoPro(conImagen))
        assertTrue(gratis.puedeUsar(propia.copy(tipografia = Tipografia.CLASICA, estilo = EstiloSkin.DEGRADADO), "d20"))
    }

    @Test
    fun limpiar_pool_cambia_solo_los_dados_que_no_se_pueden_usar() {
        val humo = CatalogoSkins.porId("marmol_blanco")
        val rojo = CatalogoSkins.clasicos.first()
        val pool = listOf(DadoEnMesa(0, TipoDado.D6, skin = humo), DadoEnMesa(1, TipoDado.D6, skin = rojo))

        assertEquals(pool, gratis.limpiarPool(pool, "wod", respaldo = rojo))
        assertEquals(pool, pro.limpiarPool(pool, "d20", respaldo = rojo))

        val enD20 = gratis.limpiarPool(pool, "d20", respaldo = rojo)
        assertEquals(listOf(rojo, rojo), enD20.map { it.skin })
    }

    @Test
    fun limpiar_pool_con_respaldo_pro_cae_a_un_color_por_tipo() {
        val gema = CatalogoSkins.porId("v5_hambre")
        val pool = listOf(DadoEnMesa(0, TipoDado.D10, skin = gema))
        val limpio = gratis.limpiarPool(pool, "d20", respaldo = gema)
        assertEquals(CatalogoSkins.POR_TIPO, limpio.single().skin)
    }

    @Test
    fun limpiar_skin_elegida_solo_si_no_se_puede_usar_en_el_sistema() {
        val humo = CatalogoSkins.porId("marmol_blanco")
        assertEquals(humo, gratis.limpiarSkin(humo, "wod"))
        assertEquals(CatalogoSkins.POR_TIPO, gratis.limpiarSkin(humo, "d20"))
        assertEquals(humo, pro.limpiarSkin(humo, "d20"))
    }

    @Test
    fun tematica_rolesencia_se_llama_leyenda_y_conserva_su_id() {
        assertEquals("Leyenda", CatalogoSkins.porId("rolesencia").nombre)
    }
}
