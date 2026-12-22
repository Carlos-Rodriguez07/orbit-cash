package com.carlos.gastosquincena.data

import androidx.room.withTransaction
import com.carlos.gastosquincena.data.entity.AdelantoQuincena
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.GastoPorCategoria
import com.carlos.gastosquincena.data.entity.Meta
import com.carlos.gastosquincena.data.entity.MetaConSaldo
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.CalendarioPeriodos
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Periodo
import com.carlos.gastosquincena.domain.ResumenPeriodo
import com.carlos.gastosquincena.domain.TipoPeriodo
import com.carlos.gastosquincena.domain.conPago
import com.carlos.gastosquincena.domain.sinPago
import com.carlos.gastosquincena.domain.vencimientosEn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** Punto único de acceso a los datos para los ViewModels. */
class GastosRepository(
    private val db: AppDatabase,
    private val tipoPeriodo: Flow<TipoPeriodo> = flowOf(TipoPeriodo.Quincenal())
) {

    private val categoriaDao = db.categoriaDao()
    private val movimientoDao = db.movimientoDao()
    private val deudaDao = db.deudaDao()
    private val obligacionDao = db.obligacionDao()
    private val metaDao = db.metaDao()
    private val adelantoDao = db.adelantoQuincenaDao()

    // ---------- Lectura ----------

    /** Las más usadas en los últimos meses van primero. */
    fun categorias(tipo: TipoMovimiento, hoy: LocalDate = LocalDate.now()): Flow<List<Categoria>> =
        categoriaDao.observarPorUso(tipo, hoy.minusDays(DIAS_DE_USO).toEpochDay())

    suspend fun hayDatos(): Boolean = movimientoDao.hayDatos()

    suspend fun categoriaPorNombre(nombre: String): Categoria? = categoriaDao.buscarPorNombre(nombre)

    suspend fun nombreDeCategoria(id: Long): String = categoriaDao.obtener(id)?.nombre ?: "Sin descripción"

    /** Fechas reales de los periodos, con los adelantos manuales guardados. */
    fun calendario(): Flow<CalendarioPeriodos> =
        combine(adelantoDao.observarTodos(), tipoPeriodo.distinctUntilChanged()) { adelantos, tipo ->
            CalendarioPeriodos(
                adelantos.associate {
                    Periodo(it.anio, it.mes, it.numero, tipo) to LocalDate.ofEpochDay(it.inicio)
                },
                tipo
            )
        }

    /** Hace que la quincena empiece en [fecha], por ejemplo cuando el pago llega antes. */
    suspend fun adelantarPeriodo(q: Periodo, fecha: LocalDate) {
        adelantoDao.guardar(AdelantoQuincena(q.anio, q.mes, q.numero, fecha.toEpochDay()))
    }

    suspend fun quitarAdelanto(q: Periodo) {
        adelantoDao.eliminar(q.anio, q.mes, q.numero)
    }

    fun movimientos(q: Periodo, cal: CalendarioPeriodos): Flow<List<MovimientoConCategoria>> =
        movimientoDao.observarEnRango(cal.inicio(q).toEpochDay(), cal.fin(q).toEpochDay())

    fun resumen(q: Periodo, cal: CalendarioPeriodos): Flow<ResumenPeriodo> {
        val desde = cal.inicio(q).toEpochDay()
        val hasta = cal.fin(q).toEpochDay()
        return combine(
            movimientoDao.observarTotal(TipoMovimiento.INGRESO, desde, hasta),
            movimientoDao.observarTotal(TipoMovimiento.GASTO, desde, hasta)
        ) { ingresos, gastos -> ResumenPeriodo(ingresos, gastos) }
    }

    /** Gastos del rango por categoría, para el resumen del mes. */
    fun gastosPorCategoria(desde: LocalDate, hasta: LocalDate): Flow<List<GastoPorCategoria>> =
        movimientoDao.observarGastosPorCategoria(desde.toEpochDay(), hasta.toEpochDay())

    /**
     * Obligaciones y cuotas de deuda que vencen en la quincena, marcando cuáles ya se pagaron.
     * Qué pago es de qué quincena se decide por fechas de calendario; si ya se pagó, por las reales.
     */
    fun pagosDelPeriodo(q: Periodo, cal: CalendarioPeriodos): Flow<List<PagoPendiente>> {
        val inicio = cal.inicio(q)
        val fin = cal.fin(q)
        val desde = inicio.toEpochDay()
        val hasta = fin.toEpochDay()
        return combine(
            obligacionDao.observarActivas(),
            deudaDao.observarActivas(),
            movimientoDao.observarObligacionesPagadas(desde, hasta),
            movimientoDao.observarDeudasPagadas(desde, hasta),
            categoriaDao.observarPorTipo(TipoMovimiento.GASTO)
        ) { obligaciones, deudas, obligacionesPagadas, deudasPagadas, categorias ->
            val categoriaPorId = categorias.associateBy { it.id }
            val vecesObligacion = obligacionesPagadas.groupingBy { it }.eachCount()
            val vecesDeuda = deudasPagadas.groupingBy { it }.eachCount()
            val pagosObligaciones = obligaciones.flatMap { o ->
                val fechas = vencimientosEn(q, o.frecuencia, o.diaVencimiento)
                fechas.mapIndexed { i, vence ->
                    PagoPendiente(
                        origen = OrigenPago.OBLIGACION,
                        refId = o.id,
                        nombre = o.nombre,
                        montoCentavos = o.montoCentavos,
                        vence = vence,
                        pagado = i < (vecesObligacion[o.id] ?: 0),
                        inicioPeriodo = inicio,
                        finPeriodo = fin,
                        categoriaNombre = categoriaPorId[o.categoriaId]?.nombre,
                        categoriaIcono = categoriaPorId[o.categoriaId]?.icono,
                        vez = i,
                        vecesEnPeriodo = fechas.size
                    )
                }
            }
            val pagosDeudas = deudas.flatMap { d ->
                val fechas = vencimientosEn(q, Frecuencia.MENSUAL, d.diaPago)
                fechas.mapIndexed { i, vence ->
                    PagoPendiente(
                        origen = OrigenPago.DEUDA,
                        refId = d.id,
                        nombre = d.nombre,
                        montoCentavos = d.pagoMinimoCentavos.coerceAtMost(d.saldoCentavos),
                        vence = vence,
                        pagado = i < (vecesDeuda[d.id] ?: 0),
                        inicioPeriodo = inicio,
                        finPeriodo = fin,
                        categoriaNombre = AppDatabase.CATEGORIA_DEUDAS,
                        vez = i,
                        vecesEnPeriodo = fechas.size
                    )
                }
            }
            (pagosObligaciones + pagosDeudas).sortedWith(compareBy({ it.pagado }, { it.vence }))
        }
    }

    /** Pagos del periodo de [hoy] y de los dos vecinos, para avisar aunque el periodo esté por cambiar. */
    suspend fun pagosCercanos(hoy: LocalDate): List<PagoPendiente> {
        val cal = calendario().first()
        val actual = cal.de(hoy)
        return listOf(actual.anterior(), actual, actual.siguiente()).flatMap { pagosDelPeriodo(it, cal).first() }
    }

    fun deudasActivas(): Flow<List<Deuda>> = deudaDao.observarActivas()

    fun deudasInactivas(): Flow<List<Deuda>> = deudaDao.observarInactivas()

    fun obligacionesActivas(): Flow<List<Obligacion>> = obligacionDao.observarActivas()

    fun obligacionesInactivas(): Flow<List<Obligacion>> = obligacionDao.observarInactivas()

    suspend fun obtenerDeuda(id: Long): Deuda? = deudaDao.obtener(id)

    suspend fun obtenerObligacion(id: Long): Obligacion? = obligacionDao.obtener(id)

    // ---------- Escritura ----------

    private val pagoDesdeAviso = Mutex()

    /**
     * Paga lo que vence en esa fecha solo si sigue pendiente: el aviso pudo quedar viejo o tocarse
     * dos veces. Devuelve el pago hecho, o null si no había nada que pagar.
     */
    suspend fun pagarSiPendiente(
        origen: OrigenPago,
        refId: Long,
        vence: LocalDate,
        hoy: LocalDate = LocalDate.now()
    ): PagoPendiente? = pagoDesdeAviso.withLock {
        pagosCercanos(hoy)
            .find { it.origen == origen && it.refId == refId && it.vence == vence && !it.pagado && it.sePuedePagar(hoy) }
            ?.also { registrarPago(it, hoy) }
    }

    suspend fun agregarCategoria(categoria: Categoria): Long = categoriaDao.insertar(categoria)

    suspend fun agregarMovimiento(movimiento: Movimiento) {
        movimientoDao.insertar(movimiento)
    }

    suspend fun obtenerMovimiento(id: Long): Movimiento? = movimientoDao.obtener(id)

    suspend fun actualizarMovimiento(movimiento: Movimiento) {
        movimientoDao.actualizar(movimiento)
    }

    /**
     * Quitar el aporte de una meta baja su saldo. Si ya se retiró ese dinero el saldo quedaría
     * negativo, así que no se elimina y devuelve false.
     */
    suspend fun eliminarMovimiento(movimiento: Movimiento): Boolean = db.withTransaction {
        val metaId = movimiento.metaId
        if (metaId != null && movimiento.tipo == TipoMovimiento.GASTO &&
            metaDao.saldo(metaId) < movimiento.montoCentavos
        ) {
            return@withTransaction false
        }
        eliminarConEfectos(movimiento)
        true
    }

    /**
     * Deshace [eliminarMovimiento]: lo guarda igual que estaba y, si pagaba una deuda, vuelve a
     * descontarla. Devuelve false si su meta ya no existe o si ese retiro la dejaría en negativo.
     */
    suspend fun restaurarMovimiento(movimiento: Movimiento): Boolean = db.withTransaction {
        if (movimientoDao.obtener(movimiento.id) != null) return@withTransaction true
        val metaId = movimiento.metaId
        if (metaId != null) {
            val esRetiro = movimiento.tipo != TipoMovimiento.GASTO
            if (metaDao.obtener(metaId) == null ||
                esRetiro && metaDao.saldo(metaId) < movimiento.montoCentavos
            ) {
                return@withTransaction false
            }
        }
        movimientoDao.insertar(movimiento)
        movimiento.deudaId?.let { deudaDao.obtener(it) }?.let { deuda ->
            deudaDao.actualizar(deuda.conPago(movimiento.montoCentavos))
        }
        true
    }

    /**
     * Deshace el pago de una obligación o deuda en su quincena: borra el gasto y, si es una deuda,
     * le devuelve el monto al saldo. Todo en una transacción.
     */
    suspend fun quitarPago(pago: PagoPendiente) {
        val desde = pago.inicioPeriodo.toEpochDay()
        val hasta = pago.finPeriodo.toEpochDay()
        db.withTransaction {
            val gastos = when (pago.origen) {
                OrigenPago.OBLIGACION -> movimientoDao.pagosDeObligacion(pago.refId, desde, hasta)
                OrigenPago.DEUDA -> movimientoDao.pagosDeDeuda(pago.refId, desde, hasta)
            }
            // Si vence varias veces, se quita uno solo. El último se lleva también los repetidos de más.
            val pagados = gastos.size.coerceAtMost(pago.vecesEnPeriodo)
            gastos.drop((pagados - 1).coerceAtLeast(0)).forEach { eliminarConEfectos(it) }
        }
    }

    /**
     * Borra un movimiento. Si pagaba una deuda, el saldo vuelve a subir y, si la deuda había
     * quedado saldada, se reactiva. Llamar dentro de una transacción.
     */
    private suspend fun eliminarConEfectos(movimiento: Movimiento) {
        // Si el gesto de borrar llega dos veces, el saldo de la deuda no debe subir dos veces.
        if (movimientoDao.obtener(movimiento.id) == null) return
        movimiento.deudaId?.let { deudaDao.obtener(it) }?.let { deuda ->
            deudaDao.actualizar(deuda.sinPago(movimiento.montoCentavos))
        }
        movimientoDao.eliminar(movimiento)
    }

    // ---------- Metas ----------

    fun metas(): Flow<List<MetaConSaldo>> = metaDao.observarConSaldo()

    suspend fun obtenerMeta(id: Long): Meta? = metaDao.obtener(id)

    suspend fun saldoMeta(id: Long): Long = metaDao.saldo(id)

    suspend fun agregarMeta(meta: Meta) {
        metaDao.insertar(meta)
    }

    suspend fun actualizarMeta(meta: Meta) {
        metaDao.actualizar(meta)
    }

    /** Solo se elimina con saldo 0, para no perder dinero apartado. Sus movimientos se conservan. */
    suspend fun eliminarMeta(meta: Meta): Boolean = db.withTransaction {
        if (metaDao.saldo(meta.id) != 0L) return@withTransaction false
        metaDao.eliminar(meta)
        true
    }

    /** El aporte es un gasto enlazado a la meta: baja el disponible de la quincena. */
    suspend fun aportarAMeta(meta: Meta, centavos: Long, hoy: LocalDate = LocalDate.now()) {
        movimientoDao.insertar(
            Movimiento(
                tipo = TipoMovimiento.GASTO,
                montoCentavos = centavos,
                descripcion = "Aporte a ${meta.nombre}",
                fecha = hoy.toEpochDay(),
                categoriaId = null,
                metaId = meta.id
            )
        )
    }

    /**
     * Retirar al disponible lo registra como ingreso. Si se gastó, se anota como GASTO_META, que no
     * cambia el disponible porque ese dinero ya se descontó al aportarlo. Devuelve false si el saldo
     * de la meta no alcanza.
     */
    suspend fun retirarDeMeta(
        meta: Meta,
        centavos: Long,
        alDisponible: Boolean,
        descripcion: String?,
        hoy: LocalDate = LocalDate.now()
    ): Boolean = db.withTransaction {
        if (metaDao.saldo(meta.id) < centavos) return@withTransaction false
        movimientoDao.insertar(
            Movimiento(
                tipo = if (alDisponible) TipoMovimiento.INGRESO else TipoMovimiento.GASTO_META,
                montoCentavos = centavos,
                descripcion = when {
                    alDisponible -> "Retiro de ${meta.nombre}"
                    descripcion.isNullOrBlank() -> "Gasto de ${meta.nombre}"
                    else -> descripcion.trim()
                },
                fecha = hoy.toEpochDay(),
                categoriaId = null,
                metaId = meta.id
            )
        )
        true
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

    suspend fun reactivarObligacion(id: Long) {
        obligacionDao.cambiarActiva(id, true)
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
                    deudaDao.actualizar(deuda.conPago(pago.montoCentavos))
                }
            }
        }
    }

    private companion object {
        const val DIAS_DE_USO = 90L
    }
}
