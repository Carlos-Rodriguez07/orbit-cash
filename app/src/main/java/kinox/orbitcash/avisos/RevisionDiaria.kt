package kinox.orbitcash.avisos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.Recordatorios
import kinox.orbitcash.domain.esperaHasta
import kinox.orbitcash.domain.pagosPorAvisar
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Revisa una vez al día, aunque la app esté cerrada, qué pagos hay que avisar. */
class RevisionDiaria(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {

    override suspend fun doWork(): Result {
        val app = applicationContext as GastosApp
        val recordatorios = app.preferencias.preferencias.first().recordatorios
        if (recordatorios.activos) {
            app.avisos.mostrar(pagosDeHoy(app.repositorio, recordatorios, LocalDate.now()))
        }
        return Result.success()
    }

    companion object {
        private const val NOMBRE = "revision_de_pagos"

        suspend fun pagosDeHoy(repo: GastosRepository, recordatorios: Recordatorios, hoy: LocalDate): List<PagoPendiente> =
            pagosPorAvisar(repo.pagos { hoy }.first(), hoy, recordatorios.diasAntes)

        /** Llamar al cambiar los ajustes: aplica la hora nueva o deja de revisar. */
        fun programar(context: Context, recordatorios: Recordatorios) {
            val trabajos = WorkManager.getInstance(context)
            if (!recordatorios.activos) {
                trabajos.cancelUniqueWork(NOMBRE)
                return
            }
            val espera = esperaHasta(recordatorios.hora, LocalDateTime.now())
            trabajos.enqueueUniquePeriodicWork(
                NOMBRE,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                PeriodicWorkRequestBuilder<RevisionDiaria>(1, TimeUnit.DAYS)
                    .setInitialDelay(espera.toMillis(), TimeUnit.MILLISECONDS)
                    .build()
            )
        }
    }
}
