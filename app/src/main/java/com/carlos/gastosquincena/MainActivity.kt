package com.carlos.gastosquincena

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.carlos.gastosquincena.ui.bienvenida.BienvenidaScreen
import com.carlos.gastosquincena.ui.components.AccionCrear
import com.carlos.gastosquincena.ui.components.BarraNavegacion
import com.carlos.gastosquincena.ui.components.DestinoBarra
import com.carlos.gastosquincena.ui.components.EspacioBarraNavegacion
import com.carlos.gastosquincena.ui.components.LocalCifrasOcultas
import com.carlos.gastosquincena.ui.components.VeloMenu
import com.carlos.gastosquincena.ui.components.LocalEspacioBarraInferior
import com.carlos.gastosquincena.ui.components.RaizApp
import com.carlos.gastosquincena.ui.deuda.DeudaFormScreen
import com.carlos.gastosquincena.ui.deuda.DeudasScreen
import com.carlos.gastosquincena.ui.inicio.InicioScreen
import com.carlos.gastosquincena.ui.mas.MasScreen
import com.carlos.gastosquincena.ui.mas.PeriodoScreen
import com.carlos.gastosquincena.ui.mas.RecordatoriosScreen
import com.carlos.gastosquincena.ui.mes.ResumenMesScreen
import com.carlos.gastosquincena.ui.meta.MetaFormScreen
import com.carlos.gastosquincena.ui.meta.MetasScreen
import com.carlos.gastosquincena.ui.movimiento.NuevoMovimientoScreen
import com.carlos.gastosquincena.ui.obligacion.ObligacionFormScreen
import com.carlos.gastosquincena.ui.obligacion.ObligacionesScreen
import com.carlos.gastosquincena.ui.respaldo.RespaldoScreen
import com.carlos.gastosquincena.ui.theme.GastosTheme

object Rutas {
    const val INICIO = "inicio"
    const val DEUDAS = "deudas"
    const val OBLIGACIONES = "obligaciones"
    const val METAS = "metas"
    const val MES = "mes"
    const val MAS = "mas"
    const val PERIODO = "periodo"
    const val TUTORIAL = "tutorial"
    const val RECORDATORIOS = "recordatorios"
    const val RESPALDO = "respaldo"

    const val ARG_ID = "id"
    /** Valor del argumento cuando el formulario se abre para agregar y no para editar. */
    const val SIN_ID = -1L

    const val FORM_MOVIMIENTO = "movimiento_form?$ARG_ID={$ARG_ID}"
    const val FORM_DEUDA = "deuda_form?$ARG_ID={$ARG_ID}"
    const val FORM_OBLIGACION = "obligacion_form?$ARG_ID={$ARG_ID}"
    const val FORM_META = "meta_form?$ARG_ID={$ARG_ID}"

    fun formMovimiento(id: Long = SIN_ID) = "movimiento_form?$ARG_ID=$id"
    fun formDeuda(id: Long = SIN_ID) = "deuda_form?$ARG_ID=$id"
    fun formObligacion(id: Long = SIN_ID) = "obligacion_form?$ARG_ID=$id"
    fun formMeta(id: Long = SIN_ID) = "meta_form?$ARG_ID=$id"
}

/** Secciones principales a los costados del botón +. Los formularios se abren encima y la ocultan. */
private val DestinosIzquierda = listOf(
    DestinoBarra(Rutas.INICIO, "Inicio", Icons.Outlined.Home),
    DestinoBarra(Rutas.MES, "Resumen del mes", Icons.Outlined.BarChart)
)
private val DestinosDerecha = listOf(
    DestinoBarra(Rutas.METAS, "Metas", Icons.Outlined.Savings),
    DestinoBarra(Rutas.DEUDAS, "Deudas", Icons.Outlined.CreditCard)
)
private val RutasConBarra = (DestinosIzquierda + DestinosDerecha).map { it.ruta }

private const val DURACION_TRANSICION_MS = 250

private val argumentosFormulario = listOf(
    navArgument(Rutas.ARG_ID) {
        type = NavType.LongType
        defaultValue = Rutas.SIN_ID
    }
)

