package com.rolesencia.diceroller.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory

/**
 * Ajustes → "Licencias y créditos" (29/11). Dado Dice nombra sistemas publicados con licencias
 * abiertas; esas licencias piden un aviso de atribución **literal** y del mismo tamaño que el resto
 * del texto legal. Los avisos van en inglés, tal como los da cada editorial (textos copiados de las
 * páginas oficiales el 29/11/2026):
 * - Forged in the Dark: bladesinthedark.com/node/33 (CC BY 3.0).
 * - Fate: fate-srd.com/official-licensing-fate/cc (CC BY 3.0).
 *
 * Cypher System: su licencia (Cypher Open License) es un contrato que se acepta poniendo "Compatible
 * with Cypher"; queda afuera hasta que Lucas decida si se adhiere o si el sistema cambia de nombre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaLicencias(onCerrar: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Licencias y créditos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario)
            Parrafo("Dado Dice usa mecánicas de juegos publicados con licencias abiertas. Estos son sus avisos, tal como los piden esas licencias.")

            Titulo("Forged in the Dark")
            Parrafo(
                "This work is based on Blades in the Dark (found at http://www.bladesinthedark.com/), product of One Seven Design, " +
                    "developed and authored by John Harper, and licensed for our use under the Creative Commons Attribution 3.0 " +
                    "Unported license (http://creativecommons.org/licenses/by/3.0/)."
            )
            Parrafo("Blades in the Dark™ is a trademark of One Seven Design. Dado Dice no está avalado por One Seven Design.")

            Titulo("Fate")
            Parrafo(
                "This work is based on Fate Core System and Fate Accelerated Edition (found at https://www.faterpg.com/), " +
                    "products of Evil Hat Productions, LLC, developed, authored, and edited by Leonard Balsera, Brian Engard, " +
                    "Jeremy Keller, Ryan Macklin, Mike Olson, Clark Valentine, Amanda Valentine, Fred Hicks, and Rob Donoghue, " +
                    "and licensed for our use under the Creative Commons Attribution 3.0 Unported license " +
                    "(https://creativecommons.org/licenses/by/3.0/)."
            )
            Parrafo("Fate™ is a trademark of Evil Hat Productions, LLC.")

            Titulo("Dado Dice")
            Parrafo("Dado Dice no está afiliado con ninguna de estas editoriales ni avalado por ellas. Los nombres de los sistemas se usan solo para indicar con qué reglas tira cada modo.")
            Parrafo("Dado Dice · Rolesencia · rolesencia.com")
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DoradoLegendario, modifier = Modifier.padding(top = 4.dp))
}

/** Todos los avisos con el mismo tamaño: es un requisito de las licencias CC BY de Evil Hat y One Seven Design. */
@Composable
private fun Parrafo(texto: String) {
    Text(texto, fontSize = 14.sp, color = Ivory.copy(alpha = 0.9f), lineHeight = 20.sp)
}
