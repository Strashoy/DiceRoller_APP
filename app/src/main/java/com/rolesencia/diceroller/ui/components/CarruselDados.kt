package com.rolesencia.diceroller.ui.components

import com.rolesencia.diceroller.ui.texto.texto
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.rolesencia.diceroller.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.rolesencia.diceroller.domain.dados.ordenParaElegir
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.dados.DadoEnMesa
import com.rolesencia.diceroller.domain.dados.ResultadoDado
import com.rolesencia.diceroller.domain.dados.RolDado
import com.rolesencia.diceroller.domain.dados.TipoDado
import com.rolesencia.diceroller.domain.reglas.sistemas.SimboloLegendario
import com.rolesencia.diceroller.ui.mesa3d.IconoDado3D
import com.rolesencia.diceroller.ui.mesa3d.SimbolosLegendarios
import com.rolesencia.diceroller.ui.theme.FondoQuitar
import com.rolesencia.diceroller.ui.theme.GrisContorno
import com.rolesencia.diceroller.ui.theme.LocalAcento
import com.rolesencia.diceroller.ui.theme.LocalAmbiente
import com.rolesencia.diceroller.ui.theme.Ivory

/**
 * Una tarjeta del carrusel. Si en la mesa hay dados del mismo [TipoDado] pero con distinta
 * `(rol, skin.id)` (ej. Dual d12 Esperanza + Miedo, V5 Normal + Hambre, o varios d20 con skins
 * distintas), cada combinación aparece como tarjeta independiente con su propio `+` y `−`.
 */
internal data class EntradaCarrusel(
    val key: String,
    val tipo: TipoDado,
    val muestra: DadoEnMesa,
    val cantidad: Int,
    val resultados: List<ResultadoDado>,
    val esGrupoActivo: Boolean
)

/** Construye las tarjetas del carrusel separando por `(tipo, rol, skin.id)` sin depender del sistema. */
internal fun construirEntradasCarrusel(
    orden: List<TipoDado>,
    pool: List<DadoEnMesa>,
    resultados: List<ResultadoDado>,
    estaRodando: Boolean,
    skinActual: SkinDado
): List<EntradaCarrusel> = buildList {
    for (tipo in orden) {
        val enMesa = pool.filter { it.tipo == tipo }
        val resTipo = if (estaRodando) emptyList() else resultados.filter { it.dado.tipo == tipo }
        if (enMesa.isEmpty()) {
            add(
                EntradaCarrusel(
                    key = tipo.name,
                    tipo = tipo,
                    muestra = DadoEnMesa(-1, tipo, skin = skinActual),
                    cantidad = 0,
                    resultados = resTipo,
                    esGrupoActivo = false
                )
            )
        } else {
            // Primero los normales y luego los especiales; dentro de cada rol, en orden de aparición de skin.
            val grupos = enMesa
                .groupBy { it.rol to it.skin.id }
                .entries
                .sortedBy { (clave, _) -> if (clave.first == RolDado.NORMAL) 0 else 1 }
            grupos.forEachIndexed { idx, (clave, dadosGrupo) ->
                val (rol, skinId) = clave
                add(
                    EntradaCarrusel(
                        key = if (idx == 0) tipo.name else "${tipo.name}|${rol.name}|$skinId",
                        tipo = tipo,
                        muestra = dadosGrupo.first(),
                        cantidad = dadosGrupo.size,
                        resultados = resTipo.filter { it.dado.rol == rol && it.dado.skin.id == skinId },
                        esGrupoActivo = true
                    )
                )
            }
        }
    }
}

/**
 * Fila de dados en la zona del pulgar, como la barra de dados de las apps de rol más usadas:
 * **tocar un dado suma uno, mantenerlo (o tocar el "−") quita uno**.
 *
 * - Antes de tirar, cada grupo `(tipo, rol, skin)` se ve como su **dado en 3D** con un contador
 *   en el acento del ambiente. Si hay dados del mismo tipo con distinta skin o rol, se separan
 *   en tarjetas propias para verlos y sumarlos/quitarlos individualmente.
 * - Después de tirar, cada dado muestra su **poliedro 3D real** rotado con el resultado arriba
 *   y el valor exacto en limpio justo debajo (en acento si decidió la tirada).
 *
 * La fila se desplaza de costado: el elemento cortado en el borde avisa que hay más.
 */
