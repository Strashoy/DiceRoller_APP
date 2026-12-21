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
import kotlin.math.sqrt
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.ui.layout.layout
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
 * Fila de dados en la zona del pulgar. Cada tarjeta tiene sus botones en las esquinas (Lucas, 20/12): **el «+» suma
 * uno, el «−» quita uno** y mantenerlo quita en ráfaga. La tarjeta en sí no responde al toque.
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
     * nada). Es un paso: el «−» mantenido lo repite en ráfaga hasta 0 (20/12).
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = ESPACIO_ARRIBA_FILA_DADOS, bottom = ESPACIO_ABAJO_FILA_DADOS),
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

/** Ancho de cada dado ya tirado dentro de la tarjeta: los «−» de cada uno quedan a la misma distancia. */
private val ANCHO_FICHA = 48.dp
/** Margen de la tarjeta, por dentro. */
private val MARGEN_TARJETA = 4.dp
/** Lado de los círculos «−» y «+» de las esquinas, y cuánto sobresalen de la tarjeta. */
private val LADO_SIGNO = 24.dp
private val SOBRESALE_SIGNO = 4.dp
/**
 * Zona que se puede tocar alrededor del círculo: 6 dp más por lado. La tarjeta ya no responde al toque (Lucas,
 * 20/12), así que la zona de un botón no le roba toques a nada; y no llega a los botones de arriba ni de abajo.
 */
private val TOQUE_SIGNO = LADO_SIGNO + 12.dp
/**
 * Espacio entre la fila de dados y los botones de arriba y de abajo (ver [altoFilaDados]). Se ve el mismo, 16 dp, de
 * borde a borde: los chips de arriba (Historial, Guardar) ya tienen 8 dp invisibles de zona táctil debajo de su borde.
 */
internal val ESPACIO_ARRIBA_FILA_DADOS = 8.dp
internal val ESPACIO_ABAJO_FILA_DADOS = 16.dp

/** El círculo de un «−» o un «+». */
@Composable
private fun CirculoSigno(signo: String, modifier: Modifier = Modifier) {
    Box(
        modifier.size(LADO_SIGNO).background(FondoQuitar, CircleShape).border(1.dp, GrisContorno, CircleShape),
        contentAlignment = Alignment.Center
    ) { LetraConTope { Text(signo, color = Ivory, fontWeight = FontWeight.Bold, style = estiloCentradoEnCirculo(16.sp)) } }
}

/**
 * Un botón «−» o «+» en una esquina: el círculo sobresale [SOBRESALE_SIGNO] de la esquina y la zona de toque lo
 * rodea. [deArriba] y [aLaIzquierda] dicen qué esquina; [corrimientoX] corre el botón a lo largo de la tarjeta (el
 * «−» de cada dado ya tirado).
 */
@Composable
private fun BoxScope.BotonEsquina(
    signo: String,
    deArriba: Boolean,
    aLaIzquierda: Boolean,
    modifier: Modifier,
    corrimientoX: Dp = 0.dp
) {
    val afuera = SOBRESALE_SIGNO + (TOQUE_SIGNO - LADO_SIGNO) / 2
    Box(
        Modifier
            .align(
                when {
                    deArriba && aLaIzquierda -> Alignment.TopStart
                    deArriba -> Alignment.TopEnd
                    aLaIzquierda -> Alignment.BottomStart
                    else -> Alignment.BottomEnd
                }
            )
            .offset(
                x = if (aLaIzquierda) corrimientoX - afuera else afuera,
                y = if (deArriba) -afuera else afuera
            )
            .size(TOQUE_SIGNO)
            .then(modifier),
        contentAlignment = Alignment.Center
    ) { CirculoSigno(signo) }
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
    }
    val conResultado = resultados.isNotEmpty()
    val acento = LocalAcento.current
    val quitarUno = { onQuitarPaso(); onFinQuitar() }
    // La tarjeta en sí no responde al toque (Lucas, 20/12): con el «−» y el «+» en sus esquinas, un toque en el dado
    // caía cerca de dos botones. Suma el «+», quita el «−». TalkBack sí la puede activar: agregar y quitar.
    Box(modifier) {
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
            .semantics {
                contentDescription = descripcion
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
            Modifier.padding(MARGEN_TARJETA),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (conResultado) {
                // Cada dado tirado mantiene su poliedro 3D real (con su propia skin y el resultado arriba)
                // y muestra el valor en limpio justo debajo, sin repetir la etiqueta del tipo. Todos del mismo
                // ancho, para que el «−» de cada uno quede a la misma distancia.
                Row {
                    resultados.forEach { r ->
                        FichaValor(r, destacado = r.dado.id in destacados)
                    }
                }
            } else {
                IconoDado3D(muestra.tipo, muestra.rol, Modifier.size(44.dp), muestra.skin)
                // Lugar del rótulo: el rótulo va encima, ubicado con la tarjeta ya medida.
                Spacer(Modifier.height(with(LocalDensity.current) { altoRenglon(11.sp, RENGLON_DADO) }))
            }
        }
        if (!conResultado) RotuloJuntoAlMas(if (tipo == TipoDado.LEGENDARIO) "dL" else tipo.etiqueta, Modifier.matchParentSize())
    }
    if (habilitado && conResultado) {
        // Después de tirar (decisión de Lucas, 20/12): un «−» en la esquina de arriba a la izquierda de cada dado, que
        // quita justo ese. Quitar cambia la mesa: se borran los resultados y la tarjeta vuelve a ser un dado.
        resultados.forEachIndexed { n, r ->
            val etiqueta = stringResource(R.string.ui_quitar_este_x, nombre, textoValor(tipo, r.valor))
            BotonEsquina(
                "−", deArriba = true, aLaIzquierda = true,
                corrimientoX = ANCHO_FICHA * n,
                modifier = Modifier.clickable(onClickLabel = etiqueta) { onQuitarDado(r.dado.id); onFinQuitar() }
            )
        }
    }
    if (!conResultado) {
        // Antes de tirar: «−» arriba a la izquierda (toque: quita uno; mantener: ráfaga hasta 0, con un solo
        // «Deshacer»), la cantidad arriba a la derecha y el «+» abajo a la derecha. Todos fuera del recorte.
        if (habilitado && cantidad > 0) BotonEsquina(
            "−", deArriba = true, aLaIzquierda = true,
            modifier = Modifier
                .clip(CircleShape)
                .tocarOMantener(habilitado = true, onToque = quitarUno, onPaso = onQuitarPaso, onFinRafaga = onFinQuitar)
                .clearAndSetSemantics { }
        )
        Cantidad(cantidad, acento)
        BotonEsquina(
            "+", deArriba = false, aLaIzquierda = false,
            modifier = Modifier
                .clip(CircleShape)
                .tocarOMantener(habilitado = habilitado, onToque = onAgregar, onPaso = null)
                .clearAndSetSemantics { }
        )
    }
    }
}

