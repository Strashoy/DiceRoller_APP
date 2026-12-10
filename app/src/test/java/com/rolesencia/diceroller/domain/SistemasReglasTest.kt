package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.texto.Clave
import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.domain.reglas.Conservar
import com.rolesencia.diceroller.domain.reglas.NivelResultado.EXITO
import com.rolesencia.diceroller.domain.reglas.NivelResultado.EXITO_CRITICO
import com.rolesencia.diceroller.domain.reglas.NivelResultado.EXITO_PARCIAL
import com.rolesencia.diceroller.domain.reglas.NivelResultado.FALLO
import com.rolesencia.diceroller.domain.reglas.NivelResultado.FALLO_CRITICO
import com.rolesencia.diceroller.domain.reglas.NivelResultado.NEUTRO
import com.rolesencia.diceroller.domain.reglas.ParametrosTirada
import com.rolesencia.diceroller.domain.reglas.sistemas.CypherSystem
import com.rolesencia.diceroller.domain.reglas.sistemas.D20ContraCd
import com.rolesencia.diceroller.domain.reglas.sistemas.Daggerheart
import com.rolesencia.diceroller.domain.reglas.sistemas.FateCore
import com.rolesencia.diceroller.domain.reglas.sistemas.ForgedInTheDark
import com.rolesencia.diceroller.domain.reglas.sistemas.Ironsworn
import com.rolesencia.diceroller.domain.reglas.sistemas.LlamadaDeCthulhu
import com.rolesencia.diceroller.domain.reglas.sistemas.PoweredByTheApocalypse
import com.rolesencia.diceroller.domain.reglas.sistemas.Rolesencia
import com.rolesencia.diceroller.domain.reglas.sistemas.Shadowrun
import com.rolesencia.diceroller.domain.reglas.sistemas.VampiroV5
import com.rolesencia.diceroller.domain.reglas.sistemas.YearZero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Construye resultados: `r(TipoDado.D6, 3, 5)`; los especiales con `e(...)`. */
private class Mesa {
    private var id = 0
    val lista = mutableListOf<ResultadoDado>()
    fun r(tipo: TipoDado, vararg valores: Int) = apply { valores.forEach { lista += ResultadoDado(DadoEnMesa(id++, tipo), it) } }
    fun e(tipo: TipoDado, vararg valores: Int) = apply {
        valores.forEach { lista += ResultadoDado(DadoEnMesa(id++, tipo, RolDado.ESPECIAL), it) }
    }
}

private fun mesa() = Mesa()

class SistemasReglasTest {

    @Test fun pbta_bandas() {
        fun nivel(a: Int, b: Int, mod: Int = 0) =
            PoweredByTheApocalypse.evaluar(mesa().r(TipoDado.D6, a, b).lista, ParametrosTirada(mod)).nivel
        assertEquals(FALLO, nivel(3, 3))
        assertEquals(EXITO_PARCIAL, nivel(3, 4))
        assertEquals(EXITO_PARCIAL, nivel(4, 5))
        assertEquals(EXITO, nivel(4, 6))
        assertEquals(EXITO, nivel(4, 4, mod = 2))
    }

    /** dd-7: "Sólo dieces" se quitó; un id guardado que ya no existe arranca en el sistema inicial. */
    @Test fun un_sistema_quitado_cae_en_el_inicial() {
        assertEquals(CatalogoSistemas.INICIAL, CatalogoSistemas.porId("solo_dieces"))
        assertEquals(CatalogoSistemas.INICIAL, CatalogoSistemas.porId(null))
    }

    /** Orden y sistema inicial elegidos por Lucas (27/11/2026). */
    @Test fun orden_y_sistema_inicial() {
        assertEquals(listOf("d20", "pbta", "suma"), CatalogoSistemas.todos.take(3).map { it.id })
        assertEquals("pbta", CatalogoSistemas.INICIAL.id)
    }

