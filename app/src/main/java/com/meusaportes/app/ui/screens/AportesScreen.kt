package com.meusaportes.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.meusaportes.app.data.local.AporteEntity
import com.meusaportes.app.domain.AporteCorrigido
import com.meusaportes.app.domain.FormatadoresBr
import com.meusaportes.app.ui.components.AvisoEstimativaBrutaCard
import com.meusaportes.app.ui.viewmodel.MeusAportesUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun AportesScreen(
    uiState: MeusAportesUiState,
    onAdicionarAporte: (valor: Double, data: LocalDate, descricao: String) -> Unit,
    onAtualizarAporte: (id: Long, valor: Double, data: LocalDate, descricao: String) -> Unit,
    onExcluirAporte: (AporteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var mostrarDialogNovo by remember { mutableStateOf(false) }
    var aporteEmEdicao by remember { mutableStateOf<AporteEntity?>(null) }
    var aporteParaExcluir by remember { mutableStateOf<AporteEntity?>(null) }

    val aportesCorrigidos = uiState.resumoCarteira.aportesCorrigidos

    Box(modifier = modifier.fillMaxSize()) {
        if (aportesCorrigidos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Savings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Nenhum aporte cadastrado ainda",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Registre seus aportes (Tesouro Selic, CDB, Poupança, reserva…) para acompanhar a evolução corrigida pela Selic.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { mostrarDialogNovo = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Adicionar primeiro aporte")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${aportesCorrigidos.size} ${if (aportesCorrigidos.size == 1) "aporte" else "aportes"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Aportado: ${FormatadoresBr.formatarMoeda(uiState.resumoCarteira.totalAportado)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Saldo estimado",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatadoresBr.formatarMoeda(uiState.resumoCarteira.saldoAtual),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                items(aportesCorrigidos, key = { it.aporte.id }) { item ->
                    CardAporteItem(
                        item = item,
                        onEditar = { aporteEmEdicao = item.aporte },
                        onExcluir = { aporteParaExcluir = item.aporte }
                    )
                }

                item {
                    AvisoEstimativaBrutaCard()
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { mostrarDialogNovo = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Novo aporte") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (mostrarDialogNovo) {
        DialogFormularioAporte(
            titulo = "Novo aporte",
            aporteInicial = null,
            onDismiss = { mostrarDialogNovo = false },
            onConfirmar = { valor, data, desc ->
                onAdicionarAporte(valor, data, desc)
                mostrarDialogNovo = false
            }
        )
    }

    aporteEmEdicao?.let { editando ->
        DialogFormularioAporte(
            titulo = "Editar aporte",
            aporteInicial = editando,
            onDismiss = { aporteEmEdicao = null },
            onConfirmar = { valor, data, desc ->
                onAtualizarAporte(editando.id, valor, data, desc)
                aporteEmEdicao = null
            }
        )
    }

    aporteParaExcluir?.let { excluindo ->
        AlertDialog(
            onDismissRequest = { aporteParaExcluir = null },
            title = { Text("Excluir aporte?") },
            text = {
                val nome = excluindo.descricao.ifBlank { "Aporte" }
                Text("Deseja remover \"$nome\" de ${FormatadoresBr.formatarMoeda(excluindo.valor)} em ${FormatadoresBr.formatarData(excluindo.data)}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExcluirAporte(excluindo)
                        aporteParaExcluir = null
                    }
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { aporteParaExcluir = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CardAporteItem(
    item: AporteCorrigido,
    onEditar: () -> Unit,
    onExcluir: () -> Unit
) {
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.aporte.descricao.ifBlank { "Aporte" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${FormatadoresBr.formatarData(item.aporte.data)} • ${item.diasCorridos} ${if (item.diasCorridos == 1L) "dia corrido" else "dias corridos"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(onClick = onEditar) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar aporte"
                        )
                    }
                    IconButton(onClick = onExcluir) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Excluir aporte",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Aportado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatadoresBr.formatarMoeda(item.aporte.valor),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Rendimento",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "+${FormatadoresBr.formatarMoeda(item.rendimento)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Atual estimado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatadoresBr.formatarMoeda(item.saldoAtual),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DialogFormularioAporte(
    titulo: String,
    aporteInicial: AporteEntity?,
    onDismiss: () -> Unit,
    onConfirmar: (valor: Double, data: LocalDate, descricao: String) -> Unit
) {
    var valorTexto by remember {
        mutableStateOf(
            aporteInicial?.let { FormatadoresBr.formatarDecimalEntrada(it.valor) } ?: ""
        )
    }
    var dataSelecionada by remember {
        mutableStateOf(aporteInicial?.data ?: LocalDate.now())
    }
    var descricaoTexto by remember {
        mutableStateOf(aporteInicial?.descricao ?: "")
    }
    var erroMensagem by remember { mutableStateOf<String?>(null) }
    var mostrarDatePicker by remember { mutableStateOf(false) }

    val sugestoes = listOf("Tesouro Selic", "CDB", "Poupança", "Reserva", "LCI/LCA")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = valorTexto,
                    onValueChange = {
                        valorTexto = it
                        erroMensagem = null
                    },
                    label = { Text("Valor do aporte (R$)") },
                    prefix = { Text("R$ ") },
                    placeholder = { Text("Ex.: 500,00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = FormatadoresBr.formatarData(dataSelecionada),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Data do aporte") },
                        trailingIcon = {
                            IconButton(onClick = { mostrarDatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Selecionar data"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { mostrarDatePicker = true }
                    )
                }

                OutlinedTextField(
                    value = descricaoTexto,
                    onValueChange = { descricaoTexto = it },
                    label = { Text("Descrição (opcional)") },
                    placeholder = { Text("Ex.: Tesouro Selic, CDB, Poupança") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    sugestoes.forEach { chip ->
                        AssistChip(
                            onClick = { descricaoTexto = chip },
                            label = { Text(chip) }
                        )
                    }
                }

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
                    val valor = FormatadoresBr.parseValorMonetario(valorTexto)
                    if (valor == null || valor <= 0.0) {
                        erroMensagem = "Informe um valor maior que R$ 0,00."
                    } else {
                        onConfirmar(valor, dataSelecionada, descricaoTexto)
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

    if (mostrarDatePicker) {
        val initialMillis = remember(dataSelecionada) {
            dataSelecionada.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dataSelecionada = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
