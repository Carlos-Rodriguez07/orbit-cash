package kinox.orbitcash.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import kinox.orbitcash.data.dao.CategoriaDao
import kinox.orbitcash.data.dao.DeudaDao
import kinox.orbitcash.data.dao.MetaDao
import kinox.orbitcash.data.dao.MovimientoDao
import kinox.orbitcash.data.dao.ObligacionDao
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.Meta
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.Obligacion

@Database(
    entities = [
        Categoria::class, Movimiento::class, Deuda::class, Obligacion::class, Meta::class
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

    companion object {
        const val VERSION = 5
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

        /**
         * v5: sin quincenas. Las deudas pasan a ser por cuotas, así que las de antes (con saldo e
         * interés) se quitan, pero sus pagos quedan como gastos. Un pago fijo quincenal se convierte
         * en dos mensuales. SQL tomado de schemas/5.json.
         */
        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE `adelantos_quincena`")

                db.execSQL("UPDATE `movimientos` SET `deudaId` = NULL")
                db.execSQL("DROP TABLE `deudas`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `deudas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nombre` TEXT NOT NULL, `cuotaCentavos` INTEGER NOT NULL, `meses` INTEGER NOT NULL, " +
                        "`pagadasAntes` INTEGER NOT NULL, `diaPago` INTEGER NOT NULL, `inicio` INTEGER NOT NULL, " +
                        "`activa` INTEGER NOT NULL)"
                )

                db.execSQL("ALTER TABLE `movimientos` ADD COLUMN `venceEl` INTEGER")
                db.execSQL("UPDATE `movimientos` SET `venceEl` = `fecha` WHERE `obligacionId` IS NOT NULL")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `obligaciones_nueva` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nombre` TEXT NOT NULL, `montoCentavos` INTEGER NOT NULL, `diaVencimiento` INTEGER NOT NULL, " +
                        "`categoriaId` INTEGER, `activa` INTEGER NOT NULL, `desde` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`categoriaId`) REFERENCES `categorias`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
                )
                // Lo de quincenas pasadas ya no se veía: que no aparezca de golpe como vencido.
                val hoy = LocalDate.now()
                val desde = hoy.withDayOfMonth(if (hoy.dayOfMonth > 15) 16 else 1).toEpochDay()
                val columnas = "`nombre`, `montoCentavos`, `categoriaId`, `activa`, `desde`, `diaVencimiento`"
                db.execSQL(
                    "INSERT INTO `obligaciones_nueva` (`id`, $columnas) " +
                        "SELECT `id`, `nombre`, `montoCentavos`, `categoriaId`, `activa`, $desde, `diaVencimiento` " +
                        "FROM `obligaciones`"
                )
                val quincenales = db.query("SELECT `id` FROM `obligaciones` WHERE `frecuencia` = 'QUINCENAL'")
                    .use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) } }
                quincenales.forEach { id ->
                    db.execSQL(
                        "INSERT INTO `obligaciones_nueva` ($columnas) " +
                            "SELECT `nombre` || ' (2.º pago)', `montoCentavos`, `categoriaId`, `activa`, $desde, " +
                            "`diaVencimiento` + 15 FROM `obligaciones` WHERE `id` = $id"
                    )
                    db.execSQL(
                        "UPDATE `movimientos` SET `obligacionId` = last_insert_rowid() WHERE `obligacionId` = $id " +
                            "AND CAST(strftime('%d', `fecha` * 86400, 'unixepoch') AS INTEGER) > 15"
                    )
                }
                db.execSQL("DROP TABLE `obligaciones`")
                db.execSQL("ALTER TABLE `obligaciones_nueva` RENAME TO `obligaciones`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_obligaciones_categoriaId` ON `obligaciones` (`categoriaId`)"
                )
            }
        }

        internal val MIGRACIONES = arrayOf(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)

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
