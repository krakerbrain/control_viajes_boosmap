package com.boosmap.controlviajes.util

import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
    private val chileLocale = Locale("es", "CL")
    private val clpFormat = NumberFormat.getIntegerInstance(chileLocale)

    val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val isoDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    val displayDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    val displayDateSlashFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val yearMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

    val nombresMeses = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    val nombresMesesCorto = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )

    fun formatClp(amount: Number): String {
        val rounded = amount.toDouble().roundToInt()
        return "$${clpFormat.format(rounded)}"
    }

    fun formatCompactClp(amount: Long): String {
        return when {
            amount >= 1_000_000 -> {
                val m = amount / 1_000_000.0
                if (amount % 1_000_000L == 0L) "${m.toInt()}M" else String.format(chileLocale, "%.1fM", m)
            }
            amount >= 1_000 -> {
                val k = amount / 1_000.0
                if (amount % 1_000L == 0L) "${k.toInt()}k" else String.format(chileLocale, "%.1fk", k)
            }
            else -> amount.toString()
        }
    }

    fun formatFechaDisplay(isoDateTime: String): String {
        return try {
            val datePart = isoDateTime.take(10)
            LocalDate.parse(datePart, isoDateFormatter).format(displayDateFormatter)
        } catch (_: Exception) {
            isoDateTime
        }
    }

    fun formatHoraDisplay(isoDateTime: String): String {
        return if (isoDateTime.length >= 16) isoDateTime.substring(11, 16) else ""
    }

    fun nombreMes(mes: Int): String = nombresMeses.getOrElse(mes - 1) { "Mes $mes" }
    fun nombreMesCorto(mes: Int): String = nombresMesesCorto.getOrElse(mes - 1) { "$mes" }

    fun nombreDiaSemanaCorto(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Lun"
        DayOfWeek.TUESDAY -> "Mar"
        DayOfWeek.WEDNESDAY -> "Mié"
        DayOfWeek.THURSDAY -> "Jue"
        DayOfWeek.FRIDAY -> "Vie"
        DayOfWeek.SATURDAY -> "Sáb"
        DayOfWeek.SUNDAY -> "Dom"
    }

    /**
     * Regla Boosmap / SII Chile:
     * El pago de diciembre se realiza en enero, por lo que aplica la retención del año siguiente.
     */
    fun anioImpuestoPara(anio: Int, mes: Int): Int {
        return if (mes == 12) anio + 1 else anio
    }

    fun tasaParaFecha(
        tasas: List<TasaImpuestoEntity>,
        anio: Int,
        mes: Int
    ): TasaImpuestoEntity {
        val anioObjetivo = anioImpuestoPara(anio, mes)
        val ordenadas = tasas.sortedBy { it.anio }
        if (ordenadas.isEmpty()) {
            return TasaImpuestoEntity(anioObjetivo, 15.25)
        }
        return ordenadas.find { it.anio == anioObjetivo }
            ?: ordenadas.lastOrNull { it.anio < anioObjetivo }
            ?: ordenadas.first()
    }

    fun tasaActual(tasas: List<TasaImpuestoEntity>, hoy: LocalDate = LocalDate.now()): TasaImpuestoEntity {
        return tasaParaFecha(tasas, hoy.year, hoy.monthValue)
    }

    fun brutoALiquido(bruto: Double, porcentajeImpuesto: Double): Int {
        val factor = (100.0 - porcentajeImpuesto) / 100.0
        return (bruto * factor).roundToInt()
    }

    fun liquidoABruto(liquido: Double, porcentajeImpuesto: Double): Int {
        val factor = (100.0 - porcentajeImpuesto) / 100.0
        if (factor <= 0.0) return liquido.roundToInt()
        return (liquido / factor).roundToInt()
    }

    fun rangoHoy(hoy: LocalDate = LocalDate.now()): Pair<String, String> {
        val d = hoy.format(isoDateFormatter)
        return "$d 00:00:00" to "$d 23:59:59"
    }

    fun rangoSemana(hoy: LocalDate = LocalDate.now()): Pair<String, String> {
        val lunes = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val domingo = lunes.plusDays(6)
        return "${lunes.format(isoDateFormatter)} 00:00:00" to "${domingo.format(isoDateFormatter)} 23:59:59"
    }

    fun rangoMes(yearMonth: YearMonth = YearMonth.now()): Pair<String, String> {
        val inicio = yearMonth.atDay(1).format(isoDateFormatter)
        val fin = yearMonth.atEndOfMonth().format(isoDateFormatter)
        return "$inicio 00:00:00" to "$fin 23:59:59"
    }

    fun fechaHoraParaRegistro(fechaSeleccionada: LocalDate): String {
        val now = LocalDateTime.now()
        val combined = fechaSeleccionada.atTime(now.hour, now.minute, now.second)
        return combined.format(isoDateTimeFormatter)
    }
}
