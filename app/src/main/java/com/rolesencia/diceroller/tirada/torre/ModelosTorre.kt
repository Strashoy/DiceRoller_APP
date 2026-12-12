package com.rolesencia.diceroller.tirada.torre

import com.rolesencia.diceroller.fisica.PiezaEscenario
import com.rolesencia.diceroller.fisica.Superficie
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.sensorial.MaterialMesa
import com.rolesencia.diceroller.tirada.ConfigMesa
import com.rolesencia.diceroller.tirada.torre.Acabado.COSTURA
import com.rolesencia.diceroller.tirada.torre.Acabado.GAMUZA
import com.rolesencia.diceroller.tirada.torre.Acabado.INVISIBLE
import com.rolesencia.diceroller.tirada.torre.Acabado.LISO
import com.rolesencia.diceroller.tirada.torre.Acabado.PIEDRA
import com.rolesencia.diceroller.tirada.torre.Acabado.TABLONES
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Las tres torres de dados, inspiradas en tres modelos reales. Todas comparten la idea:
 * la torre ocupa el fondo de la bandeja; los dados entran por arriba, rebotan en rampas
 * internas alternadas y salen por una abertura al pie del frente hacia la bandeja.
 * Cada una tiene su ambiente (luces, fondo, niebla) y aberturas sólo en el frente (ventanas,
 * troneras, cordones) por donde se ve caer a los dados en parte.
 */
object ModelosTorre {

    val ids = listOf("madera", "castillo", "cuero")

    fun nombre(id: String): String = when (id) {
        "madera" -> "Torre de madera"
        "castillo" -> "Castillo de piedra"
        else -> "Caja de cuero"
    }

    /** Material del piso de cada torre, para el sonido (sin construir la geometría). */
    fun materialPiso(id: String): MaterialMesa = if (id == "cuero") MaterialMesa.LONA else MaterialMesa.MADERA

    /** Profundidad mínima de la bandeja para que entren la torre y la zona de salida. */
    const val PROFUNDIDAD_MINIMA = 24f

    fun construir(id: String, mesa: ConfigMesa): ModeloTorre = when (id) {
        "castillo" -> castillo(mesa)
        "cuero" -> cuero(mesa)
        else -> madera(mesa)
    }

    // Geometría común: interior de 10 × 7 cm pegado al fondo de la bandeja.
    private class Base(mesa: ConfigMesa) {
        val w = mesa.ancho / 2f
        val zf = -mesa.profundidad / 2f
        val zb = zf + 0.6f
        val zFront = zb + 7f
        val zc = (zb + zFront) / 2f
        val zSalida = zFront + 0.6f
        val zFrente = mesa.profundidad / 2f
        val zonaTorre = floatArrayOf(-5.6f, zf, 5.6f, zSalida)
        /** Centros posibles de los dados al soltarlos: 3 columnas × 2 filas por capa. */
        val zonaCaida = floatArrayOf(-3.2f, zc - 1.5f, 3.2f, zc + 1.5f)
        val rescate = Vec3(0f, 0f, (zSalida + zFrente) / 2f)
        /** Donde termina la lengua de salida, ya dentro de la bandeja. */
        val zLengua = zSalida + LENGUA
        val zonaBoca = floatArrayOf(-5.6f, zSalida, 5.6f, zLengua + 3f)
        val zonaBandeja = floatArrayOf(-w + 1.8f, zLengua + 1.5f, w - 1.8f, zFrente - 1.8f)
    }

    /**
     * La rampa de salida no termina en la puerta: sigue unos centímetros dentro de la bandeja
     * (como la "lengua" de las torres reales). Los dados salen lanzados y lejos de la boca,
     * en vez de apilarse en la puerta y tapar a los que vienen detrás.
     */
    private const val LENGUA = 4f

    private val X = Vec3(1f, 0f, 0f)
    private val Z = Vec3(0f, 0f, 1f)
    private const val CUARTO = (PI / 2).toFloat()