@Composable
fun CarruselDados(
    pool: List<DadoEnMesa>,
    resultados: List<ResultadoDado>,
    destacados: Set<Int>,
    estaRodando: Boolean,
    /** Falso mientras la mesa está ocupada: ni sumar ni quitar dados. */
    habilitado: Boolean,
    skinActual: SkinDado,
    onAgregar: (TipoDado) -> Unit,
    /**
     * Quita el último dado del grupo `(tipo, rol, skinId)` y devuelve cuántos quedan en el grupo (−1 si no quitó
     * nada). Es un paso: el «−» o la tarjeta mantenidos lo repiten en ráfaga hasta 0 (20/12).
     */
    onQuitarDeGrupo: (TipoDado, RolDado, String) -> Int,
    /** Quita ese dado, ya tirado: el «−» de cada dado después de tirar (decisión de Lucas, 20/12). */
    onQuitarDado: (Int) -> Unit,
    /** Terminó un toque o una ráfaga de quitar: ahí sale un solo «Deshacer» con todo lo quitado. */
    onFinQuitar: () -> Unit,
    modifier: Modifier = Modifier,
    /** Agregar replicando la skin y rol propios de una tarjeta ya activa (si es null, usa [onAgregar]). */
    onAgregarComo: ((TipoDado, RolDado, SkinDado) -> Unit)? = null,
    /** Al cambiar de sistema de juego la fila se reordena (ver más abajo). */
    sistemaId: String = "",
    /** Los dados que usa el sistema (03/12); los que ya están en la mesa se muestran igual. */
    tipos: List<TipoDado> = TipoDado.entries
) {
    LocalAmbiente.current   // los colores "Por tipo" dependen del ambiente: repintar si cambia

    // Primero los dados que están en la mesa: en 320 dp entran cuatro o cinco fichas, y con el orden
    // fijo (d4, d6, d8…) el d20 de D&D quedaba fuera de la vista.
    // El orden NO cambia mientras se arma la tirada: si la ficha se corriera al tocarla, el segundo
    // toque caería en otro dado. Se reordena cuando nadie está tocando: al cambiar de sistema y al
    // empezar y terminar una tirada (ahí, además, la fila vuelve al principio para mostrar lo que salió).
    val estado = rememberLazyListState()
    var orden by remember { mutableStateOf(ordenParaElegir(pool, tipos)) }
    val poolActual by rememberUpdatedState(pool)
    LaunchedEffect(sistemaId, estaRodando) {
        orden = ordenParaElegir(poolActual, tipos)
        estado.animateScrollToItem(0)
    }
    // Cuando cambian los tipos que hay en la mesa (sumar un tipo nuevo, quitar el último de uno, por el
    // motivo que sea), la fila vuelve al orden que le corresponde (Lucas, 15/12): sin dados en la mesa,
    // d4, d6, d8… Sumar otro dado de un tipo que ya está no la mueve. Si el orden cambió, la fila vuelve
    // al principio: en 320 dp quedaba corrida y escondía los primeros dados.
    val tiposEnMesa = pool.map { it.tipo }.toSet()
    LaunchedEffect(tiposEnMesa) {
        val nuevo = ordenParaElegir(poolActual, tipos)
        if (nuevo != orden) {
            orden = nuevo
            estado.animateScrollToItem(0)
        }
    }

    val entradas = remember(orden, pool, resultados, estaRodando, skinActual) {
        construirEntradasCarrusel(orden, pool, resultados, estaRodando, skinActual)
    }

    LazyRow(
        // Mientras ruedan los dados la fila se aparta, como el resto de los controles.
        modifier.fillMaxWidth().height(with(LocalDensity.current) { altoFilaDados() }).alpha(if (habilitado) 1f else 0.4f),
        state = estado,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(entradas, key = { it.key }) { entrada ->
            GrupoTipo(
                modifier = Modifier.animateItem(),
                tipo = entrada.tipo,
                muestra = entrada.muestra,
                cantidad = entrada.cantidad,
                resultados = entrada.resultados,
                destacados = destacados,
                habilitado = habilitado,
                onAgregar = {
                    if (entrada.esGrupoActivo && onAgregarComo != null) {
                        onAgregarComo(entrada.tipo, entrada.muestra.rol, entrada.muestra.skin)
                    } else {
                        onAgregar(entrada.tipo)
                    }
                },
                // Un paso de la ráfaga: sigue mientras quede alguno en el grupo (corta en 0).
                onQuitarPaso = { onQuitarDeGrupo(entrada.tipo, entrada.muestra.rol, entrada.muestra.skin.id) > 0 },
                onQuitarDado = onQuitarDado,
                onFinQuitar = onFinQuitar
            )
        }
    }
}

