package com.boosmap.controlviajes.data

import android.content.Context
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import org.json.JSONArray
import org.json.JSONObject

data class RegionChile(
    val clave: String,
    val nombre: String,
    val comunas: List<String>
)

data class RutaPreset(
    val comuna: String,
    val montoBruto: Int
)

class AssetDataLoader(private val context: Context) {

    fun loadRegiones(): List<RegionChile> {
        return try {
            val raw = context.assets.open("comunas-regiones.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("regiones")
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val comunasArr = obj.getJSONArray("comunas")
                    val comunas = buildList {
                        for (j in 0 until comunasArr.length()) {
                            add(comunasArr.getString(j))
                        }
                    }
                    add(
                        RegionChile(
                            clave = obj.getString("clave"),
                            nombre = obj.getString("region"),
                            comunas = comunas
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadRutasVina(): List<RutaPreset> {
        return try {
            val raw = context.assets.open("ruta-vina.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        RutaPreset(
                            comuna = obj.getString("comuna"),
                            montoBruto = obj.getInt("monto-bruto")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadDefaultTasas(): List<TasaImpuestoEntity> {
        return try {
            val raw = context.assets.open("islr.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        TasaImpuestoEntity(
                            anio = obj.getInt("anio"),
                            porcentaje = obj.getDouble("impuesto")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            DEFAULT_TASAS
        }
    }

    companion object {
        val DEFAULT_TASAS = listOf(
            TasaImpuestoEntity(2022, 12.25),
            TasaImpuestoEntity(2023, 13.0),
            TasaImpuestoEntity(2024, 13.75),
            TasaImpuestoEntity(2025, 14.5),
            TasaImpuestoEntity(2026, 15.25),
            TasaImpuestoEntity(2027, 16.0),
            TasaImpuestoEntity(2028, 17.0)
        )
    }
}
