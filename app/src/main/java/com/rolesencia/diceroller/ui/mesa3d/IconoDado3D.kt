package com.rolesencia.diceroller.ui.mesa3d

import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.ui.theme.LocalAmbiente
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.fisica.LectorCara
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Quat
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.DadoVisual

/**
 * El dado en 3D, quieto y en tres cuartos, mostrando [valor] en su cara superior (por defecto el máximo).
 * Usa la misma malla y el mismo pintor que la mesa: lo que se elige y lo que cae se ven iguales.
 */
@Composable
fun IconoDado3D(
    tipo: TipoDado,
    rol: RolDado,
    modifier: Modifier = Modifier,
    skin: SkinDado = CatalogoSkins.POR_TIPO,
    /** Giro extra sobre el eje vertical, en radianes (el botón de skin da una vuelta al abrir la solapa). */
    giro: Float = 0f,
    /** Valor que queda mirando arriba (por defecto el máximo del dado). */
    valor: Int = tipo.maximo,
    /** Si este dado decidió la tirada: resalta sus aristas con el acento del ambiente, igual que en la mesa. */
    destacado: Boolean = false
) {
    val contexto = LocalContext.current
    val ambiente = LocalAmbiente.current
    val acento = LocalAcento.current
    val pintor = remember { PintorDados(SimbolosLegendarios(contexto)) }
    val dado = remember(tipo, rol, skin, ambiente, giro, valor) {
        val base = orientacionIcono(tipo, valor)
        val q = if (giro == 0f) base else (Quat.desdeEjeAngulo(Vec3.ARRIBA, giro) * base).normalizado()
        DadoVisual(DadoEnMesa(-1, tipo, rol, skin), Vec3.CERO, q, enReposo = true)
    }
    val vertices = remember(tipo, giro, valor) { Poliedros.de(tipo).vertices.map { dado.orientacion.rotar(it) } }
    Canvas(modifier) {
        val camara = Camara(Vec3(0f, 6f, 5f), Vec3.CERO)
        camara.ajustar(vertices, size.width, size.height, margen = size.minDimension * 0.06f)
        pintor.dibujarDado(this, camara, dado, destacado = destacado, acento = acento, esIcono = true, estatico = (giro == 0f))
    }
}

/** [valor] arriba (en el d4, el valor en el vértice superior) y un giro de 30° para que se vean los lados. */
internal fun orientacionIcono(tipo: TipoDado, valor: Int = tipo.maximo): Quat {
    val indice = tipo.valoresCaras.indexOf(valor).coerceAtLeast(0)
    return (Quat.desdeEjeAngulo(Vec3.ARRIBA, 0.52f) * LectorCara.orientacionParaCara(tipo, indice)).normalizado()
}
