package com.pizzeria.app.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.CampoBusqueda
import com.pizzeria.app.ui.componentes.DURACION_FUNDIDO
import com.pizzeria.app.ui.componentes.EventoHistorial
import com.pizzeria.app.ui.componentes.FiltroChips
import com.pizzeria.app.ui.componentes.MensajeVacio
import com.pizzeria.app.viewmodel.ActividadUi
import com.pizzeria.data.logic.FiltroActividad
import com.pizzeria.data.logic.Periodo
import com.pizzeria.data.model.TipoActividad

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActividadScreen(
    actividades: List<ActividadUi>,
    total: Int,
    filtro: FiltroActividad,
    onFiltro: (FiltroActividad) -> Unit,
    onLimpiar: () -> Unit,
    onVerPedido: (Int) -> Unit
) {
    var masFiltros by rememberSaveable { mutableStateOf(false) }
    val hayFiltros = filtro != FiltroActividad()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "filtros") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoBusqueda(filtro.texto, { onFiltro(filtro.copy(texto = it)) }, "Buscar por descripción, autor o N° de pedido")
                FiltroChips(
                    opciones = Periodo.entries.map { it to it.descripcion },
                    elegido = filtro.periodo,
                    onElegir = { onFiltro(filtro.copy(periodo = it)) }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { masFiltros = !masFiltros }) {
                        Text(if (masFiltros) "Ocultar tipos" else "Filtrar por tipo (${filtro.tipos.size})")
                    }
                    TextButton(onClick = { onFiltro(filtro.copy(recientesPrimero = !filtro.recientesPrimero)) }) {
                        Text(if (filtro.recientesPrimero) "Más recientes primero" else "Más antiguos primero")
                    }
                }
                // los tipos se pueden combinar; el panel aparece y desaparece con fade
                AnimatedVisibility(
                    masFiltros,
                    enter = fadeIn(tween(DURACION_FUNDIDO)) + expandVertically(),
                    exit = fadeOut(tween(DURACION_FUNDIDO)) + shrinkVertically()
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TipoActividad.entries.forEach { tipo ->
                            val elegido = tipo in filtro.tipos
                            FilterChip(
                                selected = elegido,
                                onClick = { onFiltro(filtro.copy(tipos = if (elegido) filtro.tipos - tipo else filtro.tipos + tipo)) },
                                label = { Text(tipo.descripcion) }
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Mostrando ${actividades.size} de $total registros",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedVisibility(hayFiltros, enter = fadeIn(), exit = fadeOut()) {
                        TextButton(onClick = onLimpiar) { Text("Limpiar filtros") }
                    }
                }
            }
        }

        if (actividades.isEmpty()) {
            item(key = "vacio") { MensajeVacio("No hay registros con estos filtros.", Modifier.animateItem()) }
        }

        items(actividades, key = { it.id }) { actividad ->
            Card(
                Modifier
                    .fillMaxWidth()
                    .animateItem(fadeInSpec = tween(DURACION_FUNDIDO), fadeOutSpec = tween(DURACION_FUNDIDO))
            ) {
                Column(Modifier.padding(12.dp)) {
                    EventoHistorial(actividad) {
                        actividad.pedidoId?.let { id ->
                            TextButton(onClick = { onVerPedido(id) }) { Text("N°$id") }
                        }
                    }
                }
            }
        }
    }
}
