package com.rolesencia.diceroller.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.rolesencia.diceroller.domain.apariencia.CatalogoSkins
import com.rolesencia.diceroller.domain.apariencia.CategoriaSkin
import com.rolesencia.diceroller.domain.reglas.CatalogoSistemas
import com.rolesencia.diceroller.ui.skins.HojaSkins
import com.rolesencia.diceroller.ui.theme.DiceRollerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * La hoja de Sets abre en todos los sistemas (25/12). En Suma Libre se cerraba la app: "Un color por tipo"
 * encabezaba dos bloques y sus filas compartían la clave. La pantalla es altísima para que entre la lista
 * completa: dos claves iguales en cualquier parte hacen fallar la prueba.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-w360dp-h4000dp-xhdpi")
class HojaSkinsTest {

    @get:Rule val regla = createAndroidComposeRule<ComponentActivity>()

    @Test fun abre_entera_en_todos_los_sistemas() {
        val propios = (1..5).map { CatalogoSkins.porId("rojo").copy(id = "mia_$it", nombre = "Mío $it", categoria = CategoriaSkin.PERSONALIZADAS) }
        var sistema by mutableStateOf(CatalogoSistemas.todos.first().id)
        regla.setContent {
            DiceRollerTheme {
                key(sistema) { HojaSkins(CatalogoSkins.POR_TIPO, propios, sistema, { false }, {}, {}, {}, {}, {}, {}) }
            }
        }
        CatalogoSistemas.todos.forEach { s ->
            sistema = s.id
            regla.waitForIdle()
            // El último bloque de la lista: si se ve, se dibujaron todas las filas.
            regla.onNodeWithText("OTROS SISTEMAS").assertIsDisplayed()
        }
    }
}
