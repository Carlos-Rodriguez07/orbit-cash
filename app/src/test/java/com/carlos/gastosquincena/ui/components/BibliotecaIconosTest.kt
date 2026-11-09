package com.carlos.gastosquincena.ui.components

import com.carlos.gastosquincena.ui.theme.ColoresCategoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BibliotecaIconosTest {

    @Test
    fun `las claves no se repiten`() {
        assertEquals(BibliotecaIconos.size, BibliotecaIconos.map { it.clave }.toSet().size)
    }

    @Test
    fun `el icono inicial existe en la biblioteca`() {
        assertNotNull(iconoPorClave(CLAVE_ICONO_INICIAL))
    }

    @Test
    fun `una categoria precargada conserva su icono y color`() {
        val visual = visualDeCategoria("Comida")
        assertEquals(ColoresCategoria.Comida, visual.color)
    }

    @Test
    fun `una categoria personalizada usa el icono elegido`() {
        val mascota = iconoPorClave("mascota")!!
        assertEquals(mascota.vector, visualDeCategoria("Mascotas", "mascota").icono)
    }

    @Test
    fun `una clave desconocida cae en Otros sin fallar`() {
        assertEquals(ColoresCategoria.Otros, visualDeCategoria("Mascotas", "no_existe").color)
    }
}
