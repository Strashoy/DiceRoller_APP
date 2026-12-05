package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.pro.ReglasPro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reducción primaria del catálogo (05/12): las skins que se juntaron siguen funcionando por su id viejo. */
class CatalogoAliasTest {

    @Test fun cada_id_viejo_lleva_a_la_skin_que_queda() {
        CatalogoSkins.alias.forEach { (viejo, nuevo) ->
            assertEquals(viejo, nuevo, CatalogoSkins.porId(viejo).id)
        }
    }

    @Test fun los_ids_viejos_ya_no_se_muestran() {
        val visibles = CatalogoSkins.predefinidas.map { it.id }.toSet()
        CatalogoSkins.alias.keys.forEach { assertFalse(it, it in visibles) }
        CatalogoSkins.alias.values.forEach { assertTrue(it, it in visibles) }
    }

    /** Todas las que se juntaron eran gratis: la que queda tiene que seguir siéndolo, en cualquier sistema. */
    @Test fun la_skin_que_queda_es_gratis_en_cualquier_sistema() {
        CatalogoSkins.alias.values.forEach { id ->
            assertFalse(id, ReglasPro.esPro(CatalogoSkins.porId(id), sistemaId = "d20"))
        }
    }

    /** Regla 3 de la poda: un nombre, una skin (antes había dos "Vampiro"). */
    @Test fun los_nombres_del_catalogo_no_se_repiten() {
        val nombres = CatalogoSkins.predefinidas.map { it.nombre }
        assertEquals(nombres.groupBy { it }.filterValues { it.size > 1 }.keys.toString(), nombres.size, nombres.toSet().size)
    }

    @Test fun el_catalogo_baja_de_85_a_77() {
        assertEquals(77, CatalogoSkins.predefinidas.size)
    }
}
