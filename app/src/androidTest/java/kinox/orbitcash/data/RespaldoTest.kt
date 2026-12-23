package kinox.orbitcash.data

import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.TipoMovimiento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class RespaldoTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val copia = File(context.cacheDir, "copia-prueba.db")
    private lateinit var db: AppDatabase

    @Before
    fun abrir() {
        context.deleteDatabase(NOMBRE)
        db = Room.databaseBuilder(context, AppDatabase::class.java, NOMBRE)
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()
    }

    @After
    fun cerrar() {
        db.close()
        context.deleteDatabase(NOMBRE)
        copia.delete()
        File(context.filesDir, "antes-de-importar.db").delete()
    }

    @Test
    fun laCopiaIncluyeLoRecienGuardado() = runBlocking {
        repeat(3) { guardar() }
        assertTrue("La prueba necesita datos sin pasar al .db", File(rutaBase() + "-wal").length() > 0)

        RespaldoRepository(context, db).exportar(Uri.fromFile(copia))

        assertEquals(3L, movimientosEnLaCopia())
    }

    @Test
    fun laCopiaQuedaSanaAunqueSeEsteEscribiendo() = runBlocking {
        val escritura = launch(Dispatchers.IO) { repeat(200) { guardar() } }
        RespaldoRepository(context, db).exportar(Uri.fromFile(copia))
        escritura.join()

        assertTrue(movimientosEnLaCopia() in 0L..200L)
        assertEquals(200L, contar(db.openHelper.writableDatabase.path!!))
    }

    @Test
    fun unaCopiaRecienHechaEsValida() = runBlocking {
        guardar()
        val repo = RespaldoRepository(context, db)
        repo.exportar(Uri.fromFile(copia))

        assertEquals(RevisionRespaldo.VALIDO, repo.revisar(copia))
        assertEquals(1L, movimientosEnLaCopia())
    }

    @Test
    fun unaBaseDeOtraAppNoEsValida() = runBlocking {
        SQLiteDatabase.openOrCreateDatabase(copia, null).use {
            it.execSQL("CREATE TABLE notas (id INTEGER PRIMARY KEY, texto TEXT)")
            it.version = AppDatabase.VERSION
        }

        assertEquals(RevisionRespaldo.INVALIDO, RespaldoRepository(context, db).revisar(copia))
    }

    @Test
    fun unaCopiaCortadaNoEsValida() = runBlocking {
        repeat(300) { guardar() }
        val repo = RespaldoRepository(context, db)
        repo.exportar(Uri.fromFile(copia))
        copia.writeBytes(copia.readBytes().let { it.copyOf(it.size / 2) })
        val tamano = copia.length()

        assertEquals(RevisionRespaldo.INVALIDO, repo.revisar(copia))
        assertEquals("No debe borrarse ni reemplazarse", tamano, copia.length())
    }

    @Test
    fun importarReemplazaLosDatosYGuardaLosAnteriores() = runBlocking {
        val repo = RespaldoRepository(context, db)
        guardar()
        repo.exportar(Uri.fromFile(copia))
        repeat(2) { guardar() }

        assertEquals(RevisionRespaldo.VALIDO, repo.prepararImportacion(Uri.fromFile(copia)))
        repo.confirmarImportacion()
        assertEquals("Hasta reiniciar no cambia nada", 3L, contar(rutaBase()))
        reiniciar()
        assertEquals(1L, contar(rutaBase()))

        val nuevo = RespaldoRepository(context, db)
        assertTrue(nuevo.hayCopiaPrevia())
        assertEquals(RevisionRespaldo.VALIDO, nuevo.prepararCopiaPrevia())
        nuevo.confirmarImportacion()
        reiniciar()
        assertEquals(3L, contar(rutaBase()))
    }

    @Test
    fun unArchivoInvalidoNoDejaNadaPendiente() = runBlocking {
        guardar()
        copia.writeText("esto no es una base de datos")
        val repo = RespaldoRepository(context, db)

        assertEquals(RevisionRespaldo.INVALIDO, repo.prepararImportacion(Uri.fromFile(copia)))
        reiniciar()

        assertEquals(1L, contar(rutaBase()))
    }

    /** Cierra la base y la vuelve a abrir como al arrancar, con restos de la base anterior. */
    private fun reiniciar() {
        db.close()
        val base = context.getDatabasePath(NOMBRE)
        if (importacionPendiente(base).exists()) File(base.path + "-wal").writeText("restos")
        aplicarImportacionPendiente(base)
        db = Room.databaseBuilder(context, AppDatabase::class.java, NOMBRE)
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()
    }

    private suspend fun guardar() = db.movimientoDao().insertar(
        Movimiento(
            tipo = TipoMovimiento.GASTO, montoCentavos = 300, descripcion = "Café",
            fecha = 20_000, categoriaId = null
        )
    )

    private fun rutaBase() = context.getDatabasePath(NOMBRE).path

    private fun movimientosEnLaCopia(): Long = contar(copia.path)

    private fun contar(ruta: String): Long =
        SQLiteDatabase.openDatabase(ruta, null, SQLiteDatabase.OPEN_READWRITE).use { abierta ->
            assertTrue(abierta.isDatabaseIntegrityOk)
            assertEquals(AppDatabase.VERSION, abierta.version)
            abierta.compileStatement("SELECT COUNT(*) FROM movimientos").use { it.simpleQueryForLong() }
        }

    private companion object {
        const val NOMBRE = "respaldo-prueba.db"
    }
}
