package com.rolesencia.diceroller.ui.mesa3d

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Rect
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.rolesencia.diceroller.domain.apariencia.ColorArgb
import com.rolesencia.diceroller.domain.apariencia.NumerosV2
import com.rolesencia.diceroller.domain.apariencia.PaletaV2
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.clamp
import com.rolesencia.diceroller.domain.apariencia.RuidoV2.lerp
import com.rolesencia.diceroller.domain.apariencia.SkinV2
import com.rolesencia.diceroller.domain.apariencia.Tipografia
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.sistemas.SimboloLegendario
import com.rolesencia.diceroller.fisica.Poliedros
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.tirada.DadoVisual
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Dibuja un dado con una ficha SkinV2 (port de `dibujarDado` del Laboratorio de dados, 03/12).
 *
 * Por cada cara visible: la textura del cuerpo proyectada sobre la cara, el núcleo, la sombra, el velo
 * esmerilado, la mica, el reflejo, el brillo metálico, el foil y los destellos; después las aristas y el
 * número. Lo que en el laboratorio dependía del ángulo de la luz acá depende de cómo mira la cara: al
 * rodar el dado, la mica, el foil y la purpurina se prenden y se apagan.
 */
/** Números como máscara pegada en perspectiva en vez de texto vectorial (19/12, a prueba: decide Lucas). */
internal const val NUMEROS_EN_TEXTURA = true
/** Resolución de las máscaras de números respecto del tamaño de la cifra. */
private const val ESCALA_MASCARA = 3f

class PintorV2(private val simbolos: SimbolosLegendarios?) {
    private val pinturaImagen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
    private val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val matriz = Matrix()
    private val capa = RectF()
    private val raya = RectF()
    private val numerosClasicos = HashMap<Tipografia, NumerosV2>()
    private val comerBorde = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    private val destino = FloatArray(8)
    private val origen128 = floatArrayOf(0f, 0f, TexturasV2.T.toFloat(), 0f, TexturasV2.T.toFloat(), TexturasV2.T.toFloat(), 0f, TexturasV2.T.toFloat())
    private val origen64 = floatArrayOf(0f, 0f, TexturasV2.T_ICONO.toFloat(), 0f, TexturasV2.T_ICONO.toFloat(), TexturasV2.T_ICONO.toFloat(), 0f, TexturasV2.T_ICONO.toFloat())
    private val origenTexto = floatArrayOf(-50f, -50f, 50f, -50f, 50f, 50f, -50f, 50f)
    private val caja = Rect()
    private val tamanos = HashMap<String, Float>()

    /**
     * Números en textura (19/12, a prueba, decide Lucas): el texto en perspectiva no puede usar la caché de letras
     * de la GPU y se traza como figura en cada cuadro; en un Galaxy A12 eran ~20 ms por cuadro con 5 dados. Acá
     * cada cifra se pinta una sola vez como máscara (a [ESCALA_MASCARA] veces su tamaño, con mipmaps) y en cada
     * cuadro se pega con la misma perspectiva, teñida con el color de la luz de ese momento.
     * Las tintas metálicas y el resplandor siguen vectoriales: su color cambia dentro de la cifra.
     */
    private class MascaraCifra(val relleno: android.graphics.Bitmap, val borde: android.graphics.Bitmap?, val izq: Float, val arriba: Float)
    private val mascaras = HashMap<String, MascaraCifra>()
    private val tinte = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private fun trazo(ancho: Float) = Stroke(width = ancho, join = StrokeJoin.Round, cap = StrokeCap.Round)

