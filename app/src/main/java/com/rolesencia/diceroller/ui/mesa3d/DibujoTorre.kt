package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import android.os.Build
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.torre.Abertura
import com.rolesencia.diceroller.tirada.torre.Acabado
import com.rolesencia.diceroller.tirada.torre.Ambiente
import com.rolesencia.diceroller.tirada.torre.CosturaCuero
import com.rolesencia.diceroller.tirada.torre.ModeloTorre
import com.rolesencia.diceroller.tirada.torre.PiezaVisible
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Algo para dibujar en orden de profundidad (lo más lejano primero). */
/**
 * Algo que se ordena por profundidad (algoritmo del pintor). [caja]: el rectángulo de pantalla que puede pintar;
 * null = no se sabe (se trata como si tocara todo).
 */
/** [frente]: es del frente de la torre (pared delantera, vidrio, marcos): siempre queda delante de los dados de adentro. */
class Dibujable(val profundidad: Float, val caja: Rect? = null, val frente: Boolean = false, val dibujar: DrawScope.() -> Unit)

/** El rectángulo que encierra [puntos], agrandado [margen] px de cada lado. */
internal fun cajaDe(puntos: List<Offset>, margen: Float): Rect {
    var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
    for (o in puntos) { if (o.x < x0) x0 = o.x; if (o.x > x1) x1 = o.x; if (o.y < y0) y0 = o.y; if (o.y > y1) y1 = o.y }
    return Rect(x0 - margen, y0 - margen, x1 + margen, y1 + margen)
}

/** Cuánto se ve hacia adentro por la boca de arriba de la torre, desde la vista general (cm, con holgura). */
private const val MARGEN_BOCA = 4f

private val LUZ_TORRE = Vec3(-0.35f, 1f, 0.45f).normalizado()

/** Una baldosa de una cara (las caras grandes se parten para ordenar bien contra los dados). */
private class Tesela(
    val esquinas: List<Vec3>,
    val centro: Vec3,
    val normal: Vec3,
    /** Color ya iluminado (la luz es fija: se calcula una sola vez). */
    val color: Color,
    val juntas: Color?,
    val alfa: Float,
    /** Huecos (ventanas, puerta) que atraviesan esta baldosa. */
    val huecos: List<List<Vec3>> = emptyList(),
    /** Veta de la madera: un trazo a lo largo del tablón. */
    val veta: Pair<Vec3, Vec3>? = null,
    /** Color iluminado en cada esquina: la luz se interpola suave entre baldosas (sin cuadros). */
    val colores: IntArray? = null,
    /**
     * Superficie interior de la torre (rampas, forro): se ordena como si estuviera un poco más
     * lejos, para que nunca se pinte encima de las paredes exteriores que la tapan.
     */
    val interior: Boolean = false,
    /** Gamuza: posición en cm de cada esquina dentro de su cara, para que la pelusa siga de una baldosa a otra. */
    val uv: FloatArray? = null,
    /** Cara de arriba con otra pieza apoyada encima (el canto de una pared con almenas): ver [EscenaTorre.profundidadTesela]. */
    val pisada: Boolean = false
)

/** Borde oscuro de una cara, en tramos cortos para ordenarlos bien contra las baldosas. */
private class Contorno(val tramos: List<Pair<Vec3, Vec3>>, val centro: Vec3, val normal: Vec3, val color: Color)

/**
 * Un tramo de costura: cada puntada es un segmento en cm sobre la cara, así se ve igual de gruesa en
 * cualquier teléfono (antes era un punteado en píxeles y en pantallas densas casi no se veía).
 */
private class Costura(val puntos: List<Vec3>, /** Centros de las baldosas que pisa: se dibuja después de todas ellas. */ val pisadas: List<Vec3>, val centro: Vec3, val normal: Vec3, val hilo: Color, val surco: Color,
    /** Costura en X: por dónde entra el hilo en el cuero. */
    val agujeros: List<Vec3> = emptyList(),
    /** En cm. */
    val grosor: Float = 0.12f
)

/**
 * Adorno pegado a una cara: marco de ventana, parteluz, ribete. Se ordena por su punto más cercano
 * a la cámara ([puntos]), así ninguna baldosa de su misma pared lo tapa.
 */
private class Adorno(val centro: Vec3, val normal: Vec3, val puntos: List<Vec3> = listOf(centro), val dibujar: DrawScope.(Camara) -> Unit)

/** Iluminación de la escena de una torre: ambiente + luz principal + luces puntuales + niebla. */
private class Iluminacion(private val amb: Ambiente) {
    private fun Long.rgb() = floatArrayOf(((this shr 16) and 0xFF) / 255f, ((this shr 8) and 0xFF) / 255f, (this and 0xFF) / 255f)
    private val ambiente = amb.ambiente.rgb()
    private val principal = amb.luzPrincipal.rgb()
    private val luces = amb.luces.map { Triple(it, it.color.rgb(), it.intensidad) }
    private val niebla = amb.niebla?.let { Color(it) }

    /** [interior]: dentro de la torre llega menos luz. */
    fun iluminar(base: Color, p: Vec3, n: Vec3, interior: Boolean = false): Color {
        val difusa = max(0f, n dot LUZ_TORRE)
        val c = floatArrayOf(base.red, base.green, base.blue)
        val salida = FloatArray(3) { k -> c[k] * (ambiente[k] + principal[k] * difusa) }
        for ((luz, color, intensidad) in luces) {
            val d = luz.posicion - p
            val dist = d.longitud.coerceAtLeast(0.3f)
            val atenuacion = intensidad / (1f + (dist / luz.alcance) * (dist / luz.alcance) * 4f)
            val lambert = 0.25f + 0.75f * max(0f, (n dot d) / dist)
            for (k in 0..2) salida[k] += (c[k] * 0.85f + 0.15f) * color[k] * atenuacion * lambert
        }
        val f = if (interior) 0.55f else 1f
        var resultado = Color((salida[0] * f).coerceIn(0f, 1f), (salida[1] * f).coerceIn(0f, 1f), (salida[2] * f).coerceIn(0f, 1f))
        if (niebla != null) resultado = lerp(resultado, niebla, ((p.y - 8f) / 40f).coerceIn(0f, 0.4f))
        return resultado
    }
}

/**
 * Geometría visible de una torre, precalculada una vez (incluida la luz). Cada cuadro sólo se
 * proyecta, se descartan las caras de espaldas y se arma la lista de [Dibujable]s.
 */
class EscenaTorre(val modelo: ModeloTorre) {

    /**
     * Si es mayor que cero, los degradés del fondo (cielo, halos de las velas, viñeta) se dibujan en
     * tantos escalones de color liso, como en el pixel art. Lo usa el GIF, que sólo tiene 256 colores;
     * en pantalla queda en 0 y los degradés son continuos.
     */
    var escalones = 0

    /** Paradas de un degradé en [escalones] tramos lisos (o las dos de siempre si no hay escalones). */
    private fun paradas(colores: List<Color>): Array<Pair<Float, Color>> {
        if (escalones <= 0) return Array(colores.size) { it / (colores.size - 1f) to colores[it] }
        val n = escalones
        fun en(t: Float): Color {
            val x = t * (colores.size - 1)
            val i = x.toInt().coerceAtMost(colores.size - 2)
            return lerp(colores[i], colores[i + 1], x - i)
        }
        return Array(n * 2) { k -> val tramo = k / 2; (if (k % 2 == 0) tramo / n.toFloat() else (tramo + 1) / n.toFloat()) to en((tramo + 0.5f) / n) }
    }
    private fun radial(colores: List<Color>, centro: Offset, radio: Float) =
        Brush.radialGradient(*paradas(colores), center = centro, radius = radio)

