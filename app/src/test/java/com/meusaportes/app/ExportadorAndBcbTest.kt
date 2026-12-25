package com.meusaportes.app.domain

import com.meusaportes.app.data.local.AporteEntity
import com.meusaportes.app.data.remote.BcbSelicService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExportadorAndBcbTest {

    @Test
    fun `parse resposta JSON do Banco Central`() {
        val service = BcbSelicService()
        val item = service.parseRespostaBcb("""[{"data":"27/01/2027","valor":"13.75"}]""")
        assertEquals("27/01/2027", item.data)
        assertEquals(13.75, BcbSelicService.parseValorDecimal(item.valor)!!, 0.0001)
    }

    @Test
    fun `parse valores monetarios brasileiros corretamente`() {
        assertEquals(1500.50, FormatadoresBr.parseValorMonetario("1.500,50")!!, 0.001)
        assertEquals(1500.50, FormatadoresBr.parseValorMonetario("R$ 1500,50")!!, 0.001)
        assertEquals(250.75, FormatadoresBr.parseValorMonetario("250.75")!!, 0.001)
        assertEquals(100.0, FormatadoresBr.parseValorMonetario("100")!!, 0.001)
    }

    @Test
    fun `exporta CSV com cabecalho e escape de ponto e virgula`() {
        val hoje = LocalDate.of(2026, 12, 24)
        val aporte = AporteEntity(
            id = 1,
            valor = 1000.0,
            dataEpochDay = hoje.minusDays(30).toEpochDay(),
            descricao = "Tesouro Selic; Reserva"
        )
        val corrigido = CalculadoraFinanceira.calcularAporteCorrigido(aporte, 13.75, hoje)
        val csv = ExportadorDados.gerarCsvAportes(listOf(corrigido), 13.75, hoje)

        assertTrue(csv.startsWith("\uFEFFData;Descricao;"))
        assertTrue(csv.contains("\"Tesouro Selic; Reserva\""))
        assertTrue(csv.contains("1000,00"))
    }
}