    @Test fun mundo_de_tinieblas_pifia_y_unos_restan() {
        val wod = CatalogoSistemas.MUNDO_DE_TINIEBLAS
        assertEquals(FALLO_CRITICO, wod.evaluar(mesa().r(TipoDado.D10, 1, 3, 5).lista, ParametrosTirada(objetivo = 1)).nivel)
        assertEquals(1, wod.evaluar(mesa().r(TipoDado.D10, 7, 8, 1).lista, ParametrosTirada(objetivo = 1)).total)
    }

    @Test fun exalted_diez_cuenta_doble() {
        assertEquals(3, CatalogoSistemas.EXALTED.evaluar(mesa().r(TipoDado.D10, 10, 7, 3).lista, ParametrosTirada()).total)
    }

    @Test fun blades_critico_y_cero_dados() {
        assertEquals(EXITO_CRITICO, ForgedInTheDark.evaluar(mesa().r(TipoDado.D6, 6, 6, 2).lista, ParametrosTirada()).nivel)
        assertEquals(EXITO_PARCIAL, ForgedInTheDark.evaluar(mesa().r(TipoDado.D6, 5, 2).lista, ParametrosTirada()).nivel)
        val ceroDados = ForgedInTheDark.evaluar(mesa().r(TipoDado.D6, 6, 6).lista, ParametrosTirada(conservar = Conservar.MENOR))
        assertEquals(EXITO, ceroDados.nivel)
        assertEquals(FALLO, ForgedInTheDark.evaluar(mesa().r(TipoDado.D6, 6, 2).lista, ParametrosTirada(conservar = Conservar.MENOR)).nivel)
    }

    /** Forged in the Dark ya devuelve claves (no texto): el test no depende del idioma ni de la redacción. */
    @Test fun forged_devuelve_claves_traducibles() {
        val critico = ForgedInTheDark.evaluar(mesa().r(TipoDado.D6, 6, 6, 2).lista, ParametrosTirada())
        assertEquals(Texto.de(Clave.RESULTADO_CRITICO), critico.titulo)
        assertEquals(Texto.de(Clave.FITD_DADO_CLAVE, 6), critico.detalle)
        assertEquals(Texto.de(Clave.FITD_EXITO_TOTAL), ForgedInTheDark.evaluar(mesa().r(TipoDado.D6, 6, 3).lista, ParametrosTirada()).titulo)
        // Y se lee bien en los dos idiomas.
        assertEquals("Dado clave: 6", TraductorDePrueba("values").traducir(critico.detalle))
        assertEquals("Key die: 6", TraductorDePrueba("values-en").traducir(critico.detalle))
    }

    /** Toda Clave tiene texto en español y en inglés (la UI además lo exige al compilar). */
    @Test fun toda_clave_tiene_texto_en_los_dos_idiomas() {
        listOf(TraductorDePrueba("values"), TraductorDePrueba("values-en")).forEach { traductor ->
            Clave.entries.forEach { traductor.traducir(Texto.DeClave(it, List(3) { 0 })) }
        }
    }

