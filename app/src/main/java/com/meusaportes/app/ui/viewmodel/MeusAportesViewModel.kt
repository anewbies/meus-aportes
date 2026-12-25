package com.meusaportes.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.meusaportes.app.data.local.AporteEntity
import com.meusaportes.app.data.local.PlanejamentoPrefs
import com.meusaportes.app.data.local.SelicCache
import com.meusaportes.app.data.local.TemaApp
import com.meusaportes.app.data.repository.AportesRepository
import com.meusaportes.app.data.repository.SelicSyncResult
import com.meusaportes.app.domain.CalculadoraFinanceira
import com.meusaportes.app.domain.ExportadorDados
import com.meusaportes.app.domain.PontoHistoricoMensal
import com.meusaportes.app.domain.ResultadoMeta
import com.meusaportes.app.domain.ResultadoSimulacao
import com.meusaportes.app.domain.ResumoAnual
import com.meusaportes.app.domain.ResumoCarteira
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SelicUiStatus(
    val carregando: Boolean = false,
    val modoOfflineComCache: Boolean = false,
    val mensagemErroRede: String? = null
)

data class SimuladorParams(
    val valorInicial: Double = 0.0,
    val aporteMensal: Double = 500.0,
    val prazoAnos: Int = 10,
    val meta: Double = 50000.0,
    val usarOutraTaxa: Boolean = false,
    val taxaCustomAnualPercent: Double = 10.0,
    val inicializadoComPrefs: Boolean = false
)

data class MeusAportesUiState(
    val selicCache: SelicCache? = null,
    val selicStatus: SelicUiStatus = SelicUiStatus(),
    val planejamento: PlanejamentoPrefs = PlanejamentoPrefs(),
    val tema: TemaApp = TemaApp.SISTEMA,
    val resumoCarteira: ResumoCarteira = ResumoCarteira(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, emptyList()),
    val resultadoMeta: ResultadoMeta = ResultadoMeta.MetaIndefinida,
    val historicoMensal: List<PontoHistoricoMensal> = emptyList(),
    val tabelaAnual: List<ResumoAnual> = emptyList(),
    val simuladorParams: SimuladorParams = SimuladorParams(),
    val resultadoSimulacao: ResultadoSimulacao = CalculadoraFinanceira.simular(0.0, 500.0, 10, 0.0, 50000.0)
) {
    val selicAnualEfetiva: Double
        get() = selicCache?.selicAnualPercent ?: 0.0

    val taxaMensalEquivalentePercent: Double
        get() = CalculadoraFinanceira.taxaAnualParaMensal(selicAnualEfetiva) * 100.0

    val taxaSimuladorEfetiva: Double
        get() = if (simuladorParams.usarOutraTaxa) {
            simuladorParams.taxaCustomAnualPercent
        } else {
            selicAnualEfetiva
        }
}

