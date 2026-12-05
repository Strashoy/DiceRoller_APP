package com.rolesencia.diceroller.ui.skins

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.BuildConfig
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.data.CargadorFichas
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.FamiliaSkin
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.SelectorCatalogo
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.ui.components.TituloHoja
import com.rolesencia.diceroller.ui.mesa3d.IconoDado3D
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.pro.ui.Candado

/**
 * Hoja del selector de skins (opción B de la poda, decidida por Lucas el 05/12):
 * hoja inferior; las familias de Efectos en grilla con el dado 3D; tocar una familia abre sus
 * variantes como chips debajo de su fila; elegir una skin cierra la hoja (una Pro abre el probador).
 * El orden de los bloques sale de [SelectorCatalogo].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HojaSkins(
    skinActual: SkinDado,
    personalizadas: List<SkinDado>,
    sistemaId: String,
    bloqueada: (SkinDado) -> Boolean,
    onElegir: (SkinDado) -> Unit,
    onCrear: () -> Unit,
    onEditar: (SkinDado) -> Unit,
    onBorrar: (SkinDado) -> Unit,
    onCerrar: () -> Unit
) {
    val elegir: (SkinDado) -> Unit = { onCerrar(); onElegir(it) }
    var familiaAbierta by remember { mutableStateOf(SelectorCatalogo.familiaDe(skinActual)?.id) }
    val otros = SelectorCatalogo.deOtrosSistemas(sistemaId)
    var otrosAbiertos by remember { mutableStateOf(otros.any { it.id == skinActual.id }) }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        LazyColumn(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            item {
                TituloHoja(stringResource(R.string.hs_titulo))
                OutlinedButton(
                    onClick = { onCerrar(); onCrear() },
                    border = BorderStroke(1.dp, DoradoLegendario),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) { Text(stringResource(R.string.ui_crear_skin), color = DoradoLegendario, fontWeight = FontWeight.Bold) }
                if (BuildConfig.DEBUG) BotonImportarFicha(onImportada = elegir)
            }

            val delSistema = SelectorCatalogo.delSistema(sistemaId)
            if (delSistema.isNotEmpty()) item {
                TituloBloque(R.string.hs_del_sistema)
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    delSistema.forEach { FichaDado3D(it, it.nombreVisible(), it.id == skinActual.id, bloqueada(it)) { elegir(it) } }
                }
            }

            if (personalizadas.isNotEmpty()) item {
                TituloBloque(R.string.cat_personalizadas)
                personalizadas.forEach { skin ->
                    Row(
                        Modifier.fillMaxWidth().clickable { elegir(skin) }.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MuestraMarcada(skin, skin.id == skinActual.id, bloqueada(skin), 32)
                        Text(skin.nombreVisible(), color = Ivory, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        Text("✎", color = Ivory, modifier = Modifier.clickable { onCerrar(); onEditar(skin) }.padding(12.dp))
                        Text("✕", color = Color(0xFFFF5252), modifier = Modifier.clickable { onBorrar(skin) }.padding(12.dp))
                    }
                }
            }

            item {
                TituloBloque(R.string.cat_por_tipo)
                FilaChips(SelectorCatalogo.porTipo, skinActual, bloqueada, elegir)
            }

            item {
                TituloBloque(R.string.hs_colores)
                GrillaColores(SelectorCatalogo.colores, skinActual, elegir)
                Spacer(Modifier.height(8.dp))
                FilaChips(SelectorCatalogo.combinaciones, skinActual, bloqueada, elegir)
            }

            item { TituloBloque(R.string.cat_especiales) }
            SelectorCatalogo.familias.chunked(4).forEach { fila ->
                item(key = fila.first().id) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        fila.forEach { f ->
                            val muestra = f.variantes.firstOrNull { it.id == skinActual.id } ?: f.variantes.first()
                            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                FichaDado3D(
                                    muestra, nombreFamilia(f),
                                    marcada = f.id == familiaAbierta,
                                    conCandado = f.variantes.all(bloqueada)
                                ) { familiaAbierta = if (familiaAbierta == f.id) null else f.id }
                            }
                        }
                        repeat(4 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                    fila.firstOrNull { it.id == familiaAbierta }?.let { f ->
                        FilaChips(f.variantes, skinActual, bloqueada, elegir)
                    }
                }
            }

            if (otros.isNotEmpty()) item {
                Text(
                    stringResource(R.string.hs_otros_sistemas) + if (otrosAbiertos) "  ▾" else "  ▸",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario,
                    modifier = Modifier.fillMaxWidth().clickable { otrosAbiertos = !otrosAbiertos }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
                if (otrosAbiertos) FilaChips(otros, skinActual, bloqueada, elegir)
            }

            if (BuildConfig.DEBUG && FichasV2.laboratorio.isNotEmpty()) item {
                TituloBloque(R.string.cat_laboratorio)
                FilaChips(FichasV2.laboratorio, skinActual, bloqueada, elegir)
            }
        }
    }
}

@Composable
private fun TituloBloque(@StringRes texto: Int) {
    Text(
        stringResource(texto).uppercase(),
        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun nombreFamilia(f: FamiliaSkin): String = stringResource(
    when (f.estilo) {
        EstiloSkin.BICOLOR -> R.string.estilo_bicolor
        EstiloSkin.DEGRADADO -> R.string.estilo_degradado
        EstiloSkin.GEMA -> R.string.estilo_gema
        EstiloSkin.METALICO -> R.string.estilo_metalico
        EstiloSkin.MARMOL -> R.string.estilo_marmol
        EstiloSkin.PURPURINA -> R.string.estilo_purpurina
        EstiloSkin.BRILLO_NOCTURNO -> R.string.estilo_brillo_nocturno
        EstiloSkin.IMAGEN -> R.string.estilo_imagen
        else -> R.string.fam_letras
    }
)

/** El d20 en 3D con la skin, el nombre debajo y un aro dorado si está marcada. */
@Composable
private fun FichaDado3D(skin: SkinDado, nombre: String, marcada: Boolean, conCandado: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(76.dp).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(60.dp).then(
                if (marcada) Modifier.border(2.dp, DoradoLegendario, RoundedCornerShape(12.dp)) else Modifier
            )
        ) {
            IconoDado3D(TipoDado.D20, RolDado.NORMAL, Modifier.size(60.dp).padding(4.dp), skin)
            if (conCandado) Candado(Modifier.align(Alignment.BottomEnd))
        }
        Text(
            nombre, fontSize = 11.sp, color = Ivory, textAlign = TextAlign.Center, maxLines = 2,
            lineHeight = 13.sp, modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** Muestra circular con aro dorado si es la elegida y candado si es Pro. */
@Composable
private fun MuestraMarcada(skin: SkinDado, marcada: Boolean, conCandado: Boolean, tamano: Int) {
    Box {
        Box(
            Modifier.size((tamano + 6).dp).then(
                if (marcada) Modifier.border(2.dp, DoradoLegendario, CircleShape) else Modifier
            ),
            contentAlignment = Alignment.Center
        ) { MuestraSkin(skin, tamano.dp) }
        if (conCandado) Candado(Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp))
    }
}