    /** Tanda 2: los pools hablan los dos idiomas, con plurales reales y detalles armados por partes. */
    @Test fun pools_se_leen_en_los_dos_idiomas() {
        val es = TraductorDePrueba("values")
        val en = TraductorDePrueba("values-en")
        val uno = CatalogoSistemas.MUNDO_DE_TINIEBLAS.evaluar(mesa().r(TipoDado.D10, 7, 3).lista, ParametrosTirada(objetivo = 2))
        assertEquals("1 éxito de 2", es.traducir(uno.detalle))
        assertEquals("1 success of 2", en.traducir(uno.detalle))
        val tres = CatalogoSistemas.EXALTED.evaluar(mesa().r(TipoDado.D10, 10, 7, 3).lista, ParametrosTirada())
        assertEquals("3 éxitos de 1", es.traducir(tres.detalle))
        assertEquals("3 successes of 1", en.traducir(tres.detalle))
        assertEquals("Botch!", en.traducir(CatalogoSistemas.MUNDO_DE_TINIEBLAS.evaluar(mesa().r(TipoDado.D10, 1, 3).lista, ParametrosTirada()).titulo))

        val glitch = Shadowrun().evaluar(mesa().r(TipoDado.D6, 1, 1, 6).lista, ParametrosTirada(objetivo = 1))
        assertEquals("Éxito con glitch", es.traducir(glitch.titulo))
        assertEquals("1 hit of 1", en.traducir(glitch.detalle))

        val yze = YearZero.evaluar(mesa().r(TipoDado.D6, 6, 6, 6, 1).e(TipoDado.D6, 1).lista, ParametrosTirada())
        assertEquals("Éxito +2 efectos", es.traducir(yze.titulo))
        assertEquals("3 seises · 1 uno al forzar · ¡PÁNICO!", es.traducir(yze.detalle))
        assertEquals("3 sixes · 1 one when pushing · PANIC!", en.traducir(yze.detalle))

        // La explicación se arma con frases sueltas y queda igual que el texto de antes.
        assertEquals(
            "Pool de d10: cada dado con 6 o más es un éxito. Cada 1 resta un éxito; sin éxitos y con algún 1 es pifia.",
            es.traducir(CatalogoSistemas.MUNDO_DE_TINIEBLAS.descripcion)
        )
        assertEquals("d10 pool, 10 counts double", en.traducir(CatalogoSistemas.EXALTED.nombre))
        assertEquals(
            "d6 pool: each 5 or 6 is a hit. If more than half are 1s: glitch. Glitch with no hits: critical glitch. Rule of Six: 6s are rerolled.",
            en.traducir(Shadowrun(reglaDelSeis = true).descripcion)
        )
    }

    /** Tanda 3: los sistemas de suma, Percentil y Dado Legendario hablan los dos idiomas. */
    @Test fun sistemas_de_suma_se_leen_en_los_dos_idiomas() {
        val es = TraductorDePrueba("values")
        val en = TraductorDePrueba("values-en")
        val nat20 = D20ContraCd.evaluar(mesa().r(TipoDado.D20, 20).lista, ParametrosTirada(objetivo = 15))
        assertEquals("¡20 natural!", es.traducir(nat20.titulo))
        assertEquals("Natural 20!", en.traducir(nat20.titulo))
        val cypher = CypherSystem.evaluar(mesa().r(TipoDado.D20, 17).lista, ParametrosTirada(objetivo = 4))
        assertEquals("Éxito · +1 de daño", es.traducir(cypher.titulo))
        assertEquals("Success · +1 damage", en.traducir(cypher.titulo))
        val fate = FateCore.evaluar(mesa().r(TipoDado.FATE, 1, 1, 0, 0).lista, ParametrosTirada(1, 1))
        assertEquals("+2 + 1 = Bueno (3) · +2 aumentos", es.traducir(fate.detalle))
        assertEquals("+2 + 1 = Good (3) · +2 shifts", en.traducir(fate.detalle))
        val iron = Ironsworn.evaluar(mesa().r(TipoDado.D6, 1).r(TipoDado.D10, 8, 8).lista, ParametrosTirada(2))
        assertEquals("Miss · match!", en.traducir(iron.titulo))
        assertEquals("3 vs 8 and 8", en.traducir(iron.detalle))
        assertEquals("Fallo · ¡coincidencia!", es.traducir(iron.titulo))
        val pct = LlamadaDeCthulhu.evaluar(mesa().r(TipoDado.D100_DECENAS, 10).r(TipoDado.D10, 10).lista, ParametrosTirada(objetivo = 50))
        assertEquals("Extreme success", en.traducir(pct.titulo))
        val leg = Rolesencia.evaluar(mesa().r(TipoDado.LEGENDARIO, 3).r(TipoDado.D6, 5).lista, ParametrosTirada(objetivo = 4))
        assertEquals("Success by ability", en.traducir(leg.titulo))
        assertEquals("Heptagram (3) · Attribute 5: success", en.traducir(leg.detalle))
        assertEquals("Heptagrama (3) · Atributo 5: éxito", es.traducir(leg.detalle))
        assertEquals("Percentile (d100)", en.traducir(LlamadaDeCthulhu.nombre))
        assertEquals("d6 + modifier (max. 10) vs 2d10. Beat both: strong hit. One: weak hit. Neither: miss. If the d10s match, something unexpected happens.", en.traducir(Ironsworn.descripcion))
    }

