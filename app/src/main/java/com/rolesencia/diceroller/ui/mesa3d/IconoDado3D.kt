package com.rolesencia.diceroller.ui.mesa3d

import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.ui.theme.LocalAmbiente
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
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
    // Capa guardada (19/12): el ícono casi nunca cambia, pero sin capa la GPU lo repintaba (números en
    // perspectiva incluidos) en cada cuadro de la tirada. Ahora se pinta una vez y se copia. Se ve igual.
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val camara = camaraIcono(vertices, size)
        pintor.dibujarDado(this, camara, dado, destacado = destacado, acento = acento, esIcono = true, estatico = (giro == 0f))
    }
}

/** [valor] arriba (en el d4, el valor en el vértice superior) y un giro de 30° para que se vean los lados. */
internal fun orientacionIcono(tipo: TipoDado, valor: Int = tipo.maximo): Quat {
    val indice = tipo.valoresCaras.indexOf(valor).coerceAtLeast(0)
    return (Quat.desdeEjeAngulo(Vec3.ARRIBA, 0.52f) * LectorCara.orientacionParaCara(tipo, indice)).normalizado()
}

private fun camaraIcono(vertices: List<Vec3>, tamano: Size): Camara =
    Camara(Vec3(0f, 6f, 5f), Vec3.CERO).apply {
        ajustar(vertices, tamano.width, tamano.height, margen = tamano.minDimension * 0.06f)
    }

/** El contorno del dado tal como lo dibuja [IconoDado3D] quieto en un lienzo de [tamano], corrido a [origen]. */
internal fun siluetaIcono(tipo: TipoDado, tamano: Size, origen: Offset = Offset.Zero): Path {
    val q = orientacionIcono(tipo)
    val vertices = Poliedros.de(tipo).vertices.map { q.rotar(it) }
    val camara = camaraIcono(vertices, tamano)
    return Path().apply {
        envolvente(vertices.map { camara.proyectar(it) + origen }).forEachIndexed { k, o ->
            if (k == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
        }
        close()
    }
}
