package com.rolesencia.diceroller.ui.skins

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rolesencia.diceroller.R
import com.rolesencia.diceroller.domain.apariencia.EstiloSkin
import com.rolesencia.diceroller.domain.apariencia.IdeaSkin
import com.rolesencia.diceroller.domain.apariencia.SkinDado
import com.rolesencia.diceroller.domain.apariencia.Tipografia

/**
 * Tanda 4c del inglés (02/12): los nombres que ve el usuario, en el idioma de la app. El dominio
 * conserva sus textos en español (id estable para guardar); acá se elige el recurso por id o por enum.
 * Las skins personalizadas no están en la lista: se muestran con el nombre que les puso el usuario.
 */
private val NOMBRES_SKINS: Map<String, Int> = mapOf(
    "por_tipo" to R.string.skin_por_tipo,
    "set_pastel" to R.string.skin_set_pastel,
    "set_oscura" to R.string.skin_set_oscura,
    "set_joyas" to R.string.skin_set_joyas,
    "set_elementos" to R.string.skin_set_elementos,
    "set_grises" to R.string.skin_set_grises,
    "marfil" to R.string.skin_marfil,
    "blanco" to R.string.skin_blanco,
    "negro" to R.string.skin_negro,
    "gris" to R.string.skin_gris,
    "rojo" to R.string.skin_rojo,
    "granate" to R.string.skin_granate,
    "naranja" to R.string.skin_naranja,
    "amarillo" to R.string.skin_amarillo,
    "lima" to R.string.skin_lima,
    "verde" to R.string.skin_verde,
    "bosque" to R.string.skin_bosque,
    "turquesa" to R.string.skin_turquesa,
    "celeste" to R.string.skin_celeste,
    "azul" to R.string.skin_azul,
    "marino" to R.string.skin_marino,
    "violeta" to R.string.skin_violeta,
    "lavanda" to R.string.skin_lavanda,
    "rosa" to R.string.skin_rosa,
    "fucsia" to R.string.skin_fucsia,
    "marron" to R.string.skin_marron,
    "beige" to R.string.skin_beige,
    "rubi" to R.string.skin_rubi,
    "esmeralda" to R.string.skin_esmeralda,
    "zafiro" to R.string.skin_zafiro,
    "amatista" to R.string.skin_amatista,
    "topacio" to R.string.skin_topacio,
    "onix" to R.string.skin_onix,
    "perla" to R.string.skin_perla,
    "jade" to R.string.skin_jade,
    "aguamarina" to R.string.skin_aguamarina,
    "citrino" to R.string.skin_citrino,
    "oro" to R.string.skin_oro,
    "plata" to R.string.skin_plata,
    "bronce" to R.string.skin_bronce,
    "cobre" to R.string.skin_cobre,
    "oro_rosa" to R.string.skin_oro_rosa,
    "hierro" to R.string.skin_hierro,
    "rolesencia" to R.string.skin_rolesencia,
    "vampiro" to R.string.skin_vampiro,
    "hielo" to R.string.skin_hielo,
    "fuego" to R.string.skin_fuego,
    "elfico" to R.string.skin_elfico,
    "neon" to R.string.skin_neon,
    "hueso" to R.string.skin_hueso,
    "pergamino" to R.string.skin_pergamino,
    "abismo" to R.string.skin_abismo,
    "toxico" to R.string.skin_toxico,
    "real" to R.string.skin_real,
    "ajedrez" to R.string.skin_ajedrez,
    "arlequin" to R.string.skin_arlequin,
    "atardecer" to R.string.skin_atardecer,
    "oceano" to R.string.skin_oceano,
    "rubi_cristal" to R.string.skin_rubi_cristal,
    "zafiro_cristal" to R.string.skin_zafiro_cristal,
    "cristal" to R.string.skin_cristal,
    "oro_pulido" to R.string.skin_oro_pulido,
    "plata_pulida" to R.string.skin_plata_pulida,
    "cobre_pulido" to R.string.skin_cobre_pulido,
    "marmol_blanco" to R.string.skin_marmol_blanco,
    "marmol_negro" to R.string.skin_marmol_negro,
    "galaxia" to R.string.skin_galaxia,
    "purpurina_rosa" to R.string.skin_purpurina_rosa,
    "fantasma" to R.string.skin_fantasma,
    "brasa" to R.string.skin_brasa,
    "romano" to R.string.skin_romano,
    "maquina" to R.string.skin_maquina,
    "caligrafia" to R.string.skin_caligrafia,
    "v5_hambre" to R.string.skin_v5_hambre,
    "v5_normal" to R.string.skin_v5_normal,
    "dh_esperanza" to R.string.skin_dh_esperanza,
    "dh_miedo" to R.string.skin_dh_miedo,
    "yze_base" to R.string.skin_yze_base,
    "yze_estres" to R.string.skin_yze_estres,
    "sr_matriz" to R.string.skin_sr_matriz,
    "coc_mythos" to R.string.skin_coc_mythos,
    "fate_pergamino" to R.string.skin_fate_pergamino,
    "pbta_apocalipsis" to R.string.skin_pbta_apocalipsis,
    "fitd_humo" to R.string.skin_fitd_humo,
    "dado_legendario" to R.string.skin_dado_legendario,
)

