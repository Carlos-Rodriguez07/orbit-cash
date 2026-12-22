package kinox.orbitcash

import android.app.Application
import kinox.orbitcash.avisos.AvisosDePago
import kinox.orbitcash.avisos.RevisionDiaria
import kinox.orbitcash.data.AppDatabase
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.PreferenciasRepository
import kinox.orbitcash.data.RespaldoRepository
import kinox.orbitcash.data.dataStorePreferencias
import kinox.orbitcash.domain.Recordatorios
import kotlinx.coroutines.flow.map

/** Contenedor sencillo de dependencias: una sola instancia de cada repositorio para toda la app. */
class GastosApp : Application() {
    val avisos: AvisosDePago by lazy { AvisosDePago(this) }
    val repositorio: GastosRepository by lazy {
        GastosRepository(AppDatabase.obtener(this), preferencias.preferencias.map { it.tipoPeriodo })
    }
    val respaldo: RespaldoRepository by lazy {
        RespaldoRepository(this, AppDatabase.obtener(this))
    }
    val preferencias: PreferenciasRepository by lazy {
        PreferenciasRepository(dataStorePreferencias)
    }

    override fun onCreate() {
        super.onCreate()
        avisos.crearCanal()
        AtajoRegistrar.publicar(this)
    }

    /** Guarda los recordatorios y programa la revisión diaria con los ajustes nuevos. */
    suspend fun guardarRecordatorios(recordatorios: Recordatorios) {
        preferencias.guardarRecordatorios(recordatorios)
        RevisionDiaria.programar(this, recordatorios)
    }
}
