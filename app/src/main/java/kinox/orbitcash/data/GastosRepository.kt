package kinox.orbitcash.data

import androidx.room.withTransaction
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.GastoPorCategoria
import kinox.orbitcash.data.entity.Meta
import kinox.orbitcash.data.entity.MetaConSaldo
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.MovimientoConCategoria
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.DeudaEnCuotas
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.Totales
import kinox.orbitcash.domain.pagosALaVista
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

/** Punto único de acceso a los datos para los ViewModels. */
class GastosRepository(private val db: AppDatabase) {

    private val categoriaDao = db.categoriaDao()
    private val movimientoDao = db.movimientoDao()
    private val deudaDao = db.deudaDao()
    private val obligacionDao = db.obligacionDao()
    private val metaDao = db.metaDao()

    // ---------- Lectura ----------

    /** Las más usadas en los últimos meses van primero. */
    fun categorias(tipo: TipoMovimiento, hoy: LocalDate = LocalDate.now()): Flow<List<Categoria>> =
        categoriaDao.observarPorUso(tipo, hoy.minusDays(DIAS_DE_USO).toEpochDay())

    suspend fun hayDatos(): Boolean = movimientoDao.hayDatos()


    suspend fun nombreDeCategoria(id: Long): String = categoriaDao.obtener(id)?.nombre ?: "Sin descripción"

    /** El dinero que se usa a diario. Lo ahorrado en metas va aparte y lo pendiente no se resta. */
    fun dineroDiario(): Flow<Long> = movimientoDao.observarDineroDiario()

    fun movimientos(): Flow<List<MovimientoConCategoria>> = movimientoDao.observarTodos()

    fun totales(desde: LocalDate, hasta: LocalDate): Flow<Totales> = combine(
        movimientoDao.observarTotal(TipoMovimiento.INGRESO, desde.toEpochDay(), hasta.toEpochDay()),
        movimientoDao.observarTotal(TipoMovimiento.GASTO, desde.toEpochDay(), hasta.toEpochDay())
    ) { ingresos, gastos -> Totales(ingresos, gastos) }

    /** Gastos del rango por categoría, para el resumen del mes. */
    fun gastosPorCategoria(desde: LocalDate, hasta: LocalDate): Flow<List<GastoPorCategoria>> =
        movimientoDao.observarGastosPorCategoria(desde.toEpochDay(), hasta.toEpochDay())

    /** Los pagos fijos y las cuotas que toca pagar pronto, más los que ya se pagaron este mes. */
    fun pagos(hoy: () -> LocalDate = LocalDate::now): Flow<List<PagoPendiente>> = combine(
        obligacionDao.observarActivas(),
        deudaDao.observarActivas(),
        movimientoDao.observarPagos(),
        categoriaDao.observarPorTipo(TipoMovimiento.GASTO)
    ) { obligaciones, deudas, hechos, categorias ->
        val categoriaDe = obligaciones.associate { o -> o.id to categorias.find { it.id == o.categoriaId } }
        pagosALaVista(obligaciones, deudas, hechos, hoy()).map { pago ->
            if (pago.origen == OrigenPago.DEUDA) {
                pago.copy(categoriaNombre = AppDatabase.CATEGORIA_DEUDAS)
            } else {
                pago.copy(categoriaNombre = categoriaDe[pago.refId]?.nombre, categoriaIcono = categoriaDe[pago.refId]?.icono)
            }
        }
    }

    /** Todos los pagos hechos de obligaciones y deudas, del más antiguo al más reciente. */
    fun pagosHechos(): Flow<List<Movimiento>> = movimientoDao.observarPagos()

    fun deudasActivas(): Flow<List<Deuda>> = deudaDao.observarActivas()

    fun deudasInactivas(): Flow<List<Deuda>> = deudaDao.observarInactivas()

    fun obligacionesActivas(): Flow<List<Obligacion>> = obligacionDao.observarActivas()

    fun obligacionesInactivas(): Flow<List<Obligacion>> = obligacionDao.observarInactivas()

    suspend fun obtenerDeuda(id: Long): DeudaEnCuotas? =
        deudaDao.obtener(id)?.let { DeudaEnCuotas(it, movimientoDao.pagosDeDeuda(id)) }

    suspend fun obtenerObligacion(id: Long): Obligacion? = obligacionDao.obtener(id)

    // ---------- Escritura ----------

