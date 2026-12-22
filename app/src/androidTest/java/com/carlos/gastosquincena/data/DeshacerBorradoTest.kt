package com.carlos.gastosquincena.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.Meta
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.TipoMovimiento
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
    fun elPagoQueSaldoUnaDeudaVuelveADejarlaSaldada() = runBlocking {
        val deuda = guardarDeuda(saldo = 0, activa = false)
        val pago = guardar(TipoMovimiento.GASTO, 2_500, deudaId = deuda.id)

        repo.eliminarMovimiento(pago)
        assertEquals(deuda.copy(saldoCentavos = 2_500, activa = true), repo.obtenerDeuda(deuda.id))

        assertTrue(repo.restaurarMovimiento(pago))
        assertEquals(deuda, repo.obtenerDeuda(deuda.id))
    }

    @Test
    fun repetirElGestoNoCambiaElSaldoDosVeces() = runBlocking {
        val deuda = guardarDeuda(saldo = 10_000, activa = true)
        val pago = guardar(TipoMovimiento.GASTO, 2_500, deudaId = deuda.id)

        repeat(2) { repo.eliminarMovimiento(pago) }
        assertEquals(12_500L, repo.obtenerDeuda(deuda.id)?.saldoCentavos)

        repeat(2) { repo.restaurarMovimiento(pago) }
        assertEquals(10_000L, repo.obtenerDeuda(deuda.id)?.saldoCentavos)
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

    private suspend fun guardarDeuda(saldo: Long, activa: Boolean): Deuda {
        val deuda = Deuda(
            nombre = "Tarjeta", saldoCentavos = saldo, tasaAnual = 24.0,
            pagoMinimoCentavos = 2_500, diaPago = 15, activa = activa
        )
        return deuda.copy(id = db.deudaDao().insertar(deuda))
    }
}
