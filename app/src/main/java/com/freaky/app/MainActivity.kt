package com.freaky.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Dark = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val Red = Color(0xFFE53935)
private val Muted = Color(0xFF9A9A9A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FreakyApp() }
    }
}

private data class Exercise(val name: String, val prescription: String)

@Composable
fun FreakyApp() {
    var tab by remember { mutableIntStateOf(0) }
    var sets by remember { mutableIntStateOf(0) }
    val exercises = listOf(
        Exercise("Supino reto", "3 séries • 6–10 repetições"),
        Exercise("Supino inclinado", "3 séries • 8–12 repetições"),
        Exercise("Crucifixo na máquina", "2 séries • 10–12 repetições"),
        Exercise("Tríceps na polia", "3 séries • 8–12 repetições")
    )
    MaterialTheme {
        Scaffold(
            containerColor = Dark,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Default.FitnessCenter, null) }, label = { Text("Treino") })
                    NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Timer, null) }, label = { Text("Histórico") })
                }
            }
        ) { padding ->
            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Spacer(Modifier.height(14.dp))
                        Text("FREAKY", color = Red, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("Seu próximo treino.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("REGISTRE. EVOLUA. REPITA.", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                Text("TREINO DE HOJE", color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                                Spacer(Modifier.height(7.dp))
                                Text("Peito + tríceps", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("4 exercícios • $sets séries concluídas", color = Muted, fontSize = 13.sp)
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { (sets / 11f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = Red,
                                    trackColor = Color(0xFF353535)
                                )
                            }
                        }
                    }
                    item { Text("EXERCÍCIOS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                    itemsIndexed(exercises) { index, exercise ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${index + 1}. ${exercise.name}", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(exercise.prescription, color = Muted, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { sets = (sets + 1).coerceAtMost(11) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Red),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Icon(Icons.Default.Check, contentDescription = "Concluir série") }
                            }
                        }
                    }
                    item {
                        OutlinedButton(onClick = { sets = 0 }, modifier = Modifier.fillMaxWidth()) {
                            Text("Reiniciar demonstração", color = Color.White)
                        }
                        Text("Versão inicial • 0.1.0", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 18.dp))
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = Red)
                    Spacer(Modifier.height(12.dp))
                    Text("Histórico em construção", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("O registro de evolução será implementado nas próximas etapas.", color = Muted)
                }
            }
        }
    }
}