    /**
     * Almenas: bloques decorativos sobre un borde, de unos [paso] cm, repartidos parejo y con uno en
     * cada punta.
     */
    private fun almenas(x0: Float, x1: Float, z0: Float, z1: Float, y: Float, color: Long, acabado: Acabado, detalle: Long, paso: Float = 2.4f): List<PiezaVisible> {
        val largoX = x1 - x0
        val largoZ = z1 - z0
        val largo = maxOf(largoX, largoZ)
        // Siempre impar: así los dos extremos quedan iguales.
        val n = 2 * ((largo / paso - 1f) / 2f).roundToInt().coerceAtLeast(1) + 1
        val ancho = largo / n
        return (0 until n step 2).map { k ->
            val t0 = k * ancho
            val t1 = t0 + ancho
            val p = if (largoX >= largoZ) Piezas.caja(x0 + t0, y, z0, x0 + t1, y + 1.2f, z1)
            else Piezas.caja(x0, y, z0 + t0, x1, y + 1.2f, z0 + t1)
            PiezaVisible(p, color, acabado, colisiona = false, colorDetalle = detalle)
        }
    }

    /** Piso de la bandeja: toda la mesa. */
    private fun piso(mesa: ConfigMesa) = floatArrayOf(-mesa.ancho / 2f, -mesa.profundidad / 2f, mesa.ancho / 2f, mesa.profundidad / 2f)

