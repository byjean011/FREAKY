package com.freaky.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val Red = Color(0xFFFFFFFF)
private val Muted = Color(0xFF999999)
private val White = Color(0xFFF5F5F5)
private val Green = Color(0xFFBDBDBD)

private data class Exercise(val name: String, val sets: Int, val reps: String, val muscle: String)
private data class Routine(val name: String, val tag: String, val exercises: List<Exercise>)

private val routines = listOf(
    Routine("Peito + tríceps", "PUSH", listOf(Exercise("Supino reto",3,"6–10","Peito"), Exercise("Supino inclinado",3,"8–12","Peito"), Exercise("Crucifixo máquina",2,"10–15","Peito"), Exercise("Tríceps na polia",3,"8–12","Tríceps"))),
    Routine("Costas + bíceps", "PULL", listOf(Exercise("Puxada frontal",3,"8–12","Costas"), Exercise("Remada baixa",3,"8–12","Costas"), Exercise("Rosca direta",3,"8–12","Bíceps"), Exercise("Rosca martelo",2,"10–12","Bíceps"))),
    Routine("Pernas", "LEGS", listOf(Exercise("Agachamento",3,"6–10","Quadríceps"), Exercise("Leg press",3,"10–12","Quadríceps"), Exercise("Mesa flexora",3,"10–15","Posterior"), Exercise("Panturrilha",3,"12–15","Panturrilha"))),
    Routine("Superior", "UPPER", listOf(Exercise("Supino máquina",3,"8–12","Peito"), Exercise("Remada articulada",3,"8–12","Costas"), Exercise("Elevação lateral",3,"12–15","Ombros"), Exercise("Tríceps na polia",2,"10–12","Tríceps")))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FreakyApp() }
    }
}

