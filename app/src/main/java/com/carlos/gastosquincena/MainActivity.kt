package com.carlos.gastosquincena

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.carlos.gastosquincena.ui.components.RaizApp
import com.carlos.gastosquincena.ui.deuda.DeudaFormScreen
import com.carlos.gastosquincena.ui.deuda.DeudasScreen
import com.carlos.gastosquincena.ui.inicio.InicioScreen
import com.carlos.gastosquincena.ui.movimiento.NuevoMovimientoScreen
import com.carlos.gastosquincena.ui.obligacion.ObligacionFormScreen
import com.carlos.gastosquincena.ui.obligacion.ObligacionesScreen
import com.carlos.gastosquincena.ui.theme.GastosTheme

object Rutas {
    const val INICIO = "inicio"
    const val DEUDAS = "deudas"
    const val OBLIGACIONES = "obligaciones"

    const val ARG_ID = "id"
    /** Valor del argumento cuando el formulario se abre para agregar y no para editar. */
    const val SIN_ID = -1L

    const val FORM_MOVIMIENTO = "movimiento_form?$ARG_ID={$ARG_ID}"
    const val FORM_DEUDA = "deuda_form?$ARG_ID={$ARG_ID}"
    const val FORM_OBLIGACION = "obligacion_form?$ARG_ID={$ARG_ID}"

    fun formMovimiento(id: Long = SIN_ID) = "movimiento_form?$ARG_ID=$id"
    fun formDeuda(id: Long = SIN_ID) = "deuda_form?$ARG_ID=$id"
    fun formObligacion(id: Long = SIN_ID) = "obligacion_form?$ARG_ID=$id"
}

private const val DURACION_TRANSICION_MS = 250

private val argumentosFormulario = listOf(
    navArgument(Rutas.ARG_ID) {
        type = NavType.LongType
        defaultValue = Rutas.SIN_ID
    }
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras transparentes; el color de sus iconos sigue el modo claro u oscuro del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            GastosTheme {
                RaizApp {
                    val nav = rememberNavController()
                    val desplazamiento = with(LocalDensity.current) { 24.dp.roundToPx() }
                    val curva = tween<Float>(DURACION_TRANSICION_MS)
                    val curvaDesplazamiento = tween<IntOffset>(DURACION_TRANSICION_MS)
                    NavHost(
                        navController = nav,
                        startDestination = Rutas.INICIO,
                        enterTransition = {
                            fadeIn(curva) + slideInHorizontally(curvaDesplazamiento) { desplazamiento }
                        },
                        exitTransition = {
                            fadeOut(curva) + slideOutHorizontally(curvaDesplazamiento) { -desplazamiento }
                        },
                        popEnterTransition = {
                            fadeIn(curva) + slideInHorizontally(curvaDesplazamiento) { -desplazamiento }
                        },
                        popExitTransition = {
                            fadeOut(curva) + slideOutHorizontally(curvaDesplazamiento) { desplazamiento }
                        }
                    ) {
                        composable(Rutas.INICIO) {
                            InicioScreen(
                                onNuevoMovimiento = { nav.navigate(Rutas.formMovimiento()) },
                                onEditarMovimiento = { id -> nav.navigate(Rutas.formMovimiento(id)) },
                                onVerDeudas = { nav.navigate(Rutas.DEUDAS) },
                                onVerObligaciones = { nav.navigate(Rutas.OBLIGACIONES) }
                            )
                        }
                        composable(Rutas.FORM_MOVIMIENTO, arguments = argumentosFormulario) {
                            NuevoMovimientoScreen(onVolver = { nav.popBackStack() })
                        }
                        composable(Rutas.DEUDAS) {
                            DeudasScreen(
                                onVolver = { nav.popBackStack() },
                                onNueva = { nav.navigate(Rutas.formDeuda()) },
                                onEditar = { id -> nav.navigate(Rutas.formDeuda(id)) }
                            )
                        }
                        composable(Rutas.FORM_DEUDA, arguments = argumentosFormulario) {
                            DeudaFormScreen(onVolver = { nav.popBackStack() })
                        }
                        composable(Rutas.OBLIGACIONES) {
                            ObligacionesScreen(
                                onVolver = { nav.popBackStack() },
                                onNueva = { nav.navigate(Rutas.formObligacion()) },
                                onEditar = { id -> nav.navigate(Rutas.formObligacion(id)) }
                            )
                        }
                        composable(Rutas.FORM_OBLIGACION, arguments = argumentosFormulario) {
                            ObligacionFormScreen(onVolver = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
