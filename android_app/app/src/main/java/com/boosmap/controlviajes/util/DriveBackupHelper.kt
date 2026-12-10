package com.boosmap.controlviajes.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object DriveBackupHelper {

    private const val PREFS_NAME = "booster_prefs"
    private const val KEY_ULTIMO_RESPALDO = "ultimo_respaldo"
    private const val GOOGLE_DRIVE_PACKAGE = "com.google.android.apps.docs"

    private val displayTimestampFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    fun obtenerUltimoRespaldo(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ULTIMO_RESPALDO, null)
    }

    fun registrarRespaldoAhora(context: Context): String {
        val ahora = LocalDateTime.now().format(displayTimestampFormatter)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ULTIMO_RESPALDO, ahora)
            .apply()
        return ahora
    }

    fun tieneGoogleDriveInstalado(context: Context): Boolean {
        val testIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            setPackage(GOOGLE_DRIVE_PACKAGE)
        }
        return testIntent.resolveActivity(context.packageManager) != null
    }

    private fun crearArchivoRespaldoUri(context: Context, jsonContent: String): Pair<Uri, String> {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        // Limpiar respaldos temporales anteriores
        dir.listFiles()?.forEach { it.delete() }

        val fecha = LocalDate.now().format(Formatters.isoDateFormatter)
        val fileName = "Respaldo_Booster_$fecha.json"
        val file = File(dir, fileName)
        file.writeText(jsonContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to fileName
    }

    /**
     * Abre directamente la pantalla "Guardar en Drive" de Google Drive si está instalado;
     * si no, abre el menú compartir del sistema para elegir nube o carpeta.
     * Retorna true si se abrió Google Drive directo, false si se usó el selector general.
     */
    fun guardarEnGoogleDrive(context: Context, jsonContent: String): Boolean {
        val (uri, fileName) = crearArchivoRespaldoUri(context, jsonContent)

        val driveIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, "Copia de seguridad de Booster Viajes ($fileName)")
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage(GOOGLE_DRIVE_PACKAGE)
        }

        return if (driveIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(driveIntent)
            true
        } else {
            lanzarCompartirGeneral(context, uri, fileName)
            false
        }
    }

    /**
     * Abre el menú compartir de Android (WhatsApp, Gmail, Drive, Telegram, etc.).
     */
    fun compartirRespaldo(context: Context, jsonContent: String) {
        val (uri, fileName) = crearArchivoRespaldoUri(context, jsonContent)
        lanzarCompartirGeneral(context, uri, fileName)
    }

    private fun lanzarCompartirGeneral(context: Context, uri: Uri, fileName: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, "Copia de seguridad de Booster Viajes ($fileName)")
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Guardar o enviar copia de seguridad").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
