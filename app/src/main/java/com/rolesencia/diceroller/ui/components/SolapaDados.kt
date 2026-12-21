package com.rolesencia.diceroller.ui.components

import com.rolesencia.diceroller.ui.theme.LocalAcento
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.dados.tiposVisibles
import com.rolesencia.diceroller.sensorial.FeedbackTactil
import com.rolesencia.diceroller.ui.mesa3d.IconoDado3D
import com.rolesencia.diceroller.ui.skins.SelectorSkin
import com.rolesencia.diceroller.ui.theme.DoradoLegendario
import com.rolesencia.diceroller.ui.theme.Ivory
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ANCHO_PANEL = 132.dp
private val LADO_DADO = 64.dp
/** Lo que queda a cada lado del dado, centrado en el panel. */
private val MARGEN_DADO = (ANCHO_PANEL - LADO_DADO) / 2
/** Ancho de la zona de toque del "−". */
private val LUGAR_QUITAR = 48.dp

/**
 * La luz viene de la izquierda: las caras de ese lado son claras, las otras se confunden con el panel y el
 * dado, centrado justo, se ve corrido (Lucas, 11/12). Va a la derecha la mitad de lo que mide ese corrimiento.
 */
private fun ajusteVisual(tipo: TipoDado): Dp = when (tipo) {
    TipoDado.D4 -> 3.dp
    TipoDado.D8 -> 2.dp
    TipoDado.D6, TipoDado.D12, TipoDado.D20 -> 1.dp
    else -> 1.5.dp
}

/**
 * Solapa lateral con los dados, el Legendario, los especiales y las skins. Se abre con el botón
 * "Dados" de la barra inferior y se cierra deslizando hacia la derecha, tocando fuera o con "atrás".
 * No tiene manija ni se abre desde el borde: con la navegación por gestos de Android, deslizar
 * desde un borde lateral es "Atrás", y el sistema sólo deja excluir los 200 dp de abajo de cada borde.
 * Los dados van de arriba hacia abajo en orden ascendente (con el Legendario al final) y entran
 * escalonados al abrirse. Tocar un dado lo agrega; el (−) de la franja que le sale quita uno.
 *
 * Ocupa toda la pantalla: va encima del contenido, como última capa de un Box.
 */