    /**
     * Torre de taberna: tablones de roble claro y piso de nogal, con flejes de hierro, dos ventanas con parteluz en
     * el frente (se ve caer a los dados) y velas encendidas sobre la bandeja. Luz cálida de vela.
     */
    private fun madera(mesa: ConfigMesa): ModeloTorre {
        val b = Base(mesa)
        val h = 24f
        val madera = 0xFFCC9C62L  // roble claro: paredes
        val oscura = 0xFF5A3A24L  // nogal: rampas
        val juntas = 0xFF50341CL
        val hierro = 0xFF2B2624L
        fun pared(p: PiezaEscenario) = PiezaVisible(p, madera, TABLONES, colorDetalle = juntas)
        val piezas = mutableListOf(
            pared(Piezas.caja(-5.6f, 0f, b.zf, 5.6f, h, b.zb)),
            pared(Piezas.caja(-5.6f, 0f, b.zb, -5f, h, b.zSalida)),
            pared(Piezas.caja(5f, 0f, b.zb, 5.6f, h, b.zSalida)),
            // Frente de tablones con dos ventanas de taberna (marco y cruz de madera).
            PiezaVisible(
                Piezas.caja(-5f, 5.5f, b.zFront, 5f, h, b.zSalida), madera, TABLONES, colorDetalle = juntas,
                aberturas = listOf(
                    Abertura.Ventana(-3f, 3f, 15.4f, 19.6f, arco = 1.3f, parteluz = true),
                    Abertura.Ventana(-3f, 3f, 8.0f, 11.8f, arco = 1.3f, parteluz = true)
                )
            ),
            PiezaVisible(Piezas.rampa(Vec3(-5f, 21f, b.zc), Vec3(1.5f, 17f, b.zc), 7f, Z), oscura, TABLONES, colorDetalle = juntas),
            PiezaVisible(Piezas.rampa(Vec3(5f, 14f, b.zc), Vec3(-1.5f, 10f, b.zc), 7f, Z), oscura, TABLONES, colorDetalle = juntas),
            PiezaVisible(Piezas.rampa(Vec3(0f, 6f, b.zb), Vec3(0f, 0.25f, b.zLengua), 10f, X, rest = 0.3f, fric = 0.12f), oscura, TABLONES, colorDetalle = juntas),
            // Bandeja: paredes bajas de tablones; el frente más bajo para ver adentro.
            pared(Piezas.caja(-b.w, 0f, b.zf, -5.6f, 4f, b.zf + 0.6f)),
            pared(Piezas.caja(5.6f, 0f, b.zf, b.w, 4f, b.zf + 0.6f)),
            pared(Piezas.caja(-b.w, 0f, b.zf, -b.w + 0.6f, 4f, b.zFrente)),
            pared(Piezas.caja(b.w - 0.6f, 0f, b.zf, b.w, 4f, b.zFrente)),
            pared(Piezas.caja(-b.w, 0f, b.zFrente - 0.6f, b.w, 3f, b.zFrente))
        )
        // Flejes de hierro que abrazan la torre (frente y costados).
        for (y in listOf(5.9f, 22.6f)) {
            piezas += PiezaVisible(Piezas.caja(-5.75f, y, b.zSalida, 5.75f, y + 0.55f, b.zSalida + 0.14f), hierro, LISO, colisiona = false)
            piezas += PiezaVisible(Piezas.caja(-5.75f, y, b.zf + 0.2f, -5.6f, y + 0.55f, b.zSalida + 0.14f), hierro, LISO, colisiona = false)
            piezas += PiezaVisible(Piezas.caja(5.6f, y, b.zf + 0.2f, 5.75f, y + 0.55f, b.zSalida + 0.14f), hierro, LISO, colisiona = false)
        }
        // Corona: esquinas en «L» y una almena central, adelante y atrás.
        piezas += almenas(-5.6f, 5.6f, b.zf, b.zb, h, madera, TABLONES, juntas)
        piezas += almenas(-5.6f, 5.6f, b.zFront, b.zSalida, h, madera, TABLONES, juntas)
        val brazo = 11.2f / 5f - 0.6f  // el de la «L» sobre el costado: igual de largo que el del frente
        for (x in listOf(-5.6f, 5f)) for (z in listOf(b.zb, b.zFront - brazo)) {
            piezas += PiezaVisible(Piezas.caja(x, h, z, x + 0.6f, h + 1.2f, z + brazo), madera, TABLONES, colisiona = false, colorDetalle = juntas)
        }
        piezas += almenas(-b.w, -b.w + 0.6f, b.zSalida, b.zFrente, 4f, madera, TABLONES, juntas)
        piezas += almenas(b.w - 0.6f, b.w, b.zSalida, b.zFrente, 4f, madera, TABLONES, juntas)
        // Velas sobre las paredes del fondo de la bandeja.
        val velas = listOf(-(b.w + 5.6f) / 2f, (b.w + 5.6f) / 2f).map { x ->
            piezas += PiezaVisible(Piezas.caja(x - 0.35f, 4f, b.zf - 0.05f, x + 0.35f, 6.1f, b.zf + 0.65f), 0xFFEFE2C0L, LISO, colisiona = false)
            LuzPuntual(Vec3(x, 6.6f, b.zf + 0.3f), 0xFFFFA347L, alcance = 9f, intensidad = 1.15f, visible = true)
        }
        val ambiente = Ambiente(
            fondoArriba = 0xFF1F4A36L, fondoAbajo = 0xFF07140EL, fondoLiso = 0xFF132F22L,
            ambiente = 0xFF6E6660L, luzPrincipal = 0xFFCDBCA8L,
            luces = velas + LuzPuntual(Vec3(0f, 16f, b.zFrente + 4f), 0xFFFFB463L, alcance = 22f, intensidad = 0.45f),
            resplandores = listOf(
                Resplandor(0.14f, 0.10f, 0.07f, 0x90FFB347L), Resplandor(0.36f, 0.04f, 0.05f, 0x70FFC46BL),
                Resplandor(0.66f, 0.08f, 0.06f, 0x80FFB347L), Resplandor(0.88f, 0.16f, 0.08f, 0x70FFA040L),
                Resplandor(0.5f, 0.5f, 0.7f, 0x30FF9A3CL)
            ),
            brilloAberturas = 0x26FFB45AL
        )
        return ModeloTorre(
            "madera", nombre("madera"), "Roble de taberna con flejes de hierro, ventanas con parteluz y velas.",
            piezas, colorPiso = 0xFF4A2E1EL, materialPiso = MaterialMesa.MADERA, altoTecho = 70f,
            zonaTorre = b.zonaTorre, zonaCaida = b.zonaCaida, alturaCaida = 23.5f, puntoRescate = b.rescate,
            zonaBoca = b.zonaBoca, zonaBandeja = b.zonaBandeja,
            ambiente = ambiente, piso = piso(mesa), acabadoPiso = TABLONES, detallePiso = 0xFF22140CL
        )
    }

    /** Alto visible del muro de la bandeja del castillo. */
    private const val ALTO_MURO = 3.2f

