package kinox.orbitcash.domain

import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.MovimientoConCategoria
import kinox.orbitcash.data.entity.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ActividadCsvTest {

    @Test
    fun `sin actividad solo lleva los titulos`() {
        assertEquals("\uFEFFFecha,Tipo,Monto,Descripción,Categoría,Meta\r\n", ActividadCsv.generar(emptyList()))
    }

    @Test
    fun `cada movimiento es una fila con el monto sin simbolos ni separador de miles`() {
        val csv = ActividadCsv.generar(
            listOf(
                item("Café", 300, categoria = "Comida"),
                item("Quincena", 125_050, TipoMovimiento.INGRESO, categoria = "Salario")
            )
        )

        assertEquals(
            listOf("2026-12-21,Gasto,3.00,Café,Comida,", "2026-12-21,Ingreso,1250.50,Quincena,Salario,"),
            filas(csv)
        )
    }

    @Test
    fun `los movimientos de una meta se distinguen de los normales`() {
        val csv = ActividadCsv.generar(
            listOf(TipoMovimiento.GASTO, TipoMovimiento.INGRESO, TipoMovimiento.GASTO_META, TipoMovimiento.YA_AHORRADO)
                .map { item("Viaje", 1_000, it, meta = "Playa") }
        )

        assertEquals(listOf("Ahorro", "Retiro de meta", "Gasto de meta", "Ya ahorrado"), filas(csv).map { it.split(",")[1] })
        assertTrue(filas(csv).all { it.endsWith(",Playa") })
    }

    @Test
    fun `comas, comillas y saltos de linea no rompen las columnas`() {
        val csv = ActividadCsv.generar(listOf(item("Pan, leche y \"queso\"\nfresco", 500)))

        assertTrue(csv.endsWith("Gasto,5.00,\"Pan, leche y \"\"queso\"\"\nfresco\",,\r\n"))
    }

    @Test
    fun `una descripcion que parece formula queda como texto`() {
        assertEquals("2026-12-21,Gasto,5.00,'=1+1,,", filas(ActividadCsv.generar(listOf(item("=1+1", 500)))).single())
    }

    private fun filas(csv: String) = csv.split("\r\n").drop(1).dropLast(1)

    private fun item(
        descripcion: String,
        centavos: Long,
        tipo: TipoMovimiento = TipoMovimiento.GASTO,
        categoria: String? = null,
        meta: String? = null
    ) = MovimientoConCategoria(
        Movimiento(
            tipo = tipo, montoCentavos = centavos, descripcion = descripcion,
            fecha = LocalDate.of(2026, 12, 21).toEpochDay(), categoriaId = null,
            metaId = if (meta != null) 1 else null
        ),
        categoriaNombre = categoria,
        metaNombre = meta
    )
}
