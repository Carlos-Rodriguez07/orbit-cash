package com.carlos.gastosquincena.data

import androidx.room.withTransaction
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Quincena
import com.carlos.gastosquincena.domain.ResumenQuincena
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

/** Punto único de acceso a los datos para los ViewModels. */
class GastosRepository(private val db: AppDatabase) {

    private val categoriaDao = db.categoriaDao()
    private val movimientoDao = db.movimientoDao()
    private val deudaDao = db.deudaDao()
    private val obligacionDao = db.obligacionDao()

    // ---------- Lectura ----------

    fun categorias(tipo: TipoMovimiento): Flow<List<Categoria>> =
        categoriaDao.observarPorTipo(tipo)

    fun movimientos(q: Quincena): Flow<List<MovimientoConCategoria>> =
        movimientoDao.observarEnRango(q.inicio.toEpochDay(), q.fin.toEpochDay())

    fun resumen(q: Quincena): Flow<ResumenQuincena> {
        val desde = q.inicio.toEpochDay()
        val hasta = q.fin.toEpochDay()
        return combine(
            movimientoDao.observarTotal(TipoMovimiento.INGRESO, desde, hasta),
            movimientoDao.observarTotal(TipoMovimiento.GASTO, desde, hasta)
        ) { ingresos, gastos -> ResumenQuincena(ingresos, gastos) }
    }

    /** Obligaciones y cuotas de deuda que vencen en la quincena, marcando cuáles ya se pagaron. */
    fun pagosDeQuincena(q: Quincena): Flow<List<PagoPendiente>> {
        val desde = q.inicio.toEpochDay()
        val hasta = q.fin.toEpochDay()
        return combine(
            obligacionDao.observarActivas(),
            deudaDao.observarActivas(),
            movimientoDao.observarObligacionesPagadas(desde, hasta),
            movimientoDao.observarDeudasPagadas(desde, hasta),
            categoriaDao.observarPorTipo(TipoMovimiento.GASTO)
        ) { obligaciones, deudas, obligacionesPagadas, deudasPagadas, categorias ->
            val categoriaPorId = categorias.associateBy { it.id }
            val pagosObligaciones = obligaciones.mapNotNull { o ->
                val vence = vencimientoEn(o, q) ?: return@mapNotNull null
                PagoPendiente(
                    origen = OrigenPago.OBLIGACION,
                    refId = o.id,
                    nombre = o.nombre,
                    montoCentavos = o.montoCentavos,
                    vence = vence,
                    pagado = o.id in obligacionesPagadas,
                    categoriaNombre = categoriaPorId[o.categoriaId]?.nombre,
                    categoriaIcono = categoriaPorId[o.categoriaId]?.icono
                )
            }
            val pagosDeudas = deudas.mapNotNull { d ->
                val vence = q.fechaDelMes(d.diaPago)
                if (!q.contiene(vence)) return@mapNotNull null
                PagoPendiente(
                    origen = OrigenPago.DEUDA,
                    refId = d.id,
                    nombre = d.nombre,
                    montoCentavos = d.pagoMinimoCentavos.coerceAtMost(d.saldoCentavos),
                    vence = vence,
                    pagado = d.id in deudasPagadas,
                    categoriaNombre = AppDatabase.CATEGORIA_DEUDAS
                )
            }
            (pagosObligaciones + pagosDeudas).sortedWith(compareBy({ it.pagado }, { it.vence }))
        }
    }

    fun deudasActivas(): Flow<List<Deuda>> = deudaDao.observarActivas()

    fun deudasInactivas(): Flow<List<Deuda>> = deudaDao.observarInactivas()

    fun obligacionesActivas(): Flow<List<Obligacion>> = obligacionDao.observarActivas()

    suspend fun obtenerDeuda(id: Long): Deuda? = deudaDao.obtener(id)

    suspend fun obtenerObligacion(id: Long): Obligacion? = obligacionDao.obtener(id)

    // ---------- Escritura ----------

    suspend fun agregarCategoria(categoria: Categoria): Long = categoriaDao.insertar(categoria)