    fun dibujar(
        scope: DrawScope, camara: Camara, dado: DadoVisual, id: String, f: SkinV2,
        destacado: Boolean, acento: Color, escalaTrazo: Float,
        esIcono: Boolean = false, estatico: Boolean = false
    ) {
        TexturasV2.listas.intValue   // leerlo en el dibujo: cuando llega una textura nueva, Compose redibuja
        val tipo = dado.dado.tipo
        val p = PaletaV2(f)
        val cb = f.cuerpo
        val poli = Poliedros.de(tipo)
        val q = dado.orientacion
        val mundo = poli.vertices.map { dado.posicion + q.rotar(it) }
        val pantalla = mundo.map { camara.proyectar(it) }
        val normalesMundo = poli.caras.map { q.rotar(it.normal) }
        val centrosMundo = poli.caras.map { dado.posicion + q.rotar(it.centro) }
        val visibles = poli.caras.indices.filter { i -> ((camara.ojo - centrosMundo[i]) dot normalesMundo[i]) > 0f }
        val caras = TexturasV2.caras(
            id = id,
            ficha = f,
            tipo = tipo,
            tamano = if (esIcono) TexturasV2.T_ICONO else TexturasV2.T,
            soloCaras = if (esIcono && estatico) visibles else null
        )
        val especial = dado.dado.rol == RolDado.ESPECIAL
        val esm = cb.esmerilado

        fun camino(i: Int) = Path().apply {
            poli.caras[i].vertices.forEachIndexed { k, v -> if (k == 0) moveTo(pantalla[v].x, pantalla[v].y) else lineTo(pantalla[v].x, pantalla[v].y) }
            close()
        }

        // Aristas: las de la ficha (o el cuerpo oscurecido), lechosas si es esmerilado; rojas si es especial.
        val arista0 = Color(p.aristas)
        val arista = when {
            destacado -> acento
            especial -> Color(0xFFFF1744)
            esm > 0.01f -> lerp(arista0, Color(ColorArgb.mezclar(p.cuerpo, ColorArgb.BLANCO, 0.55f)), esm * 0.6f)
            else -> arista0
        }
        val anchoArista = (if (destacado) 3f else if (especial) 2.4f else 1.5f) * escalaTrazo
        val brillo = cb.brillo > 0.3f && !especial && !destacado

        // Translúcido: primero las caras de atrás, oscuras, con sus aristas claras que se ven a través.
        if (cb.translucidez > 0.02f) {
            val fondo = lerp(Color.Black, Color(p.cuerpo), 0.28f)
            val lineaAtras = Color(ColorArgb.mezclar(p.cuerpo, ColorArgb.BLANCO, 0.35f)).copy(alpha = 0.4f * cb.translucidez)
            poli.caras.forEachIndexed { i, cara ->
                val normal = q.rotar(cara.normal)
                val centro = dado.posicion + q.rotar(cara.centro)
                if (((camara.ojo - centro) dot normal) > 0f) return@forEachIndexed
                val path = camino(i)
                scope.drawPath(path, fondo)
                scope.drawPath(path, lineaAtras, style = trazo(1.2f * escalaTrazo))
            }
        }

        val kLuz = Sombreado.escalaLuz(visibles.map { normalesMundo[it] })
        for (i in visibles) {
            val normal = normalesMundo[i]
            val centro = centrosMundo[i]
            val path = camino(i)
            // En la toma cenital los reflejos se ven como en la vista general (Lucas, 15/12).
            val plana = camara.cenital * max(0f, normal.y).pow(4)
            val vista = Sombreado.vistaCenital((camara.ojo - centro).normalizado(), plana)
            val medio = (LUZ + vista).normalizado()
            val dif = Sombreado.difusa(normal, kLuz)
            val luz = 0.32f + 0.68f * dif
            val spec = max(0f, normal dot medio)
            // "Ángulo de la luz" del laboratorio: acá cambia con la orientación de la cara.
            val th = (normal dot medio) * 4f + normal.x * 2f + normal.z * 3f
            val cv = caras?.getOrNull(i)

            // Cuadrado de la textura en pantalla.
            val m = TexturasV2.marcosDe(tipo)[i]
            val c = dado.posicion + q.rotar(m.centro)
            val der = q.rotar(m.derecha) * m.radio
            val arr = q.rotar(m.arriba) * m.radio
            listOf(c - der + arr, c + der + arr, c + der - arr, c - der - arr).forEachIndexed { k, v ->
                camara.proyectar(v).let { destino[2 * k] = it.x; destino[2 * k + 1] = it.y }
            }
            val tamTex = cv?.cuerpo?.width ?: TexturasV2.T
            val origen = if (tamTex == TexturasV2.T_ICONO) origen64 else origen128
            val conMatriz = matriz.setPolyToPoly(origen, 0, destino, 0, 4)

            if (PerfilDibujo.sinCapas) scope.drawPath(path, lerp(Color.Black, Color(p.cuerpo), luz))
            else scope.drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.clipPath(path.asAndroidPath())
                // 1. Cuerpo (más transparente cuanto más translúcido) y núcleo opaco.
                val alfaCuerpo = 1f - cb.translucidez * 0.42f
                if (cv != null && conMatriz) {
                    pinturaImagen.alpha = (255 * alfaCuerpo).toInt()
                    nc.drawBitmap(cv.cuerpo, matriz, pinturaImagen)
                    pinturaImagen.alpha = 255
                    cv.nucleo?.let { nc.drawBitmap(it, matriz, pinturaImagen) }
                } else {
                    pintura.shader = null
                    pintura.color = Color(p.cuerpo).copy(alpha = alfaCuerpo).toArgb()
                    nc.drawPath(path.asAndroidPath(), pintura)
                }
                // 2. Sombra según la luz (el brillo la levanta).
                val sombra = (1f - luz) * (1f - cb.brillo * 0.65f)
                velo(nc, path, Color.Black, clamp(sombra * 0.85f))
                // 2b. Metal pulido (15/12): el ambiente reflejado, teñido del cuerpo y en degradado del
                // vértice más claro al más oscuro. Tapa el cuerpo según el metal de la ficha.
                if (cb.metal > 0.05f) {
                    val vs = poli.caras[i].vertices
                    val tonos = vs.map { Sombreado.metalVertice(Color(p.cuerpo), normal, mundo[it], dado.posicion, camara.ojo, plana, kLuz) }
                    val lum = tonos.map { it.luminance() }
                    val claro = lum.indices.maxBy { lum[it] }
                    val oscuro = lum.indices.minBy { lum[it] }
                    val a = cb.metal * 0.85f
                    if (claro == oscuro) velo(nc, path, tonos[claro], a)
                    else {
                        val pc = pantalla[vs[claro]]; val po = pantalla[vs[oscuro]]
                        pintura.shader = LinearGradient(pc.x, pc.y, po.x, po.y, tonos[claro].copy(alpha = a).toArgb(),
                            tonos[oscuro].copy(alpha = a).toArgb(), Shader.TileMode.CLAMP)
                        nc.drawPath(path.asAndroidPath(), pintura)
                        pintura.shader = null
                    }
                }
                // 3. Esmerilado: velo lechoso que difunde la luz.
                if (esm > 0.01f) velo(nc, path, Color.White, esm * (0.08f + 0.16f * dif))
                if (cv != null && conMatriz) {
                    nc.save()
                    nc.concat(matriz)
                    // 4. Mica nacarada: brilla sin sombra, según cómo mira la cara.
                    cv.mica.forEachIndexed { k, bmp ->
                        val b = 0.5f + 0.5f * cos(th * 2f - i * 1.7f + k * 2.4f)
                        pinturaImagen.alpha = (255 * clamp(f.vetas.nacar * (0.15f + 0.85f * b * b))).toInt()
                        nc.drawBitmap(bmp, 0f, 0f, pinturaImagen)
                    }
                    pinturaImagen.alpha = 255
                    nc.restore()
                }
                // 5. Reflejo: chico y fuerte en la resina, ancho en lo translúcido (el del metal va en 2b).
                val luzB = (0.1f * spec.pow(60) + cb.translucidez * 0.6f * spec.pow(16)) * (1f - esm * 0.9f)
                if (luzB > 0.01f) velo(nc, path, Color.White, min(0.9f, luzB))
                if (cv != null && conMatriz) {
                    nc.save()
                    nc.concat(matriz)
                    // 6. (La franja diagonal del metal se reemplazó por el metal pulido de 2b, 15/12.)
                    // 7. Foil: cada faceta se prende en su momento.
                    // Cada faceta trae el foil y el color de su capa (la de la ficha o una extra, 15/12).
                    if (cv.facetas.isNotEmpty()) {
                        cv.facetas.forEach { fa ->
                            if (fa.peso <= 0.02f) return@forEach
                            val b = 0.5f + 0.5f * cos(th * 2f - fa.fase + i * 0.7f)
                            val a = fa.peso * 0.85f * b.pow(6)
                            if (a < 0.03f) return@forEach
                            pintura.color = Color(fa.brillo).copy(alpha = clamp(a)).toArgb()
                            val pts = fa.puntos
                            val tri = android.graphics.Path().apply { moveTo(pts[0], pts[1]); lineTo(pts[2], pts[3]); lineTo(pts[4], pts[5]); close() }
                            nc.drawPath(tri, pintura)
                        }
                    }
                    // 8. Destellos de la purpurina.
                    cv.destellos.forEach { d ->
                        if (d.peso <= 0.01f) return@forEach
                        val b = 0.5f + 0.5f * sin(d.fase + th * 3f + i)
                        val a = d.peso * b * b * b
                        if (a < 0.04f) return@forEach
                        pintura.color = Color.White.copy(alpha = clamp(a)).toArgb()
                        nc.drawCircle(d.x, d.y, d.r * 1.1f, pintura)
                    }
                    nc.restore()
                }
                nc.restore()
            }

            // 9. Aristas (con resplandor del color secundario si la ficha brilla).
            if (brillo) {
                val sec = Color(p.secundario)
                scope.drawPath(path, sec.copy(alpha = 0.3f * cb.brillo), style = trazo(6f * cb.brillo * escalaTrazo))
                scope.drawPath(path, lerp(arista, sec, cb.brillo), style = trazo(anchoArista))
            } else if (!PerfilDibujo.sinAristas) {
                scope.drawPath(path, arista, style = trazo(anchoArista))
            }
            if (cb.metal > 0.05f && !destacado && !especial) {
                val vs = poli.caras[i].vertices
                MetalPulido.filos(scope, vs.map { mundo[it] }, vs.map { pantalla[it] }, dado.posicion, camara.ojo, plana, Color(p.cuerpo), anchoArista, cb.metal)
            }

            // 10. Número o símbolo.
            if (!PerfilDibujo.sinNumeros) dibujarNumero(scope, camara, f, p, tipo, i, poli.caras[i].vertices.map { mundo[it] }, centro, normal, luz)
        }
        if (cb.metal > 0.05f && !destacado) MetalPulido.destello(scope, camara, dado, poli, mundo, pantalla, cb.metal, escalaTrazo)
    }

    private fun velo(nc: android.graphics.Canvas, path: Path, color: Color, alfa: Float) {
        if (alfa <= 0.004f) return
        pintura.shader = null
        pintura.color = color.copy(alpha = clamp(alfa)).toArgb()
        nc.drawPath(path.asAndroidPath(), pintura)
    }

    /**
     * Números SkinV2: un solo tamaño para todo el dado (`numeros.tamano`: 1 = el número que más ocupa
     * llena la cara con su margen), trazo, borde solo si se pide, tinta metálica y resplandor.
     */
    private fun dibujarNumero(
        scope: DrawScope, camara: Camara, f: SkinV2, p: PaletaV2, tipo: TipoDado, i: Int,
        vertices: List<Vec3>, centro: Vec3, normal: Vec3, luz: Float
    ) {
        val n = f.numeros
        val valor = tipo.valoresCaras[i]
        val tinta0 = if (p.tintaMax != null && valor == tipo.maximo) p.tintaMax else p.tinta
        val fondo = if (f.cuerpo.bicolor && i % 2 == 1) p.secundario else p.cuerpo
        val tinta = if (!n.forzarLegible || ColorArgb.contraste(tinta0, fondo) >= 4.5) tinta0 else ColorArgb.tintaLegible(fondo)
        val t0 = Color(tinta)
        val rel = if (f.cuerpo.brillo > 0.3f) t0 else lerp(lerp(Color.Black, t0, 0.7f), t0, luz)
        val arriba = direccionArriba(vertices, centro)
        val medioArista = (vertices[0] + vertices[1]) * 0.5f
        val radioInterno = (medioArista - centro).longitud

        if (tipo == TipoDado.LEGENDARIO && simbolos != null) {
            val simbolo = simbolos.drawable(SimboloLegendario.de(valor))
            if (!prepararMatriz(camara, centro, arriba, normal, radioInterno * lerp(0.7f, 0.95f, n.tamano))) return
            val ancho = simbolo.intrinsicWidth.toFloat().coerceAtLeast(1f)
            val alto = simbolo.intrinsicHeight.toFloat().coerceAtLeast(1f)
            val k = 80f / maxOf(ancho, alto)
            simbolo.setBounds((-ancho * k / 2).toInt(), (-alto * k / 2).toInt(), (ancho * k / 2).toInt(), (alto * k / 2).toInt())
            simbolo.setTint(rel.toArgb())
            scope.drawIntoCanvas { c -> c.nativeCanvas.save(); c.nativeCanvas.concat(matriz); simbolo.draw(c.nativeCanvas); c.nativeCanvas.restore() }
            return
        }

        dibujarCifras(scope, camara, tipo, i, vertices, centro, normal, p.tipografia, n, rel,
            p.grosorContorno, p.contorno, f.cuerpo.brillo, Color(p.secundario).toArgb())
    }

    /**
     * Números de las skins clásicas (y del creador de skins) con la misma regla que SkinV2 y el laboratorio,
     * con los valores por defecto de la ficha (tamaño 0,18, margen 0,2, trazo 0,5). Decisión de Lucas (04/12):
     * el número se ve igual en el laboratorio, en la mesa y en el creador.
     * [contorno] null = sin borde; [brillo] = color del resplandor de Brillo nocturno.
     */
    fun dibujarNumeroClasico(
        scope: DrawScope, camara: Camara, tipo: TipoDado, i: Int, vertices: List<Vec3>, centro: Vec3, normal: Vec3,
        tinta: Color, tipografia: Tipografia, brillo: Color?, contorno: Color?
    ) {
        val n = numerosClasicos.getOrPut(tipografia) { NumerosV2(tipografia = tipografia.name) }
        dibujarCifras(scope, camara, tipo, i, vertices, centro, normal, tipografia, n, tinta,
            if (contorno != null) 0.5f else 0f, contorno?.toArgb()?.toLong()?.and(0xFFFFFFFFL),
            if (brillo != null) 0.9f else 0f, (brillo ?: Color.Transparent).toArgb())
    }

    private fun dibujarCifras(
        scope: DrawScope, camara: Camara, tipo: TipoDado, i: Int, vertices: List<Vec3>, centro: Vec3, normal: Vec3,
        tipografia: Tipografia, n: NumerosV2, rel: Color, grosor: Float, contorno: Long?, brillo: Float, colorBrillo: Int
    ) {
        texto.typeface = Fuentes.de(tipografia)
        val tamano = if (tipo == TipoDado.D4) tamanoD4(tipografia, n) else tamanoNumeros(tipo, tipografia, n, grosor)
        if (tipo == TipoDado.D4) {
            // El d4 lleva un número junto a cada vértice: el de la cara opuesta a ese vértice.
            val inr = Poliedros.de(tipo).inradio
            Poliedros.de(tipo).caras[i].vertices.forEachIndexed { k, v ->
                val haciaVertice = vertices[k] - centro
                if (!prepararMatriz(camara, centro + haciaVertice * 0.5f, haciaVertice.normalizado(), normal, inr * 0.42f)) return@forEachIndexed
                pintarCifra(scope, etiquetaCara(tipo, v, tipografia), tamano, rel, n, grosor, contorno, brillo, colorBrillo)
            }
            return
        }
        // Espacio real alrededor del centro: la distancia a la arista más cercana. En las caras regulares es lo
        // mismo que la mitad de una arista; en la cometa del d10 y el d% es menos, y el número no se sale (04/12).
        if (!prepararMatriz(camara, centro, direccionArriba(vertices, centro), normal, radioInscrito(vertices, centro))) return
        val etiqueta = etiquetaCara(tipo, i, tipografia)
        if (etiqueta.isNotEmpty()) pintarCifra(scope, etiqueta, tamano, rel, n, grosor, contorno, brillo, colorBrillo)
    }

    private fun pintarCifra(
        scope: DrawScope, etiqueta: String, tamano: Float, rel: Color,
        n: NumerosV2, grosor: Float, contorno: Long?, brillo: Float, colorBrillo: Int
    ) {
        // El 6 y el 9 llevan una raya fina debajo, no un punto (decisión de Lucas, 28/11, igual que el laboratorio).
        val conRaya = etiqueta.endsWith('.')
        val cifra = etiqueta.trimEnd('.')
        texto.textSize = tamano
        texto.getTextBounds(cifra, 0, cifra.length, caja)
        val y = -(caja.top + caja.bottom) / 2f
        if (conRaya) {
            val kk = tamano / 100f
            val alto = max(0.8f, 3.4f * kk); val ancho = min(44f * kk, 0.62f * texto.measureText(cifra))
            val medio = y + caja.bottom + 8f * kk
            raya.set(-ancho / 2f, medio - alto / 2f, ancho / 2f, medio + alto / 2f)
        }
        val k = tamano / 92f
        val dT = (n.trazo - 0.5f) * 2f * (if (n.trazo < 0.5f) 3f else 5f) * k
        if (NUMEROS_EN_TEXTURA && !PerfilDibujo.numerosVectoriales && n.metal <= 0.01f && brillo <= 0.3f) {
            val anchoBorde = if (grosor > 0.01f) grosor * 22f * k + max(0f, 2f * dT) else 0f
            val m = mascara(cifra, conRaya, y, tamano, k, dT, anchoBorde)
            scope.drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.concat(matriz)
                nc.translate(m.izq, m.arriba)
                nc.scale(1f / ESCALA_MASCARA, 1f / ESCALA_MASCARA)
                m.borde?.let {
                    tinte.color = (contorno ?: ColorArgb.tintaLegible(rel.toArgb().toLong() and 0xFFFFFFFFL)).toInt()
                    nc.drawBitmap(it, 0f, 0f, tinte)
                }
                tinte.color = rel.toArgb()
                nc.drawBitmap(m.relleno, 0f, 0f, tinte)
                nc.restore()
            }
            return
        }
        scope.drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            nc.save()
            nc.concat(matriz)
            texto.shader = null
            texto.clearShadowLayer()
            // Borde solo si se pide (decisión de Lucas, 28/11): color propio o blanco/negro según la tinta.
            if (grosor > 0.01f) {
                val ancho = grosor * 22f * k + max(0f, 2f * dT)
                if (ancho > 0.3f) {
                    texto.style = Paint.Style.STROKE; texto.strokeWidth = ancho; texto.strokeJoin = Paint.Join.ROUND
                    texto.color = (contorno ?: ColorArgb.tintaLegible(rel.toArgb().toLong() and 0xFFFFFFFFL)).toInt()
                    nc.drawText(cifra, 0f, y, texto)
                    if (conRaya) nc.drawRect(raya, texto)
                }
            }
            if (brillo > 0.3f) texto.setShadowLayer(24f * brillo * k, 0f, 0f, colorBrillo)
            texto.color = rel.toArgb()
            if (n.metal > 0.01f) { // tinta metálica: reflejo de un lado y sombra en el surco
                val g = 55f * k
                texto.shader = LinearGradient(-g, -g, g, g,
                    intArrayOf(lerp(rel, Color.White, n.metal * 0.7f).toArgb(), rel.toArgb(), lerp(rel, Color.Black, n.metal * 0.4f).toArgb(), lerp(rel, Color.White, n.metal * 0.25f).toArgb()),
                    floatArrayOf(0f, 0.4f, 0.72f, 1f), Shader.TileMode.CLAMP)
            }
            // Trazo: por encima de 0,5 engorda la cifra; por debajo la adelgaza: se dibuja en una capa aparte
            // y se le come el borde (destination-out), como en el laboratorio.
            if (dT < -0.05f) {
                val mitad = texto.measureText(cifra) / 2f; val pad = 12f * k
                capa.set(-mitad - pad, y + caja.top - pad, mitad + pad, y + caja.bottom + pad + 20f * k)
                val n0 = nc.saveLayer(capa, null)
                val sombreado = texto.shader
                texto.style = Paint.Style.FILL
                nc.drawText(cifra, 0f, y, texto)
                texto.shader = null; texto.clearShadowLayer()
                texto.style = Paint.Style.STROKE; texto.strokeWidth = -2f * dT; texto.strokeJoin = Paint.Join.ROUND
                texto.xfermode = comerBorde
                nc.drawText(cifra, 0f, y, texto)
                texto.xfermode = null
                texto.style = Paint.Style.FILL; texto.shader = sombreado
                if (conRaya) nc.drawRect(raya, texto)
                nc.restoreToCount(n0)
            } else {
                if (dT > 0.05f) {
                    texto.style = Paint.Style.FILL_AND_STROKE; texto.strokeWidth = 2f * dT; texto.strokeJoin = Paint.Join.ROUND
                } else texto.style = Paint.Style.FILL
                nc.drawText(cifra, 0f, y, texto)
                if (conRaya) { texto.style = Paint.Style.FILL; nc.drawRect(raya, texto) }
            }
            texto.shader = null
            texto.clearShadowLayer()
            texto.style = Paint.Style.FILL
            nc.restore()
        }
    }

    /**
     * d4: la cifra mide el 22 % de la arista con el tamaño de siempre (0,18), como en un d4 real, y como mucho
     * el 30 % (04/12). Se dibuja en el cuadrado de ±50 que cubre inradio × 0,42 junto a cada vértice.
     */
    /** La máscara de [cifra] (relleno y, si hace falta, borde), pintada una vez como la versión vectorial. */
    private fun mascara(cifra: String, conRaya: Boolean, y: Float, tamano: Float, k: Float, dT: Float, anchoBorde: Float): MascaraCifra {
        val clave = "$cifra|$conRaya|${System.identityHashCode(texto.typeface)}|$tamano|$dT|$anchoBorde"
        mascaras[clave]?.let { return it }
        val mitad = texto.measureText(cifra) / 2f
        val pad = max(anchoBorde, 2f * kotlin.math.abs(dT)) + 12f * k + 2f
        val izq = -mitad - pad
        val arriba = y + caja.top - pad
        val ancho = (2f * (mitad + pad))
        val alto = (caja.bottom - caja.top) + 2f * pad + 20f * k
        val s = ESCALA_MASCARA
        fun lienzo(): Pair<android.graphics.Bitmap, android.graphics.Canvas> {
            val b = android.graphics.Bitmap.createBitmap(
                kotlin.math.ceil(ancho * s).toInt().coerceAtLeast(1), kotlin.math.ceil(alto * s).toInt().coerceAtLeast(1),
                android.graphics.Bitmap.Config.ALPHA_8
            )
            b.setHasMipMap(true)
            val c = android.graphics.Canvas(b)
            c.scale(s, s)
            c.translate(-izq, -arriba)
            return b to c
        }
        val p = Paint(texto).apply { shader = null; clearShadowLayer(); color = android.graphics.Color.WHITE; xfermode = null }
        val borde = if (anchoBorde > 0.3f) {
            val (b, c) = lienzo()
            p.style = Paint.Style.STROKE; p.strokeWidth = anchoBorde; p.strokeJoin = Paint.Join.ROUND
            c.drawText(cifra, 0f, y, p)
            if (conRaya) c.drawRect(raya, p)
            b
        } else null
        val (relleno, c) = lienzo()
        if (dT < -0.05f) {
            p.style = Paint.Style.FILL
            c.drawText(cifra, 0f, y, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = -2f * dT; p.strokeJoin = Paint.Join.ROUND
            p.xfermode = comerBorde
            c.drawText(cifra, 0f, y, p)
            p.xfermode = null
            p.style = Paint.Style.FILL
            if (conRaya) c.drawRect(raya, p)
        } else {
            if (dT > 0.05f) { p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 2f * dT; p.strokeJoin = Paint.Join.ROUND }
            else p.style = Paint.Style.FILL
            c.drawText(cifra, 0f, y, p)
            if (conRaya) { p.style = Paint.Style.FILL; c.drawRect(raya, p) }
        }
        return MascaraCifra(relleno, borde, izq, arriba).also { mascaras[clave] = it }
    }

    private fun tamanoD4(tipografia: Tipografia, n: NumerosV2): Float {
        val t = n.tamano
        return tamanos.getOrPut("D4|${tipografia.name}|$t") {
            texto.typeface = Fuentes.de(tipografia)
            texto.textSize = 100f
            texto.getTextBounds("4", 0, 1, caja)
            val factor = if (t <= 0.18f) lerp(0.42f, 0.58f, t / 0.18f) else lerp(0.58f, 1f, (t - 0.18f) / 0.82f)
            val arista = 2f * kotlin.math.sqrt(6f)                 // arista del tetraedro regular, en inradios
            val alto = arista * min(0.30f, 0.22f * factor / 0.58f)  // alto de la cifra, en inradios
            100f * (alto / (0.42f / 50f)) / caja.height().coerceAtLeast(1)
        }
    }

    /** Distancia del centro de la cara a su arista más cercana. */
    private fun radioInscrito(vertices: List<Vec3>, centro: Vec3): Float = vertices.indices.minOf { k ->
        val a = vertices[k]; val b = vertices[(k + 1) % vertices.size]
        val e = (b - a).normalizado(); val d = centro - a
        (d - e * (d dot e)).longitud
    }

    /**
     * Tamaño de letra único del dado, en unidades del cuadrado ±50 que cubre el círculo inscrito de la cara:
     * se mide cada número posible y manda el que menos entra (con el margen y el borde). En el d6 la cifra
     * llega como mucho al 62 % del lado (decisión de Lucas, 28/11).
     */
    private fun tamanoNumeros(tipo: TipoDado, tipografia: Tipografia, n: NumerosV2, grosor: Float): Float {
        val clave = "${tipo.name}|${tipografia.name}|${n.tamano}|${n.margen}|$grosor"
        return tamanos.getOrPut(clave) {
            texto.typeface = Fuentes.de(tipografia)
            texto.textSize = 100f
            val disponible = 50f * (1f - lerp(0.03f, 0.45f, n.margen)) - 11f * grosor * 0.5f
            var maximo = Float.MAX_VALUE
            val etiquetas = if (tipo == TipoDado.D4) listOf("4") else tipo.valoresCaras.indices.map { etiquetaCara(tipo, it, tipografia) }
            etiquetas.filter { it.isNotEmpty() }.forEach { e ->
                texto.getTextBounds(e.trimEnd('.'), 0, e.trimEnd('.').length, caja)
                val semi = hypot(caja.width().toFloat(), caja.height().toFloat()) / 2f
                var s = 100f * disponible / semi.coerceAtLeast(1f)
                if (tipo == TipoDado.D6) s = min(s, 100f * 62f / caja.height().coerceAtLeast(1))
                maximo = min(maximo, s)
            }
            val t = n.tamano
            // Opción B (Lucas, 05/12): el d20 lleva el número al máximo que entra en su cara, sin importar `tamano`.
            // Sus caras son triángulos chicos y tienen que entrar "18" y "20": con el factor común quedaba más chico que en los otros dados.
            val factor = if (tipo == TipoDado.D20) 1f
                else if (t <= 0.18f) lerp(0.42f, 0.58f, t / 0.18f) else lerp(0.58f, 1f, (t - 0.18f) / 0.82f)
            maximo * factor
        }
    }

    /** Lleva el cuadrado (-50..50)² del plano de la cara (de lado 2·s) a la pantalla. */
    private fun prepararMatriz(camara: Camara, centro: Vec3, arriba: Vec3, normal: Vec3, s: Float): Boolean {
        val derecha = (arriba cross normal).normalizado()
        listOf(
            centro - derecha * s + arriba * s, centro + derecha * s + arriba * s,
            centro + derecha * s - arriba * s, centro - derecha * s - arriba * s
        ).forEachIndexed { k, v -> camara.proyectar(v).let { destino[2 * k] = it.x; destino[2 * k + 1] = it.y } }
        return matriz.setPolyToPoly(origenTexto, 0, destino, 0, 4)
    }
}
