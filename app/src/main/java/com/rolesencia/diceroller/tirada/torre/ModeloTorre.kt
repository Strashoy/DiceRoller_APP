package com.rolesencia.diceroller.tirada.torre

import com.rolesencia.diceroller.fisica.EscenarioFisico
import com.rolesencia.diceroller.fisica.PiezaEscenario
import com.rolesencia.diceroller.fisica.Quat
import com.rolesencia.diceroller.fisica.Superficie
import com.rolesencia.diceroller.fisica.Vec3
import com.rolesencia.diceroller.sensorial.MaterialMesa
import kotlin.math.abs

/** Cómo se dibuja una pieza: el patrón que se le pinta encima a cada cara. */
enum class Acabado {
    LISO,
    /** Ladrillos en hilera. */
    LADRILLO,
    /** Tablones de madera con veta, trabados (taberna). */
    TABLONES,
    /** Piedras irregulares con variación de tono (castillo). */
    PIEDRA,
    /** Cuero con costura de color en el borde de cada cara. */
    COSTURA,
    /** El revés del cuero: pelusa corta (piso de la bandeja y forro). */
    GAMUZA,
    /** Pared frontal en corte: casi transparente para ver los dados caer adentro. */
    VIDRIO,
    /** Sólo choca: no se dibuja (la forma visible es otra pieza). */
    INVISIBLE
}

/** Pieza de una torre con su aspecto. Si [colisiona] es false es sólo decorado (almenas, forros). */
data class PiezaVisible(
    val pieza: PiezaEscenario,
    val color: Long,
    val acabado: Acabado,
    val colisiona: Boolean = true,
    /** Color de la costura o de las juntas. */
    val colorDetalle: Long = 0xFF000000L,
    /** Si no es nulo, las caras que miran hacia [puntoInterior] se pintan de este color (forro). */
    val colorInterior: Long? = null,
    val puntoInterior: Vec3? = null,
    /** Cómo se pintan las caras del forro. */
    val acabadoInterior: Acabado = Acabado.LISO,
    /** Color de las caras finas (el canto del cuero); null = el mismo de la pieza. */
    val colorCanto: Long? = null,
    /** false = sin el pespunte automático en el borde de cada cara: lo lleva aparte ([ModeloTorre.costuras]). */
    val pespunte: Boolean = true,
    /** Aberturas (ventanas, puerta) en la cara que mira hacia [haciaAfuera]. */
    val aberturas: List<Abertura> = emptyList(),
    val haciaAfuera: Vec3 = Vec3(0f, 0f, 1f),
    /** Si no es nulo, algunas piedras llevan musgo de este color (más cerca del suelo). */
    val colorMusgo: Long? = null
)

/**
 * Hueco en la cara de una pieza por donde se ven caer los dados. Coordenadas de la cara:
 * `u` horizontal (cm desde el centro de la cara, hacia la derecha mirándola de frente) e `y` la
 * altura del mundo.
 */
sealed class Abertura {
    /**
     * Ventana con arco ([arco] = alto del arco; [apuntado] = gótico) y, si [parteluz], cruz de madera.
     * Con [ribete], el borde lleva una tira de cuero de ese color con doble pespunte [costura].
     */
    data class Ventana(val u0: Float, val u1: Float, val y0: Float, val y1: Float, val arco: Float,
                       val apuntado: Boolean = false, val parteluz: Boolean = false,
                       val ribete: Long? = null, val costura: Long? = null) : Abertura()

    /** Puerta en arco medida en X del mundo (abarca varias caras de una torre redonda). */
    data class Puerta(val x0: Float, val x1: Float, val yArranque: Float, val arco: Float) : Abertura()
}

/** Costuras que no siguen el borde de una sola cara. [pared]: color del cuero sobre el que van. */
sealed class CosturaCuero {
    abstract val hilo: Long
    abstract val pared: Long

    /** Pespunte por [puntos], con las puntadas repartidas en cada tramo y en «L» en los codos. */
    data class Pespunte(val puntos: List<Vec3>, val normal: Vec3, override val hilo: Long, override val pared: Long) : CosturaCuero()

    /**
     * Costura en X que une las dos paredes de una esquina, con la arista en [abajo]–[arriba]. Por dentro,
     * cada hebra va tirante de un agujero al de la otra pared; por fuera dobla en la arista, así que
     * mirando una sola pared se ve un zigzag. Los agujeros van a [haciaA] y [haciaB] de la arista; los de A, además,
     * [subeA] más arriba al pie de la esquina y la mitad en el borde. [paso]: alto de cada cruz; [grosor]: el del hilo.
     */
    data class Cruz(val abajo: Vec3, val arriba: Vec3, val haciaA: Vec3, val haciaB: Vec3, val normalA: Vec3, val normalB: Vec3,
                    override val hilo: Long, override val pared: Long, val subeA: Float = 0f, val paso: Float = 0.72f, val grosor: Float = 0.12f) : CosturaCuero()

    /** Corte a 45° (inglete) donde se encuentran dos paredes: la línea de la junta, de [a] a [b]. */
    data class Inglete(val a: Vec3, val b: Vec3, val normal: Vec3, override val hilo: Long, override val pared: Long) : CosturaCuero()
}

/** Luz puntual del ambiente; si [visible], se dibuja la llama (vela, antorcha). */
data class LuzPuntual(val posicion: Vec3, val color: Long, val alcance: Float, val intensidad: Float, val visible: Boolean = false)

/** Resplandor de fondo en coordenadas de pantalla (fracciones del lienzo). */
data class Resplandor(val x: Float, val y: Float, val radio: Float, val color: Long)

