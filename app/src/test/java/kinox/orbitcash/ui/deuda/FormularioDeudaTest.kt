package kinox.orbitcash.ui.deuda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormularioDeudaTest {

    @Test
    fun `las cuentas salen con solo los meses y la cuota`() {
        val cuentas = FormularioDeuda(meses = "12", cuota = "25").cuentas!!
        assertEquals(30_000L, cuentas.totalCentavos)
        assertEquals(0, cuentas.porcentaje)
        assertEquals(25, FormularioDeuda(meses = "12", cuota = "25", pagadas = "3").cuentas?.porcentaje)
    }

    @Test
    fun `sin datos validos no hay cuentas`() {
        assertNull(FormularioDeuda(meses = "", cuota = "25").cuentas)
        assertNull(FormularioDeuda(meses = "0", cuota = "25").cuentas)
        assertNull(FormularioDeuda(meses = "12", cuota = "").cuentas)
        assertNull(FormularioDeuda(meses = "12", cuota = "25", pagadas = "13").cuentas)
    }
}
