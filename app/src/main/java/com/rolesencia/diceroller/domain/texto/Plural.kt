package com.rolesencia.diceroller.domain.texto

/**
 * "1 éxito", "0 éxitos", "3 éxitos": el número con la palabra en singular o plural, en vez de "éxito(s)".
 * En español solo el 1 va en singular (el 0 va en plural).
 *
 * **Transitorio**, como [Texto.Literal]: sirve para los textos de sistemas que todavía no pasaron a
 * `strings.xml`. Cuando migren, el plural lo resuelve Android con `<plurals>`.
 */
fun contar(n: Int, singular: String, plural: String): String = "$n ${if (n == 1) singular else plural}"
