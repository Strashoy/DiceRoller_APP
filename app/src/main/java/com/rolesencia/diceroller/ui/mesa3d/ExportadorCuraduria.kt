package com.rolesencia.diceroller.ui.mesa3d

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.pro.ReglasPro
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Quat
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.DadoVisual
import com.rolesencia.diceroller.ui.skins.nombreVisible
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Solo debug (05/12): dibuja cada skin con el pintor de la app para la página de curaduría del Grimorio.
 * Por skin: `<id>-set.png` (d4 a d20 en fila) y `<id>-giro.png` (el d20 girando, 16 cuadros en fila).
 * Más `indice.json` con id, nombre, categoría, estilo y si usa algo Pro.
 * Se pide con `adb shell am start -n <paquete>/com.rolesencia.diceroller.MainActivity --ez exportar_curaduria true`
 * y queda en `Android/data/<paquete>/files/curaduria/`.
 */
object ExportadorCuraduria {

    private const val LADO_SET = 128
    private const val LADO_GIRO = 160
    private const val CUADROS = 16
    private val SET = listOf(TipoDado.D4, TipoDado.D6, TipoDado.D8, TipoDado.D10, TipoDado.D12, TipoDado.D20)

    fun exportar(contexto: Context) {
        val carpeta = File(contexto.getExternalFilesDir(null), "curaduria").apply { deleteRecursively(); mkdirs() }
        val pintor = PintorDados(SimbolosLegendarios(contexto))
        val skins = CatalogoSkins.predefinidas + FichasV2.laboratorio
        val indice = JSONArray()
        skins.forEach { skin ->
            esperarTexturas(skin)
            guardar(fila(pintor, skin), File(carpeta, "${skin.id}-set.png"))
            guardar(giro(pintor, skin), File(carpeta, "${skin.id}-giro.png"))
            indice.put(JSONObject().apply {
                put("id", skin.id)
                put("nombre", skin.nombreVisible(contexto))
                put("categoria", skin.categoria.name)
                put("estilo", skin.estilo.name)
                put("tipografia", skin.tipografia.name)
                put("usaAlgoPro", ReglasPro.usaAlgoPro(skin))
                put("ficha", FichasV2.de(skin.id) != null)
            })
        }
        File(carpeta, "indice.json").writeText(indice.toString(1))
        Log.i("Curaduria", "listo: ${skins.size} skins en $carpeta")
    }

    /**
     * Las skins del laboratorio (SkinV2) generan sus texturas en segundo plano y, mientras tanto, la
     * mesa las dibuja lisas. Al exportar se espera a que estén listas (10/12): si no, la página de
     * curaduría mostraba sólo el color del cuerpo, sin vetas, capas, purpurina ni foil.
     */
    private fun esperarTexturas(skin: SkinDado) {
        val ficha = FichasV2.de(skin.id) ?: return
        SET.forEach { tipo ->
            repeat(1200) {
                val caras = TexturasV2.caras(skin.id, ficha, tipo)
                if (caras != null && caras.all { it != null }) return@forEach
                Thread.sleep(50)
            }
            Log.w("Curaduria", "texturas sin terminar: ${skin.id} ${tipo.name}")
        }
    }

    private fun fila(pintor: PintorDados, skin: SkinDado): Bitmap {
        val bmp = Bitmap.createBitmap(LADO_SET * SET.size, LADO_SET, Bitmap.Config.ARGB_8888)
        val lienzo = android.graphics.Canvas(bmp)
        SET.forEachIndexed { i, tipo ->
            val celda = dibujar(pintor, skin, tipo, orientacionIcono(tipo), LADO_SET, null)
            lienzo.drawBitmap(celda, (i * LADO_SET).toFloat(), 0f, null)
            celda.recycle()
        }
        return bmp
    }

    private fun giro(pintor: PintorDados, skin: SkinDado): Bitmap {
        val base = orientacionIcono(TipoDado.D20)
        val orientaciones = (0 until CUADROS).map { k ->
            (Quat.desdeEjeAngulo(Vec3.ARRIBA, (2 * Math.PI * k / CUADROS).toFloat()) * base).normalizado()
        }
        // La cámara se ajusta a todos los cuadros juntos, para que el dado no cambie de tamaño al girar.
        val todos = orientaciones.flatMap { q -> Poliedros.de(TipoDado.D20).vertices.map { q.rotar(it) } }
        val bmp = Bitmap.createBitmap(LADO_GIRO * CUADROS, LADO_GIRO, Bitmap.Config.ARGB_8888)
        val lienzo = android.graphics.Canvas(bmp)
        orientaciones.forEachIndexed { i, q ->
            val celda = dibujar(pintor, skin, TipoDado.D20, q, LADO_GIRO, todos)
            lienzo.drawBitmap(celda, (i * LADO_GIRO).toFloat(), 0f, null)
            celda.recycle()
        }
        return bmp
    }

    private fun dibujar(pintor: PintorDados, skin: SkinDado, tipo: TipoDado, q: Quat, lado: Int, encuadre: List<Vec3>?): Bitmap {
        val bmp = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
        val dado = DadoVisual(DadoEnMesa(-1, tipo, RolDado.NORMAL, skin), Vec3.CERO, q, enReposo = true)
        val vertices = encuadre ?: Poliedros.de(tipo).vertices.map { q.rotar(it) }
        val l = lado.toFloat()
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(android.graphics.Canvas(bmp)), Size(l, l)) {
            val camara = Camara(Vec3(0f, 6f, 5f), Vec3.CERO)
            camara.ajustar(vertices, l, l, margen = l * 0.06f)
            pintor.dibujarDado(this, camara, dado, destacado = false)
        }
        return bmp
    }

    private fun guardar(bmp: Bitmap, archivo: File) {
        archivo.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
    }
}
