package com.meusaportes.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

@Serializable
data class BcbSerieItem(
    val data: String,
    val valor: String
)

data class BcbSelicResponse(
    val selicAnualPercent: Double,
    val dataReferenciaAnual: String,
    val selicMensalAcumuladaPercent: Double? = null,
    val dataReferenciaMensal: String? = null
)

sealed interface BcbFetchResult {
    data class Sucesso(val dados: BcbSelicResponse) : BcbFetchResult
    data class Erro(val mensagemAmigavel: String, val causaTecnica: String? = null) : BcbFetchResult
}

class BcbSelicService(
    private val client: OkHttpClient = defaultHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun buscarSelicAtual(): BcbFetchResult = withContext(Dispatchers.IO) {
        try {
            val serieMetaAnual = buscarSerie(URL_SELIC_META_ANUAL)
            val anualPercent = parseValorDecimal(serieMetaAnual.valor)
                ?: return@withContext BcbFetchResult.Erro(
                    mensagemAmigavel = "O Banco Central retornou um valor inesperado para a taxa Selic."
                )

            // Serie 4390 (Selic acumulada no mes) e opcional para conferencia.
            val serieMensal = runCatching { buscarSerie(URL_SELIC_MENSAL_ACUMULADA) }.getOrNull()
            val mensalPercent = serieMensal?.valor?.let(::parseValorDecimal)

            BcbFetchResult.Sucesso(
                BcbSelicResponse(
                    selicAnualPercent = anualPercent,
                    dataReferenciaAnual = serieMetaAnual.data,
                    selicMensalAcumuladaPercent = mensalPercent,
                    dataReferenciaMensal = serieMensal?.data
                )
            )
        } catch (e: UnknownHostException) {
            BcbFetchResult.Erro(
                mensagemAmigavel = "Sem conexão com a internet para consultar o Banco Central.",
                causaTecnica = e.message
            )
        } catch (e: SocketTimeoutException) {
            BcbFetchResult.Erro(
                mensagemAmigavel = "O servidor do Banco Central demorou para responder. Tente novamente.",
                causaTecnica = e.message
            )
        } catch (e: IOException) {
            BcbFetchResult.Erro(
                mensagemAmigavel = "Não foi possível conectar ao Banco Central no momento.",
                causaTecnica = e.message
            )
        } catch (e: Exception) {
            BcbFetchResult.Erro(
                mensagemAmigavel = "Erro ao ler a taxa Selic do Banco Central.",
                causaTecnica = e.message
            )
        }
    }

    internal fun parseRespostaBcb(body: String): BcbSerieItem {
        val lista = json.decodeFromString<List<BcbSerieItem>>(body)
        return lista.lastOrNull()
            ?: throw IllegalStateException("Lista vazia retornada pelo BCB")
    }

    private fun buscarSerie(url: String): BcbSerieItem {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "MeusAportes-Android/1.0")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} ao consultar BCB")
            }
            val body = response.body?.string()
                ?: throw IOException("Resposta vazia do BCB")
            return parseRespostaBcb(body)
        }
    }

    companion object {
        const val URL_SELIC_META_ANUAL =
            "https://api.bcb.gov.br/dados/serie/bcdata.sgs.432/dados/ultimos/1?formato=json"
        const val URL_SELIC_MENSAL_ACUMULADA =
            "https://api.bcb.gov.br/dados/serie/bcdata.sgs.4390/dados/ultimos/1?formato=json"

        fun parseValorDecimal(valor: String): Double? {
            return valor.trim().replace(",", ".").toDoubleOrNull()
        }

        fun defaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .callTimeout(18, TimeUnit.SECONDS)
                .build()
        }
    }
}
