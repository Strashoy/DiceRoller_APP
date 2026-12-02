package com.rolesencia.diceroller.domain.texto

/**
 * Guarda un [Texto] como una línea corta para el historial, sin traducirlo: así cada tirada se
 * muestra en el idioma que tenga la app al abrir el historial, no en el que tenía al tirarse.
 *
 * Formato (sin `|` ni saltos de línea, para que entre en un campo del historial):
 * - `L(texto)`, `K(CLAVE,arg,…)`, `P(CLAVE,cantidad,arg,…)`, `U(separador,parte,…)`
 * - cada arg es `i3` (número) o `sd10` (texto);
 * - los caracteres que usa el formato (`% ( ) , |`, saltos de línea) van como `%XX`.
 */
object CodecTexto {

    private const val RESERVADOS = "%(),|\n\r"

    fun codificar(texto: Texto): String = when (texto) {
        is Texto.Literal -> "L(${escapar(texto.texto)})"
        is Texto.DeClave -> "K(" + (listOf(texto.clave.name) + texto.args.map(::arg)).joinToString(",") + ")"
        is Texto.Plural -> "P(" + (listOf(texto.clave.name, texto.cantidad.toString()) + texto.args.map(::arg)).joinToString(",") + ")"
        is Texto.Unido -> "U(" + (listOf(escapar(texto.separador)) + texto.partes.map(::codificar)).joinToString(",") + ")"
    }

    /** null si la línea está rota o nombra una [Clave] que ya no existe. */
    fun decodificar(linea: String): Texto? = runCatching {
        val lector = Lector(linea)
        lector.texto().takeIf { lector.alFinal() }
    }.getOrNull()

    private fun arg(valor: Any): String = if (valor is Int) "i$valor" else "s" + escapar(valor.toString())

    private fun escapar(s: String): String = buildString {
        s.forEach { c -> if (c in RESERVADOS) append('%').append(c.code.toString(16).padStart(2, '0')) else append(c) }
    }

    private fun desescapar(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            if (s[i] == '%') { append(s.substring(i + 1, i + 3).toInt(16).toChar()); i += 3 } else { append(s[i]); i++ }
        }
    }

    /** Lee de izquierda a derecha; cada `X(` abre un texto y sus partes van separadas por comas. */
    private class Lector(private val s: String) {
        private var i = 0

        fun alFinal() = i == s.length

        fun texto(): Texto {
            val tipo = s[i]
            require(s[i + 1] == '(')
            i += 2
            val resultado = when (tipo) {
                'L' -> Texto.Literal(desescapar(atomo()))
                'K' -> {
                    val clave = Clave.valueOf(atomo())
                    Texto.DeClave(clave, args())
                }
                'P' -> {
                    val clave = Clave.valueOf(atomo())
                    coma()
                    val cantidad = atomo().toInt()
                    Texto.Plural(clave, cantidad, args())
                }
                'U' -> {
                    val separador = desescapar(atomo())
                    val partes = buildList { while (s[i] == ',') { i++; add(texto()) } }
                    Texto.Unido(partes, separador)
                }
                else -> error("tipo $tipo")
            }
            require(s[i] == ')')
            i++
            return resultado
        }

        /** Hasta la próxima `,` o `)` (los átomos nunca traen esos caracteres sin escapar). */
        private fun atomo(): String {
            val desde = i
            while (s[i] != ',' && s[i] != ')') i++
            return s.substring(desde, i)
        }

        private fun coma() { require(s[i] == ','); i++ }

        private fun args(): List<Any> = buildList {
            while (s[i] == ',') {
                i++
                val a = atomo()
                add(if (a[0] == 'i') a.substring(1).toInt() else desescapar(a.substring(1)))
            }
        }
    }
}
