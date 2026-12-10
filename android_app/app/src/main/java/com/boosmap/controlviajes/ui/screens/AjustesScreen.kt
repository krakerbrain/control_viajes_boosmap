package com.boosmap.controlviajes.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boosmap.controlviajes.BuildConfig
import com.boosmap.controlviajes.data.BackupManager
import com.boosmap.controlviajes.data.ParsedBackup
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.components.MigrarCuentaWebDialog
import com.boosmap.controlviajes.ui.theme.AmberBadge
import com.boosmap.controlviajes.ui.theme.AmberContainer
import com.boosmap.controlviajes.ui.theme.CrimsonPrimary
import com.boosmap.controlviajes.ui.theme.CrimsonSoft
import com.boosmap.controlviajes.ui.theme.GreenAction
import com.boosmap.controlviajes.ui.theme.GreenContainer
import com.boosmap.controlviajes.util.DriveBackupHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun AjustesScreen(
    viewModel: BoosterViewModel,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tasas by viewModel.tasasImpuesto.collectAsState()

    var ultimoRespaldo by remember { mutableStateOf(DriveBackupHelper.obtenerUltimoRespaldo(context)) }
    val tieneDrive = remember { DriveBackupHelper.tieneGoogleDriveInstalado(context) }

    var pendingRestore by remember { mutableStateOf<ParsedBackup?>(null) }
    var reemplazarTodo by remember { mutableStateOf(true) }
    var showMigrarWebDialog by remember { mutableStateOf(false) }

    var showTasaDialog by remember { mutableStateOf(false) }
    var editingTasa by remember { mutableStateOf<TasaImpuestoEntity?>(null) }

    // Launcher: Restaurar copia de seguridad (abre el selector de Android donde aparece Google Drive)
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                            it.readText()
                        } ?: error("No se pudo abrir el respaldo seleccionado.")
                        BackupManager.parse(content).getOrThrow()
                    }
                }
                parsed.fold(
                    onSuccess = { backup ->
                        reemplazarTodo = true
                        pendingRestore = backup
                    },
                    onFailure = { err ->
                        snackbarHostState.showSnackbar(err.message ?: "El archivo seleccionado no es un respaldo válido")
                    }
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- CARD 1: COPIA DE SEGURIDAD (GOOGLE DRIVE / RESTAURAR) ---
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = CrimsonPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Copia de seguridad",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Tus datos viven solo en este celular. Guarda una copia en tu Google Drive de vez en cuando para recuperar todo si cambias, pierdes o te roban el teléfono.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Estado último respaldo
                    Surface(
                        color = if (ultimoRespaldo != null) GreenContainer else AmberContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (ultimoRespaldo != null) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (ultimoRespaldo != null) GreenAction else AmberBadge,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (ultimoRespaldo != null) {
                                    "Último respaldo guardado: $ultimoRespaldo"
                                } else {
                                    "Aún no has guardado una copia en tu nube"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ultimoRespaldo != null) GreenAction else AmberBadge
                            )
                        }
                    }

                    // Botón principal: Guardar en Google Drive
                    Button(
                        onClick = {
                            scope.launch {
                                val res = runCatching {
                                    val json = viewModel.generarJsonRespaldo()
                                    val abrioDrive = DriveBackupHelper.guardarEnGoogleDrive(context, json)
                                    ultimoRespaldo = DriveBackupHelper.registrarRespaldoAhora(context)
                                    abrioDrive
                                }
                                res.onFailure { err ->
                                    snackbarHostState.showSnackbar("No se pudo generar el respaldo: ${err.message}")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (tieneDrive) "Guardar respaldo en Google Drive"
                            else "Guardar respaldo en la nube"
                        )
                    }

                    // Enviar por WhatsApp / Correo
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = runCatching {
                                    val json = viewModel.generarJsonRespaldo()
                                    DriveBackupHelper.compartirRespaldo(context, json)
                                    ultimoRespaldo = DriveBackupHelper.registrarRespaldoAhora(context)
                                }
                                res.onFailure { err ->
                                    snackbarHostState.showSnackbar("No se pudo compartir el respaldo: ${err.message}")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar copia por WhatsApp / Correo")
                    }

                    // Restaurar desde Google Drive o teléfono
                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restaurar respaldo (desde Drive o celular)")
                    }

                    Text(
                        text = "Tip: Android también respalda automáticamente tu base de datos si tienes activada la copia de seguridad de Google en el teléfono.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- CARD 2: TRAER DATOS DE LA WEB ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = CrimsonPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cuenta web anterior",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "¿Usabas la versión web? Trae tus rutas y viajes directo ingresando tu usuario y contraseña.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showMigrarWebDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Traer datos desde mi cuenta web")
                    }
                }
            }
        }

        // --- CARD 3: TASAS DE RETENCIÓN (ISLR / SII) ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Percent, contentDescription = null, tint = CrimsonPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Retención Boleta (SII)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = {
                                editingTasa = null
                                showTasaDialog = true
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Agregar año")
                        }
                    }

                    Text(
                        text = "Los viajes de diciembre usan automáticamente la tasa del año siguiente (ya que se pagan en enero). Puedes editar o agregar años futuros como 2029+.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    tasas.forEachIndexed { idx, tasa ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Año ${tasa.anio}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Retención ${tasa.porcentaje}% · Factor ${String.format("%.4f", tasa.factor)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingTasa = tasa
                                    showTasaDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar año")
                            }
                            if (tasas.size > 1) {
                                IconButton(onClick = { viewModel.eliminarTasaImpuesto(tasa.anio) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar año", tint = CrimsonPrimary)
                                }
                            }
                        }
                        if (idx < tasas.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        }
                    }
                }
            }
        }

        // --- CARD 4: ACERCA DE ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CrimsonSoft),
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = CrimsonPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Booster Viajes v${BuildConfig.VERSION_NAME}",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "100% offline y gratuita. Tu base de datos vive solo en tu dispositivo, sin cuentas ni servidores externos.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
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

    // --- DIALOG CONFIRMAR RESTAURACIÓN DE RESPALDO ---
    pendingRestore?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restaurar copia de seguridad", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (backup.exportedAt.isNotEmpty()) {
                        Text(
                            text = "Respaldo del ${backup.exportedAt.take(10)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "• ${backup.rutas.size} rutas\n" +
                            "• ${backup.viajesConDetalles.size} viajes\n" +
                            "• ${backup.totalExtras} bonos/extras\n" +
                            "• ${backup.totalPeajes} peajes",
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reemplazarTodo, onClick = { reemplazarTodo = true })
                        Column {
                            Text("Reemplazar todo (recomendado)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Deja el teléfono exactamente como estaba en este respaldo.", fontSize = 11.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !reemplazarTodo, onClick = { reemplazarTodo = false })
                        Column {
                            Text("Combinar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Agrega los viajes del respaldo sin borrar los actuales.", fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toRestore = backup
                        val replace = reemplazarTodo
                        pendingRestore = null
                        viewModel.importarRespaldo(toRestore, replace) { result ->
                            scope.launch {
                                result.fold(
                                    onSuccess = {
                                        snackbarHostState.showSnackbar(
                                            "Respaldo restaurado: ${toRestore.viajesConDetalles.size} viajes y ${toRestore.rutas.size} rutas"
                                        )
                                    },
                                    onFailure = { err ->
                                        snackbarHostState.showSnackbar("Error al restaurar: ${err.message}")
                                    }
                                )
                            }
                        }
                    }
                ) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Cancelar") }
            }
        )
    }

    // --- DIALOG AGREGAR / EDITAR TASA DE IMPUESTO ---
    if (showTasaDialog) {
        val sugerido = (tasas.maxOfOrNull { it.anio } ?: LocalDate.now().year) + 1
        var anioText by remember(editingTasa) { mutableStateOf((editingTasa?.anio ?: sugerido).toString()) }
        var porcText by remember(editingTasa) { mutableStateOf(editingTasa?.porcentaje?.toString() ?: "") }

        AlertDialog(
            onDismissRequest = { showTasaDialog = false },
            title = {
                Text(
                    if (editingTasa != null) "Editar retención ${editingTasa!!.anio}"
                    else "Agregar tasa de retención"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = anioText,
                        onValueChange = { anioText = it.filter(Char::isDigit).take(4) },
                        enabled = editingTasa == null,
                        label = { Text("Año (ej. 2029)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = porcText,
                        onValueChange = { raw ->
                            porcText = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Porcentaje % (ej. 17.0)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val anio = anioText.toIntOrNull()
                        val porc = porcText.toDoubleOrNull()
                        if (anio != null && anio in 2020..2100 && porc != null && porc in 0.0..60.0) {
                            viewModel.guardarTasaImpuesto(anio, porc)
                            showTasaDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Tasa $anio guardada ($porc%)")
                            }
                        }
                    }
                ) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showTasaDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