@Composable
private fun FreakyApp() {
    var tab by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf<Routine?>(null) }
    var completed by remember { mutableStateOf(mapOf<String, Int>()) }
    var loads by remember { mutableStateOf(mapOf<String, String>()) }
    var reps by remember { mutableStateOf(mapOf<String, String>()) }
    var sessions by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf("Nenhum treino registrado") }

    MaterialTheme(colorScheme = darkColorScheme(primary = White, background = Bg, surface = Panel)) {
        Scaffold(containerColor = Bg, bottomBar = {
            if (active == null) {
                NavigationBar(containerColor = Panel) {
                    val names = listOf("Início", "Treinos", "Histórico", "Perfil")
                    val icons = listOf(Icons.Filled.Home, Icons.Filled.FitnessCenter, Icons.Filled.History, Icons.Filled.Person)
                    names.forEachIndexed { i, name ->
                        NavigationBarItem(tab == i, { tab = i }, icon = { Icon(icons[i], null) }, label = { Text(name) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Red, selectedTextColor = Red, indicatorColor = Red.copy(alpha = .15f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                    }
                }
            }
        }) { padding ->
            val begin: (Routine) -> Unit = { r -> active = r; completed = emptyMap(); loads = emptyMap(); reps = emptyMap() }
            if (active != null) {
                WorkoutPage(active!!, completed, loads, reps,
                    { k,v -> loads = loads + (k to v) },
                    { k,v -> reps = reps + (k to v) },
                    { e -> completed = completed + (e.name to ((completed[e.name] ?: 0) + 1).coerceAtMost(e.sets)) },
                    { sessions++; last = active!!.name; active = null; tab = 2 },
                    Modifier.padding(padding))
            } else when (tab) {
                0 -> HomePage(sessions, last, begin, { tab = 1 }, Modifier.padding(padding))
                1 -> RoutinesPage(begin, Modifier.padding(padding))
                2 -> HistoryPage(sessions, last, Modifier.padding(padding))
                else -> ProfilePage(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomePage(sessions: Int, last: String, begin: (Routine) -> Unit, seeAll: () -> Unit, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(15.dp), contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("FREAKY", color = White, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("Vamos treinar.", color = White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("Registre. Evolua. Repita.", color = Muted, fontSize = 13.sp)
                }
                Icon(Icons.Filled.AccountCircle, null, tint = Red, modifier = Modifier.size(42.dp))
            }
        }
        item {
            Section("RESUMO DA SEMANA")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("TREINOS", sessions.toString(), "concluídos", Modifier.weight(1f))
                Stat("SEQUÊNCIA", if (sessions > 0) "1" else "0", "dias ativos", Modifier.weight(1f))
                Stat("VOLUME", "—", "em breve", Modifier.weight(1f))
            }
        }
        item {
            Section("SEU PRÓXIMO TREINO")
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(17.dp)) {
                    Text("SUGESTÃO DE TREINO", color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(routines[0].name, color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("4 exercícios • aproximadamente 50 min", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(15.dp))
                    Button({ begin(routines[0]) }, Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = Red), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Começar treino", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Section("SUAS FICHAS", Modifier.weight(1f))
                TextButton(seeAll) { Text("Ver todas", color = Red); Icon(Icons.Filled.ChevronRight, null, tint = Red) }
            }
        }
        items(routines.take(3)) { r -> RoutineTile(r) { begin(r) } }
        item { Text("Último treino: " + last, color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun Section(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.padding(bottom = 8.dp), color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

@Composable
private fun Stat(label: String, value: String, caption: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(11.dp)) {
            Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text(value, color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(caption, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun RoutineTile(r: Routine, onStart: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FitnessCenter, null, tint = Red, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.name, color = White, fontWeight = FontWeight.SemiBold)
                Text(r.tag + " • " + r.exercises.size + " exercícios", color = Muted, fontSize = 10.sp)
            }
            IconButton(onStart) { Icon(Icons.Filled.PlayArrow, "Iniciar", tint = Red) }
        }
    }
}

@Composable
private fun RoutinesPage(begin: (Routine) -> Unit, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)) {
        item {
            Text("Seus treinos", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Escolha uma ficha para começar.", color = Muted, fontSize = 13.sp)
        }
        items(routines) { r ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Text(r.tag, color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(r.name, color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    r.exercises.forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Text(e.name, color = White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                            Text(e.sets.toString() + " × " + e.reps, color = Muted, fontSize = 11.sp)
                        }
                    }
                    Button({ begin(r) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Red), shape = RoundedCornerShape(11.dp)) {
                        Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(5.dp)); Text("Iniciar ficha")
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutPage(r: Routine, done: Map<String, Int>, loads: Map<String, String>, reps: Map<String, String>,
    onLoad: (String,String) -> Unit, onReps: (String,String) -> Unit, onDone: (Exercise) -> Unit, finish: () -> Unit, modifier: Modifier) {
    val total = r.exercises.sumOf { it.sets }
    val count = r.exercises.sumOf { done[it.name] ?: 0 }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 15.dp), verticalArrangement = Arrangement.spacedBy(11.dp), contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp)) {
        item {
            Text("TREINO EM ANDAMENTO", color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(r.name, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(count.toString() + " de " + total + " séries concluídas", color = Muted, fontSize = 12.sp)
            LinearProgressIndicator(progress = { if (total == 0) 0f else count.toFloat() / total }, Modifier.fillMaxWidth().height(6.dp), color = Red, trackColor = Panel)
        }
        items(r.exercises) { e ->
            val n = done[e.name] ?: 0
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(e.muscle.uppercase(), color = Red, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(e.name, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(e.sets.toString() + " séries • " + e.reps + " reps", color = Muted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(loads[e.name] ?: "", { onLoad(e.name, it) }, Modifier.weight(1f), singleLine = true, label = { Text("Carga kg") }, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(reps[e.name] ?: e.reps.substringBefore("–"), { onReps(e.name, it) }, Modifier.weight(1f), singleLine = true, label = { Text("Repetições") }, shape = RoundedCornerShape(10.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Séries: " + n + "/" + e.sets, color = if (n == e.sets) Green else Muted, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        Button({ onDone(e) }, enabled = n < e.sets, colors = ButtonDefaults.buttonColors(containerColor = if (n == e.sets) Green else Red), shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Filled.Check, null); Spacer(Modifier.width(4.dp)); Text(if (n == e.sets) "Concluído" else "Concluir série")
                        }
                    }
                }
            }
        }
        item {
            Button(finish, Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = Green), shape = RoundedCornerShape(12.dp)) {
                Text("Finalizar treino", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HistoryPage(sessions: Int, last: String, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Histórico", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Acompanhe suas sessões e consistência.", color = Muted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("TREINOS", sessions.toString(), "finalizados", Modifier.weight(1f))
            Stat("EVOLUÇÃO", "—", "em breve", Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.BarChart, null, tint = Red, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column { Text("Última sessão", color = Muted, fontSize = 11.sp); Text(last, color = White, fontWeight = FontWeight.SemiBold) }
            }
        }
        if (sessions == 0) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.History, null, tint = Muted, modifier = Modifier.size(38.dp))
                    Text("Seu histórico começa aqui", color = White, fontWeight = FontWeight.Bold)
                    Text("Finalize um treino para registrar sua primeira sessão.", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ProfilePage(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("Perfil", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccountCircle, null, tint = Red, modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(13.dp))
                Column { Text("Atleta FREAKY", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Text("Seu espaço de evolução", color = Muted, fontSize = 12.sp) }
            }
        }
        ProfileRow("Unidade de carga", "Quilogramas (kg)")
        ProfileRow("Tema", "Escuro")
        ProfileRow("Versão", "0.2.0")
        Text("Mais opções e sincronização serão adicionadas nas próximas versões.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun ProfileRow(title: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = White, modifier = Modifier.weight(1f), fontSize = 13.sp)
            Text(value, color = Muted, fontSize = 11.sp)
        }
    }
}
