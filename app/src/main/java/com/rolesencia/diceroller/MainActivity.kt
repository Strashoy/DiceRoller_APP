package com.rolesencia.diceroller

import com.rolesencia.diceroller.data.CargadorFichas

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import com.rolesencia.diceroller.ui.components.MedidorCuadrosSuperpuesto
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.rolesencia.diceroller.ui.components.limitarLetra
import com.rolesencia.diceroller.ui.screen.DiceRollerScreen
import com.rolesencia.diceroller.ui.theme.DiceRollerTheme
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerViewModel
import com.rolesencia.diceroller.ui.viewmodel.DiceRollerViewModelFactory

class MainActivity : ComponentActivity() {

    // A nivel Activity para que el Splash sepa cuándo terminó de cargar DataStore.
    private val viewModel: DiceRollerViewModel by viewModels { DiceRollerViewModelFactory(applicationContext) }

    /** La letra del sistema, hasta 115 % en toda la app (ver LetraDelSistema.kt). */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        limitarLetra(base)
    }

    /** dd-3: al volver a la app se releen las compras (un pago pendiente pudo confirmarse). */
    override fun onResume() {
        super.onResume()
        viewModel.refrescarCompras()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        CargadorFichas.cargar(applicationContext)   // SkinV2: antes de que la mesa lea su skin
        // Solo debug (05/12): imágenes de todas las skins para la página de curaduría del Grimorio.
        if (BuildConfig.DEBUG && intent.getBooleanExtra("exportar_curaduria", false)) {
            Thread { com.rolesencia.diceroller.ui.mesa3d.ExportadorCuraduria.exportar(applicationContext) }.start()
        }
        splashScreen.setKeepOnScreenCondition { viewModel.uiState.value.estaCargando }
        enableEdgeToEdge()
        setContent {
            DiceRollerTheme {
                Box(Modifier.fillMaxSize()) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        DiceRollerScreen(viewModel)
                    }
                    // Solo en las copias de prueba, si se prende en Ajustes (20/12).
                    // A la izquierda, a la altura de la escena: no tapa los botones de arriba ni el resultado.
                    MedidorCuadrosSuperpuesto(Modifier.align(Alignment.CenterStart).offset(y = (-90).dp))
                }
            }
        }
    }
}
