package kinox.orbitcash.domain

import kinox.orbitcash.data.entity.MovimientoConCategoria
import kinox.orbitcash.data.entity.TipoMovimiento
import java.time.LocalDate

/** Convierte la actividad en una tabla CSV para Excel o Google Sheets. */
object ActividadCsv {

    /** Sin esta marca al inicio, Excel muestra mal las tildes y la ñ. */
    private const val MARCA_UTF8 = "\uFEFF"
    private const val FIN_DE_LINEA = "\r\n"
    private val INICIOS_DE_FORMULA = setOf('=', '+', '-', '@')

    fun generar(actividad: List<MovimientoConCategoria>): String = buildString {
        append(MARCA_UTF8)
        append("Fecha,Tipo,Monto,Descripción,Categoría,Meta").append(FIN_DE_LINEA)
        actividad.forEach { item ->
            val m = item.movimiento
            listOf(
                LocalDate.ofEpochDay(m.fecha).toString(),
                tipo(item),
                Dinero.aTextoEditable(m.montoCentavos),
                texto(m.descripcion),
                texto(item.categoriaNombre.orEmpty()),
                texto(item.metaNombre.orEmpty())
            ).joinTo(this, ",")
            append(FIN_DE_LINEA)
        }
    }

    private fun tipo(item: MovimientoConCategoria): String {
        val deMeta = item.movimiento.metaId != null
        return when (item.movimiento.tipo) {
            TipoMovimiento.INGRESO -> if (deMeta) "Retiro de meta" else "Ingreso"
            TipoMovimiento.GASTO -> if (deMeta) "Ahorro" else "Gasto"
            TipoMovimiento.GASTO_META -> "Gasto de meta"
            TipoMovimiento.YA_AHORRADO -> "Ya ahorrado"
        }
    }

    /** Un texto que empieza como fórmula lleva un apóstrofo, para que la hoja de cálculo no la ejecute. */
    private fun texto(valor: String): String {
        val seguro = if (valor.firstOrNull() in INICIOS_DE_FORMULA) "'$valor" else valor
        val necesitaComillas = seguro.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (necesitaComillas) "\"" + seguro.replace("\"", "\"\"") + "\"" else seguro
    }
}
