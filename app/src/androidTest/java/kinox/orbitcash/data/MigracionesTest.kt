package kinox.orbitcash.data

import android.database.Cursor
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Parte de una base con datos en una versión antigua y la lleva a la actual. El helper compara el
 * resultado con el esquema exportado en `app/schemas`; aquí se comprueba que no se pierden datos.
 */
@RunWith(AndroidJUnit4::class)
class MigracionesTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun de1a4_conservaTodosLosDatos() {
        helper.createDatabase(NOMBRE, 1).use { it.insertarDatosV1() }

        migrar(4).use { db ->
            db.comprobarDatosV1()
            assertEquals(listOf(listOf(null)), db.filas("SELECT icono FROM categorias"))
            assertEquals(listOf(listOf(null)), db.filas("SELECT DISTINCT metaId FROM movimientos"))
            assertTrue(db.filas("SELECT * FROM metas").isEmpty())
            assertTrue(db.filas("SELECT * FROM adelantos_quincena").isEmpty())
        }
    }

    @Test
    fun de2a3_conservaElIconoYLosMovimientos() {
        helper.createDatabase(NOMBRE, 2).use { db ->
            db.insertarDatosV1()
            db.execSQL("UPDATE categorias SET icono = 'casa'")
        }

        migrar(3).use { db ->
            db.comprobarDatosV1()
            assertEquals(listOf(listOf("casa")), db.filas("SELECT icono FROM categorias"))
        }
    }

    @Test
    fun de3a4_conservaLasMetasYSusAportes() {
        helper.createDatabase(NOMBRE, 3).use { db ->
            db.insertarDatosV1()
            db.execSQL("INSERT INTO metas (id, nombre, objetivoCentavos, icono) VALUES (5, 'Viaje', 100000, 'avion')")
            db.execSQL(
                "INSERT INTO movimientos (id, tipo, montoCentavos, descripcion, fecha, metaId) " +
                    "VALUES (13, 'GASTO', 2500, 'Aporte', 20003, 5)"
            )
        }

        migrar(4).use { db ->
            db.comprobarDatosV1()
            assertEquals(
                listOf(listOf("Viaje", "100000", "avion", "2500")),
                db.filas(
                    "SELECT n.nombre, n.objetivoCentavos, n.icono, m.montoCentavos " +
                        "FROM movimientos m JOIN metas n ON n.id = m.metaId"
                )
            )
        }
    }

    @Test
    fun de4a5_quitaLasTarjetasPeroConservaElDineroYLosPagos() {
        helper.createDatabase(NOMBRE, 4).use { db ->
            db.insertarDatosV1()
            // 20001 es 5 de octubre de 2024 y 20015, 19 de octubre: un pago por quincena.
            db.execSQL(
                "INSERT INTO obligaciones (id, nombre, montoCentavos, diaVencimiento, frecuencia, categoriaId, activa) " +
                    "VALUES (4, 'Gimnasio', 1000, 5, 'QUINCENAL', 1, 1)"
            )
            db.execSQL(
                "INSERT INTO movimientos (id, tipo, montoCentavos, descripcion, fecha, obligacionId) VALUES " +
                    "(13, 'GASTO', 1000, 'Gimnasio', 20001, 4), (14, 'GASTO', 1000, 'Gimnasio', 20015, 4)"
            )
            db.execSQL("INSERT INTO metas (id, nombre, objetivoCentavos, icono) VALUES (5, 'Viaje', 100000, 'avion')")
            db.execSQL(
                "INSERT INTO movimientos (id, tipo, montoCentavos, descripcion, fecha, metaId) " +
                    "VALUES (15, 'GASTO', 2500, 'Aporte', 20003, 5)"
            )
            db.execSQL("INSERT INTO adelantos_quincena (anio, mes, numero, inicio) VALUES (2024, 10, 2, 20010)")
        }

        migrar(5).use { db ->
            assertTrue(db.filas("SELECT * FROM deudas").isEmpty())
            assertEquals(
                listOf(
                    listOf("10", "INGRESO", "80000", "20000", null, null, null, null),
                    listOf("11", "GASTO", "2500", "20001", null, null, null, null),
                    listOf("12", "GASTO", "3500", "20002", null, "3", null, "20002"),
                    listOf("13", "GASTO", "1000", "20001", null, "4", null, "20001"),
                    listOf("14", "GASTO", "1000", "20015", null, "5", null, "20015"),
                    listOf("15", "GASTO", "2500", "20003", null, null, "5", null)
                ),
                db.filas(
                    "SELECT id, tipo, montoCentavos, fecha, deudaId, obligacionId, metaId, venceEl FROM movimientos ORDER BY id"
                )
            )
            assertEquals(
                listOf(
                    listOf("3", "Internet", "3500", "10", "1", "0"),
                    listOf("4", "Gimnasio", "1000", "5", "1", "1"),
                    listOf("5", "Gimnasio (2.º pago)", "1000", "20", "1", "1")
                ),
                db.filas("SELECT id, nombre, montoCentavos, diaVencimiento, categoriaId, activa FROM obligaciones ORDER BY id")
            )
        }
    }

    private fun migrar(version: Int): SupportSQLiteDatabase =
        helper.runMigrationsAndValidate(NOMBRE, version, true, *AppDatabase.MIGRACIONES)

    private fun SupportSQLiteDatabase.insertarDatosV1() {
        execSQL("INSERT INTO categorias (id, nombre, tipo) VALUES (1, 'Vivienda', 'GASTO')")
        execSQL(
            "INSERT INTO deudas (id, nombre, saldoCentavos, tasaAnual, pagoMinimoCentavos, diaPago, diaCorte, activa) " +
                "VALUES (2, 'Tarjeta', 50000, 24.5, 2500, 15, 28, 1)"
        )
        execSQL(
            "INSERT INTO obligaciones (id, nombre, montoCentavos, diaVencimiento, frecuencia, categoriaId, activa) " +
                "VALUES (3, 'Internet', 3500, 10, 'MENSUAL', 1, 0)"
        )
        execSQL(
            "INSERT INTO movimientos (id, tipo, montoCentavos, descripcion, fecha, categoriaId, deudaId, obligacionId) VALUES " +
                "(10, 'INGRESO', 80000, 'Salario', 20000, NULL, NULL, NULL), " +
                "(11, 'GASTO', 2500, 'Pago tarjeta', 20001, 1, 2, NULL), " +
                "(12, 'GASTO', 3500, 'Pago internet', 20002, 1, NULL, 3)"
        )
    }

    private fun SupportSQLiteDatabase.comprobarDatosV1() {
        assertEquals(listOf(listOf("1", "Vivienda", "GASTO")), filas("SELECT id, nombre, tipo FROM categorias"))
        assertEquals(
            listOf(listOf("2", "Tarjeta", "50000", "24.5", "2500", "15", "28", "1")),
            filas(
                "SELECT id, nombre, saldoCentavos, tasaAnual, pagoMinimoCentavos, diaPago, diaCorte, activa FROM deudas"
            )
        )
        assertEquals(
            listOf(listOf("3", "Internet", "3500", "10", "MENSUAL", "1", "0")),
            filas(
                "SELECT id, nombre, montoCentavos, diaVencimiento, frecuencia, categoriaId, activa FROM obligaciones"
            )
        )
        assertEquals(
            listOf(
                listOf("10", "INGRESO", "80000", "Salario", "20000", null, null, null),
                listOf("11", "GASTO", "2500", "Pago tarjeta", "20001", "1", "2", null),
                listOf("12", "GASTO", "3500", "Pago internet", "20002", "1", null, "3")
            ),
            filas(
                "SELECT id, tipo, montoCentavos, descripcion, fecha, categoriaId, deudaId, obligacionId " +
                    "FROM movimientos WHERE id <= 12 ORDER BY id"
            )
        )
    }

    private fun SupportSQLiteDatabase.filas(sql: String): List<List<String?>> =
        query(sql).use { cursor: Cursor ->
            buildList {
                while (cursor.moveToNext()) add(List(cursor.columnCount) { cursor.getString(it) })
            }
        }

    private companion object {
        const val NOMBRE = "migraciones-prueba.db"
    }
}