/** El círculo de la cantidad, arriba a la derecha (desde 2), con el «+1»/«−1» encima (Lucas, 20/12). */
@Composable
private fun BoxScope.Cantidad(cantidad: Int, acento: Color) {
    if (cantidad >= 2) Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = SOBRESALE_SIGNO, y = -SOBRESALE_SIGNO)
            .saltoAlCambiar(cantidad)
            .size(20.dp)
            .background(acento, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        LetraConTope { Text("$cantidad", color = Color.Black, fontWeight = FontWeight.Bold, style = estiloCentradoEnCirculo(11.sp)) }
    }
    // Un poco por encima del círculo, centrado con él. Con 1 dado no hay círculo, pero sale en el mismo lugar.
    MasMenosUno(
        cantidad,
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = SOBRESALE_SIGNO, y = -SOBRESALE_SIGNO - ALTO_MAS_MENOS_UNO)
            .width(20.dp)
    )
}

/**
 * El rótulo («d4», «d10») entre el centro del espacio libre a la izquierda del «+» y el centro del dado (Lucas, 20/12). Se calcula con lo que mide el texto y con la curva del «+» a la altura del
 * texto ([xRotulo]), así que sigue valiendo si cambia la letra o el tamaño del «+».
 */
@Composable
private fun RotuloJuntoAlMas(texto: String, modifier: Modifier) {
    // [modifier] la estira al tamaño de la tarjeta (matchParentSize): así se conoce el ancho real, que en una fila que
    // se desplaza de costado no viene dado de antemano.
    Box(modifier) {
        Text(
            texto,
            Modifier.layout { medible, limites ->
                val p = medible.measure(limites.copy(minWidth = 0, minHeight = 0))
                val margen = MARGEN_TARJETA.toPx()
                val x = xRotulo(
                    anchoTarjeta = limites.maxWidth,
                    anchoTexto = p.width,
                    altoTexto = p.height,
                    margenAbajo = margen,
                    ladoSigno = LADO_SIGNO.toPx(),
                    sobresale = SOBRESALE_SIGNO.toPx()
                )
                layout(limites.maxWidth, limites.maxHeight) {
                    p.place(x.roundToInt(), (limites.maxHeight - margen - p.height).roundToInt())
                }
            },
            color = Ivory.copy(alpha = 0.85f), fontSize = 11.sp, lineHeight = RENGLON_DADO, fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Dónde empieza el rótulo, medido desde el borde izquierdo de la tarjeta: a mitad de camino entre quedar centrado en
 * el espacio libre (el mismo espacio hasta el borde que hasta el «+») y quedar centrado debajo del dado. El «+» es un
 * círculo: a la altura del medio del texto su borde está algo más a la derecha que su punto más a la izquierda.
 */
internal fun xRotulo(
    anchoTarjeta: Int,
    anchoTexto: Int,
    altoTexto: Int,
    margenAbajo: Float,
    ladoSigno: Float,
    sobresale: Float
): Float {
    val radio = ladoSigno / 2
    // Centro del «+», medido desde la esquina de abajo a la derecha hacia adentro.
    val adentro = radio - sobresale
    // Distancia vertical entre el centro del «+» y el medio del texto.
    val dy = (margenAbajo + altoTexto / 2f) - adentro
    val mitadCuerda = if (abs(dy) < radio) sqrt(radio * radio - dy * dy) else 0f
    val bordeDelMas = anchoTarjeta - adentro - mitadCuerda
    val centradoEnLoLibre = ((bordeDelMas - anchoTexto) / 2f).coerceAtLeast(0f)
    // Centrado en el espacio libre, el rótulo se veía corrido a la izquierda: el ojo lo compara con el dado de arriba,
    // que está centrado en la tarjeta. Queda a mitad de camino entre los dos centros (opción A de Lucas, 20/12).
    val centradoBajoElDado = (anchoTarjeta - anchoTexto) / 2f
    return (centradoEnLoLibre + centradoBajoElDado) / 2f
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
