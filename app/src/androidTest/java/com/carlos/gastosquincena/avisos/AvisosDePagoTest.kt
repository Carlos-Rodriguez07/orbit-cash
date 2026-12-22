package com.carlos.gastosquincena.avisos

import android.Manifest
import android.app.NotificationManager
import android.os.Build
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.carlos.gastosquincena.data.AppDatabase
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.Recordatorios
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AvisosDePagoTest {

    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentacion.targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val repo = GastosRepository(db)
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val hoy = LocalDate.of(2026, 12, 21)

    @Before
    fun permitir() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentacion.uiAutomation.grantRuntimePermission(
                context.packageName, Manifest.permission.POST_NOTIFICATIONS
            )
        }
        manager.cancelAll()
    }

    @After
    fun limpiar() {
        manager.cancelAll()
        db.close()
    }

    @Test
    fun avisaElPagoDeMananaYSeQuitaAlPagarlo() = runBlocking {
        val avisos = AvisosDePago(context).also { it.crearCanal() }
        guardar("Luz", dia = 22)
        guardar("Agua", dia = 28)

        val pagos = RevisionDiaria.pagosDeHoy(repo, Recordatorios(activos = true, diasAntes = 1), hoy)
        assertEquals(listOf("Luz"), pagos.map { it.nombre })

        avisos.mostrar(pagos, hoy)
        withTimeout(5_000) { while (manager.activeNotifications.isEmpty()) delay(50) }
        val aviso = manager.activeNotifications.single().notification
        assertEquals("Luz vence mañana", aviso.extras.getString("android.title"))
        assertEquals("Pagar", aviso.actions.single().title)

        avisos.quitar(pagos.single())
        withTimeout(5_000) { while (manager.activeNotifications.isNotEmpty()) delay(50) }
    }

    @Test
    fun tocarPagarDosVecesPagaUnaSola() = runBlocking {
        val id = guardar("Luz", dia = 22)
        val vence = LocalDate.of(2026, 12, 22)

        val hechos = List(2) { async { repo.pagarSiPendiente(OrigenPago.OBLIGACION, id, vence, hoy) } }.awaitAll()

        assertEquals(1, hechos.count { it != null })
        assertEquals(1, db.movimientoDao().obtenerTodos().size)
    }

    @Test
    fun noPagaAntesDeQueEmpieceSuPeriodo() = runBlocking {
        val id = guardar("Alquiler", dia = 1)

        assertNull(repo.pagarSiPendiente(OrigenPago.OBLIGACION, id, LocalDate.of(2027, 1, 1), hoy))
    }

    private suspend fun guardar(nombre: String, dia: Int): Long = db.obligacionDao().insertar(
        Obligacion(
            nombre = nombre, montoCentavos = 2_000, diaVencimiento = dia,
            frecuencia = Frecuencia.MENSUAL, categoriaId = null
        )
    )
}
