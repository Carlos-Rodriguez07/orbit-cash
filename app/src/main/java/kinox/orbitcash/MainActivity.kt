package kinox.orbitcash

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.ui.Entrada
import kinox.orbitcash.ui.components.BarraNavegacion
import kinox.orbitcash.ui.components.Conteo
import kinox.orbitcash.ui.components.DestinoBarra
import kinox.orbitcash.ui.components.EspacioBarraNavegacion
import kinox.orbitcash.ui.components.LocalCifrasOcultas
import kinox.orbitcash.ui.components.LocalConteo
import kinox.orbitcash.ui.components.LocalEspacioBarraInferior
import kinox.orbitcash.ui.components.RaizApp
import kinox.orbitcash.ui.deuda.DeudaFormScreen
import kinox.orbitcash.ui.guia.EstadoGuia
import kinox.orbitcash.ui.guia.GuiaEnPantalla
import kinox.orbitcash.ui.guia.LocalGuia
import kinox.orbitcash.ui.inicio.AccionesInicio
import kinox.orbitcash.ui.inicio.InicioScreen
import kinox.orbitcash.ui.mas.MasScreen
import kinox.orbitcash.ui.mas.RecordatoriosScreen
import kinox.orbitcash.ui.mes.ResumenMesScreen
import kinox.orbitcash.ui.meta.MetaFormScreen
import kinox.orbitcash.ui.meta.MetasScreen
import kinox.orbitcash.ui.movimiento.NuevoMovimientoScreen
import kinox.orbitcash.ui.obligacion.ObligacionFormScreen
import kinox.orbitcash.ui.pagos.PagosScreen
import kinox.orbitcash.ui.respaldo.RespaldoScreen
import kinox.orbitcash.ui.theme.GastosTheme
import kotlinx.coroutines.launch

object Rutas {
    const val INICIO = "inicio"
    const val PAGOS = "pagos"
    const val METAS = "metas"
    const val MES = "mes"
    const val MAS = "mas"
    const val RECORDATORIOS = "recordatorios"
    const val RESPALDO = "respaldo"

    const val ARG_ID = "id"
    /** true para abrir el registro como ingreso. */
    const val ARG_INGRESO = "ingreso"
    /** Con el que un formulario le pide a Inicio que borre un movimiento, para poder deshacerlo ahí. */
    const val RESULTADO_ELIMINAR = "eliminar"
    /** Valor del argumento cuando el formulario se abre para agregar y no para editar. */
    const val SIN_ID = -1L

    const val FORM_MOVIMIENTO = "movimiento_form?$ARG_ID={$ARG_ID}&$ARG_INGRESO={$ARG_INGRESO}"
    const val FORM_DEUDA = "deuda_form?$ARG_ID={$ARG_ID}"
    const val FORM_OBLIGACION = "obligacion_form?$ARG_ID={$ARG_ID}"
    const val FORM_META = "meta_form?$ARG_ID={$ARG_ID}"

    fun formMovimiento(id: Long = SIN_ID, ingreso: Boolean = false) =
        "movimiento_form?$ARG_ID=$id&$ARG_INGRESO=$ingreso"
    fun formDeuda(id: Long = SIN_ID) = "deuda_form?$ARG_ID=$id"
    fun formObligacion(id: Long = SIN_ID) = "obligacion_form?$ARG_ID=$id"
    fun formMeta(id: Long = SIN_ID) = "meta_form?$ARG_ID=$id"
}

/** Secciones principales. Los formularios se abren encima y ocultan la barra. */
private val Destinos = listOf(
    DestinoBarra(Rutas.INICIO, "Inicio", Icons.Outlined.Home),
    DestinoBarra(Rutas.MES, "Resumen", Icons.Outlined.BarChart),
    DestinoBarra(Rutas.METAS, "Metas", Icons.Outlined.Savings),
    DestinoBarra(Rutas.PAGOS, "Pagos", Icons.Outlined.CreditCard)
)

/** La guía que sale la primera vez que se entra a cada sección. */
private val GuiasPorRuta = mapOf(
    Rutas.INICIO to Guia.INICIO,
    Rutas.MES to Guia.RESUMEN,
    Rutas.METAS to Guia.METAS,
    Rutas.PAGOS to Guia.PAGOS
)

