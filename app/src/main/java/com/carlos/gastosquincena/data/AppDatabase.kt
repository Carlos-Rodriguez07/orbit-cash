package com.carlos.gastosquincena.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.carlos.gastosquincena.data.dao.CategoriaDao
import com.carlos.gastosquincena.data.dao.DeudaDao
import com.carlos.gastosquincena.data.dao.MovimientoDao
import com.carlos.gastosquincena.data.dao.ObligacionDao
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.Obligacion

@Database(
    entities = [Categoria::class, Movimiento::class, Deuda::class, Obligacion::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoriaDao(): CategoriaDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun deudaDao(): DeudaDao
    abstract fun obligacionDao(): ObligacionDao

    companion object {
        const val CATEGORIA_DEUDAS = "Deudas"

        private val CATEGORIAS_GASTO = listOf(
            "Vivienda", "Comida", "Transporte", "Servicios",
            CATEGORIA_DEUDAS, "Educación", "Entretenimiento", "Otros gastos"
        )
        private val CATEGORIAS_INGRESO = listOf("Salario", "Otros ingresos")

        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gastos_quincena.db"
                )
                    .addCallback(precargarCategorias)
                    .build()
                    .also { instancia = it }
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
