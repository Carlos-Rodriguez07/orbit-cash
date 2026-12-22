package kinox.orbitcash.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Restaurant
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
    fun `una categoria precargada conserva su icono`() {
        assertEquals(Icons.Outlined.Restaurant, visualDeCategoria("Comida").icono)
    }

    @Test
    fun `una categoria personalizada usa el icono elegido`() {
        val mascota = iconoPorClave("mascota")!!
        assertEquals(mascota.vector, visualDeCategoria("Mascotas", "mascota").icono)
    }

    @Test
    fun `una clave desconocida cae en Otros sin fallar`() {
        assertEquals(Icons.Outlined.Category, visualDeCategoria("Mascotas", "no_existe").icono)
    }
}
