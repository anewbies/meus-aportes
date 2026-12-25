package com.meusaportes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.meusaportes.app.data.local.TemaApp
import com.meusaportes.app.ui.screens.AportesScreen
import com.meusaportes.app.ui.screens.EvolucaoScreen
import com.meusaportes.app.ui.screens.InicioScreen
import com.meusaportes.app.ui.screens.SimuladorScreen
import com.meusaportes.app.ui.theme.MeusAportesTheme
import com.meusaportes.app.ui.util.CompartilhamentoHelper
import com.meusaportes.app.ui.viewmodel.MeusAportesViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MeusAportesApp

        setContent {
            val viewModel: MeusAportesViewModel = viewModel(
                factory = MeusAportesViewModel.factory(app.container.aportesRepository)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MeusAportesTheme(temaApp = uiState.tema) {
                MeusAportesRoot(
                    viewModel = viewModel
                )
            }
        }
    }
}

private enum class AbaNavegacao(
    val rota: String,
    val titulo: String,
    val icone: ImageVector
) {
    INICIO("inicio", "Início", Icons.Outlined.Home),
    APORTES("aportes", "Aportes", Icons.Outlined.AccountBalanceWallet),
    SIMULADOR("simulador", "Simulador", Icons.Outlined.Tune),
    EVOLUCAO("evolucao", "Evolução", Icons.Outlined.Timeline)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeusAportesRoot(
    viewModel: MeusAportesViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rotaAtual = backStackEntry?.destination?.route ?: AbaNavegacao.INICIO.rota

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var menuAberto by remember { mutableStateOf(false) }

    fun navegarPara(rota: String) {
        navController.navigate(rota) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun compartilharResumo() {
        val resumo = viewModel.gerarResumoParaCompartilhar()
        CompartilhamentoHelper.compartilharTexto(context, resumo)
    }

    fun exportarCsv() {
        if (uiState.resumoCarteira.aportesCorrigidos.isEmpty()) {
            scope.launch {
                snackbarHostState.showSnackbar("Cadastre pelo menos um aporte para exportar o CSV.")
            }
            return
        }
        val csv = viewModel.gerarCsvParaExportar()
        val resultado = CompartilhamentoHelper.exportarECompartilharCsv(context, csv)
        if (resultado.isFailure) {
            scope.launch {
                snackbarHostState.showSnackbar("Não foi possível exportar o arquivo CSV.")
            }
        }
    }

    val iconeTema = when (uiState.tema) {
        TemaApp.SISTEMA -> Icons.Outlined.BrightnessAuto
        TemaApp.CLARO -> Icons.Outlined.LightMode
        TemaApp.ESCURO -> Icons.Outlined.DarkMode
    }
    val descricaoTema = when (uiState.tema) {
        TemaApp.SISTEMA -> "Tema automático do sistema (toque para alternar)"
        TemaApp.CLARO -> "Tema claro (toque para alternar)"
        TemaApp.ESCURO -> "Tema escuro (toque para alternar)"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val tituloAba = AbaNavegacao.entries.firstOrNull { it.rota == rotaAtual }?.titulo
                    Text(if (rotaAtual == AbaNavegacao.INICIO.rota) "Meus Aportes" else tituloAba ?: "Meus Aportes")
                },
                actions = {
                    IconButton(onClick = { viewModel.alternarTema() }) {
                        Icon(
                            imageVector = iconeTema,
                            contentDescription = descricaoTema
                        )
                    }
                    IconButton(onClick = { menuAberto = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Mais opções"
                        )
                    }
                    DropdownMenu(
                        expanded = menuAberto,
                        onDismissRequest = { menuAberto = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Compartilhar resumo") },
                            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                            onClick = {
                                menuAberto = false
                                compartilharResumo()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Exportar aportes (CSV)") },
                            leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                            onClick = {
                                menuAberto = false
                                exportarCsv()
                            }
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AbaNavegacao.entries.forEach { aba ->
                    val selecionada = rotaAtual == aba.rota
                    NavigationBarItem(
                        selected = selecionada,
                        onClick = { navegarPara(aba.rota) },
                        icon = {
                            Icon(
                                imageVector = aba.icone,
                                contentDescription = aba.titulo
                            )
                        },
                        label = { Text(aba.titulo) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AbaNavegacao.INICIO.rota,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AbaNavegacao.INICIO.rota) {
                InicioScreen(
                    uiState = uiState,
                    onAtualizarSelic = { viewModel.atualizarSelic() },
                    onSalvarPlanejamento = { aporte, meta ->
                        viewModel.salvarPlanejamento(aporte, meta)
                        scope.launch {
                            snackbarHostState.showSnackbar("Planejamento atualizado.")
                        }
                    },
                    onIrParaAportes = { navegarPara(AbaNavegacao.APORTES.rota) },
                    onCompartilharResumo = ::compartilharResumo,
                    onExportarCsv = ::exportarCsv
                )
            }

            composable(AbaNavegacao.APORTES.rota) {
                AportesScreen(
                    uiState = uiState,
                    onAdicionarAporte = { valor, data, desc ->
                        viewModel.adicionarAporte(valor, data, desc)
                        scope.launch {
                            snackbarHostState.showSnackbar("Aporte salvo.")
                        }
                    },
                    onAtualizarAporte = { id, valor, data, desc ->
                        viewModel.atualizarAporte(id, valor, data, desc)
                        scope.launch {
                            snackbarHostState.showSnackbar("Aporte atualizado.")
                        }
                    },
                    onExcluirAporte = { aporte ->
                        viewModel.excluirAporte(aporte)
                        scope.launch {
                            snackbarHostState.showSnackbar("Aporte excluído.")
                        }
                    }
                )
            }

            composable(AbaNavegacao.SIMULADOR.rota) {
                SimuladorScreen(
                    uiState = uiState,
                    onAtualizarSimulador = { transform ->
                        viewModel.atualizarSimulador(transform)
                    },
                    onUsarDadosCarteira = {
                        viewModel.sincronizarSimuladorComCarteira()
                        scope.launch {
                            snackbarHostState.showSnackbar("Simulador preenchido com os dados da sua carteira.")
                        }
                    }
                )
            }

            composable(AbaNavegacao.EVOLUCAO.rota) {
                EvolucaoScreen(
                    uiState = uiState,
                    onIrParaAportes = { navegarPara(AbaNavegacao.APORTES.rota) }
                )
            }
        }
    }
}
