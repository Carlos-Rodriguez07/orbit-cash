package com.carlos.gastosquincena.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.carlos.gastosquincena.data.dao.AdelantoQuincenaDao
import com.carlos.gastosquincena.data.dao.CategoriaDao
import com.carlos.gastosquincena.data.dao.DeudaDao
import com.carlos.gastosquincena.data.dao.MetaDao
import com.carlos.gastosquincena.data.dao.MovimientoDao
import com.carlos.gastosquincena.data.dao.ObligacionDao
import com.carlos.gastosquincena.data.entity.AdelantoQuincena
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.Meta
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.Obligacion

@Database(
    entities = [
        Categoria::class, Movimiento::class, Deuda::class, Obligacion::class, Meta::class,
        AdelantoQuincena::class
    ],
    version = AppDatabase.VERSION,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoriaDao(): CategoriaDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun deudaDao(): DeudaDao
    abstract fun obligacionDao(): ObligacionDao
    abstract fun metaDao(): MetaDao
    abstract fun adelantoQuincenaDao(): AdelantoQuincenaDao

    companion object {
        const val VERSION = 4
        private const val NOMBRE_ARCHIVO = "gastos_quincena.db"
        const val CATEGORIA_DEUDAS = "Deudas"

        private val CATEGORIAS_GASTO = listOf(
            "Vivienda", "Comida", "Transporte", "Servicios",
            CATEGORIA_DEUDAS, "Educación", "Entretenimiento", "Otros gastos"
        )
        private val CATEGORIAS_INGRESO = listOf("Salario", "Otros ingresos")

        /** v2: las categorías guardan el ícono elegido. Las existentes quedan con null. */
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categorias ADD COLUMN icono TEXT")
            }
        }

        /**
         * v3: metas de ahorro y el enlace de cada movimiento con su meta. SQL tomado de schemas/3.json.
         * SQLite no deja agregar una clave foránea a una tabla existente, así que `movimientos` se
         * recrea copiando todas sus filas.
         */
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `metas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nombre` TEXT NOT NULL, `objetivoCentavos` INTEGER, `icono` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `movimientos_nueva` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`tipo` TEXT NOT NULL, `montoCentavos` INTEGER NOT NULL, `descripcion` TEXT NOT NULL, " +
                        "`fecha` INTEGER NOT NULL, `categoriaId` INTEGER, `deudaId` INTEGER, `obligacionId` INTEGER, " +
                        "`metaId` INTEGER, " +
                        "FOREIGN KEY(`categoriaId`) REFERENCES `categorias`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`deudaId`) REFERENCES `deudas`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`obligacionId`) REFERENCES `obligaciones`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`metaId`) REFERENCES `metas`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
                )
                db.execSQL(
                    "INSERT INTO `movimientos_nueva` (`id`, `tipo`, `montoCentavos`, `descripcion`, `fecha`, " +
                        "`categoriaId`, `deudaId`, `obligacionId`) " +
                        "SELECT `id`, `tipo`, `montoCentavos`, `descripcion`, `fecha`, `categoriaId`, `deudaId`, " +
                        "`obligacionId` FROM `movimientos`"
                )
                db.execSQL("DROP TABLE `movimientos`")
                db.execSQL("ALTER TABLE `movimientos_nueva` RENAME TO `movimientos`")
                listOf("categoriaId", "deudaId", "obligacionId", "fecha", "metaId").forEach { columna ->
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_movimientos_$columna` ON `movimientos` (`$columna`)"
                    )
                }
            }
        }

        /** v4: inicios de quincena adelantados a mano. SQL tomado de schemas/4.json. */
        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `adelantos_quincena` (`anio` INTEGER NOT NULL, " +
                        "`mes` INTEGER NOT NULL, `numero` INTEGER NOT NULL, `inicio` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`anio`, `mes`, `numero`))"
                )
            }
        }

        internal val MIGRACIONES = arrayOf(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4)

        /**
         * Abre [ruta] aparte de la base de la app. Room la migra a la versión actual y comprueba que
         * sus tablas sean las esperadas. Sin WAL, para que todo quede en un solo archivo.
         */
        internal fun abrirCopia(context: Context, ruta: String): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, ruta)
                .addMigrations(*MIGRACIONES)
                .setJournalMode(JournalMode.TRUNCATE)
                .build()

        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: abrir(context).also { instancia = it }
            }

        private fun abrir(context: Context): AppDatabase {
            aplicarImportacionPendiente(context.getDatabasePath(NOMBRE_ARCHIVO))
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                NOMBRE_ARCHIVO
            )
                .addMigrations(*MIGRACIONES)
                .addCallback(precargarCategorias)
                .build()
        }

        /** Inserta las categorías iniciales solo la primera vez que se crea la base de datos. */
        private val precargarCategorias = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CATEGORIAS_GASTO.forEach { nombre ->
                    db.execSQL(
                        "INSERT INTO categorias (nombre, tipo) VALUES (?, 'GASTO')",
                        arrayOf(nombre)
                    )
                }
                CATEGORIAS_INGRESO.forEach { nombre ->
                    db.execSQL(
                        "INSERT INTO categorias (nombre, tipo) VALUES (?, 'INGRESO')",
                        arrayOf(nombre)
                    )
                }
            }
        }
    }
}
