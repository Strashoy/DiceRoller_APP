package com.rolesencia.diceroller.ui.components

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit

/**
 * Texto centrado de verdad dentro de un círculo chico (contador de dados, "−"). Lucas, 02/12: el número
 * quedaba corrido hacia abajo y a la derecha porque Android le agrega el relleno de la fuente arriba y
 * abajo. Sin ese relleno y con la línea recortada al alto de la letra, el centro del texto es el del círculo.
 */
fun estiloCentradoEnCirculo(tamano: TextUnit) = TextStyle(
    fontSize = tamano,
    lineHeight = tamano,
    textAlign = TextAlign.Center,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both)
)
