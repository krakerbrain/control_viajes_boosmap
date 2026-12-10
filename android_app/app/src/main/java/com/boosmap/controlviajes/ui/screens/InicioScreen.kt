package com.boosmap.controlviajes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.data.entity.ViajeListadoRow
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.PeriodoResumen
import com.boosmap.controlviajes.ui.components.MigrarCuentaWebDialog
import com.boosmap.controlviajes.ui.theme.AccentBrand
import com.boosmap.controlviajes.ui.theme.AmberBadge
import com.boosmap.controlviajes.ui.theme.AmberContainer
import com.boosmap.controlviajes.ui.theme.BorderSubtle
import com.boosmap.controlviajes.ui.theme.CardWhite
import com.boosmap.controlviajes.ui.theme.DeleteMuted
import com.boosmap.controlviajes.ui.theme.GreenAction
import com.boosmap.controlviajes.ui.theme.SlateDark
import com.boosmap.controlviajes.ui.theme.SurfaceSubtle
import com.boosmap.controlviajes.ui.theme.TextMuted
import com.boosmap.controlviajes.ui.theme.TextPrimary
import com.boosmap.controlviajes.ui.theme.TextSecondary
import com.boosmap.controlviajes.util.Formatters
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    viewModel: BoosterViewModel,
    snackbarHostState: SnackbarHostState,
    onIrARutas: () -> Unit,
    onIrAAjustes: () -> Unit
) {
    val periodo by viewModel.periodoSeleccionado.collectAsState()
    val resumen by viewModel.resumenPeriodo.collectAsState()
    val fechaRegistro by viewModel.fechaRegistro.collectAsState()
    val rutas by viewModel.rutas.collectAsState()
    val viajesMes by viewModel.viajesMesActual.collectAsState()
    val tasas by viewModel.tasasImpuesto.collectAsState()

    val scope = rememberCoroutineScope()
    val tasaActual = remember(tasas) { Formatters.tasaActual(tasas) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showMigrarWebDialog by remember { mutableStateOf(false) }
    var viajeParaDetalles by remember { mutableStateOf<ViajeListadoRow?>(null) }
    var viajeParaEliminar by remember { mutableStateOf<ViajeListadoRow?>(null) }

    val montoLiquido = resumen.montoLiquidoTotal
    val montoBruto = Formatters.liquidoABruto(montoLiquido.toDouble(), tasaActual.porcentaje)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- TARJETA RESUMEN (Semana / Hoy / Mes) ---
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PeriodoResumen.entries.forEach { item ->
                            val selected = item == periodo
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.seleccionarPeriodo(item) },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.weight(1f),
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

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricBox(
                            label = "Bruto",
                            value = Formatters.formatClp(montoBruto),
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            label = "Líquido",
                            value = Formatters.formatClp(montoLiquido),
                            highlight = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        MetricBox(
                            label = "Viajes",
                            value = resumen.totalViajes.toString(),
                            modifier = Modifier.weight(0.65f)
                        )
                    }

                    if (resumen.conteoExtras > 0 || resumen.conteoPeajes > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (resumen.conteoExtras > 0) {
                                Surface(
                                    color = AmberContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Incluye ${resumen.conteoExtras} bono(s): ${Formatters.formatClp(resumen.montoExtras)}",
                                        color = AmberBadge,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (resumen.conteoPeajes > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = SurfaceSubtle,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Peajes: ${Formatters.formatClp(resumen.montoPeajes)}",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- REGISTRO RÁPIDO DE VIAJE ---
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Registrar viaje",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        val esHoy = fechaRegistro == LocalDate.now()
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Cambiar fecha",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = (if (esHoy) "Hoy · " else "") +
                                    fechaRegistro.format(Formatters.displayDateSlashFormatter),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (rutas.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceSubtle, RoundedCornerShape(12.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Route,
                                contentDescription = null,
                                tint = SlateDark,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Comienza configurando tus rutas",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Si ya usabas la web, trae tu historial ahora (disponible solo durante la transición).",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { showMigrarWebDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Traer mis datos de la cuenta web")
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onIrAAjustes,
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restaurar respaldo (Google Drive)")
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    viewModel.crearRutasVina { count ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (count > 0) "Se crearon $count rutas de Viña del Mar"
                                                else "Las rutas de Viña ya existían"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) {
                                Text("¿Eres de Viña? Crear rutas automáticamente")
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = onIrARutas,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Configurar comunas manualmente", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rutas.chunked(3).forEach { fila ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    fila.forEach { ruta ->
                                        Surface(
                                            onClick = {
                                                viewModel.registrarViaje(ruta) { insertedId ->
                                                    scope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = "+1 ${ruta.ruta} (${Formatters.formatClp(ruta.costoRuta)})",
                                                            actionLabel = "Deshacer",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            viewModel.eliminarViaje(insertedId)
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            color = SurfaceSubtle,
                                            border = BorderStroke(1.dp, BorderSubtle)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = ruta.ruta,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = Formatters.formatClp(ruta.costoRuta),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AccentBrand,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - fila.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- ENCABEZADO ÚLTIMOS VIAJES DEL MES ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Viajes del mes (${viajesMes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Toca + para peaje o bono",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        if (viajesMes.isEmpty()) {
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = CardDefaults.outlinedCardColors(containerColor = CardWhite)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sin viajes registrados este mes",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(viajesMes, key = { it.id }) { viaje ->
                ViajeRowCard(
                    viaje = viaje,
                    onAbrirDetalles = { viajeParaDetalles = viaje },
                    onEliminar = { viajeParaEliminar = viaje }
                )
            }
        }
    }

    // --- DATE PICKER ---
    if (showDatePicker) {
        val hoyMillis = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val initialMillis = remember(fechaRegistro) {
            fechaRegistro.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= hoyMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val selected = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            viewModel.seleccionarFechaRegistro(selected)
                        }
                        showDatePicker = false
                    }
                ) { Text("Aceptar", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // --- DIALOG MIGRACIÓN DIRECTA DESDE WEB ---
    if (showMigrarWebDialog) {
        MigrarCuentaWebDialog(
            viewModel = viewModel,
            onDismiss = { showMigrarWebDialog = false },
            onSuccess = { msg ->
                showMigrarWebDialog = false
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    // --- DIALOG DETALLES (PEAJES Y BONOS/EXTRAS) ---
    viajeParaDetalles?.let { viaje ->
        DetallesViajeDialog(
            viaje = viaje,
            tasaActual = tasaActual,
            viewModel = viewModel,
            onDismiss = { viajeParaDetalles = null }
        )
    }

    // --- CONFIRMAR ELIMINACIÓN VIAJE ---
    viajeParaEliminar?.let { viaje ->
        AlertDialog(
            onDismissRequest = { viajeParaEliminar = null },
            title = { Text("Eliminar viaje", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Eliminar el viaje a ${viaje.destino} del ${Formatters.formatFechaDisplay(viaje.fecha)} " +
                        "(${Formatters.formatClp(viaje.monto)})?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.eliminarViaje(viaje.id)
                        viajeParaEliminar = null
                    }
                ) {
                    Text("Eliminar", color = AccentBrand, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viajeParaEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = if (highlight) 21.sp else 17.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) AccentBrand else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ViajeRowCard(
    viaje: ViajeListadoRow,
    onAbrirDetalles: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAbrirDetalles() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = viaje.destino,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val hora = Formatters.formatHoraDisplay(viaje.fecha)
                Text(
                    text = Formatters.formatFechaDisplay(viaje.fecha) + if (hora.isNotEmpty()) " · $hora" else "",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                if (viaje.tieneDetalles) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (viaje.conteoExtras > 0) {
                            Text(
                                text = "Bono +${Formatters.formatClp(viaje.totalExtras)}",
                                fontSize = 12.sp,
                                color = AmberBadge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (viaje.conteoPeajes > 0) {
                            Text(
                                text = "Peaje ${Formatters.formatClp(viaje.totalPeajes)}",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Text(
                text = Formatters.formatClp(viaje.monto),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            IconButton(onClick = onAbrirDetalles, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (viaje.tieneDetalles) Icons.Default.CheckCircle else Icons.Default.Add,
                    contentDescription = "Detalles del viaje",
                    tint = if (viaje.tieneDetalles) AmberBadge else GreenAction
                )
            }

            IconButton(onClick = onEliminar, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar viaje",
                    tint = DeleteMuted
                )
            }
        }
    }
}

@Composable
private fun DetallesViajeDialog(
    viaje: ViajeListadoRow,
    tasaActual: TasaImpuestoEntity,
    viewModel: BoosterViewModel,
    onDismiss: () -> Unit
) {
    val extras by viewModel.observeExtrasViaje(viaje.id).collectAsState(initial = emptyList())
    val peajes by viewModel.observePeajesViaje(viaje.id).collectAsState(initial = emptyList())

    var montoPeajeText by remember { mutableStateOf("") }
    var montoExtraText by remember { mutableStateOf("") }
    var extraEsBruto by remember { mutableStateOf(true) }

    val extraInputNum = montoExtraText.toIntOrNull() ?: 0
    val extraConvertido = if (extraInputNum > 0) {
        if (extraEsBruto) {
            Formatters.brutoALiquido(extraInputNum.toDouble(), tasaActual.porcentaje)
        } else {
            Formatters.liquidoABruto(extraInputNum.toDouble(), tasaActual.porcentaje)
        }
    } else 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Detalles del viaje", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    text = "${viaje.destino} · ${Formatters.formatFechaDisplay(viaje.fecha)}",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Agregar Peaje", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = montoPeajeText,
                        onValueChange = { montoPeajeText = it.filter(Char::isDigit) },
                        label = { Text("Monto peaje") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val monto = montoPeajeText.toIntOrNull() ?: 0
                            if (monto > 0) {
                                viewModel.agregarPeaje(viaje.id, monto)
                                montoPeajeText = ""
                            }
                        },
                        enabled = (montoPeajeText.toIntOrNull() ?: 0) > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar peaje")
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                Text("Agregar Bono o Extra", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = extraEsBruto,
                        onClick = { extraEsBruto = true },
                        label = { Text("Monto Bruto") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SlateDark,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = !extraEsBruto,
                        onClick = { extraEsBruto = false },
                        label = { Text("Monto Líquido") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SlateDark,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = montoExtraText,
                        onValueChange = { montoExtraText = it.filter(Char::isDigit) },
                        label = { Text(if (extraEsBruto) "Bono bruto" else "Bono líquido") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (extraInputNum > 0) {
                                val montoLiquidoAGuardar = if (extraEsBruto) extraConvertido else extraInputNum
                                viewModel.agregarExtra(viaje.id, montoLiquidoAGuardar)
                                montoExtraText = ""
                            }
                        },
                        enabled = extraInputNum > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar bono")
                    }
                }
                if (extraInputNum > 0) {
                    Text(
                        text = if (extraEsBruto) {
                            "Equivale a ${Formatters.formatClp(extraConvertido)} líquido (retención ${tasaActual.porcentaje}%)"
                        } else {
                            "Equivale a ${Formatters.formatClp(extraConvertido)} bruto (retención ${tasaActual.porcentaje}%)"
                        },
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                if (extras.isNotEmpty() || peajes.isNotEmpty()) {
                    HorizontalDivider(color = BorderSubtle)
                    Text("Registrados", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                    extras.forEach { extra ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bono/Extra · ${Formatters.formatClp(extra.monto)}", fontSize = 13.sp, color = TextPrimary)
                            IconButton(
                                onClick = { viewModel.eliminarExtra(extra.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar extra", tint = DeleteMuted)
                            }
                        }
                    }
                    peajes.forEach { peaje ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Peaje · ${Formatters.formatClp(peaje.monto)}", fontSize = 13.sp, color = TextPrimary)
                            IconButton(
                                onClick = { viewModel.eliminarPeaje(peaje.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar peaje", tint = DeleteMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar", fontWeight = FontWeight.SemiBold) }
        }
    )
}