    @Test fun d20_ventaja_y_naturales() {
        val adv = D20ContraCd.evaluar(mesa().r(TipoDado.D20, 4, 17).lista, ParametrosTirada(2, 15, Conservar.MAYOR))
        assertEquals(19, adv.total)
        assertEquals(EXITO, adv.nivel)
        assertEquals(FALLO, D20ContraCd.evaluar(mesa().r(TipoDado.D20, 4, 17).lista, ParametrosTirada(2, 15, Conservar.MENOR)).nivel)
        assertEquals(EXITO_CRITICO, D20ContraCd.evaluar(mesa().r(TipoDado.D20, 20).lista, ParametrosTirada(objetivo = 30)).nivel)
        assertEquals(FALLO_CRITICO, D20ContraCd.evaluar(mesa().r(TipoDado.D20, 1).lista, ParametrosTirada(10, 5)).nivel)
    }

    /** El modificador va separado por espacios en la cuenta: "17 + 2", no "17 +2". */
    @Test fun modificador_con_espacios_en_el_detalle() {
        val es = TraductorDePrueba("values")
        val mas = es.traducir(D20ContraCd.evaluar(mesa().r(TipoDado.D20, 17).lista, ParametrosTirada(2, 15)).detalle)
        assertTrue(mas, mas.startsWith("17 + 2 = 19"))
        val menos = es.traducir(D20ContraCd.evaluar(mesa().r(TipoDado.D20, 17).lista, ParametrosTirada(-3, 15)).detalle)
        assertTrue(menos, menos.startsWith("17 − 3 = 14"))
    }

    /** Sin modificador no se escribe "+ 0" (feedback 02/12: "1 + 1 +0 = 2"). */
    @Test fun sin_modificador_no_aparece_mas_cero() {
        val es = TraductorDePrueba("values")
        val suma = es.traducir(CatalogoSistemas.porId("pbta").evaluar(mesa().r(TipoDado.D6, 1, 1).lista, ParametrosTirada()).detalle)
        assertEquals("1 + 1 = 2", suma)
        val d20 = es.traducir(D20ContraCd.evaluar(mesa().r(TipoDado.D20, 17).lista, ParametrosTirada(0, 15)).detalle)
        assertEquals("17 vs 15", d20)
        // Sin dificultad ni modificador no se repite el número en el detalle.
        assertEquals(Texto.VACIO, D20ContraCd.evaluar(mesa().r(TipoDado.D20, 14).lista, ParametrosTirada()).detalle)
    }

    @Test fun shadowrun_glitches() {
        val sr = Shadowrun()
        assertEquals(FALLO_CRITICO, sr.evaluar(mesa().r(TipoDado.D6, 1, 1, 1, 2).lista, ParametrosTirada(objetivo = 1)).nivel)
        assertEquals(EXITO_PARCIAL, sr.evaluar(mesa().r(TipoDado.D6, 1, 1, 6).lista, ParametrosTirada(objetivo = 1)).nivel)
        assertEquals(EXITO, sr.evaluar(mesa().r(TipoDado.D6, 5, 6, 2, 1).lista, ParametrosTirada(objetivo = 2)).nivel)
    }

