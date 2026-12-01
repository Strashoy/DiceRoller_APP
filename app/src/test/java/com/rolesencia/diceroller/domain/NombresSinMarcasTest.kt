package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * dd-7 (27/11) y Cypher (29/11): ningún nombre visible de sistema usa una marca registrada. Los modos se
 * nombran por su mecánica. Fate y Forged in the Dark sí se nombran: tienen licencia CC BY con su
 * atribución en Ajustes → Licencias y créditos.
 */
class NombresSinMarcasTest {

    private val marcas = listOf(
        "cypher", "numenera", "d&d", "dungeons", "dragons", "5e", "vampir", "mundo de tinieblas", "world of darkness",
        "daggerheart", "cthulhu", "blades in the dark", "shadowrun", "exalted", "chronicles of darkness", "pbta",
        "apocalypse world", "ironsworn", "powered by the apocalypse"
    )

    @Test
    fun ningun_nombre_visible_usa_una_marca() {
        // Se revisa el nombre ya traducido, en los dos idiomas (los sistemas migrados no usan nombreEs).
        val traductores = listOf(TraductorDePrueba("values"), TraductorDePrueba("values-en"))
        CatalogoSistemas.todos.forEach { s ->
            traductores.flatMap { t -> listOf(t.traducir(s.nombre), t.traducir(s.nombreCorto)) }.forEach { nombre ->
                val minuscula = nombre.lowercase()
                marcas.forEach { marca -> assertTrue("\"$nombre\" (${s.id}) usa la marca \"$marca\"", marca !in minuscula) }
            }
        }
    }
}
