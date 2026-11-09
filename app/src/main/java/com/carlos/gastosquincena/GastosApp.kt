package com.carlos.gastosquincena

import android.app.Application
import com.carlos.gastosquincena.data.AppDatabase
import com.carlos.gastosquincena.data.GastosRepository

/** Contenedor sencillo de dependencias: una sola base de datos y un solo repositorio para toda la app. */
class GastosApp : Application() {
    val repositorio: GastosRepository by lazy {
        GastosRepository(AppDatabase.obtener(this))
    }
}
