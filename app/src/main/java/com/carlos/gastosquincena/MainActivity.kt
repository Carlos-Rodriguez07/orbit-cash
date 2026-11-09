package com.carlos.gastosquincena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.carlos.gastosquincena.ui.inicio.InicioScreen
import com.carlos.gastosquincena.ui.movimiento.NuevoMovimientoScreen
import com.carlos.gastosquincena.ui.theme.GastosTheme

object Rutas {
    const val INICIO = "inicio"
    const val NUEVO_MOVIMIENTO = "nuevo_movimiento"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GastosTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = Rutas.INICIO) {
                    composable(Rutas.INICIO) {
                        InicioScreen(onNuevoMovimiento = { nav.navigate(Rutas.NUEVO_MOVIMIENTO) })
                    }
                    composable(Rutas.NUEVO_MOVIMIENTO) {
                        NuevoMovimientoScreen(onVolver = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
