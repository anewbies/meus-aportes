package com.meusaportes.app.ui.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object CompartilhamentoHelper {

    fun compartilharTexto(context: Context, texto: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Meus Aportes — Resumo Financeiro")
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        val chooser = Intent.createChooser(intent, "Compartilhar resumo")
        context.startActivity(chooser)
    }

    fun exportarECompartilharCsv(context: Context, conteudoCsv: String): Result<File> = runCatching {
        val pastaExports = File(context.cacheDir, "exports").apply { mkdirs() }
        val sufixoData = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val arquivo = File(pastaExports, "meus-aportes-$sufixoData.csv")
        arquivo.writeText(conteudoCsv, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            arquivo
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Meus Aportes — Exportação CSV")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, "Exportar aportes em CSV")
        context.startActivity(chooser)
        arquivo
    }
}
