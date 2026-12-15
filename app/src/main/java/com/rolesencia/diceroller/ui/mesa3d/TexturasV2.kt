package com.rolesencia.diceroller.ui.mesa3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.compose.runtime.mutableIntStateOf
import com.rolesencia.diceroller.domain.apariencia.CapaExtraV2
import com.rolesencia.diceroller.domain.apariencia.ColorArgb
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.PaletaV2
import com.rolesencia.diceroller.domain.apariencia.ParticulasV2
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.Azar
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.clamp
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.fbm
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.hash
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.lerp
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.ruido
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.smooth
import com.rolesencia.diceroller.domain.apariencia.SkinV2
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.fisica.Poliedro
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Vec3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Marco de una cara en el espacio LOCAL del dado: la textura cubre el cuadrado `centro ± derecha·r ± arriba·r`.
 * [nx], [ny] y [minDot] guardan los semiplanos hacia adentro del polígono convexo de la cara en coordenadas
 * 2D `(du, dv)`: permiten saltear todos los píxeles de las esquinas que `clipPath` recortaría después.
 */
class MarcoCara(
    val centro: Vec3,
    val normal: Vec3,
    val arriba: Vec3,
    val derecha: Vec3,
    val radio: Float,
    val nx: FloatArray,
    val ny: FloatArray,
    val minDot: FloatArray
) {
    /** true si el punto `(du, dv)` cae dentro del polígono de la cara expandido en [margen] unidades locales. */
    fun contiene(du: Float, dv: Float, margen: Float): Boolean {
        for (k in nx.indices) {
            if (du * nx[k] + dv * ny[k] < minDot[k] - margen) return false
        }
        return true
    }
}

/**
 * Destello de purpurina en coordenadas de la textura (píxeles de 0 a la resolución de la cara).
 * [peso] es el destello de su capa (la de la ficha o una capa extra, 15/12).
 */
class Destello(val x: Float, val y: Float, val r: Float, val fase: Float, val peso: Float)

/** Faceta de foil: un triángulo que brilla según la luz, con el foil y el color de brillo de su capa. */
class Faceta(val puntos: FloatArray, val fase: Float, val peso: Float, val brillo: Int)

/** Lo que se pinta de una cara: el cuerpo y las capas que se prenden y apagan con la luz. */
class CaraV2(
    val marco: MarcoCara,
    val cuerpo: Bitmap,
    /** Núcleo de purpurina: se dibuja aparte, sin la translucidez de la resina. */
    val nucleo: Bitmap?,
    /** Dos capas de mica nacarada que se prenden a destiempo. */
    val mica: List<Bitmap>,
    val destellos: List<Destello>,
    val facetas: List<Faceta>
)

/**
 * Genera las texturas SkinV2 de cada cara (port de `texCara` del Laboratorio de dados, 03/12).
 *
 * Optimizaciones aplicadas (05/12, diagnóstico en Samsung A33):
 * 1. **Pool multi-hilo con Corrutinas** (`Dispatchers.Default.limitedParallelism(hilos)`): paraleliza
 *    tanto entre dados como entre las caras de un mismo dado, eliminando la cola de un solo hilo.
 * 2. **Deduplicación por poliedro canónico** (`FATE→D6`, `D100_DECENAS→D10`, `LEGENDARIO→D12`): la textura
 *    no lleva números ni símbolos, así que los dados con idéntica geometría normalizada comparten caché.
 * 3. **Máscara de polígono de cara**: saltea el ruido 3D en las esquinas fuera del polígono (+ margen
 *    para filtrado bilineal y desenfoque), ahorrando ~50 % de los píxeles en caras triangulares (d4, d8, d20).
 * 4. **Resolución adaptativa (`T = 128` en mesa, `T_ICONO = 64` en miniaturas) + solo caras visibles**
 *    para íconos estáticos (`IconoDado3D`): baja la carga en el selector de ~2 s a < 100 ms y sirve de
 *    vista previa instantánea en la mesa mientras se completa `128 px`.
 */
object TexturasV2 {
    const val T = 128
    const val T_ICONO = 64
    private const val ESCALA_VETAS = 0.85f

    val listas = mutableIntStateOf(0)

