package com.rolesencia.diceroller.data

import android.content.Context
import com.rolesencia.diceroller.BuildConfig
import com.rolesencia.diceroller.domain.apariencia.FichasV2
import com.rolesencia.diceroller.domain.apariencia.SkinV2
import java.io.File
import java.text.Normalizer

/**
 * Carga las fichas SkinV2 al abrir la app (03/12).
 *
 * - `assets/skins/<id>.json`: las fichas que viajan en el APK. El id es el nombre del archivo; si
 *   coincide con una skin del catálogo (por ejemplo `dado_legendario`), esa skin se dibuja con su ficha.
 * - Solo en debug: las fichas importadas desde el portapapeles, guardadas en `files/fichas/`.
 */
object CargadorFichas {
    private const val CARPETA_ASSETS = "skins"

    fun cargar(context: Context) {
        context.assets.list(CARPETA_ASSETS).orEmpty().filter { it.endsWith(".json") }.forEach { nombre ->
            val texto = runCatching { context.assets.open("$CARPETA_ASSETS/$nombre").bufferedReader().use { it.readText() } }.getOrNull()
            texto?.let(SkinV2::desdeJson)?.let { FichasV2.registrar(nombre.removeSuffix(".json"), it) }
        }
        if (BuildConfig.DEBUG) carpeta(context).listFiles { f -> f.extension == "json" }.orEmpty().forEach { archivo ->
            SkinV2.desdeJson(archivo.readText())?.let { FichasV2.registrar(archivo.nameWithoutExtension, it) }
        }
    }

    /**
     * Importa una ficha pegada desde el laboratorio (solo debug). Devuelve su id, o null si el texto no es
     * una ficha válida. Importar otra con el mismo nombre la reemplaza.
     */
    fun importar(context: Context, texto: String): String? {
        if (!BuildConfig.DEBUG) return null
        val ficha = SkinV2.desdeJson(texto) ?: return null
        val id = "lab_" + slug(ficha.nombre)
        carpeta(context).apply { mkdirs() }.let { File(it, "$id.json").writeText(texto) }
        FichasV2.registrar(id, ficha)
        return id
    }

    private fun carpeta(context: Context) = File(context.filesDir, "fichas")

    internal fun slug(nombre: String): String =
        Normalizer.normalize(nombre.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
            .replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "ficha" }
}
