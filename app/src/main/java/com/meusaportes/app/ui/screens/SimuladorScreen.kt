package com.meusaportes.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meusaportes.app.domain.CalculadoraFinanceira
import com.meusaportes.app.domain.FormatadoresBr
import com.meusaportes.app.domain.ResultadoMeta
import com.meusaportes.app.ui.components.AvisoEstimativaBrutaCard
import com.meusaportes.app.ui.components.GraficoSimulador
import com.meusaportes.app.ui.viewmodel.MeusAportesUiState
import com.meusaportes.app.ui.viewmodel.SimuladorParams
import kotlin.math.roundToInt

@Composable
fun SimuladorScreen(
    uiState: MeusAportesUiState,
    onAtualizarSimulador: ((SimuladorParams) -> SimuladorParams) -> Unit,
    onUsarDadosCarteira: () -> Unit,
    modifier: Modifier = Modifier
) {
    val params = uiState.simuladorParams
    val resultado = uiState.resultadoSimulacao
    val taxaUsada = uiState.taxaSimuladorEfetiva
    val taxaMensalUsada = CalculadoraFinanceira.taxaAnualParaMensal(taxaUsada) * 100.0

    var valorInicialTexto by remember { mutableStateOf(FormatadoresBr.formatarDecimalEntrada(params.valorInicial)) }
    var aporteMensalTexto by remember { mutableStateOf(FormatadoresBr.formatarDecimalEntrada(params.aporteMensal)) }
    var metaTexto by remember { mutableStateOf(FormatadoresBr.formatarDecimalEntrada(params.meta)) }
    var taxaCustomTexto by remember { mutableStateOf(FormatadoresBr.formatarDecimalEntrada(params.taxaCustomAnualPercent)) }

    LaunchedEffect(params.valorInicial) {
        val parsed = FormatadoresBr.parseValorMonetario(valorInicialTexto)
        if (parsed == null || kotlin.math.abs(parsed - params.valorInicial) > 0.01) {
            valorInicialTexto = FormatadoresBr.formatarDecimalEntrada(params.valorInicial)
        }
    }
    LaunchedEffect(params.aporteMensal) {
        val parsed = FormatadoresBr.parseValorMonetario(aporteMensalTexto)
        if (parsed == null || kotlin.math.abs(parsed - params.aporteMensal) > 0.01) {
            aporteMensalTexto = FormatadoresBr.formatarDecimalEntrada(params.aporteMensal)
        }
    }
    LaunchedEffect(params.meta) {
        val parsed = FormatadoresBr.parseValorMonetario(metaTexto)
        if (parsed == null || kotlin.math.abs(parsed - params.meta) > 0.01) {
            metaTexto = FormatadoresBr.formatarDecimalEntrada(params.meta)
        }
    }
    LaunchedEffect(params.taxaCustomAnualPercent) {
        val parsed = FormatadoresBr.parseValorMonetario(taxaCustomTexto)
        if (parsed == null || kotlin.math.abs(parsed - params.taxaCustomAnualPercent) > 0.01) {
            taxaCustomTexto = FormatadoresBr.formatarDecimalEntrada(params.taxaCustomAnualPercent)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Evolução projetada (${params.prazoAnos} ${if (params.prazoAnos == 1) "ano" else "anos"})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Taxa aplicada: ${FormatadoresBr.formatarPercentual(taxaUsada)} a.a. (${FormatadoresBr.formatarPercentual(taxaMensalUsada)} a.m.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GraficoSimulador(
                        pontos = resultado.pontos,
                        meta = params.meta
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Saldo final estimado (bruto)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = FormatadoresBr.formatarMoeda(resultado.saldoFinal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Só aportes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = FormatadoresBr.formatarMoeda(resultado.totalAportadoFinal),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rendimentos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "+${FormatadoresBr.formatarMoeda(resultado.rendimentosFinal)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Renda passiva ao final: ${FormatadoresBr.formatarMoeda(resultado.rendaPassivaMensalFinal)}/mês",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    val linhaMeta = when (val m = resultado.resultadoMeta) {
                        is ResultadoMeta.MetaAtingida -> "Meta já atingida no valor inicial."
                        is ResultadoMeta.Projetada -> "Atinge a meta em ${m.meses} meses (${FormatadoresBr.formatarPrazoMeses(m.meses)}) — ${FormatadoresBr.formatarMesAnoExtenso(m.dataEstimada)}."
                        is ResultadoMeta.MaisDeCemAnos -> "Meta acima de 100 anos nessa simulação."
                        else -> null
                    }
                    if (linhaMeta != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = linhaMeta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parâmetros da simulação",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = onUsarDadosCarteira) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Usar carteira")
                        }
                    }

                    // Valor inicial
                    Column {
                        OutlinedTextField(
                            value = valorInicialTexto,
                            onValueChange = { texto ->
                                valorInicialTexto = texto
                                FormatadoresBr.parseValorMonetario(texto)?.let { v ->
                                    if (v >= 0.0) {
                                        onAtualizarSimulador { it.copy(valorInicial = v) }
                                    }
                                }
                            },
                            label = { Text("Valor inicial (R$)") },
                            prefix = { Text("R$ ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Slider(
                            value = params.valorInicial.toFloat().coerceIn(0f, 200_000f),
                            onValueChange = { v ->
                                val arredondado = (v / 500f).roundToInt() * 500.0
                                onAtualizarSimulador { it.copy(valorInicial = arredondado) }
                            },
                            valueRange = 0f..200_000f
                        )
                    }

                    // Aporte mensal
                    Column {
                        OutlinedTextField(
                            value = aporteMensalTexto,
                            onValueChange = { texto ->
                                aporteMensalTexto = texto
                                FormatadoresBr.parseValorMonetario(texto)?.let { v ->
                                    if (v >= 0.0) {
                                        onAtualizarSimulador { it.copy(aporteMensal = v) }
                                    }
                                }
                            },
                            label = { Text("Aporte mensal (R$)") },
                            prefix = { Text("R$ ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Slider(
                            value = params.aporteMensal.toFloat().coerceIn(0f, 10_000f),
                            onValueChange = { v ->
                                val arredondado = (v / 50f).roundToInt() * 50.0
                                onAtualizarSimulador { it.copy(aporteMensal = arredondado) }
                            },
                            valueRange = 0f..10_000f
                        )
                    }

                    // Prazo em anos
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Prazo",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "${params.prazoAnos} ${if (params.prazoAnos == 1) "ano" else "anos"} (${params.prazoAnos * 12} meses)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = params.prazoAnos.toFloat().coerceIn(1f, 40f),
                            onValueChange = { v ->
                                onAtualizarSimulador { it.copy(prazoAnos = v.roundToInt().coerceIn(1, 40)) }
                            },
                            valueRange = 1f..40f,
                            steps = 38
                        )
                    }

                    // Meta
                    OutlinedTextField(
                        value = metaTexto,
                        onValueChange = { texto ->
                            metaTexto = texto
                            FormatadoresBr.parseValorMonetario(texto)?.let { v ->
                                if (v >= 0.0) {
                                    onAtualizarSimulador { it.copy(meta = v) }
                                }
                            }
                        },
                        label = { Text("Linha da meta no gráfico (R$)") },
                        prefix = { Text("R$ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    // Taxa Selic do BCB vs outra taxa opcional
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Usar outra taxa",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (params.usarOutraTaxa) {
                                            "Simulação com taxa personalizada"
                                        } else {
                                            "Padrão: Selic atual do Banco Central (${FormatadoresBr.formatarPercentual(uiState.selicAnualEfetiva)} a.a.)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = params.usarOutraTaxa,
                                    onCheckedChange = { ativar ->
                                        onAtualizarSimulador { it.copy(usarOutraTaxa = ativar) }
                                    }
                                )
                            }

                            if (params.usarOutraTaxa) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = taxaCustomTexto,
                                    onValueChange = { texto ->
                                        taxaCustomTexto = texto
                                        FormatadoresBr.parseValorMonetario(texto)?.let { v ->
                                            if (v in 0.0..100.0) {
                                                onAtualizarSimulador { it.copy(taxaCustomAnualPercent = v) }
                                            }
                                        }
                                    },
                                    label = { Text("Taxa anual simulada (% ao ano)") },
                                    suffix = { Text("% a.a.") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Slider(
                                    value = params.taxaCustomAnualPercent.toFloat().coerceIn(0f, 25f),
                                    onValueChange = { v ->
                                        val arredondada = (v * 4f).roundToInt() / 4.0
                                        onAtualizarSimulador { it.copy(taxaCustomAnualPercent = arredondada) }
                                    },
                                    valueRange = 0f..25f
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AvisoEstimativaBrutaCard()
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