    private val teselas = ArrayList<Tesela>()
    private val contornos = ArrayList<Contorno>()
    private val adornos = ArrayList<Adorno>()
    private val costuras = ArrayList<Costura>()
    /** Piezas visibles alineadas a los ejes. */
    private val cajasRectas = modelo.piezas.filter { pv ->
        val r = pv.pieza.rotacion
        pv.acabado != Acabado.INVISIBLE && r.rotar(Vec3(1f, 0f, 0f)).x > 0.999f && r.rotar(Vec3.ARRIBA).y > 0.999f
    }.map { it.pieza }
    private val gamuza by lazy { TexturaGamuza() }
    /**
     * El pincel de las costuras. Es de cada escena y no uno para toda la app (12/12): el GIF de Discord se
     * arma en segundo plano mientras la pantalla dibuja, y las dos le cambiaban color y grosor a la vez.
     */
    private val pinturaHilo = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    private val piso = ArrayList<Tesela>()
    private val luz = Iluminacion(modelo.ambiente)

    /** Vértices de todas las piezas visibles (para encuadrar la cámara). */
    val vertices = ArrayList<Vec3>()

    private fun interior(p: Vec3): Boolean {
        val z = modelo.zonaTorre
        return p.x > z[0] + 0.4f && p.x < z[2] - 0.4f && p.z > z[1] + 0.4f && p.z < z[3] - 0.4f
    }

    init {
        var indiceCara = 0
        // Caja de cada pieza visible (en el mundo): para saber qué caras de arriba tienen otra pieza apoyada.
        val cajasPiezas = modelo.piezas.filter { it.acabado != Acabado.INVISIBLE }.map { pv ->
            val p = pv.pieza
            val v = Poliedros.caja(p.mitad).vertices.map { p.centro + p.rotacion.rotar(it) }
            pv to floatArrayOf(v.minOf { it.x }, v.minOf { it.y }, v.minOf { it.z }, v.maxOf { it.x }, v.maxOf { it.z })
        }
        fun pisada(dueña: PiezaVisible, esq: List<Vec3>): Boolean {
            val y = esq[0].y
            val x0 = esq.minOf { it.x }; val x1 = esq.maxOf { it.x }; val z0 = esq.minOf { it.z }; val z1 = esq.maxOf { it.z }
            return cajasPiezas.any { (pv, c) ->
                pv !== dueña && abs(c[1] - y) < 0.02f && c[0] < x1 - 0.01f && c[3] > x0 + 0.01f && c[2] < z1 - 0.01f && c[4] > z0 + 0.01f
            }
        }
        for (pv in modelo.piezas) {
            if (pv.acabado == Acabado.INVISIBLE) continue
            val p = pv.pieza
            val poli = Poliedros.caja(p.mitad)
            val mundo = poli.vertices.map { p.centro + p.rotacion.rotar(it) }
            vertices += mundo
            val detalle = Color(pv.colorDetalle)
            for (cara in poli.caras) {
                indiceCara++
                val esq = cara.vertices.map { mundo[it] }
                val normal = p.rotacion.rotar(cara.normal)
                val centro = esq.reduce { a, b -> a + b } * 0.25f
                // Forro: las caras que miran al interior de la torre llevan otro color y van lisas.
                val forrada = pv.colorInterior != null && pv.puntoInterior != null &&
                    ((pv.puntoInterior - centro) dot normal) > 0f
                val ladoCorto = minOf((esq[1] - esq[0]).longitud, (esq[3] - esq[0]).longitud)
                val canto = pv.acabado == Acabado.COSTURA && ladoCorto < 1f
                val base = Color(if (canto && pv.colorCanto != null) pv.colorCanto else if (forrada) pv.colorInterior!! else pv.color)
                val acabado = if (forrada) pv.acabadoInterior else pv.acabado
                val pisadaCara = normal.y > 0.99f && pisada(pv, esq)
                val calada = pv.aberturas.isNotEmpty() && (normal dot pv.haciaAfuera.normalizado()) > 0.7f && abs(normal.y) < 0.3f
                val marco = if (calada) MarcoCara(centro, normal) else null
                val huecos = marco?.let { m -> pv.aberturas.mapNotNull { m.contorno(it) } } ?: emptyList()
                // Baldosas de esta cara (caja en u/y y centro): los adornos se ordenan contra ellas.
                val celdas = ArrayList<Pair<FloatArray, Vec3>>()
                val baldosasCara = ArrayList<List<Vec3>>()
                partir(esq, acabado, indiceCara) { esqT, i, j, total ->
                    val centroT = esqT.reduce { a, b -> a + b } * 0.25f
                    baldosasCara.add(esqT)
                    val color = variar(base, acabado, i, j, total, centroT, pv.colorMusgo)
                    val enCelda = if (marco == null) emptyList() else {
                        val (u0, y0, u1, y1) = marco.caja(esqT)
                        celdas += marco.caja(esqT) to centroT
                        huecos.filter { h -> h.u0 < u1 && h.u1 > u0 && h.y0 < y1 && h.y1 > y0 }.map { h -> h.puntos.map { (u, y) -> marco.aMundo(u, y) } }
                    }
                    val veta = if (acabado == Acabado.TABLONES) {
                        val k = ((i * 37 + j * 53 + indiceCara * 11) % 7) / 7f
                        val a = esqT[0] + (esqT[3] - esqT[0]) * (0.3f + 0.4f * k)
                        val b = a + (esqT[1] - esqT[0]) * (0.55f + 0.35f * k)
                        (a + (esqT[1] - esqT[0]) * 0.08f) to b
                    } else null
                    val adentro = interior(centroT)
                    teselas += Tesela(
                        esqT, centroT, normal, luz.iluminar(color, centroT, normal, adentro),
                        when (acabado) { Acabado.LADRILLO, Acabado.PIEDRA, Acabado.TABLONES -> detalle; else -> null },
                        if (acabado == Acabado.VIDRIO) 0.16f else 1f, enCelda, veta,
                        IntArray(4) { k -> luz.iluminar(color, esqT[k], normal, adentro).toArgb() },
                        interior = adentro,
                        uv = if (acabado == Acabado.GAMUZA) uvDe(esqT, esq) else null,
                        pisada = pisadaCara
                    )
                }
                val iluminada = luz.iluminar(base, centro, normal, interior(centro))
                if (pv.acabado == Acabado.COSTURA && pv.pespunte && !forrada) {
                    if (ladoCorto > 1.6f) coser(esq, normal, iluminada, detalle, baldosasCara)
                }
                val tramos = esq.indices.flatMap { k ->
                    val a = esq[k]
                    val lado = esq[(k + 1) % esq.size] - a
                    val n = max(1, ceil(lado.longitud / 1.5f).toInt())
                    (0 until n).map { (a + lado * (it / n.toFloat())) to (a + lado * ((it + 1) / n.toFloat())) }
                }
                contornos += Contorno(
                    // En el cuero, dos piezas al ras son un mismo paño: sin línea entre ellas.
                    if (pv.acabado == Acabado.COSTURA) tramos.filterNot { (a, b) -> alRas((a + b) * 0.5f) } else tramos,
                    centro, normal, lerp(iluminada, Color.Black, 0.55f)
                )
                if (marco != null) for ((ab, hueco) in pv.aberturas.zip(pv.aberturas.map { marco.contorno(it) })) {
                    if (hueco != null) agregarAdornos(ab, hueco, marco, iluminada, detalle, esq, celdas)
                }
            }
        }
        coserAparte()
        construirPiso()
    }