    @Test fun v5_criticos_y_hambre() {
        val critico = VampiroV5.evaluar(mesa().r(TipoDado.D10, 10, 10, 3).lista, ParametrosTirada(objetivo = 3))
        assertEquals(4, critico.total)
        assertEquals(Texto.de(Clave.RESULTADO_CRITICO), critico.titulo)
        val caotico = VampiroV5.evaluar(mesa().r(TipoDado.D10, 10).e(TipoDado.D10, 10).lista, ParametrosTirada(objetivo = 2))
        assertEquals(Texto.de(Clave.RIESGO_CRITICO), caotico.titulo)
        val bestial = VampiroV5.evaluar(mesa().r(TipoDado.D10, 6, 2).e(TipoDado.D10, 1).lista, ParametrosTirada(objetivo = 3))
        assertEquals(FALLO_CRITICO, bestial.nivel)
    }

    @Test fun year_zero_panico() {
        assertEquals(EXITO, YearZero.evaluar(mesa().r(TipoDado.D6, 6, 3).lista, ParametrosTirada()).nivel)
        assertEquals(FALLO_CRITICO, YearZero.evaluar(mesa().r(TipoDado.D6, 3).e(TipoDado.D6, 1).lista, ParametrosTirada()).nivel)
    }

    @Test fun cthulhu_niveles_y_percentil() {
        assertEquals(100, LlamadaDeCthulhu.valorPercentil(0, 10))
        assertEquals(5, LlamadaDeCthulhu.valorPercentil(0, 5))
        fun nivel(dec: Int, uni: Int, hab: Int) =
            LlamadaDeCthulhu.evaluar(mesa().r(TipoDado.D100_DECENAS, dec).r(TipoDado.D10, uni).lista, ParametrosTirada(objetivo = hab))
        assertEquals(Texto.de(Clave.RESULTADO_CRITICO), nivel(0, 1, 50).titulo)
        assertEquals(Texto.de(Clave.PCT_EXTREMO), nivel(10, 10, 50).titulo)   // 10 ≤ 50/5
        assertEquals(Texto.de(Clave.PCT_DIFICIL), nivel(20, 5, 50).titulo)    // 25 ≤ 50/2
        assertEquals(Texto.de(Clave.PCT_NORMAL), nivel(40, 2, 50).titulo)
        assertEquals(FALLO_CRITICO, nivel(90, 7, 40).nivel)        // 97 con habilidad < 50
        assertEquals(FALLO, nivel(90, 7, 60).nivel)
    }

    @Test fun cthulhu_dado_de_bonificacion() {
        val v = LlamadaDeCthulhu.evaluar(
            mesa().r(TipoDado.D100_DECENAS, 70, 20).r(TipoDado.D10, 3).lista,
            ParametrosTirada(objetivo = 30, conservar = Conservar.MENOR)
        )
        assertEquals(23, v.total)
    }

    @Test fun fate_shifts() {
        assertEquals(EXITO_CRITICO, FateCore.evaluar(mesa().r(TipoDado.FATE, 1, 1, 0, 0).lista, ParametrosTirada(2, 1)).nivel)
        assertEquals(EXITO_PARCIAL, FateCore.evaluar(mesa().r(TipoDado.FATE, -1, 1, 0, 0).lista, ParametrosTirada(2, 2)).nivel)
        assertEquals("Grande", TraductorDePrueba("values").traducir(FateCore.nombreEscalera(4)))
        assertEquals("Great", TraductorDePrueba("values-en").traducir(FateCore.nombreEscalera(4)))
    }

    @Test fun cypher_objetivo_triple() {
        assertEquals(EXITO, CypherSystem.evaluar(mesa().r(TipoDado.D20, 12).lista, ParametrosTirada(objetivo = 4)).nivel)
        assertEquals(FALLO, CypherSystem.evaluar(mesa().r(TipoDado.D20, 11).lista, ParametrosTirada(objetivo = 4)).nivel)
        assertEquals(FALLO_CRITICO, CypherSystem.evaluar(mesa().r(TipoDado.D20, 1).lista, ParametrosTirada(objetivo = 0)).nivel)
    }

