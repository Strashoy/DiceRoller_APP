package com.rolesencia.diceroller.fisica.motor

import com.rolesencia.diceroller.fisica.Poliedro
import com.rolesencia.diceroller.fisica.Quat
import com.rolesencia.diceroller.fisica.Vec3
import kotlin.math.sqrt

/** Penetración entre dos poliedros: [normal] apunta de B hacia A (empujar A por ahí los separa). */
class Penetracion(val normal: Vec3, val profundidad: Float)

/**
 * Teorema del eje separador (SAT) para dos poliedros convexos.
 *
 * Dos convexos NO se tocan si existe un eje donde sus proyecciones no se superponen. Para
 * poliedros alcanza con probar: las normales de las caras de A, las de B y los productos
 * cruz de cada dirección de arista de A con cada una de B (el caso arista contra arista,
 * que la prueba "vértice dentro del otro dado" no ve). Si ningún eje los separa, el de menor
 * superposición da la dirección y la profundidad mínimas para separarlos.
 *
 * **Rendimiento (19/12):** con 100 dados se prueban cientos de miles de ejes por segundo. La cuenta
 * se hace con números sueltos, sin crear un vector por eje, y los ejes ya girados de cada dado se
 * reciben hechos ([ejesA], [aristasA]): se calculan una vez por orientación, no una vez por par. Las
 * operaciones son las mismas y en el mismo orden que antes, así que el resultado es idéntico.
 * Una instancia por motor: guarda el mejor eje mientras prueba (no se comparte entre hilos).
 *
 * **Pista:** quien llama puede pasar el eje que separó a este mismo par la vez anterior ([ultimoSeparador]).
 * Los dados se mueven poco de un sub-paso a otro, así que casi siempre los sigue separando y la respuesta
 * sale con un solo eje en vez de cientos. Si ya no los separa, se hace la prueba completa de siempre.
 * El resultado es el mismo: basta un eje separador para que no haya contacto.
 */
class EjeSeparador {
    private var mejor = 0f
    private var mejorX = 0f
    private var mejorY = 0f
    private var mejorZ = 0f
    private var difX = 0f
    private var difY = 0f
    private var difZ = 0f

    /** Código del eje que separó al último par probado (0 si se tocaban): la pista para la próxima vez. */
    var ultimoSeparador = 0
        private set

    fun penetracion(
        posA: Vec3, verticesA: Array<Vec3>, ejesA: Array<Vec3>, aristasA: Array<Vec3>,
        posB: Vec3, verticesB: Array<Vec3>, ejesB: Array<Vec3>, aristasB: Array<Vec3>,
        pista: Int = 0
    ): Penetracion? {
        if (pista != 0 && separaPista(pista, verticesA, ejesA, aristasA, verticesB, ejesB, aristasB)) {
            if (verificarPistas) check(penetracion(posA, verticesA, ejesA, aristasA, posB, verticesB, ejesB, aristasB) == null) {
                "La pista $pista separa, pero la prueba completa encontró contacto"
            }
            ultimoSeparador = pista
            return null
        }
        mejor = Float.MAX_VALUE
        mejorX = 0f; mejorY = 0f; mejorZ = 0f
        difX = posA.x - posB.x; difY = posA.y - posB.y; difZ = posA.z - posB.z
        for ((i, n) in ejesA.withIndex()) if (!probar(n.x, n.y, n.z, 1f, verticesA, verticesB)) { ultimoSeparador = CARA_A + i; return null }
        for ((i, n) in ejesB.withIndex()) if (!probar(n.x, n.y, n.z, 1f, verticesA, verticesB)) { ultimoSeparador = CARA_B + i; return null }
        for ((i, ea) in aristasA.withIndex()) for ((j, eb) in aristasB.withIndex()) {
            // ea cross eb
            if (!probar(ea.y * eb.z - ea.z * eb.y, ea.z * eb.x - ea.x * eb.z, ea.x * eb.y - ea.y * eb.x, 1.05f, verticesA, verticesB)) {
                ultimoSeparador = ARISTAS + i * 256 + j
                return null
            }
        }
        ultimoSeparador = 0
        return Penetracion(Vec3(mejorX, mejorY, mejorZ), mejor)
    }