    /** El pago que vence en esa fecha, solo si sigue pendiente: el aviso pudo quedar viejo. */
    suspend fun pagoPendiente(origen: OrigenPago, refId: Long, vence: LocalDate, hoy: LocalDate): PagoPendiente? =
        pagos { hoy }.first().find { it.origen == origen && it.refId == refId && it.vence == vence && !it.pagado }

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
        if (metaId != null && movimiento.sumaALaMeta &&
            metaDao.saldo(metaId) < movimiento.montoCentavos
        ) {
            return@withTransaction false
        }
        movimientoDao.eliminar(movimiento)
        true
    }

    /**
     * Deshace [eliminarMovimiento]: lo guarda igual que estaba. Devuelve false si su meta ya no
     * existe o si ese retiro la dejaría en negativo.
     */
    suspend fun restaurarMovimiento(movimiento: Movimiento): Boolean = db.withTransaction {
        if (movimientoDao.obtener(movimiento.id) != null) return@withTransaction true
        val metaId = movimiento.metaId
        if (metaId != null) {
            if (metaDao.obtener(metaId) == null ||
                !movimiento.sumaALaMeta && metaDao.saldo(metaId) < movimiento.montoCentavos
            ) {
                return@withTransaction false
            }
        }
        movimientoDao.insertar(movimiento)
        true
    }

    /** Deshace un pago: borra su gasto, el dinero vuelve y queda pendiente otra vez. */
    suspend fun quitarPago(pago: PagoPendiente) {
        pago.movimientoId?.let { movimientoDao.obtener(it) }?.let { movimientoDao.eliminar(it) }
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

    /**
     * El aporte es un gasto enlazado a la meta: sale del dinero diario. Con [yaAhorrado] es dinero
     * que se tenía guardado aparte, y solo sube el saldo de la meta.
     */
    suspend fun aportarAMeta(meta: Meta, centavos: Long, yaAhorrado: Boolean = false, hoy: LocalDate = LocalDate.now()) {
        movimientoDao.insertar(
            Movimiento(
                tipo = if (yaAhorrado) TipoMovimiento.YA_AHORRADO else TipoMovimiento.GASTO,
                montoCentavos = centavos,
                descripcion = if (yaAhorrado) "Ya ahorrado para ${meta.nombre}" else "Aporte a ${meta.nombre}",
                fecha = hoy.toEpochDay(),
                categoriaId = null,
                metaId = meta.id
            )
        )
    }

    /**
     * Retirar al dinero diario lo registra como ingreso. Si se gastó, se anota como GASTO_META, que no
     * cambia el diario porque ese dinero ya se descontó al aportarlo. Devuelve false si el saldo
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

    suspend fun archivarObligacion(id: Long) {
        obligacionDao.archivar(id)
    }

    suspend fun reactivarObligacion(id: Long, hoy: LocalDate = LocalDate.now()) {
        obligacionDao.reactivar(id, hoy.toEpochDay())
    }

    suspend fun agregarObligacion(obligacion: Obligacion) {
        obligacionDao.insertar(obligacion)
    }

    suspend fun actualizarObligacion(obligacion: Obligacion) {
        obligacionDao.actualizar(obligacion)
    }

    /**
     * Registra el pago como un gasto de [hoy], y es entonces cuando baja el dinero diario. Devuelve
     * false si ya estaba pagado: así dos toques seguidos no lo pagan dos veces.
     */
    suspend fun registrarPago(pago: PagoPendiente, hoy: LocalDate = LocalDate.now()): Boolean = db.withTransaction {
        val gasto = when (pago.origen) {
            OrigenPago.OBLIGACION -> {
                val obligacion = obligacionDao.obtener(pago.refId) ?: return@withTransaction false
                val mes = YearMonth.from(pago.vence)
                val yaPagado = movimientoDao.pagosDeObligacion(pago.refId)
                    .any { YearMonth.from(LocalDate.ofEpochDay(it.venceEl ?: it.fecha)) == mes }
                if (yaPagado) return@withTransaction false
                Movimiento(
                    tipo = TipoMovimiento.GASTO,
                    montoCentavos = pago.montoCentavos,
                    descripcion = obligacion.nombre,
                    fecha = hoy.toEpochDay(),
                    categoriaId = obligacion.categoriaId,
                    obligacionId = obligacion.id,
                    venceEl = pago.vence.toEpochDay()
                )
            }
            OrigenPago.DEUDA -> {
                val deuda = deudaDao.obtener(pago.refId) ?: return@withTransaction false
                val pagadas = deuda.pagadasAntes + movimientoDao.pagosDeDeuda(pago.refId).size
                if (pagadas >= pago.cuota) return@withTransaction false
                Movimiento(
                    tipo = TipoMovimiento.GASTO,
                    montoCentavos = pago.montoCentavos,
                    descripcion = "Cuota de ${deuda.nombre}",
                    fecha = hoy.toEpochDay(),
                    categoriaId = categoriaDao.buscarPorNombre(AppDatabase.CATEGORIA_DEUDAS)?.id,
                    deudaId = deuda.id
                )
            }
        }
        movimientoDao.insertar(gasto)
        true
    }

    private companion object {
        const val DIAS_DE_USO = 90L
    }
}