/**
 * Iluminación y atmósfera de una torre. Los colores de [ambiente] y [luzPrincipal] multiplican al
 * color de cada superficie; las [luces] suman su color con la distancia. La [niebla] aclara lo alto.
 */
data class Ambiente(
    val fondoArriba: Long,
    val fondoAbajo: Long,
    val ambiente: Long,
    val luzPrincipal: Long,
    val luces: List<LuzPuntual> = emptyList(),
    val resplandores: List<Resplandor> = emptyList(),
    val niebla: Long? = null,
    /** Brillo tenue que se ve a través de las aberturas (luz del interior). */
    val brilloAberturas: Long = 0x00000000L,
    /** Fondo de un solo color para las imágenes de Discord (la pantalla usa el degradado). */
    val fondoLiso: Long = fondoAbajo
)

/**
 * Una torre de dados lista para simular y dibujar.
 * Los dados se sueltan en [zonaCaida] (x0, z0, x1, z1) a partir de la altura [alturaCaida],
 * bajan por las rampas y salen por la abertura frontal a la bandeja.
 */
class ModeloTorre(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val piezas: List<PiezaVisible>,
    val colorPiso: Long,
    /** Material del piso de la bandeja para el sonido. */
    val materialPiso: MaterialMesa,
    val altoTecho: Float,
    /** Rectángulo (x0, z0, x1, z1) que ocupa la torre. */
    val zonaTorre: FloatArray,
    val zonaCaida: FloatArray,
    val alturaCaida: Float,
    val puntoRescate: Vec3,
    /** Rectángulo (x0, z0, x1, z1) justo frente a la salida (donde se forma la cola de dados). */
    val zonaBoca: FloatArray,
    /** Rectángulo (x0, z0, x1, z1) de la bandeja donde se muestran los dados antes de lanzar. */
    val zonaBandeja: FloatArray,
    val ambiente: Ambiente = Ambiente(0xFF101820L, 0xFF060A10L, 0xFF737373L, 0xFF8C8C8CL),
    /** Rectángulo (x0, z0, x1, z1) del piso de la bandeja y su acabado. */
    val piso: FloatArray = zonaTorre,
    val acabadoPiso: Acabado = Acabado.LISO,
    val detallePiso: Long = 0xFF000000L,
    val costuras: List<CosturaCuero> = emptyList(),
    /**
     * Borde del piso cuando la bandeja no es rectangular (una figura convexa, a la altura del piso): no se
     * dibuja piso más allá. Vacío = el piso llega a todo el rectángulo [piso].
     */
    val perimetro: List<Vec3> = emptyList()
) {
    /** [reparto]: cómo se abren los dados en la bandeja al salir (ver [RepartoBandeja]). */
    fun escenarioFisico(reparto: Reparto = Reparto.NINGUNO) = EscenarioFisico(
        piezas = piezas.filter { it.colisiona }.map { it.pieza },
        altoTecho = altoTecho,
        zonaTorre = zonaTorre,
        puntoRescate = puntoRescate,
        zonaBoca = zonaBoca,
        zonaBandeja = zonaBandeja,
        inclinacion = Math.toRadians(reparto.inclinacionGrados.toDouble()).toFloat(),
        abanico = reparto.abanico
    )
}

/** Ayudas geométricas para armar torres con cajas. Unidades: cm. */
internal object Piezas {

    /** Caja alineada a los ejes entre dos esquinas. */
    fun caja(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, sup: Superficie = Superficie.PARED,
             rest: Float = 0.35f, fric: Float = 0.25f) = PiezaEscenario(
        centro = Vec3((x0 + x1) / 2f, (y0 + y1) / 2f, (z0 + z1) / 2f),
        mitad = Vec3(abs(x1 - x0) / 2f, abs(y1 - y0) / 2f, abs(z1 - z0) / 2f),
        superficie = sup, restitucion = rest, friccion = fric
    )

    /**
     * Rampa plana cuya cara superior va del punto [alto] al punto [bajo] (sus centros de borde),
     * con [ancho] en la dirección horizontal [ejeAncho] y [grosor] hacia abajo.
     */
    fun rampa(alto: Vec3, bajo: Vec3, ancho: Float, ejeAncho: Vec3, grosor: Float = 0.6f,
              sup: Superficie = Superficie.PARED, rest: Float = 0.3f, fric: Float = 0.22f): PiezaEscenario {
        val d = bajo - alto
        val largo = d.longitud
        var eje = ejeAncho.normalizado()
        var rot = Quat.entrePares(Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), d.normalizado(), eje)
        if (rot.rotar(Vec3.ARRIBA).y < 0f) {
            eje = -eje
            rot = Quat.entrePares(Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), d.normalizado(), eje)
        }
        val arriba = rot.rotar(Vec3.ARRIBA)
        return PiezaEscenario(
            centro = (alto + bajo) * 0.5f - arriba * (grosor / 2f),
            mitad = Vec3(largo / 2f, grosor / 2f, ancho / 2f),
            rotacion = rot, superficie = sup, restitucion = rest, friccion = fric
        )
    }

    /** Segmento de pared vertical girado alrededor del eje Y (para torres redondas y bandejas curvas). */
    fun segmento(centro: Vec3, largo: Float, alto: Float, grosor: Float, anguloY: Float, sup: Superficie = Superficie.PARED) =
        PiezaEscenario(
            centro = centro,
            mitad = Vec3(largo / 2f, alto / 2f, grosor / 2f),
            rotacion = Quat.desdeEjeAngulo(Vec3.ARRIBA, anguloY),
            superficie = sup, restitucion = 0.35f, friccion = 0.25f
        )
}
