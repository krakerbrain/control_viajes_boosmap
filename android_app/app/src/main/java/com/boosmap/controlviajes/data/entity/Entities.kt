package com.boosmap.controlviajes.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rutas",
    indices = [Index(value = ["ruta"], unique = true)]
)
data class RutaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruta: String,
    @ColumnInfo(name = "costo_ruta") val costoRuta: Int
)

@Entity(
    tableName = "viajes",
    indices = [Index(value = ["fecha"]), Index(value = ["destino"])]
)
data class ViajeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val destino: String,
    /** Formato ISO local: yyyy-MM-dd HH:mm:ss */
    val fecha: String,
    /** Monto líquido en CLP */
    val monto: Int
)

@Entity(
    tableName = "extras",
    foreignKeys = [
        ForeignKey(
            entity = ViajeEntity::class,
            parentColumns = ["id"],
            childColumns = ["id_viaje"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["id_viaje"])]
)
data class ExtraEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "id_viaje") val idViaje: Long,
    /** Monto líquido en CLP */
    val monto: Int
)

@Entity(
    tableName = "peajes",
    foreignKeys = [
        ForeignKey(
            entity = ViajeEntity::class,
            parentColumns = ["id"],
            childColumns = ["id_viaje"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["id_viaje"])]
)
data class PeajeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "id_viaje") val idViaje: Long,
    val monto: Int
)

@Entity(tableName = "tasas_impuesto")
data class TasaImpuestoEntity(
    @PrimaryKey val anio: Int,
    /** Porcentaje de retención (ej. 15.25 para 15.25%) */
    val porcentaje: Double
) {
    val factor: Double
        get() = (100.0 - porcentaje) / 100.0
}

// --- Proyecciones de lectura ---

data class ViajeListadoRow(
    val id: Long,
    val destino: String,
    val fecha: String,
    val monto: Int,
    @ColumnInfo(name = "conteo_extras") val conteoExtras: Int,
    @ColumnInfo(name = "conteo_peajes") val conteoPeajes: Int,
    @ColumnInfo(name = "total_extras") val totalExtras: Int,
    @ColumnInfo(name = "total_peajes") val totalPeajes: Int
) {
    val tieneDetalles: Boolean
        get() = conteoExtras > 0 || conteoPeajes > 0
}

data class ResumenPeriodoRow(
    @ColumnInfo(name = "total_viajes") val totalViajes: Int,
    @ColumnInfo(name = "monto_viajes") val montoViajes: Long,
    @ColumnInfo(name = "conteo_extras") val conteoExtras: Int,
    @ColumnInfo(name = "monto_extras") val montoExtras: Long,
    @ColumnInfo(name = "conteo_peajes") val conteoPeajes: Int,
    @ColumnInfo(name = "monto_peajes") val montoPeajes: Long
) {
    val montoLiquidoTotal: Long
        get() = montoViajes + montoExtras
}

data class MesAnioRow(
    val anio: Int,
    val mes: Int
)

data class ViajesPorRutaRow(
    val destino: String,
    val conteo: Int,
    val ingreso: Long
)

data class MesGraficoRow(
    @ColumnInfo(name = "anio_mes") val anioMes: String,
    val conteo: Int,
    val ingreso: Long
)

data class ResumenDiarioRow(
    @ColumnInfo(name = "fecha_dia") val fechaDia: String,
    val viajes: Int,
    @ColumnInfo(name = "monto_viajes") val montoViajes: Long,
    @ColumnInfo(name = "monto_extras") val montoExtras: Long,
    @ColumnInfo(name = "monto_peajes") val montoPeajes: Long
) {
    val montoLiquidoTotal: Long
        get() = montoViajes + montoExtras
}
