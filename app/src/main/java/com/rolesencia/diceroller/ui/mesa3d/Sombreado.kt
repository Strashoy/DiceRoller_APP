package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.fisica.Vec3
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
        max(0f, normal dot (LUZ + vista).normalizado()).pow(potencia) * (1f - plana)

    fun metal(base: Color, normal: Vec3, vista: Vec3, plana: Float, k: Float = 1f): Color =
        lerp(lerp(Color.Black, base, 0.3f + 0.55f * difusa(normal, k)), Color.White, min(1f, reflejo(normal, vista, 28, plana) * 0.95f))

    fun destelloGema(normal: Vec3, vista: Vec3, plana: Float): Float = reflejo(normal, vista, 40, plana) * 0.55f

    /** Color con que se ve una cara lisa (sin vetas ni destellos de purpurina) de ese estilo. */
    fun tonoCara(estilo: EstiloSkin, base: Color, normal: Vec3, vista: Vec3, plana: Float): Color = when (estilo) {
        EstiloSkin.METALICO -> metal(base, normal, vista, plana)
        EstiloSkin.GEMA -> lerp(lerp(Color.Black, base, luz(normal)), Color.White, destelloGema(normal, vista, plana))
        EstiloSkin.BRILLO_NOCTURNO -> lerp(Color.Black, base, 0.6f + 0.4f * luz(normal))
        else -> lerp(Color.Black, base, luz(normal))
    }
}
