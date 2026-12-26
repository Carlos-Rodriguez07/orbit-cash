package kinox.orbitcash.domain

import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.data.entity.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PagosTest {

    private val hoy = LocalDate.of(2026, 12, 10)

    // ---------- Cuotas ----------

    @Test
    fun `la app calcula sola el porcentaje y lo que falta`() {
        val tele = tele(pagadasAntes = 3)
        assertEquals(30_000L, tele.totalCentavos)
        assertEquals(25, tele.porcentaje)
        assertEquals(22_500L, tele.faltanCentavos)
        assertFalse(tele.terminada)
    }

    @Test
    fun `cada pago sube el porcentaje y la ultima cuota la termina`() {
        val casi = tele(pagadasAntes = 10, hechos = 1)
        assertEquals(91, casi.porcentaje)
        assertEquals(12, casi.proxima?.cuota)

        val lista = tele(pagadasAntes = 10, hechos = 2)
        assertEquals(100, lista.porcentaje)
        assertEquals(0L, lista.faltanCentavos)
        assertTrue(lista.terminada)
        assertNull(lista.proxima)
    }

    @Test
    fun `las cuotas vencen mes a mes y el dia 31 usa el ultimo dia de los meses cortos`() {
        val vencimientos = tele(dia = 31, inicio = LocalDate.of(2026, 12, 31)).pagos().take(4).map { it.vence }
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31)
            ),
            vencimientos
        )
    }

    @Test
    fun `los pagos hechos cubren las primeras cuotas aunque se paguen por adelantado`() {
        assertEquals(LocalDate.of(2027, 2, 15), tele(hechos = 2).proxima?.vence)
    }

    @Test
    fun `cambiar el dia de pago no deja vencida la cuota`() {
        val nueva = tele(dia = 15).conDiaDePago(5, hoy)
        assertEquals(LocalDate.of(2027, 1, 5), DeudaEnCuotas(nueva).proxima?.vence)
        assertEquals(LocalDate.of(2026, 12, 20), DeudaEnCuotas(tele(dia = 15).conDiaDePago(20, hoy)).proxima?.vence)
    }

    @Test
    fun `cambiar el dia despues de pagar la de este mes no la vuelve a pedir`() {
        val pagada = tele(dia = 15, hechos = 1)
        val nueva = DeudaEnCuotas(pagada.conDiaDePago(28, hoy), pagada.hechos)
        assertEquals(LocalDate.of(2027, 1, 28), nueva.proxima?.vence)
    }

    // ---------- Pagos fijos ----------

    @Test
    fun `lo que vencia antes de anotarlo no sale como atrasado`() {
        assertEquals(LocalDate.of(2027, 1, 5), luz(dia = 5, desde = hoy).proximoPago(emptyList(), hoy).vence)
        assertEquals(LocalDate.of(2026, 12, 10), luz(dia = 10, desde = hoy).proximoPago(emptyList(), hoy).vence)
    }

    @Test
    fun `si no se pago el mes pasado sigue pendiente`() {
        val luz = luz(dia = 28, desde = LocalDate.of(2026, 11, 1))
        assertEquals(LocalDate.of(2026, 11, 28), luz.proximoPago(emptyList(), hoy).vence)
    }

    @Test
    fun `un pago cubre el mes de su vencimiento, no el del dia en que se hizo`() {
        val enero = pagoDe(luz(dia = 2), LocalDate.of(2026, 12, 30), vence = LocalDate.of(2027, 1, 2))
        val finDeMes = LocalDate.of(2026, 12, 30)
        assertEquals(LocalDate.of(2027, 2, 2), luz(dia = 2, desde = finDeMes).proximoPago(listOf(enero), finDeMes).vence)
    }

    @Test
    fun `cambiar el dia de un pago ya hecho este mes no lo vuelve a pedir`() {
        val hecho = pagoDe(luz(dia = 5), LocalDate.of(2026, 12, 5), vence = LocalDate.of(2026, 12, 5))
        assertEquals(LocalDate.of(2027, 1, 20), luz(dia = 20, desde = hoy).proximoPago(listOf(hecho), hoy).vence)
    }

    // ---------- Lo que se ve en Inicio ----------

    @Test
    fun `se ve lo de este mes y, a fin de mes, los primeros dias del siguiente`() {
        val luz = luz(dia = 2, desde = LocalDate.of(2026, 12, 3))
        assertTrue(aLaVista(hoy, luz).isEmpty())
        assertEquals(listOf(LocalDate.of(2027, 1, 2)), aLaVista(LocalDate.of(2026, 12, 27), luz).map { it.vence })
    }

    @Test
    fun `lo pagado este mes sigue a la vista, al final`() {
        val hecho = pagoDe(luz(dia = 5), LocalDate.of(2026, 12, 5), vence = LocalDate.of(2026, 12, 5))
        val luz = luz(dia = 5, desde = LocalDate.of(2026, 12, 1))
        val pagos = pagosALaVista(listOf(luz), listOf(tele().deuda), listOf(hecho), hoy)
        assertEquals(listOf("Tele" to false, "Luz" to true), pagos.map { it.nombre to it.pagado })
    }

    @Test
    fun `lo pagado el mes pasado ya no se ve`() {
        val hecho = pagoDe(luz(dia = 5), LocalDate.of(2026, 11, 5), vence = LocalDate.of(2026, 11, 5))
        assertEquals(listOf(LocalDate.of(2026, 12, 5)), aLaVista(hoy, luz(dia = 5), hecho).map { it.vence })
    }

    private fun aLaVista(hoy: LocalDate, luz: Obligacion, vararg hechos: Movimiento) =
        pagosALaVista(listOf(luz), emptyList(), hechos.toList(), hoy)

    private fun tele(
        pagadasAntes: Int = 0, hechos: Int = 0, dia: Int = 15, inicio: LocalDate = LocalDate.of(2026, 12, 15)
    ) = DeudaEnCuotas(
        Deuda(
            id = 1, nombre = "Tele", cuotaCentavos = 2_500, meses = 12, pagadasAntes = pagadasAntes,
            diaPago = dia, inicio = inicio.toEpochDay()
        ),
        List(hechos) { movimiento(it + 1L, hoy).copy(deudaId = 1) }
    )

    private fun luz(dia: Int, desde: LocalDate = LocalDate.of(2026, 11, 1)) =
        Obligacion(1, "Luz", 2_000, dia, categoriaId = null, desde = desde.toEpochDay())

    private fun pagoDe(luz: Obligacion, el: LocalDate, vence: LocalDate) =
        movimiento(9, el).copy(obligacionId = luz.id, venceEl = vence.toEpochDay())

    private fun movimiento(id: Long, fecha: LocalDate) =
        Movimiento(id, TipoMovimiento.GASTO, 2_500, "Pago", fecha.toEpochDay(), categoriaId = null)
}
