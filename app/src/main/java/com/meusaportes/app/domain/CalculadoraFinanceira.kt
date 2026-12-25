package com.meusaportes.app.domain

import com.meusaportes.app.data.local.AporteEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.pow

data class AporteCorrigido(
    val aporte: AporteEntity,
    val diasCorridos: Long,
    val saldoAtual: Double,
    val rendimento: Double
)

data class ResumoCarteira(
    val totalAportado: Double,
    val rendimentosAcumulados: Double,
    val saldoAtual: Double,
    val rentabilidadePercentual: Double,
    val rendaPassivaMensal: Double,
    val rendaPassivaAnual: Double,
    val aportesCorrigidos: List<AporteCorrigido>
)

sealed interface ResultadoMeta {
    data object MetaIndefinida : ResultadoMeta
    data class MetaAtingida(val saldoAtual: Double, val meta: Double) : ResultadoMeta
    data class Projetada(
        val meses: Int,
        val dataEstimada: LocalDate,
        val saldoFinalEstimado: Double
    ) : ResultadoMeta

    data object MaisDeCemAnos : ResultadoMeta
    data object SemEvolucao : ResultadoMeta
}

data class PontoSimulacao(
    val mes: Int,
    val totalAportado: Double,
    val saldoTotal: Double,
    val meta: Double
)

data class ResultadoSimulacao(
    val pontos: List<PontoSimulacao>,
    val saldoFinal: Double,
    val totalAportadoFinal: Double,
    val rendimentosFinal: Double,
    val rendaPassivaMensalFinal: Double,
    val resultadoMeta: ResultadoMeta
)

data class PontoHistoricoMensal(
    val anoMes: YearMonth,
    val totalAportadoAcumulado: Double,
    val saldoEstimado: Double
)

data class ResumoAnual(
    val ano: Int,
    val aportadoNoAno: Double,
    val rendimentosNoAno: Double,
    val saldoFimAno: Double
)

object CalculadoraFinanceira {

    private const val DIAS_NO_ANO = 365.0
    private const val MESES_NO_ANO = 12.0
    private const val MAX_MESES_PROJECAO = 1200 // 100 anos

    /**
     * Converte taxa Selic anual (em percentual, ex.: 13.75) para taxa mensal equivalente decimal:
     * (1 + selic_anual)^(1/12) - 1
     */
    fun taxaAnualParaMensal(selicAnualPercent: Double): Double {
        if (selicAnualPercent <= -100.0) return 0.0
        val anualDecimal = selicAnualPercent / 100.0
        return (1.0 + anualDecimal).pow(1.0 / MESES_NO_ANO) - 1.0
    }

    /**
     * Corrige um unico aporte da sua data ate [dataReferencia] usando juros compostos
     * pro rata die pelos dias corridos a partir da taxa mensal equivalente da Selic.
     */
    fun calcularAporteCorrigido(
        aporte: AporteEntity,
        selicAnualPercent: Double,
        dataReferencia: LocalDate = LocalDate.now()
    ): AporteCorrigido {
        val diasCorridos = ChronoUnit.DAYS.between(aporte.data, dataReferencia).coerceAtLeast(0L)
        val taxaMensal = taxaAnualParaMensal(selicAnualPercent)
        val mesesEquivalentes = diasCorridos * (MESES_NO_ANO / DIAS_NO_ANO)
        val fator = if (diasCorridos == 0L || taxaMensal == 0.0) {
            1.0
        } else {
            (1.0 + taxaMensal).pow(mesesEquivalentes)
        }
        val saldoAtual = aporte.valor * fator
        val rendimento = (saldoAtual - aporte.valor).coerceAtLeast(0.0)
        return AporteCorrigido(
            aporte = aporte,
            diasCorridos = diasCorridos,
            saldoAtual = saldoAtual,
            rendimento = rendimento
        )
    }

