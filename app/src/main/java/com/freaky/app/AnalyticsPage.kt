package com.freaky.app

import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class AnalyticsSession(
    val id: String,
    val name: String,
    val timestamp: Long,
    val duration: Int,
    val volume: Double,
    val completedSets: Int,
    val totalSets: Int,
    val exerciseCount: Int
)

@Composable
internal fun AnalyticsPage(historyRaw: String, modifier: Modifier = Modifier) {
    var period by remember { mutableStateOf("30 dias") }
    val sessions = remember(historyRaw) {
        try {
            val array = JSONArray(historyRaw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val exercises = item.optJSONArray("exercises") ?: JSONArray()
                AnalyticsSession(
                    id = item.optString("id", index.toString()),
                    name = item.optString("routineName", "Treino"),
                    timestamp = item.optLong("finishedAt"),
                    duration = item.optInt("durationSeconds"),
                    volume = item.optDouble("volumeKg"),
                    completedSets = item.optInt("completedSets"),
                    totalSets = item.optInt("totalSets"),
                    exerciseCount = exercises.length()
                )
            }.sortedByDescending { it.timestamp }
        } catch (_: Exception) { emptyList() }
    }

    val now = System.currentTimeMillis()
    val cutoff = when (period) {
        "7 dias" -> now - 7L * 24 * 60 * 60 * 1000
        "30 dias" -> now - 30L * 24 * 60 * 60 * 1000
        "90 dias" -> now - 90L * 24 * 60 * 60 * 1000
        else -> 0L
    }
    val filtered = remember(sessions, cutoff) { sessions.filter { it.timestamp >= cutoff } }
    val totalVolume = filtered.sumOf { it.volume }
    val totalSets = filtered.sumOf { it.completedSets }
    val avgDuration = if (filtered.isEmpty()) 0 else filtered.map { it.duration }.average().toInt()

    val chartDays = remember(filtered) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        (6 downTo 0).map { offset ->
            val day = cal.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, -offset)
            val start = day.timeInMillis
            val end = start + 24L * 60 * 60 * 1000
            val volume = filtered.filter { it.timestamp in start until end }.sumOf { it.volume }
            val label = SimpleDateFormat("EE", Locale("pt", "BR")).format(day.time).take(3)
            label to volume
        }
    }
    val maxBar = chartDays.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale("pt", "BR")) }

    // Uma única LazyColumn controla toda a página. Evita a lista aninhada dentro
    // de uma Column sem altura limitada, que impedia alcançar o fim da tela.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FreakyDesign.pagePadding,
            end = FreakyDesign.pagePadding,
            top = 18.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Text("Histórico & Analytics", color = FreakyDesign.primary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Acompanhe consistência, volume e desempenho.", color = FreakyDesign.muted, fontSize = 12.sp)
            Spacer(Modifier.height(15.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("7 dias", "30 dias", "90 dias", "Tudo").forEach { option ->
                    FilterChip(
                        selected = period == option,
                        onClick = { period = option },
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FreakyDesign.primary,
                            selectedLabelColor = Color.Black,
                            labelColor = FreakyDesign.secondary
                        )
                    )
                }
            }
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FreakyMetricCard("Treinos", filtered.size.toString(), "sessões concluídas", Modifier.weight(1f))
                FreakyMetricCard("Séries", totalSets.toString(), "séries concluídas", Modifier.weight(1f))
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FreakyMetricCard("Volume", "%.0f kg".format(totalVolume), "carga × repetições", Modifier.weight(1f))
                FreakyMetricCard("Duração média", "%d min".format(avgDuration / 60), "por sessão", Modifier.weight(1f))
            }
            Spacer(Modifier.height(17.dp))
            FreakyCard {
                FreakySectionTitle("Volume por dia", "Últimos 7 dias · kg movimentados")
                Spacer(Modifier.height(13.dp))
                Row(
                    Modifier.fillMaxWidth().height(112.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    chartDays.forEach { (label, volume) ->
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(if (volume > 0) "%.0f".format(volume) else "—", color = FreakyDesign.muted, fontSize = 9.sp)
                            Spacer(Modifier.height(5.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(
                                    (78.0 * (volume / maxBar))
                                        .coerceAtLeast(if (volume > 0) 5.0 else 3.0).dp
                                ),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                                color = if (volume > 0) FreakyDesign.accent else FreakyDesign.surfaceElevated
                            ) {}
                            Spacer(Modifier.height(6.dp))
                            Text(label, color = FreakyDesign.muted, fontSize = 9.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(17.dp))
            FreakySectionTitle("Sessões recentes", "${filtered.size} registros no período")
            Spacer(Modifier.height(9.dp))
        }

        if (filtered.isEmpty()) {
            item {
                FreakyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, null, tint = FreakyDesign.muted)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Nenhum treino neste período", color = FreakyDesign.primary, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Finalize uma sessão para começar a acompanhar sua evolução.",
                                color = FreakyDesign.muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { session ->
                FreakyCard(modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
                    Text(session.name, color = FreakyDesign.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (session.timestamp > 0) dateFormat.format(Date(session.timestamp)) else "Data não disponível",
                        color = FreakyDesign.muted,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${session.completedSets}/${session.totalSets} séries  ·  ${session.exerciseCount} exercícios",
                        color = FreakyDesign.secondary,
                        fontSize = 11.sp
                    )
                    Text(
                        "%.0f kg de volume  ·  %d min".format(session.volume, session.duration / 60),
                        color = FreakyDesign.secondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