class MeusAportesViewModel(
    private val repository: AportesRepository
) : ViewModel() {

    private val selicStatusFlow = MutableStateFlow(SelicUiStatus(carregando = true))
    private val simuladorParamsFlow = MutableStateFlow(SimuladorParams())

    private val baseDataFlow = combine(
        repository.aportesFlow,
        repository.selicCacheFlow,
        repository.planejamentoFlow,
        repository.temaFlow
    ) { aportes, selicCache, planejamento, tema ->
        QuadData(aportes, selicCache, planejamento, tema)
    }

    val uiState: StateFlow<MeusAportesUiState> = combine(
        baseDataFlow,
        selicStatusFlow,
        simuladorParamsFlow
    ) { base, selicStatus, simParams ->
        val selicAnual = base.selicCache?.selicAnualPercent ?: 0.0
        val hoje = LocalDate.now()

        val resumo = CalculadoraFinanceira.calcularResumoCarteira(
            aportes = base.aportes,
            selicAnualPercent = selicAnual,
            dataReferencia = hoje
        )

        val resultadoMeta = CalculadoraFinanceira.projetarMeta(
            saldoInicial = resumo.saldoAtual,
            aporteMensal = base.planejamento.aporteMensalPlanejado,
            meta = base.planejamento.metaValor,
            selicAnualPercent = selicAnual,
            dataBase = hoje
        )

        val historicoMensal = CalculadoraFinanceira.calcularHistoricoMensal(
            aportes = base.aportes,
            selicAnualPercent = selicAnual,
            hoje = hoje
        )

        val tabelaAnual = CalculadoraFinanceira.calcularTabelaAnual(
            aportes = base.aportes,
            selicAnualPercent = selicAnual,
            hoje = hoje
        )

        val paramsEfetivos = if (!simParams.inicializadoComPrefs) {
            simParams.copy(
                valorInicial = resumo.saldoAtual,
                aporteMensal = base.planejamento.aporteMensalPlanejado,
                meta = base.planejamento.metaValor,
                taxaCustomAnualPercent = if (selicAnual > 0.0) selicAnual else 10.0
            )
        } else {
            simParams
        }

        val taxaSim = if (paramsEfetivos.usarOutraTaxa) {
            paramsEfetivos.taxaCustomAnualPercent
        } else {
            selicAnual
        }

        val resultadoSim = CalculadoraFinanceira.simular(
            valorInicial = paramsEfetivos.valorInicial,
            aporteMensal = paramsEfetivos.aporteMensal,
            prazoAnos = paramsEfetivos.prazoAnos,
            selicAnualPercent = taxaSim,
            meta = paramsEfetivos.meta,
            dataBase = hoje
        )

        MeusAportesUiState(
            selicCache = base.selicCache,
            selicStatus = selicStatus,
            planejamento = base.planejamento,
            tema = base.tema,
            resumoCarteira = resumo,
            resultadoMeta = resultadoMeta,
            historicoMensal = historicoMensal,
            tabelaAnual = tabelaAnual,
            simuladorParams = paramsEfetivos,
            resultadoSimulacao = resultadoSim
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MeusAportesUiState()
    )

    init {
        atualizarSelic()
    }

    fun atualizarSelic() {
        viewModelScope.launch {
            selicStatusFlow.update {
                it.copy(carregando = true, mensagemErroRede = null)
            }
            when (val resultado = repository.atualizarSelic()) {
                is SelicSyncResult.AtualizadoOnline -> {
                    selicStatusFlow.value = SelicUiStatus(
                        carregando = false,
                        modoOfflineComCache = false,
                        mensagemErroRede = null
                    )
                }

                is SelicSyncResult.UsandoCacheOffline -> {
                    selicStatusFlow.value = SelicUiStatus(
                        carregando = false,
                        modoOfflineComCache = true,
                        mensagemErroRede = resultado.avisoErro
                    )
                }

                is SelicSyncResult.ErroSemCache -> {
                    selicStatusFlow.value = SelicUiStatus(
                        carregando = false,
                        modoOfflineComCache = false,
                        mensagemErroRede = resultado.mensagemErro
                    )
                }
            }
        }
    }

    fun adicionarAporte(valor: Double, data: LocalDate, descricao: String) {
        viewModelScope.launch {
            repository.adicionarAporte(valor, data, descricao)
        }
    }

    fun atualizarAporte(id: Long, valor: Double, data: LocalDate, descricao: String) {
        viewModelScope.launch {
            repository.atualizarAporte(id, valor, data, descricao)
        }
    }

    fun excluirAporte(aporte: AporteEntity) {
        viewModelScope.launch {
            repository.excluirAporte(aporte)
        }
    }

    fun salvarPlanejamento(aporteMensal: Double, meta: Double) {
        viewModelScope.launch {
            repository.salvarPlanejamento(aporteMensal, meta)
        }
    }

    fun alternarTema() {
        val atual = uiState.value.tema
        val proximo = when (atual) {
            TemaApp.SISTEMA -> TemaApp.CLARO
            TemaApp.CLARO -> TemaApp.ESCURO
            TemaApp.ESCURO -> TemaApp.SISTEMA
        }
        viewModelScope.launch {
            repository.salvarTema(proximo)
        }
    }

    fun atualizarSimulador(transform: (SimuladorParams) -> SimuladorParams) {
        val baseAtual = uiState.value.simuladorParams.copy(inicializadoComPrefs = true)
        simuladorParamsFlow.value = transform(baseAtual).copy(inicializadoComPrefs = true)
    }

    fun sincronizarSimuladorComCarteira() {
        val estado = uiState.value
        simuladorParamsFlow.value = SimuladorParams(
            valorInicial = estado.resumoCarteira.saldoAtual,
            aporteMensal = estado.planejamento.aporteMensalPlanejado,
            prazoAnos = estado.simuladorParams.prazoAnos,
            meta = estado.planejamento.metaValor,
            usarOutraTaxa = false,
            taxaCustomAnualPercent = estado.selicAnualEfetiva.takeIf { it > 0.0 } ?: 10.0,
            inicializadoComPrefs = true
        )
    }

    fun gerarResumoParaCompartilhar(): String {
        val state = uiState.value
        val dataAtualizacao = state.selicCache?.dataAtualizacaoLocal?.ifBlank {
            state.selicCache.dataReferenciaBcb
        } ?: "--/--/----"

        return ExportadorDados.gerarResumoTexto(
            resumo = state.resumoCarteira,
            selicAnualPercent = state.selicAnualEfetiva,
            dataAtualizacaoSelic = dataAtualizacao,
            aporteMensalPlanejado = state.planejamento.aporteMensalPlanejado,
            metaValor = state.planejamento.metaValor,
            resultadoMeta = state.resultadoMeta
        )
    }

    fun gerarCsvParaExportar(): String {
        val state = uiState.value
        return ExportadorDados.gerarCsvAportes(
            aportesCorrigidos = state.resumoCarteira.aportesCorrigidos,
            selicAnualPercent = state.selicAnualEfetiva
        )
    }

    private data class QuadData(
        val aportes: List<AporteEntity>,
        val selicCache: SelicCache?,
        val planejamento: PlanejamentoPrefs,
        val tema: TemaApp
    )

    companion object {
        fun factory(repository: AportesRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MeusAportesViewModel(repository) as T
                }
            }
    }
}
