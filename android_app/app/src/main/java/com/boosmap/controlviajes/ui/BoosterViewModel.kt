package com.boosmap.controlviajes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.boosmap.controlviajes.data.BoosterRepository
import com.boosmap.controlviajes.data.ParsedBackup
import com.boosmap.controlviajes.data.RegionChile
import com.boosmap.controlviajes.data.WebMigrationClient
import com.boosmap.controlviajes.data.WebMigrationResult
import com.boosmap.controlviajes.data.entity.ExtraEntity
import com.boosmap.controlviajes.data.entity.MesAnioRow
import com.boosmap.controlviajes.data.entity.MesGraficoRow
import com.boosmap.controlviajes.data.entity.PeajeEntity
import com.boosmap.controlviajes.data.entity.ResumenPeriodoRow
import com.boosmap.controlviajes.data.entity.RutaEntity
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.data.entity.ViajeListadoRow
import com.boosmap.controlviajes.data.entity.ViajesPorRutaRow
import com.boosmap.controlviajes.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class PeriodoResumen(val label: String) {
    SEMANA("Semana"),
    HOY("Hoy"),
    MES("Mes")
}

data class PuntoGraficoMes(
    val yearMonth: YearMonth,
    val labelCorto: String,
    val viajes: Int,
    val ingreso: Long
)

data class DiaResumenUi(
    val fecha: LocalDate,
    val diaSemanaCorto: String,
    val viajes: Int,
    val montoViajes: Long,
    val montoExtras: Long,
    val montoPeajes: Long
) {
    val montoLiquidoTotal: Long get() = montoViajes + montoExtras
}

@OptIn(ExperimentalCoroutinesApi::class)
class BoosterViewModel(private val repo: BoosterRepository) : ViewModel() {

    val regionesChile: List<RegionChile> = repo.regionesChile

    val rutas: StateFlow<List<RutaEntity>> = repo.rutas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasasImpuesto: StateFlow<List<TasaImpuestoEntity>> = repo.tasasImpuesto
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- INICIO ---

    private val _periodoSeleccionado = MutableStateFlow(PeriodoResumen.HOY)
    val periodoSeleccionado: StateFlow<PeriodoResumen> = _periodoSeleccionado.asStateFlow()

    private val _fechaRegistro = MutableStateFlow(LocalDate.now())
    val fechaRegistro: StateFlow<LocalDate> = _fechaRegistro.asStateFlow()

    val resumenPeriodo: StateFlow<ResumenPeriodoRow> = _periodoSeleccionado
        .flatMapLatest { periodo ->
            val (desde, hasta) = when (periodo) {
                PeriodoResumen.HOY -> Formatters.rangoHoy()
                PeriodoResumen.SEMANA -> Formatters.rangoSemana()
                PeriodoResumen.MES -> Formatters.rangoMes()
            }
            repo.observeResumenRango(desde, hasta)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ResumenPeriodoRow(0, 0, 0, 0, 0, 0)
        )

    val viajesMesActual: StateFlow<List<ViajeListadoRow>> = repo
        .observeViajesMes(YearMonth.now())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun seleccionarPeriodo(periodo: PeriodoResumen) {
        _periodoSeleccionado.value = periodo
    }

    fun seleccionarFechaRegistro(fecha: LocalDate) {
        val hoy = LocalDate.now()
        _fechaRegistro.value = if (fecha.isAfter(hoy)) hoy else fecha
    }

