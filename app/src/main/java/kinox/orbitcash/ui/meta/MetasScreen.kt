package kinox.orbitcash.ui.meta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.entity.MetaConSaldo
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.ObjetivoGuia
import kinox.orbitcash.ui.components.BarraProgreso
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.EstadoVacio
import kinox.orbitcash.ui.components.EtiquetaCampo
import kinox.orbitcash.ui.components.IconoCategoria
import kinox.orbitcash.ui.components.MontoGrande
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.guia.objetivoGuia
import kinox.orbitcash.ui.guia.subirParaLaGuia
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

@Composable
fun MetasScreen(
    onNueva: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: MetasViewModel = viewModel(factory = MetasViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aportarA by remember { mutableStateOf<MetaConSaldo?>(null) }
    var retirarDe by remember { mutableStateOf<MetaConSaldo?>(null) }
    val lista = rememberLazyListState()
    lista.subirParaLaGuia(Guia.METAS)

    PantallaApp(
        titulo = "Metas",
        conVidrio = lista.estaDesplazada()
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.metas.isNotEmpty()) {
                item(key = "monto") {
                    MontoGrande(
                        "Llevas ahorrado", estado.totalAhorradoCentavos, estado.detalleDelTotal(),
                        Modifier.objetivoGuia(ObjetivoGuia.METAS_MONTO)
                    )
                }
                items(estado.metas, key = { it.meta.id }) { meta ->
                    TarjetaMeta(
                        meta,
                        if (meta == estado.metas.first()) Modifier.objetivoGuia(ObjetivoGuia.METAS_TARJETA) else Modifier,
                        onEditar = { onEditar(meta.meta.id) },
                        onAportar = { aportarA = meta },
                        onRetirar = { retirarDe = meta }
                    )
                }
            } else if (!estado.cargando) {
                item(key = "vacio") {
                    EstadoVacio(
                        Icons.Outlined.Savings,
                        "Aún no tienes metas de ahorro",
                        "Ponle nombre a lo que quieres lograr y ve apartando de a poco.",
                        accion = "Crear una meta",
                        onAccion = onNueva,
                        modifier = Modifier.fillParentMaxHeight(0.7f),
                        modifierAccion = Modifier.objetivoGuia(ObjetivoGuia.METAS_CREAR)
                    )
                }
            }
        }
    }

    aportarA?.let { meta ->
        DialogoAportar(
            meta = meta,
            onConfirmar = { centavos, yaAhorrado -> vm.aportar(meta.meta, centavos, yaAhorrado); aportarA = null },
            onCancelar = { aportarA = null }
        )
    }

    retirarDe?.let { meta ->
        DialogoRetirar(
            meta = meta,
            onConfirmar = { centavos, alDisponible, descripcion ->
                vm.retirar(meta.meta, centavos, alDisponible, descripcion)
                retirarDe = null
            },
            onCancelar = { retirarDe = null }
        )
    }
}

/** "de $1,000.00 entre tus 2 metas"; sin el total si alguna no tiene límite. */
private fun MetasUiState.detalleDelTotal(): String {
    val cuantas = if (metas.size == 1) "tu meta" else "tus ${metas.size} metas"
    val objetivos = metas.mapNotNull { it.meta.objetivoCentavos }
    return if (objetivos.size == metas.size) {
        "de ${Dinero.formatear(objetivos.sum())} " + (if (metas.size == 1) "para " else "entre ") + cuantas
    } else {
        (if (metas.size == 1) "en " else "entre ") + cuantas
    }
}

@Composable
private fun TarjetaMeta(
    item: MetaConSaldo,
    modifier: Modifier,
    onEditar: () -> Unit,
    onAportar: () -> Unit,
    onRetirar: () -> Unit
) {
    val t = LocalTokens.current
    val meta = item.meta
    val objetivo = meta.objetivoCentavos
    val cumplida = objetivo != null && item.saldoCentavos >= objetivo
    SuperficiePlana(
        modifier.fillMaxWidth(),
        relleno = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        etiquetaClic = "Editar",
        onClick = onEditar
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconoCategoria(visualDeCategoria(null, meta.icono))
            Column(Modifier.weight(1f)) {
                Text(meta.nombre, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
                when {
                    objetivo == null -> TextoDetalle("Sin límite")
                    cumplida -> TextoDetalle("¡Meta cumplida!", color = t.acento)
                    else -> TextoDetalle(
                        "Faltan ${Dinero.formatear(objetivo - item.saldoCentavos)} de ${Dinero.formatear(objetivo)}"
                    )
                }
            }
            TextoMonto(Dinero.formatear(item.saldoCentavos), estilo = EstilosTexto.montoFila)
        }
        if (objetivo != null) {
            val fraccion = item.saldoCentavos.toFloat() / objetivo
            Row(
                Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BarraProgreso(fraccion, Modifier.weight(1f), alto = 8.dp)
                // Hacia abajo: 99.6 % todavía no es la meta.
                TextoDetalle("${(fraccion.coerceIn(0f, 1f) * 100).toInt()} %")
            }
        }
        Row(
            Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BotonPrincipal("Aportar", onAportar, Modifier.weight(1f), compacto = true)
            if (item.saldoCentavos > 0) BotonTexto("Retirar", onRetirar, color = t.textoSecundario)
        }
    }
}

