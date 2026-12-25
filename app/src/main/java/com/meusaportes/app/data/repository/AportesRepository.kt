package com.meusaportes.app.data.repository

import com.meusaportes.app.data.local.AporteDao
import com.meusaportes.app.data.local.AporteEntity
import com.meusaportes.app.data.local.PlanejamentoPrefs
import com.meusaportes.app.data.local.PreferencesRepository
import com.meusaportes.app.data.local.SelicCache
import com.meusaportes.app.data.local.TemaApp
import com.meusaportes.app.data.remote.BcbFetchResult
import com.meusaportes.app.data.remote.BcbSelicService
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface SelicSyncResult {
    data class AtualizadoOnline(val selic: SelicCache) : SelicSyncResult
    data class UsandoCacheOffline(val selic: SelicCache, val avisoErro: String) : SelicSyncResult
    data class ErroSemCache(val mensagemErro: String) : SelicSyncResult
}

class AportesRepository(
    private val aporteDao: AporteDao,
    private val preferencesRepository: PreferencesRepository,
    private val bcbSelicService: BcbSelicService
) {
    private val formatterBr = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    val aportesFlow: Flow<List<AporteEntity>> = aporteDao.observarTodos()
    val selicCacheFlow: Flow<SelicCache?> = preferencesRepository.selicCacheFlow
    val planejamentoFlow: Flow<PlanejamentoPrefs> = preferencesRepository.planejamentoFlow
    val temaFlow: Flow<TemaApp> = preferencesRepository.temaFlow

    suspend fun adicionarAporte(valor: Double, data: LocalDate, descricao: String) {
        aporteDao.inserir(
            AporteEntity(
                valor = valor,
                dataEpochDay = data.toEpochDay(),
                descricao = descricao.trim()
            )
        )
    }

    suspend fun atualizarAporte(id: Long, valor: Double, data: LocalDate, descricao: String) {
        aporteDao.atualizar(
            AporteEntity(
                id = id,
                valor = valor,
                dataEpochDay = data.toEpochDay(),
                descricao = descricao.trim()
            )
        )
    }

    suspend fun excluirAporte(aporte: AporteEntity) {
        aporteDao.excluir(aporte)
    }

    suspend fun salvarPlanejamento(aporteMensal: Double, meta: Double) {
        preferencesRepository.salvarPlanejamento(aporteMensal, meta)
    }

    suspend fun salvarTema(tema: TemaApp) {
        preferencesRepository.salvarTema(tema)
    }

    suspend fun atualizarSelic(hoje: LocalDate = LocalDate.now()): SelicSyncResult {
        return when (val resultado = bcbSelicService.buscarSelicAtual()) {
            is BcbFetchResult.Sucesso -> {
                val novoCache = SelicCache(
                    selicAnualPercent = resultado.dados.selicAnualPercent,
                    dataReferenciaBcb = resultado.dados.dataReferenciaAnual,
                    dataAtualizacaoLocal = hoje.format(formatterBr),
                    selicMensalAcumuladaPercent = resultado.dados.selicMensalAcumuladaPercent,
                    selicMensalAcumuladaData = resultado.dados.dataReferenciaMensal
                )
                preferencesRepository.salvarSelicCache(novoCache)
                SelicSyncResult.AtualizadoOnline(novoCache)
            }

            is BcbFetchResult.Erro -> {
                val cacheAnterior = preferencesRepository.obterSelicCache()
                if (cacheAnterior != null) {
                    SelicSyncResult.UsandoCacheOffline(
                        selic = cacheAnterior,
                        avisoErro = resultado.mensagemAmigavel
                    )
                } else {
                    SelicSyncResult.ErroSemCache(resultado.mensagemAmigavel)
                }
            }
        }
    }
}
