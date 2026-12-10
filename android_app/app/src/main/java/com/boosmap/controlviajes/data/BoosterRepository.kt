package com.boosmap.controlviajes.data

import com.boosmap.controlviajes.data.dao.BoosterDao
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
import com.boosmap.controlviajes.util.Formatters
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

class BoosterRepository(
    private val dao: BoosterDao,
    private val assetLoader: AssetDataLoader
) {
    val rutas: Flow<List<RutaEntity>> = dao.observeRutas()
    val tasasImpuesto: Flow<List<TasaImpuestoEntity>> = dao.observeTasasImpuesto()
    val mesesDisponibles: Flow<List<MesAnioRow>> = dao.observeMesesDisponibles()

    val regionesChile: List<RegionChile> by lazy { assetLoader.loadRegiones() }

    fun observeViajesMes(yearMonth: YearMonth): Flow<List<ViajeListadoRow>> {
        return dao.observeViajesMes(yearMonth.format(Formatters.yearMonthFormatter))
    }

    fun observeResumenRango(desde: String, hasta: String): Flow<ResumenPeriodoRow> {
        return dao.observeResumenRango(desde, hasta)
    }

    fun observeExtrasViaje(idViaje: Long): Flow<List<ExtraEntity>> = dao.observeExtrasViaje(idViaje)

    fun observePeajesViaje(idViaje: Long): Flow<List<PeajeEntity>> = dao.observePeajesViaje(idViaje)

    fun observeViajesPorRutaMes(yearMonth: YearMonth): Flow<List<ViajesPorRutaRow>> {
        return dao.observeViajesPorRutaMes(yearMonth.format(Formatters.yearMonthFormatter))
    }

    fun observeResumenUltimosMeses(cantidadMeses: Int, hoy: YearMonth = YearMonth.now()): Flow<List<MesGraficoRow>> {
        val desde = hoy.minusMonths((cantidadMeses - 1).toLong()).format(Formatters.yearMonthFormatter)
        return dao.observeResumenUltimosMeses(desde)
    }

    fun observeResumenDiarioMes(yearMonth: YearMonth): Flow<List<ResumenDiarioRow>> {
        return dao.observeResumenDiarioMes(yearMonth.format(Formatters.yearMonthFormatter))
    }

    suspend fun registrarViaje(ruta: RutaEntity, fecha: LocalDate): Long {
        val fechaHora = Formatters.fechaHoraParaRegistro(fecha)
        return dao.insertViaje(
            ViajeEntity(
                destino = ruta.ruta,
                fecha = fechaHora,
                monto = ruta.costoRuta
            )
        )
    }

    suspend fun eliminarViaje(idViaje: Long) {
        dao.deleteViaje(idViaje)
    }

    suspend fun agregarExtra(idViaje: Long, montoLiquido: Int) {
        if (montoLiquido > 0) {
            dao.insertExtra(ExtraEntity(idViaje = idViaje, monto = montoLiquido))
        }
    }

    suspend fun eliminarExtra(id: Long) = dao.deleteExtra(id)

    suspend fun agregarPeaje(idViaje: Long, monto: Int) {
        if (monto > 0) {
            dao.insertPeaje(PeajeEntity(idViaje = idViaje, monto = monto))
        }
    }

    suspend fun eliminarPeaje(id: Long) = dao.deletePeaje(id)

    suspend fun agregarRuta(nombre: String, costoLiquido: Int): Result<Unit> {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) return Result.failure(IllegalArgumentException("Debes indicar una comuna o destino."))
        if (costoLiquido <= 0) return Result.failure(IllegalArgumentException("El monto debe ser mayor a 0."))
        if (dao.countRutaByName(limpio) > 0) {
            return Result.failure(IllegalStateException("La ruta \"$limpio\" ya está registrada."))
        }
        dao.insertRuta(RutaEntity(ruta = limpio, costoRuta = costoLiquido))
        return Result.success(Unit)
    }

    suspend fun crearRutasVina(): Int {
        val presets = assetLoader.loadRutasVina()
        val tasas = dao.getAllTasasSync().ifEmpty { AssetDataLoader.DEFAULT_TASAS }
        val tasaHoy = Formatters.tasaActual(tasas)
        var insertadas = 0
        for (p in presets) {
            if (dao.countRutaByName(p.comuna) == 0) {
                val costoLiquido = Formatters.brutoALiquido(p.montoBruto.toDouble(), tasaHoy.porcentaje)
                dao.insertRuta(RutaEntity(ruta = p.comuna, costoRuta = costoLiquido))
                insertadas++
            }
        }
        return insertadas
    }

    suspend fun eliminarRuta(idRuta: Long) = dao.deleteRuta(idRuta)

    suspend fun actualizarMontosRutas(
        cambios: List<Triple<Long, String, Int>>,
        actualizarMesActual: Boolean
    ) {
        val anioMesActual = YearMonth.now().format(Formatters.yearMonthFormatter)
        dao.actualizarMontosRutas(cambios, actualizarMesActual, anioMesActual)
    }

    suspend fun filtrarViajes(ruta: String, desde: LocalDate?, hasta: LocalDate?): List<ViajesPorRutaRow> {
        val desdeStr = desde?.let { "${it.format(Formatters.isoDateFormatter)} 00:00:00" } ?: ""
        val hastaStr = hasta?.let { "${it.format(Formatters.isoDateFormatter)} 23:59:59" } ?: ""
        return dao.filtrarViajes(ruta, desdeStr, hastaStr)
    }

    suspend fun guardarTasaImpuesto(anio: Int, porcentaje: Double) {
        dao.upsertTasaImpuesto(TasaImpuestoEntity(anio = anio, porcentaje = porcentaje))
    }

    suspend fun eliminarTasaImpuesto(anio: Int) {
        dao.deleteTasaImpuesto(anio)
    }

    suspend fun exportarBackupJson(): String {
        val rutas = dao.getAllRutasSync()
        val viajes = dao.getAllViajesSync()
        val extras = dao.getAllExtrasSync()
        val peajes = dao.getAllPeajesSync()
        val tasas = dao.getAllTasasSync()
        return BackupManager.serialize(rutas, viajes, extras, peajes, tasas)
    }

    suspend fun importarBackup(parsed: ParsedBackup, reemplazarTodo: Boolean) {
        dao.importarRespaldo(
            reemplazarTodo = reemplazarTodo,
            rutas = parsed.rutas,
            viajesConDetalles = parsed.viajesConDetalles,
            tasas = parsed.tasas
        )
    }
}
