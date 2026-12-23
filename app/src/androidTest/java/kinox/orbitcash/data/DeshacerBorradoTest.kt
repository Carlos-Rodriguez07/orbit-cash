package kinox.orbitcash.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.Meta
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.TipoMovimiento
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Borrar y deshacer con una base en memoria: debe quedar todo exactamente como estaba. */
@RunWith(AndroidJUnit4::class)
class DeshacerBorradoTest {

    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java
    ).build()
    private val repo = GastosRepository(db)

    @After
    fun cerrar() = db.close()

    @Test
    fun unGastoNormalVuelveIgual() = runBlocking {
        val gasto = guardar(TipoMovimiento.GASTO, 300)

        assertTrue(repo.eliminarMovimiento(gasto))
        assertNull(repo.obtenerMovimiento(gasto.id))

        assertTrue(repo.restaurarMovimiento(gasto))
        assertEquals(gasto, repo.obtenerMovimiento(gasto.id))
    }

    @Test
    fun borrarLaUltimaCuotaReabreLaDeudaYDeshacerLaTermina() = runBlocking {
        val id = db.deudaDao().insertar(
            Deuda(nombre = "Tele", cuotaCentavos = 2_500, meses = 12, pagadasAntes = 11, diaPago = 15, inicio = 20_000)
        )
        val pago = guardar(TipoMovimiento.GASTO, 2_500, deudaId = id)
        assertEquals(true, repo.obtenerDeuda(id)?.terminada)

        // Si el gesto llega dos veces, cuenta una.
        repeat(2) { repo.eliminarMovimiento(pago) }
        assertEquals(11, repo.obtenerDeuda(id)?.pagadas)

        repeat(2) { assertTrue(repo.restaurarMovimiento(pago)) }
        assertEquals(true, repo.obtenerDeuda(id)?.terminada)
    }

    @Test
    fun unRetiroNoVuelveSiDejariaLaMetaEnNegativo() = runBlocking {
        val metaId = db.metaDao().insertar(Meta(nombre = "Viaje", objetivoCentavos = null, icono = "avion"))
        guardar(TipoMovimiento.GASTO, 1_000, metaId = metaId)
        val retiro = guardar(TipoMovimiento.INGRESO, 800, metaId = metaId)
        repo.eliminarMovimiento(retiro)
        guardar(TipoMovimiento.GASTO_META, 500, metaId = metaId)

        assertFalse(repo.restaurarMovimiento(retiro))
        assertEquals(500L, repo.saldoMeta(metaId))
    }

    @Test
    fun unAporteNoVuelveSiSuMetaYaNoExiste() = runBlocking {
        val meta = Meta(nombre = "Viaje", objetivoCentavos = null, icono = "avion")
            .let { it.copy(id = db.metaDao().insertar(it)) }
        val aporte = guardar(TipoMovimiento.GASTO, 1_000, metaId = meta.id)
        repo.eliminarMovimiento(aporte)
        assertTrue(repo.eliminarMeta(meta))

        assertFalse(repo.restaurarMovimiento(aporte))
        assertNull(repo.obtenerMovimiento(aporte.id))
    }

    private suspend fun guardar(
        tipo: TipoMovimiento,
        centavos: Long,
        deudaId: Long? = null,
        metaId: Long? = null
    ): Movimiento {
        val movimiento = Movimiento(
            tipo = tipo, montoCentavos = centavos, descripcion = "Prueba", fecha = 20_000,
            categoriaId = null, deudaId = deudaId, metaId = metaId
        )
        return movimiento.copy(id = db.movimientoDao().insertar(movimiento))
    }
}