    private val cache by lazy {
        object : LruCache<String, Array<CaraV2?>>(32 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Array<CaraV2?>) =
                value.sumOf { c ->
                    if (c == null) 0
                    else c.cuerpo.byteCount + (c.nucleo?.byteCount ?: 0) + c.mica.sumOf { it.byteCount }
                }
        }
    }
    private val enCurso = ConcurrentHashMap.newKeySet<String>()
    private val hilos = max(2, min(4, Runtime.getRuntime().availableProcessors() - 1))
    @Suppress("OPT_IN_USAGE")
    private val ambito by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(hilos)) }
    private val principal by lazy { Handler(Looper.getMainLooper()) }

    /** Dados con exactamente la misma geometría normalizada comparten sus texturas en caché. */
    internal fun formaCanonica(tipo: TipoDado): TipoDado = when (tipo) {
        TipoDado.FATE -> TipoDado.D6
        TipoDado.D100_DECENAS -> TipoDado.D10
        TipoDado.LEGENDARIO -> TipoDado.D12
        else -> tipo
    }

    private fun claveCache(id: String, canon: TipoDado, tam: Int): String = "$id|${FichasV2.version}|${canon.name}|$tam"

    /**
     * Las caras listas de ese dado, o null si todavía se están generando (y se encolan en paralelo).
     * - Si [tamano] es [T_ICONO] y ya existe [T] completo en caché, lo reutiliza sin generar otra copia.
     * - Si [tamano] es [T] (mesa 3D) y aún no está listo, devuelve [T_ICONO] como vista previa inmediata
     *   si ya estaba en caché, mientras termina [T] en segundo plano.
     * - [soloCaras] (para íconos estáticos): genera únicamente las caras visibles; si luego se piden otras
     *   caras a la misma resolución, se generan solo las faltantes y se fusionan en caché.
     */
    fun caras(
        id: String,
        ficha: SkinV2,
        tipo: TipoDado,
        tamano: Int = T,
        soloCaras: List<Int>? = null
    ): Array<CaraV2?>? {
        val canon = formaCanonica(tipo)
        val claveFull = claveCache(id, canon, T)
        cache.get(claveFull)?.let { full ->
            if (full.all { it != null }) return full
        }

        val claveObjetivo = claveCache(id, canon, tamano)
        val actual = cache.get(claveObjetivo)
        val indicesPedidos = soloCaras ?: Poliedros.de(canon).caras.indices.toList()
        val faltantes = if (actual == null) indicesPedidos else indicesPedidos.filter { it in actual.indices && actual[it] == null }

        if (faltantes.isEmpty() && actual != null) return actual

        val claveTrabajo = "$claveObjetivo|${faltantes.joinToString(",")}"
        if (enCurso.add(claveTrabajo)) {
            ambito.launch {
                runCatching {
                    val generadas = generarCarasParalelo(ficha, canon, tamano, faltantes)
                    synchronized(cache) {
                        val base = cache.get(claveObjetivo)?.copyOf() ?: arrayOfNulls(Poliedros.de(canon).caras.size)
                        for ((idx, cara) in generadas) base[idx] = cara
                        cache.put(claveObjetivo, base)
                    }
                }
                enCurso.remove(claveTrabajo)
                principal.post { listas.intValue++ }
            }
        }

        // Si pidieron 128 px (mesa) y todavía se está generando, usar 64 px en caché como vista previa sin flash liso.
        if (tamano == T) {
            cache.get(claveCache(id, canon, T_ICONO))?.let { return it }
        }
        return actual
    }

    private val marcosPorTipo = ConcurrentHashMap<TipoDado, List<MarcoCara>>()
    fun marcosDe(tipo: TipoDado): List<MarcoCara> = marcosPorTipo.getOrPut(tipo) { marcos(Poliedros.de(tipo)) }

    fun marcos(poli: Poliedro): List<MarcoCara> = poli.caras.map { cara ->
        val vs = cara.vertices.map { poli.vertices[it] }
        val arriba = direccionArriba(vs, cara.centro)
        val derecha = (arriba cross cara.normal).normalizado()
        val radio = vs.maxOf { (it - cara.centro).longitud }
        val n = vs.size
        val vx = FloatArray(n) { k -> (vs[k] - cara.centro) dot derecha }
        val vy = FloatArray(n) { k -> (vs[k] - cara.centro) dot arriba }
        val nx = FloatArray(n)
        val ny = FloatArray(n)
        val minDot = FloatArray(n)
        for (k in 0 until n) {
            val next = (k + 1) % n
            val ex = vx[next] - vx[k]
            val ey = vy[next] - vy[k]
            val len = sqrt(ex * ex + ey * ey).coerceAtLeast(1e-6f)
            // Normal perpendicular orientada siempre hacia el centro (0, 0) de la cara convexa.
            var ix = -ey / len
            var iy = ex / len
            val dotCentro = (-vx[k]) * ix + (-vy[k]) * iy
            if (dotCentro < 0f) { ix = -ix; iy = -iy }
            nx[k] = ix
            ny[k] = iy
            minDot[k] = vx[k] * ix + vy[k] * iy
        }
        MarcoCara(cara.centro, cara.normal, arriba, derecha, radio, nx, ny, minDot)
    }

    /** Lado del cuadrado de textura de una cara del d20, en radios del dado: la referencia de densidad. */
    private val ladoReferencia: Float by lazy {
        val p = Poliedros.de(TipoDado.D20)
        2f * marcos(p).first().radio / p.radio
    }

    /** Genera todas las caras de un dado de forma síncrona (tests o uso directo). */
    fun generar(f: SkinV2, tipo: TipoDado, tam: Int = T): Array<CaraV2> {
        val canon = formaCanonica(tipo)
        val poli = Poliedros.de(canon)
        val p = PaletaV2(f)
        return marcosDe(canon).mapIndexed { i, m -> generarCara(f, p, poli.radio, i, m, tam) }.toTypedArray()
    }

    private suspend fun generarCarasParalelo(
        f: SkinV2,
        canon: TipoDado,
        tam: Int,
        indices: List<Int>
    ): List<Pair<Int, CaraV2>> {
        val poli = Poliedros.de(canon)
        val p = PaletaV2(f)
        val ms = marcosDe(canon)
        if (indices.size <= 1) {
            return indices.map { i -> i to generarCara(f, p, poli.radio, i, ms[i], tam) }
        }
        return kotlinx.coroutines.coroutineScope {
            indices.map { i ->
                async { i to generarCara(f, p, poli.radio, i, ms[i], tam) }
            }.awaitAll()
        }
    }

    private fun canales(c: Long) = floatArrayOf(ColorArgb.rojo(c).toFloat(), ColorArgb.verde(c).toFloat(), ColorArgb.azul(c).toFloat())
    private fun argb(r: Float, g: Float, b: Float, a: Int = 255): Int =
        (a shl 24) or (clamp(r, 0f, 255f).roundToInt() shl 16) or (clamp(g, 0f, 255f).roundToInt() shl 8) or clamp(b, 0f, 255f).roundToInt()

    private fun generarCara(f: SkinV2, p: PaletaV2, radioDado: Float, idx: Int, m: MarcoCara, tam: Int = T): CaraV2 {
        val cb = f.cuerpo; val v = f.vetas; val pt = f.particulas
        val c = canales(p.cuerpo); val s = canales(p.secundario); val t3 = p.tono3?.let(::canales)
        val seed = f.semilla
        val sc = 2f + (1f - v.escala) * 6f
        val conV = v.cantidad > 0.01f
        val b0 = if (cb.bicolor && idx % 2 == 1) s else c
        val ang = cb.angulo * PI.toFloat(); val dX = sin(ang); val dY = cos(ang)
        val nit = cb.nitidez; val rm = v.remolino
        val nuc = pt.nucleo; val pcN = canales(p.terciario)
        val mk = if (nuc > 0.01f) FloatArray(tam * tam) else null
        val rc = nuc * 0.8f; val lv = 1f - 2f * pt.nivel
        val arc = cb.arcoiris; val hsl = ColorArgb.aHsl(p.cuerpo)
        val conMica = v.nacar > 0.01f && conV
        val micaA = if (conMica) IntArray(tam * tam) else null
        val micaB = if (conMica) IntArray(tam * tam) else null
        val mc = canales(ColorArgb.mezclar(p.secundario, ColorArgb.BLANCO, 0.5f))
        // Capas extra de vetas (15/12): cada una con su color y su semilla, después de las de la ficha.
        val vetasExtra = f.extras.take(CapaExtraV2.MAX).mapIndexedNotNull { n, e ->
            val color = ColorArgb.desdeHex(e.color)
            if (e.tipo != CapaExtraV2.VETAS || e.cantidad <= 0.01f || color == null) null
            else Triple(e, canales(color), CapaExtraV2.semilla(seed, n))
        }
        val baseArgb = argb(b0[0], b0[1], b0[2])
        val px = IntArray(tam * tam) { baseArgb }
        val k3d = 1f / radioDado
        val blurRadio = if (cb.esmerilado > 0.01f) max(1, (cb.esmerilado * 1.4f * tam / 96f).roundToInt()) else 0
        // Margen de seguridad (3 px + radio de blur) fuera del polígono para que el filtrado bilineal y el blur
        // nunca mezclen bordes vacíos dentro de la cara visible.
        val margenPoligono = (3f + blurRadio) * (2f * m.radio / tam)
        val invTam = 1f / tam

        for (y in 0 until tam) {
            val w = (y + 0.5f) * invTam
            val dv = (1f - 2f * w) * m.radio
            val filaOff = y * tam
            for (x in 0 until tam) {
                val u = (x + 0.5f) * invTam
                val du = (2f * u - 1f) * m.radio
                val dentro = m.contiene(du, dv, margenPoligono)
                if (!dentro && mk == null) continue

                // Punto del dado bajo este píxel (local, en radios): X a la derecha, Y arriba, Z hacia afuera.
                val X = (m.centro.x + m.derecha.x * du + m.arriba.x * dv) * k3d
                val Y = (m.centro.y + m.derecha.y * du + m.arriba.y * dv) * k3d
                val Z = (m.centro.z + m.derecha.z * du + m.arriba.z * dv) * k3d
                val px0 = X; val py0 = -Y
                if (!dentro) {
                    // Paridad exacta con el Laboratorio en skins con núcleo (`mk != null`): preserva `mk.sum()` y la densidad de partículas.
                    val dd = sqrt(px0 * px0 + py0 * py0) + (fbm(px0 * 2.2f + 3.1f, py0 * 2.2f + 8.4f, Z * 2.2f, seed + 71) - 0.5f) * 0.25f
                    val sup = lv + (fbm(px0 * 3f + 1.3f, 4.2f, Z * 3f, seed + 73) - 0.5f) * 0.18f
                    mk!![filaOff + x] = smooth(rc + 0.04f, rc - 0.04f, dd) * smooth(sup - 0.03f, sup + 0.03f, py0)
                    continue
                }
                val rr0 = clamp(sqrt(X * X + Y * Y))

                var tt = when (cb.degradadoModo) {
                    "radial" -> rr0.pow(1.3f)
                    "capas" -> { // capas de colada: franjas que cruzan todo el dado, con borde ondulado
                        val a = px0 * dX + py0 * dY; val b = px0 * dY - py0 * dX
                        clamp(0.5f + a * 0.85f + (fbm(b * 1.8f + 5.3f, a * 0.9f + 2.1f, Z * 1.8f, seed + 41) - 0.5f) * 0.8f)
                    }
                    else -> clamp((1f - Y) / 2f)
                }
                if (nit > 0.01f) { // nitidez: el degradado se vuelve franjas
                    val wd = (1f - 0.94f * nit) / (if (t3 != null) 3f else 2f)
                    fun z(c0: Float) = smooth(c0 - wd / 2f, c0 + wd / 2f, tt)
                    tt = lerp(tt, if (t3 != null) (z(1f / 3f) + z(2f / 3f)) / 2f else z(0.5f), min(1f, nit * 1.5f))
                }
                // Coordenadas de las vetas (con remolino: deformación de dominio → humo, tinta en resina).
                var uu = X * ESCALA_VETAS; var ww = -Y * ESCALA_VETAS; var zz = Z * ESCALA_VETAS
                if (rm > 0.01f && conV) {
                    val qx = ruido(uu * 1.6f + 1.7f, ww * 1.6f + 9.2f, zz * 1.6f + 4.4f, seed + 31) - 0.5f
                    val qy = ruido(uu * 1.6f + 8.3f, ww * 1.6f + 2.8f, zz * 1.6f + 6.1f, seed + 37) - 0.5f
                    val qz = ruido(uu * 1.6f + 3.9f, ww * 1.6f + 5.5f, zz * 1.6f + 0.6f, seed + 39) - 0.5f
                    val u2 = uu + rm * 1.4f * (ruido(uu * 1.8f + qx * 3 + 4.1f, ww * 1.8f + qy * 3 + 7.3f, zz * 1.8f + qz * 3 + 2.2f, seed + 43) - 0.5f + qx)
                    val w2 = ww + rm * 1.4f * (ruido(uu * 1.8f + qx * 3 + 1.2f, ww * 1.8f + qy * 3 + 3.4f, zz * 1.8f + qz * 3 + 8.8f, seed + 47) - 0.5f + qy)
                    val z2 = zz + rm * 1.4f * (ruido(uu * 1.8f + qx * 3 + 6.6f, ww * 1.8f + qy * 3 + 0.9f, zz * 1.8f + qz * 3 + 5.1f, seed + 49) - 0.5f + qz)
                    uu = u2; ww = w2; zz = z2
                }

                // Degradado de dos o tres tonos, mezclado con el color de base según `degradado`.
                var gr: Float; var gg: Float; var gb: Float
                if (t3 == null) { gr = lerp(c[0], s[0], tt); gg = lerp(c[1], s[1], tt); gb = lerp(c[2], s[2], tt) }
                else if (tt < 0.5f) { gr = lerp(c[0], s[0], tt * 2); gg = lerp(c[1], s[1], tt * 2); gb = lerp(c[2], s[2], tt * 2) }
                else { gr = lerp(s[0], t3[0], (tt - 0.5f) * 2); gg = lerp(s[1], t3[1], (tt - 0.5f) * 2); gb = lerp(s[2], t3[2], (tt - 0.5f) * 2) }
                var r = lerp(b0[0], gr, cb.degradado); var g = lerp(b0[1], gg, cb.degradado); var b = lerp(b0[2], gb, cb.degradado)

                if (arc > 0.01f) {
                    val ra = ColorArgb.desdeHsl(hsl.h + (tt - 0.5f) * 360f * arc, max(hsl.s, 0.45f), clamp(hsl.l, 0.28f, 0.62f))
                    val k = min(1f, arc * 2f)
                    r = lerp(r, ColorArgb.rojo(ra).toFloat(), k); g = lerp(g, ColorArgb.verde(ra).toFloat(), k); b = lerp(b, ColorArgb.azul(ra).toFloat(), k)
                }
                if (cb.translucidez > 0.02f) { // luz que atraviesa la resina (la tinta oscura la tapa)
                    val dr = 1f - rr0
                    val li = cb.translucidez * 0.38f * dr * dr * (0.2f + 0.8f * max(r, max(g, b)) / 255f)
                    r = lerp(r, 255f, li); g = lerp(g, 255f, li); b = lerp(b, 255f, li)
                }
                val i = filaOff + x
                if (mk != null) { // núcleo de purpurina dentro de la resina, asentado abajo
                    val dd = sqrt(px0 * px0 + py0 * py0) + (fbm(px0 * 2.2f + 3.1f, py0 * 2.2f + 8.4f, Z * 2.2f, seed + 71) - 0.5f) * 0.25f
                    val sup = lv + (fbm(px0 * 3f + 1.3f, 4.2f, Z * 3f, seed + 73) - 0.5f) * 0.18f
                    val mm = smooth(rc + 0.04f, rc - 0.04f, dd) * smooth(sup - 0.03f, sup + 0.03f, py0)
                    mk[i] = mm
                    if (mm > 0.001f) {
                        val gr0 = (hash(x, y, idx, seed + 77) - 0.5f) * 0.7f
                        val hondo = 0.72f + 0.4f * smooth(rc, rc - 0.3f, dd)
                        fun canal(ch: Float) = clamp(ch * hondo + (if (gr0 > 0) (255f - ch) * gr0 else ch * gr0), 0f, 255f)
                        val k = mm * 0.95f
                        r = lerp(r, canal(pcN[0]), k); g = lerp(g, canal(pcN[1]), k); b = lerp(b, canal(pcN[2]), k)
                    }
                }
                if (conV) {
                    var zm = 1f
                    if (v.zona > 0.01f) { // las vetas se juntan en una zona del dado
                        val th = lerp(0.3f, 0.68f, v.zona)
                        zm = lerp(1f, smooth(th - 0.1f, th + 0.1f, fbm(px0 * 1.1f + 6.7f, py0 * 1.1f + 2.9f, Z * 1.1f, seed + 83)), min(1f, v.zona * 3f))
                    }
                    var mv = 0f
                    if (v.turbulencia < 0.98f) {
                        val sn = abs(sin((uu * 1.3f + ww * 0.7f + zz * 0.5f) * sc * 1.6f + fbm(uu * sc, ww * sc, zz * sc, seed) * 7f * (1f - rm * 0.6f)))
                        mv += (1f - v.turbulencia) * (1f - smooth(0f, 0.18f + rm * 0.45f, sn))
                    }
                    if (v.turbulencia > 0.02f) mv += v.turbulencia * smooth(0.42f - rm * 0.1f, 0.8f - rm * 0.15f, fbm(uu * sc * 0.8f + 9.1f, ww * sc * 0.8f + 3.7f, zz * sc * 0.8f + 1.3f, seed + 7))
                    val k = clamp(mv * v.cantidad * 1.25f) * zm
                    r = lerp(r, s[0], k); g = lerp(g, s[1], k); b = lerp(b, s[2], k)
                    if (micaA != null && micaB != null) { // grano de mica dentro de la veta
                        val hh = hash(x, y, idx, seed + 91)
                        val gm = 0.25f + 0.75f * hh * hh
                        val wA = ruido(uu * 2.6f + 0.7f, ww * 2.6f + 5.1f, zz * 2.6f, seed + 93)
                        micaA[i] = argb(mc[0], mc[1], mc[2], (255 * clamp(k * gm * wA * 1.6f)).toInt())
                        micaB[i] = argb(mc[0], mc[1], mc[2], (255 * clamp(k * gm * (1f - wA) * 1.6f)).toInt())
                    }
                    if (t3 != null && v.turbulencia > 0.02f) { // mezcla con el tercer tono
                        val k3 = clamp(v.turbulencia * smooth(0.5f, 0.85f, fbm(uu * sc * 0.7f + 21.3f, ww * sc * 0.7f + 11.9f, zz * sc * 0.7f + 3.3f, seed + 13)) * v.cantidad * 1.2f) * zm
                        r = lerp(r, t3[0], k3); g = lerp(g, t3[1], k3); b = lerp(b, t3[2], k3)
                    }
                }
                for ((e, ce, se) in vetasExtra) {
                    val k = mascaraVetas(X, Y, Z, e, se)
                    r = lerp(r, ce[0], k); g = lerp(g, ce[1], k); b = lerp(b, ce[2], k)
                }
                px[i] = argb(r, g, b)
            }
        }

        val cuerpo = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, tam, 0, 0, tam, tam) }
        val (destellos, facetas) = particulas(f.particulas, p.terciario, seed, cb.translucidez, cuerpo, idx, mk, m.radio / radioDado, tam)
        // Capas extra de partículas (15/12): encima de las de la ficha, sin núcleo.
        f.extras.take(CapaExtraV2.MAX).forEachIndexed { n, e ->
            val color = ColorArgb.desdeHex(e.color) ?: return@forEachIndexed
            if (e.tipo != CapaExtraV2.PARTICULAS) return@forEachIndexed
            val pe = ParticulasV2(cantidad = e.cantidad, forma = e.forma, tamano = e.tamano, destello = e.destello, foil = e.foil)
            val (d2, f2) = particulas(pe, color, CapaExtraV2.semilla(seed, n), cb.translucidez, cuerpo, idx, null, m.radio / radioDado, tam)
            destellos += d2; facetas += f2
        }
        if (blurRadio > 0) desenfocar(cuerpo, blurRadio, tam)

        val nucleo = mk?.let { mask -> // el núcleo es una masa opaca: se copia aparte para dibujarlo sin la translucidez
            val todo = IntArray(tam * tam).also { cuerpo.getPixels(it, 0, tam, 0, 0, tam, tam) }
            for (q in todo.indices) todo[q] = (todo[q] and 0xFFFFFF) or ((255 * mask[q]).toInt() shl 24)
            Bitmap.createBitmap(todo, tam, tam, Bitmap.Config.ARGB_8888)
        }
        val mica = if (micaA != null && micaB != null) listOf(micaA, micaB).map { Bitmap.createBitmap(it, tam, tam, Bitmap.Config.ARGB_8888) } else emptyList()
        return CaraV2(m, cuerpo, nucleo, mica, destellos, facetas)
    }

    /** Esmerilado: el laboratorio desenfoca el cuerpo (`blur(esmerilado × 1,4 px)`); acá, desenfoque de caja en dos pasadas. */
    private fun desenfocar(bmp: Bitmap, r: Int, n: Int) {
        val src = IntArray(n * n).also { bmp.getPixels(it, 0, n, 0, 0, n, n) }
        val tmp = IntArray(n * n)
        fun pasada(de: IntArray, a: IntArray, horizontal: Boolean) {
            for (fila in 0 until n) for (col in 0 until n) {
                var sr = 0; var sg = 0; var sb = 0; var c = 0
                for (d in -r..r) {
                    val k = col + d
                    if (k < 0 || k >= n) continue
                    val px = if (horizontal) de[fila * n + k] else de[k * n + fila]
                    sr += (px shr 16) and 0xFF; sg += (px shr 8) and 0xFF; sb += px and 0xFF; c++
                }
                val i = if (horizontal) fila * n + col else col * n + fila
                a[i] = (de[i] and 0xFF000000.toInt()) or ((sr / c) shl 16) or ((sg / c) shl 8) or (sb / c)
            }
        }
        pasada(src, tmp, true)
        pasada(tmp, src, false)
        bmp.setPixels(src, 0, n, 0, 0, n, n)
    }

    /**
     * Vetas de una capa extra (15/12): la misma cuenta que las de la ficha (remolino, zona, vetas finas o
     * nubes), con sus perillas y su semilla. Devuelve cuánto tiñe ese punto (0..1).
     */
    private fun mascaraVetas(X: Float, Y: Float, Z: Float, e: CapaExtraV2, seed: Int): Float {
        val px0 = X; val py0 = -Y
        val sc = 2f + (1f - e.escala) * 6f
        val rm = e.remolino
        var uu = X * ESCALA_VETAS; var ww = -Y * ESCALA_VETAS; var zz = Z * ESCALA_VETAS
        if (rm > 0.01f) {
            val qx = ruido(uu * 1.6f + 1.7f, ww * 1.6f + 9.2f, zz * 1.6f + 4.4f, seed + 31) - 0.5f
            val qy = ruido(uu * 1.6f + 8.3f, ww * 1.6f + 2.8f, zz * 1.6f + 6.1f, seed + 37) - 0.5f
            val qz = ruido(uu * 1.6f + 3.9f, ww * 1.6f + 5.5f, zz * 1.6f + 0.6f, seed + 39) - 0.5f
            val u2 = uu + rm * 1.4f * (ruido(uu * 1.8f + qx * 3 + 4.1f, ww * 1.8f + qy * 3 + 7.3f, zz * 1.8f + qz * 3 + 2.2f, seed + 43) - 0.5f + qx)
            val w2 = ww + rm * 1.4f * (ruido(uu * 1.8f + qx * 3 + 1.2f, ww * 1.8f + qy * 3 + 3.4f, zz * 1.8f + qz * 3 + 8.8f, seed + 47) - 0.5f + qy)
            val z2 = zz + rm * 1.4f * (ruido(uu * 1.8f + qx * 3 + 6.6f, ww * 1.8f + qy * 3 + 0.9f, zz * 1.8f + qz * 3 + 5.1f, seed + 49) - 0.5f + qz)
            uu = u2; ww = w2; zz = z2
        }
        var zm = 1f
        if (e.zona > 0.01f) {
            val th = lerp(0.3f, 0.68f, e.zona)
            zm = lerp(1f, smooth(th - 0.1f, th + 0.1f, fbm(px0 * 1.1f + 6.7f, py0 * 1.1f + 2.9f, Z * 1.1f, seed + 83)), min(1f, e.zona * 3f))
        }
        var mv = 0f
        if (e.turbulencia < 0.98f) {
            val sn = abs(sin((uu * 1.3f + ww * 0.7f + zz * 0.5f) * sc * 1.6f + fbm(uu * sc, ww * sc, zz * sc, seed) * 7f * (1f - rm * 0.6f)))
            mv += (1f - e.turbulencia) * (1f - smooth(0f, 0.18f + rm * 0.45f, sn))
        }
        if (e.turbulencia > 0.02f) mv += e.turbulencia * smooth(0.42f - rm * 0.1f, 0.8f - rm * 0.15f, fbm(uu * sc * 0.8f + 9.1f, ww * sc * 0.8f + 3.7f, zz * sc * 0.8f + 1.3f, seed + 7))
        return clamp(mv * e.cantidad * 1.25f) * zm
    }

    /** Purpurina, splatter y foil de una capa ([pt] con su [color] y su [semilla]) sobre el [lienzo]. */
    private fun particulas(
        pt: ParticulasV2, color: Long, semilla: Int, translucidez: Float,
        lienzo: Bitmap, idx: Int, mk: FloatArray?, radioCara: Float, tam: Int
    ): Pair<MutableList<Destello>, MutableList<Faceta>> {
        if (pt.cantidad <= 0.01f) return mutableListOf<Destello>() to mutableListOf()
        val g = Canvas(lienzo)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Azar(semilla * 7 + 3 + idx * 131)
        val fo = pt.foil; val fz = pt.forma
        val pc = canales(color)
        val brilloFoil = ColorArgb.mezclar(color, ColorArgb.BLANCO, 0.45f).toInt()
        // La misma densidad física en todos los dados: más partículas en las caras grandes, del mismo tamaño real.
        val lado = 2f * radioCara
        val area = (lado / ladoReferencia).pow(2)
        val n = pt.cantidad * lerp(170f, 22f, fz) * area
        val rBase = lerp(lerp(0.45f, 1.4f, pt.tamano), lerp(1.8f, 8f, pt.tamano), fz) * (tam / 96f) * (ladoReferencia / lado)
        val frac = if (mk != null) max(0.12f, mk.sum() / (tam * tam)) else 1f
        val total = (n * lerp(1f, 0.22f, fo) / frac).roundToInt()
        val destellos = mutableListOf<Destello>(); val facetas = mutableListOf<Faceta>()
        val camino = Path()
        fun tono(t: Float) = argb(
            pc[0] + (if (t > 0) (255 - pc[0]) * t else pc[0] * t),
            pc[1] + (if (t > 0) (255 - pc[1]) * t else pc[1] * t),
            pc[2] + (if (t > 0) (255 - pc[2]) * t else pc[2] * t)
        )
        fun mancha(x: Float, y: Float, r: Float, irr: Float) {
            val k = if (irr < 0.25f) 6 else 11
            val giro = rnd.siguiente() * 6.283f
            camino.reset()
            for (i in 0 until k) {
                val a = giro + i / k.toFloat() * 6.283f
                val rad = r * (1f + (rnd.siguiente() - 0.5f) * 1.3f * irr)
                val qx = x + cos(a) * rad; val qy = y + sin(a) * rad
                if (i == 0) camino.moveTo(qx, qy) else camino.lineTo(qx, qy)
            }
            camino.close()
            g.drawPath(camino, pintura)
        }
        repeat(total) {
            val x = rnd.siguiente() * tam; val y = rnd.siguiente() * tam
            if (mk != null && mk[min(tam - 1, y.toInt()) * tam + min(tam - 1, x.toInt())] < 0.5f) return@repeat
            val rr = rBase * (0.6f + rnd.siguiente() * 0.8f)
            val luz = (rnd.siguiente() - 0.5f) * 0.5f * (1f - fz)
            if (fo > 0.02f && rnd.siguiente() < 0.35f + 0.65f * fo) { // foil: lámina arrugada con facetas de distinta luz
                val rf = rr * lerp(1.3f, 3.2f, fo) * (0.6f + pt.tamano * 0.7f)
                val kk = 5 + floor(rnd.siguiente() * 3).toInt()
                val giro = rnd.siguiente() * 6.283f
                val pts = List(kk) { i ->
                    val a = giro + i / kk.toFloat() * 6.283f + (rnd.siguiente() - 0.5f) * 0.6f
                    val rad = rf * (0.55f + rnd.siguiente() * 0.75f)
                    floatArrayOf(x + cos(a) * rad, y + sin(a) * rad)
                }
                pintura.style = Paint.Style.FILL
                for (i in 0 until kk) {
                    val a = pts[i]; val b = pts[(i + 1) % kk]
                    pintura.color = tono((rnd.siguiente() - 0.5f) * 0.7f)
                    pintura.alpha = (255 * 0.88f * (1f - translucidez * 0.35f)).toInt()
                    camino.reset(); camino.moveTo(x, y); camino.lineTo(a[0], a[1]); camino.lineTo(b[0], b[1]); camino.close()
                    g.drawPath(camino, pintura)
                    facetas += Faceta(floatArrayOf(x, y, a[0], a[1], b[0], b[1]), rnd.siguiente() * 6.283f, fo, brilloFoil)
                }
                pintura.style = Paint.Style.STROKE; pintura.strokeWidth = 0.5f
                pintura.color = argb(pc[0] * 0.55f, pc[1] * 0.55f, pc[2] * 0.55f)
                camino.reset(); pts.forEachIndexed { i, q -> if (i == 0) camino.moveTo(q[0], q[1]) else camino.lineTo(q[0], q[1]) }; camino.close()
                g.drawPath(camino, pintura)
                pintura.style = Paint.Style.FILL
                return@repeat
            }
            pintura.style = Paint.Style.FILL
            pintura.color = tono(luz)
            mancha(x, y, rr, fz)
            val satelites = (fz * fz * 4 * rnd.siguiente()).roundToInt()
            repeat(satelites) {
                val a = rnd.siguiente() * 6.283f; val d = rr * (1.3f + rnd.siguiente() * 1.6f)
                mancha(x + cos(a) * d, y + sin(a) * d, rr * (0.15f + rnd.siguiente() * 0.3f), fz * 0.5f)
            }
            if (fz < 0.6f) destellos += Destello(x, y, rr, rnd.siguiente() * 6.283f, pt.destello)
        }
        return destellos to facetas
    }
}
