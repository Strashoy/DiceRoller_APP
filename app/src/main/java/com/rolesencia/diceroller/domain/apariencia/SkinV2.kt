package com.rolesencia.diceroller.domain.apariencia

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Ficha de skin del Laboratorio de dados (formato `dadodice.skin/2`, 03/12).
 *
 * Es el mismo JSON que exporta el laboratorio ("Copiar JSON"): cada perilla es un número de 0 a 1 en un
 * espectro continuo. Convive con [SkinDado]: una skin del catálogo con ficha (ver [FichasV2]) se dibuja
 * con el motor V2; sin ficha, con el pintor de siempre.
 */
@Serializable
data class SkinV2(
    val formato: String = FORMATO,
    val nombre: String,
    val semilla: Int = 1,
    val colores: ColoresV2,
    val cuerpo: CuerpoV2 = CuerpoV2(),
    val vetas: VetasV2 = VetasV2(),
    val particulas: ParticulasV2 = ParticulasV2(),
    val numeros: NumerosV2 = NumerosV2(),
    /** Capas extra de partículas o vetas, cada una con su color (15/12). Se usan las primeras [CapaExtraV2.MAX]. */
    val extras: List<CapaExtraV2> = emptyList()
) {
    companion object {
        const val FORMATO = "dadodice.skin/2"

        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

        /** Lee una ficha; null si el texto no es una ficha `dadodice.skin/2` válida. */
        fun desdeJson(texto: String): SkinV2? = runCatching { json.decodeFromString(serializer(), texto) }
            .getOrNull()
            ?.takeIf { it.formato == FORMATO && ColorArgb.desdeHex(it.colores.cuerpo) != null }
    }
}

/** Colores en hex "#RRGGBB". Los opcionales en null se calculan como en el laboratorio. */
@Serializable
data class ColoresV2(
    val cuerpo: String,
    val secundario: String? = null,
    val terciario: String? = null,
    val tinta: String = "#FFFFFF",
    /** Tinta del número más alto (el 20 del d20, el 6 del d6). */
    val tintaMax: String? = null,
    val aristas: String? = null,
    /** Tercer tono del degradado y de las vetas. */
    val tono3: String? = null,
    /** Color del borde de los números (si se pide borde). */
    val contorno: String? = null
)

@Serializable
data class CuerpoV2(
    val translucidez: Float = 0f,
    val metal: Float = 0f,
    val degradado: Float = 0f,
    /** "vertical", "radial" o "capas". */
    val degradadoModo: String = "vertical",
    /** Suave → franjas. */
    val nitidez: Float = 0f,
    /** Ángulo de las capas (0..1 = media vuelta). */
    val angulo: Float = 0f,
    val esmerilado: Float = 0f,
    /** Tonos vecinos → rueda de color entera. */
    val arcoiris: Float = 0f,
    val brillo: Float = 0f,
    val bicolor: Boolean = false
)

@Serializable
data class VetasV2(
    val cantidad: Float = 0f,
    /** Mármol → nebulosa. */
    val turbulencia: Float = 0f,
    val escala: Float = 0f,
    /** Rectas → humo. */
    val remolino: Float = 0f,
    /** Mica nacarada que brilla según la luz. */
    val nacar: Float = 0f,
    /** Por todo el dado → juntas en una zona. */
    val zona: Float = 0f
)

/**
 * Capa extra (Lucas, 15/12): otra capa de partículas o de vetas con su propio color, encima de las de la
 * ficha. Sirve, por ejemplo, para purpurina blanca sobre la galaxia del Dado Legendario, o para dos
 * purpurinas de distinto color. Hasta [MAX] por ficha; cada una usa su propia semilla ([semilla]).
 * Las perillas son las mismas que en [ParticulasV2] y [VetasV2], sin núcleo, nácar ni tercer tono.
 */
@Serializable
data class CapaExtraV2(
    /** [PARTICULAS] o [VETAS]. */
    val tipo: String = PARTICULAS,
    val color: String = "#FFFFFF",
    val cantidad: Float = 0.5f,
    // Partículas.
    val forma: Float = 0f,
    val tamano: Float = 0.5f,
    val destello: Float = 0f,
    val foil: Float = 0f,
    // Vetas.
    val turbulencia: Float = 0f,
    val escala: Float = 0f,
    val remolino: Float = 0f,
    val zona: Float = 0f
) {
    companion object {
        const val PARTICULAS = "particulas"
        const val VETAS = "vetas"
        const val MAX = 2

        /** Semilla de la capa extra número [n] (desde 0): la misma cuenta que el laboratorio. */
        fun semilla(semillaFicha: Int, n: Int): Int = semillaFicha + 1009 * (n + 1)
    }
}

@Serializable
data class ParticulasV2(
    val cantidad: Float = 0f,
    /** Purpurina → splatter. */
    val forma: Float = 0f,
    val tamano: Float = 0.5f,
    val destello: Float = 0f,
    val foil: Float = 0f,
    /** Repartidas → en un núcleo. */
    val nucleo: Float = 0f,
    /** Asentadas abajo → llenan el núcleo. */
    val nivel: Float = 1f
)

@Serializable
data class NumerosV2(
    val tipografia: String = "CLASICA",
    val contorno: Boolean = false,
    /** 0 = sin borde; reemplaza a [contorno]. */
    val contornoGrosor: Float? = null,
    val forzarLegible: Boolean = false,
    /** Tinta plana → metálica. */
    val metal: Float = 0f,
    /** Chicos → llenan la cara. */
    val tamano: Float = 0.18f,
    val margen: Float = 0.2f,
    /** Fino → grueso; 0,5 = el de la tipografía. */
    val trazo: Float = 0.5f
)

/** Colores de la ficha ya resueltos a ARGB, con los mismos valores por defecto que el laboratorio. */
class PaletaV2(f: SkinV2) {
    val cuerpo: Long = ColorArgb.desdeHex(f.colores.cuerpo) ?: 0xFF808080L
    val secundario: Long = f.colores.secundario?.let(ColorArgb::desdeHex) ?: cuerpo
    val terciario: Long = f.colores.terciario?.let(ColorArgb::desdeHex) ?: ColorArgb.BLANCO
    val tinta: Long = ColorArgb.desdeHex(f.colores.tinta) ?: ColorArgb.BLANCO
    val tintaMax: Long? = f.colores.tintaMax?.let(ColorArgb::desdeHex)
    val tono3: Long? = f.colores.tono3?.let(ColorArgb::desdeHex)
    val contorno: Long? = f.colores.contorno?.let(ColorArgb::desdeHex)
    val aristas: Long = f.colores.aristas?.let(ColorArgb::desdeHex) ?: ColorArgb.mezclar(cuerpo, 0xFF000000L, 0.45f)
    val tipografia: Tipografia = Tipografia.entries.firstOrNull { it.name == f.numeros.tipografia } ?: Tipografia.CLASICA
    /** Grosor del borde de los números: el nuevo `contornoGrosor` o, si no está, el viejo `contorno`. */
    val grosorContorno: Float = f.numeros.contornoGrosor ?: if (f.numeros.contorno) 0.5f else 0f
}
