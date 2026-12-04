package com.rolesencia.diceroller.domain.apariencia

/**
 * Las fichas SkinV2 cargadas al abrir la app (03/12): las de `assets/skins/` y, en debug, las importadas.
 *
 * El id de una ficha es el nombre de su archivo. Si coincide con una skin del catálogo (por ejemplo
 * `dado_legendario`), esa skin pasa a dibujarse con el motor V2 y conserva su nombre, su categoría y su
 * regla Pro. Si no coincide con ninguna, es una skin "de laboratorio": solo se ofrece en la versión debug.
 */
object FichasV2 {
    private val fichas = linkedMapOf<String, SkinV2>()

    /** Sube cada vez que cambian las fichas: las cachés de texturas lo miran para no servir una vieja. */
    @Volatile var version: Int = 0
        private set

    @Synchronized
    fun registrar(id: String, ficha: SkinV2) {
        fichas[id] = ficha
        version++
    }

    fun de(id: String?): SkinV2? = id?.let { fichas[it] }

    /** Skins que existen solo como ficha (sin entrada en el catálogo de código). */
    val laboratorio: List<SkinDado>
        @Synchronized get() = fichas.filterKeys { id -> CatalogoSkins.predefinidas.none { it.id == id } }
            .map { (id, f) -> comoSkin(id, f) }

    /** Una ficha vista como [SkinDado] para el resto de la app (selector, mesa, preferencias). */
    fun comoSkin(id: String, f: SkinV2): SkinDado {
        val p = PaletaV2(f)
        return SkinDado(id, f.nombre, CategoriaSkin.LABORATORIO, p.cuerpo, p.tinta, p.aristas, tipografia = p.tipografia)
    }

    /** Para los tests. */
    @Synchronized
    internal fun limpiar() {
        fichas.clear()
        version++
    }
}
