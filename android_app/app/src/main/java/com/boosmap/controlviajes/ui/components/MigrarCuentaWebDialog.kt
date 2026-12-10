package com.boosmap.controlviajes.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boosmap.controlviajes.data.WebMigrationResult
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.theme.AccentBrand
import com.boosmap.controlviajes.ui.theme.AmberBadge
import com.boosmap.controlviajes.ui.theme.AmberContainer
import com.boosmap.controlviajes.ui.theme.BorderSubtle
import com.boosmap.controlviajes.ui.theme.SlateDark
import com.boosmap.controlviajes.ui.theme.TextPrimary
import com.boosmap.controlviajes.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun MigrarCuentaWebDialog(
    viewModel: BoosterViewModel,
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val scope = rememberCoroutineScope()

    var usuario by remember { mutableStateOf("") }
    var contrasenia by remember { mutableStateOf("") }
    var verContrasenia by remember { mutableStateOf(false) }

    var cargando by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var descargado by remember { mutableStateOf<WebMigrationResult?>(null) }
    var reemplazarTodo by remember { mutableStateOf(true) }

    if (descargado == null) {
        AlertDialog(
            onDismissRequest = { if (!cargando) onDismiss() },
            icon = { Icon(Icons.Default.CloudDownload, contentDescription = null, tint = SlateDark) },
            title = { Text("Migrar desde cuenta web", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ingresa tu usuario (o correo) y contraseña de boosterapp.de para copiar tus rutas, viajes, bonos y peajes a este teléfono.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )

                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Disponible por tiempo limitado mientras la web siga activa. Luego respalda tus viajes en Google Drive desde Ajustes.",
                            fontSize = 11.sp,
                            color = AmberBadge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    OutlinedTextField(
                        value = usuario,
                        onValueChange = {
                            usuario = it
                            errorMsg = null
                        },
                        enabled = !cargando,
                        label = { Text("Usuario o correo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = contrasenia,
                        onValueChange = {
                            contrasenia = it
                            errorMsg = null
                        },
                        enabled = !cargando,
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = if (verContrasenia) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { verContrasenia = !verContrasenia }) {
                                Icon(
                                    imageVector = if (verContrasenia) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (verContrasenia) "Ocultar" else "Mostrar",
                                    tint = TextSecondary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMsg?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (usuario.isBlank() || contrasenia.isBlank()) {
                            errorMsg = "Completa tu usuario y contraseña."
                            return@Button
                        }
                        cargando = true
                        errorMsg = null
                        scope.launch {
                            val res = viewModel.descargarDesdeCuentaWeb(usuario, contrasenia)
                            cargando = false
                            res.fold(
                                onSuccess = { data -> descargado = data },
                                onFailure = { err -> errorMsg = err.message ?: "Error al descargar datos." }
                            )
                        }
                    },
                    enabled = !cargando && usuario.isNotBlank() && contrasenia.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Conectando...")
                    } else {
                        Text("Buscar mis datos")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss, enabled = !cargando) {
                    Text("Cancelar")
                }
            }
        )
    } else {
        val data = descargado!!
        val backup = data.backup

        AlertDialog(
            onDismissRequest = { if (!cargando) onDismiss() },
            title = { Text("¡Datos encontrados!", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cuenta: ${data.nombreUsuario}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentBrand
                    )
                    Text(
                        text = "• ${backup.rutas.size} rutas\n" +
                            "• ${backup.viajesConDetalles.size} viajes\n" +
                            "• ${backup.totalExtras} bonos/extras\n" +
                            "• ${backup.totalPeajes} peajes",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    HorizontalDivider(color = BorderSubtle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reemplazarTodo, onClick = { reemplazarTodo = true })
                        Column {
                            Text("Reemplazar todo (recomendado)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                            Text("Deja en este teléfono exactamente tu historial de la web.", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !reemplazarTodo, onClick = { reemplazarTodo = false })
                        Column {
                            Text("Combinar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                            Text("Suma estos registros sin borrar lo que ya anotaste aquí.", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                    errorMsg?.let { err ->
                        Text(text = err, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        cargando = true
                        viewModel.importarRespaldo(backup, reemplazarTodo) { res ->
                            cargando = false
                            res.fold(
                                onSuccess = {
                                    onSuccess(
                                        "Migración lista: ${backup.viajesConDetalles.size} viajes y ${backup.rutas.size} rutas guardados en tu teléfono"
                                    )
                                },
                                onFailure = { err ->
                                    errorMsg = "Error al guardar: ${err.message}"
                                }
                            )
                        }
                    },
                    enabled = !cargando,
                    colors = ButtonDefaults.buttonColors(containerColor = SlateDark)
                ) {
                    Text(if (cargando) "Guardando..." else "Importar a mi teléfono")
                }
            },
            dismissButton = {
                TextButton(onClick = { descargado = null }, enabled = !cargando) {
                    Text("Volver")
                }
            }
        )
    }
}
