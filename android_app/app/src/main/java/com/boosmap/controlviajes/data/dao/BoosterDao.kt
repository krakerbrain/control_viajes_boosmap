package com.boosmap.controlviajes.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.boosmap.controlviajes.data.entity.ExtraEntity
import com.boosmap.controlviajes.data.entity.MesAnioRow
import com.boosmap.controlviajes.data.entity.MesGraficoRow
import com.boosmap.controlviajes.data.entity.PeajeEntity
import com.boosmap.controlviajes.data.entity.ResumenDiarioRow
import com.boosmap.controlviajes.data.entity.ResumenPeriodoRow
import com.boosmap.controlviajes.data.entity.RutaEntity
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.data.entity.ViajeEntity
import com.boosmap.controlviajes.data.entity.ViajeListadoRow
import com.boosmap.controlviajes.data.entity.ViajesPorRutaRow
import kotlinx.coroutines.flow.Flow

@Dao
interface BoosterDao {

    // ---- RUTAS ----

    @Query("SELECT * FROM rutas ORDER BY ruta COLLATE NOCASE ASC")
    fun observeRutas(): Flow<List<RutaEntity>>

    @Query("SELECT * FROM rutas ORDER BY id ASC")
    suspend fun getAllRutasSync(): List<RutaEntity>

