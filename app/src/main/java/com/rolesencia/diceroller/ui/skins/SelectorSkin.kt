package com.rolesencia.diceroller.ui.skins

import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.ui.mesa3d.IconoDado3D
import kotlinx.coroutines.delay
import kotlin.math.PI
import androidx.compose.ui.text.style.TextOverflow
import com.rolesencia.diceroller.ui.theme.LocalAcento
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.rolesencia.diceroller.BuildConfig
import com.rolesencia.diceroller.data.CargadorFichas
import com.rolesencia.diceroller.domain.apariencia.FichasV2

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.rolesencia.pro.ui.Candado
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.res.painterResource
import com.rolesencia.diceroller.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.ui.mesa3d.Fuentes
import com.rolesencia.diceroller.ui.mesa3d.ImagenesSkins
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory

/** Pincel que resume el estilo de una skin en un círculo (bicolor partido, degradado, gema, metal…). */
fun pincelMuestra(skin: SkinDado): Brush {
    val c1 = Color(skin.cuerpoPara(TipoDado.D6))
    val c2 = Color(skin.color2Para(TipoDado.D6))
    return when (skin.estilo) {
        EstiloSkin.BICOLOR -> Brush.horizontalGradient(0f to c1, 0.5f to c1, 0.5f to c2, 1f to c2)
        EstiloSkin.DEGRADADO -> Brush.verticalGradient(listOf(c1, c2))
        EstiloSkin.GEMA -> Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), c1, c1.copy(alpha = 0.6f)))
        EstiloSkin.METALICO -> Brush.linearGradient(listOf(c1, Color.White, c1, Color.Black.copy(alpha = 0.6f)))
        EstiloSkin.MARMOL -> Brush.linearGradient(0f to c1, 0.45f to c1, 0.5f to c2, 0.55f to c1, 1f to c1)
        EstiloSkin.PURPURINA -> Brush.radialGradient(listOf(c2, c1, c1), radius = 18f)
        EstiloSkin.BRILLO_NOCTURNO -> Brush.radialGradient(listOf(c1, c1, c2))
        else -> Brush.linearGradient(listOf(c1, c1))
    }
}