private const val DURACION_TRANSICION_MS = 250

private val argumentoIngreso = navArgument(Rutas.ARG_INGRESO) {
    type = NavType.BoolType
    defaultValue = false
}

private val argumentosFormulario = listOf(
    navArgument(Rutas.ARG_ID) {
        type = NavType.LongType
        defaultValue = Rutas.SIN_ID
    }
)

class MainActivity : ComponentActivity() {
    private val arranque: ArranqueViewModel by viewModels { ArranqueViewModel.Factory }
    private var iconosDeEstadoOscuros = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // La apertura se queda hasta leer los ajustes, para que no parpadee Inicio.
        installSplashScreen().apply {
            setKeepOnScreenCondition { arranque.guiasVistas.value == null }
            // Sin animación de salida: la entrada empieza con el planeta en el mismo lugar.
            setOnExitAnimationListener {
                it.remove()
                aplicarIconosDeEstado()
            }
        }
        super.onCreate(savedInstanceState)
        // Al recrearse (por ejemplo, al girar) el intent es el mismo de antes y ya se atendió.
        if (savedInstanceState == null && AtajoRegistrar.esAtajo(intent)) arranque.pedirRegistro()
        // Barras transparentes; el color de sus iconos sigue el modo claro u oscuro del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val guiasVistas by arranque.guiasVistas.collectAsStateWithLifecycle()
            val registrarGasto by arranque.registrarGasto.collectAsStateWithLifecycle()
            val cifrasOcultas by arranque.cifrasOcultas.collectAsStateWithLifecycle()
            // Solo al abrir la app. Con el atajo se quiere registrar ya: va directo.
            var enEntrada by rememberSaveable { mutableStateOf(!registrarGasto) }
            val conteo = remember { Conteo(terminado = !enEntrada) }
            val alcance = rememberCoroutineScope()
            val guia = remember { EstadoGuia() }
            // La entrada y la guía son negras en los dos modos: la hora y la batería van en blanco mientras duran.
            val iconosOscuros = !isSystemInDarkTheme() && !enEntrada && !guia.visible
            LaunchedEffect(iconosOscuros) {
                iconosDeEstadoOscuros = iconosOscuros
                aplicarIconosDeEstado()
            }
            GastosTheme {
                RaizApp {
                    guiasVistas?.let { vistas ->
                        CompositionLocalProvider(
                            LocalCifrasOcultas provides cifrasOcultas,
                            LocalConteo provides conteo,
                            LocalGuia provides guia
                        ) {
                            Navegacion(registrarGasto, arranque::registroAbierto, vistas, arranque::guiaTerminada)
                        }
                    }
                }
                if (enEntrada && guiasVistas != null) {
                    Entrada(
                        onAbrir = { alcance.launch { conteo.contar() } },
                        onTerminar = { enEntrada = false }
                    )
                }
            }
        }
    }

    /** Se repite al cerrar la apertura, porque el sistema los devuelve a los del tema. */
    private fun aplicarIconosDeEstado() {
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = iconosDeEstadoOscuros
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (AtajoRegistrar.esAtajo(intent)) arranque.pedirRegistro()
    }
}

