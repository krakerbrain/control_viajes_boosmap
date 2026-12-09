package com.boosmap.controlviajes.data

import com.boosmap.controlviajes.data.entity.ExtraEntity
import com.boosmap.controlviajes.data.entity.PeajeEntity
import com.boosmap.controlviajes.data.entity.RutaEntity
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.data.entity.ViajeEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

data class ParsedBackup(
    val source: String,
    val exportedAt: String,
    val rutas: List<RutaEntity>,
    val viajesConDetalles: List<Triple<ViajeEntity, List<Int>, List<Int>>>,
    val tasas: List<TasaImpuestoEntity>
) {
    val totalExtras: Int get() = viajesConDetalles.sumOf { it.second.size }
    val totalPeajes: Int get() = viajesConDetalles.sumOf { it.third.size }
}

object BackupManager {

    const val FORMAT_NAME = "boosmap-backup"
    const val FORMAT_VERSION = 1

    fun serialize(
        rutas: List<RutaEntity>,
        viajes: List<ViajeEntity>,
        extras: List<ExtraEntity>,
        peajes: List<PeajeEntity>,
        tasas: List<TasaImpuestoEntity>
    ): String {
        val extrasByViaje = extras.groupBy { it.idViaje }
        val peajesByViaje = peajes.groupBy { it.idViaje }

        val root = JSONObject()
        root.put("format", FORMAT_NAME)
        root.put("version", FORMAT_VERSION)
        root.put("exportedAt", OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        root.put("source", "android")

        val rutasArr = JSONArray()
        for (r in rutas) {
            rutasArr.put(
                JSONObject().apply {
                    put("ruta", r.ruta)
                    put("costoRuta", r.costoRuta)
                }
            )
        }
        root.put("rutas", rutasArr)

        val viajesArr = JSONArray()
        for (v in viajes) {
            val extrasArr = JSONArray()
            extrasByViaje[v.id].orEmpty().forEach { extrasArr.put(it.monto) }

            val peajesArr = JSONArray()
            peajesByViaje[v.id].orEmpty().forEach { peajesArr.put(it.monto) }

            viajesArr.put(
                JSONObject().apply {
                    put("destino", v.destino)
                    put("fecha", v.fecha)
                    put("monto", v.monto)
                    put("extras", extrasArr)
                    put("peajes", peajesArr)
                }
            )
        }
        root.put("viajes", viajesArr)

        val tasasArr = JSONArray()
        for (t in tasas) {
            tasasArr.put(
                JSONObject().apply {
                    put("anio", t.anio)
                    put("porcentaje", t.porcentaje)
                }
            )
        }
        root.put("tasasImpuesto", tasasArr)

        return root.toString(2)
    }

    fun parse(jsonText: String): Result<ParsedBackup> {
        return runCatching {
            val root = JSONObject(jsonText)
            val format = root.optString("format", "")
            require(format == FORMAT_NAME) {
                "El archivo no es un respaldo válido de Booster Viajes."
            }

            val source = root.optString("source", "desconocido")
            val exportedAt = root.optString("exportedAt", "")

            val rutas = mutableListOf<RutaEntity>()
            val rutasArr = root.optJSONArray("rutas") ?: JSONArray()
            for (i in 0 until rutasArr.length()) {
                val obj = rutasArr.getJSONObject(i)
                val nombre = obj.optString("ruta", "").trim()
                val costo = obj.optInt("costoRuta", obj.optInt("costoruta", 0))
                if (nombre.isNotEmpty() && costo > 0) {
                    rutas.add(RutaEntity(ruta = nombre, costoRuta = costo))
                }
            }

            val viajesConDetalles = mutableListOf<Triple<ViajeEntity, List<Int>, List<Int>>>()
            val viajesArr = root.optJSONArray("viajes") ?: JSONArray()
            for (i in 0 until viajesArr.length()) {
                val obj = viajesArr.getJSONObject(i)
                val destino = obj.optString("destino", "").trim()
                val fecha = normalizarFecha(obj.optString("fecha", "").trim())
                val monto = obj.optInt("monto", 0)
                if (destino.isNotEmpty() && fecha.isNotEmpty()) {
                    val extras = mutableListOf<Int>()
                    val extrasArr = obj.optJSONArray("extras")
                    if (extrasArr != null) {
                        for (j in 0 until extrasArr.length()) {
                            val m = extrasArr.optInt(j, 0)
                            if (m > 0) extras.add(m)
                        }
                    }

                    val peajes = mutableListOf<Int>()
                    val peajesArr = obj.optJSONArray("peajes")
                    if (peajesArr != null) {
                        for (j in 0 until peajesArr.length()) {
                            val m = peajesArr.optInt(j, 0)
                            if (m > 0) peajes.add(m)
                        }
                    }

                    viajesConDetalles.add(
                        Triple(
                            ViajeEntity(destino = destino, fecha = fecha, monto = monto),
                            extras,
                            peajes
                        )
                    )
                }
            }

            val tasas = mutableListOf<TasaImpuestoEntity>()
            val tasasArr = root.optJSONArray("tasasImpuesto")
            if (tasasArr != null) {
                for (i in 0 until tasasArr.length()) {
                    val obj = tasasArr.getJSONObject(i)
                    val anio = obj.optInt("anio", 0)
                    val porcentaje = obj.optDouble("porcentaje", -1.0)
                    if (anio in 2000..2100 && porcentaje in 0.0..99.0) {
                        tasas.add(TasaImpuestoEntity(anio = anio, porcentaje = porcentaje))
                    }
                }
            }

            ParsedBackup(
                source = source,
                exportedAt = exportedAt,
                rutas = rutas,
                viajesConDetalles = viajesConDetalles,
                tasas = tasas
            )
        }
    }

    private fun normalizarFecha(raw: String): String {
        return when {
            raw.length >= 19 -> raw.substring(0, 19).replace('T', ' ')
            raw.length == 10 -> "$raw 12:00:00"
            else -> raw
        }
    }
}