    /**
     * El recorrido del muro del castillo (eje del muro, en el piso): de [apoyo], sobre el costado derecho de
     * la torre, sigue derecho hasta tocar el círculo de radio [radio] centrado en z = [zt], lo recorre por
     * delante y vuelve simétrico al costado izquierdo. La recta es tangente al círculo, así no hace esquina.
     */
    private fun muroHastaLaTorre(radio: Float, zt: Float, apoyo: Vec3): List<Vec3> {
        val distancia = hypot(apoyo.x, apoyo.z - zt)
        val inicio = atan2(apoyo.z - zt, apoyo.x) + if (distancia > radio) acos(radio / distancia) else 0f
        val fin = PI.toFloat() - inicio
        val tramos = ceil((fin - inicio) / (PI.toFloat() / 8f)).toInt()
        // Los vértices van un poco afuera del círculo: así el medio de cada tramo queda sobre él.
        val r = radio / cos((fin - inicio) / tramos / 2f)
        val arco = (0..tramos).map { k ->
            val a = inicio + (fin - inicio) * k / tramos
            Vec3(r * cos(a), 0f, zt + r * sin(a))
        }
        val medio = (apoyo + arco.first()) * 0.5f
        fun espejo(p: Vec3) = Vec3(-p.x, 0f, p.z)
        return listOf(apoyo, medio) + arco + listOf(espejo(medio), espejo(apoyo))
    }

