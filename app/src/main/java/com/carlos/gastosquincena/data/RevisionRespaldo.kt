package com.carlos.gastosquincena.data

enum class RevisionRespaldo {
    VALIDO,

    /** Está dañado o no es una copia de esta app. */
    INVALIDO,

    /** Lo hizo una versión más reciente de la app, con tablas que esta no conoce. */
    VERSION_NUEVA
}

/** Bytes del inicio del archivo que hacen falta para [revisarEncabezado]. */
const val BYTES_ENCABEZADO = 100

private const val POSICION_VERSION = 60
private val FIRMA_SQLITE = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

/**
 * Descarta sin abrirlos los archivos que no son una base SQLite. La versión del esquema
 * (`user_version`) está en los bytes 60 a 63, del más al menos significativo.
 */
fun revisarEncabezado(encabezado: ByteArray, versionActual: Int): RevisionRespaldo {
    if (encabezado.size < BYTES_ENCABEZADO) return RevisionRespaldo.INVALIDO
    if (FIRMA_SQLITE.indices.any { encabezado[it] != FIRMA_SQLITE[it] }) return RevisionRespaldo.INVALIDO
    val version = (0 until 4).fold(0) { suma, i ->
        (suma shl 8) or (encabezado[POSICION_VERSION + i].toInt() and 0xFF)
    }
    return when {
        version <= 0 -> RevisionRespaldo.INVALIDO
        version > versionActual -> RevisionRespaldo.VERSION_NUEVA
        else -> RevisionRespaldo.VALIDO
    }
}