    // ---------- Cuero: costura y gamuza ----------

    /** Pespunte a [MARGEN_COSTURA] del borde de la cara, en puntadas apenas inclinadas como las cosidas a mano. */
    private fun coser(esq: List<Vec3>, normal: Vec3, pared: Color, color: Color, baldosas: List<List<Vec3>>) {
        val n = esq.size
        fun hacia(a: Int, b: Int) = (esq[b % n] - esq[a % n]).normalizado()
        val borde = esq.indices.map { k -> esq[k] + (hacia(k, k + 1) + hacia(k, k + n - 1)) * MARGEN_COSTURA + normal * 0.02f }
        pespuntear(borde + borde.first(), normal, lerp(pared, Color.Black, 0.5f), color, baldosas)
    }

    /** Puntadas por [puntos]: cada tramo lleva las que entran, y al menos una. */
    private fun pespuntear(puntos: List<Vec3>, normal: Vec3, surco: Color, color: Color, baldosas: List<List<Vec3>>) {
        for ((a, b) in puntos.zipWithNext()) {
            val lado = b - a
            val dir = lado.normalizado()
            val alLado = (normal cross dir).normalizado() * 0.035f
            val cantidad = max(1, (lado.longitud / 0.78f).toInt())
            val paso = lado.longitud / cantidad
            for (tramo in (0 until cantidad).chunked(3)) {
                val puntos = tramo.map { i -> a + dir * ((i + 0.5f) * paso) }.filterNot { tapada(it) }.flatMap { c ->
                    listOf(c - dir * (paso * 0.34f) - alLado, c + dir * (paso * 0.34f) + alLado)
                }
                if (puntos.isEmpty()) continue
                val centro = (puntos.first() + puntos.last()) * 0.5f
                // El hilo claro se nota aun con la luz tenue de la caja.
                costuras += Costura(puntos, baldosas.filter { b -> puntos.any { dentro(it, b) } }.map { b -> b.reduce { x, y -> x + y } * 0.25f }, centro, normal, lerp(luz.iluminar(color, centro, normal), color, 0.6f), surco)
            }
        }
    }

    /** Costuras que cruzan varias piezas: el contorno de la bandeja y las X de las esquinas. */
    private fun coserAparte() {
        fun baldosasDe(normal: Vec3, p: Vec3) = teselas.filter { (it.normal dot normal) > 0.99f && abs((it.centro - p) dot normal) < 0.05f }
        for (c in modelo.costuras) when (c) {
            is CosturaCuero.Pespunte -> {
                val medio = c.puntos[c.puntos.size / 2]
                val surco = lerp(luz.iluminar(Color(c.pared), medio, c.normal), Color.Black, 0.5f)
                pespuntear(c.puntos.map { it + c.normal * 0.02f }, c.normal, surco, Color(c.hilo), baldosasDe(c.normal, medio).map { it.esquinas })
            }
            is CosturaCuero.Cruz -> {
                val alto = c.arriba - c.abajo
                val cantidad = max(1, (alto.longitud / c.paso).roundToInt())
                if ((c.haciaA dot c.normalB) > 0f) {
                    coserRincon(c, cantidad, baldosasDe(c.normalA, c.abajo + c.haciaA) + baldosasDe(c.normalB, c.abajo + c.haciaB))
                    continue
                }
                // Por fuera, cada pared lleva su mitad de la X (agujero → arista), con su luz y sólo si mira a la cámara.
                for ((hacia, normal) in listOf(c.haciaA to c.normalA, c.haciaB to c.normalB)) {
                    val cara = baldosasDe(normal, c.abajo + hacia)
                    val sobre = normal * 0.02f
                    for (i in 0 until cantidad) {
                        val j0 = c.abajo + alto * (i / cantidad.toFloat()) + sobre
                        val j1 = c.abajo + alto * ((i + 1) / cantidad.toFloat()) + sobre
                        val medio = (j0 + j1) * 0.5f
                        val a0 = j0 + hacia
                        val a1 = j1 + hacia
                        val centro = (medio + (a0 + a1) * 0.5f) * 0.5f
                        val color = Color(c.hilo)
                        costuras += Costura(
                            listOf(a0, medio, a1, medio),
                            cara.filter { dentro(a0, it.esquinas) || dentro(a1, it.esquinas) }.map { it.centro }, centro, normal,
                            lerp(luz.iluminar(color, centro, normal), color, 0.6f),
                            lerp(luz.iluminar(Color(c.pared), centro, normal), Color.Black, 0.6f),
                            agujeros = listOf(a0, a1), grosor = c.grosor
                        )
                    }
                }
            }
            is CosturaCuero.Inglete -> {
                val centro = (c.a + c.b) * 0.5f
                val linea = lerp(luz.iluminar(Color(c.pared), centro, c.normal), Color.Black, 0.6f)
                costuras += Costura(
                    listOf(c.a + c.normal * 0.02f, c.b + c.normal * 0.02f),
                    baldosasDe(c.normal, centro).filter { dentro(centro, it.esquinas) }.map { it.centro },
                    centro, c.normal, linea, linea, grosor = 0.035f
                )
            }
        }
    }

    /** La X de un rincón: las hebras cruzan rectas, de agujero a agujero, por delante de la junta. */
    private fun coserRincon(c: CosturaCuero.Cruz, cantidad: Int, paredes: List<Tesela>) {
        val alto = c.arriba - c.abajo
        val normal = (c.normalA + c.normalB).normalizado()
        fun agujeros(i: Int): Pair<Vec3, Vec3> {
            val t = i / cantidad.toFloat()
            val junta = c.abajo + alto * t
            return (junta + c.haciaA + Vec3.ARRIBA * (c.subeA * (1f - 0.5f * t)) + c.normalA * 0.02f) to (junta + c.haciaB + c.normalB * 0.02f)
        }
        val color = Color(c.hilo)
        for (i in 0 until cantidad) {
            val (a0, b0) = agujeros(i)
            val (a1, b1) = agujeros(i + 1)
            val puntas = listOf(a0, b1, a1, b0)
            val centro = puntas.reduce { x, y -> x + y } * 0.25f
            costuras += Costura(
                puntas, paredes.filter { t -> puntas.any { dentro(it, t.esquinas) } }.map { it.centro }, centro, normal,
                lerp(luz.iluminar(color, centro, normal), color, 0.6f),
                lerp(luz.iluminar(Color(c.pared), centro, normal), Color.Black, 0.6f),
                agujeros = puntas, grosor = c.grosor
            )
        }
    }

    /** Si [p] cae en la [baldosa] (con una pizca de margen). */
    private fun dentro(p: Vec3, baldosa: List<Vec3>): Boolean {
        val u = baldosa[1] - baldosa[0]
        val v = baldosa[3] - baldosa[0]
        val d = p - baldosa[0]
        return (d dot u) / (u dot u) in -0.05f..1.05f && (d dot v) / (v dot v) in -0.05f..1.05f
    }

