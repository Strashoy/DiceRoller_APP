package com.rolesencia.diceroller.domain.rendimiento

/**
 * Cuántos dados van fluidos en este teléfono, medido con las tiradas reales (20/12/2026, opción A de Lucas).
 *
 * No es un tope: el tope duro sigue en [TOPE] para todos. El límite medido solo sirve para avisar, una vez, al sumar
 * más dados de los que el teléfono mueve fluido. Nunca impide sumar ni tirar, ni quita dados elegidos.
 *
 * Se mide aparte en cada lugar (la bandeja y cada torre; 20/12): en un Galaxy A12 la bandeja mueve fluido el doble de
 * dados que una torre, y las torres tampoco cuestan lo mismo entre sí. Con un número compartido el límite subiría y
 * bajaría según dónde se tire. Las dos superficies de la bandeja cuestan igual: cuentan como un solo lugar.
 *
 * Solo cuenta la **caída**: los cuadros con la cámara quieta, desde que se mueven los dados hasta que se asientan. El
 * paso de cámara a la vista de arriba, el corte al lanzar y la vuelta a la torre no entran (la mesa no los manda): ese
 * paso es lento en las torres con cualquier cantidad de dados y daría lentas falsas.
 */
object LugarFluidez {
    const val BANDEJA = "bandeja"

    /** El lugar de la medición: el id de la torre ("madera", "castillo", "cuero") o la bandeja. */
    fun de(torre: String?): String = torre ?: BANDEJA
}

/**
 * @param limite cuántos dados van fluidos; null = sin límite conocido (nunca hubo dos tiradas lentas seguidas).
 * @param fluidas cantidades de dados con las que hubo una tirada fluida (sirven para elegir el límite al bajar).
 */
data class EstadoFluidez(
    val limite: Int? = null,
    val fluidas: Set<Int> = emptySet(),
    val lentasSeguidas: Int = 0,
    val menorLenta: Int = Int.MAX_VALUE,
    val buenasArriba: Int = 0,
    val menorBuenaArriba: Int = Int.MAX_VALUE
)

object Fluidez {
    /** El tope duro de dados en la versión de Play (`DiceRollerUiState.MAX_DADOS`; la copia de medición usa 100). */
    const val TOPE = 30

    /** Por debajo de esto (mediana de la caída) la tirada es lenta: se traba. */
    const val LENTA = 20f

    /**
     * Margen para el redondeo de la pantalla: a 60 Hz los cuadros llegan cada 16,7 ms, así que la mediana cae en
     * escalones (60, 30, 20, 15 cuadros/s). Una tirada a 20 justos medía a veces 19,96 y contaba como lenta
     * (Galaxy A12, 20/12). Con el margen, 20 es aceptable y la siguiente (15) es lenta.
     */
    const val MARGEN = 0.5f

    /** Para volver a subir hace falta margen: así el límite no rebota entre dos valores. */
    const val BUENA_PARA_SUBIR = 24f

    /** Cuántas tiradas seguidas hacen falta para bajar o subir: una sola puede ser mala suerte (teléfono caliente). */
    const val SEGUIDAS = 2

    /** Una tirada cuenta con al menos 1 s de caída medida... */
    const val MINIMO_MS = 1000f

    /**
     * ...y al menos estos cuadros. Son 10 y no 20: un teléfono a 8 cuadros/s en una caída de 2 s muestra 16 cuadros,
     * y con 20 justo las tiradas más lentas no contarían.
     */
    const val MINIMO_CUADROS = 10

    /** Más que esto sin cuadros es una pausa (la app fue a segundo plano), no un cuadro lento. */
    const val PAUSA_MS = 500f

    /** Los primeros cuadros de cada tirada vuelven a pintar el fondo guardado: son caros siempre y no dicen nada. */
    const val DESCARTAR_PRIMEROS = 3

