package com.boosmap.controlviajes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.DiaResumenUi
import com.boosmap.controlviajes.ui.PuntoGraficoMes
import com.boosmap.controlviajes.ui.theme.AccentBrand
import com.boosmap.controlviajes.ui.theme.AccentSoft
import com.boosmap.controlviajes.ui.theme.AmberBadge
import com.boosmap.controlviajes.ui.theme.AmberContainer
import com.boosmap.controlviajes.ui.theme.BlueChart
import com.boosmap.controlviajes.ui.theme.BorderSubtle
import com.boosmap.controlviajes.ui.theme.CardWhite
import com.boosmap.controlviajes.ui.theme.SlateDark
import com.boosmap.controlviajes.ui.theme.SurfaceSubtle
import com.boosmap.controlviajes.ui.theme.TextMuted
import com.boosmap.controlviajes.ui.theme.TextPrimary
import com.boosmap.controlviajes.ui.theme.TextSecondary
import com.boosmap.controlviajes.util.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

private enum class OrdenTabla { DESTINO_ASC, DESTINO_DESC, CONTEO_DESC, CONTEO_ASC }
private enum class RangoHistorico(val label: String) { SEIS_MESES("6 meses"), UN_ANIO("1 año") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstadisticasScreen(viewModel: BoosterViewModel) {
    val mesSeleccionado by viewModel.mesEstadisticas.collectAsState()
    val mesesDisponibles by viewModel.mesesDisponibles.collectAsState()
    val resumenMes by viewModel.resumenMesEstadisticas.collectAsState()
    val viajesPorRuta by viewModel.viajesPorRutaMes.collectAsState()
    val ultimos12Meses by viewModel.ultimos12Meses.collectAsState()
    val resumenDiario by viewModel.resumenDiarioMes.collectAsState()
    val tasas by viewModel.tasasImpuesto.collectAsState()
    val rutas by viewModel.rutas.collectAsState()
    val resultadosFiltro by viewModel.resultadosFiltro.collectAsState()
    val filtroEjecutado by viewModel.filtroEjecutado.collectAsState()

    val tasaMes = remember(tasas, mesSeleccionado) {
        Formatters.tasaParaFecha(tasas, mesSeleccionado.year, mesSeleccionado.monthValue)
    }

    var mesExpanded by remember { mutableStateOf(false) }
    var ordenTabla by remember { mutableStateOf(OrdenTabla.CONTEO_DESC) }
    var rangoHistorico by remember { mutableStateOf(RangoHistorico.SEIS_MESES) }
    var soloDiasConViajes by remember { mutableStateOf(true) }

