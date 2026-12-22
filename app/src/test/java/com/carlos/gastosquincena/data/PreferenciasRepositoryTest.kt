package com.carlos.gastosquincena.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.carlos.gastosquincena.domain.Pista
import com.carlos.gastosquincena.domain.Recordatorios
import com.carlos.gastosquincena.domain.TipoPeriodo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class PreferenciasRepositoryTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    @Test
    fun `sin nada guardado devuelve los valores por defecto`() = conRepositorio { repositorio ->
        assertEquals(Preferencias(), repositorio.preferencias.first())
    }

    @Test
    fun `guardar un ajuste no cambia los demas`() = conRepositorio { repositorio ->
        repositorio.guardarUltimoRespaldo(20_000)
        repositorio.guardarOnboardingCompletado(true)

        assertEquals(Preferencias(true, 20_000), repositorio.preferencias.first())
    }

    @Test
    fun `los ajustes siguen ahi al volver a abrir la app`() {
        conRepositorio { it.guardarOnboardingCompletado(true) }

        conRepositorio { assertEquals(Preferencias(onboardingCompletado = true), it.preferencias.first()) }
    }

    @Test
    fun `el tipo de periodo se guarda y se puede cambiar`() = conRepositorio { repositorio ->
        for (tipo in listOf(TipoPeriodo.Quincenal(10, 25), TipoPeriodo.Mensual(5), TipoPeriodo.Quincenal())) {
            repositorio.guardarTipoPeriodo(tipo)
            assertEquals(tipo, repositorio.preferencias.first().tipoPeriodo)
        }
    }

    @Test
    fun `repetir las pistas no trae la del primer gasto`() = conRepositorio { repositorio ->
        Pista.entries.forEach { repositorio.marcarPistaVista(it) }
        assertEquals(Pista.entries.toSet(), repositorio.preferencias.first().pistasVistas)

        repositorio.repetirPistas()
        assertEquals(setOf(Pista.PRIMER_GASTO), repositorio.preferencias.first().pistasVistas)
    }

    @Test
    fun `ocultar las cifras se enciende y se apaga`() = conRepositorio { repositorio ->
        val estados = List(2) {
            repositorio.alternarCifras()
            repositorio.preferencias.first().cifrasOcultas
        }
        assertEquals(listOf(true, false), estados)
    }

    @Test
    fun `los recordatorios se guardan`() = conRepositorio { repositorio ->
        val propios = Recordatorios(activos = true, hora = 18, diasAntes = 3)
        repositorio.guardarRecordatorios(propios)
        assertEquals(propios, repositorio.preferencias.first().recordatorios)
    }

    @Test
    fun `si el archivo no se puede leer usa los valores por defecto`() = runBlocking {
        val ilegible = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("sin acceso") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
                throw IOException("sin acceso")
        }

        assertEquals(Preferencias(), PreferenciasRepository(ilegible).preferencias.first())
    }

    /** Abre el archivo de ajustes como lo haría un arranque de la app y lo cierra al terminar. */
    private fun conRepositorio(prueba: suspend (PreferenciasRepository) -> Unit) = runBlocking {
        val trabajo = Job()
        // OkioStorage y no el almacenamiento normal: en Windows, ese no puede reemplazar un archivo que ya existe
        val dataStore = PreferenceDataStoreFactory.create(
            storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
                File(carpeta.root, "ajustes.preferences_pb").toOkioPath()
            },
            scope = CoroutineScope(Dispatchers.IO + trabajo)
        )
        try {
            prueba(PreferenciasRepository(dataStore))
        } finally {
            trabajo.cancelAndJoin()
        }
    }
}
