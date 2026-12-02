package com.rolesencia.diceroller.domain

import com.rolesencia.pro.dominio.CompraVista
import com.rolesencia.pro.dominio.EstadoCompraVista.COMPRADA
import com.rolesencia.pro.dominio.EstadoCompraVista.OTRA
import com.rolesencia.pro.dominio.EstadoCompraVista.PENDIENTE
import com.rolesencia.pro.dominio.OfertaVista
import com.rolesencia.pro.dominio.ReglasTienda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** dd-3: qué significan las compras y qué precio se muestra (kit Pro). */
class ReglasTiendaTest {

    private val pro = "pro_unlock"

    @Test
    fun una_compra_pagada_da_el_pro_y_si_no_esta_reconocida_hay_que_reconocerla() {
        val l = ReglasTienda.leer(listOf(CompraVista(listOf(pro), COMPRADA, reconocida = false, token = "t1")), pro)
        assertTrue(l.comprado)
        assertFalse(l.pendiente)
        assertEquals(listOf("t1"), l.porReconocer)
    }

    @Test
    fun un_pago_pendiente_no_da_el_pro() {
        val l = ReglasTienda.leer(listOf(CompraVista(listOf(pro), PENDIENTE, reconocida = false, token = "t1")), pro)
        assertFalse(l.comprado)
        assertTrue(l.pendiente)
        assertEquals(emptyList<String>(), l.porReconocer)
    }

    @Test
    fun sin_compras_o_con_otro_producto_no_hay_pro() {
        assertFalse(ReglasTienda.leer(emptyList(), pro).comprado)
        val otra = ReglasTienda.leer(listOf(CompraVista(listOf("propina_cafe"), COMPRADA, true, "t2")), pro)
        assertFalse(otra.comprado)
        assertFalse(ReglasTienda.leer(listOf(CompraVista(listOf(pro), OTRA, false, "t3")), pro).comprado)
    }

    @Test
    fun ya_reconocida_no_se_vuelve_a_reconocer() {
        val l = ReglasTienda.leer(listOf(CompraVista(listOf(pro), COMPRADA, reconocida = true, token = "t1")), pro)
        assertTrue(l.comprado)
        assertEquals(emptyList<String>(), l.porReconocer)
    }

    @Test
    fun se_muestra_la_oferta_mas_barata_con_el_precio_normal_tachado() {
        val normal = OfertaVista(3_990_000, "US$ 3,99", null, "USD", null, "normal")
        val lanzamiento = OfertaVista(2_390_000, "US$ 2,39", 3_990_000, "USD", 40, "lanz")
        val elegida = ReglasTienda.elegirOferta(listOf(normal, lanzamiento))!!
        assertEquals("lanz", elegida.token)
        val estado = ReglasTienda.estado(elegida, null, consultado = true, locale = Locale.US)
        assertEquals("US$ 2,39", estado.precio)
        assertEquals("USD $3.99", estado.precioSinDescuento)   // "$" solo es ambiguo: lleva el código (02/12)
        assertEquals(40, estado.porcentajeDescuento)
        assertNull(estado.comprado)
    }

    @Test
    fun sin_descuento_no_hay_tachado_y_sin_producto_se_avisa() {
        val normal = OfertaVista(3_990_000, "US$ 3,99", null, "USD", null, "normal")
        val estado = ReglasTienda.estado(normal, null, consultado = true)
        assertNull(estado.precioSinDescuento)
        assertNull(estado.porcentajeDescuento)
        assertFalse(estado.sinProducto)
        assertTrue(ReglasTienda.estado(null, null, consultado = true).sinProducto)
        assertFalse(ReglasTienda.estado(null, null, consultado = false).sinProducto)
    }

    @Test fun el_precio_con_solo_pesos_lleva_el_codigo_de_moneda() {
        assertEquals("MXN $89.00", ReglasTienda.conMoneda("$89.00", "MXN"))
        assertEquals("ARS $ 3.990,00", ReglasTienda.conMoneda("$ 3.990,00", "ARS"))
        assertEquals("US$ 3,99", ReglasTienda.conMoneda("US$ 3,99", "USD"))
        assertEquals("€3,99", ReglasTienda.conMoneda("€3,99", "EUR"))
    }
}
