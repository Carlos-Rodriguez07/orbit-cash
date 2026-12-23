package kinox.orbitcash.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.Meta
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** El dinero diario baja al pagar y solo entonces. */
@RunWith(AndroidJUnit4::class)
class PagosTest {

    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java
    ).build()
    private val repo = GastosRepository(db)
    private val hoy = LocalDate.of(2026, 12, 10)

    @After
    fun cerrar() = db.close()

    @Test
    fun unaBaseNuevaNoTieneDatosYUnPagoFijoYaCuenta() = runBlocking {
        assertFalse(repo.hayDatos())
        guardarLuz()
        assertTrue(repo.hayDatos())
    }

    @Test
    fun loPendienteNoDescuentaHastaPagarlo() = runBlocking {
        ingreso(27_000)
        guardarLuz()
        assertEquals(27_000L, dinero())

        assertTrue(repo.registrarPago(pagos().single(), hoy))
        assertEquals(25_000L, dinero())
        assertTrue(pagos().single().pagado)

        repo.quitarPago(pagos().single())
        assertEquals(27_000L, dinero())
        assertFalse(pagos().single().pagado)
    }

    @Test
    fun repetirElMismoPagoNoCobraDosVeces() = runBlocking {
        guardarLuz()
        val tele = guardarTele()
        pagos().forEach { pago ->
            assertTrue(repo.registrarPago(pago, hoy))
            assertFalse(repo.registrarPago(pago, hoy))
        }
        assertEquals(-4_500L, dinero())
        assertEquals(1, repo.obtenerDeuda(tele)?.pagadas)
    }

    @Test
    fun cadaCuotaPagadaSubeElPorcentajeYQuitarlaLoBaja() = runBlocking {
        val id = guardarTele(meses = 4, pagadasAntes = 1)
        assertEquals(25, repo.obtenerDeuda(id)?.porcentaje)
        repo.registrarPago(repo.obtenerDeuda(id)!!.proxima!!, hoy)
        repo.registrarPago(repo.obtenerDeuda(id)!!.proxima!!, hoy)
        assertEquals(75, repo.obtenerDeuda(id)?.porcentaje)

        repo.quitarPago(pagos().last { it.origen == OrigenPago.DEUDA && it.pagado })
        assertEquals(50, repo.obtenerDeuda(id)?.porcentaje)
    }

    @Test
    fun loYaAhorradoSubeLaMetaSinTocarElDineroDiario() = runBlocking {
        ingreso(27_000)
        val meta = Meta(nombre = "Viaje", objetivoCentavos = null, icono = "avion")
            .let { it.copy(id = db.metaDao().insertar(it)) }

        repo.aportarAMeta(meta, 12_000, yaAhorrado = true, hoy = hoy)
        assertEquals(12_000L, repo.saldoMeta(meta.id))
        assertEquals(27_000L, dinero())

        repo.aportarAMeta(meta, 1_000, hoy = hoy)
        assertEquals(13_000L, repo.saldoMeta(meta.id))
        assertEquals(26_000L, dinero())
        assertEquals(1_000L, repo.totales(hoy, hoy).first().gastosCentavos)
    }

    private suspend fun dinero() = repo.dineroDiario().first()
    private suspend fun pagos(): List<PagoPendiente> = repo.pagos { hoy }.first()

    private suspend fun ingreso(centavos: Long) = repo.agregarMovimiento(
        Movimiento(
            tipo = TipoMovimiento.INGRESO, montoCentavos = centavos, descripcion = "Salario",
            fecha = hoy.toEpochDay(), categoriaId = null
        )
    )

    private suspend fun guardarLuz() = db.obligacionDao().insertar(
        Obligacion(nombre = "Luz", montoCentavos = 2_000, diaVencimiento = 20, categoriaId = null, desde = hoy.toEpochDay())
    )

    private suspend fun guardarTele(meses: Int = 12, pagadasAntes: Int = 0) = db.deudaDao().insertar(
        Deuda(
            nombre = "Tele", cuotaCentavos = 2_500, meses = meses, pagadasAntes = pagadasAntes,
            diaPago = 15, inicio = LocalDate.of(2026, 12, 15).toEpochDay()
        )
    )
}
