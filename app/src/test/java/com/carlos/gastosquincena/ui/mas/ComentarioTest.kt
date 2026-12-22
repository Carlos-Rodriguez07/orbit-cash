package com.carlos.gastosquincena.ui.mas

import org.junit.Assert.assertTrue
import org.junit.Test

class ComentarioTest {

    @Test
    fun `incluye la version de la app y del telefono`() {
        val texto = textoComentario("1.0.0", "16", "samsung SM-S948U1")
        assertTrue(texto.endsWith("Versión 1.0.0 · Android 16 · samsung SM-S948U1"))
    }
}
