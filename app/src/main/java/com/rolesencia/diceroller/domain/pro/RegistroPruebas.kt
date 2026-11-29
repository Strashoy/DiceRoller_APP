package com.rolesencia.diceroller.domain.pro

/**
 * "Probar en una tirada": **una prueba por cosa por día** (decidido por Lucas el 29/11, opción C).
 * La vista previa detrás de la hoja Pro es ilimitada; la tirada de prueba, no.
 *
 * El registro es `id de la skin → día` (días desde 1970 en la hora local del teléfono). Solo guarda
 * las pruebas de hoy: al registrar una nueva se descartan las de días anteriores, así nunca crece.
 * Es dominio puro (sin fecha del sistema adentro): quien llama pasa [hoy].
 */
object RegistroPruebas {

    fun puedeProbar(registro: Map<String, Long>, id: String, hoy: Long): Boolean = registro[id] != hoy

    fun registrar(registro: Map<String, Long>, id: String, hoy: Long): Map<String, Long> =
        registro.filterValues { it == hoy } + (id to hoy)

    /** "v5_hambre=20786;mia_17000=20786". Los ids de skins no llevan ';' ni '='. */
    fun codificar(registro: Map<String, Long>): String =
        registro.entries.joinToString(";") { "${it.key}=${it.value}" }

    /** Tolerante: lo que no se entiende se ignora (como el resto de los códecs de preferencias). */
    fun decodificar(texto: String): Map<String, Long> =
        texto.split(';').mapNotNull { par ->
            val partes = par.split('=')
            val dia = partes.getOrNull(1)?.toLongOrNull()
            if (partes.size == 2 && partes[0].isNotBlank() && dia != null) partes[0] to dia else null
        }.toMap()

    /** Día local de [instanteMs]: sin java.time, que en minSdk 24 necesitaría desugaring. */
    fun diaLocal(instanteMs: Long, desfaseZonaMs: Int): Long = Math.floorDiv(instanteMs + desfaseZonaMs, 86_400_000L)
}
