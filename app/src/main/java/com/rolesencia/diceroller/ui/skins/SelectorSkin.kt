package com.rolesencia.diceroller.ui.skins

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
            color = Color(skin.tintaEfectiva(skin.cuerpoPara(TipoDado.D6))),
            fontSize = (tamano.value * if (skin.tipografia == Tipografia.ROMANA) 0.36f else 0.5f).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily(Fuentes.de(skin.tipografia))
        )
    }
}

/** Muestra de la lista con un candado chico en la esquina cuando la skin necesita Pro. */
@Composable
private fun MuestraConCandado(skin: SkinDado, conCandado: Boolean) {
    Box {
        MuestraSkin(skin, 24.dp)
        if (conCandado) Candado(Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp))
    }
}

/**
 * Desplegable de la solapa: elige la skin de los dados (repinta también los que ya están en la mesa).
 * Arriba, el botón para crear una skin; las opciones de la mesa están en el creador, pestaña Opciones (29/11).
 */
@Composable
fun SelectorSkin(
    skinActual: SkinDado,
    personalizadas: List<SkinDado>,
    habilitado: Boolean,
    onElegir: (SkinDado) -> Unit,
    onCrear: () -> Unit,
    onEditar: (SkinDado) -> Unit,
    onBorrar: (SkinDado) -> Unit,
    /** true = sin Pro no se puede usar: lleva candado y tocarla abre la hoja Pro (lo decide la pantalla). */
    bloqueada: (SkinDado) -> Boolean = { false }
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .clickable(enabled = habilitado) { abierto = true }
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MuestraSkin(skinActual)
                Text(" ▾", color = DoradoLegendario)
            }
            Text(skinActual.nombreVisible(), fontSize = 11.sp, color = Ivory, textAlign = TextAlign.Center, maxLines = 2)
        }

        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            // Un botón que se ve botón (revisión del 29/11): antes era un ítem dorado igual a los títulos.
            OutlinedButton(
                onClick = { abierto = false; onCrear() },
                border = BorderStroke(1.dp, DoradoLegendario),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) { Text(stringResource(R.string.ui_crear_skin), color = DoradoLegendario, fontWeight = FontWeight.Bold) }
            // Las opciones de la mesa (especial, skins del sistema) viven en el creador, pestaña Opciones (29/11).
            val grupos = listOf(
                CategoriaSkin.PERSONALIZADAS to personalizadas,
                CategoriaSkin.POR_TIPO to listOf(CatalogoSkins.POR_TIPO) + CatalogoSkins.setsPorTipo,
                CategoriaSkin.CLASICOS to CatalogoSkins.clasicos,
                CategoriaSkin.ESPECIALES to CatalogoSkins.especiales,
                CategoriaSkin.GEMAS to CatalogoSkins.gemas,
                CategoriaSkin.METALES to CatalogoSkins.metales,
                CategoriaSkin.TEMATICOS to CatalogoSkins.tematicos,
                CategoriaSkin.SISTEMA to CatalogoSkins.porSistema
            ) + if (BuildConfig.DEBUG) listOf(CategoriaSkin.LABORATORIO to FichasV2.laboratorio) else emptyList()
            // Solo en debug (03/12): pegar una ficha del Laboratorio de dados y verla al instante.
            if (BuildConfig.DEBUG) {
                val contexto = LocalContext.current
                TextButton(
                    onClick = {
                        val portapapeles = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val texto = portapapeles.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(contexto)?.toString()
                        val id = texto?.let { CargadorFichas.importar(contexto, it) }
                        Toast.makeText(contexto, if (id != null) R.string.ui_ficha_importada else R.string.ui_ficha_invalida, Toast.LENGTH_SHORT).show()
                        if (id != null) { abierto = false; onElegir(CatalogoSkins.porId(id)) }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) { Text(stringResource(R.string.ui_importar_ficha), color = DoradoLegendario, fontSize = 12.sp) }
            }
            Text(
                stringResource(R.string.ui_elegi_color),
                fontSize = 11.sp, color = Ivory.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 16.dp, top = 8.dp)
            )
            grupos.filter { it.second.isNotEmpty() }.forEach { (categoria, skins) ->
                HorizontalDivider()
                Text(
                    stringResource(resCategoria(categoria)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DoradoLegendario,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp)
                )
                skins.forEach { skin ->
                    val conCandado = bloqueada(skin)
                    DropdownMenuItem(
                        leadingIcon = { MuestraConCandado(skin, conCandado) },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    skin.nombreVisible(),
                                    fontWeight = if (skin.id == skinActual.id) FontWeight.Bold else FontWeight.Normal,
                                    color = if (conCandado) Ivory.copy(alpha = 0.6f) else Color.Unspecified,
                                    modifier = Modifier.width(120.dp)
                                )
                                if (skin.esPersonalizada) {
                                    Spacer(Modifier.width(4.dp))
                                    Text("✎", modifier = Modifier.clickable { abierto = false; onEditar(skin) }.padding(8.dp))
                                    Text("✕", color = Color(0xFFFF5252), modifier = Modifier.clickable { onBorrar(skin) }.padding(8.dp))
                                }
                            }
                        },
                        trailingIcon = { if (skin.id == skinActual.id) Text("✓", color = DoradoLegendario) },
                        onClick = { abierto = false; onElegir(skin) }
                    )
                }
            }
        }
    }
}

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
