package com.meusaportes.app.domain

import java.time.LocalDate

object ExportadorDados {

    fun gerarResumoTexto(
        resumo: ResumoCarteira,
        selicAnualPercent: Double,
        dataAtualizacaoSelic: String,
        aporteMensalPlanejado: Double,
        metaValor: Double,
        resultadoMeta: ResultadoMeta,
        dataReferencia: LocalDate = LocalDate.now()
    ): String {
        val taxaMensalPercent = CalculadoraFinanceira.taxaAnualParaMensal(selicAnualPercent) * 100.0
        val linhaMeta = when (resultadoMeta) {
            is ResultadoMeta.MetaAtingida ->
                "Meta (${FormatadoresBr.formatarMoeda(metaValor)}): Atingida!"
            is ResultadoMeta.Projetada ->
                "Meta (${FormatadoresBr.formatarMoeda(metaValor)}): estimada em ${resultadoMeta.meses} meses (${FormatadoresBr.formatarPrazoMeses(resultadoMeta.meses)}) — ${FormatadoresBr.formatarMesAnoExtenso(resultadoMeta.dataEstimada)}"
            is ResultadoMeta.MaisDeCemAnos ->
                "Meta (${FormatadoresBr.formatarMoeda(metaValor)}): acima de 100 anos no ritmo atual"
            is ResultadoMeta.SemEvolucao ->
                "Meta (${FormatadoresBr.formatarMoeda(metaValor)}): defina um aporte mensal para projetar"
            is ResultadoMeta.MetaIndefinida ->
                "Meta: não definida"
        }

        return buildString {
            appendLine("📊 Meus Aportes — Resumo Financeiro (${FormatadoresBr.formatarData(dataReferencia)})")
            appendLine()
            appendLine("Selic atual: ${FormatadoresBr.formatarPercentual(selicAnualPercent)} ao ano (Banco Central, atualizado em $dataAtualizacaoSelic)")
            appendLine("Taxa mensal equivalente: ${FormatadoresBr.formatarPercentual(taxaMensalPercent)} a.m.")
            appendLine()
            appendLine("• Total aportado: ${FormatadoresBr.formatarMoeda(resumo.totalAportado)}")
            appendLine("• Rendimentos acumulados: ${FormatadoresBr.formatarMoeda(resumo.rendimentosAcumulados)}")
            appendLine("• Saldo atual estimado: ${FormatadoresBr.formatarMoeda(resumo.saldoAtual)}")
            appendLine("• Renda passiva estimada: ${FormatadoresBr.formatarMoeda(resumo.rendaPassivaMensal)}/mês")
            appendLine("• Aporte mensal planejado: ${FormatadoresBr.formatarMoeda(aporteMensalPlanejado)}")
            appendLine("• $linhaMeta")
            appendLine("• Quantidade de aportes: ${resumo.aportesCorrigidos.size}")
            appendLine()
            append("Aviso: estimativa bruta, antes de Imposto de Renda e inflação. Não é recomendação de investimento.")
        }
    }

    /**
     * Gera CSV com separador ponto-e-virgula (padrao Excel pt-BR) e BOM UTF-8.
     */
    fun gerarCsvAportes(
        aportesCorrigidos: List<AporteCorrigido>,
        selicAnualPercent: Double,
        dataReferencia: LocalDate = LocalDate.now()
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM UTF-8 para abrir corretamente acentos no Excel
        sb.appendLine("Data;Descricao;Valor_Aportado_BRL;Dias_Corridos;Rendimento_Bruto_BRL;Saldo_Estimado_BRL;Selic_Anual_Ref_Percent;Data_Referencia")

        val dataRefStr = FormatadoresBr.formatarData(dataReferencia)
        val selicStr = FormatadoresBr.formatarDecimalEntrada(selicAnualPercent)

        aportesCorrigidos
            .sortedBy { it.aporte.data }
            .forEach { item ->
                val dataStr = FormatadoresBr.formatarData(item.aporte.data)
                val descEscapada = escaparCsv(item.aporte.descricao.ifBlank { "Aporte" })
                val valorStr = FormatadoresBr.formatarDecimalEntrada(item.aporte.valor)
                val rendStr = FormatadoresBr.formatarDecimalEntrada(item.rendimento)
                val saldoStr = FormatadoresBr.formatarDecimalEntrada(item.saldoAtual)
                sb.appendLine("$dataStr;$descEscapada;$valorStr;${item.diasCorridos};$rendStr;$saldoStr;$selicStr;$dataRefStr")
            }

        return sb.toString()
    }

    private fun escaparCsv(valor: String): String {
        val precisaAspas = valor.contains(";") || valor.contains("\"") || valor.contains("\n") || valor.contains("\r")
        return if (precisaAspas) {
            "\"${valor.replace("\"", "\"\"")}\""
        } else {
            valor
        }
    }
}
