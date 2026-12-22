package com.carlos.gastosquincena.ui.respaldo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.theme.EstilosTexto

@Composable
fun RespaldoScreen(onVolver: () -> Unit) {
    val lista = rememberLazyListState()
    PantallaApp(titulo = "Respaldo", onVolver = onVolver, conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SuperficiePlana(Modifier.fillMaxWidth()) {
                    Text("Tus datos viven solo en este teléfono", style = EstilosTexto.cuerpo)
                    TextoDetalle("Si lo pierdes o desinstalas la app sin una copia, no se pueden recuperar.")
                }
            }
        }
    }
}
