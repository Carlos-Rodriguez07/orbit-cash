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
import kinox.orbitcash.widget.WidgetDinero
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Contenedor sencillo de dependencias: una sola instancia de cada repositorio para toda la app. */
class GastosApp : Application() {
    /** Vive lo mismo que la app. */
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val avisos: AvisosDePago by lazy { AvisosDePago(this) }
    val repositorio: GastosRepository by lazy {
        GastosRepository(AppDatabase.obtener(this))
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
        alcance.launch { WidgetDinero.mantenerAlDia(this@GastosApp) }
    }

    /** Guarda los recordatorios y programa la revisión diaria con los ajustes nuevos. */
    suspend fun guardarRecordatorios(recordatorios: Recordatorios) {
        preferencias.guardarRecordatorios(recordatorios)
        RevisionDiaria.programar(this, recordatorios)
    }
}