    /** Si [p] queda metido dentro de una pared: donde dos piezas se pisan, esa puntada no se ve. */
    private fun tapada(p: Vec3): Boolean = cajasRectas.any { c ->
        val d = p - c.centro
        abs(d.x) < c.mitad.x && abs(d.y) < c.mitad.y && abs(d.z) < c.mitad.z
    }

    /** Si [p] está en medio de una superficie plana aunque ahí se junten dos piezas: cuero a un lado, aire al otro. */
    private fun alRas(p: Vec3): Boolean = DIRECCIONES.any { (n, u, v) ->
        LADOS.all { (a, b) ->
            val q = p + u * (a * 0.05f) + v * (b * 0.05f)
            tapada(q - n * 0.05f) && !tapada(q + n * 0.05f)
        }
    }

    /** Posición en cm de cada esquina de una baldosa dentro de su cara. */
    private fun uvDe(baldosa: List<Vec3>, cara: List<Vec3>): FloatArray {
        val u = (cara[1] - cara[0]).normalizado()
        val v = (cara[3] - cara[0]).normalizado()
        return FloatArray(8) { k -> (baldosa[k / 2] - cara[0]) dot (if (k % 2 == 0) u else v) }
    }

    /**
     * Piso de gamuza: la luz de toda la bandeja se calcula una vez en una imagen chica que se estira
     * suavizada. Un solo dibujo en vez de una baldosa de color liso cada 1,6 cm (que se notaban).
     */
    private val luzPiso: android.graphics.Bitmap? = if (modelo.acabadoPiso != Acabado.GAMUZA) null else {
        val (x0, z0, x1, z1) = modelo.piso
        val lado = 48
        val base = Color(modelo.colorPiso)
        android.graphics.Bitmap.createBitmap(IntArray(lado * lado) { k ->
            val p = Vec3(x0 + (x1 - x0) * (k % lado) / (lado - 1f), 0f, z1 + (z0 - z1) * (k / lado) / (lado - 1f))
            luz.iluminar(base, p, Vec3.ARRIBA).toArgb()
        }, lado, lado, android.graphics.Bitmap.Config.ARGB_8888)
    }
    private val pinturaPiso = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    private val matrizPiso = android.graphics.Matrix()

