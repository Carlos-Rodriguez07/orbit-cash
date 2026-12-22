package com.carlos.gastosquincena.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Debe haber una sola instancia por archivo, por eso se declara a nivel de archivo. */
val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Ajustes de la app. Los valores por defecto son los de una instalación nueva. */
data class Preferencias(
    val onboardingCompletado: Boolean = false,
    val ultimoRespaldo: Long? = null   // epochDay; null si nunca se ha hecho un respaldo
)

/** Único punto de acceso a los ajustes. Los datos de dinero viven en Room, no aquí. */
class PreferenciasRepository(private val dataStore: DataStore<Preferences>) {

    val preferencias: Flow<Preferencias> = dataStore.data
        // Si el archivo no se puede leer, la app abre con los valores por defecto en vez de cerrarse
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { guardadas ->
            Preferencias(
                onboardingCompletado = guardadas[ONBOARDING_COMPLETADO] ?: false,
                ultimoRespaldo = guardadas[ULTIMO_RESPALDO]
            )
        }

    suspend fun guardarOnboardingCompletado(completado: Boolean) {
        dataStore.edit { it[ONBOARDING_COMPLETADO] = completado }
    }

    suspend fun guardarUltimoRespaldo(epochDay: Long) {
        dataStore.edit { it[ULTIMO_RESPALDO] = epochDay }
    }

    private companion object {
        val ONBOARDING_COMPLETADO = booleanPreferencesKey("onboarding_completado")
        val ULTIMO_RESPALDO = longPreferencesKey("ultimo_respaldo")
    }
}
