package com.rolesencia.diceroller.domain

import com.rolesencia.diceroller.domain.texto.Texto
import com.rolesencia.diceroller.domain.texto.Traductor
import java.io.File

/**
 * Traductor para tests sin Android: lee los `strings.xml` reales del módulo. Usa la convención de
 * que el recurso se llama como la [com.rolesencia.diceroller.domain.texto.Clave] en minúsculas
 * (`SISTEMA_FITD` → `sistema_fitd`), la misma que sigue `ui/texto/TextoUi.kt`.
 *
 * @param carpeta `values` (español, idioma base) o `values-en`.
 */
class TraductorDePrueba(carpeta: String = "values") : Traductor {

    private val textos: Map<String, String> = run {
        // Gradle corre los tests con el módulo `app` como carpeta de trabajo.
        val xml = File("src/main/res/$carpeta/strings.xml").readText()
        Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml).associate { it.groupValues[1] to it.groupValues[2] }
    }

    override fun traducir(texto: Texto): String = when (texto) {
        is Texto.Literal -> texto.texto
        is Texto.DeClave -> {
            val nombre = texto.clave.name.lowercase()
            val plantilla = textos[nombre] ?: error("Falta <string name=\"$nombre\"> en $textos")
            String.format(plantilla, *texto.args.toTypedArray())
        }
    }
}
