package com.rolesencia.diceroller.ui.components

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.discord.AnimacionDiscord
import com.rolesencia.diceroller.domain.discord.ConfigDiscord
import com.rolesencia.diceroller.domain.discord.WebhookDiscord
import com.rolesencia.diceroller.ui.theme.Ivory
import com.rolesencia.diceroller.ui.theme.NaranjaCostoso
import com.rolesencia.diceroller.ui.theme.RojoSobreOscuro
import com.rolesencia.diceroller.ui.theme.VerdeExito
import com.rolesencia.diceroller.ui.viewmodel.PruebaDiscord

/**
 * Ajustes de Discord: encender el envío, pegar el webhook del canal, elegir con qué nombre se figura
 * y mandar un mensaje de prueba.
 *
 * El webhook es un secreto (quien lo tenga puede escribir en el canal), así que una vez guardado
 * sólo se muestra enmascarado. El camino corto es el botón "Pegar": la URL se copia en Discord y se
 * pega acá con un toque, sin teclado.
 */
@Composable
fun ApartadoDiscord(
    config: ConfigDiscord,
    prueba: PruebaDiscord?,
    onCambio: (ConfigDiscord) -> Unit,
    onProbar: () -> Unit,
    /** Un campo de texto tomó el foco: la hoja tiene que abrirse entera para que el teclado no lo tape. */
    alEnfocarCampo: () -> Unit = {}
) {
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val hayWebhook = WebhookDiscord.esValido(config.webhook)
    var editando by remember { mutableStateOf(false) }
    var borrador by remember { mutableStateOf("") }
    // Recién guardado (F9-A, 03/12): "Pegar" guardaba sin decir nada y no se sabía si había quedado.
    var recienGuardado by remember { mutableStateOf(false) }
    val borradorValido = WebhookDiscord.esValido(borrador)

    fun guardarWebhook(url: String) {
        onCambio(config.copy(webhook = url.trim()))
        recienGuardado = true
        borrador = ""
        editando = false
        foco.clearFocus()
    }

    Interruptor(
        titulo = stringResource(R.string.ui_dc_enviar),
        detalle = stringResource(R.string.ui_dc_enviar_detalle),
        valor = config.habilitado,
        onCambio = { onCambio(config.copy(habilitado = !config.habilitado)) }
    )
    if (!config.habilitado) return

    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (hayWebhook && !editando) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_dc_webhook), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(WebhookDiscord.enmascarar(config.webhook), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = { editando = true; recienGuardado = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ui_cambiar)) }
            }
            // Confirmación al lado del webhook y la prueba a un toque: "Enviar prueba" queda más abajo,
            // después del nombre y la foto, y nadie lo relacionaba con lo que acababa de pegar.
            if (recienGuardado) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.ui_dc_guardado),
                        fontSize = 13.sp,
                        color = VerdeExito,
                        modifier = Modifier.weight(1f)
                    )
                    if (prueba == null) {
                        FilledTonalButton(onClick = onProbar, enabled = config.activo, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.ui_dc_probar))
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = borrador,
                onValueChange = { borrador = it.trim() },
                label = { Text(stringResource(R.string.ui_dc_webhook)) },
                placeholder = { Text("https://discord.com/api/webhooks/…") },
                singleLine = true,
                isError = borrador.isNotEmpty() && !borradorValido,
                supportingText = {
                    Text(
                        if (borrador.isNotEmpty() && !borradorValido) stringResource(R.string.ui_dc_no_parece)
                        else stringResource(R.string.ui_dc_como_copiar)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { if (borradorValido) guardarWebhook(borrador) else foco.clearFocus() }),
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) alEnfocarCampo() }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        val pegado = contexto.getSystemService(ClipboardManager::class.java)
                            ?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                        if (WebhookDiscord.esValido(pegado)) guardarWebhook(pegado) else borrador = pegado
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.ui_pegar)) }
                if (borradorValido) {
                    FilledTonalButton(onClick = { guardarWebhook(borrador) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ui_guardar)) }
                }
                if (hayWebhook) {
                    TextButton(onClick = { borrador = ""; editando = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ui_cancelar)) }
                    // Sacar el secreto del teléfono: el webhook guardado se borra y Discord queda sin destino.
                    TextButton(
                        onClick = { borrador = ""; editando = false; onCambio(config.copy(webhook = "")) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.ui_dc_quitar_webhook), color = RojoSobreOscuro) }
                }
            }
        }

        val nombreValido = WebhookDiscord.nombreValido(config.jugador)
        // El nombre se guarda en cada letra (es un ajuste, sin botón Guardar). La señal llega al
        // terminar: "Listo" en el teclado, salir del campo o 1 s sin escribir (Lucas, 03/12).
        var nombreEditado by remember { mutableStateOf(false) }
        var nombreGuardado by remember { mutableStateOf(false) }
        LaunchedEffect(config.jugador) {
            nombreGuardado = false
            if (nombreEditado) { delay(1000); nombreGuardado = true }
        }
        OutlinedTextField(
            value = config.jugador,
            onValueChange = { nombreEditado = true; onCambio(config.copy(jugador = it.take(WebhookDiscord.MAX_NOMBRE))) },
            label = { Text(stringResource(R.string.ui_dc_tu_nombre)) },
            placeholder = { Text(stringResource(R.string.ui_dc_ejemplo_nombre)) },
            singleLine = true,
            isError = !nombreValido,
            supportingText = {
                val nombre = config.jugador.trim()
                val confirmado = nombreValido && nombre.isNotEmpty() && nombreEditado && nombreGuardado
                Text(
                    when {
                        !nombreValido -> stringResource(R.string.ui_dc_nombre_invalido)
                        // Vacío: figura el nombre que tenga el webhook; se explica para qué es el campo.
                        nombre.isEmpty() -> stringResource(R.string.ui_dc_nombre_ayuda)
                        confirmado -> stringResource(R.string.ui_dc_nombre_guardado, nombre)
                        else -> stringResource(R.string.ui_dc_nombre_vista, nombre)
                    },
                    color = if (confirmado) VerdeExito else Color.Unspecified
                )
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (nombreEditado) nombreGuardado = true; foco.clearFocus() }),
            modifier = Modifier.fillMaxWidth().onFocusChanged {
                if (it.isFocused) alEnfocarCampo() else if (nombreEditado) nombreGuardado = true
            }
        )

        Interruptor(
            titulo = stringResource(R.string.ui_dc_foto),
            detalle = stringResource(R.string.ui_dc_foto_detalle),
            valor = config.conFoto,
            onCambio = { onCambio(config.copy(conFoto = !config.conFoto)) }
        )
        if (config.conFoto) {
            // La tirada animada: los dados terminando de caer y la cámara bajando al resultado.
            Text(stringResource(R.string.ui_dc_gif), fontWeight = FontWeight.SemiBold)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                AnimacionDiscord.entries.forEachIndexed { i, opcion ->
                    SegmentedButton(
                        selected = config.animacion == opcion,
                        onClick = { onCambio(config.copy(animacion = opcion)) },
                        shape = SegmentedButtonDefaults.itemShape(i, AnimacionDiscord.entries.size),
                        icon = {},
                        label = { Text(stringResource(when (opcion) {
                            AnimacionDiscord.NUNCA -> R.string.ui_dc_gif_nunca
                            AnimacionDiscord.CRITICOS -> R.string.ui_dc_gif_criticos
                            AnimacionDiscord.SIEMPRE -> R.string.ui_dc_gif_siempre
                        }), maxLines = 1, fontSize = 14.sp) }
                    )
                }
            }
            Text(
                stringResource(R.string.ui_dc_gif_detalle),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = onProbar,
                enabled = config.activo && prueba != PruebaDiscord.EN_CURSO,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.ui_dc_enviar_prueba)) }
            if (prueba != null) {
                Text(
                    stringResource(prueba.texto),
                    fontSize = 13.sp,
                    color = when (prueba) {
                        PruebaDiscord.LLEGO -> VerdeExito
                        PruebaDiscord.EN_CURSO -> Ivory.copy(alpha = 0.7f)
                        else -> NaranjaCostoso
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(
            stringResource(R.string.ui_dc_pie),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
