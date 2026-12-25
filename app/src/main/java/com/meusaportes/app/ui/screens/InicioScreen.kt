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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meusaportes.app.domain.FormatadoresBr
import com.meusaportes.app.domain.ResultadoMeta
import com.meusaportes.app.ui.components.AvisoEstimativaBrutaCard
import com.meusaportes.app.ui.components.CardStatusSelic
import com.meusaportes.app.ui.viewmodel.MeusAportesUiState

@Composable
fun InicioScreen(
    uiState: MeusAportesUiState,
    onAtualizarSelic: () -> Unit,
    onSalvarPlanejamento: (aporteMensal: Double, meta: Double) -> Unit,
    onIrParaAportes: () -> Unit,
    onCompartilharResumo: () -> Unit,
    onExportarCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarDialogPlanejamento by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CardStatusSelic(
                selicCache = uiState.selicCache,
                selicStatus = uiState.selicStatus,
                taxaMensalEquivalentePercent = uiState.taxaMensalEquivalentePercent,
                onAtualizar = onAtualizarSelic
            )
        }

        item {
            CardResumoSaldo(
                uiState = uiState,
                onIrParaAportes = onIrParaAportes
            )
        }

        item {
            CardRendaPassiva(uiState = uiState)
        }

        item {
            CardMetaRecorrente(
                uiState = uiState,
                onEditarPlanejamento = { mostrarDialogPlanejamento = true }
            )
        }

        item {
            CardExportacao(
                temAportes = uiState.resumoCarteira.aportesCorrigidos.isNotEmpty(),
                onCompartilharResumo = onCompartilharResumo,
                onExportarCsv = onExportarCsv
            )
        }

        item {
            AvisoEstimativaBrutaCard()
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (mostrarDialogPlanejamento) {
        DialogEditarPlanejamento(
            aporteAtual = uiState.planejamento.aporteMensalPlanejado,
            metaAtual = uiState.planejamento.metaValor,
            onDismiss = { mostrarDialogPlanejamento = false },
            onConfirmar = { novoAporte, novaMeta ->
                onSalvarPlanejamento(novoAporte, novaMeta)
                mostrarDialogPlanejamento = false
            }
        )
    }
}

@Composable
private fun CardResumoSaldo(
    uiState: MeusAportesUiState,
    onIrParaAportes: () -> Unit
) {
    val resumo = uiState.resumoCarteira

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saldo atual estimado (bruto)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (resumo.rentabilidadePercentual > 0.0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "+${FormatadoresBr.formatarPercentual(resumo.rentabilidadePercentual)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = FormatadoresBr.formatarMoeda(resumo.saldoAtual),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f))
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total aportado",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FormatadoresBr.formatarMoeda(resumo.totalAportado),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rendimentos acumulados",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "+${FormatadoresBr.formatarMoeda(resumo.rendimentosAcumulados)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onIrParaAportes,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (resumo.aportesCorrigidos.isEmpty()) "Registrar primeiro aporte"
                    else "Gerenciar aportes (${resumo.aportesCorrigidos.size})"
                )
            }
        }
    }
}

@Composable
private fun CardRendaPassiva(uiState: MeusAportesUiState) {
    val resumo = uiState.resumoCarteira
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Renda passiva estimada",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${FormatadoresBr.formatarMoeda(resumo.rendaPassivaMensal)} / mês",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Quanto seu saldo atual renderia por mês apenas com a Selic (${FormatadoresBr.formatarPercentual(uiState.taxaMensalEquivalentePercent)} a.m.), sem novos aportes. Equivalente a ${FormatadoresBr.formatarMoeda(resumo.rendaPassivaAnual)}/ano (bruto).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CardMetaRecorrente(
    uiState: MeusAportesUiState,
    onEditarPlanejamento: () -> Unit
) {
    val planejamento = uiState.planejamento
    val saldoAtual = uiState.resumoCarteira.saldoAtual
    val progresso = if (planejamento.metaValor > 0.0) {
        (saldoAtual / planejamento.metaValor).toFloat().coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Aporte mensal e meta",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(onClick = onEditarPlanejamento) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar aporte mensal e meta",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aporte mensal planejado",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatadoresBr.formatarMoeda(planejamento.aporteMensalPlanejado),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Meta (objetivo)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatadoresBr.formatarMoeda(planejamento.metaValor),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (planejamento.metaValor > 0.0) {
                Spacer(modifier = Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { progresso },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${FormatadoresBr.formatarPercentual(progresso * 100.0)} da meta alcançada",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    val textoProjecao = when (val res = uiState.resultadoMeta) {
                        is ResultadoMeta.MetaAtingida ->
                            "Parabéns! Sua meta de ${FormatadoresBr.formatarMoeda(res.meta)} já foi atingida."

                        is ResultadoMeta.Projetada ->
                            "Você atinge a meta em ${res.meses} meses (${FormatadoresBr.formatarPrazoMeses(res.meses)}). Data estimada: ${FormatadoresBr.formatarMesAnoExtenso(res.dataEstimada)}."

                        is ResultadoMeta.MaisDeCemAnos ->
                            "No ritmo atual, a meta levaria mais de 100 anos. Aumente o aporte mensal planejado ou ajuste o objetivo."

                        is ResultadoMeta.SemEvolucao ->
                            "Informe um aporte mensal planejado acima de R$ 0,00 para calcular quando atingirá a meta."

                        is ResultadoMeta.MetaIndefinida ->
                            "Defina um valor de meta para projetar quando você chegará ao seu objetivo."
                    }
                    Text(
                        text = textoProjecao,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun CardExportacao(
    temAportes: Boolean,
    onCompartilharResumo: () -> Unit,
    onExportarCsv: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Exportar e compartilhar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Compartilhe um resumo em texto ou exporte todos os seus aportes em formato CSV.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onCompartilharResumo,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resumo")
                }

                OutlinedButton(
                    onClick = onExportarCsv,
                    enabled = temAportes,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar CSV")
                }
            }
        }
    }
}

@Composable
private fun DialogEditarPlanejamento(
    aporteAtual: Double,
    metaAtual: Double,
    onDismiss: () -> Unit,
    onConfirmar: (Double, Double) -> Unit
) {
    var aporteTexto by remember { mutableStateOf(FormatadoresBr.formatarDecimalEntrada(aporteAtual)) }
    var metaTexto by remember { mutableStateOf(FormatadoresBr.formatarDecimalEntrada(metaAtual)) }
    var erroMensagem by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aporte mensal e meta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = aporteTexto,
                    onValueChange = {
                        aporteTexto = it
                        erroMensagem = null
                    },
                    label = { Text("Aporte mensal planejado (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = metaTexto,
                    onValueChange = {
                        metaTexto = it
                        erroMensagem = null
                    },
                    label = { Text("Meta — valor objetivo (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (erroMensagem != null) {
                    Text(
                        text = erroMensagem!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val aporte = FormatadoresBr.parseValorMonetario(aporteTexto)
                    val meta = FormatadoresBr.parseValorMonetario(metaTexto)
                    when {
                        aporte == null || aporte < 0.0 ->
                            erroMensagem = "Informe um valor válido para o aporte mensal."
                        meta == null || meta < 0.0 ->
                            erroMensagem = "Informe um valor válido para a meta."
                        else -> onConfirmar(aporte, meta)
                    }
                }
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
