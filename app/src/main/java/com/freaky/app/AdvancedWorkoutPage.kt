package com.freaky.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private val WorkoutBg = Color(0xFF090B0F)
private val WorkoutPanel = Color(0xFF151922)
private val WorkoutRaised = Color(0xFF1C2330)
private val WorkoutBorder = Color(0xFF2A3342)
private val WorkoutText = Color(0xFFF4F6FA)
private val WorkoutMuted = Color(0xFF929BAA)
private val WorkoutAccent = Color(0xFF4C8DFF)
private val WorkoutSuccess = Color(0xFF45C486)

private data class WorkoutSetLog(
    val loadKg: String = "",
    val reps: String = "",
    val rir: String = "",
    val completed: Boolean = false
)

private fun formatWorkoutTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val remaining = safe % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, remaining)
    } else {
        "%02d:%02d".format(minutes, remaining)
    }
}

@Composable
internal fun AdvancedWorkoutPage(
    routine: Routine,
    historyRaw: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onFinish: (JSONObject) -> Unit
) {
    val sessionExercises = remember(routine.id) {
        mutableStateListOf<Exercise>().apply { addAll(routine.exercises) }
    }
    val setCounts = remember(routine.id) {
        mutableStateMapOf<String, Int>().apply {
            routine.exercises.forEach { this[it.id] = it.sets }
        }
    }
    val setLogs = remember(routine.id) { mutableStateMapOf<String, WorkoutSetLog>() }

    var elapsedSeconds by remember(routine.id) { mutableIntStateOf(0) }
    var timerRunning by remember(routine.id) { mutableStateOf(true) }
    var restRemaining by remember(routine.id) { mutableIntStateOf(0) }
    var restRunning by remember(routine.id) { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var librarySearch by remember { mutableStateOf("") }
    var libraryCategory by remember { mutableStateOf("Todos") }

    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000)
            elapsedSeconds += 1
        }
    }
    LaunchedEffect(restRunning, restRemaining) {
        if (restRunning && restRemaining > 0) {
            delay(1000)
            restRemaining = (restRemaining - 1).coerceAtLeast(0)
        } else if (restRemaining == 0) {
            restRunning = false
        }
    }
    BackHandler(enabled = !showExercisePicker && !showFinishDialog && !showExitDialog) {
        showExitDialog = true
    }

    val totalSets = sessionExercises.sumOf { setCounts[it.id] ?: it.sets }
    val completedSets = setLogs.values.count { it.completed }
    val completedVolume = setLogs.values.filter { it.completed }.sumOf {
        val kg = it.loadKg.replace(",", ".").toDoubleOrNull() ?: 0.0
        val reps = it.reps.toIntOrNull() ?: 0
        kg * reps
    }
    val progress = if (totalSets == 0) 0f else (completedSets.toFloat() / totalSets).coerceIn(0f, 1f)

    fun previousExercise(exercise: Exercise): JSONObject? {
        return try {
            val entries = JSONArray(historyRaw)
            for (i in entries.length() - 1 downTo 0) {
                val exercises = entries.optJSONObject(i)?.optJSONArray("exercises") ?: continue
                for (j in 0 until exercises.length()) {
                    val item = exercises.optJSONObject(j) ?: continue
                    if (item.optString("exerciseId") == exercise.id ||
                        item.optString("name").equals(exercise.name, ignoreCase = true)
                    ) return item
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun finishWorkout() {
        val entry = JSONObject()
            .put("id", java.util.UUID.randomUUID().toString())
            .put("routineName", routine.name)
            .put("finishedAt", System.currentTimeMillis())
            .put("durationSeconds", elapsedSeconds)
            .put("completedSets", completedSets)
            .put("totalSets", totalSets)
            .put("volumeKg", completedVolume)

        val exerciseResults = JSONArray()
        sessionExercises.forEach { exercise ->
            val count = setCounts[exercise.id] ?: exercise.sets
            val setsArray = JSONArray()
            for (index in 0 until count) {
                val key = exercise.id + ":" + index
                val log = setLogs[key] ?: WorkoutSetLog()
                setsArray.put(
                    JSONObject()
                        .put("setNumber", index + 1)
                        .put("loadKg", log.loadKg)
                        .put("reps", log.reps)
                        .put("rir", log.rir)
                        .put("completed", log.completed)
                )
            }
            exerciseResults.put(
                JSONObject()
                    .put("exerciseId", exercise.id)
                    .put("name", exercise.name)
                    .put("setsCompleted", (0 until count).count {
                        setLogs[exercise.id + ":" + it]?.completed == true
                    })
                    .put("setCount", count)
                    .put("sets", setsArray)
            )
        }
        entry.put("exercises", exerciseResults)
        onFinish(entry)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WorkoutBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WorkoutBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showExitDialog = true },
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Sair do treino", tint = WorkoutText)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "TREINO EM ANDAMENTO",
                    color = WorkoutMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    routine.name,
                    color = WorkoutText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = WorkoutPanel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, WorkoutBorder)
            ) {
                Row(
                    modifier = Modifier.padding(start = 9.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Timer, null, tint = WorkoutAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        formatWorkoutTime(elapsedSeconds),
                        color = WorkoutText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = { timerRunning = !timerRunning },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (timerRunning) "Pausar cronômetro" else "Retomar cronômetro",
                            tint = WorkoutText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 5.dp, bottom = 18.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    border = BorderStroke(1.dp, WorkoutBorder),
                    colors = CardDefaults.cardColors(containerColor = WorkoutPanel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("PROGRESSO DO TREINO", color = WorkoutMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Text(
                                    completedSets.toString() + " de " + totalSets + " séries concluídas",
                                    color = WorkoutText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                (progress * 100).toInt().toString() + "%",
                                color = WorkoutAccent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 13.dp)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = WorkoutAccent,
                            trackColor = WorkoutBorder
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("DURAÇÃO", color = WorkoutMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(formatWorkoutTime(elapsedSeconds), color = WorkoutText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("EXERCÍCIOS", color = WorkoutMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(sessionExercises.size.toString(), color = WorkoutText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("VOLUME", color = WorkoutMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("%.1f kg".format(completedVolume), color = WorkoutText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (restRemaining > 0) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(17.dp),
                        border = BorderStroke(1.dp, WorkoutAccent.copy(alpha = 0.35f)),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF172338))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(13.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Timer, null, tint = WorkoutAccent, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("TEMPO DE DESCANSO", color = WorkoutText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            }
                            Text(
                                "%02d:%02d".format(restRemaining / 60, restRemaining % 60),
                                color = WorkoutText,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { restRemaining = (restRemaining - 15).coerceAtLeast(0) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) { Text("−15s") }
                                OutlinedButton(
                                    onClick = { restRunning = !restRunning },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(if (restRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (restRunning) "Pausar" else "Retomar")
                                }
                                OutlinedButton(
                                    onClick = { restRemaining = (restRemaining + 15).coerceAtMost(3600) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) { Text("+15s") }
                                IconButton(onClick = { restRemaining = 0; restRunning = false }) {
                                    Icon(Icons.Filled.SkipNext, contentDescription = "Pular descanso", tint = WorkoutAccent)
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(sessionExercises, key = { _, exercise -> exercise.id }) { _, exercise ->
                val previous = remember(historyRaw, exercise.id, exercise.name) {
                    previousExercise(exercise)
                }
                val previousSets = previous?.optJSONArray("sets")
                val exerciseSetCount = setCounts[exercise.id] ?: exercise.sets
                val previousCompleted = previous?.optInt("setsCompleted", 0) ?: 0

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, WorkoutBorder),
                    colors = CardDefaults.cardColors(containerColor = WorkoutPanel)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = WorkoutAccent.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.FitnessCenter, null, tint = WorkoutAccent, modifier = Modifier.size(19.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    exercise.name,
                                    color = WorkoutText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    exercise.muscle.uppercase() + "  ·  " + exerciseSetCount + " séries",
                                    color = WorkoutMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "SÉRIE",
                                modifier = Modifier.weight(0.46f),
                                color = WorkoutMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "ANTERIOR",
                                modifier = Modifier.weight(0.92f),
                                color = WorkoutMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "KG",
                                modifier = Modifier.weight(0.82f),
                                color = WorkoutMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "REPS",
                                modifier = Modifier.weight(0.82f),
                                color = WorkoutMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "RIR",
                                modifier = Modifier.weight(0.62f),
                                color = WorkoutMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.weight(0.45f))
                        }

                        for (index in 0 until exerciseSetCount) {
                            val key = exercise.id + ":" + index
                            val oldSet = previousSets?.let {
                                if (index < it.length()) it.optJSONObject(index) else null
                            }
                            val oldLoad = oldSet?.optString("loadKg").orEmpty().ifBlank {
                                if (previousSets == null && index == 0) previous?.optString("loadKg").orEmpty() else ""
                            }
                            val oldReps = oldSet?.optString("reps").orEmpty().ifBlank {
                                if (previousSets == null && index == 0) previous?.optString("reps").orEmpty() else ""
                            }
                            val current = setLogs[key] ?: WorkoutSetLog(loadKg = oldLoad, reps = oldReps)
                            var rirExpanded by remember(key) { mutableStateOf(false) }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    (index + 1).toString(),
                                    modifier = Modifier.weight(0.46f),
                                    color = if (current.completed) WorkoutSuccess else WorkoutText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    if (oldLoad.isBlank() && oldReps.isBlank()) "—" else oldLoad.ifBlank { "—" } + " × " + oldReps.ifBlank { "—" },
                                    modifier = Modifier.weight(0.92f),
                                    color = WorkoutMuted,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                                WorkoutNumberField(
                                    value = current.loadKg,
                                    placeholder = "0",
                                    keyboardType = KeyboardType.Decimal,
                                    onValueChange = { input ->
                                        setLogs[key] = current.copy(loadKg = input.filter { it.isDigit() || it == '.' || it == ',' })
                                    },
                                    modifier = Modifier.weight(0.82f)
                                )
                                WorkoutNumberField(
                                    value = current.reps,
                                    placeholder = exercise.reps,
                                    keyboardType = KeyboardType.Number,
                                    onValueChange = { input ->
                                        setLogs[key] = current.copy(reps = input.filter(Char::isDigit).take(3))
                                    },
                                    modifier = Modifier.weight(0.82f)
                                )
                                Box(Modifier.weight(0.62f)) {
                                    TextButton(
                                        onClick = { rirExpanded = true },
                                        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            current.rir.ifBlank { "—" },
                                            color = if (current.rir.isBlank()) WorkoutMuted else WorkoutText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = rirExpanded,
                                        onDismissRequest = { rirExpanded = false }
                                    ) {
                                        (0..5).forEach { rirValue ->
                                            DropdownMenuItem(
                                                text = { Text(rirValue.toString()) },
                                                onClick = {
                                                    setLogs[key] = current.copy(rir = rirValue.toString())
                                                    rirExpanded = false
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Limpar") },
                                            onClick = {
                                                setLogs[key] = current.copy(rir = "")
                                                rirExpanded = false
                                            }
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .height(36.dp)
                                        .clip(CircleShape)
                                        .background(if (current.completed) WorkoutSuccess else WorkoutRaised)
                                        .border(1.dp, if (current.completed) WorkoutSuccess else WorkoutBorder, CircleShape)
                                        .clickable {
                                            val updated = current.copy(completed = !current.completed)
                                            setLogs[key] = updated
                                            if (updated.completed) {
                                                restRemaining = exercise.rest
                                                restRunning = restRemaining > 0
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Marcar série como concluída",
                                        tint = if (current.completed) Color(0xFF07130D) else WorkoutMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { setCounts[exercise.id] = exerciseSetCount + 1 },
                                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Filled.Add, null, tint = WorkoutAccent, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Adicionar série", color = WorkoutAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                "Anterior: " + if (previous == null) "—" else previousCompleted.toString() + " séries",
                                color = WorkoutMuted,
                                fontSize = 9.sp
                            )
                        }
                        Text(
                            "Meta: " + exercise.reps + " reps  ·  Descanso: " + exercise.rest + "s",
                            color = WorkoutMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showExercisePicker = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, WorkoutBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkoutText)
                ) {
                    Icon(Icons.Filled.Add, null, tint = WorkoutAccent)
                    Spacer(Modifier.width(7.dp))
                    Text("Adicionar exercício", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Surface(
            color = WorkoutPanel,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, WorkoutBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        completedSets.toString() + "/" + totalSets + " SÉRIES",
                        color = WorkoutMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        "%.1f kg".format(completedVolume),
                        color = WorkoutText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = { showFinishDialog = true },
                    modifier = Modifier.weight(1.25f).height(49.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorkoutAccent,
                        contentColor = Color.White
                    )
                ) {
                    Text("Finalizar treino", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showExercisePicker) {
        val matchingExercises = remember(librarySearch, libraryCategory, sessionExercises.size) {
            allLibraryExercises().filter { item ->
                (libraryCategory == "Todos" || item.muscle == libraryCategory) &&
                    (librarySearch.isBlank() ||
                        item.name.contains(librarySearch, ignoreCase = true) ||
                        item.muscle.contains(librarySearch, ignoreCase = true) ||
                        item.equipment.contains(librarySearch, ignoreCase = true))
            }.sortedBy { it.name.lowercase() }
        }
        Dialog(onDismissRequest = { showExercisePicker = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 360.dp, max = 620.dp),
                shape = RoundedCornerShape(20.dp),
                color = WorkoutPanel,
                border = BorderStroke(1.dp, WorkoutBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Adicionar exercício", color = WorkoutText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Escolha na biblioteca do FREAKY", color = WorkoutMuted, fontSize = 11.sp)
                        }
                        TextButton(onClick = { showExercisePicker = false }) {
                            Text("Fechar", color = WorkoutAccent)
                        }
                    }
                    OutlinedTextField(
                        value = librarySearch,
                        onValueChange = { librarySearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Buscar exercício") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        libraryCategories().forEach { category ->
                            FilterChip(
                                selected = libraryCategory == category,
                                onClick = { libraryCategory = category },
                                label = { Text(category, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WorkoutAccent,
                                    selectedLabelColor = Color.White,
                                    labelColor = WorkoutMuted
                                )
                            )
                        }
                    }
                    if (matchingExercises.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Nenhum exercício encontrado.", color = WorkoutMuted)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(matchingExercises, key = { it.name }) { item ->
                                val alreadyAdded = sessionExercises.any { it.name.equals(item.name, ignoreCase = true) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !alreadyAdded) {
                                            val exercise = Exercise(
                                                java.util.UUID.randomUUID().toString(),
                                                item.name,
                                                item.muscle,
                                                3,
                                                "8–12",
                                                90
                                            )
                                            sessionExercises.add(exercise)
                                            setCounts[exercise.id] = exercise.sets
                                            librarySearch = ""
                                            libraryCategory = "Todos"
                                            showExercisePicker = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, color = WorkoutText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(item.muscle + " · " + item.equipment, color = WorkoutMuted, fontSize = 10.sp)
                                    }
                                    Text(
                                        if (alreadyAdded) "Adicionado" else "Adicionar",
                                        color = if (alreadyAdded) WorkoutMuted else WorkoutAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                HorizontalDivider(color = WorkoutBorder.copy(alpha = 0.65f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            containerColor = WorkoutPanel,
            title = { Text("Finalizar treino?", color = WorkoutText) },
            text = {
                Text(
                    "Você concluiu " + completedSets + " de " + totalSets +
                        " séries. Volume registrado: %.1f kg. O treino será salvo no histórico.".format(completedVolume),
                    color = WorkoutMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { showFinishDialog = false; timerRunning = false; finishWorkout() }) {
                    Text("Finalizar", color = WorkoutAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text("Continuar treinando", color = WorkoutMuted)
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = WorkoutPanel,
            title = { Text("Sair do treino?", color = WorkoutText) },
            text = {
                Text(
                    "O treino em andamento ainda não foi salvo no histórico. Deseja sair mesmo assim?",
                    color = WorkoutMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        timerRunning = false
                        restRunning = false
                        onBack()
                    }
                ) { Text("Sair", color = WorkoutAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Continuar treinando", color = WorkoutMuted)
                }
            }
        )
    }
}

@Composable
private fun WorkoutNumberField(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(39.dp)
            .clip(shape)
            .background(WorkoutRaised)
            .border(1.dp, WorkoutBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
            textStyle = TextStyle(
                color = WorkoutText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            ),
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (value.isBlank()) {
                        Text(
                            placeholder,
                            color = WorkoutMuted,
                            fontSize = 10.sp,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}
