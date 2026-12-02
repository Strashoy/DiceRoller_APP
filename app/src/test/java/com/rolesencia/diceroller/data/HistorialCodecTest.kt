package com.rolesencia.diceroller.data

import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.discord.EnvioDiscord
import com.rolesencia.diceroller.domain.historial.EntradaHistorial
import com.rolesencia.diceroller.domain.historial.TiradaGuardada
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.TraductorDePrueba
import org.junit.Assert.assertEquals
import org.junit.Test

class HistorialCodecTest {

    private val pool = listOf(
        DadoEnMesa(0, TipoDado.D20),
        DadoEnMesa(1, TipoDado.D10, RolDado.ESPECIAL)
    )

    @Test fun el_historial_ida_y_vuelta_conserva_todo() {
        val entrada = EntradaHistorial(
            instante = 1_760_000_000_000, sistemaId = "d20",
            notacion = "1d20 + 1d10 especial + 5", valores = "18 · 3",
            nivel = NivelResultado.EXITO, titulo = Texto.de(Clave.RESULTADO_EXITO),
            detalle = Texto.Literal("18 + 5 = 23 vs CD 15"),
            pool = pool, parametros = ParametrosTirada(5, 15, Conservar.MAYOR)
        )
        val vuelta = decodificarHistorial(codificarHistorial(listOf(entrada, entrada.copy(instante = 1))))
        assertEquals(2, vuelta.size)
        assertEquals(entrada, vuelta.first())
    }

    /** Se guarda sin traducir: la misma tirada sale en español o en inglés según el idioma al mostrarla. */
    @Test fun el_historial_guarda_claves_y_no_palabras() {
        val yze = EntradaHistorial(
            1, "yze", "5d6", "6 · 6 · 1", NivelResultado.EXITO_CRITICO,
            titulo = Texto.plural(Clave.SEIS_EXITO_EFECTOS, 1),
            detalle = Texto.unido(listOf(Texto.plural(Clave.SEIS_SEISES, 2), Texto.plural(Clave.SEIS_UNOS_AL_FORZAR, 1))),
            pool = pool, parametros = ParametrosTirada()
        )
        val vuelta = decodificarHistorial(codificarHistorial(listOf(yze))).single()
        assertEquals(yze, vuelta)
        assertEquals("2 seises · 1 uno al forzar", TraductorDePrueba("values").traducir(vuelta.detalle))
        assertEquals("2 sixes · 1 one when pushing", TraductorDePrueba("values-en").traducir(vuelta.detalle))
    }

    @Test fun los_separadores_en_los_textos_no_rompen_la_linea() {
        val entrada = EntradaHistorial(
            1, "suma", "1d20 | x", "7", NivelResultado.NEUTRO,
            titulo = Texto.Literal("Total | 7 (a, b) 100%"), detalle = Texto.Literal("una\nlínea"),
            pool = pool, parametros = ParametrosTirada()
        )
        val vuelta = decodificarHistorial(codificarHistorial(listOf(entrada))).single()
        assertEquals(entrada.titulo, vuelta.titulo)
        assertEquals(entrada.detalle, vuelta.detalle)
        assertEquals("1d20 / x", vuelta.notacion)
    }

    @Test fun la_marca_de_discord_se_guarda() {
        val entrada = EntradaHistorial(
            7, "suma", "2d6", "3 · 4", NivelResultado.NEUTRO,
            titulo = Texto.Literal("7"), detalle = Texto.Literal("3 + 4"), pool = pool, parametros = ParametrosTirada()
        )
        val marcadas = listOf(
            entrada.copy(instante = 1, discord = EnvioDiscord.ENVIADA),
            entrada.copy(instante = 2, discord = EnvioDiscord.NO_ENVIADA),
            entrada.copy(instante = 3)
        )
        assertEquals(marcadas, decodificarHistorial(codificarHistorial(marcadas)))
    }

    /** Una línea del formato viejo (textos traducidos) no se lee: el historial viejo se descarta. */
    @Test fun las_lineas_del_formato_viejo_se_descartan() {
        val vieja = "7|suma|Suma libre|2d6|3 · 4|NEUTRO|7|3 + 4|d6;d6|0;;TODOS|ENVIADA"
        assertEquals(emptyList<EntradaHistorial>(), decodificarHistorial(vieja))
    }

    @Test fun las_tiradas_guardadas_ida_y_vuelta() {
        val t = TiradaGuardada("Espada larga", "d20", pool, ParametrosTirada(modificador = -1, objetivo = null))
        assertEquals(listOf(t), decodificarTiradas(codificarTiradas(listOf(t))))
    }
}