@Composable
private fun Navegacion(
    registrarGasto: Boolean,
    onRegistroAbierto: () -> Unit,
    guiasVistas: Set<Guia>,
    onGuiaTerminada: (Guia) -> Unit
) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val seccion = Destinos.indexOfFirst { it.ruta == rutaActual }
    val conBarra = seccion >= 0
    // Al abrir un formulario la barra se va con el círculo donde estaba.
    var ultimaSeccion by rememberSaveable { mutableIntStateOf(0) }
    if (conBarra) ultimaSeccion = seccion
    LaunchedEffect(registrarGasto) {
        if (registrarGasto) {
            nav.navigate(Rutas.formMovimiento()) { launchSingleTop = true }
            onRegistroAbierto()
        }
    }
    val estadoGuia = LocalGuia.current
    val guia = GuiasPorRuta[rutaActual]?.takeIf { it !in guiasVistas }
    LaunchedEffect(guia) { estadoGuia.pendiente = guia }
    val desplazamiento = with(LocalDensity.current) { 24.dp.roundToPx() }
    val curva = tween<Float>(DURACION_TRANSICION_MS)
    val curvaDesplazamiento = tween<IntOffset>(DURACION_TRANSICION_MS)

    // Con la guía encima, un lector de pantalla solo debe encontrar la guía.
    Box(Modifier.fillMaxSize().then(if (estadoGuia.visible) Modifier.clearAndSetSemantics { } else Modifier)) {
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
                composable(Rutas.INICIO) { entradaInicio ->
                    val aEliminar by entradaInicio.savedStateHandle
                        .getStateFlow<Long?>(Rutas.RESULTADO_ELIMINAR, null).collectAsStateWithLifecycle()
                    InicioScreen(
                        onEditarMovimiento = { id -> nav.navigate(Rutas.formMovimiento(id)) },
                        onAbrirMas = { nav.navigate(Rutas.MAS) },
                        acciones = AccionesInicio(
                            registrar = { nav.navigate(Rutas.formMovimiento()) },
                            registrarIngreso = { nav.navigate(Rutas.formMovimiento(ingreso = true)) },
                            nuevoPagoFijo = { nav.navigate(Rutas.formObligacion()) },
                            nuevaDeuda = { nav.navigate(Rutas.formDeuda()) },
                            nuevaMeta = { nav.navigate(Rutas.formMeta()) }
                        ),
                        movimientoAEliminar = aEliminar,
                        onEliminacionAtendida = { entradaInicio.savedStateHandle[Rutas.RESULTADO_ELIMINAR] = null }
                    )
                }
                composable(Rutas.MAS) {
                    MasScreen(
                        onVolver = { nav.popBackStack() },
                        onAbrirRecordatorios = { nav.navigate(Rutas.RECORDATORIOS) },
                        onAbrirRespaldo = { nav.navigate(Rutas.RESPALDO) },
                        onVerGuia = { nav.popBackStack(Rutas.INICIO, inclusive = false) }
                    )
                }
                composable(Rutas.RECORDATORIOS) {
                    RecordatoriosScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.RESPALDO) {
                    RespaldoScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.MES) {
                    ResumenMesScreen(onRegistrar = { nav.navigate(Rutas.formMovimiento()) })
                }
                composable(Rutas.FORM_MOVIMIENTO, arguments = argumentosFormulario + argumentoIngreso) {
                    NuevoMovimientoScreen(
                        onVolver = { nav.popBackStack() },
                        onEliminar = { id ->
                            nav.previousBackStackEntry?.savedStateHandle?.set(Rutas.RESULTADO_ELIMINAR, id)
                            nav.popBackStack()
                        }
                    )
                }
                composable(Rutas.PAGOS) {
                    PagosScreen(
                        onNuevaDeuda = { nav.navigate(Rutas.formDeuda()) },
                        onEditarDeuda = { id -> nav.navigate(Rutas.formDeuda(id)) },
                        onNuevoFijo = { nav.navigate(Rutas.formObligacion()) },
                        onEditarFijo = { id -> nav.navigate(Rutas.formObligacion(id)) }
                    )
                }
                composable(Rutas.FORM_DEUDA, arguments = argumentosFormulario) {
                    DeudaFormScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.FORM_OBLIGACION, arguments = argumentosFormulario) {
                    ObligacionFormScreen(onVolver = { nav.popBackStack() })
                }
                composable(Rutas.METAS) {
                    MetasScreen(
                        onNueva = { nav.navigate(Rutas.formMeta()) },
                        onEditar = { id -> nav.navigate(Rutas.formMeta(id)) }
                    )
                }
                composable(Rutas.FORM_META, arguments = argumentosFormulario) {
                    MetaFormScreen(onVolver = { nav.popBackStack() })
                }
            }
        }

        AnimatedVisibility(
            visible = conBarra,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            BarraNavegacion(
                destinos = Destinos,
                seleccionada = ultimaSeccion,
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
    guia?.let { actual ->
        key(actual) { GuiaEnPantalla(actual, estadoGuia, onTerminar = { onGuiaTerminada(actual) }) }
    }
}
