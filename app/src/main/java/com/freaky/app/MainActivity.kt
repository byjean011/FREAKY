package com.freaky.app

import android.content.Context
import android.app.Activity
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.runtime.DisposableEffect
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val White = Color(0xFFF5F5F5)
private val Muted = Color(0xFF999999)
private val Soft = Color(0xFFBDBDBD)

internal data class Exercise(
    val id: String, val name: String, val muscle: String,
    val sets: Int, val reps: String, val rest: Int
)
internal data class Routine(val id: String, val name: String, val exercises: List<Exercise>)

private fun parseRoutines(raw: String): List<Routine> {
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            val exArray = obj.optJSONArray("exercises") ?: JSONArray()
            val exercises = (0 until exArray.length()).map { j ->
                val e = exArray.getJSONObject(j)
                Exercise(e.optString("id"), e.optString("name"), e.optString("muscle"), e.optInt("sets", 3), e.optString("reps", "8–12"), e.optInt("rest", 90))
            }
            Routine(obj.optString("id"), obj.optString("name"), exercises)
        }
    } catch (_: Exception) { emptyList() }
}

private fun userPrefs(context: Context, uid: String) = context.getSharedPreferences("freaky_data_$uid", Context.MODE_PRIVATE)

private fun loadRoutines(context: Context, uid: String): List<Routine> {
    val raw = userPrefs(context, uid).getString("routines", "[]") ?: "[]"
    return parseRoutines(raw)
}

private fun routinesToJson(routines: List<Routine>): String {
    val array = JSONArray()
    routines.forEach { r ->
        val ex = JSONArray()
        r.exercises.forEach { e ->
            ex.put(JSONObject().put("id", e.id).put("name", e.name).put("muscle", e.muscle)
                .put("sets", e.sets).put("reps", e.reps).put("rest", e.rest))
        }
        array.put(JSONObject().put("id", r.id).put("name", r.name).put("exercises", ex))
    }
    return array.toString()
}

private fun saveRoutines(context: Context, uid: String, routines: List<Routine>) {
    userPrefs(context, uid).edit().putString("routines", routinesToJson(routines)).apply()
}
private fun loadHistory(context: Context, uid: String): String = userPrefs(context, uid).getString("history", "[]") ?: "[]"
private fun saveHistory(context: Context, uid: String, raw: String) { userPrefs(context, uid).edit().putString("history", raw).apply() }
private fun historyCount(raw: String): Int = try { JSONArray(raw).length() } catch (_: Exception) { 0 }
private fun lastHistoryName(raw: String): String = try { JSONArray(raw).let { if (it.length() == 0) "Nenhum treino registrado" else it.getJSONObject(it.length()-1).optString("routineName", "Treino") } } catch (_: Exception) { "Nenhum treino registrado" }

private fun newId() = java.util.UUID.randomUUID().toString()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FreakyApp() }
    }
}

