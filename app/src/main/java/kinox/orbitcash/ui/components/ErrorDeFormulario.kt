package kinox.orbitcash.ui.components

/** A qué campo se refiere un error, para mostrarlo junto a él. */
enum class Campo { NOMBRE, MONTO, MESES, DIA, PAGADAS, CATEGORIA }

/** Con [campo] null el error es del formulario entero. */
data class ErrorDeFormulario(val mensaje: String, val campo: Campo? = null)

fun ErrorDeFormulario?.en(campo: Campo): String? = this?.takeIf { it.campo == campo }?.mensaje

val ErrorDeFormulario?.general: String? get() = this?.takeIf { it.campo == null }?.mensaje
