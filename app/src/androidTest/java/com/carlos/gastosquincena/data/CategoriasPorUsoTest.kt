package com.carlos.gastosquincena.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CategoriasPorUsoTest {

    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java
    ).build()
    private val repo = GastosRepository(db)
    private val hoy = LocalDate.of(2026, 12, 21)

    @After
    fun cerrar() = db.close()

    @Test
    fun lasMasUsadasUltimamenteVanPrimeroYLasDemasPorNombre() = runBlocking {
        val ids = listOf("Comida", "Ocio", "Ropa", "Transporte").associateWith {
            repo.agregarCategoria(Categoria(nombre = it, tipo = TipoMovimiento.GASTO))
        }
        repo.agregarCategoria(Categoria(nombre = "Salario", tipo = TipoMovimiento.INGRESO))
        repeat(2) { usar(ids["Transporte"], hoy) }
        usar(ids["Ropa"], hoy)
        repeat(5) { usar(ids["Ocio"], hoy.minusDays(200)) }

        assertEquals(
            listOf("Transporte", "Ropa", "Comida", "Ocio"),
            repo.categorias(TipoMovimiento.GASTO, hoy).first().map { it.nombre }
        )
    }

    private suspend fun usar(categoriaId: Long?, fecha: LocalDate) = repo.agregarMovimiento(
        Movimiento(
            tipo = TipoMovimiento.GASTO, montoCentavos = 100, descripcion = "x",
            fecha = fecha.toEpochDay(), categoriaId = categoriaId
        )
    )
}
