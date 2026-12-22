package com.carlos.gastosquincena.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.room.withTransaction
import com.carlos.gastosquincena.domain.ActividadCsv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Copias de seguridad de la base de datos completa. */
class RespaldoRepository(private val context: Context, private val db: AppDatabase) {

    private val base: File get() = File(checkNotNull(db.openHelper.writableDatabase.path))
    private val enRevision: File get() = File(base.path + "-revision")

    /** Los datos que había antes de la última importación, por si el usuario se arrepiente. */
    private val copiaPrevia = File(context.filesDir, "antes-de-importar.db")

    suspend fun hayCopiaPrevia(): Boolean = withContext(Dispatchers.IO) { copiaPrevia.exists() }

    /**
     * Guarda una copia en el archivo que eligió el usuario. No se cancela al salir de la pantalla,
     * para no dejar el archivo a medias.
     */
    suspend fun exportar(destino: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val temporal = File.createTempFile("respaldo", ".db", context.cacheDir)
        try {
            copiarBase(temporal)
            escribirEn(destino).use { temporal.inputStream().use { entrada -> entrada.copyTo(it) } }
        } finally {
            temporal.delete()
        }
    }

    /** Toda la actividad en una tabla, para verla en una hoja de cálculo. No sirve para restaurar. */
    suspend fun exportarCsv(destino: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val csv = ActividadCsv.generar(db.movimientoDao().obtenerTodos())
        escribirEn(destino).use { it.write(csv.toByteArray()) }
    }

    /** "wt" borra lo que hubiera antes, por si el usuario eligió reemplazar un archivo más largo. */
    private fun escribirEn(destino: Uri): OutputStream =
        context.contentResolver.openOutputStream(destino, "wt")
            ?: throw IOException("No se pudo abrir el archivo elegido")

    /** Trae y revisa la copia elegida, sin tocar los datos actuales. */
    suspend fun prepararImportacion(origen: Uri): RevisionRespaldo = preparar {
        context.contentResolver.openInputStream(origen) ?: throw IOException("No se pudo leer el archivo")
    }

    suspend fun prepararCopiaPrevia(): RevisionRespaldo = preparar { copiaPrevia.inputStream() }

    private suspend fun preparar(abrir: () -> InputStream): RevisionRespaldo = withContext(Dispatchers.IO) {
        descartarImportacion()
        var resultado = RevisionRespaldo.INVALIDO
        try {
            abrir().use { entrada -> enRevision.outputStream().use { entrada.copyTo(it) } }
            resultado = revisar(enRevision)
        } finally {
            if (resultado != RevisionRespaldo.VALIDO) descartarImportacion()
        }
        resultado
    }

    suspend fun descartarImportacion() {
        withContext(Dispatchers.IO + NonCancellable) { SQLiteDatabase.deleteDatabase(enRevision) }
    }

    /**
     * Guarda los datos actuales y deja la copia lista para reemplazarlos al reiniciar la app
     * (ver [aplicarImportacionPendiente]). Después de esto hay que reiniciarla.
     */
    suspend fun confirmarImportacion() = withContext(Dispatchers.IO + NonCancellable) {
        val temporal = File(copiaPrevia.path + ".tmp")
        copiarBase(temporal)
        if (!temporal.renameTo(copiaPrevia) || !enRevision.renameTo(importacionPendiente(base))) {
            throw IOException("No se pudo preparar la importación")
        }
    }

    /**
     * Comprueba que [archivo] sea una copia que esta app puede usar. Si es de una versión anterior,
     * queda actualizado; por eso debe ser un archivo temporal y no el original del usuario.
     */
    internal suspend fun revisar(archivo: File): RevisionRespaldo = withContext(Dispatchers.IO) {
        val encabezado = archivo.inputStream().use { entrada ->
            val bytes = ByteArray(BYTES_ENCABEZADO)
            var leidos = 0
            while (leidos < bytes.size) {
                val n = entrada.read(bytes, leidos, bytes.size - leidos)
                if (n < 0) break
                leidos += n
            }
            bytes.copyOf(leidos)
        }
        val resultado = revisarEncabezado(encabezado, AppDatabase.VERSION)
        if (resultado != RevisionRespaldo.VALIDO) return@withContext resultado

        if (!estaSana(archivo)) return@withContext RevisionRespaldo.INVALIDO

        val copia = AppDatabase.abrirCopia(context, archivo.path)
        try {
            copia.openHelper.writableDatabase
            RevisionRespaldo.VALIDO
        } catch (e: SQLiteException) {
            RevisionRespaldo.INVALIDO
        } catch (e: IllegalStateException) {
            // Room: las tablas no son las de esta app.
            RevisionRespaldo.INVALIDO
        } finally {
            copia.close()
        }
    }

    /**
     * Debe ir antes de abrir el archivo con Room: si está dañado, Android por defecto lo borra y crea
     * uno vacío en su lugar, que pasaría por una copia válida.
     */
    private fun estaSana(archivo: File): Boolean = try {
        SQLiteDatabase.openDatabase(archivo.path, null, SQLiteDatabase.OPEN_READWRITE) { /* no borrar */ }
            .use { it.isDatabaseIntegrityOk }
    } catch (e: SQLiteException) {
        false
    }

    /**
     * Room escribe primero en un archivo aparte (WAL): copiar solo el .db podría dejar fuera lo más
     * reciente. Se pasa todo al .db y se copia dentro de una transacción, para que nadie escriba
     * mientras tanto. Si algo se escribió entre ambos pasos, se intenta de nuevo.
     */
    internal suspend fun copiarBase(destino: File) {
        val sqlite = db.openHelper.writableDatabase
        val wal = File(base.path + "-wal")
        repeat(INTENTOS) {
            sqlite.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            val copiada = db.withTransaction {
                val completa = wal.length() == 0L
                if (completa) base.copyTo(destino, overwrite = true)
                completa
            }
            if (copiada) return
            delay(ESPERA_MS)
        }
        throw IOException("La base de datos está ocupada")
    }

    private companion object {
        const val INTENTOS = 5
        const val ESPERA_MS = 100L
    }
}