    val puntosGrafico = remember(ultimos12Meses, rangoHistorico) {
        if (rangoHistorico == RangoHistorico.SEIS_MESES) {
            ultimos12Meses.takeLast(6)
        } else {
            ultimos12Meses
        }
    }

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
        // --- 1. SELECTOR DE MES + RESUMEN MENSUAL ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                                    text = { Text("${Formatters.nombreMes(ym.monthValue)} ${ym.year}", color = TextPrimary) },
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
                        fontSize = 12.sp,
                        color = TextSecondary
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
                                titleColor = AmberBadge,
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
                                titleColor = AmberBadge,
                                valueColor = AmberBadge,
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                title = "Extras Líquido",
                                value = Formatters.formatClp(resumenMes.montoExtras),
                                containerColor = AmberContainer,
                                titleColor = AmberBadge,
                                valueColor = AmberBadge,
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
                            containerColor = SurfaceSubtle,
                            titleColor = TextSecondary,
                            valueColor = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = "TOTAL LÍQUIDO",
                            value = Formatters.formatClp(totalLiquido),
                            containerColor = SlateDark,
                            titleColor = Color.White.copy(alpha = 0.8f),
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (resumenMes.conteoPeajes > 0) {
                        Surface(
                            color = SurfaceSubtle,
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
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Los peajes no afectan el total bruto ni líquido",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 2. GRÁFICO HISTÓRICO: 6 MESES O 1 AÑO ---
        item {
            val totalViajesPeriodo = puntosGrafico.sumOf { it.viajes }
            val totalIngresoPeriodo = puntosGrafico.sumOf { it.ingreso }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Evolución mensual",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RangoHistorico.entries.forEach { opcion ->
                                val selected = opcion == rangoHistorico
                                FilterChip(
                                    selected = selected,
                                    onClick = { rangoHistorico = opcion },
                                    label = {
                                        Text(
                                            text = opcion.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SlateDark,
                                        selectedLabelColor = Color.White,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Acumulado (${rangoHistorico.label}): $totalViajesPeriodo viajes · ${Formatters.formatClp(totalIngresoPeriodo)} líq.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            LegendDot(color = AccentBrand, label = "Ingresos (líq.)")
                            LegendDot(color = BlueChart, label = "Viajes")
                        }
                        Text(
                            text = "Toca un mes",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    MonthlyBarChart(
                        puntos = puntosGrafico,
                        mesSeleccionado = mesSeleccionado,
                        esAnual = rangoHistorico == RangoHistorico.UN_ANIO,
                        onSelectMes = { ym -> viewModel.seleccionarMesEstadisticas(ym) }
                    )
                }
            }
        }

        // --- 3. RENDIMIENTO DÍA A DÍA DEL MES SELECCIONADO ---
        item {
            val diasConViajes = remember(resumenDiario) { resumenDiario.filter { it.viajes > 0 } }
            val diasMostrados = if (soloDiasConViajes) diasConViajes else resumenDiario
            val diasTrabajados = diasConViajes.size
            val promedioDiario = if (diasTrabajados > 0) {
                diasConViajes.sumOf { it.montoLiquidoTotal } / diasTrabajados
            } else 0L
            val mejorDia = remember(diasConViajes) { diasConViajes.maxByOrNull { it.montoLiquidoTotal } }
            val maxDiaIngreso = (diasConViajes.maxOfOrNull { it.montoLiquidoTotal } ?: 1L).coerceAtLeast(1L)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Día a día · ${Formatters.nombreMes(mesSeleccionado.monthValue)} ${mesSeleccionado.year}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Métricas rápidas del mes diario
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatTile(
                            title = "Días trabajados",
                            value = diasTrabajados.toString(),
                            modifier = Modifier.weight(0.85f)
                        )
                        StatTile(
                            title = "Promedio / día",
                            value = Formatters.formatClp(promedioDiario),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = "Mejor día",
                            value = mejorDia?.let {
                                "${it.diaSemanaCorto} ${it.fecha.dayOfMonth}"
                            } ?: "-",
                            containerColor = if (mejorDia != null) AccentSoft else SurfaceSubtle,
                            titleColor = if (mejorDia != null) AccentBrand else TextSecondary,
                            valueColor = if (mejorDia != null) AccentBrand else TextPrimary,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    // Mini gráfico de ritmo diario del mes (1..último día)
                    if (diasConViajes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        DailyMonthMiniChart(
                            diasAsc = resumenDiario.reversed(),
                            maxIngreso = maxDiaIngreso
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Filtro: solo días con viajes vs todos los días del mes
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = soloDiasConViajes,
                            onClick = { soloDiasConViajes = true },
                            label = { Text("Con viajes ($diasTrabajados)", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SlateDark,
                                selectedLabelColor = Color.White,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = soloDiasConViajes,
                                borderColor = BorderSubtle
                            )
                        )
                        FilterChip(
                            selected = !soloDiasConViajes,
                            onClick = { soloDiasConViajes = false },
                            label = { Text("Todos los días (${resumenDiario.size})", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SlateDark,
                                selectedLabelColor = Color.White,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = !soloDiasConViajes,
                                borderColor = BorderSubtle
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (diasMostrados.isEmpty()) {
                        Text(
                            text = "Sin viajes registrados en ${Formatters.nombreMes(mesSeleccionado.monthValue)} ${mesSeleccionado.year}.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        diasMostrados.forEachIndexed { idx, dia ->
                            DiaResumenRowItem(
                                dia = dia,
                                maxIngreso = maxDiaIngreso,
                                esMejorDia = mejorDia != null && dia.fecha == mejorDia.fecha && dia.viajes > 0
                            )
                            if (idx < diasMostrados.lastIndex) {
                                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        // --- 4. TABLA VIAJES POR RUTA DEL MES ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Viajes por ruta (${Formatters.nombreMes(mesSeleccionado.monthValue)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceSubtle, RoundedCornerShape(8.dp))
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
                            Text("Destino", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                            if (ordenTabla == OrdenTabla.DESTINO_ASC || ordenTabla == OrdenTabla.DESTINO_DESC) {
                                Icon(
                                    imageVector = if (ordenTabla == OrdenTabla.DESTINO_ASC) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = TextPrimary,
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
                            Text("Viajes", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                            if (ordenTabla == OrdenTabla.CONTEO_ASC || ordenTabla == OrdenTabla.CONTEO_DESC) {
                                Icon(
                                    imageVector = if (ordenTabla == OrdenTabla.CONTEO_ASC) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "Líquido",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (viajesPorRutaOrdenados.isEmpty()) {
                        Text(
                            text = "Sin viajes en este mes.",
                            fontSize = 13.sp,
                            color = TextSecondary,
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
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(row.destino, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1.4f))
                                Text(
                                    row.conteo.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    Formatters.formatClp(row.ingreso),
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < viajesPorRutaOrdenados.lastIndex) {
                                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // --- 5. FILTROS PERSONALIZADOS (RUTA + RANGO DE FECHAS) ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                            Icon(Icons.Default.FilterList, contentDescription = null, tint = SlateDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Filtros por ruta y fecha",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Icon(
                            imageVector = if (filtrosAbiertos) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = TextSecondary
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
                                    text = { Text("Todas las rutas", color = TextPrimary) },
                                    onClick = {
                                        filtroRuta = ""
                                        filtroRutaExpanded = false
                                    }
                                )
                                rutas.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.ruta, color = TextPrimary) },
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
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = filtroDesde?.format(Formatters.displayDateSlashFormatter) ?: "Desde",
                                    fontSize = 12.sp,
                                    color = TextPrimary
                                )
                            }
                            OutlinedButton(
                                onClick = { pickFechaTarget = "hasta" },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = filtroHasta?.format(Formatters.displayDateSlashFormatter) ?: "Hasta",
                                    fontSize = 12.sp,
                                    color = TextPrimary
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
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) { Text("Limpiar") }

                            Button(
                                onClick = { viewModel.aplicarFiltro(filtroRuta, filtroDesde, filtroHasta) },
                                modifier = Modifier.weight(1.3f),
                                colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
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
                                color = SurfaceSubtle,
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
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Total (líq.): ${Formatters.formatClp(sumaIngreso)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = AccentBrand
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            if (resultadosFiltro.isEmpty()) {
                                Text(
                                    text = "No se encontraron viajes con ese filtro.",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                resultadosFiltro.forEachIndexed { i, row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(row.destino, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1.4f))
                                        Text(
                                            "${row.conteo} viaje(s)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                        Text(
                                            Formatters.formatClp(row.ingreso),
                                            fontSize = 13.sp,
                                            color = TextPrimary,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (i < resultadosFiltro.lastIndex) {
                                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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
                ) { Text("Aceptar", fontWeight = FontWeight.SemiBold) }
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
    containerColor: Color = SurfaceSubtle,
    titleColor: Color = TextSecondary,
    valueColor: Color = TextPrimary
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                color = titleColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        Text(label, fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MonthlyBarChart(
    puntos: List<PuntoGraficoMes>,
    mesSeleccionado: YearMonth,
    esAnual: Boolean,
    onSelectMes: (YearMonth) -> Unit
) {
    if (puntos.isEmpty()) return

    val maxIngreso = (puntos.maxOfOrNull { it.ingreso } ?: 1L).coerceAtLeast(1L)
    val maxViajes = (puntos.maxOfOrNull { it.viajes } ?: 1).coerceAtLeast(1)
    val scrollState = rememberScrollState()

    // Al cambiar a 1 año, desplazar automáticamente hacia los meses más recientes
    LaunchedEffect(esAnual, puntos.size) {
        if (esAnual) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    val rowModifier = if (esAnual) {
        Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    } else {
        Modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = if (esAnual) Arrangement.spacedBy(4.dp) else Arrangement.SpaceBetween
    ) {
        puntos.forEachIndexed { idx, p ->
            val seleccionado = p.yearMonth == mesSeleccionado
            val mostrarAnio = esAnual && (idx == 0 || p.yearMonth.monthValue == 1)
            val labelMes = if (mostrarAnio) {
                "${p.labelCorto} '${p.yearMonth.year % 100}"
            } else {
                p.labelCorto
            }

            val colMod = if (esAnual) {
                Modifier
                    .width(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (seleccionado) AccentSoft else Color.Transparent)
                    .clickable { onSelectMes(p.yearMonth) }
                    .padding(vertical = 4.dp)
            } else {
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (seleccionado) AccentSoft else Color.Transparent)
                    .clickable { onSelectMes(p.yearMonth) }
                    .padding(vertical = 4.dp)
            }

            Column(
                modifier = colMod,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (p.ingreso > 0) Formatters.formatCompactClp(p.ingreso) else "-",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AccentBrand,
                    maxLines = 1
                )
                Text(
                    text = if (p.viajes > 0) "${p.viajes}v" else " ",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BlueChart,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Par de barras verticales (Ingreso + Viajes)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    val barW = ((size.width - 4.dp.toPx()) / 2f).coerceIn(6.dp.toPx(), 18.dp.toPx())
                    val gap = 3.dp.toPx()
                    val centerX = size.width / 2f
                    val baseY = size.height

                    // Línea base
                    drawLine(
                        color = Color(0xFFD5DCE4),
                        start = Offset(0f, baseY),
                        end = Offset(size.width, baseY),
                        strokeWidth = 1.dp.toPx()
                    )

                    val ingresoH = (p.ingreso.toFloat() / maxIngreso.toFloat()) * (size.height - 4.dp.toPx())
                    if (ingresoH > 0f) {
                        drawRoundRect(
                            color = AccentBrand,
                            topLeft = Offset(centerX - barW - gap / 2f, baseY - ingresoH),
                            size = Size(barW, ingresoH),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }

                    val viajesH = (p.viajes.toFloat() / maxViajes.toFloat()) * (size.height - 4.dp.toPx())
                    if (viajesH > 0f) {
                        drawRoundRect(
                            color = BlueChart,
                            topLeft = Offset(centerX + gap / 2f, baseY - viajesH),
                            size = Size(barW, viajesH),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = labelMes,
                    fontSize = 11.sp,
                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (seleccionado) AccentBrand else TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DailyMonthMiniChart(
    diasAsc: List<DiaResumenUi>,
    maxIngreso: Long
) {
    if (diasAsc.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val count = diasAsc.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.65f).coerceAtLeast(2.dp.toPx())
            val baseY = size.height

            drawLine(
                color = Color(0xFFD5DCE4),
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 1.dp.toPx()
            )

            diasAsc.forEachIndexed { idx, d ->
                val x = idx * slotW + (slotW - barW) / 2f
                if (d.montoLiquidoTotal > 0L) {
                    val h = ((d.montoLiquidoTotal.toFloat() / maxIngreso.toFloat()) * (size.height - 4.dp.toPx()))
                        .coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        color = if (d.montoLiquidoTotal == maxIngreso) AccentBrand else SlateDark,
                        topLeft = Offset(x, baseY - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Día 1", fontSize = 10.sp, color = TextMuted)
            Text("Día ${diasAsc.size / 2}", fontSize = 10.sp, color = TextMuted)
            Text("Día ${diasAsc.last().fecha.dayOfMonth}", fontSize = 10.sp, color = TextMuted)
        }
    }
}

@Composable
private fun DiaResumenRowItem(
    dia: DiaResumenUi,
    maxIngreso: Long,
    esMejorDia: Boolean
) {
    val ratio = if (dia.montoLiquidoTotal > 0L) {
        (dia.montoLiquidoTotal.toFloat() / maxIngreso.toFloat()).coerceIn(0.04f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Día de semana + número
            Column(modifier = Modifier.width(68.dp)) {
                Text(
                    text = "${dia.diaSemanaCorto} ${dia.fecha.dayOfMonth.toString().padStart(2, '0')}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (dia.viajes > 0) TextPrimary else TextMuted
                )
            }

            // Viajes + barra visual + extras/peajes
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (dia.viajes > 0) "${dia.viajes} viaje(s)" else "Sin viajes",
                        fontSize = 12.sp,
                        fontWeight = if (dia.viajes > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (dia.viajes > 0) TextSecondary else TextMuted
                    )
                    if (esMejorDia) {
                        Surface(color = AccentSoft, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "Mejor",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentBrand,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (dia.montoExtras > 0L) {
                        Text(
                            text = "+Bono ${Formatters.formatClp(dia.montoExtras)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberBadge
                        )
                    }
                }
                if (dia.viajes > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SurfaceSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (esMejorDia) AccentBrand else SlateDark)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Monto líquido del día
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (dia.viajes > 0) Formatters.formatClp(dia.montoLiquidoTotal) else "-",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (esMejorDia) AccentBrand else if (dia.viajes > 0) TextPrimary else TextMuted
                )
                if (dia.montoPeajes > 0L) {
                    Text(
                        text = "Peaje ${Formatters.formatClp(dia.montoPeajes)}",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
