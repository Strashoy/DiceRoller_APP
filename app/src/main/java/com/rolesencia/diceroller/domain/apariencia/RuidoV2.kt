package com.rolesencia.diceroller.domain.apariencia

/**
 * Ruido con semilla del motor SkinV2, portado del Laboratorio de dados (03/12).
 *
 * El laboratorio pinta un dibujo plano y usa ruido 2D. En la app el dado es 3D y el diseño va pegado al
 * dado (decisión de Lucas): el ruido es 3D, se evalúa en el punto del dado, y así una veta o una capa
 * sigue de una cara a la otra y gira con el dado.
 */
object RuidoV2 {
    fun clamp(v: Float, a: Float = 0f, b: Float = 1f): Float = if (v < a) a else if (v > b) b else v
    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    fun smooth(a: Float, b: Float, x: Float): Float {
        val t = clamp((x - a) / (b - a))
        return t * t * (3 - 2 * t)
    }

    /** Piso entero rápido en el bucle caliente (evita `Math.floor(Double)` por cada octava de ruido). */
    private fun piso(v: Float): Int {
        val i = v.toInt()
        return if (v < i) i - 1 else i
    }

    /** Hash entero → 0..1 (el mismo mezclador del laboratorio, con un eje más). */
    fun hash(x: Int, y: Int, z: Int, s: Int): Float {
        var h = x * 374761393 + y * 668265263 + z * 1440662683 + s * 982451653
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h.toLong() and 0xFFFFFFFFL) / 4294967296f
    }

    fun ruido(x: Float, y: Float, z: Float, s: Int): Float {
        val xi = piso(x); val yi = piso(y); val zi = piso(z)
        val fx = x - xi; val fy = y - yi; val fz = z - zi
        val u = fx * fx * (3 - 2 * fx); val v = fy * fy * (3 - 2 * fy); val w = fz * fz * (3 - 2 * fz)
        val a = lerp(lerp(hash(xi, yi, zi, s), hash(xi + 1, yi, zi, s), u), lerp(hash(xi, yi + 1, zi, s), hash(xi + 1, yi + 1, zi, s), u), v)
        val b = lerp(lerp(hash(xi, yi, zi + 1, s), hash(xi + 1, yi, zi + 1, s), u), lerp(hash(xi, yi + 1, zi + 1, s), hash(xi + 1, yi + 1, zi + 1, s), u), v)
        return lerp(a, b, w)
    }

    /** Cuatro octavas, normalizado a 0..1 como `fbm` del laboratorio. */
    fun fbm(x: Float, y: Float, z: Float, s: Int): Float {
        var t = 0f; var a = 0.5f; var f = 1f
        for (o in 0 until 4) {
            t += a * ruido(x * f, y * f, z * f, s + o * 17)
            a *= 0.5f; f *= 2f
        }
        return t / 0.9375f
    }

    /** Generador pseudoaleatorio con semilla (mulberry32, como `rng` del laboratorio). */
    class Azar(semilla: Int) {
        private var a = semilla
        fun siguiente(): Float {
            a += 0x6D2B79F5
            var t = a
            t = (t xor (t ushr 15)) * (t or 1)
            t = t xor (t + (t xor (t ushr 7)) * (t or 61))
            return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) / 4294967296f
        }
    }
}