@Composable
private fun FreakyApp() {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { currentUser = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    if (currentUser == null) {
        AuthPage(auth)
        return
    }
    val uid = currentUser!!.uid
    val routines = remember(uid) { mutableStateListOf<Routine>().apply { addAll(loadRoutines(context, uid)) } }
    var historyRaw by remember(uid) { mutableStateOf(loadHistory(context, uid)) }
    var profileName by remember(uid) { mutableStateOf(currentUser?.displayName ?: "") }
    var profileBio by remember(uid) { mutableStateOf("") }
    var cloudReady by remember(uid) { mutableStateOf(false) }
    var syncError by remember(uid) { mutableStateOf(false) }
    LaunchedEffect(uid) {
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val cloudJson = document.getString("routinesJson")
                val cloudHistory = document.getString("historyJson")
                profileName = document.getString("displayName") ?: currentUser?.displayName ?: currentUser?.email?.substringBefore("@").orEmpty()
                profileBio = document.getString("bio") ?: ""
                if (cloudJson != null) {
                    routines.clear()
                    routines.addAll(parseRoutines(cloudJson))
                    saveRoutines(context, uid, routines.toList())
                }
                if (cloudHistory != null) {
                    historyRaw = cloudHistory
                    saveHistory(context, uid, historyRaw)
                }
                if (!document.exists() || cloudJson == null || cloudHistory == null) {
                    val initial = mutableMapOf<String, Any>()
                    if (!document.exists() || cloudJson == null) initial["routinesJson"] = routinesToJson(routines.toList())
                    if (cloudHistory == null) initial["historyJson"] = historyRaw
                    FirebaseFirestore.getInstance().collection("users").document(uid)
                        .set(initial, com.google.firebase.firestore.SetOptions.merge())
                }
                cloudReady = true
                syncError = false
            }
            .addOnFailureListener { cloudReady = false; syncError = true }
    }
    var tab by remember(uid) { mutableIntStateOf(0) }
    var editingRoutineId by remember(uid) { mutableStateOf<String?>(null) }
    var lastBackPressed by remember(uid) { mutableLongStateOf(0L) }
    var editingRoutineDraft by remember(uid) { mutableStateOf<Routine?>(null) }
    var showCancelRoutineDialog by remember(uid) { mutableStateOf(false) }
    var activeRoutineId by remember(uid) { mutableStateOf<String?>(null) }
    var showExerciseLibrary by remember(uid) { mutableStateOf(false) }
    var libraryForRoutine by remember(uid) { mutableStateOf(false) }
    var completedSets by remember(uid) { mutableStateOf(mapOf<String, Int>()) }
    var loads by remember(uid) { mutableStateOf(mapOf<String, String>()) }
    var repsDone by remember(uid) { mutableStateOf(mapOf<String, String>()) }
    val sessions = historyCount(historyRaw)
    val lastWorkout = lastHistoryName(historyRaw)
    var restRemaining by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }

    LaunchedEffect(restRunning, restRemaining) {
        if (restRunning && restRemaining > 0) {
            delay(1000)
            restRemaining = (restRemaining - 1).coerceAtLeast(0)
        } else if (restRemaining == 0) {
            restRunning = false
        }
    }

    fun persist() {
        saveRoutines(context, uid, routines.toList())
        if (cloudReady) FirebaseFirestore.getInstance().collection("users").document(uid)
            .set(mapOf("routinesJson" to routinesToJson(routines.toList())), com.google.firebase.firestore.SetOptions.merge())
        else syncError = true
    }
    fun replaceRoutine(updated: Routine) {
        val index = routines.indexOfFirst { it.id == updated.id }
        if (index >= 0) routines[index] = updated
        persist()
    }

    BackHandler(enabled = editingRoutineId != null && !showExerciseLibrary) { showCancelRoutineDialog = true }

    BackHandler(enabled = editingRoutineId == null) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressed < 2000L) {
            (context as? Activity)?.finish()
        } else {
            lastBackPressed = now
            Toast.makeText(context, "Pressione voltar novamente para sair", Toast.LENGTH_SHORT).show()
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = White, background = Bg, surface = Panel)) {
        Scaffold(containerColor = Bg, bottomBar = {
            if (activeRoutineId == null && editingRoutineId == null && !showExerciseLibrary) {
                NavigationBar(containerColor = Panel) {
                    val names = listOf("Início", "Rotinas", "Histórico", "Perfil", "Biblioteca")
                    val icons = listOf(Icons.Filled.Home, Icons.Filled.FitnessCenter, Icons.Filled.History, Icons.Filled.Person, Icons.Filled.Search)
                    names.forEachIndexed { i, name ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i },
                            icon = { Icon(icons[i], null) }, label = { Text(name) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = White, selectedTextColor = White,
                                indicatorColor = White.copy(alpha = .12f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                    }
                }
            }
        }) { padding ->
            val active = routines.firstOrNull { it.id == activeRoutineId }
            val editing = editingRoutineDraft
            when {
                showExerciseLibrary -> ExerciseLibraryPage(canAdd = libraryForRoutine, onBack = { showExerciseLibrary = false; libraryForRoutine = false }, onSelect = { item ->
                    val draft = editingRoutineDraft
                    if (draft != null && draft.exercises.none { it.name.equals(item.name, ignoreCase = true) }) {
                        editingRoutineDraft = draft.copy(exercises = draft.exercises + Exercise(newId(), item.name, item.muscle, 3, "8–12", 90))
                    } else if (draft != null) {
                        Toast.makeText(context, "Esse exercício já está na rotina.", Toast.LENGTH_SHORT).show()
                    }
                    showExerciseLibrary = false
                    libraryForRoutine = false
                }, modifier = Modifier.padding(padding))
                active != null -> AdvancedWorkoutPage(
                    routine = active,
                    historyRaw = historyRaw,
                    onBack = { activeRoutineId = null; restRunning = false; restRemaining = 0; tab = 1 },
                    onFinish = { entry ->
                        val updatedHistory = JSONArray(historyRaw).put(entry).toString()
                        historyRaw = updatedHistory
                        saveHistory(context, uid, updatedHistory)
                        if (cloudReady) FirebaseFirestore.getInstance().collection("users").document(uid)
                            .set(mapOf("historyJson" to updatedHistory), com.google.firebase.firestore.SetOptions.merge())
                        else syncError = true
                        activeRoutineId = null
                        restRunning = false
                        restRemaining = 0
                        tab = 2
                    },
                    modifier = Modifier.padding(padding)
                )
                editing != null -> RoutineEditorPage(editing,
                    onName = { editingRoutineDraft = editing.copy(name = it) },
                    onOpenLibrary = { libraryForRoutine = true; showExerciseLibrary = true },
                    onAdd = { exercise -> editingRoutineDraft = editing.copy(exercises = editing.exercises + exercise) },
                    onUpdate = { exercise -> editingRoutineDraft = editing.copy(exercises = editing.exercises.map { if (it.id == exercise.id) exercise else it }) },
                    onDelete = { id -> editingRoutineDraft = editing.copy(exercises = editing.exercises.filterNot { it.id == id }) },
                    onBack = { showCancelRoutineDialog = true },
                    onSave = {
                        val index = routines.indexOfFirst { it.id == editing.id }
                        if (index >= 0) routines[index] = editing else routines.add(editing)
                        persist()
                        editingRoutineId = null
                        editingRoutineDraft = null
                    }, modifier = Modifier.padding(padding))
                else -> when (tab) {
                    0 -> HomePage(routines.size, sessions, lastWorkout, onLibrary = { tab = 4 }, onCreate = {
                        val r = Routine(newId(), "Minha rotina", emptyList())
                        editingRoutineId = r.id; editingRoutineDraft = r
                    }, onRoutines = { tab = 1 }, modifier = Modifier.padding(padding))
                    1 -> RoutinesPage(routines.toList(),
                        onCreate = {
                            val r = Routine(newId(), "Nova rotina", emptyList())
                            editingRoutineId = r.id; editingRoutineDraft = r
                        },
                        onEdit = { editingRoutineId = it.id; editingRoutineDraft = it },
                        onBack = { tab = 0 },
                        onDelete = { routines.removeAll { r -> r.id == it.id }; persist() },
                        onStart = {
                            activeRoutineId = it.id; completedSets = emptyMap(); loads = emptyMap(); repsDone = emptyMap()
                            restRemaining = 0; restRunning = false
                        }, modifier = Modifier.padding(padding))
                    2 -> HistoryPage(historyRaw, sessions, lastWorkout, onBack = { tab = 0 }, modifier = Modifier.padding(padding))
                    3 -> ProfilePage(
                        displayName = profileName, email = currentUser?.email.orEmpty(), bio = profileBio,
                        onSave = { name, bio ->
                            profileName = name
                            profileBio = bio
                            FirebaseFirestore.getInstance().collection("users").document(uid)
                                .set(mapOf("displayName" to name, "bio" to bio), com.google.firebase.firestore.SetOptions.merge())
                                .addOnFailureListener { syncError = true }
                        },
                        onBack = { tab = 0 }, onSignOut = { auth.signOut() }, syncError = syncError,
                        modifier = Modifier.padding(padding)
                    )
                    4 -> ExerciseLibraryPage(canAdd = false, onBack = { tab = 0 }, onSelect = {}, modifier = Modifier.padding(padding))
                }
            }
        }
        if (showCancelRoutineDialog && editingRoutineId != null) {
            AlertDialog(
                onDismissRequest = { showCancelRoutineDialog = false },
                containerColor = Panel,
                title = { Text("cancelar rotina?", color = White) },
                confirmButton = {
                    TextButton(onClick = {
                        showCancelRoutineDialog = false
                        editingRoutineId = null
                        editingRoutineDraft = null
                    }) { Text("Sim", color = White) }
                },
                dismissButton = {
                    TextButton(onClick = { showCancelRoutineDialog = false }) { Text("Não", color = Muted) }
                }
            )
        }
    }
}