    @Test fun daggerheart_esperanza_miedo_y_dobles() {
        fun v(h: Int, f: Int) = Daggerheart.evaluar(mesa().r(TipoDado.D12, h).e(TipoDado.D12, f).lista, ParametrosTirada(objetivo = 12))
        assertEquals(EXITO, v(9, 5).nivel)
        assertEquals(1, v(9, 5).dadosDestacados.size)
        assertEquals(EXITO_PARCIAL, v(5, 9).nivel)
        assertEquals(EXITO_CRITICO, v(3, 3).nivel)
        assertEquals(2, v(3, 3).dadosDestacados.size)
        assertEquals(FALLO_CRITICO, v(2, 4).nivel)
    }

    /** Rol Desafío (10/12): los d10 entran como especiales y el resultado es el mismo que sin rol. */
    @Test fun ironsworn_desafio_es_especial_y_no_cambia_el_resultado() {
        val sugerida = Ironsworn.tiradaSugerida()
        assertEquals(listOf(RolDado.NORMAL), sugerida.filter { it.tipo == TipoDado.D6 }.map { it.rol })
        assertEquals(listOf(RolDado.ESPECIAL, RolDado.ESPECIAL), sugerida.filter { it.tipo == TipoDado.D10 }.map { it.rol })
        assertEquals(
            Ironsworn.evaluar(mesa().r(TipoDado.D6, 5).r(TipoDado.D10, 3, 7).lista, ParametrosTirada(1)).nivel,
            Ironsworn.evaluar(mesa().r(TipoDado.D6, 5).e(TipoDado.D10, 3, 7).lista, ParametrosTirada(1)).nivel
        )
    }

    @Test fun ironsworn_golpes() {
        fun v(d6: Int, a: Int, b: Int, mod: Int = 2) =
            Ironsworn.evaluar(mesa().r(TipoDado.D6, d6).r(TipoDado.D10, a, b).lista, ParametrosTirada(mod)).nivel
        assertEquals(EXITO, v(5, 3, 6))
        assertEquals(EXITO_PARCIAL, v(5, 3, 7))
        assertEquals(FALLO, v(1, 3, 9))
        assertEquals(FALLO_CRITICO, v(1, 8, 8))
    }

    @Test fun rolesencia_respeta_el_lanzador_original() {
        fun v(leg: Int, atr: Int, tipoAtr: TipoDado = TipoDado.D6, dif: Int = 4) =
            Rolesencia.evaluar(mesa().r(TipoDado.LEGENDARIO, leg).r(tipoAtr, atr).lista, ParametrosTirada(objetivo = dif))
        assertEquals(EXITO_CRITICO, v(11, 1).nivel)
        assertEquals(EXITO_PARCIAL, v(8, 1).nivel)
        assertEquals(Texto.de(Clave.LEG_CAPACIDAD), v(3, 1).titulo)               // d6 ≥ dificultad 4
        assertEquals(FALLO_CRITICO, v(3, 1, TipoDado.D4, dif = 6).nivel)  // d4 < 6
        assertEquals(NEUTRO, v(3, 2, dif = Rolesencia.DIFICULTAD_ENFRENTADA).nivel)
        // Compatibilidad: un d12 marcado como especial sigue funcionando como Legendario.
        val viejo = Rolesencia.evaluar(mesa().e(TipoDado.D12, 11).r(TipoDado.D6, 1).lista, ParametrosTirada(objetivo = 4))
        assertEquals(EXITO_CRITICO, viejo.nivel)
    }

    @Test fun todos_los_sistemas_evaluan_su_tirada_sugerida() {
        CatalogoSistemas.todos.forEach { sistema ->
            val resultados = sistema.tiradaSugerida().map { ResultadoDado(it, it.tipo.maximo) }
            val params = ParametrosTirada(objetivo = sistema.campoObjetivo?.porDefecto)
            val v = sistema.evaluar(resultados, params)
            assert(v.titulo != Texto.VACIO || v.nivel == NEUTRO) { "${sistema.id} devolvió veredicto vacío" }
        }
    }
}