    fun registrarViaje(ruta: RutaEntity, onInserted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.registrarViaje(ruta, _fechaRegistro.value)
            onInserted(id)
        }
    }

    fun eliminarViaje(idViaje: Long) {
        viewModelScope.launch { repo.eliminarViaje(idViaje) }
    }

    fun observeExtrasViaje(idViaje: Long): Flow<List<ExtraEntity>> = repo.observeExtrasViaje(idViaje)
    fun observePeajesViaje(idViaje: Long): Flow<List<PeajeEntity>> = repo.observePeajesViaje(idViaje)

    fun agregarExtra(idViaje: Long, montoLiquido: Int) {
        viewModelScope.launch { repo.agregarExtra(idViaje, montoLiquido) }
    }

    fun eliminarExtra(id: Long) {
        viewModelScope.launch { repo.eliminarExtra(id) }
    }

    fun agregarPeaje(idViaje: Long, monto: Int) {
        viewModelScope.launch { repo.agregarPeaje(idViaje, monto) }
    }

    fun eliminarPeaje(id: Long) {
        viewModelScope.launch { repo.eliminarPeaje(id) }
    }

    // --- RUTAS ---

    fun agregarRuta(nombre: String, costoLiquido: Int, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repo.agregarRuta(nombre, costoLiquido)
            onResult(res)
        }
    }

    fun crearRutasVina(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repo.crearRutasVina()
            onDone(count)
        }
    }

    fun eliminarRuta(idRuta: Long) {
        viewModelScope.launch { repo.eliminarRuta(idRuta) }
    }

    fun actualizarMontosRutas(
        cambios: List<Triple<Long, String, Int>>,
        actualizarMesActual: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repo.actualizarMontosRutas(cambios, actualizarMesActual)
            onDone()
        }
    }

    // --- ESTADÍSTICAS Y FILTROS ---

    private val _mesEstadisticas = MutableStateFlow(YearMonth.now())
    val mesEstadisticas: StateFlow<YearMonth> = _mesEstadisticas.asStateFlow()

    val mesesDisponibles: StateFlow<List<YearMonth>> = repo.mesesDisponibles
        .map { rows ->
            val lista = rows.mapNotNull {
                runCatching { YearMonth.of(it.anio, it.mes) }.getOrNull()
            }.toMutableList()
            val actual = YearMonth.now()
            if (actual !in lista) {
                lista.add(0, actual)
            }
            lista.distinct().sortedDescending()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(YearMonth.now()))

    val resumenMesEstadisticas: StateFlow<ResumenPeriodoRow> = _mesEstadisticas
        .flatMapLatest { ym ->
            val (desde, hasta) = Formatters.rangoMes(ym)
            repo.observeResumenRango(desde, hasta)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ResumenPeriodoRow(0, 0, 0, 0, 0, 0)
        )

    val viajesPorRutaMes: StateFlow<List<ViajesPorRutaRow>> = _mesEstadisticas
        .flatMapLatest { ym -> repo.observeViajesPorRutaMes(ym) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ultimos12Meses: StateFlow<List<PuntoGraficoMes>> = repo
        .observeResumenUltimosMeses(12)
        .map { rows ->
            val byKey: Map<String, MesGraficoRow> = rows.associateBy { it.anioMes }
            val ahora = YearMonth.now()
            (11 downTo 0).map { offset ->
                val ym = ahora.minusMonths(offset.toLong())
                val key = ym.format(Formatters.yearMonthFormatter)
                val row = byKey[key]
                PuntoGraficoMes(
                    yearMonth = ym,
                    labelCorto = Formatters.nombreMesCorto(ym.monthValue),
                    viajes = row?.conteo ?: 0,
                    ingreso = row?.ingreso ?: 0L
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val resumenDiarioMes: StateFlow<List<DiaResumenUi>> = _mesEstadisticas
        .flatMapLatest { ym ->
            repo.observeResumenDiarioMes(ym).map { rows ->
                val byFecha = rows.associateBy { it.fechaDia }
                val hoy = LocalDate.now()
                val ultimoDia = if (ym == YearMonth.now()) {
                    hoy.dayOfMonth
                } else {
                    ym.lengthOfMonth()
                }
                (ultimoDia downTo 1).map { dia ->
                    val fecha = ym.atDay(dia)
                    val key = fecha.format(Formatters.isoDateFormatter)
                    val row = byFecha[key]
                    DiaResumenUi(
                        fecha = fecha,
                        diaSemanaCorto = Formatters.nombreDiaSemanaCorto(fecha.dayOfWeek),
                        viajes = row?.viajes ?: 0,
                        montoViajes = row?.montoViajes ?: 0L,
                        montoExtras = row?.montoExtras ?: 0L,
                        montoPeajes = row?.montoPeajes ?: 0L
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun seleccionarMesEstadisticas(ym: YearMonth) {
        _mesEstadisticas.value = ym
    }

    private val _resultadosFiltro = MutableStateFlow<List<ViajesPorRutaRow>>(emptyList())
    val resultadosFiltro: StateFlow<List<ViajesPorRutaRow>> = _resultadosFiltro.asStateFlow()

    private val _filtroEjecutado = MutableStateFlow(false)
    val filtroEjecutado: StateFlow<Boolean> = _filtroEjecutado.asStateFlow()

    fun aplicarFiltro(ruta: String, desde: LocalDate?, hasta: LocalDate?) {
        viewModelScope.launch {
            _resultadosFiltro.value = repo.filtrarViajes(ruta, desde, hasta)
            _filtroEjecutado.value = true
        }
    }

    fun limpiarFiltro() {
        _resultadosFiltro.value = emptyList()
        _filtroEjecutado.value = false
    }

    // --- AJUSTES: IMPUESTOS Y RESPALDO ---

    fun guardarTasaImpuesto(anio: Int, porcentaje: Double) {
        viewModelScope.launch { repo.guardarTasaImpuesto(anio, porcentaje) }
    }

    fun eliminarTasaImpuesto(anio: Int) {
        viewModelScope.launch { repo.eliminarTasaImpuesto(anio) }
    }

    suspend fun generarJsonRespaldo(): String = repo.exportarBackupJson()

    suspend fun descargarDesdeCuentaWeb(usuario: String, contrasenia: String): Result<WebMigrationResult> {
        return WebMigrationClient.descargarDatosCuenta(usuario, contrasenia)
    }

    fun importarRespaldo(parsed: ParsedBackup, reemplazarTodo: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { repo.importarBackup(parsed, reemplazarTodo) }
            onDone(result)
        }
    }

    class Factory(private val repo: BoosterRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BoosterViewModel(repo) as T
        }
    }
}
