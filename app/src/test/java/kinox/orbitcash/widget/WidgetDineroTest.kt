package kinox.orbitcash.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDineroTest {

    @Test
    fun `muestra el dinero con centavos`() =
        assertEquals(TextosWidget("Tienes", "$1,250.50"), textosWidget(125_050, ocultas = false))

    @Test
    fun `en negativo dice cuanto falta, sin signo`() =
        assertEquals(TextosWidget("Te faltan", "$5.00"), textosWidget(-500, ocultas = false))

    @Test
    fun `con las cifras ocultas no se ve el monto`() =
        assertEquals(TextosWidget("Tienes", "$••••"), textosWidget(125_050, ocultas = true))

    @Test
    fun `el blanco se lee sobre cualquier color del fondo`() {
        val fondos = listOf(0xFFFFFF, 0xFFD08A, 0xB8FF2E, 0x7A4FA3, 0x000000)
        fondos.forEach { assertTrue("%06X".format(it), contrasteConBlanco(it, veloPara(listOf(it))) >= 4.5) }
    }

    @Test
    fun `un fondo oscuro no se oscurece de mas`() = assertEquals(0.45f, veloPara(listOf(0x1B3A6B)))
}
