package com.carlos.gastosquincena.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {
    @Query("SELECT * FROM categorias WHERE tipo = :tipo ORDER BY nombre")
    fun observarPorTipo(tipo: TipoMovimiento): Flow<List<Categoria>>

    @Query("SELECT * FROM categorias WHERE nombre = :nombre LIMIT 1")
    suspend fun buscarPorNombre(nombre: String): Categoria?

    @Insert
    suspend fun insertar(categoria: Categoria): Long
}

@Dao
interface MovimientoDao {
    @Insert
    suspend fun insertar(movimiento: Movimiento): Long

    @Update
    suspend fun actualizar(movimiento: Movimiento)

    @Delete
    suspend fun eliminar(movimiento: Movimiento)

    @Query("SELECT * FROM movimientos WHERE id = :id")
    suspend fun obtener(id: Long): Movimiento?

    @Query(
        """
        SELECT m.*, c.nombre AS categoriaNombre, c.icono AS categoriaIcono
        FROM movimientos m
        LEFT JOIN categorias c ON c.id = m.categoriaId
        WHERE m.fecha BETWEEN :desde AND :hasta
        ORDER BY m.fecha DESC, m.id DESC
        """
    )
    fun observarEnRango(desde: Long, hasta: Long): Flow<List<MovimientoConCategoria>>

    @Query(
        """
        SELECT COALESCE(SUM(montoCentavos), 0) FROM movimientos
        WHERE tipo = :tipo AND fecha BETWEEN :desde AND :hasta
        """
    )
    fun observarTotal(tipo: TipoMovimiento, desde: Long, hasta: Long): Flow<Long>

    /** Ids de deudas que ya tienen un pago registrado en el rango. */
    @Query(
        """
        SELECT DISTINCT deudaId FROM movimientos
        WHERE deudaId IS NOT NULL AND fecha BETWEEN :desde AND :hasta
        """
    )
    fun observarDeudasPagadas(desde: Long, hasta: Long): Flow<List<Long>>

    /** Ids de obligaciones que ya tienen un pago registrado en el rango. */
    @Query(
        """
        SELECT DISTINCT obligacionId FROM movimientos
        WHERE obligacionId IS NOT NULL AND fecha BETWEEN :desde AND :hasta
        """
    )
    fun observarObligacionesPagadas(desde: Long, hasta: Long): Flow<List<Long>>
}

@Dao
interface DeudaDao {
    @Insert
    suspend fun insertar(deuda: Deuda): Long

    @Update
    suspend fun actualizar(deuda: Deuda)

    @Delete
    suspend fun eliminar(deuda: Deuda)

    @Query("SELECT * FROM deudas WHERE activa = 1 ORDER BY diaPago")
    fun observarActivas(): Flow<List<Deuda>>

    @Query("SELECT * FROM deudas WHERE activa = 0 ORDER BY nombre")
    fun observarInactivas(): Flow<List<Deuda>>

    @Query("UPDATE deudas SET activa = :activa WHERE id = :id")
    suspend fun cambiarActiva(id: Long, activa: Boolean)

    @Query("UPDATE deudas SET activa = 1, saldoCentavos = :saldoCentavos WHERE id = :id")
    suspend fun reactivarConSaldo(id: Long, saldoCentavos: Long)

    @Query("SELECT * FROM deudas WHERE id = :id")
    suspend fun obtener(id: Long): Deuda?
}

@Dao
interface ObligacionDao {
    @Insert
    suspend fun insertar(obligacion: Obligacion): Long

    @Update
    suspend fun actualizar(obligacion: Obligacion)

    @Delete
    suspend fun eliminar(obligacion: Obligacion)

    @Query("SELECT * FROM obligaciones WHERE activa = 1 ORDER BY diaVencimiento")
    fun observarActivas(): Flow<List<Obligacion>>

    @Query("UPDATE obligaciones SET activa = :activa WHERE id = :id")
    suspend fun cambiarActiva(id: Long, activa: Boolean)

    @Query("SELECT * FROM obligaciones WHERE id = :id")
    suspend fun obtener(id: Long): Obligacion?
}