/** Pregunta de dónde sale: si es del dinero diario se descuenta; si ya estaba aparte, no. */
@Composable
private fun DialogoAportar(
    meta: MetaConSaldo,
    onConfirmar: (centavos: Long, yaAhorrado: Boolean) -> Unit,
    onCancelar: () -> Unit
) {
    var monto by rememberSaveable { mutableStateOf("") }
    var yaAhorrado by rememberSaveable { mutableStateOf(false) }
    val centavos = Dinero.aCentavos(monto)
    DialogoApp(
        titulo = "Aportar a ${meta.meta.nombre}",
        textoConfirmar = "Aportar",
        onConfirmar = { centavos?.let { onConfirmar(it, yaAhorrado) } },
        onCancelar = onCancelar,
        confirmarHabilitado = centavos != null
    ) {
        CampoTexto(
            valor = monto,
            onCambio = { monto = it },
            etiqueta = "Monto",
            prefijo = "$",
            teclado = KeyboardType.Decimal
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("¿De dónde sale?")
            Opciones(
                valores = listOf(false, true),
                elegido = yaAhorrado,
                texto = { if (it) "Ya lo tenía" else "Mi dinero diario" },
                onElegir = { yaAhorrado = it }
            )
        }
        TextoDetalle(
            if (yaAhorrado) "Solo sube la meta: el dinero de Inicio no cambia." else "Se descuenta del dinero de Inicio.",
            color = LocalTokens.current.sobreLuz
        )
    }
}

/** Pregunta qué pasó con el dinero: si vuelve al disponible o si ya se gastó. */
@Composable
private fun DialogoRetirar(
    meta: MetaConSaldo,
    onConfirmar: (centavos: Long, alDisponible: Boolean, descripcion: String?) -> Unit,
    onCancelar: () -> Unit
) {
    var monto by rememberSaveable { mutableStateOf("") }
    var alDisponible by rememberSaveable { mutableStateOf(true) }
    var descripcion by rememberSaveable { mutableStateOf("") }
    val centavos = Dinero.aCentavos(monto)
    val excede = centavos != null && centavos > meta.saldoCentavos
    DialogoApp(
        titulo = "Retirar de ${meta.meta.nombre}",
        textoConfirmar = "Retirar",
        onConfirmar = { centavos?.let { onConfirmar(it, alDisponible, descripcion.ifBlank { null }) } },
        onCancelar = onCancelar,
        confirmarHabilitado = centavos != null && !excede
    ) {
        CampoTexto(
            valor = monto,
            onCambio = { monto = it },
            etiqueta = "Monto",
            prefijo = "$",
            teclado = KeyboardType.Decimal,
            ayuda = "Disponible en la meta: ${Dinero.formatear(meta.saldoCentavos)}",
            error = if (excede) "La meta solo tiene ${Dinero.formatear(meta.saldoCentavos)}" else null
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("¿Qué pasó con el dinero?")
            Opciones(
                valores = listOf(true, false),
                elegido = alDisponible,
                texto = { if (it) "Al dinero diario" else "Lo gasté" },
                onElegir = { alDisponible = it }
            )
        }
        if (alDisponible) {
            TextoDetalle("Se suma al dinero de Inicio.", color = LocalTokens.current.sobreLuz)
        } else {
            CampoTexto(
                valor = descripcion,
                onCambio = { descripcion = it },
                etiqueta = "¿En qué lo gastaste? (opcional)",
                placeholder = "Ej. Laptop",
                ayuda = "Queda anotado en la actividad, sin descontarlo de tu dinero diario."
            )
        }
    }
}
