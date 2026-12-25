package com.meusaportes.app.domain

import com.meusaportes.app.data.local.AporteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.pow

class CalculadoraFinanceiraTest {

    @Test
    fun `converte selic anual para taxa mensal equivalente corretamente`() {
        val taxaMensal = CalculadoraFinanceira.taxaAnualParaMensal(12.0)
        val esperado = 1.12.pow(1.0 / 12.0) - 1.0
        assertEquals(esperado, taxaMensal, 1e-10)
        // Recomposta por 12 meses deve retornar exatamente 12% ao ano
        assertEquals(1.12, (1.0 + taxaMensal).pow(12.0), 1e-10)
    }

    @Test
    fun `aporte com 365 dias rende exatamente a selic anual`() {
        val hoje = LocalDate.of(2026, 12, 24)
        val umAnoAtras = hoje.minusDays(365)
        val aporte = AporteEntity(id = 1, valor = 1000.0, dataEpochDay = umAnoAtras.toEpochDay(), descricao = "Tesouro Selic")

        val corrigido = CalculadoraFinanceira.calcularAporteCorrigido(
            aporte = aporte,
            selicAnualPercent = 13.75,
            dataReferencia = hoje
        )

        assertEquals(365L, corrigido.diasCorridos)
        assertEquals(1137.50, corrigido.saldoAtual, 0.01)
        assertEquals(137.50, corrigido.rendimento, 0.01)
    }

    @Test
    fun `aporte no mesmo dia ou futuro nao tem rendimento negativo`() {
        val hoje = LocalDate.of(2026, 12, 24)
        val aporteHoje = AporteEntity(id = 1, valor = 500.0, dataEpochDay = hoje.toEpochDay())
        val aporteFuturo = AporteEntity(id = 2, valor = 500.0, dataEpochDay = hoje.plusDays(10).toEpochDay())

        val resHoje = CalculadoraFinanceira.calcularAporteCorrigido(aporteHoje, 13.75, hoje)
        val resFuturo = CalculadoraFinanceira.calcularAporteCorrigido(aporteFuturo, 13.75, hoje)

        assertEquals(500.0, resHoje.saldoAtual, 0.001)
        assertEquals(0.0, resHoje.rendimento, 0.001)
        assertEquals(500.0, resFuturo.saldoAtual, 0.001)
        assertEquals(0.0, resFuturo.rendimento, 0.001)
    }

    @Test
    fun `projecao de meta calcula meses e data estimada corretamente`() {
        val dataBase = LocalDate.of(2026, 12, 24)
        val resultado = CalculadoraFinanceira.projetarMeta(
            saldoInicial = 10000.0,
            aporteMensal = 1000.0,
            meta = 25000.0,
            selicAnualPercent = 12.0,
            dataBase = dataBase
        )

        assertTrue(resultado is ResultadoMeta.Projetada)
        val proj = resultado as ResultadoMeta.Projetada
        assertTrue(proj.meses in 12..15)
        assertEquals(dataBase.plusMonths(proj.meses.toLong()), proj.dataEstimada)
        assertTrue(proj.saldoFinalEstimado >= 25000.0)
    }

    @Test
    fun `meta ja atingida retorna MetaAtingida`() {
        val resultado = CalculadoraFinanceira.projetarMeta(
            saldoInicial = 50000.0,
            aporteMensal = 500.0,
            meta = 30000.0,
            selicAnualPercent = 13.75
        )
        assertTrue(resultado is ResultadoMeta.MetaAtingida)
    }

    @Test
    fun `simulador gera curva completa e consistente`() {
        val sim = CalculadoraFinanceira.simular(
            valorInicial = 5000.0,
            aporteMensal = 500.0,
            prazoAnos = 5,
            selicAnualPercent = 13.75,
            meta = 50000.0
        )

        assertEquals(61, sim.pontos.size) // mes 0 ate mes 60
        assertEquals(5000.0, sim.pontos.first().saldoTotal, 0.01)
        assertEquals(35000.0, sim.totalAportadoFinal, 0.01)
        assertTrue(sim.saldoFinal > sim.totalAportadoFinal)
        assertEquals(sim.saldoFinal - sim.totalAportadoFinal, sim.rendimentosFinal, 0.01)
    }

    @Test
    fun `tabela anual preserva identidade contabil entre anos`() {
        val hoje = LocalDate.of(2026, 12, 24)
        val aportes = listOf(
            AporteEntity(id = 1, valor = 1000.0, dataEpochDay = LocalDate.of(2024, 6, 1).toEpochDay()),
            AporteEntity(id = 2, valor = 2000.0, dataEpochDay = LocalDate.of(2025, 3, 15).toEpochDay()),
            AporteEntity(id = 3, valor = 1500.0, dataEpochDay = LocalDate.of(2026, 1, 10).toEpochDay())
        )

        val tabela = CalculadoraFinanceira.calcularTabelaAnual(aportes, 12.0, hoje)
        val resumo = CalculadoraFinanceira.calcularResumoCarteira(aportes, 12.0, hoje)

        assertEquals(3, tabela.size)
        assertEquals(listOf(2024, 2025, 2026), tabela.map { it.ano })
        assertEquals(resumo.totalAportado, tabela.sumOf { it.aportadoNoAno }, 0.01)
        assertEquals(resumo.rendimentosAcumulados, tabela.sumOf { it.rendimentosNoAno }, 0.05)
        assertEquals(resumo.saldoAtual, tabela.last().saldoFimAno, 0.01)
    }

    @Test
    fun `historico mensal vai do primeiro aporte ate o mes atual`() {
        val hoje = LocalDate.of(2026, 6, 15)
        val aportes = listOf(
            AporteEntity(id = 1, valor = 1000.0, dataEpochDay = LocalDate.of(2026, 1, 10).toEpochDay()),
            AporteEntity(id = 2, valor = 500.0, dataEpochDay = LocalDate.of(2026, 4, 20).toEpochDay())
        )

        val historico = CalculadoraFinanceira.calcularHistoricoMensal(aportes, 12.0, hoje)
        assertEquals(6, historico.size)
        assertEquals(1000.0, historico.first().totalAportadoAcumulado, 0.01)
        assertEquals(1500.0, historico.last().totalAportadoAcumulado, 0.01)
        assertTrue(historico.last().saldoEstimado > 1500.0)
    }
}
