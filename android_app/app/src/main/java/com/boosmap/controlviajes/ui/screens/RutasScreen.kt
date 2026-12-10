package com.boosmap.controlviajes.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boosmap.controlviajes.data.RegionChile
import com.boosmap.controlviajes.data.entity.RutaEntity
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.theme.AccentBrand
import com.boosmap.controlviajes.ui.theme.BorderSubtle
import com.boosmap.controlviajes.ui.theme.CardWhite
import com.boosmap.controlviajes.ui.theme.DeleteMuted
import com.boosmap.controlviajes.ui.theme.SlateDark
import com.boosmap.controlviajes.ui.theme.SurfaceSubtle
import com.boosmap.controlviajes.ui.theme.TextPrimary
import com.boosmap.controlviajes.ui.theme.TextSecondary
import com.boosmap.controlviajes.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun RutasScreen(
    viewModel: BoosterViewModel,
    snackbarHostState: SnackbarHostState
) {
    val rutas by viewModel.rutas.collectAsState()
    val tasas by viewModel.tasasImpuesto.collectAsState()
    val tasaActual = remember(tasas) { Formatters.tasaActual(tasas) }

    var tabIndex by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = CardWhite,
            contentColor = TextPrimary
        ) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = {
                    Text(
                        "Mis Rutas (${rutas.size})",
                        fontWeight = if (tabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (tabIndex == 0) TextPrimary else TextSecondary
                    )
                }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = {
                    Text(
                        "Modificar Montos",
                        fontWeight = if (tabIndex == 1) FontWeight.Bold else FontWeight.Medium,
                        color = if (tabIndex == 1) TextPrimary else TextSecondary
                    )
                }
            )
        }

        when (tabIndex) {
            0 -> MisRutasTab(
                rutas = rutas,
                regiones = viewModel.regionesChile,
                tasaActual = tasaActual,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState
            )
            1 -> ModificarMontosTab(
                rutas = rutas,
                tasaActual = tasaActual,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MisRutasTab(
    rutas: List<RutaEntity>,
    regiones: List<RegionChile>,
    tasaActual: TasaImpuestoEntity,
    viewModel: BoosterViewModel,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()

    val regionValparaiso = remember(regiones) {
        regiones.find { it.clave == "6" || it.nombre.contains("Valpara", ignoreCase = true) }
    }

    // Minimizado automáticamente si ya existen rutas configuradas
    var formularioExpandido by remember { mutableStateOf(rutas.isEmpty()) }
    var estadoInicialAplicado by remember { mutableStateOf(false) }
    LaunchedEffect(rutas.isEmpty()) {
        if (!estadoInicialAplicado && rutas.isNotEmpty()) {
            formularioExpandido = false
            estadoInicialAplicado = true
        } else if (rutas.isEmpty()) {
            formularioExpandido = true
        }
    }

    var usarNombreLibre by remember { mutableStateOf(false) }
    var regionExpanded by remember { mutableStateOf(false) }
    var comunaExpanded by remember { mutableStateOf(false) }
    var regionSeleccionada by remember(regionValparaiso) { mutableStateOf(regionValparaiso) }
    var comunaSeleccionada by remember { mutableStateOf("") }
    var nombreLibre by remember { mutableStateOf("") }

    var noConoceBruto by remember { mutableStateOf(false) }
    var montoBrutoText by remember { mutableStateOf("") }
    var montoLiquidoText by remember { mutableStateOf("") }

    var rutaParaEliminar by remember { mutableStateOf<RutaEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (rutas.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceSubtle),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "¿Trabajas en Viña del Mar?",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Puedes precargar las 6 comunas principales con un toque y luego ajustar los montos si cambian.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                viewModel.crearRutasVina { count ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Se crearon $count rutas de Viña del Mar")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                        ) {
                            Text("Crear rutas de Viña automáticamente")
                        }
                    }
                }
            }
        }

        // --- FORMULARIO AGREGAR RUTA (COLAPSABLE, VALPARAÍSO POR DEFECTO) ---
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
                            .clickable { formularioExpandido = !formularioExpandido },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = SlateDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Agregar nueva ruta",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Icon(
                            imageVector = if (formularioExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (formularioExpandido) "Minimizar" else "Expandir",
                            tint = TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = formularioExpandido) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { usarNombreLibre = !usarNombreLibre },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (usarNombreLibre) "Elegir comuna de Chile" else "Escribir nombre libre",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AccentBrand
                                    )
                                }
                            }

                            if (!usarNombreLibre) {
                                ExposedDropdownMenuBox(
                                    expanded = regionExpanded,
                                    onExpandedChange = { regionExpanded = !regionExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = regionSeleccionada?.nombre ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Región") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpanded) },
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = regionExpanded,
                                        onDismissRequest = { regionExpanded = false }
                                    ) {
                                        regiones.forEach { reg ->
                                            DropdownMenuItem(
                                                text = { Text(reg.nombre, color = TextPrimary) },
                                                onClick = {
                                                    regionSeleccionada = reg
                                                    comunaSeleccionada = ""
                                                    regionExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                ExposedDropdownMenuBox(
                                    expanded = comunaExpanded,
                                    onExpandedChange = {
                                        if (regionSeleccionada != null) comunaExpanded = !comunaExpanded
                                    }
                                ) {
                                    OutlinedTextField(
                                        value = comunaSeleccionada,
                                        onValueChange = {},
                                        readOnly = true,
                                        enabled = regionSeleccionada != null,
                                        label = { Text("Comuna") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = comunaExpanded) },
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = comunaExpanded,
                                        onDismissRequest = { comunaExpanded = false }
                                    ) {
                                        regionSeleccionada?.comunas.orEmpty().forEach { com ->
                                            DropdownMenuItem(
                                                text = { Text(com, color = TextPrimary) },
                                                onClick = {
                                                    comunaSeleccionada = com
                                                    comunaExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = nombreLibre,
                                    onValueChange = { nombreLibre = it },
                                    label = { Text("Nombre de la ruta o sector") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = noConoceBruto,
                                    onCheckedChange = { checked ->
                                        noConoceBruto = checked
                                        montoBrutoText = ""
                                        montoLiquidoText = ""
                                    }
                                )
                                Text(
                                    text = "No conozco el monto bruto (ingresar líquido directo)",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = montoBrutoText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter(Char::isDigit)
                                        montoBrutoText = digits
                                        val bruto = digits.toDoubleOrNull()
                                        montoLiquidoText = if (bruto != null && bruto > 0) {
                                            Formatters.brutoALiquido(bruto, tasaActual.porcentaje).toString()
                                        } else ""
                                    },
                                    enabled = !noConoceBruto,
                                    label = { Text("Monto Bruto") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = montoLiquidoText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter(Char::isDigit)
                                        montoLiquidoText = digits
                                        val liq = digits.toDoubleOrNull()
                                        montoBrutoText = if (liq != null && liq > 0) {
                                            Formatters.liquidoABruto(liq, tasaActual.porcentaje).toString()
                                        } else ""
                                    },
                                    enabled = noConoceBruto,
                                    label = { Text("Monto Líquido") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = "Retención vigente (${tasaActual.anio}): ${tasaActual.porcentaje}%",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )

                            val destinoFinal = if (usarNombreLibre) nombreLibre.trim() else comunaSeleccionada.trim()
                            val costoFinal = montoLiquidoText.toIntOrNull() ?: 0

                            Button(
                                onClick = {
                                    viewModel.agregarRuta(destinoFinal, costoFinal) { res ->
                                        scope.launch {
                                            res.fold(
                                                onSuccess = {
                                                    comunaSeleccionada = ""
                                                    nombreLibre = ""
                                                    montoBrutoText = ""
                                                    montoLiquidoText = ""
                                                    formularioExpandido = false
                                                    snackbarHostState.showSnackbar("Ruta \"$destinoFinal\" agregada")
                                                },
                                                onFailure = { err ->
                                                    snackbarHostState.showSnackbar(err.message ?: "No se pudo agregar")
                                                }
                                            )
                                        }
                                    }
                                },
                                enabled = destinoFinal.isNotEmpty() && costoFinal > 0,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Agregar Ruta")
                            }
                        }
                    }
                }
            }
        }

        // --- LISTADO DE RUTAS ---
        if (rutas.isNotEmpty()) {
            item {
                Text(
                    text = "Rutas configuradas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            items(rutas, key = { it.id }) { ruta ->
                val brutoEst = Formatters.liquidoABruto(ruta.costoRuta.toDouble(), tasaActual.porcentaje)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ruta.ruta, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextPrimary)
                            Text(
                                text = "Líquido ${Formatters.formatClp(ruta.costoRuta)} · Bruto ${Formatters.formatClp(brutoEst)}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { rutaParaEliminar = ruta }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar ruta", tint = DeleteMuted)
                        }
                    }
                }
            }
        }
    }

    rutaParaEliminar?.let { ruta ->
        AlertDialog(
            onDismissRequest = { rutaParaEliminar = null },
            title = { Text("Eliminar ruta", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Eliminar la ruta \"${ruta.ruta}\"? Tus viajes ya registrados no se borrarán.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.eliminarRuta(ruta.id)
                        rutaParaEliminar = null
                    }
                ) { Text("Eliminar", color = AccentBrand, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { rutaParaEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ModificarMontosTab(
    rutas: List<RutaEntity>,
    tasaActual: TasaImpuestoEntity,
    viewModel: BoosterViewModel,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    var editarBruto by remember { mutableStateOf(true) }
    var actualizarMesActual by remember { mutableStateOf(false) }

    val liquidosEditados = remember { mutableStateMapOf<Long, String>() }
    val brutosEditados = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(rutas, tasaActual) {
        rutas.forEach { r ->
            if (r.id !in liquidosEditados) {
                liquidosEditados[r.id] = r.costoRuta.toString()
            }
            if (r.id !in brutosEditados) {
                brutosEditados[r.id] = Formatters.liquidoABruto(r.costoRuta.toDouble(), tasaActual.porcentaje).toString()
            }
        }
    }

    if (rutas.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Primero agrega rutas en la pestaña Mis Rutas.",
                color = TextSecondary
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Modo de edición (retención ${tasaActual.porcentaje}%)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = editarBruto,
                                onClick = { editarBruto = true },
                                label = { Text("Editar Bruto") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SlateDark,
                                    selectedLabelColor = Color.White
                                )
                            )
                            FilterChip(
                                selected = !editarBruto,
                                onClick = { editarBruto = false },
                                label = { Text("Editar Líquido") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SlateDark,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Actualizar viajes de este mes", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text(
                                    "Recalcula los viajes del mes actual con los nuevos valores",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = actualizarMesActual,
                                onCheckedChange = { actualizarMesActual = it }
                            )
                        }
                    }
                }
            }

            items(rutas, key = { it.id }) { ruta ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(ruta.ruta, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = brutosEditados[ruta.id] ?: "",
                                onValueChange = { raw ->
                                    val d = raw.filter(Char::isDigit)
                                    brutosEditados[ruta.id] = d
                                    val n = d.toDoubleOrNull()
                                    liquidosEditados[ruta.id] = if (n != null && n > 0) {
                                        Formatters.brutoALiquido(n, tasaActual.porcentaje).toString()
                                    } else ""
                                },
                                enabled = editarBruto,
                                label = { Text("Bruto") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = liquidosEditados[ruta.id] ?: "",
                                onValueChange = { raw ->
                                    val d = raw.filter(Char::isDigit)
                                    liquidosEditados[ruta.id] = d
                                    val n = d.toDoubleOrNull()
                                    brutosEditados[ruta.id] = if (n != null && n > 0) {
                                        Formatters.liquidoABruto(n, tasaActual.porcentaje).toString()
                                    } else ""
                                },
                                enabled = !editarBruto,
                                label = { Text("Líquido") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // --- BARRA FLOTANTE DE ACCIONES (RESTABLECER + GUARDAR) ---
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            shape = CircleShape,
            color = CardWhite,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        rutas.forEach { r ->
                            liquidosEditados[r.id] = r.costoRuta.toString()
                            brutosEditados[r.id] = Formatters.liquidoABruto(r.costoRuta.toDouble(), tasaActual.porcentaje).toString()
                        }
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restablecer", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val cambios = rutas.mapNotNull { r ->
                            val nuevoLiq = liquidosEditados[r.id]?.toIntOrNull()
                            if (nuevoLiq != null && nuevoLiq > 0 && (actualizarMesActual || nuevoLiq != r.costoRuta)) {
                                Triple(r.id, r.ruta, nuevoLiq)
                            } else null
                        }
                        if (cambios.isEmpty()) {
                            scope.launch {
                                snackbarHostState.showSnackbar("No hay cambios en los montos")
                            }
                        } else {
                            viewModel.actualizarMontosRutas(cambios, actualizarMesActual) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (actualizarMesActual) "Montos y viajes del mes actualizados"
                                        else "Montos de rutas actualizados"
                                    )
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