    /**
     * Cuadros por segundo de la caída (1000 / mediana del tiempo entre cuadros), o null si la tirada no alcanza para
     * medir: muy corta, salteada con un toque o con pocos cuadros.
     */
    fun cuadrosPorSegundo(intervalosMs: List<Float>): Float? {
        val validos = intervalosMs.drop(DESCARTAR_PRIMEROS).filter { it > 0f && it <= PAUSA_MS }
        if (validos.size < MINIMO_CUADROS || validos.sum() < MINIMO_MS) return null
        val orden = validos.sorted()
        val medio = orden.size / 2
        val mediana = if (orden.size % 2 == 1) orden[medio] else (orden[medio - 1] + orden[medio]) / 2f
        return 1000f / mediana
    }

    /** Suma una tirada de [dados] dados que fue a [cps] cuadros/s. */
    fun registrar(e: EstadoFluidez, dados: Int, cps: Float, tope: Int = TOPE): EstadoFluidez {
        if (dados <= 0) return e
        if (cps < LENTA - MARGEN) {
            val lentas = e.lentasSeguidas + 1
            val menor = minOf(e.menorLenta, dados)
            if (lentas < SEGUIDAS) return e.copy(lentasSeguidas = lentas, menorLenta = menor, buenasArriba = 0, menorBuenaArriba = Int.MAX_VALUE)
            // Dos lentas seguidas: el límite pasa a la mayor cantidad que anduvo fluida por debajo de la lenta.
            val nuevo = (e.fluidas.filter { it < menor }.maxOrNull() ?: (menor - 1)).coerceAtLeast(1)
            return EstadoFluidez(
                limite = if (e.limite == null) nuevo else minOf(e.limite, nuevo),
                fluidas = e.fluidas.filter { it < menor }.toSet()
            )
        }
        var n = e.copy(fluidas = e.fluidas + dados, lentasSeguidas = 0, menorLenta = Int.MAX_VALUE)
        val limite = n.limite ?: return n
        if (dados <= limite) return n
        if (cps < BUENA_PARA_SUBIR - MARGEN) return n.copy(buenasArriba = 0, menorBuenaArriba = Int.MAX_VALUE)
        val buenas = n.buenasArriba + 1
        val menor = minOf(n.menorBuenaArriba, dados)
        n = if (buenas < SEGUIDAS) n.copy(buenasArriba = buenas, menorBuenaArriba = menor)
        // Dos fluidas seguidas por encima del límite: sube a la menor de esas dos; en el tope, ya no hay límite.
        else n.copy(limite = if (menor >= tope) null else menor, buenasArriba = 0, menorBuenaArriba = Int.MAX_VALUE)
        return n
    }

    /** Al cambiar de lugar: los dados de la mesa ya pasan el límite de ese lugar. */
    fun superaLimite(e: EstadoFluidez, dados: Int): Boolean = e.limite != null && dados > e.limite

    /** Si pasar de [antes] a [despues] dados cruza el límite (para avisar al sumar el dado N+1). */
    fun cruzaLimite(e: EstadoFluidez, antes: Int, despues: Int): Boolean {
        val limite = e.limite ?: return false
        return antes <= limite && despues > limite
    }

    /** Para guardarlo como texto en las preferencias. */
    fun codificar(e: EstadoFluidez): String = listOf(
        e.limite?.toString() ?: "-",
        e.fluidas.sorted().joinToString(","),
        e.lentasSeguidas, e.menorLenta, e.buenasArriba, e.menorBuenaArriba
    ).joinToString(";")

    fun decodificar(texto: String?): EstadoFluidez {
        val p = texto?.split(";") ?: return EstadoFluidez()
        if (p.size != 6) return EstadoFluidez()
        return runCatching {
            EstadoFluidez(
                limite = p[0].takeIf { it != "-" }?.toInt(),
                fluidas = p[1].split(",").filter { it.isNotBlank() }.map { it.toInt() }.toSet(),
                lentasSeguidas = p[2].toInt(), menorLenta = p[3].toInt(),
                buenasArriba = p[4].toInt(), menorBuenaArriba = p[5].toInt()
            )
        }.getOrDefault(EstadoFluidez())
    }
}