    private fun DrawScope.dibujarPisoDeGamuza(camara: Camara, imagen: android.graphics.Bitmap) {
        val (x0, z0, x1, z1) = modelo.piso
        val pts = listOf(Vec3(x0, 0f, z1), Vec3(x1, 0f, z1), Vec3(x1, 0f, z0), Vec3(x0, 0f, z0)).map { camara.proyectar(it) }
        val w = imagen.width.toFloat()
        val h = imagen.height.toFloat()
        val destino = FloatArray(8) { k -> if (k % 2 == 0) pts[k / 2].x else pts[k / 2].y }
        if (!matrizPiso.setPolyToPoly(floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), 0, destino, 0, 4)) return
        val lienzo = drawContext.canvas.nativeCanvas
        lienzo.drawBitmap(imagen, matrizPiso, pinturaPiso)
        // El GIF tiene 256 colores: ahí la pelusa sólo sería ruido y peso.
        if (escalones > 0) return
        val ancho = x1 - x0
        val fondo = z1 - z0
        gamuza.pintar(lienzo, camino(pts).asAndroidPath(), floatArrayOf(0f, 0f, ancho, 0f, ancho, fondo, 0f, fondo), pts)
    }

    // ---------- Aparejo: cómo se parte cada cara y con qué tono ----------

    /** Parte la cara en baldosas; piedras, ladrillos y tablones van trabados (hilera por medio). */
    private fun partir(esq: List<Vec3>, acabado: Acabado, semilla: Int, hacer: (List<Vec3>, Int, Int, Int) -> Unit) {
        var eu = esq[1] - esq[0]
        var ev = esq[3] - esq[0]
        val origen = esq[0]
        // Las hileras corren por el borde más horizontal.
        if (abs(ev.normalizado().y) < abs(eu.normalizado().y)) { val t = eu; eu = ev; ev = t }
        val (tamU, tamV, trabado) = when (acabado) {
            Acabado.LADRILLO -> Triple(2.2f, 1.1f, true)
            Acabado.PIEDRA -> Triple(2.1f, 1.5f, true)
            Acabado.TABLONES -> Triple(5.5f, 1.25f, true)
            else -> Triple(2.5f, 2.5f, false)
        }
        val nu = max(1, ceil(eu.longitud / tamU).toInt())
        val nv = max(1, ceil(ev.longitud / tamV).toInt())
        fun punto(a: Float, b: Float) = origen + eu * a + ev * b
        for (j in 0 until nv) {
            val b0 = j / nv.toFloat()
            val b1 = (j + 1) / nv.toFloat()
            val corrido = trabado && (j + semilla) % 2 == 1 && nu > 1
            val cortes = if (corrido) (0..nu + 1).map { ((it - 0.5f) / nu).coerceIn(0f, 1f) }.distinct()
            else (0..nu).map { it / nu.toFloat() }
            for (i in 0 until cortes.size - 1) {
                val a0 = cortes[i]
                val a1 = cortes[i + 1]
                if (a1 - a0 < 1e-3f) continue
                hacer(listOf(punto(a0, b0), punto(a1, b0), punto(a1, b1), punto(a0, b1)), i, j, nu)
            }
        }
    }

    /** Variación de tono por baldosa: piedras y tablones no son todos iguales; algunas piedras con musgo. */
    private fun variar(base: Color, acabado: Acabado, i: Int, j: Int, total: Int, centro: Vec3, musgo: Long?): Color {
        val variacion = when (acabado) {
            Acabado.PIEDRA -> ((i * 73 + j * 151 + total * 7) % 9) / 9f * 0.26f - 0.13f
            Acabado.LADRILLO -> ((i * 31 + j * 17) % 5) / 5f * 0.08f - 0.04f
            Acabado.TABLONES -> ((i * 47 + j * 29) % 6) / 6f * 0.16f - 0.08f
            else -> 0f
        }
        var color = if (variacion >= 0f) lerp(base, Color.White, variacion) else lerp(base, Color.Black, -variacion)
        if (musgo != null && acabado == Acabado.PIEDRA) {
            val azar = (i * 92821 + j * 68917 + total * 31) % 100
            val probabilidad = if (centro.y < 5f) 34 else if (centro.y > 26f) 22 else 10
            if (azar < probabilidad) color = lerp(color, Color(musgo), 0.3f + (azar % 10) / 28f)
        }
        return color
    }

    // ---------- Aberturas ----------

    private class Hueco(val puntos: List<Pair<Float, Float>>) {
        val u0 = puntos.minOf { it.first }
        val u1 = puntos.maxOf { it.first }
        val y0 = puntos.minOf { it.second }
        val y1 = puntos.maxOf { it.second }
    }

    /** Sistema de coordenadas de una cara vertical: `u` horizontal desde su centro, `y` la altura. */
    private class MarcoCara(val centro: Vec3, val normal: Vec3) {
        val h = (Vec3.ARRIBA cross normal).normalizado()

        fun aMundo(u: Float, y: Float) = centro + h * u + Vec3(0f, y - centro.y, 0f) + normal * 0.01f

        fun caja(esq: List<Vec3>): FloatArray {
            val us = esq.map { (it - centro) dot h }
            return floatArrayOf(us.min(), esq.minOf { it.y }, us.max(), esq.maxOf { it.y })
        }

        fun contorno(ab: Abertura): Hueco? = when (ab) {
            is Abertura.Ventana -> Hueco(ventana(ab.u0, ab.u1, ab.y0, ab.y1, ab.arco, ab.apuntado))
            is Abertura.Puerta -> if (abs(h.x) < 0.2f) null else {
                // La puerta se mide en X del mundo: se pasa a la `u` de esta cara.
                ventana(ab.x0, ab.x1, -1f, ab.yArranque, ab.arco, apuntado = false)
                    .map { (x, y) -> (x - centro.x) / h.x to y }
                    .let { Hueco(it) }
            }
        }

        fun ventana(u0: Float, u1: Float, y0: Float, y1: Float, arco: Float, apuntado: Boolean): List<Pair<Float, Float>> {
            val medio = (u0 + u1) / 2f
            val semi = (u1 - u0) / 2f
            val puntos = mutableListOf(u0 to y0, u1 to y0, u1 to y1)
            if (apuntado) {
                // Arco gótico: dos arcos de radio igual a la luz, centrados en los arranques opuestos.
                val escala = arco / (sqrt(3f) * semi)
                for (k in 1..8) {
                    val t = (PI / 3 * k / 8).toFloat()
                    puntos += (u0 + 2 * semi * cos(t)) to (y1 + 2 * semi * sin(t) * escala)
                }
                for (k in 1..8) {
                    val t = (2 * PI / 3 + PI / 3 * k / 8).toFloat()
                    puntos += (u1 + 2 * semi * cos(t)) to (y1 + 2 * semi * sin(t) * escala)
                }
            } else if (arco > 0f) {
                for (k in 1..15) {
                    val t = (PI * k / 16).toFloat()
                    puntos += (medio + semi * cos(t)) to (y1 + arco * sin(t))
                }
            }
            puntos += u0 to y1
            return puntos
        }
    }

    private fun agregarAdornos(
        ab: Abertura, hueco: Hueco, marco: MarcoCara, pared: Color, detalle: Color, cara: List<Vec3>,
        celdas: List<Pair<FloatArray, Vec3>>
    ) {
        val mundo = hueco.puntos.map { (u, y) -> marco.aMundo(u, y) }
        val centro = marco.aMundo((hueco.u0 + hueco.u1) / 2f, (hueco.y0 + hueco.y1) / 2f)
        val brillo = Color(modelo.ambiente.brilloAberturas)
        val borde = lerp(pared, Color.Black, 0.6f)
        when (ab) {
            is Abertura.Ventana -> {
                // El marco (y el ribete con su pespunte) sobresale del hueco: se ordena detrás de
                // todas las baldosas que pisa, para que ninguna de ellas lo tape.
                val margen = if (ab.ribete != null) 1.1f else 0.4f
                val pisadas = celdas.filter { (c, _) ->
                    c[0] < hueco.u1 + margen && c[2] > hueco.u0 - margen && c[1] < hueco.y1 + margen && c[3] > hueco.y0 - margen
                }.map { it.second }
                adornos += Adorno(centro, marco.normal, mundo + pisadas) { camara ->
                val path = camino(mundo.map { camara.proyectar(it) })
                drawPath(path, brillo)
                if (ab.ribete != null) dibujarRibete(this, camara, ab, marco, centro)
                else drawPath(path, borde, style = Stroke(width = camara.tamanoEnPantalla(centro, 0.22f)))
                if (ab.parteluz) {
                    // Cruz de madera de las ventanas de taberna.
                    val medio = (ab.u0 + ab.u1) / 2f
                    val ancho = camara.tamanoEnPantalla(centro, 0.3f)
                    val madera = lerp(pared, Color.Black, 0.25f)
                    val alto = ab.y1 + ab.arco
                    drawLine(madera, camara.proyectar(marco.aMundo(medio, ab.y0)), camara.proyectar(marco.aMundo(medio, alto)), ancho)
                    val ym = (ab.y0 + ab.y1) / 2f
                    drawLine(madera, camara.proyectar(marco.aMundo(ab.u0, ym)), camara.proyectar(marco.aMundo(ab.u1, ym)), ancho)
                }
            }
            }
            is Abertura.Puerta -> {
                // La puerta cruza varias caras: cada una dibuja sólo el tramo de marco que le toca.
                val u0 = cara.minOf { (it - marco.centro) dot marco.h }
                val u1 = cara.maxOf { (it - marco.centro) dot marco.h }
                val enCara = marco.aMundo((maxOf(hueco.u0, u0) + minOf(hueco.u1, u1)) / 2f, ab.yArranque)
                adornos += Adorno(enCara, marco.normal) { camara ->
                    clipPath(camino(cara.map { camara.proyectar(it) })) {
                        drawPath(camino(mundo.map { camara.proyectar(it) }), borde, style = Stroke(width = camara.tamanoEnPantalla(enCara, 0.3f)))
                    }
                }
            }
        }
    }

    /**
     * Ribete de cuero: una tira oscura alrededor del hueco con doble pespunte dorado (uno sobre la
     * tira y otro por fuera, sobre el cuero de la caja) y una sombra fina en el canto del corte.
     */
    private fun dibujarRibete(scope: DrawScope, camara: Camara, ab: Abertura.Ventana, marco: MarcoCara, centro: Vec3) = with(scope) {
        fun contorno(d: Float) = camino(
            marco.ventana(ab.u0 - d, ab.u1 + d, ab.y0 - d, ab.y1, ab.arco + d, ab.apuntado).map { (u, y) -> camara.proyectar(marco.aMundo(u, y)) }
        )
        val ancho = 0.6f
        val tira = luz.iluminar(Color(ab.ribete!!), centro, marco.normal)
        // El hilo dorado brilla algo más que el cuero: se nota aun con la luz tenue de la caja.
        val dorado = Color(ab.costura ?: 0xFFD8B46AL)
        val hilo = lerp(luz.iluminar(dorado, centro, marco.normal), dorado, 0.55f)
        val puntada = PathEffect.dashPathEffect(floatArrayOf(camara.tamanoEnPantalla(centro, 0.4f), camara.tamanoEnPantalla(centro, 0.36f)))
        drawPath(contorno(ancho / 2f), tira, style = Stroke(width = camara.tamanoEnPantalla(centro, ancho)))
        drawPath(contorno(ancho + 0.04f), lerp(tira, Color.Black, 0.5f), style = Stroke(width = camara.tamanoEnPantalla(centro, 0.06f)))
        drawPath(contorno(0.02f), Color.Black.copy(alpha = 0.6f), style = Stroke(width = camara.tamanoEnPantalla(centro, 0.1f)))
        for (d in listOf(ancho * 0.5f, ancho + 0.3f)) {
            drawPath(contorno(d), lerp(tira, Color.Black, 0.5f), style = Stroke(width = camara.tamanoEnPantalla(centro, 0.18f), cap = StrokeCap.Round, pathEffect = puntada))
            drawPath(contorno(d), hilo, style = Stroke(width = camara.tamanoEnPantalla(centro, 0.12f), cap = StrokeCap.Round, pathEffect = puntada))
        }
    }

    // ---------- Piso de la bandeja ----------

    private fun construirPiso() {
        val (x0, z0, x1, z1) = modelo.piso
        val esq = listOf(Vec3(x0, 0f, z1), Vec3(x1, 0f, z1), Vec3(x1, 0f, z0), Vec3(x0, 0f, z0))
        val base = Color(modelo.colorPiso)
        val juntas = Color(modelo.detallePiso)
        val acabado = modelo.acabadoPiso
        val (tamU, tamV) = when (acabado) {
            Acabado.TABLONES -> 7f to 2.4f
            Acabado.PIEDRA -> 3.4f to 2.8f
            else -> 1.6f to 1.6f
        }
        val eu = esq[1] - esq[0]
        val ev = esq[3] - esq[0]
        val nu = max(1, ceil(eu.longitud / tamU).toInt())
        val nv = max(1, ceil(ev.longitud / tamV).toInt())
        val trabado = acabado != Acabado.LISO
        for (j in 0 until nv) {
            val b0 = j / nv.toFloat()
            val b1 = (j + 1) / nv.toFloat()
            val cortes = if (trabado && j % 2 == 1) (0..nu + 1).map { ((it - 0.5f) / nu).coerceIn(0f, 1f) }.distinct()
            else (0..nu).map { it / nu.toFloat() }
            for (i in 0 until cortes.size - 1) {
                val entera = listOf(cortes[i] to b0, cortes[i + 1] to b0, cortes[i + 1] to b1, cortes[i] to b1).map { (a, b) -> esq[0] + eu * a + ev * b }
                val e = if (modelo.perimetro.isEmpty()) entera else recortarEnConvexo(entera, modelo.perimetro)
                if (e.size < 3) continue
                val centro = e.reduce { a, b -> a + b } * (1f / e.size)
                val color = variar(base, acabado, i, j, nu, centro, null)
                val veta = if (acabado == Acabado.TABLONES) {
                    val k = ((i * 37 + j * 53) % 7) / 7f
                    val a = e[0] + (e[3] - e[0]) * (0.3f + 0.4f * k) + (e[1] - e[0]) * 0.06f
                    a to (a + (e[1] - e[0]) * (0.5f + 0.4f * k))
                } else null
                piso += Tesela(e, centro, Vec3.ARRIBA, luz.iluminar(color, centro, Vec3.ARRIBA),
                    if (trabado) juntas else null, 1f, veta = veta,
                    colores = IntArray(e.size) { k -> luz.iluminar(color, e[k], Vec3.ARRIBA).toArgb() })
            }
        }
    }

    /**
     * Fondo con su degradado y resplandores (o de un solo color, [fondoLiso]), y el piso iluminado (va debajo de todo).
     * Con [solo], solo las baldosas del piso que tocan alguno de esos rectángulos (quien llama ya recortó ahí).
     */
    fun dibujarFondoYPiso(scope: DrawScope, camara: Camara, fondoLiso: Color? = null, solo: List<Rect>? = null) = with(scope) {
        val amb = modelo.ambiente
        if (fondoLiso != null) drawRect(fondoLiso)
        else drawRect(Brush.verticalGradient(*paradas(listOf(Color(amb.fondoArriba), Color(amb.fondoAbajo)))))
        if (fondoLiso == null) for (r in amb.resplandores) {
            val c = Offset(size.width * r.x, size.height * r.y)
            val radio = r.radio * max(size.width, size.height)
            drawCircle(radial(listOf(Color(r.color), Color.Transparent), c, radio), radio, c)
        }
        if (luzPiso != null) dibujarPisoDeGamuza(camara, luzPiso)
        else for ((t, pts, caja, path) in pisoEnPantalla(camara)) {
            if (solo != null && solo.none { it.overlaps(caja) }) continue
            dibujarTesela(t, pts, camara, path)
        }
    }

    /** Viñeta: oscurece apenas los bordes (sólo en la vista general). */
    fun dibujarVineta(scope: DrawScope, intensidad: Float) = with(scope) {
        if (intensidad <= 0f) return@with
        drawRect(
            radial(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f * intensidad)),
                Offset(size.width / 2f, size.height * 0.55f), max(size.width, size.height) * 0.75f
            )
        )
    }

    /** El contorno de la pieza en pantalla, con sus huecos (ventanas) recortados. */
    private fun caminoDe(t: Tesela, pts: List<Offset>, camara: Camara): Path {
        var path = camino(pts)
        for (h in t.huecos) {
            val resta = Path()
            resta.op(path, camino(h.map { camara.proyectar(it) }), PathOperation.Difference)
            path = resta
        }
        return path
    }

    private fun DrawScope.dibujarTesela(t: Tesela, pts: List<Offset>, camara: Camara, guardado: Path? = null) {
        // Con la cámara quieta el contorno se arma una sola vez (19/12): recortar las ventanas era lo más caro
        // de repintar la torre alrededor de los dados en cada cuadro.
        val path = guardado ?: caminoDe(t, pts, camara)
        // Sombreado suave sólo en Android 13+ (02/12): en Skia viejo drawVertices salió negro en un Galaxy A12.
        // Las caras planas se ven casi igual (OUTPUTS/2026-12-02-dado-dice-torres-suave-vs-plano.jpg del Grimorio).
        // La caja de cuero va siempre plana (F1, 10/12): en la Mali-G52 de un Galaxy A12 con Android 13 se veía
        // opaca con el Pro activo. Hipótesis sin confirmar: drawVertices. Ojo: la vista previa de la hoja Pro
        // usa este mismo dibujo (no es plana), así que la diferencia que vio la tester puede venir de otro lado.
        val suave = t.colores != null && t.huecos.isEmpty() && t.alfa >= 1f && Build.VERSION.SDK_INT >= 33 &&
            modelo.id != "cuero"
        if (suave) {
            // Colores por vértice: la luz de velas y antorchas se degrada sin escalones.
            val v = FloatArray(pts.size * 2) { k -> if (k % 2 == 0) pts[k / 2].x else pts[k / 2].y }
            drawContext.canvas.nativeCanvas.drawVertices(
                android.graphics.Canvas.VertexMode.TRIANGLE_FAN, v.size, v, 0, null, 0, t.colores, 0, null, 0, 0, pinturaVertices
            )
        } else drawPath(path, t.color.copy(alpha = t.alfa))
        if (t.veta != null) drawLine(
            lerp(t.color, Color.Black, 0.35f).copy(alpha = 0.6f),
            camara.proyectar(t.veta.first), camara.proyectar(t.veta.second), 1.2f
        )
        if (t.juntas != null) drawPath(path, t.juntas.copy(alpha = 0.6f * t.alfa), style = Stroke(width = 1.1f))
        // Superficies lisas: un trazo del mismo color tapa la junta entre baldosas vecinas.
        else if (t.alfa >= 1f && !suave) drawPath(path, t.color, style = Stroke(width = 1.5f))
        if (t.uv != null && escalones <= 0) gamuza.pintar(drawContext.canvas.nativeCanvas, path.asAndroidPath(), t.uv, pts)
    }

    private data class PisoEnPantalla(val tesela: Tesela, val pts: List<Offset>, val caja: Rect, val path: Path)
    private var camaraPiso: Camara? = null
    private var pisoGuardado: List<PisoEnPantalla> = emptyList()

    /** Las baldosas del piso proyectadas, guardadas mientras la cámara no cambie. */
    private fun pisoEnPantalla(camara: Camara): List<PisoEnPantalla> {
        if (camara.igualA(camaraPiso)) return pisoGuardado
        return piso.map { t -> val pts = t.esquinas.map { camara.proyectar(it) }; PisoEnPantalla(t, pts, cajaDe(pts, 2f), caminoDe(t, pts, camara)) }
            .also { pisoGuardado = it; camaraPiso = camara }
    }

    // ---------- Dados tapados por la torre (19/12) ----------
    // Mientras un dado cae por adentro de la torre casi siempre está tapado por las paredes: no se dibuja ni se
    // repinta nada a su alrededor. Se ve solo por las aberturas (ventanas, puerta, troneras, vidrio), por la salida
    // de abajo y por la boca de arriba.

    private val zona get() = modelo.zonaTorre

    /** Altura de la salida: lo más bajo del frente de la torre. Debajo, el interior se ve por la boca. */
    private val alturaSalida: Float by lazy {
        teselas.filter { it.normal.z > 0.9f && it.centro.z > zona[3] - 1f && it.centro.x > zona[0] && it.centro.x < zona[2] }
            .minOfOrNull { t -> t.esquinas.minOf { it.y } } ?: 0f
    }

    /** Altura de la boca de arriba: lo más alto de las paredes de la torre. */
    private val techoTorre: Float by lazy {
        teselas.filter { it.centro.x >= zona[0] - 0.5f && it.centro.x <= zona[2] + 0.5f && it.centro.z >= zona[1] - 0.5f && it.centro.z <= zona[3] + 0.5f }
            .maxOfOrNull { t -> t.esquinas.maxOf { it.y } } ?: Float.MAX_VALUE
    }

    private var camaraAberturas: Camara? = null
    private var aberturasGuardadas: List<Rect> = emptyList()

    /** Por dónde se ve el interior, en pantalla: los huecos de las piezas y lo que no es opaco (el vidrio). */
    private fun aberturas(camara: Camara): List<Rect> {
        if (camara.igualA(camaraAberturas)) return aberturasGuardadas
        val cajas = ArrayList<Rect>()
        for (t in teselas) {
            for (h in t.huecos) cajas += cajaDe(h.map { camara.proyectar(it) }, 2f)
            if (t.alfa < 1f) cajas += cajaDe(t.esquinas.map { camara.proyectar(it) }, 2f)
        }
        return cajas.also { aberturasGuardadas = it; camaraAberturas = camara }
    }

    /** De la cara delantera de la torre (o más adelante) y mirando hacia la cámara. */
    private fun alFrente(centro: Vec3, normal: Vec3) = normal.z > 0.3f && centro.z > zona[3] - 0.8f

    /** Solo el frente de la torre, para su capa guardada: va encima de los dados que caen por adentro. */
    fun dibujarFrente(scope: DrawScope, camara: Camara) = with(scope) {
        dibujables(camara).filter { it.frente }.sortedByDescending { it.profundidad }.forEach { it.dibujar(this) }
    }

    private var camaraVistas: Camara? = null
    private var vistasGuardadas: List<Rect> = emptyList()

    /**
     * Los rectángulos de pantalla por donde se ve el interior de la torre: cada abertura, la salida de abajo y la boca de
     * arriba. Los que se tocan se juntan en uno, así no hay dos que se pisen (nada se pinta dos veces).
     */
    fun vistas(camara: Camara): List<Rect> {
        if (camara.igualA(camaraVistas)) return vistasGuardadas
        val z = zona
        val cajas = ArrayList(aberturas(camara))
        cajas += cajaDe(listOf(Vec3(z[0], 0f, z[3]), Vec3(z[2], 0f, z[3]), Vec3(z[0], alturaSalida, z[3]), Vec3(z[2], alturaSalida, z[3]))
            .map { camara.proyectar(it) }, 4f)
        val boca = listOf(techoTorre, techoTorre - MARGEN_BOCA).flatMap { y ->
            listOf(Vec3(z[0], y, z[1]), Vec3(z[2], y, z[1]), Vec3(z[0], y, z[3]), Vec3(z[2], y, z[3]))
        }
        cajas += cajaDe(boca.map { camara.proyectar(it) }, 4f)
        var juntas: List<Rect> = cajas
        var cambio = true
        while (cambio) {
            cambio = false
            val nuevas = ArrayList<Rect>()
            for (c in juntas) {
                val k = nuevas.indexOfFirst { it.overlaps(c) }
                if (k < 0) nuevas += c
                else { val o = nuevas[k]; nuevas[k] = Rect(minOf(o.left, c.left), minOf(o.top, c.top), maxOf(o.right, c.right), maxOf(o.bottom, c.bottom)); cambio = true }
            }
            juntas = nuevas
        }
        return juntas.also { vistasGuardadas = it; camaraVistas = camara }
    }

    /** El dado está sobre el piso de la torre (adentro de sus paredes): su sombra cae ahí, donde no se ve. */
    fun adentro(posicion: Vec3, radio: Float): Boolean =
        posicion.x - radio > zona[0] && posicion.x + radio < zona[2] && posicion.z - radio > zona[1] && posicion.z + radio < zona[3]

    /**
     * El dado está metido en la torre: sobre su piso y por debajo del borde de arriba. Uno que todavía cae desde lo alto
     * de la pantalla está sobre el piso de la torre pero por encima: se ve entero, no solo por las aberturas (20/12).
     */
    fun porDentro(posicion: Vec3, radio: Float): Boolean = adentro(posicion, radio) && posicion.y + radio <= techoTorre

    /** El dado no se ve: adentro de la torre, entre la salida y la boca, y lejos de toda abertura. */
    fun tapado(camara: Camara, posicion: Vec3, radio: Float, caja: Rect): Boolean =
        adentro(posicion, radio) && posicion.y - radio > alturaSalida && posicion.y + radio < techoTorre - MARGEN_BOCA &&
            aberturas(camara).none { it.overlaps(caja) }

    private var camaraGuardada: Camara? = null
    private var dibujablesGuardados: List<Dibujable> = emptyList()

    /**
     * Las piezas de la torre listas para ordenar con los dados. Mientras la cámara no cambie (toda la caída en la
     * vista general) se reusan: antes se volvían a proyectar todas las baldosas en cada cuadro (19/12).
     */
    fun dibujables(camara: Camara): List<Dibujable> {
        if (camara.igualA(camaraGuardada)) return dibujablesGuardados
        return calcularDibujables(camara).also { dibujablesGuardados = it; camaraGuardada = camara }
    }

    /**
     * Profundidad de una baldosa para el orden del pintor. Una cara de arriba con otra pieza apoyada encima (el canto
     * de una pared con almenas) se ordena por su punta más lejana, no por su centro (21/12): así lo que se apoya queda
     * delante. Con el centro, el tablón de 5 cm del canto de la pared de la bandeja quedaba más cerca de la cámara que
     * la almena que lo pisa y se pintaba encima: la almena se veía hueca. Solo esas caras: con todas las de arriba, el
     * viaje del castillo pasaba de ~120 a ~155 ms de dibujo en el A12.
     */
    private fun profundidadTesela(t: Tesela, camara: Camara): Float {
        val base = if (t.pisada) t.esquinas.maxOf { camara.profundidad(it) } else camara.profundidad(t.centro)
        return base + if (t.interior) 1.5f else 0f
    }

    private fun calcularDibujables(camara: Camara): List<Dibujable> {
        val lista = ArrayList<Dibujable>(teselas.size + contornos.size + adornos.size + 4)
        for (t in teselas) {
            if (((camara.ojo - t.centro) dot t.normal) <= 0f) continue
            val pts = t.esquinas.map { camara.proyectar(it) }
            val path = caminoDe(t, pts, camara)
            lista += Dibujable(profundidadTesela(t, camara), cajaDe(pts, 2f), alFrente(t.centro, t.normal)) { dibujarTesela(t, pts, camara, path) }
        }
        for (c in contornos) {
            if (((camara.ojo - c.centro) dot c.normal) <= 0f) continue
            // Cada tramo, un poco por delante de su cara: así no lo tapan las baldosas de la misma
            // cara que quedan más cerca de la cámara.
            for ((p0, p1) in c.tramos) {
                val o0 = camara.proyectar(p0)
                val o1 = camara.proyectar(p1)
                lista += Dibujable(camara.profundidad((p0 + p1) * 0.5f) - 0.05f, cajaDe(listOf(o0, o1), 2f), alFrente(c.centro, c.normal)) { drawLine(c.color, o0, o1, strokeWidth = 1.2f) }
            }
        }
        for (c in costuras) {
            if (((camara.ojo - c.centro) dot c.normal) <= 0f) continue
            val cajaCostura = cajaDe((c.puntos + c.agujeros).map { camara.proyectar(it) }, camara.tamanoEnPantalla(c.centro, c.grosor) * 2.2f + 2f)
            lista += Dibujable(minOf(camara.profundidad(c.centro), c.pisadas.minOfOrNull { camara.profundidad(it) } ?: Float.MAX_VALUE) - 0.07f, cajaCostura, alFrente(c.centro, c.normal)) {
                val ancho = camara.tamanoEnPantalla(c.centro, c.grosor)
                val lineas = FloatArray(c.puntos.size * 2)
                c.puntos.forEachIndexed { k, p -> val o = camara.proyectar(p); lineas[k * 2] = o.x; lineas[k * 2 + 1] = o.y }
                val lienzo = drawContext.canvas.nativeCanvas
                pinturaHilo.color = c.surco.toArgb()
                // Los agujeros: puntos (trazo redondo de largo cero) más anchos que el hilo.
                pinturaHilo.strokeWidth = ancho * 2.1f
                for (p in c.agujeros) camara.proyectar(p).let { lienzo.drawPoint(it.x, it.y, pinturaHilo) }
                // En la X cada hebra se pinta entera, con su sombra: la segunda diagonal queda siempre por
                // encima de la primera, como en una costura trenzada. El pespunte va de una sola vez.
                val porVez = if (c.agujeros.isEmpty()) lineas.size else 4
                for (desde in lineas.indices step porVez) {
                    val abajo = desde + porVez < lineas.size
                    pinturaHilo.color = c.surco.toArgb()
                    pinturaHilo.strokeWidth = ancho * 1.6f
                    lienzo.drawLines(lineas, desde, porVez, pinturaHilo)
                    pinturaHilo.color = (if (abajo) lerp(c.hilo, c.surco, 0.18f) else c.hilo).toArgb()
                    pinturaHilo.strokeWidth = ancho
                    lienzo.drawLines(lineas, desde, porVez, pinturaHilo)
                }
            }
        }
        for (a in adornos) {
            if (((camara.ojo - a.centro) dot a.normal) <= 0f) continue
            lista += Dibujable(a.puntos.minOf { camara.profundidad(it) } - 0.08f, frente = alFrente(a.centro, a.normal)) { a.dibujar(this, camara) }
        }
        for (l in modelo.ambiente.luces) {
            if (!l.visible) continue
            lista += Dibujable(camara.profundidad(l.posicion) - 0.1f) { dibujarLlama(camara, l.posicion, Color(l.color)) }
        }
        return lista
    }

    /** Llama de vela o antorcha: halo de luz y una lágrima de fuego con el centro claro. */
    private fun DrawScope.dibujarLlama(camara: Camara, p: Vec3, color: Color) {
        val c = camara.proyectar(p)
        val halo = camara.tamanoEnPantalla(p, 2.6f)
        drawCircle(radial(listOf(color.copy(alpha = 0.55f), Color.Transparent), c, halo), halo, c)
        val alto = camara.tamanoEnPantalla(p, 0.75f)
        val ancho = camara.tamanoEnPantalla(p, 0.28f)
        fun lagrima(escala: Float) = Path().apply {
            moveTo(c.x, c.y - alto * escala)
            quadraticTo(c.x + ancho * 1.4f * escala, c.y, c.x, c.y + alto * 0.45f * escala)
            quadraticTo(c.x - ancho * 1.4f * escala, c.y, c.x, c.y - alto * escala)
            close()
        }
        drawPath(lagrima(1f), color)
        drawPath(lagrima(0.55f), lerp(color, Color.White, 0.75f))
    }
}