@Composable
fun SkinDado.nombreVisible(): String = NOMBRES_SKINS[id]?.let { stringResource(it) } ?: nombre

fun SkinDado.nombreVisible(contexto: Context): String = NOMBRES_SKINS[id]?.let { contexto.getString(it) } ?: nombre

@StringRes
fun EstiloSkin.resTitulo(): Int = when (this) {
    EstiloSkin.SOLIDO -> R.string.estilo_solido
    EstiloSkin.BICOLOR -> R.string.estilo_bicolor
    EstiloSkin.DEGRADADO -> R.string.estilo_degradado
    EstiloSkin.GEMA -> R.string.estilo_gema
    EstiloSkin.METALICO -> R.string.estilo_metalico
    EstiloSkin.MARMOL -> R.string.estilo_marmol
    EstiloSkin.PURPURINA -> R.string.estilo_purpurina
    EstiloSkin.BRILLO_NOCTURNO -> R.string.estilo_brillo_nocturno
    EstiloSkin.IMAGEN -> R.string.estilo_imagen
}

/** null si el estilo no usa segundo color. */
@StringRes
fun EstiloSkin.resColor2(): Int? = when (this) {
    EstiloSkin.SOLIDO -> null
    EstiloSkin.BICOLOR -> R.string.estilo_bicolor_color2
    EstiloSkin.DEGRADADO -> R.string.estilo_degradado_color2
    EstiloSkin.GEMA -> null
    EstiloSkin.METALICO -> null
    EstiloSkin.MARMOL -> R.string.estilo_marmol_color2
    EstiloSkin.PURPURINA -> R.string.estilo_purpurina_color2
    EstiloSkin.BRILLO_NOCTURNO -> R.string.estilo_brillo_nocturno_color2
    EstiloSkin.IMAGEN -> null
}

@StringRes
fun EstiloSkin.resExplicacion(): Int = when (this) {
    EstiloSkin.SOLIDO -> R.string.estilo_solido_explicacion
    EstiloSkin.BICOLOR -> R.string.estilo_bicolor_explicacion
    EstiloSkin.DEGRADADO -> R.string.estilo_degradado_explicacion
    EstiloSkin.GEMA -> R.string.estilo_gema_explicacion
    EstiloSkin.METALICO -> R.string.estilo_metalico_explicacion
    EstiloSkin.MARMOL -> R.string.estilo_marmol_explicacion
    EstiloSkin.PURPURINA -> R.string.estilo_purpurina_explicacion
    EstiloSkin.BRILLO_NOCTURNO -> R.string.estilo_brillo_nocturno_explicacion
    EstiloSkin.IMAGEN -> R.string.estilo_imagen_explicacion
}

@StringRes
fun Tipografia.resTitulo(): Int = when (this) {
    Tipografia.CLASICA -> R.string.tipografia_clasica
    Tipografia.MODERNA -> R.string.tipografia_moderna
    Tipografia.TECNICA -> R.string.tipografia_tecnica
    Tipografia.MANUSCRITA -> R.string.tipografia_manuscrita
    Tipografia.ANTIGUA -> R.string.tipografia_antigua
    Tipografia.CONDENSADA -> R.string.tipografia_condensada
    Tipografia.ROMANA -> R.string.tipografia_romana
}

@StringRes
fun IdeaSkin.resTitulo(): Int = when (this) {
    IdeaSkin.COMPLEMENTARIO -> R.string.idea_complementario
    IdeaSkin.ANALOGO -> R.string.idea_analogo
    IdeaSkin.TRIADA -> R.string.idea_triada
    IdeaSkin.PASTEL -> R.string.idea_pastel
    IdeaSkin.NEON -> R.string.idea_neon
    IdeaSkin.MONOCROMO -> R.string.idea_monocromo
    IdeaSkin.METALICO -> R.string.idea_metalico
    IdeaSkin.SORPRESA -> R.string.idea_sorpresa
}
