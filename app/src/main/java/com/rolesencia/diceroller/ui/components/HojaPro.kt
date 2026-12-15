package com.rolesencia.diceroller.ui.components

import com.rolesencia.diceroller.ui.skins.nombreVisible
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.tirada.torre.ModelosTorre
import com.rolesencia.pro.ui.BeneficioPro
import com.rolesencia.pro.ui.OfertaPro
import com.rolesencia.pro.ui.TextosProbador

/*
 * Adaptador de Dado Dice para el kit Pro (`com.rolesencia.pro`): qué se puede tocar con candado y
 * los textos de la venta y del probador. El comportamiento (probador, hoja, candado, una prueba por
 * día) vive en el kit, que no conoce skins ni torres.
 */

/** Lo que el usuario tocó con candado: el probador lo muestra en la mesa y la hoja de venta lo nombra. */
sealed interface ObjetivoPro {
    data class Skin(val skin: SkinDado) : ObjetivoPro
    data class Torre(val id: String) : ObjetivoPro
}

/** El texto con el nombre completo de una torre ("Castillo de piedra" / "Stone castle"). */
@StringRes
fun resTorre(id: String): Int = when (id) {
    "madera" -> R.string.torre_madera
    "castillo" -> R.string.torre_castillo
    else -> R.string.torre_cuero
}

/** Nombre para una frase: "Desbloqueá {la torre Castillo de piedra} y todo lo Pro." */
fun ObjetivoPro.nombre(contexto: Context): String = when (this) {
    is ObjetivoPro.Skin -> skin.nombreVisible(contexto)
    is ObjetivoPro.Torre -> contexto.getString(R.string.pro_la_torre_x, contexto.getString(resTorre(id)))
}

/** Nombre solo, para el título del probador y el aviso: "Castillo de piedra". */
fun ObjetivoPro.titulo(contexto: Context): String = when (this) {
    is ObjetivoPro.Skin -> skin.nombreVisible(contexto)
    is ObjetivoPro.Torre -> contexto.getString(resTorre(id))
}

/** "Tirar con ella" sirve para una skin y para una torre ("la" torre). */
@Composable
fun textosProbadorDadoDice() = TextosProbador(
    subtitulo = stringResource(R.string.pro_probador_subtitulo),
    probar = stringResource(R.string.pro_probar),
    agotado = stringResource(R.string.pro_agotado),
    ayudaAgotado = stringResource(R.string.pro_ayuda_agotado),
    verPro = stringResource(R.string.ui_ver_pro),
    volver = stringResource(R.string.pro_volver)
)

/**
 * Hoja de venta de Dado Dice. **Textos: opción A elegida por Lucas el 29/11**, revisados contra el
 * código el 09/12 (3 beneficios, "5 tipografías más" = 7 − 2 gratis de [ReglasPro], pago único).
 * Origen: Grimorio, OUTPUTS/2026-11-29-dado-dice-texto-venta-pro.md.
 */
@Composable
fun ofertaDadoDice(objetivo: ObjetivoPro, porcentajeDescuento: Int? = null) = OfertaPro(
    etiqueta = stringResource(R.string.pro_etiqueta),
    titulo = stringResource(R.string.pro_titulo),
    // Opción A elegida por Lucas (29/11): 3 beneficios de 6 palabras o menos con ícono (Gate Visual punto 8);
    // las tipografías van en la bajada.
    bajada = stringResource(R.string.pro_bajada, objetivo.nombre(LocalContext.current)),
    beneficios = listOf(
        BeneficioPro(stringResource(R.string.pro_beneficio_gemas), IconosDadoDice.gema),
        BeneficioPro(stringResource(R.string.pro_beneficio_imagenes), IconosDadoDice.imagen),
        BeneficioPro(stringResource(R.string.pro_beneficio_torres), IconosDadoDice.torre)
    ),
    tranquilidad = stringResource(R.string.pro_tranquilidad),
    // Sin prometer contenido futuro: lo que se ve es lo que se compra (Poda Radical).
    porQue = stringResource(R.string.pro_por_que),
    // El porcentaje lo da la oferta configurada en Play Console (−40 % de lanzamiento, decidido el 26/11).
    etiquetaDescuento = porcentajeDescuento?.let { stringResource(R.string.pro_descuento, it) },
    comprar = stringResource(R.string.pro_comprar),
    ahoraNo = stringResource(R.string.pro_ahora_no),
    restaurar = stringResource(R.string.pro_restaurar),
    cargandoPrecio = stringResource(R.string.pro_cargando_precio),
    masAbajo = stringResource(R.string.pro_mas_abajo),
    pagoPendiente = stringResource(R.string.pro_pago_pendiente),
    ayudaPendiente = stringResource(R.string.pro_ayuda_pendiente),
    sinProducto = stringResource(R.string.pro_sin_producto),
    sinProductoDetalle = stringResource(R.string.pro_sin_producto_detalle),
    reintentar = stringResource(R.string.pro_reintentar)
)

/** Íconos de los beneficios Pro, dibujados en código (como el candado del kit): gema, imagen y torre. */
object IconosDadoDice {
    private fun icono(nombre: String, trazo: String): ImageVector =
        ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f)
            .addPath(pathData = addPathNodes(trazo), fill = SolidColor(Color.White))
            .build()

    /** Gema facetada: la silueta de un diamante. */
    val gema: ImageVector by lazy { icono("Gema", "M6,3H18L22,9L12,21L2,9ZM8.2,9L12,17.6L15.8,9Z") }

    /**
     * Silueta de un d6 en perspectiva: tres caras lisas separadas por una ranura
     * (Lucas, 15/12: reemplaza al marco con montañas; sin puntos).
     */
    val imagen: ImageVector by lazy {
        icono(
            "Dado d6",
            "M12,2.8L19.6,7.2L12,11.6L4.4,7.2ZM3.4,8.6L11.2,13.1V22L3.4,17.5ZM12.8,13.1L20.6,8.6V17.5L12.8,22Z"
        )
    }

    /** Torre almenada: la misma silueta que el ícono de "Dónde se lanza". */
    val torre: ImageVector by lazy {
        icono("Torre", "M4,22V8l2,-1V3h2v2h2V3h4v2h2V3h2v4l2,1v14h-6v-5c0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2v5H4z")
    }
}
