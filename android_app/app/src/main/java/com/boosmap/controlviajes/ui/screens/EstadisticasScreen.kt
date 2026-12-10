package com.boosmap.controlviajes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.PuntoGraficoMes
import com.boosmap.controlviajes.ui.theme.AmberBadge
import com.boosmap.controlviajes.ui.theme.AmberContainer
import com.boosmap.controlviajes.ui.theme.BlueChart
import com.boosmap.controlviajes.ui.theme.CrimsonPrimary
import com.boosmap.controlviajes.ui.theme.CrimsonSoft
import com.boosmap.controlviajes.util.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private enum class OrdenTabla { DESTINO_ASC, DESTINO_DESC, CONTEO_DESC, CONTEO_ASC }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstadisticasScreen(viewModel: BoosterViewModel) {
    val mesSeleccionado by viewModel.mesEstadisticas.collectAsState()
    val mesesDisponibles by viewModel.mesesDisponibles.collectAsState()
    val resumenMes by viewModel.resumenMesEstadisticas.collectAsState()
    val viajesPorRuta by viewModel.viajesPorRutaMes.collectAsState()
    val ultimos6Meses by viewModel.ultimos6Meses.collectAsState()
    val tasas by viewModel.tasasImpuesto.collectAsState()
    val rutas by viewModel.rutas.collectAsState()
    val resultadosFiltro by viewModel.resultadosFiltro.collectAsState()
    val filtroEjecutado by viewModel.filtroEjecutado.collectAsState()

    val tasaMes = remember(tasas, mesSeleccionado) {
        Formatters.tasaParaFecha(tasas, mesSeleccionado.year, mesSeleccionado.monthValue)
    }

    var mesExpanded by remember { mutableStateOf(false) }
    var ordenTabla by remember { mutableStateOf(OrdenTabla.CONTEO_DESC) }

    val viajesPorRutaOrdenados = remember(viajesPorRuta, ordenTabla) {
        when (ordenTabla) {
            OrdenTabla.DESTINO_ASC -> viajesPorRuta.sortedBy { it.destino.lowercase() }
            OrdenTabla.DESTINO_DESC -> viajesPorRuta.sortedByDescending { it.destino.lowercase() }
            OrdenTabla.CONTEO_DESC -> viajesPorRuta.sortedByDescending { it.conteo }
            OrdenTabla.CONTEO_ASC -> viajesPorRuta.sortedBy { it.conteo }
        }
    }

    // Estado filtros
    var filtrosAbiertos by remember { mutableStateOf(false) }
    var filtroRutaExpanded by remember { mutableStateOf(false) }
    var filtroRuta by remember { mutableStateOf("") }
    var filtroDesde by remember { mutableStateOf<LocalDate?>(null) }
    var filtroHasta by remember { mutableStateOf<LocalDate?>(null) }
    var pickFechaTarget by remember { mutableStateOf<String?>(null) }

    val viajesBruto = Formatters.liquidoABruto(resumenMes.montoViajes.toDouble(), tasaMes.porcentaje)
    val extrasBruto = Formatters.liquidoABruto(resumenMes.montoExtras.toDouble(), tasaMes.porcentaje)
    val totalBruto = viajesBruto + extrasBruto
    val totalLiquido = resumenMes.montoLiquidoTotal

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- SELECTOR DE MES + RESUMEN ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = mesExpanded,
                        onExpandedChange = { mesExpanded = !mesExpanded }
                    ) {
                        OutlinedTextField(
                            value = "${Formatters.nombreMes(mesSeleccionado.monthValue)} ${mesSeleccionado.year}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Mes seleccionado") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mesExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = mesExpanded,
                            onDismissRequest = { mesExpanded = false }
                        ) {
                            mesesDisponibles.forEach { ym ->
                                DropdownMenuItem(
                                    text = { Text("${Formatters.nombreMes(ym.monthValue)} ${ym.year}") },
                                    onClick = {
                                        viewModel.seleccionarMesEstadisticas(ym)
                                        mesExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = "Retención aplicada (${tasaMes.anio}): ${tasaMes.porcentaje}%",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatTile(
                            title = "Viajes",
                            value = resumenMes.totalViajes.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        if (resumenMes.conteoExtras > 0) {
                            StatTile(
                                title = "Bonos/Extras",
                                value = resumenMes.conteoExtras.toString(),
                                containerColor = AmberContainer,
                                valueColor = AmberBadge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (resumenMes.conteoExtras > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatTile(
                                title = "Viajes Bruto",
                                value = Formatters.formatClp(viajesBruto),
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                title = "Viajes Líquido",
                                value = Formatters.formatClp(resumenMes.montoViajes),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatTile(
                                title = "Extras Bruto",
                                value = Formatters.formatClp(extrasBruto),
                                containerColor = AmberContainer,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                title = "Extras Líquido",
                                value = Formatters.formatClp(resumenMes.montoExtras),
                                containerColor = AmberContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatTile(
                            title = "TOTAL BRUTO",
                            value = Formatters.formatClp(totalBruto),
                            containerColor = CrimsonSoft,
                            valueColor = CrimsonPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = "TOTAL LÍQUIDO",
                            value = Formatters.formatClp(totalLiquido),
                            containerColor = CrimsonPrimary,
                            titleColor = Color.White.copy(alpha = 0.85f),
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (resumenMes.conteoPeajes > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Peajes (${resumenMes.conteoPeajes}): ${Formatters.formatClp(resumenMes.montoPeajes)}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "**Los peajes no afectan el total bruto ni líquido**",
                                    fontSize = 11.sp,
                                    color = CrimsonPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- GRÁFICO ÚLTIMOS 6 MESES ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Últimos 6 meses",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(color = CrimsonPrimary, label = "Ingresos (líq.)")
                        LegendDot(color = BlueChart, label = "Viajes")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SixMonthBarChart(puntos = ultimos6Meses)
                }
            }
        }

        // --- TABLA VIAJES POR RUTA DEL MES ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Viajes por ruta (${Formatters.nombreMes(mesSeleccionado.monthValue)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Header ordenable
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CrimsonSoft, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1.4f)
                                .clickable {
                                    ordenTabla = if (ordenTabla == OrdenTabla.DESTINO_ASC) {
                                        OrdenTabla.DESTINO_DESC
                                    } else {
                                        OrdenTabla.DESTINO_ASC
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Destino", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CrimsonPrimary)
                            if (ordenTabla == OrdenTabla.DESTINO_ASC || ordenTabla == OrdenTabla.DESTINO_DESC) {
                                Icon(
                                    imageVector = if (ordenTabla == OrdenTabla.DESTINO_ASC) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = CrimsonPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .weight(0.8f)
                                .clickable {
                                    ordenTabla = if (ordenTabla == OrdenTabla.CONTEO_DESC) {
                                        OrdenTabla.CONTEO_ASC
                                    } else {
                                        OrdenTabla.CONTEO_DESC
                                    }
                                },
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Viajes", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CrimsonPrimary)
                            if (ordenTabla == OrdenTabla.CONTEO_ASC || ordenTabla == OrdenTabla.CONTEO_DESC) {
                                Icon(
                                    imageVector = if (ordenTabla == OrdenTabla.CONTEO_ASC) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = CrimsonPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "Líquido",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = CrimsonPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (viajesPorRutaOrdenados.isEmpty()) {
                        Text(
                            text = "Sin viajes en este mes.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        viajesPorRutaOrdenados.forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(row.destino, fontSize = 13.sp, modifier = Modifier.weight(1.4f))
                                Text(
                                    row.conteo.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    Formatters.formatClp(row.ingreso),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < viajesPorRutaOrdenados.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }

        // --- FILTROS PERSONALIZADOS (RUTA + RANGO DE FECHAS) ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { filtrosAbiertos = !filtrosAbiertos },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FilterList, contentDescription = null, tint = CrimsonPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Filtros por ruta y fecha",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = if (filtrosAbiertos) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                    }

                    if (filtrosAbiertos) {
                        Spacer(modifier = Modifier.height(10.dp))

                        ExposedDropdownMenuBox(
                            expanded = filtroRutaExpanded,
                            onExpandedChange = { filtroRutaExpanded = !filtroRutaExpanded }
                        ) {
                            OutlinedTextField(
                                value = filtroRuta.ifEmpty { "Todas las rutas" },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Ruta") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = filtroRutaExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = filtroRutaExpanded,
                                onDismissRequest = { filtroRutaExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Todas las rutas") },
                                    onClick = {
                                        filtroRuta = ""
                                        filtroRutaExpanded = false
                                    }
                                )
                                rutas.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.ruta) },
                                        onClick = {
                                            filtroRuta = r.ruta
                                            filtroRutaExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { pickFechaTarget = "desde" },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = filtroDesde?.format(Formatters.displayDateSlashFormatter) ?: "Desde",
                                    fontSize = 12.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { pickFechaTarget = "hasta" },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = filtroHasta?.format(Formatters.displayDateSlashFormatter) ?: "Hasta",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    filtroRuta = ""
                                    filtroDesde = null
                                    filtroHasta = null
                                    viewModel.limpiarFiltro()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Limpiar") }

                            Button(
                                onClick = { viewModel.aplicarFiltro(filtroRuta, filtroDesde, filtroHasta) },
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buscar")
                            }
                        }

                        if (filtroEjecutado) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val sumaViajes = resultadosFiltro.sumOf { it.conteo }
                            val sumaIngreso = resultadosFiltro.sumOf { it.ingreso }

                            Surface(
                                color = CrimsonSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Viajes: $sumaViajes",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = CrimsonPrimary
                                    )
                                    Text(
                                        text = "Total (líq.): ${Formatters.formatClp(sumaIngreso)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = CrimsonPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            if (resultadosFiltro.isEmpty()) {
                                Text(
                                    text = "No se encontraron viajes con ese filtro.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                resultadosFiltro.forEachIndexed { i, row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(row.destino, fontSize = 13.sp, modifier = Modifier.weight(1.4f))
                                        Text(
                                            "${row.conteo} viaje(s)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                        Text(
                                            Formatters.formatClp(row.ingreso),
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (i < resultadosFiltro.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // DatePicker para filtros Desde / Hasta
    pickFechaTarget?.let { target ->
        val initial = (if (target == "desde") filtroDesde else filtroHasta) ?: LocalDate.now()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickFechaTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (target == "desde") filtroDesde = picked else filtroHasta = picked
                        }
                        pickFechaTarget = null
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { pickFechaTarget = null }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    titleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, fontSize = 11.sp, color = titleColor, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SixMonthBarChart(puntos: List<PuntoGraficoMes>) {
    if (puntos.isEmpty()) return

    val maxIngreso = (puntos.maxOfOrNull { it.ingreso } ?: 1L).coerceAtLeast(1L)
    val maxViajes = (puntos.maxOfOrNull { it.viajes } ?: 1).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Valores compactos arriba
        Row(modifier = Modifier.fillMaxWidth()) {
            puntos.forEach { p ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (p.ingreso > 0) Formatters.formatCompactClp(p.ingreso) else "-",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CrimsonPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = if (p.viajes > 0) "${p.viajes}v" else "",
                        fontSize = 9.sp,
                        color = BlueChart,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Canvas de barras
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val groupWidth = size.width / puntos.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
            val gap = 4.dp.toPx()
            val baselineY = size.height

            // Líneas guía horizontales
            for (i in 0..2) {
                val y = size.height * (i / 2f)
                drawLine(
                    color = Color(0xFFE0E0E0),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            puntos.forEachIndexed { index, p ->
                val centerX = groupWidth * index + groupWidth / 2f

                val ingresoH = (p.ingreso.toFloat() / maxIngreso.toFloat()) * (size.height - 4.dp.toPx())
                if (ingresoH > 0f) {
                    drawRoundRect(
                        color = CrimsonPrimary,
                        topLeft = Offset(centerX - barWidth - gap / 2f, baselineY - ingresoH),
                        size = Size(barWidth, ingresoH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                val viajesH = (p.viajes.toFloat() / maxViajes.toFloat()) * (size.height - 4.dp.toPx())
                if (viajesH > 0f) {
                    drawRoundRect(
                        color = BlueChart,
                        topLeft = Offset(centerX + gap / 2f, baselineY - viajesH),
                        size = Size(barWidth, viajesH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Etiquetas de meses
        Row(modifier = Modifier.fillMaxWidth()) {
            puntos.forEach { p ->
                Text(
                    text = p.labelCorto,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