/**
 * Blanco a propósito. `drawVertices` con colores por vértice y sin shader: en Skia viejo (Android 10–12)
 * los colores se MULTIPLICAN por el color del Paint, que de fábrica es negro → paredes y piso negros
 * (Galaxy A12 de una tester, 02/12). En Android 13+ el color del Paint se ignora; con blanco se ve
 * igual en todas las versiones.
 */
private val pinturaVertices = android.graphics.Paint().apply { color = android.graphics.Color.WHITE }

/** Distancia de la costura al borde del cuero, en cm. */
private const val MARGEN_COSTURA = 0.42f

private val DIRECCIONES = run {
    val x = Vec3(1f, 0f, 0f)
    val y = Vec3(0f, 1f, 0f)
    val z = Vec3(0f, 0f, 1f)
    listOf(Triple(y, x, z), Triple(x, y, z), Triple(x * -1f, y, z), Triple(z, x, y), Triple(z * -1f, x, y))
}
private val LADOS = listOf(-1f to -1f, -1f to 1f, 1f to -1f, 1f to 1f)

/**
 * La parte de [figura] (en el piso) que cae dentro de [borde], una figura convexa: se recorta contra cada
 * lado por turno (Sutherland–Hodgman). Vacía si queda toda afuera.
 */
internal fun recortarEnConvexo(figura: List<Vec3>, borde: List<Vec3>): List<Vec3> {
    val medio = borde.reduce { a, b -> a + b } * (1f / borde.size)
    var resto = figura
    for (k in borde.indices) {
        val a = borde[k]
        val lado = borde[(k + 1) % borde.size] - a
        fun altura(p: Vec3) = lado.x * (p.z - a.z) - lado.z * (p.x - a.x)
        val adentro = if (altura(medio) >= 0f) 1f else -1f
        val salida = ArrayList<Vec3>(resto.size + 1)
        for (i in resto.indices) {
            val p = resto[i]
            val q = resto[(i + 1) % resto.size]
            val hp = altura(p) * adentro
            val hq = altura(q) * adentro
            if (hp >= 0f) salida += p
            if (hp * hq < 0f) salida += p + (q - p) * (hp / (hp - hq))
        }
        resto = salida
        if (resto.size < 3) return emptyList()
    }
    return resto
}

private fun camino(pts: List<Offset>) = Path().apply {
    pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
    close()
}
