package com.carlos.gastosquincena

import android.app.Application
import com.carlos.gastosquincena.avisos.AvisosDePago
import com.carlos.gastosquincena.avisos.RevisionDiaria
import com.carlos.gastosquincena.data.AppDatabase
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.PreferenciasRepository
import com.carlos.gastosquincena.data.RespaldoRepository
import com.carlos.gastosquincena.data.dataStorePreferencias
import com.carlos.gastosquincena.domain.Recordatorios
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
