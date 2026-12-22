package com.carlos.gastosquincena.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.domain.CalendarioPeriodos
import com.carlos.gastosquincena.domain.Periodo
import com.carlos.gastosquincena.domain.TipoPeriodo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PagosDelPeriodoTest {

    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java
    ).build()
    private val repo = GastosRepository(db)

    // La 1.ª quincena va del 19 al 10 (unos 22 días): un pago del 5 y del 20 vence dos veces en ella.
    private val largo = TipoPeriodo.Quincenal(10, 18)

    @After
    fun cerrar() = db.close()

    @Test
    fun unaBaseNuevaNoTieneDatosYUnPagoFijoYaCuenta() = runBlocking {
        assertEquals(false, repo.hayDatos())
        db.obligacionDao().insertar(
            Obligacion(nombre = "Luz", montoCentavos = 1, diaVencimiento = 1,
                frecuencia = Frecuencia.MENSUAL, categoriaId = null)
        )
        assertEquals(true, repo.hayDatos())
    }

    @Test
    fun siVenceDosVecesCadaPagoSeMarcaYSeQuitaPorSeparado() = runBlocking {
        db.obligacionDao().insertar(
            Obligacion(nombre = "Gimnasio", montoCentavos = 1_000, diaVencimiento = 5,
                frecuencia = Frecuencia.QUINCENAL, categoriaId = null)
        )
        val periodo = Periodo(2027, 2, 1, largo)   // 19 ene – 10 feb
        val hoy = LocalDate.of(2027, 1, 21)
        suspend fun pagados() = repo.pagosDelPeriodo(periodo, CalendarioPeriodos(tipo = largo)).first()
            .sortedBy { it.vence }

        assertEquals(listOf(false, false), pagados().map { it.pagado })
        repo.registrarPago(pagados()[0], hoy)
        assertEquals(listOf(true, false), pagados().map { it.pagado })
        repo.registrarPago(pagados()[1], hoy)
        assertEquals(listOf(true, true), pagados().map { it.pagado })
        repo.quitarPago(pagados()[1])
        assertEquals(listOf(true, false), pagados().map { it.pagado })
        repo.quitarPago(pagados()[0])
        assertEquals(listOf(false, false), pagados().map { it.pagado })
    }
}