private val ALTO_QUITAR = 32.dp
/** Espacio libre entre el "−" y el recuadro: un toque en el borde no cae en "agregar". */
private val SEPARACION_QUITAR = 6.dp
/** Ancho de cada dado ya tirado dentro de la tarjeta: el «−» de arriba de cada uno usa el mismo, y queda alineado. */
private val ANCHO_FICHA = 48.dp
/** Margen de los lados de la tarjeta, por dentro. */
private val MARGEN_TARJETA = 4.dp

/** El círculo de un «−» o un «+» (24 dp el «−» de arriba, 20 dp el «+» de la esquina). */
@Composable
private fun CirculoSigno(signo: String, lado: Dp, letra: TextUnit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(lado).background(FondoQuitar, CircleShape).border(1.dp, GrisContorno, CircleShape),
        contentAlignment = Alignment.Center
    ) { LetraConTope { Text(signo, color = Ivory, fontWeight = FontWeight.Bold, style = estiloCentradoEnCirculo(letra)) } }
}

@Composable
private fun GrupoTipo(
    tipo: TipoDado,
    muestra: DadoEnMesa,
    cantidad: Int,
    resultados: List<ResultadoDado>,
    destacados: Set<Int>,
    habilitado: Boolean,
    onAgregar: () -> Unit,
    onQuitarPaso: () -> Boolean,
    onQuitarDado: (Int) -> Unit,
    onFinQuitar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nombre = if (tipo == TipoDado.LEGENDARIO) stringResource(R.string.ui_dado_legendario) else tipo.etiqueta
    val etiquetaQuitar = stringResource(R.string.ui_quitar_un_x, nombre)
    val etiquetaAgregar = stringResource(R.string.ui_agregar_un_x, nombre)
    val etiquetaQuitarTodos = stringResource(R.string.ui_quitar_todos_x, nombre)
    val descripcion = buildString {
        append(pluralStringResource(R.plurals.ui_desc_dado_n, cantidad, cantidad, nombre))
        if (resultados.isNotEmpty()) append(stringResource(R.string.ui_desc_dado_salio, resultados.joinToString(", ") { textoValor(tipo, it.valor) }))
        append(stringResource(R.string.ui_desc_dado_agregar))
        if (cantidad > 0) append(stringResource(R.string.ui_desc_dado_quitar))
    }
    val conResultado = resultados.isNotEmpty()
    val acento = LocalAcento.current
    val quitarUno = { onQuitarPaso(); onFinQuitar() }
    // Un paso de ráfaga solo si hay dados (mantener una tarjeta vacía no hace nada).
    val pasoQuitar: (() -> Boolean)? = if (cantidad > 0) onQuitarPaso else null
    // La columna toma el ancho de la ficha (que crece con varios resultados) y la franja del "−" lo llena.
    Column(modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
    // "−" encima del recuadro: la pulsación larga no se descubre sola (todo gesto necesita un
    // control a la vista). Un espacio libre lo separa del recuadro: tocar cerca del "−" nunca agrega
    // un dado por error. Los tipos sin dados reservan el lugar para que la fila quede alineada.
    if (conResultado && habilitado) {
        // Después de tirar (decisión de Lucas, 20/12): un «−» sobre cada dado, que quita justo ese. Antes había uno
        // solo, en el centro de la tarjeta, y con más de ~12 dados iguales quedaba fuera de la pantalla de 320 dp.
        // Quitar cambia la mesa, así que se borran los resultados y la tarjeta vuelve a ser un dado con su número.
        Row(Modifier.height(ALTO_QUITAR).padding(horizontal = MARGEN_TARJETA)) {
            resultados.forEach { r ->
                val etiqueta = stringResource(R.string.ui_quitar_este_x, nombre, textoValor(tipo, r.valor))
                Box(
                    Modifier
                        .width(ANCHO_FICHA)
                        .fillMaxHeight()
                        .clickable(onClickLabel = etiqueta) { onQuitarDado(r.dado.id); onFinQuitar() },
                    contentAlignment = Alignment.Center
                ) { CirculoSigno("−", 24.dp, 16.sp) }
            }
        }
    } else Box(
        Modifier
            .height(ALTO_QUITAR)
            .fillMaxWidth()
            .then(
                if (cantidad > 0 && habilitado) Modifier
                    // Toque: quita uno. Mantener: ráfaga hasta 0 (20/12), con un solo «Deshacer» al terminar.
                    .tocarOMantener(habilitado = true, onToque = quitarUno, onPaso = onQuitarPaso, onFinRafaga = onFinQuitar)
                    .semantics {
                        role = Role.Button
                        onClick(etiquetaQuitar) { quitarUno(); true }
                        customActions = listOf(CustomAccessibilityAction(etiquetaQuitarTodos) { while (onQuitarPaso()) Unit; onFinQuitar(); true })
                    }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (cantidad > 0 && habilitado) CirculoSigno("−", 24.dp, 16.sp)
    }
    Spacer(Modifier.height(SEPARACION_QUITAR))
    Box {
    Box(
        Modifier
            .heightIn(min = 64.dp)
            .widthIn(min = 56.dp)
            // Los tipos que no están en la mesa se ven apagados: así se lee de un vistazo qué hay.
            .alpha(if (cantidad > 0 || conResultado) 1f else 0.45f)
            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            // El borde va por detrás del contenido: el contador queda encima, sin la línea cruzándolo.
            .drawBehind {
                val ancho = (if (cantidad > 0) 1.5.dp else 1.dp).toPx()
                drawRoundRect(
                    color = if (cantidad > 0) acento.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(ancho / 2f, ancho / 2f),
                    size = Size(size.width - ancho, size.height - ancho),
                    cornerRadius = CornerRadius(14.dp.toPx() - ancho / 2f),
                    style = Stroke(width = ancho)
                )
            }
            .clip(RoundedCornerShape(14.dp))
            // Tocar suma uno; mantener quita en ráfaga, como el «−» (decisión de Lucas, 20/12).
            .tocarOMantener(habilitado = habilitado, onToque = onAgregar, onPaso = pasoQuitar, onFinRafaga = onFinQuitar)
            .semantics {
                contentDescription = descripcion
                role = Role.Button
                if (habilitado) {
                    onClick(etiquetaAgregar) { onAgregar(); true }
                    if (cantidad > 0) {
                        onLongClick(etiquetaQuitar) { quitarUno(); true }
                        customActions = listOf(CustomAccessibilityAction(etiquetaQuitarTodos) { while (onQuitarPaso()) Unit; onFinQuitar(); true })
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(horizontal = MARGEN_TARJETA, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (conResultado) {
                // Cada dado tirado mantiene su poliedro 3D real (con su propia skin y el resultado arriba)
                // y muestra el valor en limpio justo debajo, sin repetir la etiqueta del tipo. Todos del mismo
                // ancho, para que el «−» de arriba de cada uno quede alineado.
                Row {
                    resultados.forEach { r ->
                        FichaValor(r, destacado = r.dado.id in destacados)
                    }
                }
            } else {
                IconoDado3D(muestra.tipo, muestra.rol, Modifier.size(44.dp), muestra.skin)
                // El rótulo va centrado entre el borde izquierdo y el «+» de la esquina (pedido de Lucas, 20/12): el
                // botón pesa a la derecha y, centrado en la tarjeta, lo rozaba. Sigue debajo de la figura.
                Text(
                    if (tipo == TipoDado.LEGENDARIO) "dL" else tipo.etiqueta,
                    Modifier.offset(x = -CORRIMIENTO_ROTULO),
                    color = Ivory.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = RENGLON_DADO, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    if (!conResultado) CirculosEsquina(cantidad, acento, habilitado, onAgregar)
    // «+1» que sube al sumar (decisión de Lucas, 20/12), en la esquina de arriba a la izquierda: en el centro lo
    // tapaba el dedo. Va fuera del recorte de la tarjeta para poder subir.
    MasUno(cantidad, Modifier.align(Alignment.TopStart).offset(x = 2.dp, y = (-2).dp))
    }
    }
}

/**
 * Los círculos de la esquina de la tarjeta: la cantidad arriba (desde 2) y el «+» abajo (prueba en el A12, decisión
 * de Lucas del 20/12: todo dado avisa que tocarlo suma). Solo antes de tirar. Van fuera del recorte de la tarjeta.
 */
/** Lado del «+» de la esquina y cuánto sobresale de la tarjeta. */
private val LADO_MAS_ESQUINA = 24.dp
private val SOBRESALE_MAS = 4.dp

/** Medio de lo que el «+» ocupa adentro de la tarjeta: así el rótulo queda centrado en el espacio libre de su izquierda. */
private val CORRIMIENTO_ROTULO = (LADO_MAS_ESQUINA - SOBRESALE_MAS) / 2

@Composable
private fun BoxScope.CirculosEsquina(cantidad: Int, acento: Color, habilitado: Boolean, onAgregar: () -> Unit) {
    if (cantidad >= 2) Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = 4.dp, y = (-4).dp)
            .saltoAlCrecer(cantidad)
            .size(20.dp)
            .background(acento, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        LetraConTope { Text("$cantidad", color = Color.Black, fontWeight = FontWeight.Bold, style = estiloCentradoEnCirculo(11.sp)) }
    }
    // Del tamaño del «−» (24 dp, pedido de Lucas del 20/12): por coherencia y para apretarlo. Tocarlo suma, como la
    // tarjeta; la parte que sobresale también. TalkBack ya tiene «agregar» en la tarjeta.
    CirculoSigno(
        "+", LADO_MAS_ESQUINA, 16.sp,
        Modifier
            .align(Alignment.BottomEnd)
            .offset(x = SOBRESALE_MAS, y = SOBRESALE_MAS)
            .clip(CircleShape)
            .tocarOMantener(habilitado = habilitado, onToque = onAgregar, onPaso = null)
            .clearAndSetSemantics { }
    )
}

/** Un dado ya tirado: su poliedro 3D real con su skin propia y el valor en limpio debajo. */
@Composable
private fun FichaValor(resultado: ResultadoDado, destacado: Boolean) {
    val dado = resultado.dado
    val acento = LocalAcento.current
    Column(
        Modifier
            .width(ANCHO_FICHA)
            .then(
                if (destacado) Modifier
                    .background(acento.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .border(BorderStroke(1.5.dp, acento.copy(alpha = 0.85f)), RoundedCornerShape(10.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                else Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconoDado3D(
            tipo = dado.tipo,
            rol = dado.rol,
            modifier = Modifier.size(40.dp),
            skin = dado.skin,
            valor = resultado.valor,
            destacado = destacado
        )
        if (dado.tipo == TipoDado.LEGENDARIO) {
            val simbolo = SimboloLegendario.de(resultado.valor)
            Icon(
                painterResource(SimbolosLegendarios.recurso(simbolo)),
                contentDescription = simbolo.nombre.texto(),
                tint = if (destacado) acento else Ivory.copy(alpha = 0.92f),
                modifier = Modifier.size(14.dp)
            )
        } else {
            val texto = textoValor(dado.tipo, resultado.valor)
            Text(
                texto,
                color = if (destacado) acento else Ivory.copy(alpha = 0.92f),
                fontSize = 12.sp,
                lineHeight = RENGLON_DADO,
                fontWeight = if (destacado) FontWeight.Black else FontWeight.Bold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
    }
}
