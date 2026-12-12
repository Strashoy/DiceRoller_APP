package com.rolesencia.diceroller.ui.mesa3d

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * El revés del cuero (gamuza): pelusa corta y despareja, dibujada por código una sola vez y repetida
 * en mosaico. Es una capa translúcida que se pinta encima del color ya iluminado, así sirve para
 * cualquier tono y no cambia la luz de la escena.
 */
internal class TexturaGamuza {
    private val matriz = Matrix()
    private val shader = BitmapShader(mosaico, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    private val pintura = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).also { it.shader = shader }
    private val origen = FloatArray(8)
    private val destino = FloatArray(8)

    /** Pinta la pelusa sobre [forma]. [uv]: posición en cm de cada esquina de la cara; [pts]: la misma esquina en pantalla. */
    fun pintar(lienzo: Canvas, forma: Path, uv: FloatArray, pts: List<Offset>) {
        for (k in 0..3) {
            origen[k * 2] = uv[k * 2] * PX_POR_CM
            origen[k * 2 + 1] = uv[k * 2 + 1] * PX_POR_CM
            destino[k * 2] = pts[k].x
            destino[k * 2 + 1] = pts[k].y
        }
        if (!matriz.setPolyToPoly(origen, 0, destino, 0, 4)) return
        shader.setLocalMatrix(matriz)
        lienzo.drawPath(forma, pintura)
    }

    companion object {
        private const val LADO = 512
        private const val PX_POR_CM = 85f

        private val mosaico: Bitmap by lazy {
            val azar = Random(7)
            val b = Bitmap.createBitmap(LADO, LADO, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
            fun repetido(x: Float, y: Float, margen: Float, hacer: (Float, Float) -> Unit) {
                for (dx in intArrayOf(-LADO, 0, LADO)) for (dy in intArrayOf(-LADO, 0, LADO)) {
                    val px = x + dx
                    val py = y + dy
                    if (px > -margen && px < LADO + margen && py > -margen && py < LADO + margen) hacer(px, py)
                }
            }
            // Manchas suaves: zonas peinadas para un lado y para el otro.
            repeat(900) {
                val r = 5f + azar.nextFloat() * 15f
                p.color = if (azar.nextBoolean()) Color.argb(6, 255, 235, 205) else Color.argb(9, 25, 10, 0)
                repetido(azar.nextFloat() * LADO, azar.nextFloat() * LADO, r) { x, y -> for (k in 1..4) c.drawCircle(x, y, r * k / 4f, p) }
            }
            // Pelusa: miles de fibras cortas, oscuras y claras.
            repeat(15000) {
                val ang = azar.nextFloat() * 2f * PI.toFloat()
                val largo = 3f + azar.nextFloat() * 9f
                p.strokeWidth = 1f + azar.nextFloat() * 1.6f
                val alfa = 22 + azar.nextInt(48)
                p.color = if (it % 2 == 0) Color.argb(alfa, 30, 12, 0) else Color.argb(alfa * 3 / 4, 255, 226, 180)
                val vx = cos(ang) * largo
                val vy = sin(ang) * largo
                repetido(azar.nextFloat() * LADO, azar.nextFloat() * LADO, 14f) { x, y -> c.drawLine(x, y, x + vx, y + vy, p) }
            }
            b.setHasMipMap(true)
            b
        }
    }
}
