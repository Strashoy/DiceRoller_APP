package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.rolesencia.diceroller.fisica.Poliedro
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.DadoVisual
import kotlin.math.max
import kotlin.math.pow

/**
 * Filos pulidos y destello del metal (Lucas, 15/12: opción B, con el destello más chico que en la
 * propuesta). Los usan [PintorDados] (estilo Metálico) y [PintorV2] (fichas con metal); [fuerza] es el
 * metal de la ficha (1 en el estilo Metálico). Mismos números en el laboratorio.
 */
internal object MetalPulido {

    /** Cada arista de la cara se enciende según cuánto mira a la luz su bisel. */
    fun filos(
        scope: DrawScope, mundo: List<Vec3>, pantalla: List<Offset>, centroDado: Vec3, ojo: Vec3,
        plana: Float, base: Color, anchoBorde: Float, fuerza: Float
    ) {
        val claro = lerp(base, Color.White, 0.75f)
        for (a in mundo.indices) {
            val b = (a + 1) % mundo.size
            val e = Sombreado.filoMetal(mundo[a], mundo[b], centroDado, ojo, plana) * fuerza
            if (e < 0.05f) continue
            scope.drawLine(claro.copy(alpha = (e * 1.1f).coerceIn(0f, 1f)), pantalla[a], pantalla[b],
                strokeWidth = anchoBorde * 1.8f, cap = StrokeCap.Round)
        }
    }

    /**
     * Un destello chico en el vértice más claro de la cara que pasa por la luz: al rodar salta de cara
     * en cara. Radio entre el 5 y el 15 % del dado en pantalla.
     */
    fun destello(
        scope: DrawScope, camara: Camara, dado: DadoVisual, poli: Poliedro, mundo: List<Vec3>, pantalla: List<Offset>,
        fuerza: Float, escalaTrazo: Float
    ) {
        val q = dado.orientacion
        var mejor = 0f
        var punto: Offset? = null
        poli.caras.forEach { cara ->
            val n = q.rotar(cara.normal)
            val c = dado.posicion + q.rotar(cara.centro)
            if (((camara.ojo - c) dot n) <= 0f) return@forEach
            val plana = camara.cenital * max(0f, n.y).pow(4)
            val sp = Sombreado.destelloMetal(n, (camara.ojo - c).normalizado(), plana)
            if (sp > mejor) {
                mejor = sp
                punto = pantalla[cara.vertices.maxBy { Sombreado.reflejoVertice(n, mundo[it], dado.posicion, camara.ojo, plana) }]
            }
        }
        val centro = punto ?: return
        val alfa = (mejor * 1.6f * fuerza).coerceIn(0f, 1f)
        if (mejor < 0.08f || alfa < 0.03f) return
        val s = camara.tamanoEnPantalla(dado.posicion, poli.radio) * (0.05f + 0.1f * mejor)
        val blanco = Color.White.copy(alpha = alfa)
        scope.drawCircle(Brush.radialGradient(listOf(blanco, Color.Transparent), centro, s), s, centro)
        val l = s * 1.3f
        val ancho = max(1f, 1.4f * escalaTrazo)
        scope.drawLine(blanco, Offset(centro.x - l, centro.y), Offset(centro.x + l, centro.y), ancho, StrokeCap.Round)
        scope.drawLine(blanco, Offset(centro.x, centro.y - l), Offset(centro.x, centro.y + l), ancho, StrokeCap.Round)
    }
}
