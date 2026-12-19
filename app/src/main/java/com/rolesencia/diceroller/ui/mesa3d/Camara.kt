package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.geometry.Offset
import com.rolesencia.diceroller.fisica.Vec3
import kotlin.math.abs

/**
 * Cámara con perspectiva, mirando la bandeja desde arriba y un poco desde el jugador.
 * [ajustar] calcula escala y centro para que la bandeja entre completa en el lienzo.
 */
class Camara(val ojo: Vec3, objetivo: Vec3) {
    val adelante: Vec3 = (objetivo - ojo).normalizado()
    private val derecha: Vec3 = (adelante cross Vec3.ARRIBA).normalizado()
    private val arriba: Vec3 = derecha cross adelante

    /**
     * 0 en la vista general, 1 mirando a plomo (vista del resultado). Sirve para que en la toma
     * cenital las caras de arriba muestren el color de la skin tal cual, sin reflejos.
     */
    val cenital: Float = ((abs(adelante.y) - 0.97f) / 0.03f).coerceIn(0f, 1f)

    var escala = 1f
        private set
    private var cx = 0f
    private var cy = 0f

    fun profundidad(p: Vec3): Float = (p - ojo) dot adelante

    private fun cruda(p: Vec3): Offset {
        val d = p - ojo
        val z = (d dot adelante).coerceAtLeast(0.1f)
        return Offset((d dot derecha) / z, -(d dot arriba) / z)
    }

    fun proyectar(p: Vec3): Offset {
        val c = cruda(p)
        return Offset(cx + escala * c.x, cy + escala * c.y)
    }

    /** Tamaño en píxeles de un objeto de [radio] cm a la distancia de [p]. */
    fun tamanoEnPantalla(p: Vec3, radio: Float): Float = escala * radio / profundidad(p).coerceAtLeast(0.1f)

    /** Misma posición, dirección y encuadre que [otra]: proyecta todo exactamente igual. */
    fun igualA(otra: Camara?): Boolean = otra != null && ojo == otra.ojo && adelante == otra.adelante &&
        escala == otra.escala && cx == otra.cx && cy == otra.cy

    /**
     * Encuadra [puntos] en un rectángulo de [ancho] × [alto] px cuya esquina superior izquierda está
     * en ([x0], [y0]). Con la mesa a pantalla completa, ese rectángulo es el "área útil": lo que no
     * tapan las barras superpuestas.
     */
    fun ajustar(puntos: List<Vec3>, ancho: Float, alto: Float, margen: Float, x0: Float = 0f, y0: Float = 0f) {
        fijar(encuadre(puntos, ancho, alto, margen, x0, y0))
    }

    /**
     * Pasa de encuadrar [desde] a encuadrar [hasta] (fracción [t]): escala y centro se mezclan, así
     * el zoom acompaña al movimiento de la cámara sin saltos.
     */
    fun ajustarEntre(
        desde: List<Vec3>, margenDesde: Float, hasta: List<Vec3>, margenHasta: Float,
        ancho: Float, alto: Float, t: Float, x0: Float = 0f, y0: Float = 0f
    ) {
        val a = encuadre(desde, ancho, alto, margenDesde, x0, y0)
        if (t <= 0f) return fijar(a)
        val b = encuadre(hasta, ancho, alto, margenHasta, x0, y0)
        fijar(Encuadre(a.escala + (b.escala - a.escala) * t, a.cx + (b.cx - a.cx) * t, a.cy + (b.cy - a.cy) * t))
    }

    private class Encuadre(val escala: Float, val cx: Float, val cy: Float)

    private fun fijar(e: Encuadre) {
        escala = e.escala
        cx = e.cx
        cy = e.cy
    }

    private fun encuadre(puntos: List<Vec3>, ancho: Float, alto: Float, margen: Float, x0: Float, y0: Float): Encuadre {
        val crudos = puntos.map { cruda(it) }
        val minX = crudos.minOf { it.x }
        val maxX = crudos.maxOf { it.x }
        val minY = crudos.minOf { it.y }
        val maxY = crudos.maxOf { it.y }
        // La escala tiene que ser siempre positiva. Si el área útil queda en nada (pasó al abrirse el
        // teclado: las barras tapaban toda la pantalla) una escala cero o negativa llega a los
        // degradés radiales, que no aceptan radio 0, y la app se cierra. Con el piso de 1 px la
        // escena se dibuja diminuta por un instante, que es lo correcto: no hay dónde mostrarla.
        val anchoLibre = (ancho - 2 * margen).coerceAtLeast(1f)
        val altoLibre = (alto - 2 * margen).coerceAtLeast(1f)
        val e = minOf(anchoLibre / (maxX - minX).coerceAtLeast(1e-4f), altoLibre / (maxY - minY).coerceAtLeast(1e-4f))
        return Encuadre(e, x0 + ancho / 2f - e * (minX + maxX) / 2f, y0 + alto / 2f - e * (minY + maxY) / 2f)
    }
}
