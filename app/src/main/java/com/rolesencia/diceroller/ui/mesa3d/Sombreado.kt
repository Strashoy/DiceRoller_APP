package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.fisica.Vec3
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Iluminación de una cara, separada del dibujo para poder probarla.
 *
 * Sólo los **reflejos** (metal y gema) dependen de la cámara: la luz difusa está fija al mundo.
 * [plana] (0..1) apaga esos reflejos en las caras de arriba durante la toma cenital, para que la
 * cara superior se vea igual que en la vista general.
 */
internal object Sombreado {
    /**
     * Luz difusa, 0..1. [k] es la escala del dado (ver [escalaLuz]): lleva su cara más iluminada al 100 %.
     */
    fun difusa(normal: Vec3, k: Float = 1f): Float = min(1f, max(0f, normal dot LUZ) * k)

    fun luz(normal: Vec3, k: Float = 1f): Float = 0.42f + 0.58f * difusa(normal, k)

    /**
     * Cada dado tiene al menos una cara que recibe la luz de lleno (decisión de Lucas, 04/12): la escala
     * divide por la luz de la cara visible más iluminada, así esa queda al 100 % y las demás bajan en
     * proporción (conservan el volumen). Entre 1 y 3, para no inventar luz en una cara casi de espaldas.
     */
    fun escalaLuz(normalesVisibles: List<Vec3>): Float {
        val maxima = normalesVisibles.maxOfOrNull { max(0f, it dot LUZ) } ?: return 1f
        return (1f / maxima.coerceAtLeast(1e-3f)).coerceIn(1f, 3f)
    }

    /** Reflejo especular (Blinn-Phong) visto desde [vista]; [potencia] más alta = reflejo más chico. */
    fun reflejo(normal: Vec3, vista: Vec3, potencia: Int, plana: Float): Float =
        max(0f, normal dot (LUZ + vistaCenital(vista, plana)).normalizado()).pow(potencia)

    /**
     * Metal pulido (Lucas, 15/12, opción B): en vez de un color plano con un reflejo que casi nunca
     * aparecía, el metal refleja un ambiente de estudio: la luz grande ([LUZ]), un cielo claro, la franja
     * del horizonte y la mesa abajo. El reflejo se tiñe del color del metal y solo lo más fuerte se va a
     * blanco. La mesa refleja un tono medio, así la tinta oscura se sigue leyendo en las caras oscuras.
     * Mismos números en el laboratorio (OUTPUTS/2026-11-28-laboratorio-dados.html, `ambienteMetal`).
     */
    fun ambienteMetal(r: Vec3): Float {
        val sol = max(0f, r dot LUZ).pow(10) * 1.5f
        val cielo = if (r.y > 0f) 0.45f + 0.4f * r.y.pow(0.6f) else 0f
        val d = (r.y - 0.08f) / 0.09f
        val horizonte = exp(-d * d) * 0.75f
        val mesa = if (r.y <= 0f) 0.42f else 0f
        return sol + cielo + horizonte + mesa
    }

    private fun reflejar(normal: Vec3, vista: Vec3): Vec3 = (normal * (2f * (normal dot vista)) - vista).normalizado()

    /**
     * Desde dónde mira la vista general de la mesa (cámara de la torre, `(0, 30, mz + 26)`), como dirección.
     * En la toma cenital ([plana]) los reflejos se calculan desde acá y no desde arriba (Lucas, 15/12): así
     * el dado conserva el brillo que tenía al frenar, en vez de apagarse y verse oscuro. Mirando a plomo
     * con la luz arriba los reflejos aclaraban la cara hasta el gris; desde la vista general no pasa.
     */
    private val VISTA_GENERAL = Vec3(0f, 30f, 35f).normalizado()

    /** La vista real, que pasa a [VISTA_GENERAL] a medida que la toma se vuelve cenital. */
    fun vistaCenital(vista: Vec3, plana: Float): Vec3 =
        if (plana <= 0f) vista else (vista * (1f - plana) + VISTA_GENERAL * plana).normalizado()

    private fun metalPulido(base: Color, normal: Vec3, vista: Vec3, dif: Float): Color {
        val e = ambienteMetal(reflejar(normal, vista))
        val t = min(1.05f, e)
        val tinte = Color(
            (base.red * t + 0.06f * dif).coerceIn(0f, 1f),
            (base.green * t + 0.06f * dif).coerceIn(0f, 1f),
            (base.blue * t + 0.06f * dif).coerceIn(0f, 1f)
        )
        return lerp(tinte, Color.White, ((e - 1.05f) * 0.7f).coerceIn(0f, 1f))
    }

    /** Tono de la cara entera, mirado desde su centro. */
    @Suppress("UNUSED_PARAMETER")
    fun metal(base: Color, normal: Vec3, vista: Vec3, plana: Float, k: Float = 1f): Color =
        metalPulido(base, normal, vistaCenital(vista, plana), max(0f, normal dot LUZ))

    /**
     * Tono de la cara en uno de sus vértices: la normal se inclina hacia el vértice (55 % cara, 45 %
     * vértice), así la cara tiene un degradado adentro como un metal real. En la toma cenital se mira
     * desde la vista general ([vistaCenital]).
     */
    @Suppress("UNUSED_PARAMETER")
    fun metalVertice(base: Color, normalCara: Vec3, vertice: Vec3, centroDado: Vec3, ojo: Vec3, plana: Float, k: Float): Color {
        val n = (normalCara * 0.55f + (vertice - centroDado).normalizado() * 0.45f).normalizado()
        return metalPulido(base, n, vistaCenital((ojo - vertice).normalizado(), plana), max(0f, normalCara dot LUZ))
    }

    /** Cuánta luz refleja la cara en ese vértice (para ubicar el destello en su punto más claro). */
    fun reflejoVertice(normalCara: Vec3, vertice: Vec3, centroDado: Vec3, ojo: Vec3, plana: Float = 0f): Float {
        val n = (normalCara * 0.55f + (vertice - centroDado).normalizado() * 0.45f).normalizado()
        return ambienteMetal(reflejar(n, vistaCenital((ojo - vertice).normalizado(), plana)))
    }

    /** Filo pulido: cuánto mira a la luz el bisel de la arista [a]–[b] (0..1). */
    fun filoMetal(a: Vec3, b: Vec3, centroDado: Vec3, ojo: Vec3, plana: Float): Float {
        val medio = (a + b) * 0.5f
        val r = reflejar((medio - centroDado).normalizado(), vistaCenital((ojo - medio).normalizado(), plana))
        return max(0f, r dot LUZ).pow(6)
    }

    /** Destello del metal: la cara que pasa por la luz (0..1). En la cenital, el mismo que en la vista general. */
    fun destelloMetal(normal: Vec3, vista: Vec3, plana: Float): Float = reflejo(normal, vista, 12, plana)

    fun destelloGema(normal: Vec3, vista: Vec3, plana: Float): Float = reflejo(normal, vista, 40, plana) * 0.55f

    /** Color con que se ve una cara lisa (sin vetas ni destellos de purpurina) de ese estilo. */
    fun tonoCara(estilo: EstiloSkin, base: Color, normal: Vec3, vista: Vec3, plana: Float): Color = when (estilo) {
        EstiloSkin.METALICO -> metal(base, normal, vista, plana)
        EstiloSkin.GEMA -> lerp(lerp(Color.Black, base, luz(normal)), Color.White, destelloGema(normal, vista, plana))
        EstiloSkin.BRILLO_NOCTURNO -> lerp(Color.Black, base, 0.6f + 0.4f * luz(normal))
        else -> lerp(Color.Black, base, luz(normal))
    }
}
