package com.rolesencia.diceroller.ui.skins

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.BuildConfig
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.data.CargadorFichas
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.FamiliaSkin
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.SelectorCatalogo
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.ui.components.FilaDeshacer
import com.rolesencia.diceroller.ui.components.TituloHoja
import com.rolesencia.diceroller.ui.mesa3d.IconoDado3D
import com.rolesencia.diceroller.ui.components.OcultarBarrasEnHoja
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.pro.ui.Candado

/**
 * Hoja del selector de skins (opción B de la poda; decisiones de Lucas del 05/12):
 * - cada opción se ve como el dado principal del sistema en 3D ([SelectorCatalogo.dadoPrincipal]);
 *   los sets de "Un color por tipo", como un trío d6-d12-d20;
 * - Efectos: una fila por familia, con todas sus variantes a la vista;
 * - tocar un dado solo lo marca; la barra fija de abajo lo confirma con "✓ Usar" (una Pro dice
 *   "Probar" y abre el probador). Cerrar la hoja sin confirmar no cambia nada.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onDeshacerBorrar: () -> Unit,
    onCerrar: () -> Unit
) {
    val dado = SelectorCatalogo.dadoPrincipal(sistemaId)
    var marcada by remember { mutableStateOf(skinActual) }
    val otros = SelectorCatalogo.deOtrosSistemas(sistemaId)
    var otrosAbiertos by remember { mutableStateOf(otros.any { it.id == skinActual.id }) }
    val marcar: (SkinDado) -> Unit = { marcada = it }
    // El set propio recién borrado: hasta cerrar la hoja se puede deshacer (11/12). El aviso va adentro,
    // porque los de la pantalla quedan tapados por la hoja.
    var borrada by remember { mutableStateOf<SkinDado?>(null) }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        OcultarBarrasEnHoja()
        Column(Modifier.fillMaxHeight(0.92f)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                item {
                    TituloHoja(stringResource(R.string.hs_titulo))
                    OutlinedButton(
                        onClick = { onCerrar(); onCrear() },
                        border = BorderStroke(1.dp, LocalAcento.current),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) { Text(stringResource(R.string.ui_crear_skin), color = LocalAcento.current, fontWeight = FontWeight.Bold) }
                    if (BuildConfig.DEBUG) BotonImportarFicha(onImportada = marcar)
                }

                val delSistema = SelectorCatalogo.delSistema(sistemaId)
                if (delSistema.isNotEmpty()) {
                    item { TituloBloque(R.string.hs_del_sistema) }
                    grilla(delSistema, 4, dado, marcada, bloqueada, marcar)
                }
                if (personalizadas.isNotEmpty()) {
                    item { TituloBloque(R.string.cat_personalizadas) }
                    grilla(personalizadas, 4, dado, marcada, bloqueada, marcar)
                }

                item { TituloBloque(R.string.cat_por_tipo) }
                grilla(SelectorCatalogo.porTipo, 3, dado, marcada, bloqueada, marcar, trio = true)

                item { TituloBloque(R.string.hs_colores) }
                grilla(SelectorCatalogo.colores, 5, dado, marcada, bloqueada, marcar)
                item { TituloBloque(R.string.hs_combinaciones) }
                grilla(SelectorCatalogo.combinaciones, 5, dado, marcada, bloqueada, marcar)

                item { TituloBloque(R.string.cat_especiales) }
                SelectorCatalogo.familias.forEach { f ->
                    item(key = "fam_" + f.id) { SubtituloFamilia(nombreFamilia(f)) }
                    grilla(f.variantes, 4, dado, marcada, bloqueada, marcar, clave = f.id)
                }

                if (otros.isNotEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.hs_otros_sistemas) + if (otrosAbiertos) "  ▾" else "  ▸",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario,
                            modifier = Modifier.fillMaxWidth().clickable { otrosAbiertos = !otrosAbiertos }
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        )
                    }
                    if (otrosAbiertos) grilla(otros, 4, dado, marcada, bloqueada, marcar)
                }

                if (BuildConfig.DEBUG && FichasV2.laboratorio.isNotEmpty()) {
                    item { TituloBloque(R.string.cat_laboratorio) }
                    grilla(FichasV2.laboratorio, 4, dado, marcada, bloqueada, marcar)
                }
                item { Spacer(Modifier.size(16.dp)) }
            }

            borrada?.let { set ->
                FilaDeshacer(stringResource(R.string.ui_borraste_x, set.nombreVisible())) {
                    onDeshacerBorrar()
                    marcada = set
                    borrada = null
                }
            }
            HorizontalDivider()
            BarraConfirmar(
                skin = marcada, dado = dado, esLaActual = marcada.id == skinActual.id,
                conCandado = bloqueada(marcada),
                onUsar = { onCerrar(); onElegir(marcada) },
                onEditar = { onCerrar(); onEditar(marcada) },
                onBorrar = {
                    borrada = marcada
                    onBorrar(marcada)
                    // Si era el que estaba en uso, pasa a "Por tipo": [skinActual] todavía es el borrado.
                    marcada = if (skinActual.id == marcada.id) CatalogoSkins.POR_TIPO else skinActual
                }
            )
        }
    }
}

/** Una fila de la lista por cada fila de la grilla: así la hoja solo dibuja los dados que se ven. */
private fun LazyListScope.grilla(
    skins: List<SkinDado>, columnas: Int, dado: TipoDado, marcada: SkinDado,
    bloqueada: (SkinDado) -> Boolean, onMarcar: (SkinDado) -> Unit,
    trio: Boolean = false, clave: String? = null
) {
    skins.chunked(columnas).forEachIndexed { i, fila ->
        item(key = clave?.let { "$it#$i" } ?: fila.first().id + "#fila") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                fila.forEach { skin ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        TarjetaDado(skin, dado, skin.id == marcada.id, bloqueada(skin), trio) { onMarcar(skin) }
                    }
                }
                repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** El dado con la skin (o el trío, para los sets), el nombre debajo y un marco del color de la torre si está marcado. */
@Composable
private fun TarjetaDado(skin: SkinDado, dado: TipoDado, marcada: Boolean, conCandado: Boolean, trio: Boolean, onClick: () -> Unit) {
    val nombre = skin.nombreVisible()
    Column(
        Modifier
            .padding(2.dp)
            .then(if (marcada) Modifier.border(2.dp, LocalAcento.current, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .semantics { contentDescription = nombre },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(if (trio) 64.dp else 52.dp)) {
            if (trio) Trio(skin) else IconoDado3D(dado, RolDado.NORMAL, Modifier.size(52.dp), skin)
            if (conCandado) Candado(Modifier.align(Alignment.BottomEnd))
        }
        Text(
            nombre, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2, textAlign = TextAlign.Center,
            color = if (conCandado) Ivory.copy(alpha = 0.7f) else Ivory,
            fontWeight = if (marcada) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** Un set de "Un color por tipo": d6, d12 y d20 superpuestos, cada uno con su color. */
@Composable
private fun Trio(skin: SkinDado) {
    Box(Modifier.size(64.dp)) {
        IconoDado3D(TipoDado.D6, RolDado.NORMAL, Modifier.size(34.dp).offset(0.dp, 26.dp), skin)
        IconoDado3D(TipoDado.D12, RolDado.NORMAL, Modifier.size(36.dp).offset(28.dp, 24.dp), skin)
        IconoDado3D(TipoDado.D20, RolDado.NORMAL, Modifier.size(40.dp).offset(12.dp, 0.dp), skin)
    }
}

/** La barra fija de abajo: el dado marcado, su nombre y "✓ Usar" o "Probar". */
@Composable
private fun BarraConfirmar(
    skin: SkinDado, dado: TipoDado, esLaActual: Boolean, conCandado: Boolean,
    onUsar: () -> Unit, onEditar: () -> Unit, onBorrar: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)
            .navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp)) {
            if (skin.categoria == CategoriaSkin.POR_TIPO) Trio48(skin) else IconoDado3D(dado, RolDado.NORMAL, Modifier.size(48.dp), skin)
        }
        Text(
            skin.nombreVisible(), color = Ivory, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        if (skin.esPersonalizada) {
            Text("✎", color = Ivory, fontSize = 18.sp, modifier = Modifier.clickable(onClick = onEditar).padding(12.dp))
            Text("✕", color = Color(0xFFFF5252), fontSize = 18.sp, modifier = Modifier.clickable(onClick = onBorrar).padding(12.dp))
        }
        Button(
            onClick = onUsar,
            enabled = !esLaActual || conCandado,
            // "Probar" es la puerta a lo Pro: sigue dorado, como el candado.
            colors = ButtonDefaults.buttonColors(
                containerColor = if (conCandado) DoradoLegendario else LocalAcento.current, contentColor = Color.Black
            )
        ) {
            Text(
                stringResource(
                    when {
                        conCandado -> R.string.hs_probar
                        esLaActual -> R.string.hs_en_uso
                        else -> R.string.hs_usar
                    }
                ),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun Trio48(skin: SkinDado) {
    Box(Modifier.size(48.dp)) {
        IconoDado3D(TipoDado.D6, RolDado.NORMAL, Modifier.size(26.dp).offset(0.dp, 20.dp), skin)
        IconoDado3D(TipoDado.D12, RolDado.NORMAL, Modifier.size(28.dp).offset(20.dp, 18.dp), skin)
        IconoDado3D(TipoDado.D20, RolDado.NORMAL, Modifier.size(30.dp).offset(9.dp, 0.dp), skin)
    }
}

@Composable
private fun TituloBloque(@StringRes texto: Int) {
    Text(
        stringResource(texto).uppercase(),
        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun SubtituloFamilia(texto: String) {
    Text(texto, fontSize = 12.sp, color = Ivory.copy(alpha = 0.8f), modifier = Modifier.padding(start = 16.dp, top = 8.dp))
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

/** Solo en debug (03/12): pegar una ficha del Laboratorio de dados y marcarla. */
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