/** Muestra de una skin: círculo con su estilo y un "6" (o "VI") en la tinta y tipografía de la skin. */
@Composable
fun MuestraSkin(skin: SkinDado, tamano: Dp = 26.dp) {
    Box(
        Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(pincelMuestra(skin))
            .border(2.dp, Color(if (skin.estilo == EstiloSkin.BRILLO_NOCTURNO) skin.color2Para(TipoDado.D6) else skin.bordePara(TipoDado.D6)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (skin.estilo == EstiloSkin.IMAGEN && skin.imagenes.isNotEmpty()) {
            ImagenesSkins.bitmap(skin.imagenes.first())?.let {
                Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Text(
            if (skin.tipografia == Tipografia.ROMANA) "VI" else "6",
            color = Color(skin.tintaDelDado(TipoDado.D6)),
            fontSize = (tamano.value * if (skin.tipografia == Tipografia.ROMANA) 0.36f else 0.5f).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily(Fuentes.de(skin.tipografia))
        )
    }
}

/**
 * Botón de la solapa con la skin elegida: abre [HojaSkins] (selector nuevo, opción B, 05/12).
 * Desde el 05/12 (ideas 1 + 4 de las maquetas): un mini d20 con la skin y "Skin ›" en el acento del ambiente.
 * Cada vez que la solapa termina de abrirse, el d20 da una vuelta pasando por cuatro skins y frena en la tuya;
 * y hasta el primer toque el borde late, como el atajo de Historial.
 */
@Composable
fun SelectorSkin(
    skinActual: SkinDado,
    personalizadas: List<SkinDado>,
    habilitado: Boolean,
    /** El sistema activo: sus skins van arriba y las de los demás, plegadas al final. */
    sistemaId: String,
    onElegir: (SkinDado) -> Unit,
    onCrear: () -> Unit,
    onEditar: (SkinDado) -> Unit,
    onBorrar: (SkinDado) -> Unit,
    onDeshacerBorrar: () -> Unit,
    /** true = sin Pro no se puede usar: lleva candado y tocarla abre la hoja Pro (lo decide la pantalla). */
    bloqueada: (SkinDado) -> Boolean = { false },
    /** Con los especiales prendidos: "Skin de Miedo ›". */
    etiquetaEspecial: String? = null,
    /** La solapa terminó de abrirse: dispara la vuelta del mini d20. */
    abierta: Boolean = true,
    /** Late hasta que se lo toca por primera vez. */
    resaltar: Boolean = false,
    onAbrir: () -> Unit = {}
) {
    var abierto by remember { mutableStateOf(false) }
    val contexto = LocalContext.current
    // Con las animaciones del sistema apagadas no hay vuelta ni latido.
    val sinAnimar = remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    var vuelta by remember { mutableStateOf<Pair<SkinDado, Float>?>(null) }
    LaunchedEffect(abierta) {
        vuelta = null
        if (!abierta || sinAnimar) return@LaunchedEffect
        val otras = SECUENCIA_VUELTA.map { CatalogoSkins.porId(it) }.filter { it.id != skinActual.id }
        if (otras.isEmpty()) return@LaunchedEffect
        for (k in 0 until CUADROS_VUELTA) {
            vuelta = otras[k * otras.size / CUADROS_VUELTA] to (2f * PI.toFloat() * k / CUADROS_VUELTA)
            delay(70)
        }
        vuelta = null
    }
    val latido by rememberInfiniteTransition(label = "latidoSkin").animateFloat(
        initialValue = 1f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "latido"
    )
    val late = resaltar && habilitado && !sinAnimar
    // Mismo acento y fondo que las tarjetas del carrusel con su contador: violeta en el castillo, naranja en la madera…
    val acento = LocalAcento.current
    Column(
        Modifier
            // Ancho fijo de la solapa: un nombre largo pasa a dos líneas en vez de ensanchar el botón.
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = habilitado) { onAbrir(); abierto = true }
            .border(
                BorderStroke(if (late) 2.dp else 1.5.dp, acento.copy(alpha = if (late) latido else 0.7f)),
                RoundedCornerShape(14.dp)
            )
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val etiqueta = if (etiquetaEspecial == null) stringResource(R.string.hs_boton)
            else stringResource(R.string.hs_boton_de, etiquetaEspecial)
        val dado = vuelta?.first ?: skinActual
        val giro = vuelta?.second ?: 0f
        // Como las tarjetas de dados de la solapa: el dado arriba y el texto abajo (forma B, 05/12).
        IconoDado3D(TipoDado.D20, RolDado.NORMAL, Modifier.size(32.dp), skin = dado, giro = giro)
        // Renglón de 17 sp (Lucas, 12/12): con el del tema, "Set de / Miedo" quedaba muy separado.
        Text(etiqueta, color = acento, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(skinActual.nombreVisible(), fontSize = 11.sp, lineHeight = 13.sp, color = Ivory, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (abierto) HojaSkins(
        skinActual = skinActual,
        personalizadas = personalizadas,
        sistemaId = sistemaId,
        bloqueada = bloqueada,
        onElegir = onElegir,
        onCrear = onCrear,
        onEditar = onEditar,
        onBorrar = onBorrar,
        onDeshacerBorrar = onDeshacerBorrar,
        onCerrar = { abierto = false }
    )
}

/** Las cuatro skins de la vuelta del botón (bien distintas entre sí: color, mármol, metal, brillo). */
private val SECUENCIA_VUELTA = listOf("rojo", "marmol_negro", "oro_pulido", "fantasma")
private const val CUADROS_VUELTA = 16

/** El título de cada grupo del selector, en el idioma de la app. */
@StringRes
fun resCategoria(c: CategoriaSkin): Int = when (c) {
    CategoriaSkin.POR_TIPO -> R.string.cat_por_tipo
    CategoriaSkin.CLASICOS -> R.string.cat_clasicos
    CategoriaSkin.ESPECIALES -> R.string.cat_especiales
    CategoriaSkin.GEMAS -> R.string.cat_gemas
    CategoriaSkin.METALES -> R.string.cat_metales
    CategoriaSkin.TEMATICOS -> R.string.cat_tematicos
    CategoriaSkin.SISTEMA -> R.string.cat_sistema
    CategoriaSkin.LABORATORIO -> R.string.cat_laboratorio
    CategoriaSkin.PERSONALIZADAS -> R.string.cat_personalizadas
}
