package com.rolesencia.diceroller.tirada.torre

/**
 * Cómo se reparten los dados en la bandeja al salir de la torre (20/12).
 * [inclinacionGrados]: bandeja inclinada hacia adelante (simulada: el piso se dibuja plano).
 * [abanico]: velocidad de costado (cm/s, máximo) que recibe cada dado al cruzar la boca.
 */
data class Reparto(val inclinacionGrados: Float = 0f, val abanico: Float = 0f) {
    companion object {
        val NINGUNO = Reparto()
    }
}

/**
 * Sin reparto, los dados salen todos por el mismo punto de la lengua, frenan a pocos centímetros y los que llegan
 * después chocan con los quietos: se arma un muro en la boca. Medido en la PC (`RepartoBandejaTest`, 20/12): con
 * 12 dados en la torre de madera, el 25 % queda a menos de 2,5 cm de la lengua; en el castillo pasa ya con 6.
 *
 * - **Abanico** desde [desde] dados: crece parejo hasta [ABANICO_MAXIMO] en [RAMPA_ABANICO] dados más. Es lo que más
 *   reparte (los dados se abren a los costados) y además la tirada termina antes, porque hay menos pilas.
 * - **Inclinación** desde [INCLINACION_DESDE] dados, hasta [INCLINACION_MAXIMA] grados con [INCLINACION_HASTA]: los
 *   dados llegan un poco más lejos. Con 8° o más el montón se pasa a la pared del frente; 4° no se nota en el piso
 *   (un dado quieto no resbala hasta unos 24°).
 */
object RepartoBandeja {
    /** Hasta esta cantidad, sin abanico (con menos dados casi no se amontonan). */
    fun desde(torre: String): Int = when (torre) {
        "castillo" -> 4   // el aro es chico: el muro aparece antes
        "cuero" -> 10
        else -> 8
    }
    const val RAMPA_ABANICO = 14
    /**
     * 100 y no 150 (20/12): con 150 la boca queda más libre en la PC, pero en el Realme los dados de las puntas del
     * abanico se juntaban contra las paredes de los costados y se apilaban en las esquinas.
     */
    const val ABANICO_MAXIMO = 100f
    const val INCLINACION_DESDE = 18
    const val INCLINACION_HASTA = 28
    const val INCLINACION_MAXIMA = 4f

    fun para(torre: String, dados: Int): Reparto {
        val d = desde(torre)
        if (dados <= d) return Reparto.NINGUNO
        val abanico = ABANICO_MAXIMO * ((dados - d).toFloat() / RAMPA_ABANICO).coerceIn(0f, 1f)
        val inclinacion = INCLINACION_MAXIMA *
            ((dados - INCLINACION_DESDE).toFloat() / (INCLINACION_HASTA - INCLINACION_DESDE)).coerceIn(0f, 1f)
        return Reparto(inclinacion, abanico)
    }
}
