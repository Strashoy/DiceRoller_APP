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
class TraductorDePrueba(private val carpeta: String = "values") : Traductor {

    private val textos: Map<String, String> = run {
        // Gradle corre los tests con el módulo `app` como carpeta de trabajo.
        val xml = File("src/main/res/$carpeta/strings.xml").readText()
        Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml).associate { it.groupValues[1] to it.groupValues[2] }
    }

    /** `<plurals>`: nombre → (quantity → plantilla). En español e inglés alcanza con "one" y "other". */
    private val plurales: Map<String, Map<String, String>> = run {
        val xml = File("src/main/res/$carpeta/strings.xml").readText()
        Regex("""<plurals name="([^"]+)">(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).associate { p ->
            p.groupValues[1] to Regex("""<item quantity="(\w+)">(.*?)</item>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(p.groupValues[2]).associate { it.groupValues[1] to it.groupValues[2] }
        }
    }

    override fun traducir(texto: Texto): String = when (texto) {
        is Texto.Literal -> texto.texto
        is Texto.DeClave -> {
            val nombre = texto.clave.name.lowercase()
            // Una clave de <plurals> pedida como texto simple usa la forma "other" (solo pasa en el test de cobertura).
            val plantilla = textos[nombre] ?: plurales[nombre]?.get("other") ?: error("Falta <string name=\"$nombre\"> en $textos")
            String.format(plantilla, *texto.args.toTypedArray())
        }
        is Texto.Plural -> {
            val nombre = texto.clave.name.lowercase()
            val formas = plurales[nombre] ?: error("Falta <plurals name=\"$nombre\"> en $carpeta")
            val plantilla = (if (texto.cantidad == 1) formas["one"] else formas["other"]) ?: error("$nombre sin forma para ${texto.cantidad}")
            String.format(plantilla, *texto.args.toTypedArray())
        }
        is Texto.Unido -> texto.partes.joinToString(texto.separador) { traducir(it) }
    }
}
