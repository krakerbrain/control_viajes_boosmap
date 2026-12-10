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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.boosmap.controlviajes.ui.theme.AccentBrand
import com.boosmap.controlviajes.ui.theme.AmberBadge
import com.boosmap.controlviajes.ui.theme.AmberContainer
import com.boosmap.controlviajes.ui.theme.BorderSubtle
import com.boosmap.controlviajes.ui.theme.CardWhite
import com.boosmap.controlviajes.ui.theme.DeleteMuted
import com.boosmap.controlviajes.ui.theme.GreenAction
import com.boosmap.controlviajes.ui.theme.GreenContainer
import com.boosmap.controlviajes.ui.theme.SlateDark
import com.boosmap.controlviajes.ui.theme.SurfaceSubtle
import com.boosmap.controlviajes.ui.theme.TextPrimary
import com.boosmap.controlviajes.ui.theme.TextSecondary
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
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = SlateDark)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Copia de seguridad",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Text(
                        text = "Tus datos viven solo en este celular. Guarda una copia en tu Google Drive de vez en cuando para recuperar todo si cambias, pierdes o te roban el teléfono.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )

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
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (tieneDrive) "Guardar respaldo en Google Drive"
                            else "Guardar respaldo en la nube"
                        )
                    }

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
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar copia por WhatsApp / Correo")
                    }

                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restaurar respaldo (desde Drive o celular)")
                    }

                    Text(
                        text = "Además, Android respalda automáticamente tu base de datos en tu cuenta Google si tienes la copia de seguridad del teléfono activada.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // --- CARD 2: TRAER DATOS DE LA WEB (TEMPORAL) ---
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = SlateDark)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cuenta web anterior",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = AmberBadge,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Opción temporal de transición: estará disponible solo mientras el sitio web siga activo para cambiarte a Android. Después de traer tus datos, protege tu historial usando la Copia de seguridad en Google Drive.",
                                fontSize = 12.sp,
                                color = AmberBadge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showMigrarWebDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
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
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                            Icon(Icons.Default.Percent, contentDescription = null, tint = SlateDark)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Retención Boleta (SII)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        TextButton(
                            onClick = {
                                editingTasa = null
                                showTasaDialog = true
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AccentBrand, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Agregar año", color = AccentBrand, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Text(
                        text = "Los viajes de diciembre usan automáticamente la tasa del año siguiente (ya que se pagan en enero). Puedes editar o agregar años futuros como 2029+.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )

                    HorizontalDivider(color = BorderSubtle)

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
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Retención ${tasa.porcentaje}% · Factor ${String.format("%.4f", tasa.factor)}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingTasa = tasa
                                    showTasaDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar año", tint = TextSecondary)
                            }
                            if (tasas.size > 1) {
                                IconButton(onClick = { viewModel.eliminarTasaImpuesto(tasa.anio) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar año", tint = DeleteMuted)
                                }
                            }
                        }
                        if (idx < tasas.lastIndex) {
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        // --- CARD 4: ACERCA DE ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceSubtle),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = SlateDark,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Booster Viajes v${BuildConfig.VERSION_NAME}",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "100% offline y gratuita. Tu base de datos vive solo en tu dispositivo, sin cuentas ni servidores externos.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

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

    pendingRestore?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restaurar copia de seguridad", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (backup.exportedAt.isNotEmpty()) {
                        Text(
                            text = "Respaldo del ${backup.exportedAt.take(10)}",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "• ${backup.rutas.size} rutas\n" +
                            "• ${backup.viajesConDetalles.size} viajes\n" +
                            "• ${backup.totalExtras} bonos/extras\n" +
                            "• ${backup.totalPeajes} peajes",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    HorizontalDivider(color = BorderSubtle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reemplazarTodo, onClick = { reemplazarTodo = true })
                        Column {
                            Text("Reemplazar todo (recomendado)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                            Text("Deja el teléfono exactamente como estaba en este respaldo.", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !reemplazarTodo, onClick = { reemplazarTodo = false })
                        Column {
                            Text("Combinar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                            Text("Agrega los viajes del respaldo sin borrar los actuales.", fontSize = 12.sp, color = TextSecondary)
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                ) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Cancelar") }
            }
        )
    }

    if (showTasaDialog) {
        val sugerido = (tasas.maxOfOrNull { it.anio } ?: LocalDate.now().year) + 1
        var anioText by remember(editingTasa) { mutableStateOf((editingTasa?.anio ?: sugerido).toString()) }
        var porcText by remember(editingTasa) { mutableStateOf(editingTasa?.porcentaje?.toString() ?: "") }

        AlertDialog(
            onDismissRequest = { showTasaDialog = false },
            title = {
                Text(
                    if (editingTasa != null) "Editar retención ${editingTasa!!.anio}"
                    else "Agregar tasa de retención",
                    fontWeight = FontWeight.Bold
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
