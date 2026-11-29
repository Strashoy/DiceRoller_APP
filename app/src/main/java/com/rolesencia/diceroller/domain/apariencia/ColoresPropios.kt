package com.rolesencia.diceroller.domain.apariencia

/**
 * Colores que arma el usuario en el creador (sliders o código hex) y guarda con el "+" (29/11).
 * Aparecen después de los colores prearmados, del más viejo al más nuevo, en todas las skins.
 *
 * Reglas: sin repetidos, como mucho [MAXIMO] (al pasarse se va el más viejo) y un color que ya está
 * entre los prearmados no se guarda (ya está a un toque).
 */
object ColoresPropios {

    const val MAXIMO = 12

    /** Los colores prearmados del creador: los cuerpos de los clásicos, más negro y blanco. */
    val prearmados: List<Long> by lazy {
        (CatalogoSkins.clasicos.mapNotNull { it.cuerpo } + listOf(ColorArgb.NEGRO, ColorArgb.BLANCO)).distinct()
    }

    /** La lista con [color] al final. Si ya estaba, pasa al final (el más reciente). */
    fun agregar(lista: List<Long>, color: Long, prearmados: Collection<Long> = emptyList()): List<Long> {
        if (color in prearmados) return lista
        return (lista - color + color).takeLast(MAXIMO)
    }

    fun quitar(lista: List<Long>, color: Long): List<Long> = lista - color

    /** Si el "+" tiene algo para guardar: el color no está ni entre los prearmados ni entre los propios. */
    fun sePuedeAgregar(lista: List<Long>, color: Long, prearmados: Collection<Long>): Boolean =
        color !in prearmados && color !in lista

    /** "#4FC3F7;#0D1B2A": legible en el DataStore y tolerante al leer. */
    fun codificar(lista: List<Long>): String = lista.joinToString(";") { ColorArgb.hex(it) }

    fun decodificar(texto: String): List<Long> =
        texto.split(';').mapNotNull { ColorArgb.desdeHex(it) }.distinct().takeLast(MAXIMO)
}