    /**
     * Castillo de muralla: piedra gastada con musgo, almenas alrededor, puerta en arco, ventanas
     * góticas y troneras sólo en el frente, antorchas de fuego violeta y niebla en lo alto.
     */
    private fun castillo(mesa: ConfigMesa): ModeloTorre {
        val b = Base(mesa)
        val h = 28f
        val piedra = 0xFF8C8D8FL
        val escalon = 0xFF6F7073L
        val juntas = 0xFF2C2D30L
        val musgo = 0xFF56663AL
        val piezas = mutableListOf(
            // Interior físico cuadrado (invisible); la forma visible es el octógono de piedra.
            PiezaVisible(Piezas.caja(-5.6f, 0f, b.zf, 5.6f, h, b.zb), piedra, INVISIBLE),
            PiezaVisible(Piezas.caja(-5.6f, 0f, b.zb, -5f, h, b.zSalida), piedra, INVISIBLE),
            PiezaVisible(Piezas.caja(5f, 0f, b.zb, 5.6f, h, b.zSalida), piedra, INVISIBLE),
            PiezaVisible(Piezas.caja(-5f, 5.5f, b.zFront, 5f, h, b.zSalida), piedra, INVISIBLE),
            PiezaVisible(Piezas.rampa(Vec3(-5f, 24.5f, b.zc), Vec3(1.5f, 21f, b.zc), 7f, Z, fric = 0.2f), escalon, PIEDRA, colorDetalle = juntas),
            PiezaVisible(Piezas.rampa(Vec3(5f, 18f, b.zc), Vec3(-1.5f, 14.5f, b.zc), 7f, Z, fric = 0.2f), escalon, PIEDRA, colorDetalle = juntas),
            PiezaVisible(Piezas.rampa(Vec3(-5f, 12.5f, b.zc), Vec3(1.5f, 9f, b.zc), 7f, Z, fric = 0.2f), escalon, PIEDRA, colorDetalle = juntas),
            PiezaVisible(Piezas.rampa(Vec3(0f, 5.3f, b.zb), Vec3(0f, 0.25f, b.zLengua), 10f, X, rest = 0.3f, fric = 0.12f), escalon, PIEDRA, colorDetalle = juntas)
        )
        // Torre octogonal de muralla. Sólo el frente tiene aberturas: la puerta (abarca las caras
        // centrales), dos ventanas góticas sobre la puerta y troneras en las caras de los costados.
        val n = 8
        val r = 6.3f
        val largo = 2f * r * tan(PI / n).toFloat() + 0.3f
        val puerta = Abertura.Puerta(-5f, 5f, yArranque = 5.5f, arco = 2.2f)
        val luces = mutableListOf<LuzPuntual>()
        for (k in 0 until n) {
            val fi = (2.0 * PI * k / n + PI / n).toFloat()
            val afuera = Vec3(cos(fi), 0f, sin(fi))
            val centro = Vec3(r * cos(fi), h / 2f, b.zc + r * sin(fi))
            val frente = sin(fi) > 0.3f
            val central = sin(fi) > 0.8f
            val giro = -(fi + CUARTO)
            val aberturas = when {
                central -> listOf(
                    puerta,
                    Abertura.Ventana(-0.85f, 0.85f, 19.2f, 22.4f, arco = 1.5f, apuntado = true),
                    Abertura.Ventana(-0.85f, 0.85f, 11.6f, 14.6f, arco = 1.5f, apuntado = true)
                )
                frente -> listOf(
                    puerta,
                    Abertura.Ventana(-0.32f, 0.32f, 15.2f, 18.6f, arco = 0.35f, apuntado = true),
                    Abertura.Ventana(-0.32f, 0.32f, 7.4f, 10.6f, arco = 0.35f, apuntado = true)
                )
                else -> emptyList()
            }
            piezas += PiezaVisible(
                Piezas.segmento(centro, largo, h, 0.8f, giro), piedra, PIEDRA, colisiona = false, colorDetalle = juntas,
                aberturas = aberturas, haciaAfuera = afuera, colorMusgo = musgo
            )
            piezas += PiezaVisible(
                Piezas.segmento(Vec3(centro.x, h + 0.7f, centro.z), largo * 0.45f, 1.4f, 0.9f, giro),
                piedra, PIEDRA, colisiona = false, colorDetalle = juntas, colorMusgo = musgo
            )
            // Antorchas de fuego violeta a los lados de la puerta, en las caras de los costados.
            if (frente && !central) {
                val tangente = Vec3(-sin(fi), 0f, cos(fi))
                val lado = if (cos(fi) > 0f) 1f else -1f
                val u = (lado * 6.1f - centro.x) / tangente.x
                val base = Vec3(centro.x + tangente.x * u, 0f, centro.z + tangente.z * u) + afuera * 0.55f
                piezas += PiezaVisible(
                    Piezas.caja(base.x - 0.18f, 3.3f, base.z - 0.18f, base.x + 0.18f, 4.5f, base.z + 0.18f),
                    0xFF2A2420L, LISO, colisiona = false
                )
                luces += LuzPuntual(Vec3(base.x, 5.0f, base.z), if (lado < 0f) 0xFFC77DFFL else 0xFF9D6BFFL, alcance = 8f, intensidad = 1.2f, visible = true)
            }
        }
        // Bandeja: un muro curvo que sale de un costado de la torre, da la vuelta y llega al otro. Se queda
        // pegado a la torre aunque la mesa sea muy profunda: lo que sobra adelante queda sin piso.
        val rr = minOf(b.w - 0.6f, (b.zFrente - b.zSalida) / 2f + 1.5f)
        val zt = minOf((b.zSalida + b.zFrente) / 2f, b.zSalida + rr * 0.95f)
        val muro = muroHastaLaTorre(rr, zt, Vec3(5.7f, 0f, b.zSalida - 1.6f))
        for ((p, q) in muro.zipWithNext()) {
            val tramo = q - p
            val centro = (p + q) * 0.5f
            val giro = -atan2(tramo.z, tramo.x)
            val lr = tramo.longitud + 0.25f
            piezas += PiezaVisible(
                Piezas.segmento(centro + Vec3(0f, ALTO_MURO / 2f, 0f), lr, ALTO_MURO, 0.9f, giro),
                piedra, PIEDRA, colisiona = false, colorDetalle = juntas, colorMusgo = musgo
            )
            // Lo que frena a los dados es más alto que el muro: ninguno salta afuera ni queda montado arriba.
            piezas += PiezaVisible(Piezas.segmento(centro + Vec3(0f, 20f, 0f), lr, 40f, 0.9f, giro), piedra, INVISIBLE)
        }
        val ambiente = Ambiente(
            // Noche violeta (Lucas, 12/12): el gris claro de antes se confundía con la piedra.
            fondoArriba = 0xFF2B2358L, fondoAbajo = 0xFF0C0920L, fondoLiso = 0xFF2E2840L,
            ambiente = 0xFF66647AL, luzPrincipal = 0xFF9C9CAEL,
            luces = luces + listOf(
                LuzPuntual(Vec3(-7.5f, 0.6f, b.zSalida + 3f), 0xFFB050FFL, alcance = 13f, intensidad = 1.1f),
                LuzPuntual(Vec3(7.5f, 0.6f, b.zSalida + 3f), 0xFF34D8C4L, alcance = 13f, intensidad = 0.9f)
            ),
            resplandores = listOf(
                Resplandor(0.5f, 0.28f, 0.55f, 0x586F5BD6L), Resplandor(0.5f, 0.95f, 0.5f, 0x507A35C0L)
            ),
            niebla = 0xFFB2B4C2L,
            brilloAberturas = 0x229A5CFFL
        )
        return ModeloTorre(
            "castillo", nombre("castillo"), "Torre de muralla con musgo, puerta en arco, ventanas góticas y antorchas.",
            piezas, colorPiso = 0xFF55565CL, materialPiso = MaterialMesa.MADERA, altoTecho = 70f,
            zonaTorre = b.zonaTorre, zonaCaida = b.zonaCaida, alturaCaida = 26f, puntoRescate = Vec3(0f, 0f, zt),
            zonaBoca = b.zonaBoca,
            // Antes de lanzar, los dados esperan dentro del aro.
            zonaBandeja = floatArrayOf(-rr * 0.68f, zt - rr * 0.4f, rr * 0.68f, zt + rr * 0.68f),
            ambiente = ambiente, piso = piso(mesa), acabadoPiso = PIEDRA, detallePiso = 0xFF2A2B2FL,
            perimetro = muro
        )
    }

