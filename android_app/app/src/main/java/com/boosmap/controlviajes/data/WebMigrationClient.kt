package com.boosmap.controlviajes.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class WebMigrationResult(
    val nombreUsuario: String,
    val backup: ParsedBackup
)

object WebMigrationClient {

    const val MIGRATION_URL = "https://boosterapp.de/api_migrar.php"

    suspend fun descargarDatosCuenta(
        usuario: String,
        contrasenia: String,
        endpointUrl: String = MIGRATION_URL
    ): Result<WebMigrationResult> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val payload = JSONObject().apply {
                put("usuario", usuario.trim())
                put("contrasenia", contrasenia)
            }.toString()

            conn.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                val msg = runCatching {
                    JSONObject(body).optString("error", "")
                }.getOrDefault("").ifBlank {
                    when (status) {
                        401 -> "Usuario o contraseña incorrectos."
                        403 -> "Tu cuenta está inactiva."
                        404 -> "El servicio de migración ya no está disponible en el servidor."
                        else -> "El servidor respondió con error ($status)."
                    }
                }
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val root = JSONObject(body)
            if (!root.optBoolean("ok", true)) {
                val msg = root.optString("error", "No se pudieron obtener tus datos.")
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val parsed = BackupManager.parse(body).getOrElse { err ->
                return@withContext Result.failure(
                    IllegalStateException(err.message ?: "La respuesta del servidor no es válida.")
                )
            }

            val nombre = root.optString("usuario", usuario.trim())
            Result.success(WebMigrationResult(nombreUsuario = nombre, backup = parsed))
        } catch (_: IOException) {
            Result.failure(
                IOException(
                    "No se pudo conectar con el servidor. Revisa tu conexión a internet o usa la importación de respaldo local (.json)."
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Error inesperado al migrar datos."))
        } finally {
            conn?.disconnect()
        }
    }
}