@Composable
private fun HomePage(routineCount: Int, sessions: Int, last: String, onLibrary: () -> Unit, onCreate: () -> Unit, onRoutines: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("FREAKY", color = White, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
        Text("Seu treino. Suas regras.", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Monte suas próprias rotinas e acompanhe sua evolução.", color = Muted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Stat("ROTINAS", routineCount.toString(), "criadas", Modifier.weight(1f))
            Stat("TREINOS", sessions.toString(), "concluídos", Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Icon(Icons.Filled.AddCircleOutline, null, tint = White, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(10.dp))
                Text("Comece do seu jeito", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Crie uma rotina, escolha os exercícios e configure séries, repetições e descanso.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Button(onCreate, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = White), shape = RoundedCornerShape(12.dp)) {
                    Text("Criar minha rotina", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
        OutlinedButton(onRoutines, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Filled.FitnessCenter, null); Spacer(Modifier.width(8.dp)); Text("Ver minhas rotinas")
        }
        OutlinedButton(onLibrary, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Filled.Search, null); Spacer(Modifier.width(8.dp)); Text("Abrir biblioteca de exercícios")
        }
        Text("Último treino: $last", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun Stat(label: String, value: String, caption: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(13.dp)) {
            Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(caption, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun RoutinesPage(routines: List<Routine>, onCreate: () -> Unit, onEdit: (Routine) -> Unit,
    onDelete: (Routine) -> Unit, onStart: (Routine) -> Unit, onBack: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Minhas rotinas", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Crie e organize seus treinos.", color = Muted, fontSize = 12.sp)
            }
            FilledIconButton(onCreate, colors = IconButtonDefaults.filledIconButtonColors(containerColor = White, contentColor = Color.Black)) {
                Icon(Icons.Filled.Add, "Criar rotina")
            }
        }
        Spacer(Modifier.height(14.dp))
        if (routines.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.FitnessCenter, null, tint = Muted, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Nenhuma rotina criada", color = White, fontWeight = FontWeight.Bold)
                    Text("Toque no + para montar seu primeiro treino.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onCreate, colors = ButtonDefaults.buttonColors(containerColor = White)) { Text("Criar rotina", color = Color.Black) }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(11.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(routines, key = { it.id }) { r ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.name, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text("${r.exercises.size} exercícios", color = Muted, fontSize = 11.sp)
                                }
                                IconButton(onClick = { onEdit(r) }) { Icon(Icons.Filled.Edit, "Editar", tint = White) }
                                IconButton(onClick = { onDelete(r) }) { Icon(Icons.Filled.DeleteOutline, "Excluir", tint = Muted) }
                            }
                            r.exercises.take(4).forEach { Text("• ${it.name}  ·  ${it.sets} × ${it.reps}", color = Muted, fontSize = 11.sp) }
                            if (r.exercises.size > 4) Text("+ ${r.exercises.size - 4} exercícios", color = Muted, fontSize = 10.sp)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { onStart(r) }, enabled = r.exercises.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = White, disabledContainerColor = Color.DarkGray),
                                shape = RoundedCornerShape(11.dp)) {
                                Icon(Icons.Filled.PlayArrow, null, tint = Color.Black); Spacer(Modifier.width(5.dp))
                                Text("Iniciar treino", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineEditorPage(routine: Routine, onName: (String) -> Unit, onOpenLibrary: () -> Unit, onAdd: (Exercise) -> Unit,
    onUpdate: (Exercise) -> Unit, onDelete: (String) -> Unit, onBack: () -> Unit, onSave: () -> Unit, modifier: Modifier) {
    var showExerciseDialog by remember { mutableStateOf(false) }
    var selectedExercise by remember { mutableStateOf<Exercise?>(null) }
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Voltar", tint = White) }
            Text("Editar rotina", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(value = routine.name, onValueChange = onName, modifier = Modifier.fillMaxWidth(),
            label = { Text("Nome da rotina") }, singleLine = true, shape = RoundedCornerShape(12.dp))
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Exercícios", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenLibrary) {
                Icon(Icons.Filled.Add, null, tint = White); Text("Adicionar", color = White)
            }
        }
        if (routine.exercises.isEmpty()) {
            Text("Ainda não há exercícios. Adicione um exercício para montar sua ficha.", color = Muted, fontSize = 12.sp)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(routine.exercises, key = { it.id }) { e ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.name, color = White, fontWeight = FontWeight.SemiBold)
                                Text("${e.muscle}  ·  ${e.sets} séries  ·  ${e.reps} reps  ·  descanso ${e.rest}s", color = Muted, fontSize = 10.sp)
                            }
                            IconButton(onClick = { selectedExercise = e; showExerciseDialog = true }) { Icon(Icons.Filled.Edit, "Editar exercício", tint = White) }
                            IconButton(onClick = { onDelete(e.id) }) { Icon(Icons.Filled.DeleteOutline, "Remover exercício", tint = Muted) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = White), shape = RoundedCornerShape(12.dp)) {
            Text("Salvar rotina", color = Color.Black, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
    }
    if (showExerciseDialog) {
        ExerciseDialog(initial = selectedExercise, onDismiss = { showExerciseDialog = false }, onSave = {
            if (selectedExercise == null) onAdd(it) else onUpdate(it)
            showExerciseDialog = false
        })
    }
}

@Composable
private fun ExerciseDialog(initial: Exercise?, onDismiss: () -> Unit, onSave: (Exercise) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var muscle by remember { mutableStateOf(initial?.muscle ?: "") }
    var sets by remember { mutableStateOf((initial?.sets ?: 3).toString()) }
    var reps by remember { mutableStateOf(initial?.reps ?: "8–12") }
    var rest by remember { mutableStateOf((initial?.rest ?: 90).toString()) }
    var showCatalog by remember { mutableStateOf(false) }
    val catalog = listOf(
        "Supino reto" to "Peitoral", "Supino inclinado com halteres" to "Peitoral",
        "Crucifixo" to "Peitoral", "Puxada alta" to "Costas", "Remada baixa" to "Costas",
        "Remada curvada" to "Costas", "Desenvolvimento" to "Ombros", "Elevação lateral" to "Ombros",
        "Rosca direta" to "Bíceps", "Rosca martelo" to "Bíceps", "Tríceps na polia" to "Tríceps",
        "Agachamento livre" to "Quadríceps", "Leg press" to "Quadríceps", "Cadeira extensora" to "Quadríceps",
        "Mesa flexora" to "Posterior de coxa", "Levantamento terra romeno" to "Posterior de coxa",
        "Panturrilha em pé" to "Panturrilhas", "Prancha" to "Abdômen"
    )
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel,
        title = { Text(if (initial == null) "Adicionar exercício" else "Editar exercício", color = White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showCatalog = !showCatalog }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Search, null); Spacer(Modifier.width(6.dp))
                    Text(if (showCatalog) "Ocultar biblioteca" else "Escolher da biblioteca")
                }
                if (showCatalog) {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 170.dp)) {
                        items(catalog) { item ->
                            TextButton(onClick = {
                                name = item.first
                                muscle = item.second
                                showCatalog = false
                            }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(item.first, color = White)
                                    Text(item.second, color = Muted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nome do exercício") }, singleLine = true)
                OutlinedTextField(muscle, { muscle = it }, label = { Text("Grupo muscular") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(sets, { sets = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Séries") }, singleLine = true)
                    OutlinedTextField(reps, { reps = it }, Modifier.weight(1.4f), label = { Text("Repetições") }, singleLine = true)
                }
                OutlinedTextField(rest, { rest = it.filter(Char::isDigit).take(4) }, label = { Text("Descanso (segundos)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val nSets = sets.toIntOrNull() ?: 3
                val nRest = rest.toIntOrNull() ?: 90
                if (name.isNotBlank() && nSets in 1..30 && nRest in 0..3600 && reps.isNotBlank()) {
                    onSave(Exercise(initial?.id ?: newId(), name.trim(), muscle.trim().ifBlank { "Geral" }, nSets, reps.trim(), nRest))
                }
            }) { Text("Salvar", color = White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Muted) } }
    )
}

@Composable
private fun WorkoutPage(routine: Routine, done: Map<String, Int>, loads: Map<String, String>, reps: Map<String, String>,
    remaining: Int, running: Boolean, onLoad: (String,String) -> Unit, onReps: (String,String) -> Unit,
    onComplete: (Exercise) -> Unit, onPause: () -> Unit, onSkip: () -> Unit, onAddTime: () -> Unit,
    onBack: () -> Unit, onFinish: () -> Unit, modifier: Modifier) {
    val total = routine.exercises.sumOf { it.sets }
    val completed = routine.exercises.sumOf { done[it.id] ?: 0 }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 15.dp), verticalArrangement = Arrangement.spacedBy(11.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar para rotinas", tint = White) }
                Text("TREINO EM ANDAMENTO", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Text(routine.name, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("$completed de $total séries concluídas", color = Muted, fontSize = 12.sp)
            LinearProgressIndicator(progress = { if (total == 0) 0f else completed.toFloat() / total },
                Modifier.fillMaxWidth().height(6.dp), color = White, trackColor = Panel)
        }
        if (remaining > 0) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("DESCANSO", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("%02d:%02d".format(remaining / 60, remaining % 60), color = White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onPause) { Text(if (running) "Pausar" else "Retomar", color = White) }
                            OutlinedButton(onAddTime) { Text("+15s", color = White) }
                            Button(onSkip, colors = ButtonDefaults.buttonColors(containerColor = White)) { Text("Pular", color = Color.Black) }
                        }
                    }
                }
            }
        }
        items(routine.exercises, key = { it.id }) { e ->
            val n = done[e.id] ?: 0
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(e.muscle.uppercase(), color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(e.name, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${e.sets} séries · ${e.reps} reps · descanso ${e.rest}s", color = Muted, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(loads[e.id] ?: "", { onLoad(e.id, it) }, Modifier.weight(1f),
                            singleLine = true, label = { Text("Carga kg") }, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(reps[e.id] ?: e.reps, { onReps(e.id, it) }, Modifier.weight(1f),
                            singleLine = true, label = { Text("Reps feitas") }, shape = RoundedCornerShape(10.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Séries: $n/${e.sets}", color = Muted, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        Button(onClick = { onComplete(e) }, enabled = n < e.sets,
                            colors = ButtonDefaults.buttonColors(containerColor = White, disabledContainerColor = Color.DarkGray)) {
                            Icon(Icons.Filled.Check, null, tint = Color.Black)
                            Spacer(Modifier.width(4.dp)); Text(if (n == e.sets) "Concluído" else "Concluir série", color = Color.Black)
                        }
                    }
                }
            }
        }
        item {
            Button(onFinish, Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = White),
                shape = RoundedCornerShape(12.dp)) { Text("Finalizar treino", color = Color.Black, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun HistoryPage(historyRaw: String, sessions: Int, last: String, onBack: () -> Unit, modifier: Modifier) {
    val entries = remember(historyRaw) {
        try {
            val array = JSONArray(historyRaw)
            (0 until array.length()).map { array.getJSONObject(it) }.reversed()
        } catch (_: Exception) { emptyList<JSONObject>() }
    }
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar para início", tint = White) }
            Column {
                Text("Histórico", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Suas sessões de treinamento.", color = Muted, fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 12.dp)) {
            Stat("TREINOS", sessions.toString(), "finalizados", Modifier.weight(1f))
            Stat("ÚLTIMO", last.take(12), "treino", Modifier.weight(1f))
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.History, null, tint = Muted, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Nenhum treino registrado", color = White, fontWeight = FontWeight.Bold)
                    Text("Quando finalizar uma sessão, ela aparecerá aqui.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(entries, key = { it.optString("id") }) { entry ->
                    val timestamp = entry.optLong("finishedAt")
                    val dateLabel = if (timestamp > 0L) {
                        java.text.SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", java.util.Locale("pt", "BR"))
                            .format(java.util.Date(timestamp))
                    } else "Data não disponível"
                    val exercises = entry.optJSONArray("exercises") ?: JSONArray()
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(entry.optString("routineName", "Treino"), color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(dateLabel, color = Muted, fontSize = 10.sp)
                            val duration = entry.optInt("durationSeconds", 0)
                            val completedTotal = entry.optInt("completedSets", 0)
                            val plannedTotal = entry.optInt("totalSets", 0)
                            val volume = entry.optDouble("volumeKg", 0.0)
                            if (plannedTotal > 0) {
                                Text("$completedTotal/$plannedTotal séries · %02d min · %.0f kg de volume".format(duration / 60, volume),
                                    color = Soft, fontSize = 11.sp)
                            }
                            Text("${exercises.length()} exercícios registrados", color = Soft, fontSize = 11.sp)
                            if (exercises.length() > 0) {
                                HorizontalDivider(color = Color.White.copy(alpha = .08f))
                                for (i in 0 until exercises.length()) {
                                    val exercise = exercises.optJSONObject(i) ?: continue
                                    Text(exercise.optString("name", "Exercício"), color = Soft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    val setLogs = exercise.optJSONArray("sets")
                                    if (setLogs != null) {
                                        for (setIndex in 0 until setLogs.length()) {
                                            val set = setLogs.optJSONObject(setIndex) ?: continue
                                            val setNumber = set.optInt("setNumber", setIndex + 1)
                                            val kg = set.optString("loadKg").ifBlank { "—" }
                                            val repsValue = set.optString("reps").ifBlank { "—" }
                                            val rir = set.optString("rir")
                                            val completedLabel = if (set.optBoolean("completed")) "$kg kg × $repsValue reps" else "não concluída"
                                            Text("S$setNumber · $completedLabel" + if (rir.isNotBlank()) " · RIR $rir" else "",
                                                color = Muted, fontSize = 10.sp)
                                        }
                                    } else {
                                        val load = exercise.optString("loadKg").ifBlank { "—" }
                                        val repsValue = exercise.optString("reps").ifBlank { "—" }
                                        Text("${exercise.optInt("setsCompleted")} séries · $load kg · $repsValue reps",
                                            color = Muted, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePage(
    displayName: String,
    email: String,
    bio: String,
    onSave: (String, String) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    syncError: Boolean,
    modifier: Modifier
) {
    var editing by remember { mutableStateOf(false) }
    var nameDraft by remember(displayName) { mutableStateOf(displayName) }
    var bioDraft by remember(bio) { mutableStateOf(bio) }

    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Voltar para início", tint = White) }
            Text("Meu perfil", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.AccountCircle, null, tint = White, modifier = Modifier.size(68.dp))
                Spacer(Modifier.height(9.dp))
                Text(displayName.ifBlank { "Atleta FREAKY" }, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(email, color = Muted, fontSize = 12.sp)
                if (bio.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(bio, color = Soft, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { nameDraft = displayName; bioDraft = bio; editing = true }) {
                    Icon(Icons.Filled.Edit, null); Spacer(Modifier.width(6.dp)); Text("Editar perfil")
                }
            }
        }
        ProfileRow("Privacidade", "Privado")
        Text("O FREAKY é focado no seu acompanhamento individual de treinamento. Não possui feed ou comunidade.",
            color = Muted, fontSize = 12.sp)
        ProfileRow("Unidade de carga", "Quilogramas (kg)")
        ProfileRow("Tema", "Escuro")
        ProfileRow("Versão", "0.4.0")
        Text(
            if (syncError) "Não foi possível sincronizar. Verifique sua conexão."
            else "Seu perfil e seus dados de treino estão vinculados à sua conta.",
            color = if (syncError) Color(0xFFFFB74D) else Muted, fontSize = 12.sp
        )
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Filled.Logout, null); Spacer(Modifier.width(8.dp)); Text("Sair da conta")
        }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = Panel,
            title = { Text("Editar perfil", color = White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameDraft, onValueChange = { nameDraft = it.take(40) },
                        label = { Text("Nome de exibição") }, singleLine = true
                    )
                    OutlinedTextField(
                        value = bioDraft, onValueChange = { bioDraft = it.take(120) },
                        label = { Text("Descrição") }, minLines = 2, maxLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nameDraft.isNotBlank()) {
                        onSave(nameDraft.trim(), bioDraft.trim())
                        editing = false
                    }
                }) { Text("Salvar", color = White) }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar", color = Muted) } }
        )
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

@Composable
private fun AuthPage(auth: FirebaseAuth) {
    var createAccount by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.Start) {
        Text("FREAKY", color = White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
        Spacer(Modifier.height(22.dp))
        Text(if (createAccount) "Crie sua conta." else "Entre na sua conta.", color = White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(if (createAccount) "Salve suas rotinas e acompanhe sua evolução em qualquer aparelho."
            else "Acesse suas rotinas e seus dados sincronizados.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(25.dp))
        if (createAccount) {
            OutlinedTextField(displayName, { displayName = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Como quer ser chamado?") }, singleLine = true, shape = RoundedCornerShape(12.dp))
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(email, { email = it.trim() }, modifier = Modifier.fillMaxWidth(),
            label = { Text("E-mail") }, singleLine = true, shape = RoundedCornerShape(12.dp))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Senha (mínimo 6 caracteres)") }, singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), shape = RoundedCornerShape(12.dp))
        if (createAccount) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(confirmPassword, { confirmPassword = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Confirmar senha") }, singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), shape = RoundedCornerShape(12.dp))
        }
        if (message != null) {
            Spacer(Modifier.height(10.dp))
            Text(message!!, color = Color(0xFFFF8A80), fontSize = 12.sp)
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = {
            message = null
            if (email.isBlank() || !email.contains("@") || password.length < 6) {
                message = "Informe um e-mail válido e uma senha com pelo menos 6 caracteres."
            } else if (createAccount && (displayName.isBlank() || password != confirmPassword)) {
                message = "Preencha seu nome e confirme a mesma senha."
            } else {
                busy = true
                val task = if (createAccount) auth.createUserWithEmailAndPassword(email, password)
                    else auth.signInWithEmailAndPassword(email, password)
                task.addOnCompleteListener { result ->
                    busy = false
                    if (result.isSuccessful) {
                        val user = auth.currentUser
                        if (createAccount && user != null) {
                            FirebaseFirestore.getInstance().collection("users").document(user.uid)
                                .set(mapOf("displayName" to displayName.trim(), "email" to email, "createdAt" to System.currentTimeMillis()))
                        }
                    } else {
                        message = when (result.exception) {
                            is com.google.firebase.auth.FirebaseAuthUserCollisionException -> "Este e-mail já está cadastrado. Faça login."
                            is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException -> "E-mail ou senha incorretos."
                            is com.google.firebase.auth.FirebaseAuthWeakPasswordException -> "A senha precisa ter pelo menos 6 caracteres."
                            else -> result.exception?.localizedMessage ?: "Não foi possível autenticar. Verifique sua conexão."
                        }
                    }
                }
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = White, disabledContainerColor = Color.DarkGray),
            shape = RoundedCornerShape(12.dp)) {
            Text(if (busy) "Aguarde..." else if (createAccount) "Criar conta" else "Entrar", color = Color.Black, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = { createAccount = !createAccount; message = null }) {
            Text(if (createAccount) "Já tem conta? Entrar" else "Não tem conta? Criar agora", color = White)
        }
        Text("Ao continuar, seus dados de treino serão associados à sua conta.", color = Muted, fontSize = 10.sp)
    }
}