    /**
     * Caja de cueros naturales cosidos a mano (12/12): frente miel, laterales coñac, ribete chocolate y
     * canto oscuro, como las capas de un llavero de cuero. Por dentro se ve el revés, gamuza chocolate.
     * Antes era ciruela casi tan oscura como el fondo y en un Galaxy A12 se perdía (F1).
     */
    private fun cuero(mesa: ConfigMesa): ModeloTorre {
        val b = Base(mesa)
        val h = 18f
        val cuero = 0xFFA8582CL      // coñac: laterales y bandeja
        val miel = 0xFFCF9040L       // frente de la torre
        val chocolate = 0xFF5A3024L  // ribete
        val canto = 0xFF7A4528L
        val costura = 0xFFF0D3A0L
        val gamuza = 0xFF5E3A26L
        // Cuero por fuera, gamuza (el revés) en las caras que dan al interior de la torre.
        val interior = Vec3(0f, h / 2f, b.zc)
        fun pared(p: PiezaEscenario) = PiezaVisible(p, cuero, COSTURA, colorDetalle = costura, colorCanto = canto)
        fun paredForrada(p: PiezaEscenario) =
            PiezaVisible(p, cuero, COSTURA, colorDetalle = costura, colorInterior = gamuza, puntoInterior = interior, acabadoInterior = GAMUZA, colorCanto = canto)
        val piezas = mutableListOf(
            paredForrada(Piezas.caja(-5.6f, 0f, b.zf, 5.6f, h, b.zb)),
            paredForrada(Piezas.caja(-5.6f, 0f, b.zb, -5f, h, b.zSalida)),
            paredForrada(Piezas.caja(5f, 0f, b.zb, 5.6f, h, b.zSalida)),
            PiezaVisible(
                Piezas.caja(-5f, 6f, b.zFront, 5f, h, b.zSalida), miel, COSTURA, colorDetalle = costura, colorCanto = canto,
                // Ventana de medio punto con ribete y doble pespunte, centrada: 0,9 cm entre su costura y la de la pared, arriba y abajo.
                aberturas = listOf(Abertura.Ventana(-2.3f, 2.3f, 8.22f, 13.48f, arco = 2.3f, ribete = chocolate, costura = costura))
            ),
            PiezaVisible(Piezas.rampa(Vec3(-5f, 14f, b.zc), Vec3(1.5f, 10f, b.zc), 7f, Z, sup = Superficie.MESA, rest = 0.2f, fric = 0.3f), gamuza, GAMUZA),
            // Rampa de salida algo más resbaladiza: los dados salen con envión a la bandeja.
            PiezaVisible(Piezas.rampa(Vec3(0f, 6f, b.zb), Vec3(0f, 0.25f, b.zLengua), 10f, X, sup = Superficie.MESA, rest = 0.25f, fric = 0.12f), gamuza, GAMUZA)
        )
        // Bandeja con laterales curvos: alturas que bajan hacia el frente, como la ola del modelo. La última
        // es la del frente, para que las dos paredes se unan en un corte a 45°.
        val frente = 2.6f
        val alturas = listOf(7f, 5.5f, 4f, 3f, frente, frente)
        // Los laterales terminan contra la pared del frente: si la pisan, sus cantos y costuras asoman en las esquinas.
        val tramo = (b.zFrente - 0.7f - b.zf) / alturas.size
        alturas.forEachIndexed { k, alto ->
            val z0 = b.zf + k * tramo
            piezas += pared(Piezas.caja(-b.w, 0f, z0, -b.w + 0.7f, alto, z0 + tramo)).copy(pespunte = false)
            piezas += pared(Piezas.caja(b.w - 0.7f, 0f, z0, b.w, alto, z0 + tramo)).copy(pespunte = false)
        }
        piezas += pared(Piezas.caja(-b.w, 0f, b.zFrente - 0.7f, b.w, frente, b.zFrente)).copy(pespunte = false)
        piezas += pared(Piezas.caja(-b.w, 0f, b.zf, -5.6f, 7f, b.zf + 0.7f)).copy(pespunte = false)
        piezas += pared(Piezas.caja(5.6f, 0f, b.zf, b.w, 7f, b.zf + 0.7f)).copy(pespunte = false)
        // Costuras de la bandeja: el pespunte de los laterales sigue el contorno escalonado y las
        // esquinas son cortes a 45° unidos con una costura en X que abraza la arista.
        val costuras = mutableListOf<CosturaCuero>()
        val m = 0.42f       // del borde al pespunte
        val aguja = 0.42f   // de la arista a los agujeros de la X
        val libre = 0.85f   // lugar que deja el pespunte para la X
        fun cruz(x: Float, z: Float, alto: Float, haciaA: Vec3, haciaB: Vec3, normalA: Vec3, normalB: Vec3) =
            CosturaCuero.Cruz(Vec3(x, 0.32f, z), Vec3(x, alto - 0.32f, z), haciaA * aguja, haciaB * aguja, normalA, normalB, costura, cuero)
        val zAtras = b.zf + 0.7f
        val zAdelante = b.zFrente - 0.7f
        /** Pespunte del contorno escalonado de un lateral, sobre la cara en [x], de [desde] a [hasta]. */
        fun contornear(x: Float, normal: Vec3, desde: Float, hasta: Float, primero: Int = 0) {
            var contorno = mutableListOf(Vec3(x, alturas[primero] - m, desde))
            fun cerrar() { costuras += CosturaCuero.Pespunte(contorno, normal, costura, cuero) }
            for (k in primero until alturas.size - 1) {
                val z = b.zf + (k + 1) * tramo
                val baja = alturas[k] - alturas[k + 1]
                if (baja == 0f) continue
                if (baja < 0.8f) {
                    // Escalón bajo: no entra la «L» sin enredarse; cada altura lleva su línea.
                    contorno += Vec3(x, alturas[k] - m, z - 0.1f)
                    cerrar()
                    contorno = mutableListOf(Vec3(x, alturas[k + 1] - m, z + 0.1f))
                } else {
                    // «L»: el escalón se cose del lado de la parte más alta.
                    contorno += Vec3(x, alturas[k] - m, z - m)
                    contorno += Vec3(x, alturas[k + 1] - m, z - m)
                }
            }
            contorno += Vec3(x, alturas.last() - m, hasta)
            cerrar()
        }
        for (lado in listOf(-1f, 1f)) {
            val x = lado * (b.w - 0.7f)
            val adentro = Vec3(-lado, 0f, 0f)
            val afuera = adentro * -1f
            // En la esquina del fondo el lateral se ve casi de perfil: los agujeros van más lejos de la arista
            // y más altos, para que desde la cámara también ahí se lea la X.
            val lejos = tramo * 0.34f
            val sube = lejos * 0.5f
            // En el primer tramo la X ya marca el borde: el pespunte arranca en el segundo.
            contornear(x, adentro, b.zf + tramo + 0.1f, zAdelante - libre, primero = 1)
            contornear(lado * b.w, afuera, b.zf + libre, b.zFrente - libre)
            costuras += CosturaCuero.Pespunte(listOf(Vec3(x, m, zAtras + libre), Vec3(x, m, zAdelante - libre)), adentro, costura, cuero)
            costuras += CosturaCuero.Pespunte(listOf(Vec3(lado * b.w, m, b.zf + libre), Vec3(lado * b.w, m, b.zFrente - libre)), afuera, costura, cuero)
            // Pared del fondo, a los costados de la torre: borde de arriba, el de la torre y el de abajo.
            val junto = lado * (5.6f + m)
            val esquina = x - lado * libre
            costuras += CosturaCuero.Pespunte(
                listOf(Vec3(esquina, alturas.first() - m, zAtras), Vec3(junto, alturas.first() - m, zAtras), Vec3(junto, m, zAtras), Vec3(esquina, m, zAtras)),
                Z, costura, cuero
            )
            // Esquinas por dentro: atrás y adelante.
            costuras += cruz(x, zAtras, alturas.first() - sube / 2f, Z, adentro, adentro, Z)
                .copy(haciaA = Z * lejos, haciaB = adentro * 0.42f, subeA = sube, paso = 0.95f, grosor = 0.11f)
            // La de adelante sólo se ve desde arriba, en el resultado: mini X, con los cueros bien juntos.
            costuras += cruz(x, zAdelante, frente, Z * -1f, adentro, adentro, Z * -1f)
                .copy(haciaA = Z * -0.17f, haciaB = adentro * 0.17f, paso = 0.4f, grosor = 0.06f)
            // Las mismas esquinas por fuera.
            costuras += cruz(lado * b.w, b.zFrente, frente, adentro, Z * -1f, Z, afuera)
            costuras += cruz(lado * b.w, b.zf, alturas.first(), adentro, Z, Z * -1f, afuera)
            for ((fuera, dentro, y) in listOf(Triple(b.zFrente, zAdelante, frente), Triple(b.zf, zAtras, alturas.first()))) {
                costuras += CosturaCuero.Inglete(Vec3(lado * b.w, y, fuera), Vec3(x, y, dentro), Vec3.ARRIBA, costura, canto)
            }
        }
        for ((z, normal, esquina) in listOf(Triple(b.zFrente, Z, b.w), Triple(zAdelante, Z * -1f, b.w - 0.7f))) for (y in listOf(m, frente - m)) {
            val hasta = esquina - libre
            costuras += CosturaCuero.Pespunte(listOf(Vec3(-hasta, y, z), Vec3(hasta, y, z)), normal, costura, cuero)
        }
        val ambiente = Ambiente(
            fondoArriba = 0xFF1C3160L, fondoAbajo = 0xFF070C1CL, fondoLiso = 0xFF111E3EL,
            ambiente = 0xFF6E6468L, luzPrincipal = 0xFFC4B6A8L,
            luces = listOf(
                LuzPuntual(Vec3(-6.5f, 0.5f, b.zSalida + 3f), 0xFFFFC890L, alcance = 14f, intensidad = 0.96f),
                LuzPuntual(Vec3(6.5f, 0.5f, b.zSalida + 3f), 0xFFFFB070L, alcance = 14f, intensidad = 0.96f),
                LuzPuntual(Vec3(0f, 20f, b.zf - 2f), 0xFFFFD9A0L, alcance = 16f, intensidad = 0.4f)
            ),
            resplandores = listOf(
                Resplandor(0.12f, 0.95f, 0.45f, 0x603878D0L), Resplandor(0.88f, 0.92f, 0.45f, 0x604058C0L),
                Resplandor(0.5f, 0.0f, 0.6f, 0x4090B8FFL)
            ),
            brilloAberturas = 0x1EFFC890L
        )
        return ModeloTorre(
            "cuero", nombre("cuero"), "Cueros naturales cosidos a mano, ventana ribeteada e interior de gamuza.",
            piezas, colorPiso = 0xFF3E271BL, materialPiso = MaterialMesa.LONA, altoTecho = 70f,
            zonaTorre = b.zonaTorre, zonaCaida = b.zonaCaida, alturaCaida = 16.5f, puntoRescate = b.rescate,
            zonaBoca = b.zonaBoca, zonaBandeja = b.zonaBandeja,
            ambiente = ambiente, piso = piso(mesa), acabadoPiso = GAMUZA, detallePiso = 0xFF1A0B26L, costuras = costuras
        )
    }
}
