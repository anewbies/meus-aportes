package com.meusaportes.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meusaportes.app.domain.FormatadoresBr
import com.meusaportes.app.domain.PontoHistoricoMensal
import com.meusaportes.app.domain.PontoSimulacao
import com.meusaportes.app.ui.theme.ChartColors
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraficoSimulador(
    pontos: List<PontoSimulacao>,
    meta: Double,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val corTotal = if (isDark) ChartColors.CurvaTotalDark else ChartColors.CurvaTotalLight
    val corAportes = if (isDark) ChartColors.CurvaAportesDark else ChartColors.CurvaAportesLight
    val corMeta = if (isDark) ChartColors.LinhaMetaDark else ChartColors.LinhaMetaLight
    val corGrade = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val corTexto = MaterialTheme.colorScheme.onSurfaceVariant

    val density = LocalDensity.current
    val textSizePx = with(density) { 10.sp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ItemLegenda(cor = corTotal, texto = "Aportes + rendimentos")
            ItemLegenda(cor = corAportes, texto = "Só aportes", tracejado = true)
            if (meta > 0.0) {
                ItemLegenda(cor = corMeta, texto = "Meta", tracejado = true)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pontos.size < 2) {
            Text(
                text = "Ajuste os parâmetros acima para visualizar o gráfico.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        val maxValor = max(
            pontos.maxOf { max(it.saldoTotal, it.totalAportado) },
            if (meta > 0.0) meta else 0.0
        ).coerceAtLeast(100.0) * 1.08

        val totalAnos = (pontos.last().mes / 12).coerceAtLeast(1)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .semantics {
                    contentDescription = "Gráfico de evolução da simulação com curvas de só aportes, aportes mais rendimentos e linha da meta"
                }
        ) {
            val leftPad = 68.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 12.dp.toPx()
            val bottomPad = 28.dp.toPx()

            val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val labelPaint = android.graphics.Paint().apply {
                color = corTexto.toArgb()
                textSize = textSizePx
                isAntiAlias = true
            }

            // Linhas horizontais de grade e eixo Y
            val yTicks = 4
            for (i in 0..yTicks) {
                val frac = i.toFloat() / yTicks
                val y = topPad + chartHeight * (1f - frac)
                val valorTick = maxValor * frac

                drawLine(
                    color = corGrade,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )

                drawContext.canvas.nativeCanvas.drawText(
                    FormatadoresBr.formatarMoedaCompacta(valorTick),
                    4.dp.toPx(),
                    y + textSizePx / 3f,
                    labelPaint
                )
            }

            fun xForIndex(index: Int): Float {
                val ratio = index.toFloat() / (pontos.size - 1).coerceAtLeast(1)
                return leftPad + chartWidth * ratio
            }

            fun yForValue(v: Double): Float {
                val ratio = (v / maxValor).coerceIn(0.0, 1.0).toFloat()
                return topPad + chartHeight * (1f - ratio)
            }

            // Area preenchida sob a curva total
            val areaPath = Path().apply {
                moveTo(xForIndex(0), topPad + chartHeight)
                pontos.forEachIndexed { idx, p ->
                    lineTo(xForIndex(idx), yForValue(p.saldoTotal))
                }
                lineTo(xForIndex(pontos.lastIndex), topPad + chartHeight)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(corTotal.copy(alpha = 0.25f), corTotal.copy(alpha = 0.02f)),
                    startY = topPad,
                    endY = topPad + chartHeight
                )
            )

            // Curva: So aportes (tracejada)
            val pathAportes = Path().apply {
                pontos.forEachIndexed { idx, p ->
                    val x = xForIndex(idx)
                    val y = yForValue(p.totalAportado)
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = pathAportes,
                color = corAportes,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )

            // Curva: Aportes + rendimentos (solida)
            val pathTotal = Path().apply {
                pontos.forEachIndexed { idx, p ->
                    val x = xForIndex(idx)
                    val y = yForValue(p.saldoTotal)
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = pathTotal,
                color = corTotal,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Curva: Meta (linha horizontal)
            if (meta > 0.0) {
                val yMeta = yForValue(meta)
                drawLine(
                    color = corMeta,
                    start = Offset(leftPad, yMeta),
                    end = Offset(leftPad + chartWidth, yMeta),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                )
            }

            // Eixo X (anos)
            val xSteps = minOf(4, totalAnos)
            for (step in 0..xSteps) {
                val frac = step.toFloat() / xSteps.coerceAtLeast(1)
                val x = leftPad + chartWidth * frac
                val anoLabel = "${(totalAnos * frac).toInt()}a"
                val textWidth = labelPaint.measureText(anoLabel)
                val xClamped = (x - textWidth / 2f).coerceIn(leftPad, size.width - textWidth - 2f)
                drawContext.canvas.nativeCanvas.drawText(
                    anoLabel,
                    xClamped,
                    size.height - 6.dp.toPx(),
                    labelPaint
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraficoEvolucaoHistorica(
    pontos: List<PontoHistoricoMensal>,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val corSaldo = if (isDark) ChartColors.CurvaTotalDark else ChartColors.CurvaTotalLight
    val corAportes = if (isDark) ChartColors.CurvaAportesDark else ChartColors.CurvaAportesLight
    val corGrade = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val corTexto = MaterialTheme.colorScheme.onSurfaceVariant

    val density = LocalDensity.current
    val textSizePx = with(density) { 10.sp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ItemLegenda(cor = corSaldo, texto = "Saldo estimado")
            ItemLegenda(cor = corAportes, texto = "Total aportado", tracejado = true)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pontos.isEmpty()) return

        val maxValor = pontos.maxOf { max(it.saldoEstimado, it.totalAportadoAcumulado) }
            .coerceAtLeast(100.0) * 1.10

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .semantics {
                    contentDescription = "Gráfico histórico do saldo mês a mês desde o primeiro aporte"
                }
        ) {
            val leftPad = 68.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 12.dp.toPx()
            val bottomPad = 28.dp.toPx()

            val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val labelPaint = android.graphics.Paint().apply {
                color = corTexto.toArgb()
                textSize = textSizePx
                isAntiAlias = true
            }

            val yTicks = 4
            for (i in 0..yTicks) {
                val frac = i.toFloat() / yTicks
                val y = topPad + chartHeight * (1f - frac)
                drawLine(
                    color = corGrade,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    FormatadoresBr.formatarMoedaCompacta(maxValor * frac),
                    4.dp.toPx(),
                    y + textSizePx / 3f,
                    labelPaint
                )
            }

            fun xForIndex(index: Int): Float {
                if (pontos.size == 1) return leftPad + chartWidth / 2f
                val ratio = index.toFloat() / (pontos.size - 1)
                return leftPad + chartWidth * ratio
            }

            fun yForValue(v: Double): Float {
                val ratio = (v / maxValor).coerceIn(0.0, 1.0).toFloat()
                return topPad + chartHeight * (1f - ratio)
            }

            if (pontos.size == 1) {
                val p = pontos.first()
                val x = xForIndex(0)
                drawCircle(color = corAportes, radius = 6.dp.toPx(), center = Offset(x, yForValue(p.totalAportadoAcumulado)))
                drawCircle(color = corSaldo, radius = 6.dp.toPx(), center = Offset(x, yForValue(p.saldoEstimado)))
                val label = FormatadoresBr.formatarMesAnoCurto(p.anoMes)
                val tw = labelPaint.measureText(label)
                drawContext.canvas.nativeCanvas.drawText(label, x - tw / 2f, size.height - 6.dp.toPx(), labelPaint)
            } else {
                val areaPath = Path().apply {
                    moveTo(xForIndex(0), topPad + chartHeight)
                    pontos.forEachIndexed { idx, p ->
                        lineTo(xForIndex(idx), yForValue(p.saldoEstimado))
                    }
                    lineTo(xForIndex(pontos.lastIndex), topPad + chartHeight)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(corSaldo.copy(alpha = 0.24f), corSaldo.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = topPad + chartHeight
                    )
                )

                val pathAportes = Path().apply {
                    pontos.forEachIndexed { idx, p ->
                        val x = xForIndex(idx)
                        val y = yForValue(p.totalAportadoAcumulado)
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = pathAportes,
                    color = corAportes,
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )

                val pathSaldo = Path().apply {
                    pontos.forEachIndexed { idx, p ->
                        val x = xForIndex(idx)
                        val y = yForValue(p.saldoEstimado)
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = pathSaldo,
                    color = corSaldo,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Pontos destacados quando houver poucos meses
                if (pontos.size <= 14) {
                    pontos.forEachIndexed { idx, p ->
                        drawCircle(
                            color = corSaldo,
                            radius = 3.5.dp.toPx(),
                            center = Offset(xForIndex(idx), yForValue(p.saldoEstimado))
                        )
                    }
                }

                // Labels do eixo X
                val indicesLabels = linkedSetOf(
                    0,
                    pontos.lastIndex / 2,
                    pontos.lastIndex
                )
                indicesLabels.forEach { idx ->
                    val label = FormatadoresBr.formatarMesAnoCurto(pontos[idx].anoMes)
                    val tw = labelPaint.measureText(label)
                    val xPos = (xForIndex(idx) - tw / 2f).coerceIn(leftPad, size.width - tw - 2f)
                    drawContext.canvas.nativeCanvas.drawText(label, xPos, size.height - 6.dp.toPx(), labelPaint)
                }
            }
        }
    }
}

@Composable
private fun ItemLegenda(
    cor: Color,
    texto: String,
    tracejado: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (tracejado) {
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height(3.dp)
                    .background(cor, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(cor, CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
