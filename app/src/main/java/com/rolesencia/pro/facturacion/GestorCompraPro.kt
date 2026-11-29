package com.rolesencia.pro.facturacion

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.rolesencia.pro.dominio.AvisoTienda
import com.rolesencia.pro.dominio.CompraVista
import com.rolesencia.pro.dominio.EstadoCompraVista
import com.rolesencia.pro.dominio.EstadoTienda
import com.rolesencia.pro.dominio.LecturaCompras
import com.rolesencia.pro.dominio.OfertaVista
import com.rolesencia.pro.dominio.ReglasTienda
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Kit Pro: compra única **no consumible** con Play Billing 8 (dd-3 de Dado Dice, 29/11/2026).
 *
 * Parte del `GestorFacturacion` de Leyenda (propinas), con lo que cambia en una compra que se queda:
 * - **Se reconoce, no se consume.** Una compra sin reconocer en 3 días Google la reembolsa sola.
 * - **Restaurar**: al conectar, al volver a la app y con el botón, se leen las compras de la cuenta.
 * - **Pago pendiente**: no se entrega nada hasta que Google lo confirme (regla de Play).
 * - **Reembolso**: si Google responde que no hay compra, [EstadoTienda.comprado] pasa a false y la
 *   app quita el Pro. Sin respuesta (sin conexión) queda en null: la app sigue con su copia local.
 *
 * No hay servidor (costos fijos $0, offline-first): la fuente de verdad es Google Play en el teléfono.
 * Las decisiones están en `dominio.ReglasTienda`, que se prueban sin Play.
 */
class GestorCompraPro(context: Context, private val productoId: String) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _estado = MutableStateFlow(EstadoTienda())
    val estado: StateFlow<EstadoTienda> = _estado.asStateFlow()

    private val _avisos = MutableSharedFlow<AvisoTienda>(extraBufferCapacity = 4)
    val avisos: SharedFlow<AvisoTienda> = _avisos.asSharedFlow()

    private var producto: ProductDetails? = null
    private var oferta: OfertaVista? = null
    private var lectura: LecturaCompras? = null
    private var consultado = false

    /** Se dispara al terminar (o cancelar) el pago de Google, y cuando un pago pendiente se confirma. */
    private val alActualizarCompras = PurchasesUpdatedListener { resultado, compras ->
        when (resultado.responseCode) {
            BillingClient.BillingResponseCode.OK -> scope.launch { procesar(compras.orEmpty(), desdeCompra = true) }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            // Ya la tenía (otro teléfono, reinstalación): se lee de nuevo y se restaura.
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refrescar(avisar = true)
            else -> {
                Log.w(TAG, "Compra no completada: ${resultado.responseCode} ${resultado.debugMessage}")
                _avisos.tryEmit(AvisoTienda.ERROR)
            }
        }
    }

    private val cliente: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(alActualizarCompras)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Conecta y trae precio y compras. Se puede llamar de nuevo sin problema. */
    fun conectar() {
        if (cliente.isReady) {
            scope.launch { consultarProducto(); leerCompras(avisar = false) }
            return
        }
        cliente.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(resultado: BillingResult) {
                if (resultado.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { consultarProducto(); leerCompras(avisar = false) }
                } else {
                    Log.w(TAG, "Sin conexión con Billing: ${resultado.responseCode} ${resultado.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() = Unit // reconexión automática (Billing 8)
        })
    }

    /** Al volver a la app: un pago pendiente pudo confirmarse o la compra pudo reembolsarse. */
    fun refrescar(avisar: Boolean = false) {
        if (!cliente.isReady) { conectar(); return }
        scope.launch { leerCompras(avisar) }
    }

    /** "¿Ya lo compraste? Restaurar". */
    fun restaurar() = refrescar(avisar = true)

    /** Abre el pago de Google con la oferta que se está mostrando. */
    fun comprar(actividad: Activity) {
        val detalles = producto
        if (!cliente.isReady || detalles == null) {
            _avisos.tryEmit(AvisoTienda.ERROR)
            conectar()
            return
        }
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(detalles)
        oferta?.token?.takeIf { it.isNotEmpty() }?.let { params.setOfferToken(it) }
        cliente.launchBillingFlow(
            actividad,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params.build())).build()
        )
    }

    fun desconectar() {
        scope.cancel()
        if (cliente.isReady) cliente.endConnection()
    }

    private suspend fun consultarProducto() {
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(productoId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
        ).build()
        val resultado = cliente.queryProductDetails(params)
        if (resultado.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "No se pudo consultar el producto: ${resultado.billingResult.debugMessage}")
            return
        }
        consultado = true
        producto = resultado.productDetailsList?.firstOrNull { it.productId == productoId }
        val ofertas = producto?.let { p ->
            (p.oneTimePurchaseOfferDetailsList ?: listOfNotNull(p.oneTimePurchaseOfferDetails)).map { o ->
                OfertaVista(
                    precioMicros = o.priceAmountMicros,
                    precioFormateado = o.formattedPrice,
                    precioCompletoMicros = o.fullPriceMicros,
                    moneda = o.priceCurrencyCode,
                    porcentajeDescuento = o.discountDisplayInfo?.percentageDiscount,
                    token = o.offerToken.orEmpty()
                )
            }
        }.orEmpty()
        oferta = ReglasTienda.elegirOferta(ofertas)
        publicar()
    }

    private suspend fun leerCompras(avisar: Boolean) {
        val resultado = cliente.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        if (resultado.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "No se pudieron leer las compras: ${resultado.billingResult.debugMessage}")
            return
        }
        procesar(resultado.purchasesList, desdeCompra = false)
        if (avisar) _avisos.tryEmit(if (lectura?.comprado == true) AvisoTienda.RESTAURADA else AvisoTienda.NADA_PARA_RESTAURAR)
    }

    private suspend fun procesar(compras: List<Purchase>, desdeCompra: Boolean) {
        val vistas = compras.map { c ->
            CompraVista(
                productos = c.products,
                estado = when (c.purchaseState) {
                    Purchase.PurchaseState.PURCHASED -> EstadoCompraVista.COMPRADA
                    Purchase.PurchaseState.PENDING -> EstadoCompraVista.PENDIENTE
                    else -> EstadoCompraVista.OTRA
                },
                reconocida = c.isAcknowledged,
                token = c.purchaseToken
            )
        }
        val nueva = ReglasTienda.leer(vistas, productoId)
        // Desde la consulta de compras se lee todo; desde el pago llega solo lo que cambió.
        lectura = if (desdeCompra) nueva.copy(comprado = nueva.comprado || lectura?.comprado == true) else nueva
        publicar()
        nueva.porReconocer.forEach { reconocer(it) }
        if (desdeCompra) when {
            nueva.comprado -> _avisos.tryEmit(AvisoTienda.COMPRA_LISTA)
            nueva.pendiente -> _avisos.tryEmit(AvisoTienda.PAGO_PENDIENTE)
        }
    }

    private suspend fun reconocer(token: String) {
        val r = cliente.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build())
        // Si falla, la próxima lectura de compras la encuentra sin reconocer y lo intenta de nuevo.
        if (r.responseCode != BillingClient.BillingResponseCode.OK) Log.w(TAG, "Sin reconocer todavía: ${r.debugMessage}")
    }

    private fun publicar() {
        _estado.value = ReglasTienda.estado(oferta, lectura, consultado)
    }

    private companion object {
        const val TAG = "GestorCompraPro"
    }
}
