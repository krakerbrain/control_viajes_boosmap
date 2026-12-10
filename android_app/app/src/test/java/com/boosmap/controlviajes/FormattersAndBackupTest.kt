package com.boosmap.controlviajes

import com.boosmap.controlviajes.data.AssetDataLoader
import com.boosmap.controlviajes.data.BackupManager
import com.boosmap.controlviajes.data.entity.ExtraEntity
import com.boosmap.controlviajes.data.entity.PeajeEntity
import com.boosmap.controlviajes.data.entity.RutaEntity
import com.boosmap.controlviajes.data.entity.ViajeEntity
import com.boosmap.controlviajes.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersAndBackupTest {

    @Test
    fun reglaDiciembreUsaTasaAnioSiguiente() {
        val tasas = AssetDataLoader.DEFAULT_TASAS
        val nov2026 = Formatters.tasaParaFecha(tasas, 2026, 11)
        val dic2026 = Formatters.tasaParaFecha(tasas, 2026, 12)
        val futuro2031 = Formatters.tasaParaFecha(tasas, 2031, 5)

        assertEquals(2026, nov2026.anio)
        assertEquals(15.25, nov2026.porcentaje, 0.001)

        assertEquals(2027, dic2026.anio)
        assertEquals(16.0, dic2026.porcentaje, 0.001)

        // Fallback automático al último año configurado si aún no se agrega 2031
        assertEquals(2028, futuro2031.anio)
        assertEquals(17.0, futuro2031.porcentaje, 0.001)
    }

    @Test
    fun conversionBrutoLiquidoEsConsistente() {
        val liquido = Formatters.brutoALiquido(3720.0, 15.25)
        assertEquals(3153, liquido)
        val bruto = Formatters.liquidoABruto(3153.0, 15.25)
        assertEquals(3720, bruto)
    }

    @Test
    fun respaldoJsonRoundTripYCompatibilidadWeb() {
        val rutas = listOf(RutaEntity(id = 1, ruta = "Viña del Mar", costoRuta = 3153))
        val viajes = listOf(ViajeEntity(id = 10, destino = "Viña del Mar", fecha = "2026-12-09 14:30:00", monto = 3153))
        val extras = listOf(ExtraEntity(id = 1, idViaje = 10, monto = 1500))
        val peajes = listOf(PeajeEntity(id = 1, idViaje = 10, monto = 850))
        val tasas = AssetDataLoader.DEFAULT_TASAS

        val json = BackupManager.serialize(rutas, viajes, extras, peajes, tasas)
        val parsed = BackupManager.parse(json).getOrThrow()

        assertEquals("android", parsed.source)
        assertEquals(1, parsed.rutas.size)
        assertEquals("Viña del Mar", parsed.rutas[0].ruta)
        assertEquals(1, parsed.viajesConDetalles.size)
        assertEquals(listOf(1500), parsed.viajesConDetalles[0].second)
        assertEquals(listOf(850), parsed.viajesConDetalles[0].third)
        assertEquals(tasas.size, parsed.tasas.size)

        // También valida payload generado por exportar_datos.php
        val webPayload = """
            {
              "format": "boosmap-backup",
              "version": 1,
              "exportedAt": "2026-12-09T16:15:00-03:00",
              "source": "web",
              "rutas": [{"ruta": "Valparaiso", "costoRuta": 4288}],
              "viajes": [{"destino": "Valparaiso", "fecha": "2026-11-10 09:00:00", "monto": 4288, "extras": [2000], "peajes": []}]
            }
        """.trimIndent()
        val parsedWeb = BackupManager.parse(webPayload)
        assertTrue(parsedWeb.isSuccess)
        assertEquals("web", parsedWeb.getOrThrow().source)
        assertEquals(1, parsedWeb.getOrThrow().totalExtras)
        assertEquals(0, parsedWeb.getOrThrow().totalPeajes)
    }
}
