package com.meusaportes.app.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatadoresBr {
    val localeBr: Locale = Locale("pt", "BR")

    private val currencyFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(localeBr)

    private val percentFormat2: DecimalFormat
        get() = DecimalFormat("0.00", DecimalFormatSymbols(localeBr))

    private val numberFormat2: DecimalFormat
        get() = DecimalFormat("#,##0.00", DecimalFormatSymbols(localeBr))

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localeBr)
    private val monthYearShortFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/yy", localeBr)
    private val monthYearFullFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM/yyyy", localeBr)

    fun formatarMoeda(valor: Double): String {
        val seguro = if (valor.isNaN() || valor.isInfinite()) 0.0 else valor
        return currencyFormat.format(seguro)
    }

    fun formatarMoedaCompacta(valor: Double): String {
        val abs = kotlin.math.abs(valor)
        val sinal = if (valor < 0) "-" else ""
        return when {
            abs >= 1_000_000.0 -> "${sinal}R$ ${DecimalFormat("0.#", DecimalFormatSymbols(localeBr)).format(abs / 1_000_000.0)}M"
            abs >= 1_000.0 -> "${sinal}R$ ${DecimalFormat("0.#", DecimalFormatSymbols(localeBr)).format(abs / 1_000.0)}k"
            else -> "${sinal}R$ ${DecimalFormat("0", DecimalFormatSymbols(localeBr)).format(abs)}"
        }
    }

    fun formatarPercentual(valorPercent: Double): String {
        val seguro = if (valorPercent.isNaN() || valorPercent.isInfinite()) 0.0 else valorPercent
        return "${percentFormat2.format(seguro)}%"
    }

    fun formatarDecimalEntrada(valor: Double): String {
        val seguro = if (valor.isNaN() || valor.isInfinite()) 0.0 else valor
        return DecimalFormat("0.00", DecimalFormatSymbols(localeBr)).format(seguro)
    }

    fun formatarNumeroCsv(valor: Double): String {
        return numberFormat2.format(valor).replace(".", "")
    }

    fun formatarData(data: LocalDate): String = data.format(dateFormatter)

    fun formatarMesAnoCurto(ym: YearMonth): String = ym.format(monthYearShortFormatter)

    fun formatarMesAnoExtenso(data: LocalDate): String {
        val texto = data.format(monthYearFullFormatter)
        return texto.replaceFirstChar { if (it.isLowerCase()) it.titlecase(localeBr) else it.toString() }
    }

    fun formatarPrazoMeses(totalMeses: Int): String {
        val anos = totalMeses / 12
        val meses = totalMeses % 12
        return when {
            anos == 0 -> if (meses == 1) "1 mês" else "$meses meses"
            meses == 0 -> if (anos == 1) "1 ano" else "$anos anos"
            else -> {
                val pAno = if (anos == 1) "1 ano" else "$anos anos"
                val pMes = if (meses == 1) "1 mês" else "$meses meses"
                "$pAno e $pMes"
            }
        }
    }

    /**
     * Interpreta valores digitados em formato brasileiro (ex.: "1.500,50", "1500,50", "1500.50", "R$ 500").
     */
    fun parseValorMonetario(texto: String): Double? {
        val limpo = texto
            .replace("R$", "")
            .replace("\\s+".toRegex(), "")
            .trim()
        if (limpo.isEmpty()) return null

        val normalizado = when {
            limpo.contains(",") && limpo.contains(".") -> {
                // Assume '.' como separador de milhar e ',' como decimal
                limpo.replace(".", "").replace(",", ".")
            }
            limpo.contains(",") -> {
                limpo.replace(",", ".")
            }
            else -> limpo
        }
        return normalizado.toDoubleOrNull()
    }
}
