package com.rolesencia.diceroller.domain.apariencia

/**
 * Qué hace cada estilo y con qué colores se luce (revisión de Lucas, 29/11). En el creador, debajo de
 * los estilos, se explica el elegido y el botón "Ver con colores de ejemplo" aplica su [Muestra], con
 * "Deshacer". Los colores no cambian solos al tocar un estilo, para no pisar el color ya armado.
 *
 * Las muestras salen de skins que ya funcionan en la app (Riesgo, Esperanza, Mythos, Matriz…).
 */
object MuestrasEstilo {

    /** Colores con los que el efecto del estilo se ve claro. [color2] solo en estilos que lo usan. */
    data class Muestra(val cuerpo: Long, val tinta: Long, val color2: Long? = null)

    fun explicacion(estilo: EstiloSkin): String = when (estilo) {
        EstiloSkin.SOLIDO -> "Un solo color, con luz y sombra. El clásico."
        EstiloSkin.BICOLOR -> "Las caras alternan entre el cuerpo y el segundo color: las opuestas quedan distintas."
        EstiloSkin.DEGRADADO -> "Pasa del cuerpo, arriba, al color final, abajo. Gira con el dado."
        EstiloSkin.GEMA -> "Translúcido: se ven las caras de atrás y destella con la luz. Luce con colores intensos."
        EstiloSkin.METALICO -> "Poca luz difusa y un reflejo fuerte que se desliza al rodar."
        EstiloSkin.MARMOL -> "Vetas del segundo color que serpentean por cada cara, fijas al dado."
        EstiloSkin.PURPURINA -> "Puntos del segundo color que destellan según hacia dónde mira cada cara."
        EstiloSkin.BRILLO_NOCTURNO -> "Aristas y números brillan con el color de resplandor. Luce sobre cuerpos oscuros."
        EstiloSkin.IMAGEN -> "Elegí una imagen para todas las caras, o varias: se reparten en orden por las caras " +
            "(con 20 imágenes, cada cara del d20 tiene la suya). Los números van encima con contorno."
    }

    /** null = el estilo no se luce con colores (imagen por cara). */
    fun muestra(estilo: EstiloSkin): Muestra? = when (estilo) {
        EstiloSkin.SOLIDO -> Muestra(cuerpo = 0xFF8E0000L, tinta = 0xFFFFFFFFL)
        EstiloSkin.BICOLOR -> Muestra(cuerpo = 0xFF0D1B2AL, tinta = 0xFFFFFFFFL, color2 = 0xFFC62828L)
        EstiloSkin.DEGRADADO -> Muestra(cuerpo = 0xFFFFB300L, tinta = 0xFF111111L, color2 = 0xFF6D2E00L)
        EstiloSkin.GEMA -> Muestra(cuerpo = 0xFF00695CL, tinta = 0xFFFFFFFFL)
        EstiloSkin.METALICO -> Muestra(cuerpo = 0xFFD4AF37L, tinta = 0xFF111111L)
        EstiloSkin.MARMOL -> Muestra(cuerpo = 0xFFECEFF1L, tinta = 0xFF111111L, color2 = 0xFF546E7AL)
        EstiloSkin.PURPURINA -> Muestra(cuerpo = 0xFF311B92L, tinta = 0xFFFFFFFFL, color2 = 0xFFFFD54FL)
        EstiloSkin.BRILLO_NOCTURNO -> Muestra(cuerpo = 0xFF07110FL, tinta = 0xFFA7FFEBL, color2 = 0xFF00E5FFL)
        EstiloSkin.IMAGEN -> null
    }
}
