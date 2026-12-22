package com.carlos.gastosquincena.data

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
import com.carlos.gastosquincena.domain.Pista
import com.carlos.gastosquincena.domain.Recordatorios
import com.carlos.gastosquincena.domain.TipoPeriodo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Debe haber una sola instancia por archivo, por eso se declara a nivel de archivo. */
val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Ajustes de la app. Los valores por defecto son los de una instalación nueva. */
data class Preferencias(
    val onboardingCompletado: Boolean = false,
    val ultimoRespaldo: Long? = null,   // epochDay; null si nunca se ha hecho un respaldo
    val tipoPeriodo: TipoPeriodo = TipoPeriodo.Quincenal(),
    val recordatorios: Recordatorios = Recordatorios(),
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
                onboardingCompletado = guardadas[ONBOARDING_COMPLETADO] ?: false,
                ultimoRespaldo = guardadas[ULTIMO_RESPALDO],
                tipoPeriodo = leerTipoPeriodo(guardadas),
                cifrasOcultas = guardadas[CIFRAS_OCULTAS] ?: false,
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

    suspend fun guardarOnboardingCompletado(completado: Boolean) {
        dataStore.edit { it[ONBOARDING_COMPLETADO] = completado }
    }

    suspend fun guardarUltimoRespaldo(epochDay: Long) {
        dataStore.edit { it[ULTIMO_RESPALDO] = epochDay }
    }

    suspend fun guardarTipoPeriodo(tipo: TipoPeriodo) {
        dataStore.edit {
            when (tipo) {
                is TipoPeriodo.Quincenal -> {
                    it[DIA_PAGO_1] = tipo.primerPago
                    it[DIA_PAGO_2] = tipo.segundoPago
                }
                is TipoPeriodo.Mensual -> {
                    it[DIA_PAGO_1] = tipo.diaPago
                    it.remove(DIA_PAGO_2)
                }
            }
        }
    }

    suspend fun guardarRecordatorios(recordatorios: Recordatorios) {
        dataStore.edit {
            it[RECORDATORIOS] = recordatorios.activos
            it[RECORDATORIOS_HORA] = recordatorios.hora
            it[RECORDATORIOS_DIAS] = recordatorios.diasAntes
        }
    }

    suspend fun marcarPistaVista(pista: Pista) {
        dataStore.edit { it[PISTAS_VISTAS] = it[PISTAS_VISTAS].orEmpty() + pista.name }
    }

    /** Para volver a ver el tutorial. La del primer gasto no vuelve: solo tiene sentido una vez. */
    suspend fun repetirPistas() {
        dataStore.edit { it[PISTAS_VISTAS] = setOf(Pista.PRIMER_GASTO.name) }
    }

    suspend fun alternarCifras() {
        dataStore.edit { it[CIFRAS_OCULTAS] = !(it[CIFRAS_OCULTAS] ?: false) }
    }

    /** Un solo día guardado es mensual; dos, quincenal. Si no son válidos se usa el de siempre. */
    private fun leerTipoPeriodo(guardadas: Preferences): TipoPeriodo {
        val dia1 = guardadas[DIA_PAGO_1]
        val dia2 = guardadas[DIA_PAGO_2]
        return when {
            dia1 != null && dia2 != null && TipoPeriodo.diasValidos(dia1, dia2) -> TipoPeriodo.Quincenal(dia1, dia2)
            dia1 != null && dia2 == null && TipoPeriodo.diaValido(dia1) -> TipoPeriodo.Mensual(dia1)
            else -> TipoPeriodo.Quincenal()
        }
    }

    private companion object {
        val RECORDATORIOS = booleanPreferencesKey("recordatorios")
        val RECORDATORIOS_HORA = intPreferencesKey("recordatorios_hora")
        val RECORDATORIOS_DIAS = intPreferencesKey("recordatorios_dias_antes")
        val PISTAS_VISTAS = stringSetPreferencesKey("pistas_vistas")
        val CIFRAS_OCULTAS = booleanPreferencesKey("cifras_ocultas")
        val DIA_PAGO_1 = intPreferencesKey("dia_pago_1")
        val DIA_PAGO_2 = intPreferencesKey("dia_pago_2")
        val ONBOARDING_COMPLETADO = booleanPreferencesKey("onboarding_completado")
        val ULTIMO_RESPALDO = longPreferencesKey("ultimo_respaldo")
    }
}