    @Query("SELECT COUNT(*) FROM rutas WHERE LOWER(ruta) = LOWER(:nombre)")
    suspend fun countRutaByName(nombre: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRuta(ruta: RutaEntity): Long

    @Query("UPDATE rutas SET costo_ruta = :nuevoCosto WHERE id = :idRuta")
    suspend fun updateCostoRuta(idRuta: Long, nuevoCosto: Int)

    @Query("DELETE FROM rutas WHERE id = :idRuta")
    suspend fun deleteRuta(idRuta: Long)

    @Query("DELETE FROM rutas")
    suspend fun deleteAllRutas()

    @Query(
        """
        UPDATE viajes
        SET monto = :nuevoMonto
        WHERE destino = :destino
          AND substr(fecha, 1, 7) = :anioMes
        """
    )
    suspend fun updateViajesMesByDestino(destino: String, nuevoMonto: Int, anioMes: String)

    @Transaction
    suspend fun actualizarMontosRutas(
        cambios: List<Triple<Long, String, Int>>,
        actualizarMesActual: Boolean,
        anioMesActual: String
    ) {
        for ((idRuta, destino, nuevoCosto) in cambios) {
            updateCostoRuta(idRuta, nuevoCosto)
            if (actualizarMesActual) {
                updateViajesMesByDestino(destino, nuevoCosto, anioMesActual)
            }
        }
    }

    // ---- VIAJES ----

    @Insert
    suspend fun insertViaje(viaje: ViajeEntity): Long

    @Query("DELETE FROM viajes WHERE id = :idViaje")
    suspend fun deleteViaje(idViaje: Long)

    @Query("DELETE FROM viajes")
    suspend fun deleteAllViajes()

    @Query("SELECT * FROM viajes ORDER BY fecha ASC, id ASC")
    suspend fun getAllViajesSync(): List<ViajeEntity>

    @Query(
        """
        SELECT v.id, v.destino, v.fecha, v.monto,
               (SELECT COUNT(*) FROM extras e WHERE e.id_viaje = v.id) AS conteo_extras,
               (SELECT COUNT(*) FROM peajes p WHERE p.id_viaje = v.id) AS conteo_peajes,
               COALESCE((SELECT SUM(e.monto) FROM extras e WHERE e.id_viaje = v.id), 0) AS total_extras,
               COALESCE((SELECT SUM(p.monto) FROM peajes p WHERE p.id_viaje = v.id), 0) AS total_peajes
        FROM viajes v
        WHERE substr(v.fecha, 1, 7) = :anioMes
        ORDER BY v.fecha DESC, v.id DESC
        """
    )
    fun observeViajesMes(anioMes: String): Flow<List<ViajeListadoRow>>

    @Query(
        """
        SELECT
            COUNT(v.id) AS total_viajes,
            COALESCE(SUM(v.monto), 0) AS monto_viajes,
            COALESCE((SELECT COUNT(*) FROM extras e WHERE e.id_viaje IN (
                SELECT v2.id FROM viajes v2 WHERE v2.fecha >= :desde AND v2.fecha <= :hasta
            )), 0) AS conteo_extras,
            COALESCE((SELECT SUM(e.monto) FROM extras e WHERE e.id_viaje IN (
                SELECT v2.id FROM viajes v2 WHERE v2.fecha >= :desde AND v2.fecha <= :hasta
            )), 0) AS monto_extras,
            COALESCE((SELECT COUNT(*) FROM peajes p WHERE p.id_viaje IN (
                SELECT v2.id FROM viajes v2 WHERE v2.fecha >= :desde AND v2.fecha <= :hasta
            )), 0) AS conteo_peajes,
            COALESCE((SELECT SUM(p.monto) FROM peajes p WHERE p.id_viaje IN (
                SELECT v2.id FROM viajes v2 WHERE v2.fecha >= :desde AND v2.fecha <= :hasta
            )), 0) AS monto_peajes
        FROM viajes v
        WHERE v.fecha >= :desde AND v.fecha <= :hasta
        """
    )
    fun observeResumenRango(desde: String, hasta: String): Flow<ResumenPeriodoRow>

    // ---- EXTRAS Y PEAJES ----

    @Query("SELECT * FROM extras WHERE id_viaje = :idViaje ORDER BY id ASC")
    fun observeExtrasViaje(idViaje: Long): Flow<List<ExtraEntity>>

    @Query("SELECT * FROM peajes WHERE id_viaje = :idViaje ORDER BY id ASC")
    fun observePeajesViaje(idViaje: Long): Flow<List<PeajeEntity>>

    @Query("SELECT * FROM extras ORDER BY id ASC")
    suspend fun getAllExtrasSync(): List<ExtraEntity>

    @Query("SELECT * FROM peajes ORDER BY id ASC")
    suspend fun getAllPeajesSync(): List<PeajeEntity>

    @Insert
    suspend fun insertExtra(extra: ExtraEntity): Long

    @Insert
    suspend fun insertPeaje(peaje: PeajeEntity): Long

    @Query("DELETE FROM extras WHERE id = :id")
    suspend fun deleteExtra(id: Long)

    @Query("DELETE FROM peajes WHERE id = :id")
    suspend fun deletePeaje(id: Long)

    // ---- ESTADÍSTICAS Y FILTROS ----

    @Query(
        """
        SELECT DISTINCT
            CAST(substr(fecha, 1, 4) AS INTEGER) AS anio,
            CAST(substr(fecha, 6, 2) AS INTEGER) AS mes
        FROM viajes
        ORDER BY anio DESC, mes DESC
        """
    )
    fun observeMesesDisponibles(): Flow<List<MesAnioRow>>

    @Query(
        """
        SELECT destino, COUNT(*) AS conteo, COALESCE(SUM(monto), 0) AS ingreso
        FROM viajes
        WHERE substr(fecha, 1, 7) = :anioMes
        GROUP BY destino
        ORDER BY destino COLLATE NOCASE ASC
        """
    )
    fun observeViajesPorRutaMes(anioMes: String): Flow<List<ViajesPorRutaRow>>

    @Query(
        """
        SELECT
            substr(v.fecha, 1, 7) AS anio_mes,
            COUNT(v.id) AS conteo,
            COALESCE(SUM(v.monto), 0) + COALESCE((
                SELECT SUM(e.monto) FROM extras e
                WHERE e.id_viaje IN (
                    SELECT v2.id FROM viajes v2 WHERE substr(v2.fecha, 1, 7) = substr(v.fecha, 1, 7)
                )
            ), 0) AS ingreso
        FROM viajes v
        WHERE substr(v.fecha, 1, 7) >= :desdeAnioMes
        GROUP BY substr(v.fecha, 1, 7)
        ORDER BY anio_mes ASC
        """
    )
    fun observeResumenUltimosMeses(desdeAnioMes: String): Flow<List<MesGraficoRow>>

    @Query(
        """
        SELECT
            substr(v.fecha, 1, 10) AS fecha_dia,
            COUNT(v.id) AS viajes,
            COALESCE(SUM(v.monto), 0) AS monto_viajes,
            COALESCE((
                SELECT SUM(e.monto) FROM extras e
                WHERE e.id_viaje IN (
                    SELECT v2.id FROM viajes v2 WHERE substr(v2.fecha, 1, 10) = substr(v.fecha, 1, 10)
                )
            ), 0) AS monto_extras,
            COALESCE((
                SELECT SUM(p.monto) FROM peajes p
                WHERE p.id_viaje IN (
                    SELECT v2.id FROM viajes v2 WHERE substr(v2.fecha, 1, 10) = substr(v.fecha, 1, 10)
                )
            ), 0) AS monto_peajes
        FROM viajes v
        WHERE substr(v.fecha, 1, 7) = :anioMes
        GROUP BY substr(v.fecha, 1, 10)
        ORDER BY fecha_dia DESC
        """
    )
    fun observeResumenDiarioMes(anioMes: String): Flow<List<ResumenDiarioRow>>

    @Query(
        """
        SELECT destino, COUNT(*) AS conteo, COALESCE(SUM(monto), 0) AS ingreso
        FROM viajes
        WHERE (:ruta = '' OR destino = :ruta)
          AND (:desde = '' OR fecha >= :desde)
          AND (:hasta = '' OR fecha <= :hasta)
        GROUP BY destino
        ORDER BY conteo DESC, destino COLLATE NOCASE ASC
        """
    )
    suspend fun filtrarViajes(ruta: String, desde: String, hasta: String): List<ViajesPorRutaRow>

    // ---- TASAS DE IMPUESTO ----

    @Query("SELECT * FROM tasas_impuesto ORDER BY anio ASC")
    fun observeTasasImpuesto(): Flow<List<TasaImpuestoEntity>>

    @Query("SELECT * FROM tasas_impuesto ORDER BY anio ASC")
    suspend fun getAllTasasSync(): List<TasaImpuestoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasaImpuesto(tasa: TasaImpuestoEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTasasIgnore(tasas: List<TasaImpuestoEntity>)

    @Query("DELETE FROM tasas_impuesto WHERE anio = :anio")
    suspend fun deleteTasaImpuesto(anio: Int)

    // ---- IMPORTACIÓN TRANSACCIONAL ----

    @Transaction
    suspend fun importarRespaldo(
        reemplazarTodo: Boolean,
        rutas: List<RutaEntity>,
        viajesConDetalles: List<Triple<ViajeEntity, List<Int>, List<Int>>>,
        tasas: List<TasaImpuestoEntity>
    ) {
        if (reemplazarTodo) {
            // Al borrar viajes, extras y peajes se borran por ON DELETE CASCADE
            deleteAllViajes()
            deleteAllRutas()
        }

        for (r in rutas) {
            if (countRutaByName(r.ruta) == 0) {
                insertRuta(r)
            }
        }

        for ((viaje, extras, peajes) in viajesConDetalles) {
            val newViajeId = insertViaje(viaje)
            for (montoExtra in extras) {
                if (montoExtra > 0) {
                    insertExtra(ExtraEntity(idViaje = newViajeId, monto = montoExtra))
                }
            }
            for (montoPeaje in peajes) {
                if (montoPeaje > 0) {
                    insertPeaje(PeajeEntity(idViaje = newViajeId, monto = montoPeaje))
                }
            }
        }

        if (tasas.isNotEmpty()) {
            for (t in tasas) {
                upsertTasaImpuesto(t)
            }
        }
    }
}
