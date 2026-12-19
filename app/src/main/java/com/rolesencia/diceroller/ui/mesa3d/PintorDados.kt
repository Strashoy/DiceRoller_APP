package com.rolesencia.diceroller.ui.mesa3d

import androidx.compose.ui.geometry.Rect

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.sistemas.SimboloLegendario
import com.rolesencia.diceroller.fisica.Cara
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.DadoVisual
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Dibuja un dado en 3D con su skin: cara por cara, de las visibles (o también las de atrás, si es
 * una gema translúcida), con el estilo, la iluminación y la tipografía de la skin.
 */
class PintorDados(private val simbolos: SimbolosLegendarios? = null) {
    private companion object { const val ANCHO_DE_REFERENCIA = 1080f }

    private val pintura = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 70f }
    private val pinturaImagen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val matriz = Matrix()
    private val origen = floatArrayOf(-50f, -50f, 50f, -50f, 50f, 50f, -50f, 50f)
    private val destino = FloatArray(8)
    private val pintorV2 = PintorV2(simbolos)
    /** Tinta y borde de cada dado ([SkinDado.tintaDelDado]), por skin, ambiente y tipo: se calculan una vez, no en cada cara. */
    private val numerosPorDado = HashMap<Triple<SkinDado, String, TipoDado>, Pair<Long, Long?>>()

    private fun numerosDe(skin: SkinDado, tipo: TipoDado): Pair<Long, Long?> =
        numerosPorDado.getOrPut(Triple(skin, CatalogoSkins.ambienteActivo, tipo)) { skin.tintaDelDado(tipo) to skin.contornoDelDado(tipo) }

    /**
     * Sombra con la forma del dado (04/12, decisión de Lucas): cada vértice se proyecta al piso siguiendo
     * la luz de las caras ([LUZ]) y se rellena el contorno. Así un d4 tira una sombra triangular y todas
     * caen hacia el mismo lado, el contrario a la luz. Un solo tono, sin borde (Lucas, 04/12).
     */
    /** Rectángulo de pantalla que puede pintar la sombra de [dado] (con un margen por el suavizado). */
    fun cajaSombra(camara: Camara, dado: DadoVisual): Rect {
        val q = dado.orientacion
        return cajaDe(Poliedros.de(dado.dado.tipo).vertices.map { v ->
            val p = dado.posicion + q.rotar(v)
            val t = max(0f, p.y) / LUZ.y
            camara.proyectar(Vec3(p.x - LUZ.x * t, 0f, p.z - LUZ.z * t))
        }, 3f)
    }

    /** Rectángulo de pantalla que puede pintar [dado]: su contorno más el ancho de aristas, brillos y resaltado. */
    fun cajaDado(camara: Camara, dado: DadoVisual): Rect {
        val poli = Poliedros.de(dado.dado.tipo)
        val q = dado.orientacion
        val margen = camara.tamanoEnPantalla(dado.posicion, poli.radio * 0.35f) + 8f
        return cajaDe(poli.vertices.map { camara.proyectar(dado.posicion + q.rotar(it)) }, margen)
    }

    fun dibujarSombra(scope: DrawScope, camara: Camara, dado: DadoVisual) {
        val poli = Poliedros.de(dado.dado.tipo)
        val altura = dado.posicion.y
        val q = dado.orientacion
        val puntos = poli.vertices.map { v ->
            val p = dado.posicion + q.rotar(v)
            val t = max(0f, p.y) / LUZ.y
            camara.proyectar(Vec3(p.x - LUZ.x * t, 0f, p.z - LUZ.z * t))
        }
        val contorno = envolvente(puntos)
        if (contorno.size < 3) return
        val path = Path().apply {
            contorno.forEachIndexed { k, o -> if (k == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            close()
        }
        val alfa = (0.45f * (1f - altura / 25f)).coerceIn(0.05f, 0.45f) *
            if (dado.dado.skin.estilo == EstiloSkin.GEMA || (FichasV2.de(dado.dado.skin.id)?.cuerpo?.translucidez ?: 0f) > 0.3f) 0.6f else 1f
        scope.drawPath(path, Color.Black.copy(alpha = alfa * 0.75f))
    }

    /**
     * Los anchos de línea están pensados para una pantalla de teléfono (~1080 px o más). En una imagen
     * más chica (el GIF de 400 px) pesarían tres veces más en proporción: se achican con el ancho,
     * sin pasar de 1 (en pantalla no cambia nada) ni bajar de 0,45.
     */
    internal fun escalaTrazo(anchoImagen: Float): Float = (anchoImagen / ANCHO_DE_REFERENCIA).coerceIn(0.45f, 1f)

    /** Trazo de unión y extremos redondeados: en las esquinas agudas el pico se come el contorno vecino ("puntas triples"). */
    private fun trazo(ancho: Float) = Stroke(width = ancho, join = StrokeJoin.Round, cap = StrokeCap.Round)

    fun dibujarDado(
        scope: DrawScope, camara: Camara, dado: DadoVisual, destacado: Boolean,
        acento: Color = Color(0xFFFFD700), esIcono: Boolean = false, estatico: Boolean = false
    ) {
        // SkinV2 (03/12): si la skin tiene ficha del laboratorio, la dibuja el motor nuevo.
        FichasV2.de(dado.dado.skin.id)?.let { ficha ->
            pintorV2.dibujar(scope, camara, dado, dado.dado.skin.id, ficha, destacado, acento, escalaTrazo(scope.size.width), esIcono, estatico)
            return
        }
        val tipo = dado.dado.tipo
        val legendario = tipo == TipoDado.LEGENDARIO
        val skin = dado.dado.skin
        val estilo = skin.estilo
        val poli = Poliedros.de(tipo)
        val q = dado.orientacion
        val mundo = poli.vertices.map { dado.posicion + q.rotar(it) }
        val pantalla = mundo.map { camara.proyectar(it) }
        val especial = dado.dado.rol == RolDado.ESPECIAL
        val borde = if (destacado) acento else colorBorde(dado.dado).copy(alpha = if (especial) 1f else 0.85f)
        val e = escalaTrazo(scope.size.width)
        val anchoBorde = (if (destacado) 3f else if (especial) 2.4f else 1.3f) * e

        fun camino(cara: Cara) = Path().apply {
            cara.vertices.forEachIndexed { k, v -> if (k == 0) moveTo(pantalla[v].x, pantalla[v].y) else lineTo(pantalla[v].x, pantalla[v].y) }
            close()
        }
        fun colorBase(i: Int, cara: Cara): Long =
            skin.colorCara(tipo, i, cara.normal.y)

        // Gema: primero las caras de atrás, oscuras y translúcidas: se ven a través del dado.
        if (estilo == EstiloSkin.GEMA) {
            poli.caras.forEachIndexed { i, cara ->
                val normal = q.rotar(cara.normal)
                val centro = dado.posicion + q.rotar(cara.centro)
                if (((camara.ojo - centro) dot normal) > 0f) return@forEachIndexed
                val path = camino(cara)
                scope.drawPath(path, lerp(Color.Black, Color(colorBase(i, cara)), 0.4f).copy(alpha = 0.6f))
                scope.drawPath(path, borde.copy(alpha = 0.3f), style = trazo(1f * e))
            }
        }

        val k = Sombreado.escalaLuz(poli.caras.map { q.rotar(it.normal) }.filterIndexed { i, n ->
            ((camara.ojo - (dado.posicion + q.rotar(poli.caras[i].centro))) dot n) > 0f
        })
        poli.caras.forEachIndexed { i, cara ->
            val normal = q.rotar(cara.normal)
            val centro = dado.posicion + q.rotar(cara.centro)
            if (((camara.ojo - centro) dot normal) <= 0f) return@forEachIndexed   // cara de espaldas
            dibujarCara(scope, camara, dado, poli.radio, poli.inradio, cara, i, normal, centro, mundo, pantalla,
                camino(cara), colorBase(i, cara), estilo, legendario, borde, anchoBorde, destacado, k)
        }
        if (estilo == EstiloSkin.METALICO && !destacado) MetalPulido.destello(scope, camara, dado, poli, mundo, pantalla, 1f, e)
    }

    private fun dibujarCara(
        scope: DrawScope, camara: Camara, dado: DadoVisual, radioDado: Float, inradio: Float, cara: Cara, i: Int,
        normal: Vec3, centro: Vec3, mundo: List<Vec3>, pantalla: List<Offset>, path: Path, baseLong: Long,
        estilo: EstiloSkin, legendario: Boolean, borde: Color, anchoBorde: Float, destacado: Boolean, k: Float
    ) {
        val tipo = dado.dado.tipo
        val skin = dado.dado.skin
        val dorado = legendarioDorado(dado.dado)
        // En la toma cenital, las caras que miran arriba conservan el tono y el brillo de la vista
        // general (Lucas, 15/12): los reflejos se calculan desde ahí y no desde arriba (mirando a plomo
        // aclaraban la cara hasta el gris). La luz difusa es fija al mundo y no cambia.
        val plana = camara.cenital * max(0f, normal.y).pow(4)
        val vista = Sombreado.vistaCenital((camara.ojo - centro).normalizado(), plana)
        val medio = (LUZ + vista).normalizado()
        val luz = Sombreado.luz(normal, k)
        val base = Color(baseLong)
        val arriba = direccionArriba(cara.vertices.map { mundo[it] }, centro)
        val derecha = (arriba cross normal).normalizado()
        val radioCara = cara.vertices.maxOf { (mundo[it] - centro).longitud }

        // 1. Relleno del cuerpo según el estilo.
        when (estilo) {
            EstiloSkin.DEGRADADO -> rellenarDegradado(scope, radioDado, cara, i, pantalla, luz, tipo, skin, path)
            EstiloSkin.IMAGEN -> rellenarImagen(scope, camara, skin.imagenes, i, path, centro, arriba, derecha, radioCara, base, luz)
            EstiloSkin.METALICO -> {
                // Metal pulido (15/12): cada vértice refleja el ambiente y la cara va en degradado
                // del vértice más claro al más oscuro.
                val tonos = cara.vertices.map { Sombreado.metalVertice(base, normal, mundo[it], dado.posicion, camara.ojo, plana, k) }
                val lum = tonos.map { it.luminance() }
                val claro = lum.indices.maxBy { lum[it] }
                val oscuro = lum.indices.minBy { lum[it] }
                if (claro == oscuro) scope.drawPath(path, tonos[claro])
                else scope.drawPath(path, Brush.linearGradient(listOf(tonos[claro], tonos[oscuro]),
                    pantalla[cara.vertices[claro]], pantalla[cara.vertices[oscuro]]))
            }
            EstiloSkin.GEMA -> {
                scope.drawPath(path, lerp(Color.Black, base, luz).copy(alpha = 0.68f))
                val destello = Sombreado.destelloGema(normal, vista, plana)
                if (destello > 0.01f) scope.drawPath(path, Color.White.copy(alpha = destello))
            }
            EstiloSkin.BRILLO_NOCTURNO -> scope.drawPath(path, lerp(Color.Black, base, 0.6f + 0.4f * luz))
            else -> scope.drawPath(path, lerp(Color.Black, base, luz))
        }

        // 2. Efectos pegados a la cara: giran con el dado.
        val clave = "${skin.id}|${tipo.name}|$i"
        fun aPantalla(u: Float, v: Float) = camara.proyectar(centro + derecha * (u * radioCara) + arriba * (v * radioCara))
        if (estilo == EstiloSkin.MARMOL) {
            val veta = Color(skin.color2Para(tipo))
            scope.clipPath(path) {
                PatronesCara.vetas(clave).forEach { linea ->
                    val trazo = Path().apply {
                        linea.forEachIndexed { k, (u, v) -> aPantalla(u, v).let { if (k == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
                    }
                    drawPath(trazo, lerp(Color.Black, veta, luz).copy(alpha = 0.6f), style = Stroke(width = camara.tamanoEnPantalla(centro, 0.07f)))
                    drawPath(trazo, veta.copy(alpha = 0.35f), style = Stroke(width = camara.tamanoEnPantalla(centro, 0.025f)))
                }
            }
        }
        if (estilo == EstiloSkin.PURPURINA) {
            val brillo = Color(skin.color2Para(tipo))
            val giro = normal dot medio
            scope.clipPath(path) {
                PatronesCara.destellos(clave).forEach { (u, v, fase) ->
                    val intensidad = max(0f, sin(fase + giro * 10f)).pow(3)
                    drawCircle(
                        brillo.copy(alpha = 0.25f + 0.75f * intensidad),
                        radius = camara.tamanoEnPantalla(centro, 0.04f) * (0.6f + intensidad),
                        center = aPantalla(u, v)
                    )
                }
            }
        }

        // 3. Aristas (en el brillo nocturno, con resplandor).
        if (estilo == EstiloSkin.BRILLO_NOCTURNO && !destacado) {
            val resplandor = Color(skin.color2Para(tipo))
            val e = escalaTrazo(scope.size.width)
            scope.drawPath(path, resplandor.copy(alpha = 0.35f), style = trazo(5f * e))
            scope.drawPath(path, resplandor, style = trazo(1.4f * e))
        } else if (!PerfilDibujo.sinAristas) {
            scope.drawPath(path, borde, style = trazo(anchoBorde))
        }
        if (estilo == EstiloSkin.METALICO && !destacado) {
            MetalPulido.filos(scope, cara.vertices.map { mundo[it] }, cara.vertices.map { pantalla[it] }, dado.posicion, camara.ojo, plana, base, anchoBorde, 1f)
        }

        // 4. Números o símbolos.
        val tintaBase = when {
            dorado -> Color(0xFF2B1D05)
            estilo == EstiloSkin.IMAGEN -> Color.White
            // Bicolor: las caras alternan a propósito y la tinta va cara por cara. El resto, una por dado (10/12).
            estilo == EstiloSkin.BICOLOR -> Color(skin.tintaEfectiva(baseLong))
            else -> Color(numerosDe(skin, tipo).first)
        }
        val tinta = if (estilo == EstiloSkin.BRILLO_NOCTURNO) tintaBase else lerp(lerp(Color.Black, tintaBase, 0.7f), tintaBase, luz)
        val brilloTinta = if (estilo == EstiloSkin.BRILLO_NOCTURNO) Color(skin.color2Para(tipo)) else null
        val contorno = when {
            estilo == EstiloSkin.IMAGEN -> Color.Black
            dorado -> null
            estilo == EstiloSkin.BICOLOR -> if (skin.necesitaContorno(baseLong))
                (if (tintaBase.luminance() > 0.5f) Color.Black.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.8f)) else null
            else -> numerosDe(skin, tipo).second?.let { Color(it) }
        }
        if (PerfilDibujo.sinNumeros) return
        val tipografia = if (legendario) Tipografia.CLASICA else skin.tipografia
        // Números con la misma regla que SkinV2 y el laboratorio (decisión de Lucas, 04/12).
        if (!legendario || simbolos == null) {
            pintorV2.dibujarNumeroClasico(scope, camara, tipo, i, cara.vertices.map { mundo[it] }, centro, normal,
                tinta, tipografia, brilloTinta, contorno)
            return
        }
        val medioArista = (mundo[cara.vertices[0]] + mundo[cara.vertices[1]]) * 0.5f
        val radioInterno = (medioArista - centro).longitud
        val simbolo = SimboloLegendario.de(tipo.valoresCaras[i])
        // Dorado: cada símbolo en su tono de siempre. Con otra skin, en su tinta (03/12).
        val tono = if (dorado) lerp(Color.Black, SimbolosLegendarios.color(simbolo), 0.35f + 0.65f * luz) else tinta
        dibujarSimbolo(scope, camara, simbolos.drawable(simbolo), centro, arriba, normal, radioInterno * 0.78f, tono)
    }

    /** Degradado fijo al dado: del color de arriba (y local alta) al de abajo, iluminado. */
    private fun rellenarDegradado(
        scope: DrawScope, radio: Float, cara: Cara, i: Int, pantalla: List<Offset>, luz: Float, tipo: TipoDado, skin: SkinDado, path: Path
    ) {
        val poli = Poliedros.de(tipo)
        val alto = cara.vertices.maxBy { poli.vertices[it].y }
        val bajo = cara.vertices.minBy { poli.vertices[it].y }
        val cAlto = lerp(Color.Black, Color(skin.colorCara(tipo, i, poli.vertices[alto].y / radio)), luz)
        val cBajo = lerp(Color.Black, Color(skin.colorCara(tipo, i, poli.vertices[bajo].y / radio)), luz)
        if ((pantalla[alto] - pantalla[bajo]).getDistance() < 1f) {
            scope.drawPath(path, cAlto)
            return
        }
        scope.drawPath(path, Brush.linearGradient(listOf(cAlto, cBajo), start = pantalla[alto], end = pantalla[bajo]))
    }

    /** Imagen del usuario proyectada sobre la cara (recortada a su forma) y sombreada como el resto. */
    private fun rellenarImagen(
        scope: DrawScope, camara: Camara, imagenes: List<String>, i: Int, path: Path,
        centro: Vec3, arriba: Vec3, derecha: Vec3, radio: Float, base: Color, luz: Float
    ) {
        val bmp = imagenes.takeIf { it.isNotEmpty() }?.let { ImagenesSkins.bitmap(it[i % it.size]) }
        if (bmp == null) {
            scope.drawPath(path, lerp(Color.Black, base, luz))
            return
        }
        val esquinas = listOf(
            centro - derecha * radio + arriba * radio, centro + derecha * radio + arriba * radio,
            centro + derecha * radio - arriba * radio, centro - derecha * radio - arriba * radio
        )
        esquinas.forEachIndexed { k, p -> camara.proyectar(p).let { destino[2 * k] = it.x; destino[2 * k + 1] = it.y } }
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        val matrizImagen = Matrix()
        if (!matrizImagen.setPolyToPoly(floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), 0, destino, 0, 4)) return
        scope.drawIntoCanvas { canvas ->
            val nativo = canvas.nativeCanvas
            nativo.save()
            nativo.clipPath(path.asAndroidPath())
            nativo.drawBitmap(bmp, matrizImagen, pinturaImagen)
            nativo.restore()
        }
        scope.drawPath(path, Color.Black.copy(alpha = (1f - luz) * 0.75f))
    }

    /** Proyecta un cuadrado del plano de la cara y arma la matriz que lleva (-50..50)² a ese cuadrado. */
    private fun prepararMatriz(camara: Camara, centro: Vec3, arriba: Vec3, normal: Vec3, s: Float): Boolean {
        val derecha = (arriba cross normal).normalizado()
        val esquinas = listOf(
            centro - derecha * s + arriba * s, centro + derecha * s + arriba * s,
            centro + derecha * s - arriba * s, centro - derecha * s - arriba * s
        )
        esquinas.forEachIndexed { k, p ->
            val o = camara.proyectar(p)
            destino[2 * k] = o.x
            destino[2 * k + 1] = o.y
        }
        return matriz.setPolyToPoly(origen, 0, destino, 0, 4)
    }

    /** Símbolo vectorial deformado con la perspectiva de la cara, conservando su proporción. */
    private fun dibujarSimbolo(scope: DrawScope, camara: Camara, simbolo: Drawable, centro: Vec3, arriba: Vec3, normal: Vec3, s: Float, color: Color) {
        if (!prepararMatriz(camara, centro, arriba, normal, s)) return
        val ancho = simbolo.intrinsicWidth.toFloat().coerceAtLeast(1f)
        val alto = simbolo.intrinsicHeight.toFloat().coerceAtLeast(1f)
        val k = 80f / maxOf(ancho, alto)
        simbolo.setBounds((-ancho * k / 2).toInt(), (-alto * k / 2).toInt(), (ancho * k / 2).toInt(), (alto * k / 2).toInt())
        simbolo.setTint(color.toArgb())
        scope.drawIntoCanvas { canvas ->
            val nativo = canvas.nativeCanvas
            nativo.save()
            nativo.concat(matriz)
            simbolo.draw(nativo)
            nativo.restore()
        }
    }
}

/** Triángulos: hacia un vértice. Cometas (d10): hacia el polo. Cuadrados y pentágonos: hacia una arista. */
internal fun direccionArriba(vertices: List<Vec3>, centro: Vec3): Vec3 = when (vertices.size) {
    3 -> vertices[0] - centro
    4 -> {
        val lejano = vertices.maxBy { (it - centro).longitud }
        val distancias = vertices.map { (it - centro).longitud }.sorted()
        if (distancias.last() - distancias.first() > 0.05f) lejano - centro       // cometa
        else (vertices[0] + vertices[1]) * 0.5f - centro                           // cuadrado
    }
    else -> (vertices[0] + vertices[1]) * 0.5f - centro
}.normalizado()

/** Envolvente convexa (cadena monótona de Andrew). */
internal fun envolvente(puntos: List<Offset>): List<Offset> {
    val p = puntos.sortedWith(compareBy({ it.x }, { it.y }))
    if (p.size < 3) return p
    fun giro(o: Offset, a: Offset, b: Offset) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
    val abajo = ArrayList<Offset>()
    for (pt in p) { while (abajo.size >= 2 && giro(abajo[abajo.size - 2], abajo.last(), pt) <= 0f) abajo.removeAt(abajo.lastIndex); abajo.add(pt) }
    val arriba = ArrayList<Offset>()
    for (pt in p.asReversed()) { while (arriba.size >= 2 && giro(arriba[arriba.size - 2], arriba.last(), pt) <= 0f) arriba.removeAt(arriba.lastIndex); arriba.add(pt) }
    abajo.removeAt(abajo.lastIndex); arriba.removeAt(arriba.lastIndex)
    return abajo + arriba
}
