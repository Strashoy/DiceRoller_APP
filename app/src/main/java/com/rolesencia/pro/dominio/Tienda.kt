package com.rolesencia.pro.dominio

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/*
 * Kit Pro: las decisiones de la compra única, en Kotlin puro (sin Play Billing adentro, para poder
 * probarlas). El gestor de Android (`facturacion.GestorCompraPro`) traduce lo que devuelve Google a
 * estos tipos y obedece lo que se decide acá.
 */

/** Lo que la pantalla necesita saber de la tienda. */
data class EstadoTienda(
    /** Precio de la tienda, ya formateado en la moneda del usuario. null = todavía no llegó. */
    val precio: String? = null,
    /** Precio normal tachado; solo si la tienda devuelve una oferta con descuento. */
    val precioSinDescuento: String? = null,
    val porcentajeDescuento: Int? = null,
    /** La tienda respondió pero el producto no existe o no está disponible para esta cuenta. */
    val sinProducto: Boolean = false,
    /**
     * Lo que dice Google: true = comprado, false = confirmado que no, null = todavía no se sabe (sin
     * conexión, o Play no respondió). Con null, la app sigue con su copia local.
     */
    val comprado: Boolean? = null,
    /** Hay un pago pendiente (efectivo, transferencia): no se da el Pro hasta que Google lo confirme. */
    val pendiente: Boolean = false
)

/** Avisos de una sola vez, para mostrar y olvidar. */
enum class AvisoTienda { COMPRA_LISTA, PAGO_PENDIENTE, ERROR, RESTAURADA, NADA_PARA_RESTAURAR }

/** Una compra, tal como la devuelve la tienda, reducida a lo que importa. */
data class CompraVista(val productos: List<String>, val estado: EstadoCompraVista, val reconocida: Boolean, val token: String)

enum class EstadoCompraVista { COMPRADA, PENDIENTE, OTRA }

/** Qué significan las compras de la cuenta para un producto. */
data class LecturaCompras(
    val comprado: Boolean,
    val pendiente: Boolean,
    /** Compras pagadas sin reconocer: hay que reconocerlas, o Google las reembolsa a los 3 días. */
    val porReconocer: List<String>
)

/** Una oferta de compra única, reducida a lo que importa. */
data class OfertaVista(
    val precioMicros: Long,
    val precioFormateado: String,
    /** Precio completo cuando la oferta tiene descuento (Billing 8); null si no hay descuento. */
    val precioCompletoMicros: Long?,
    val moneda: String,
    val porcentajeDescuento: Int?,
    val token: String
)

object ReglasTienda {

    /**
     * Comprado si hay una compra pagada del producto; pendiente si solo hay una en proceso (eso
     * **no** da el Pro: la regla de Play es no entregar nada con el pago pendiente).
     */
    fun leer(compras: List<CompraVista>, productoId: String): LecturaCompras {
        val delProducto = compras.filter { productoId in it.productos }
        val pagadas = delProducto.filter { it.estado == EstadoCompraVista.COMPRADA }
        return LecturaCompras(
            comprado = pagadas.isNotEmpty(),
            pendiente = pagadas.isEmpty() && delProducto.any { it.estado == EstadoCompraVista.PENDIENTE },
            porReconocer = pagadas.filterNot { it.reconocida }.map { it.token }
        )
    }

    /** Si hay varias ofertas (precio normal y lanzamiento), se muestra la más barata. */
    fun elegirOferta(ofertas: List<OfertaVista>): OfertaVista? = ofertas.minByOrNull { it.precioMicros }

    /** El precio completo para tachar, solo si de verdad es mayor que el de la oferta. */
    fun precioSinDescuento(oferta: OfertaVista, locale: Locale = Locale.getDefault()): String? {
        val completo = oferta.precioCompletoMicros ?: return null
        if (completo <= oferta.precioMicros) return null
        return conMoneda(formatear(completo, oferta.moneda, locale), oferta.moneda)
    }

    /**
     * Si el precio sólo dice "$" (pesos argentinos, mexicanos, dólares…) se antepone el código de la
     * moneda: "MXN $89.00". Una tester de México no supo de qué moneda era "$89" (02/12). Si ya trae
     * letras ("US$ 3,99", "R$ 19,90", "€ 3,99" no: el euro no es ambiguo) se deja como viene.
     */
    fun conMoneda(precio: String, moneda: String): String =
        if ('$' in precio && precio.none { it.isLetter() }) "$moneda $precio" else precio

    fun formatear(micros: Long, moneda: String, locale: Locale): String {
        val formato = NumberFormat.getCurrencyInstance(locale)
        runCatching { formato.currency = Currency.getInstance(moneda) }
        return formato.format(micros / 1_000_000.0)
    }

    /** El estado que ve la pantalla, a partir de la oferta elegida y de lo que se leyó de las compras. */
    fun estado(oferta: OfertaVista?, lectura: LecturaCompras?, consultado: Boolean, locale: Locale = Locale.getDefault()) = EstadoTienda(
        precio = oferta?.let { conMoneda(it.precioFormateado, it.moneda) },
        precioSinDescuento = oferta?.let { precioSinDescuento(it, locale) },
        porcentajeDescuento = oferta?.porcentajeDescuento?.takeIf { oferta.precioCompletoMicros != null },
        sinProducto = consultado && oferta == null,
        comprado = lectura?.comprado,
        pendiente = lectura?.pendiente ?: false
    )
}