class MainActivity : ComponentActivity() {
    private val arranque: ArranqueViewModel by viewModels { ArranqueViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        // La apertura se queda hasta saber qué pantalla toca, para que no parpadee Inicio.
        installSplashScreen().setKeepOnScreenCondition { arranque.esPrimerUso.value == null }
        super.onCreate(savedInstanceState)
        // Al recrearse (por ejemplo, al girar) el intent es el mismo de antes y ya se atendió.
        if (savedInstanceState == null && AtajoRegistrar.esAtajo(intent)) arranque.pedirRegistro()
        // Barras transparentes; el color de sus iconos sigue el modo claro u oscuro del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val primerUso by arranque.esPrimerUso.collectAsStateWithLifecycle()
            val registrarGasto by arranque.registrarGasto.collectAsStateWithLifecycle()
            val cifrasOcultas by arranque.cifrasOcultas.collectAsStateWithLifecycle()
            GastosTheme {
                RaizApp {
                    when (primerUso) {
                        null -> Unit
                        true -> BienvenidaScreen(onTerminar = arranque::terminarBienvenida)
                        false -> CompositionLocalProvider(LocalCifrasOcultas provides cifrasOcultas) {
                            Navegacion(registrarGasto, arranque::registroAbierto)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (AtajoRegistrar.esAtajo(intent)) arranque.pedirRegistro()
    }
}

@Composable
private fun Navegacion(registrarGasto: Boolean, onRegistroAbierto: () -> Unit) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val conBarra = rutaActual in RutasConBarra
    var menuAbierto by rememberSaveable { mutableStateOf(false) }
    // Cambiar de pantalla o pulsar Atrás cierra el menú del botón +.
    LaunchedEffect(rutaActual) { menuAbierto = false }
    BackHandler(enabled = menuAbierto) { menuAbierto = false }
    val acciones = listOf(
        AccionCrear("Ver pagos fijos", Icons.AutoMirrored.Outlined.List) {
            nav.navigate(Rutas.OBLIGACIONES)
        },
        AccionCrear("Nuevo pago fijo", Icons.Outlined.EventRepeat) {
            nav.navigate(Rutas.formObligacion())
        },
        AccionCrear("Nueva deuda", Icons.Outlined.CreditCard) { nav.navigate(Rutas.formDeuda()) },
        AccionCrear("Nueva meta", Icons.Outlined.Savings) { nav.navigate(Rutas.formMeta()) },
        AccionCrear("Nuevo gasto o ingreso", Icons.Outlined.Payments) {
            nav.navigate(Rutas.formMovimiento())
        }
    )
    LaunchedEffect(registrarGasto) {
        if (registrarGasto) {
            nav.navigate(Rutas.formMovimiento()) { launchSingleTop = true }
            onRegistroAbierto()
        }
    }
    val desplazamiento = with(LocalDensity.current) { 24.dp.roundToPx() }
    val curva = tween<Float>(DURACION_TRANSICION_MS)
    val curvaDesplazamiento = tween<IntOffset>(DURACION_TRANSICION_MS)

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalEspacioBarraInferior provides if (conBarra) EspacioBarraNavegacion else 0.dp
        ) {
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
                        onEditarMovimiento = { id -> nav.navigate(Rutas.formMovimiento(id)) },
                        onAbrirMas = { nav.navigate(Rutas.MAS) },
                        onNuevoPagoFijo = { nav.navigate(Rutas.formObligacion()) }
                    )
                }
                composable(Rutas.MAS) {
                    MasScreen(
                        onVolver = { nav.popBackStack() },
                        onAbrirPeriodo = { nav.navigate(Rutas.PERIODO) },
                        onAbrirPagosFijos = { nav.navigate(Rutas.OBLIGACIONES) },
                        onAbrirRecordatorios = { nav.navigate(Rutas.RECORDATORIOS) },
                        onAbrirRespaldo = { nav.navigate(Rutas.RESPALDO) },
                        onVerTutorial = { nav.navigate(Rutas.TUTORIAL) }
                    )
                }
                composable(Rutas.RECORDATORIOS) {
                    RecordatoriosScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.TUTORIAL) {
                    // Termina en Inicio, donde salen las pistas.
                    BienvenidaScreen(onTerminar = { nav.popBackStack(Rutas.INICIO, inclusive = false) })
                }
                composable(Rutas.PERIODO) {
                    PeriodoScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.RESPALDO) {
                    RespaldoScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.MES) {
                    ResumenMesScreen()
                }
                composable(Rutas.FORM_MOVIMIENTO, arguments = argumentosFormulario) {
                    NuevoMovimientoScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.DEUDAS) {
                    DeudasScreen(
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
                composable(Rutas.METAS) {
                    MetasScreen(
                        onEditar = { id -> nav.navigate(Rutas.formMeta(id)) }
                    )
                }
                composable(Rutas.FORM_META, arguments = argumentosFormulario) {
                    MetaFormScreen(onVolver = { nav.popBackStack() })
                }
            }
        }

        VeloMenu(visible = menuAbierto && conBarra, onCerrar = { menuAbierto = false })

        AnimatedVisibility(
            visible = conBarra,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            BarraNavegacion(
                izquierda = DestinosIzquierda,
                derecha = DestinosDerecha,
                seleccionada = rutaActual,
                menuAbierto = menuAbierto,
                onAlternarMenu = { menuAbierto = !menuAbierto },
                acciones = acciones,
                onSeleccionar = { destino ->
                    // Patrón estándar: una sola copia de cada sección y su estado se conserva.
                    nav.navigate(destino.ruta) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}
