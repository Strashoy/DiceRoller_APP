package com.rolesencia.pro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Candado chico sobre un círculo oscuro: se lee encima de cualquier color de muestra o de chip.
 * Marca lo que necesita Pro **antes** del toque: quien toca igual sabe que va a encontrar una oferta.
 */
@Composable
fun Candado(modifier: Modifier = Modifier) {
    Box(
        modifier.size(14.dp).background(Color(0xE6000000), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(IconoCandado, contentDescription = "Pro", tint = coloresPro().acento, modifier = Modifier.size(9.dp))
    }
}