@Composable
fun SolapaDados(
    pool: List<DadoEnMesa>,
    habilitado: Boolean,
    skinActual: SkinDado,
    skinsPersonalizadas: List<SkinDado>,
    especial: Boolean,
    /** Nombre de los especiales del sistema (Estrés, Hambre, Miedo); null = el sistema no los usa. */
    nombreEspecial: String?,
    onToggleEspecial: () -> Unit,
    /** Los dados que usa el sistema (03/12); los que ya están en la mesa se muestran igual. */
    tipos: List<TipoDado>,
    /** El sistema activo, para poner sus skins arriba en el selector. */
    sistemaId: String,
    /** El botón de skin late hasta que se lo toca por primera vez (idea 4, 05/12). */
    resaltarSkin: Boolean = false,
    onAbrirSelectorSkin: () -> Unit = {},
    onAgregar: (TipoDado) -> Unit,
    /** Un paso de la ráfaga de sumar (mantener el dado o el «+»): devuelve si sigue (frena en el tope y la fluidez). */
    onSumarPaso: (TipoDado) -> Boolean,
    onFinSumar: () -> Unit,
    /** Un paso de quitar uno del tipo: devuelve si quedan (la ráfaga corta en 0). */
    onQuitarPaso: (TipoDado) -> Boolean,
    onFinQuitar: () -> Unit,
    onElegirSkin: (SkinDado) -> Unit,
    onCrearSkin: () -> Unit,
    onEditarSkin: (SkinDado) -> Unit,
    onBorrarSkin: (SkinDado) -> Unit,
    onDeshacerBorrarSkin: () -> Unit,
    modifier: Modifier = Modifier,
    /** Skins con candado (sin Pro): ver [SelectorSkin]. */
    skinBloqueada: (SkinDado) -> Boolean = { false },
    /** Cada vez que cambia (y es > 0) la solapa se abre. Lo usa el botón "Dados" de la barra inferior. */
    solicitudApertura: Int = 0,
    /** Cada vez que cambia (y es > 0) la solapa se cierra. Lo usa la hoja Pro, para que se vea la mesa. */
    solicitudCierre: Int = 0,
    /** Controles para zurdos: el botón "Dados" está a la izquierda y la solapa sale de ese mismo lado. */
    aLaIzquierda: Boolean = false
) {
    val anchoPx = with(LocalDensity.current) { ANCHO_PANEL.toPx() }
    // Cuánto le falta al panel para estar abierto: anchoPx = cerrada (fuera de la pantalla), 0 = abierta.
    // Hacia qué lado se esconde lo decide [haciaAfuera]: +1 a la derecha, −1 a la izquierda.
    val desplazamiento = remember { Animatable(anchoPx) }
    val haciaAfuera = if (aLaIzquierda) -1f else 1f
    val scope = rememberCoroutineScope()
    val progreso = (1f - desplazamiento.value / anchoPx).coerceIn(0f, 1f)
    val vista = LocalView.current

    fun asentar(velocidad: Float) {
        val abrir = when {
            velocidad < -600f -> true
            velocidad > 600f -> false
            else -> desplazamiento.value < anchoPx / 2f
        }
        scope.launch {
            desplazamiento.animateTo(
                if (abrir) 0f else anchoPx,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                initialVelocity = velocidad
            )
        }
    }

    val arrastre = rememberDraggableState { delta ->
        scope.launch { desplazamiento.snapTo((desplazamiento.value + delta * haciaAfuera).coerceIn(0f, anchoPx)) }
    }

    BackHandler(enabled = progreso > 0.01f) { asentar(1000f) }
    LaunchedEffect(solicitudApertura) { if (solicitudApertura > 0) asentar(-1000f) }
    LaunchedEffect(solicitudCierre) { if (solicitudCierre > 0) asentar(1000f) }

    Box(modifier.fillMaxSize()) {
        // Velo: oscurece el resto y cierra al tocarlo.
        if (progreso > 0.01f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f * progreso))
                    .pointerInput(Unit) { detectTapGestures { asentar(1000f) } }
            )
        }

        Row(
            modifier = Modifier
                .align(if (aLaIzquierda) Alignment.CenterStart else Alignment.CenterEnd)
                .fillMaxHeight()
                .offset { IntOffset((desplazamiento.value * haciaAfuera).roundToInt(), 0) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // El panel: los dados se desplazan arriba y las skins quedan fijas abajo.
            Column(
                Modifier
                    .width(ANCHO_PANEL)
                    .fillMaxHeight()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        if (aLaIzquierda) RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
                        else RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                    )
                    .draggable(arrastre, Orientation.Horizontal, onDragStopped = { asentar(it * haciaAfuera) })
                    .safeDrawingPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Con la solapa cerrada no se componen los íconos fuera de pantalla (evita encolar texturas V2).
                if (progreso > 0.01f) {
                val rol = if (especial) RolDado.ESPECIAL else RolDado.NORMAL
                // Orden ascendente de arriba hacia abajo: d4, d6, d8, d10, d12, d20, d%, dF y el Legendario.
                tiposVisibles(pool, tipos).forEachIndexed { i, tipo ->
                    // Cada dado aparece un poco después que el de arriba mientras la solapa se abre.
                    val aparicion = (progreso * 1.8f - i * 0.1f).coerceIn(0f, 1f)
                    val cantidad = pool.count { it.tipo == tipo }
                    val etiqueta = if (tipo == TipoDado.LEGENDARIO) "Legendario" else tipo.etiqueta
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = aparicion
                                translationY = (1f - aparicion) * -24.dp.toPx()
                            }
                    ) {
                        // El "−": una franja que sale de atrás del dado, hacia el lado de la mesa.
                        FranjaQuitar(
                            visible = cantidad > 0, tipo = tipo, ladoDado = LADO_DADO, haciaLaDerecha = aLaIzquierda,
                            modifier = Modifier.padding(top = 2.dp).fillMaxWidth().height(LADO_DADO),
                            corrimiento = ajusteVisual(tipo)
                        )
                        // El «+» (20/12): la misma franja, espejada hacia el borde y siempre a la vista. Ese lado ya
                        // sumaba al tocarlo; ahora se ve.
                        FranjaQuitar(
                            visible = true, tipo = tipo, ladoDado = LADO_DADO, haciaLaDerecha = !aLaIzquierda,
                            modifier = Modifier.padding(top = 2.dp).fillMaxWidth().height(LADO_DADO),
                            corrimiento = ajusteVisual(tipo), mas = true
                        )
                        // Sumar: el dado y todo lo que hay hasta el otro borde. El lado del "−" queda afuera.
                        val ladoQuitar = if (aLaIzquierda) PaddingValues(end = MARGEN_DADO) else PaddingValues(start = MARGEN_DADO)
                        val ladoLibre = if (aLaIzquierda) PaddingValues(start = MARGEN_DADO) else PaddingValues(end = MARGEN_DADO)
                        val agregar = stringResource(R.string.ui_agregar_un_x, etiqueta)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(ladoQuitar)
                                // Tocar suma uno; mantener el dado o el «+» suma en ráfaga (20/12).
                                .tocarOMantener(
                                    habilitado = habilitado,
                                    onToque = { onAgregar(tipo) },
                                    onPaso = { onSumarPaso(tipo) },
                                    onFinRafaga = onFinSumar
                                )
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    if (habilitado) onClick(agregar) { onAgregar(tipo); true }
                                }
                                .padding(ladoLibre)
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.offset(x = ajusteVisual(tipo))) {
                                IconoDado3D(tipo, rol, Modifier.size(LADO_DADO), skinActual)
                                MasMenosUno(cantidad, Modifier.align(Alignment.Center), subida = 20.dp)
                                if (cantidad > 0) {
                                    Box(
                                        Modifier
                                            .align(if (aLaIzquierda) Alignment.TopStart else Alignment.TopEnd)
                                            .saltoAlCambiar(cantidad)
                                            .size(20.dp)
                                            .background(LocalAcento.current, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) { Text("$cantidad", color = Color.Black, fontWeight = FontWeight.Bold, style = estiloCentradoEnCirculo(11.sp)) }
                                }
                            }
                            Text(etiqueta, color = Ivory, fontSize = 12.sp, maxLines = 1)
                        }
                        if (cantidad > 0) {
                            val quitar = stringResource(R.string.ui_quitar_un_x, etiqueta)
                            // 48 dp de toque: lo que no entra entre el borde y el dado sigue fuera del panel, invisible.
                            // Así no le roba lugar al dado, y errarle por poco no cierra el panel.
                            val afuera = LUGAR_QUITAR - MARGEN_DADO
                            Box(
                                Modifier
                                    .align(if (aLaIzquierda) Alignment.TopEnd else Alignment.TopStart)
                                    .offset(x = if (aLaIzquierda) afuera else -afuera, y = 2.dp)
                                    .size(width = LUGAR_QUITAR, height = LADO_DADO)
                                    // Toque: quita uno. Mantener: ráfaga hasta 0, con un solo «Deshacer» (20/12).
                                    .tocarOMantener(
                                        habilitado = habilitado,
                                        onToque = { onQuitarPaso(tipo); onFinQuitar() },
                                        onPaso = { onQuitarPaso(tipo) },
                                        onFinRafaga = onFinQuitar
                                    )
                                    .semantics {
                                        contentDescription = quitar
                                        role = Role.Button
                                        if (habilitado) onClick(quitar) { onQuitarPaso(tipo); onFinQuitar(); true }
                                    }
                            )
                        }
                    }
                }
                }
            }
            // Skins: con qué colores se agregan los dados. Abajo, donde llega el pulgar (antes estaba
            // arriba de todo, al 11 % de la altura); su menú se despliega hacia arriba.
            HorizontalDivider(color = Ivory.copy(alpha = 0.12f))
            // 03/12: el interruptor de los especiales, a la vista (antes estaba en Crear skin → Opciones).
            // Prendido, los dados se agregan como especiales y la skin de abajo es la de ellos.
            if (nombreEspecial != null) {
                Column(
                    Modifier
                        .padding(top = 8.dp)
                        .clickable(enabled = habilitado) { onToggleEspecial() }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.ui_agregar_como), fontSize = 10.sp, color = Ivory.copy(alpha = 0.6f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            nombreEspecial, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            // 03/12: azul como el interruptor prendido (contraste 6,9 contra 4,6 del rojo).
                            color = if (especial) MaterialTheme.colorScheme.primary else Ivory,
                            maxLines = 1, modifier = Modifier.weight(1f, fill = false)
                        )
                        Switch(
                            checked = especial,
                            onCheckedChange = { onToggleEspecial() },
                            enabled = habilitado,
                            modifier = Modifier.scale(0.7f)
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                SelectorSkin(
                    skinActual = skinActual,
                    personalizadas = skinsPersonalizadas,
                    habilitado = habilitado,
                    sistemaId = sistemaId,
                    etiquetaEspecial = if (especial) nombreEspecial else null,
                    abierta = progreso >= 0.99f,
                    resaltar = resaltarSkin,
                    onAbrir = onAbrirSelectorSkin,
                    onElegir = onElegirSkin,
                    onCrear = onCrearSkin,
                    onEditar = onEditarSkin,
                    onBorrar = onBorrarSkin,
                    onDeshacerBorrar = onDeshacerBorrarSkin,
                    bloqueada = skinBloqueada
                )
            }
            }
        }
    }
}