    fun calcularResumoCarteira(
        aportes: List<AporteEntity>,
        selicAnualPercent: Double,
        dataReferencia: LocalDate = LocalDate.now()
    ): ResumoCarteira {
        val corrigidos = aportes.map { calcularAporteCorrigido(it, selicAnualPercent, dataReferencia) }
        val totalAportado = corrigidos.sumOf { it.aporte.valor }
        val saldoAtual = corrigidos.sumOf { it.saldoAtual }
        val rendimentos = (saldoAtual - totalAportado).coerceAtLeast(0.0)
        val rentabilidadePercent = if (totalAportado > 0.0) (rendimentos / totalAportado) * 100.0 else 0.0
        val taxaMensal = taxaAnualParaMensal(selicAnualPercent)
        val rendaPassivaMensal = saldoAtual * taxaMensal
        val rendaPassivaAnual = saldoAtual * (selicAnualPercent / 100.0)

        return ResumoCarteira(
            totalAportado = totalAportado,
            rendimentosAcumulados = rendimentos,
            saldoAtual = saldoAtual,
            rentabilidadePercentual = rentabilidadePercent,
            rendaPassivaMensal = rendaPassivaMensal,
            rendaPassivaAnual = rendaPassivaAnual,
            aportesCorrigidos = corrigidos
        )
    }

    /**
     * Projeta mes a mes: saldo = saldo_anterior * (1 + taxa_mensal) + aporte_mensal
     * ate atingir [meta].
     */
    fun projetarMeta(
        saldoInicial: Double,
        aporteMensal: Double,
        meta: Double,
        selicAnualPercent: Double,
        dataBase: LocalDate = LocalDate.now()
    ): ResultadoMeta {
        if (meta <= 0.0) return ResultadoMeta.MetaIndefinida
        if (saldoInicial >= meta) return ResultadoMeta.MetaAtingida(saldoInicial, meta)

        val taxaMensal = taxaAnualParaMensal(selicAnualPercent)
        if (aporteMensal <= 0.0 && (taxaMensal <= 0.0 || saldoInicial <= 0.0)) {
            return ResultadoMeta.SemEvolucao
        }

        var saldo = saldoInicial
        for (mes in 1..MAX_MESES_PROJECAO) {
            saldo = saldo * (1.0 + taxaMensal) + aporteMensal
            if (saldo >= meta) {
                return ResultadoMeta.Projetada(
                    meses = mes,
                    dataEstimada = dataBase.plusMonths(mes.toLong()),
                    saldoFinalEstimado = saldo
                )
            }
        }
        return ResultadoMeta.MaisDeCemAnos
    }

    fun simular(
        valorInicial: Double,
        aporteMensal: Double,
        prazoAnos: Int,
        selicAnualPercent: Double,
        meta: Double,
        dataBase: LocalDate = LocalDate.now()
    ): ResultadoSimulacao {
        val anosSeguros = prazoAnos.coerceIn(1, 50)
        val totalMeses = anosSeguros * 12
        val taxaMensal = taxaAnualParaMensal(selicAnualPercent)

        val pontos = ArrayList<PontoSimulacao>(totalMeses + 1)
        var saldo = valorInicial.coerceAtLeast(0.0)
        var aportado = valorInicial.coerceAtLeast(0.0)

        pontos.add(
            PontoSimulacao(
                mes = 0,
                totalAportado = aportado,
                saldoTotal = saldo,
                meta = meta.coerceAtLeast(0.0)
            )
        )

        for (mes in 1..totalMeses) {
            saldo = saldo * (1.0 + taxaMensal) + aporteMensal.coerceAtLeast(0.0)
            aportado += aporteMensal.coerceAtLeast(0.0)
            pontos.add(
                PontoSimulacao(
                    mes = mes,
                    totalAportado = aportado,
                    saldoTotal = saldo,
                    meta = meta.coerceAtLeast(0.0)
                )
            )
        }

        val rendimentosFinal = (saldo - aportado).coerceAtLeast(0.0)
        val rendaPassivaMensalFinal = saldo * taxaMensal
        val resultadoMeta = projetarMeta(
            saldoInicial = valorInicial.coerceAtLeast(0.0),
            aporteMensal = aporteMensal.coerceAtLeast(0.0),
            meta = meta.coerceAtLeast(0.0),
            selicAnualPercent = selicAnualPercent,
            dataBase = dataBase
        )

        return ResultadoSimulacao(
            pontos = pontos,
            saldoFinal = saldo,
            totalAportadoFinal = aportado,
            rendimentosFinal = rendimentosFinal,
            rendaPassivaMensalFinal = rendaPassivaMensalFinal,
            resultadoMeta = resultadoMeta
        )
    }