    /** ¿El eje de código [pista] separa a los dos dados? (Las mismas cuentas que [probar], sin tocar el mejor eje.) */
    private fun separaPista(
        pista: Int, verticesA: Array<Vec3>, ejesA: Array<Vec3>, aristasA: Array<Vec3>,
        verticesB: Array<Vec3>, ejesB: Array<Vec3>, aristasB: Array<Vec3>
    ): Boolean {
        val bx: Float; val by: Float; val bz: Float
        when {
            pista >= ARISTAS -> {
                val i = (pista - ARISTAS) / 256
                val j = (pista - ARISTAS) % 256
                if (i >= aristasA.size || j >= aristasB.size) return false
                val ea = aristasA[i]; val eb = aristasB[j]
                bx = ea.y * eb.z - ea.z * eb.y; by = ea.z * eb.x - ea.x * eb.z; bz = ea.x * eb.y - ea.y * eb.x
            }
            pista >= CARA_B -> { val n = ejesB.getOrNull(pista - CARA_B) ?: return false; bx = n.x; by = n.y; bz = n.z }
            else -> { val n = ejesA.getOrNull(pista - CARA_A) ?: return false; bx = n.x; by = n.y; bz = n.z }
        }
        val l = sqrt(bx * bx + by * by + bz * bz)
        if (l < 1e-4f) return false
        val inv = 1f / l
        val ex = bx * inv
        val ey = by * inv
        val ez = bz * inv
        var minA = Float.MAX_VALUE; var maxA = -Float.MAX_VALUE
        for (v in verticesA) { val d = v.x * ex + v.y * ey + v.z * ez; if (d < minA) minA = d; if (d > maxA) maxA = d }
        var minB = Float.MAX_VALUE; var maxB = -Float.MAX_VALUE
        for (v in verticesB) { val d = v.x * ex + v.y * ey + v.z * ez; if (d < minB) minB = d; if (d > maxB) maxB = d }
        return minOf(maxA - minB, maxB - minA) <= 0f
    }

    private fun probar(bx: Float, by: Float, bz: Float, sesgo: Float, verticesA: Array<Vec3>, verticesB: Array<Vec3>): Boolean {
        val l = sqrt(bx * bx + by * by + bz * bz)
        if (l < 1e-4f) return true
        val inv = 1f / l
        val ex = bx * inv
        val ey = by * inv
        val ez = bz * inv
        var minA = Float.MAX_VALUE; var maxA = -Float.MAX_VALUE
        for (v in verticesA) { val d = v.x * ex + v.y * ey + v.z * ez; if (d < minA) minA = d; if (d > maxA) maxA = d }
        var minB = Float.MAX_VALUE; var maxB = -Float.MAX_VALUE
        for (v in verticesB) { val d = v.x * ex + v.y * ey + v.z * ez; if (d < minB) minB = d; if (d > maxB) maxB = d }
        val superposicion = minOf(maxA - minB, maxB - minA)
        if (superposicion <= 0f) return false            // eje separador: no hay contacto
        // Los ejes arista×arista sólo ganan si son claramente mejores (evita saltos de normal).
        if (superposicion * sesgo < mejor) {
            mejor = superposicion
            if ((difX * ex + difY * ey + difZ * ez) < 0f) { mejorX = -ex; mejorY = -ey; mejorZ = -ez }
            else { mejorX = ex; mejorY = ey; mejorZ = ez }
        }
        return true
    }

    companion object {
        private const val CARA_A = 1
        private const val CARA_B = 1_000
        private const val ARISTAS = 2_000

        /** Solo para pruebas: cada vez que la pista dice "separados", confirma con la prueba completa. */
        @Volatile var verificarPistas = false

        /** Ejes de caras de [poli] girados por [rot] (lo que el motor guarda por dado). */
        fun ejesGirados(poli: Poliedro, rot: Quat): Array<Vec3> = Array(poli.ejesCaras.size) { rot.rotar(poli.ejesCaras[it]) }

        /** Direcciones de arista de [poli] giradas por [rot]. */
        fun aristasGiradas(poli: Poliedro, rot: Quat): Array<Vec3> =
            Array(poli.direccionesAristas.size) { rot.rotar(poli.direccionesAristas[it]) }

        /** Vértice de [vertices] más extremo en la dirección [d]. */
        fun soporte(vertices: Array<Vec3>, d: Vec3): Vec3 {
            var mejor = vertices[0]
            var max = mejor dot d
            for (v in vertices) { val p = v dot d; if (p > max) { max = p; mejor = v } }
            return mejor
        }
    }
}
