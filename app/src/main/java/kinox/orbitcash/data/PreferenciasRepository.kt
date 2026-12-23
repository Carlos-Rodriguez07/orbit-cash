package kinox.orbitcash.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.Pista
import kinox.orbitcash.domain.Recordatorios
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Debe haber una sola instancia por archivo, por eso se declara a nivel de archivo. */
val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Ajustes de la app. Los valores por defecto son los de una instalación nueva. */
data class Preferencias(
    val ultimoRespaldo: Long? = null,   // epochDay; null si nunca se ha hecho un respaldo
    val recordatorios: Recordatorios = Recordatorios(),
    val guiasVistas: Set<Guia> = emptySet(),
    val pistasVistas: Set<Pista> = emptySet(),
    val cifrasOcultas: Boolean = false
)

/** Único punto de acceso a los ajustes. Los datos de dinero viven en Room, no aquí. */
class PreferenciasRepository(private val dataStore: DataStore<Preferences>) {

    val preferencias: Flow<Preferencias> = dataStore.data
        // Si el archivo no se puede leer, la app abre con los valores por defecto en vez de cerrarse
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { guardadas ->
            Preferencias(
                ultimoRespaldo = guardadas[ULTIMO_RESPALDO],
                cifrasOcultas = guardadas[CIFRAS_OCULTAS] ?: false,
                guiasVistas = guardadas[GUIAS_VISTAS].orEmpty()
                    .mapNotNull { nombre -> Guia.entries.find { it.name == nombre } }.toSet(),
                pistasVistas = guardadas[PISTAS_VISTAS].orEmpty()
                    .mapNotNull { nombre -> Pista.entries.find { it.name == nombre } }.toSet(),
                recordatorios = Recordatorios().let { base ->
                    Recordatorios(
                        activos = guardadas[RECORDATORIOS] ?: base.activos,
                        hora = guardadas[RECORDATORIOS_HORA]?.takeIf { it in 0..23 } ?: base.hora,
                        diasAntes = guardadas[RECORDATORIOS_DIAS]?.coerceAtLeast(0) ?: base.diasAntes
                    )
                }
            )
        }

    suspend fun guardarUltimoRespaldo(epochDay: Long) {
        dataStore.edit { it[ULTIMO_RESPALDO] = epochDay }
    }

    suspend fun guardarRecordatorios(recordatorios: Recordatorios) {
        dataStore.edit {
            it[RECORDATORIOS] = recordatorios.activos
            it[RECORDATORIOS_HORA] = recordatorios.hora
            it[RECORDATORIOS_DIAS] = recordatorios.diasAntes
        }
    }

    suspend fun marcarGuiaVista(guia: Guia) {
        dataStore.edit { it[GUIAS_VISTAS] = it[GUIAS_VISTAS].orEmpty() + guia.name }
    }

    suspend fun marcarPistaVista(pista: Pista) {
        dataStore.edit { it[PISTAS_VISTAS] = it[PISTAS_VISTAS].orEmpty() + pista.name }
    }

    /** Vuelven las guías y las pistas, menos la del primer gasto, que solo tiene sentido una vez. */
    suspend fun repetirAyudas() {
        dataStore.edit {
            it.remove(GUIAS_VISTAS)
            it[PISTAS_VISTAS] = setOf(Pista.PRIMER_GASTO.name)
        }
    }

    suspend fun alternarCifras() {
        dataStore.edit { it[CIFRAS_OCULTAS] = !(it[CIFRAS_OCULTAS] ?: false) }
    }

    private companion object {
        val RECORDATORIOS = booleanPreferencesKey("recordatorios")
        val RECORDATORIOS_HORA = intPreferencesKey("recordatorios_hora")
        val RECORDATORIOS_DIAS = intPreferencesKey("recordatorios_dias_antes")
        val PISTAS_VISTAS = stringSetPreferencesKey("pistas_vistas")
        val CIFRAS_OCULTAS = booleanPreferencesKey("cifras_ocultas")
        val GUIAS_VISTAS = stringSetPreferencesKey("guias_vistas")
        val ULTIMO_RESPALDO = longPreferencesKey("ultimo_respaldo")
    }
}