    /**
     * Gera a evolucao mensal desde o mes do primeiro aporte ate o mes atual.
     */
    fun calcularHistoricoMensal(
        aportes: List<AporteEntity>,
        selicAnualPercent: Double,
        hoje: LocalDate = LocalDate.now()
    ): List<PontoHistoricoMensal> {
        val aportesAteHoje = aportes.filter { !it.data.isAfter(hoje) }
        if (aportesAteHoje.isEmpty()) return emptyList()

        val primeiroMes = YearMonth.from(aportesAteHoje.minOf { it.data })
        val mesAtual = YearMonth.from(hoje)

        val resultado = mutableListOf<PontoHistoricoMensal>()
        var cursor = primeiroMes
        while (!cursor.isAfter(mesAtual)) {
            val dataCorte = if (cursor == mesAtual) hoje else cursor.atEndOfMonth()
            val aportesAteData = aportesAteHoje.filter { !it.data.isAfter(dataCorte) }
            val totalAportado = aportesAteData.sumOf { it.valor }
            val saldoEstimado = aportesAteData.sumOf {
                calcularAporteCorrigido(it, selicAnualPercent, dataCorte).saldoAtual
            }
            resultado.add(
                PontoHistoricoMensal(
                    anoMes = cursor,
                    totalAportadoAcumulado = totalAportado,
                    saldoEstimado = saldoEstimado
                )
            )
            cursor = cursor.plusMonths(1)
        }
        return resultado
    }

    /**
     * Gera a tabela ano a ano (aportado no ano, rendimentos no ano, saldo ao fim do ano).
     */
    fun calcularTabelaAnual(
        aportes: List<AporteEntity>,
        selicAnualPercent: Double,
        hoje: LocalDate = LocalDate.now()
    ): List<ResumoAnual> {
        val aportesAteHoje = aportes.filter { !it.data.isAfter(hoje) }
        if (aportesAteHoje.isEmpty()) return emptyList()

        val primeiroAno = aportesAteHoje.minOf { it.data.year }
        val anoAtual = hoje.year

        val tabela = mutableListOf<ResumoAnual>()
        var saldoInicioAno = 0.0

        for (ano in primeiroAno..anoAtual) {
            val dataFimAno = if (ano == anoAtual) hoje else LocalDate.of(ano, 12, 31)
            val aportesAteFimAno = aportesAteHoje.filter { !it.data.isAfter(dataFimAno) }
            val aportadoNoAno = aportesAteFimAno
                .filter { it.data.year == ano }
                .sumOf { it.valor }
            val saldoFimAno = aportesAteFimAno.sumOf {
                calcularAporteCorrigido(it, selicAnualPercent, dataFimAno).saldoAtual
            }
            val rendimentosNoAno = (saldoFimAno - saldoInicioAno - aportadoNoAno).coerceAtLeast(0.0)

            tabela.add(
                ResumoAnual(
                    ano = ano,
                    aportadoNoAno = aportadoNoAno,
                    rendimentosNoAno = rendimentosNoAno,
                    saldoFimAno = saldoFimAno
                )
            )
            saldoInicioAno = saldoFimAno
        }
        return tabela
    }
}