/** Fila de chips (muestra + nombre) que salta de línea. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaChips(skins: List<SkinDado>, actual: SkinDado, bloqueada: (SkinDado) -> Boolean, onElegir: (SkinDado) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        skins.forEach { skin ->
            val marcada = skin.id == actual.id
            Row(
                Modifier
                    .border(1.dp, if (marcada) DoradoLegendario else Ivory.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    .clickable { onElegir(skin) }
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MuestraMarcada(skin, false, bloqueada(skin), 28)
                Text(
                    skin.nombreVisible(), fontSize = 13.sp,
                    color = if (bloqueada(skin)) Ivory.copy(alpha = 0.6f) else Ivory,
                    fontWeight = if (marcada) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

/** La grilla de colores: 5 columnas, muestra y nombre chico. Todas gratis. */
@Composable
private fun GrillaColores(colores: List<SkinDado>, actual: SkinDado, onElegir: (SkinDado) -> Unit) {
    Column(Modifier.padding(horizontal = 8.dp)) {
        colores.chunked(5).forEach { fila ->
            Row(Modifier.fillMaxWidth()) {
                fila.forEach { skin ->
                    val nombre = skin.nombreVisible()
                    Column(
                        Modifier.weight(1f).clickable { onElegir(skin) }.padding(vertical = 4.dp)
                            .semantics { contentDescription = nombre },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MuestraMarcada(skin, skin.id == actual.id, false, 36)
                        Text(nombre, fontSize = 10.sp, color = Ivory, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 12.sp)
                    }
                }
                repeat(5 - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Solo en debug (03/12): pegar una ficha del Laboratorio de dados y verla al instante. */
@Composable
private fun BotonImportarFicha(onImportada: (SkinDado) -> Unit) {
    val contexto = LocalContext.current
    TextButton(
        onClick = {
            val portapapeles = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val texto = portapapeles.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(contexto)?.toString()
            val id = texto?.let { CargadorFichas.importar(contexto, it) }
            Toast.makeText(contexto, if (id != null) R.string.ui_ficha_importada else R.string.ui_ficha_invalida, Toast.LENGTH_SHORT).show()
            if (id != null) onImportada(CatalogoSkins.porId(id))
        },
        modifier = Modifier.padding(horizontal = 16.dp)
    ) { Text(stringResource(R.string.ui_importar_ficha), color = DoradoLegendario, fontSize = 12.sp) }
}
