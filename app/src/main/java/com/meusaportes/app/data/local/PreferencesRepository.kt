package com.meusaportes.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "meus_aportes_prefs")

enum class TemaApp {
    SISTEMA,
    CLARO,
    ESCURO
}

data class SelicCache(
    val selicAnualPercent: Double,
    val dataReferenciaBcb: String,
    val dataAtualizacaoLocal: String,
    val selicMensalAcumuladaPercent: Double? = null,
    val selicMensalAcumuladaData: String? = null
)

data class PlanejamentoPrefs(
    val aporteMensalPlanejado: Double = 500.0,
    val metaValor: Double = 50000.0
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SELIC_ANUAL = doublePreferencesKey("selic_anual_percent")
        val SELIC_DATA_REFERENCIA = stringPreferencesKey("selic_data_referencia")
        val SELIC_ATUALIZADO_EM = stringPreferencesKey("selic_atualizado_em")
        val SELIC_MENSAL_ACUMULADA = doublePreferencesKey("selic_mensal_acumulada_percent")
        val SELIC_MENSAL_ACUMULADA_DATA = stringPreferencesKey("selic_mensal_acumulada_data")
        val APORTE_MENSAL_PLANEJADO = doublePreferencesKey("aporte_mensal_planejado")
        val META_VALOR = doublePreferencesKey("meta_valor")
        val TEMA_APP = stringPreferencesKey("tema_app")
    }

    val selicCacheFlow: Flow<SelicCache?> = context.dataStore.data.map { prefs ->
        val anual = prefs[Keys.SELIC_ANUAL] ?: return@map null
        val atualizado = prefs[Keys.SELIC_ATUALIZADO_EM] ?: ""
        val ref = prefs[Keys.SELIC_DATA_REFERENCIA] ?: atualizado
        SelicCache(
            selicAnualPercent = anual,
            dataReferenciaBcb = ref,
            dataAtualizacaoLocal = atualizado,
            selicMensalAcumuladaPercent = prefs[Keys.SELIC_MENSAL_ACUMULADA],
            selicMensalAcumuladaData = prefs[Keys.SELIC_MENSAL_ACUMULADA_DATA]
        )
    }

    val planejamentoFlow: Flow<PlanejamentoPrefs> = context.dataStore.data.map { prefs ->
        PlanejamentoPrefs(
            aporteMensalPlanejado = prefs[Keys.APORTE_MENSAL_PLANEJADO] ?: 500.0,
            metaValor = prefs[Keys.META_VALOR] ?: 50000.0
        )
    }

    val temaFlow: Flow<TemaApp> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.TEMA_APP]) {
            TemaApp.CLARO.name -> TemaApp.CLARO
            TemaApp.ESCURO.name -> TemaApp.ESCURO
            else -> TemaApp.SISTEMA
        }
    }

    suspend fun obterSelicCache(): SelicCache? = selicCacheFlow.first()

    suspend fun salvarSelicCache(cache: SelicCache) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELIC_ANUAL] = cache.selicAnualPercent
            prefs[Keys.SELIC_DATA_REFERENCIA] = cache.dataReferenciaBcb
            prefs[Keys.SELIC_ATUALIZADO_EM] = cache.dataAtualizacaoLocal
            if (cache.selicMensalAcumuladaPercent != null) {
                prefs[Keys.SELIC_MENSAL_ACUMULADA] = cache.selicMensalAcumuladaPercent
            }
            if (cache.selicMensalAcumuladaData != null) {
                prefs[Keys.SELIC_MENSAL_ACUMULADA_DATA] = cache.selicMensalAcumuladaData
            }
        }
    }

    suspend fun salvarPlanejamento(aporteMensal: Double, meta: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APORTE_MENSAL_PLANEJADO] = aporteMensal.coerceAtLeast(0.0)
            prefs[Keys.META_VALOR] = meta.coerceAtLeast(0.0)
        }
    }

    suspend fun salvarTema(tema: TemaApp) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TEMA_APP] = tema.name
        }
    }
}
