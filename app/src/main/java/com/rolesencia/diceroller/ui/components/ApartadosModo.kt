package com.rolesencia.diceroller.ui.components

import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.tirada.ModoDecision
import com.rolesencia.diceroller.ui.mesa3d.colorCuerpo
import com.rolesencia.diceroller.ui.mesa3d.colorTinta
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.viewmodel.MetricasTirada

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DoradoLegendario)
            contenido()
        }
    }
}

@Composable
private fun Pasos(vararg pasos: String) {
    pasos.forEachIndexed { i, p -> Text("${i + 1}. $p", fontSize = 13.sp) }
}

/** Apartado del MODO 1. */
@Composable
fun ApartadoFisicaReal(metricas: MetricasTirada?) {
    Tarjeta(stringResource(R.string.ui_m1_titulo)) {
        Pasos(
            stringResource(R.string.ui_m1_p1),
            stringResource(R.string.ui_m1_p2),
            stringResource(R.string.ui_m1_p3),
            stringResource(R.string.ui_m1_p4),
            stringResource(R.string.ui_m1_p5)
        )
        TarjetaMetricas(metricas?.takeIf { it.sesion.modo == ModoDecision.FISICA_REAL })
    }
}

/** Apartado del MODO 2. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ApartadoPredeterminado(
    pool: List<DadoEnMesa>,
    elegirValores: Boolean,
    valoresElegidos: Map<Int, Int>,
    habilitado: Boolean,
    onToggleElegir: () -> Unit,
    onCiclarValor: (Int) -> Unit,
    metricas: MetricasTirada?
) {
    Tarjeta(stringResource(R.string.ui_m2_titulo)) {
        Pasos(
            stringResource(R.string.ui_m2_p1),
            stringResource(R.string.ui_m2_p2),
            stringResource(R.string.ui_m2_p3),
            stringResource(R.string.ui_m2_p4)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = elegirValores, onCheckedChange = { onToggleElegir() }, enabled = habilitado)
            Text(if (elegirValores) stringResource(R.string.ui_m2_elegidos) else stringResource(R.string.ui_m2_azar), fontSize = 13.sp)
        }
        if (elegirValores) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pool.forEach { dado ->
                    val valor = valoresElegidos[dado.id] ?: dado.tipo.maximo
                    Box(
                        Modifier
                            .size(48.dp)
                            .background(colorCuerpo(dado), RoundedCornerShape(10.dp))
                            .combinedClickable(enabled = habilitado, onClick = { onCiclarValor(dado.id) }),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$valor", color = colorTinta(dado), fontWeight = FontWeight.Bold)
                            Text(dado.tipo.etiqueta, color = colorTinta(dado).copy(alpha = 0.7f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        TarjetaMetricas(metricas?.takeIf { it.sesion.modo == ModoDecision.PREDETERMINADO })
    }
}

@Composable
private fun TarjetaMetricas(m: MetricasTirada?) {
    if (m == null) {
        Text(stringResource(R.string.ui_met_lanza), fontSize = 12.sp, color = Ivory.copy(alpha = 0.6f))
        return
    }
    val s = m.sesion
    Column(
        Modifier.fillMaxWidth().background(Ivory.copy(alpha = 0.06f), RoundedCornerShape(8.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(stringResource(R.string.ui_met_titulo), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        s.preSimulacionMs?.let { Text(stringResource(R.string.ui_met_presim, it.toInt()), fontSize = 13.sp) }
        Text(stringResource(R.string.ui_met_preparacion, m.preparacionMs?.toString() ?: "—"), fontSize = 13.sp)
        Text(stringResource(R.string.ui_met_latencia, m.latenciaPrimerMovimientoMs?.toString() ?: "—"), fontSize = 13.sp)
        Text(stringResource(R.string.ui_met_completa, m.duracionTotalMs?.toString() ?: "—", "%.2f".format(s.segundosSimulados), s.pasos.toInt()), fontSize = 13.sp)
        if (m.rondas > 1) Text(stringResource(R.string.ui_met_rondas, m.rondas), fontSize = 13.sp)
        Text(
            stringResource(
                R.string.ui_met_garantias, s.empujones,
                if (s.golpecitos > 0) stringResource(R.string.ui_met_golpecitos, s.golpecitos) else "", s.forzados
            ),
            fontSize = 13.sp
        )
        Text(
            stringResource(
                R.string.ui_met_sonido, m.sonido.eventos, m.sonido.disparos, m.sonido.tomasDistintas, m.sonido.tomasTotales
            ),
            fontSize = 13.sp
        )
        s.detalle.forEach { Text("• $it", fontSize = 12.sp, color = Ivory.copy(alpha = 0.8f)) }
    }
}