    suspend fun agregarMovimiento(movimiento: Movimiento) {
        movimientoDao.insertar(movimiento)
    }

    suspend fun obtenerMovimiento(id: Long): Movimiento? = movimientoDao.obtener(id)

    suspend fun actualizarMovimiento(movimiento: Movimiento) {
        movimientoDao.actualizar(movimiento)
    }

    suspend fun eliminarMovimiento(movimiento: Movimiento) {
        movimientoDao.eliminar(movimiento)
    }

    suspend fun agregarDeuda(deuda: Deuda) {
        deudaDao.insertar(deuda)
    }

    suspend fun actualizarDeuda(deuda: Deuda) {
        deudaDao.actualizar(deuda)
    }

    /** Archivar no borra la fila: la deuda y sus pagos se conservan. */
    suspend fun archivarDeuda(id: Long) {
        deudaDao.cambiarActiva(id, false)
    }

    suspend fun reactivarDeuda(id: Long) {
        deudaDao.cambiarActiva(id, true)
    }

    /** Para deudas saldadas: una deuda activa con saldo 0 generaría pagos de $0. */
    suspend fun reactivarDeudaConSaldo(id: Long, saldoCentavos: Long) {
        deudaDao.reactivarConSaldo(id, saldoCentavos)
    }

    suspend fun archivarObligacion(id: Long) {
        obligacionDao.cambiarActiva(id, false)
    }

    suspend fun agregarObligacion(obligacion: Obligacion) {
        obligacionDao.insertar(obligacion)
    }

    suspend fun actualizarObligacion(obligacion: Obligacion) {
        obligacionDao.actualizar(obligacion)
    }

    /**
     * Registra el pago como un gasto. Si es una deuda, además descuenta el monto del saldo.
     * Todo ocurre en una transacción: o se guardan ambas cosas o ninguna.
     */
    suspend fun registrarPago(pago: PagoPendiente, hoy: LocalDate = LocalDate.now()) {
        val fecha = pago.fechaDeRegistro(hoy)
        db.withTransaction<Unit> {
            when (pago.origen) {
                OrigenPago.OBLIGACION -> {
                    val obligacion = obligacionDao.obtener(pago.refId) ?: return@withTransaction
                    movimientoDao.insertar(
                        Movimiento(
                            tipo = TipoMovimiento.GASTO,
                            montoCentavos = pago.montoCentavos,
                            descripcion = obligacion.nombre,
                            fecha = fecha.toEpochDay(),
                            categoriaId = obligacion.categoriaId,
                            obligacionId = obligacion.id
                        )
                    )
                }
                OrigenPago.DEUDA -> {
                    val deuda = deudaDao.obtener(pago.refId) ?: return@withTransaction
                    val categoriaDeudas = categoriaDao.buscarPorNombre(AppDatabase.CATEGORIA_DEUDAS)
                    movimientoDao.insertar(
                        Movimiento(
                            tipo = TipoMovimiento.GASTO,
                            montoCentavos = pago.montoCentavos,
                            descripcion = "Pago ${deuda.nombre}",
                            fecha = fecha.toEpochDay(),
                            categoriaId = categoriaDeudas?.id,
                            deudaId = deuda.id
                        )
                    )
                    val nuevoSaldo = (deuda.saldoCentavos - pago.montoCentavos).coerceAtLeast(0)
                    deudaDao.actualizar(deuda.copy(saldoCentavos = nuevoSaldo, activa = nuevoSaldo > 0))
                }
            }
        }
    }

    // ---------- Reglas de vencimiento ----------

    private fun vencimientoEn(o: Obligacion, q: Quincena): LocalDate? = when (o.frecuencia) {
        Frecuencia.MENSUAL -> q.fechaDelMes(o.diaVencimiento).takeIf { q.contiene(it) }
        Frecuencia.QUINCENAL -> {
            val dia = o.diaVencimiento.coerceIn(1, 15)
            if (q.numero == 1) q.fechaDelMes(dia) else q.fechaDelMes(dia + 15)
        }
    }
}
