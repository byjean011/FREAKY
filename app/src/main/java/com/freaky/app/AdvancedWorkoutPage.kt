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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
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
private val WorkoutPanel = Color(0xFF141922)
private val WorkoutRaised = Color(0xFF202938)
private val WorkoutBorder = Color(0xFF2B3544)
private val WorkoutText = Color(0xFFF4F6FA)
private val WorkoutMuted = Color(0xFF929BAA)
private val WorkoutAccent = Color(0xFF3987F7)
private val WorkoutSuccess = Color(0xFF245C3B)
private val WorkoutWarmup = Color(0xFFE5B94F)
private val WorkoutFailure = Color(0xFFE17B74)

private data class WorkoutSetLog(
    val loadKg: String = "",
    val reps: String = "",
    val rir: String = "",
    val completed: Boolean = false,
    val setType: String = "normal"
)

private fun formatWorkoutTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val remaining = safe % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, remaining)
    else "%02d:%02d".format(minutes, remaining)
}

private fun formatRestTime(seconds: Int): String {
    if (seconds <= 0) return "Desativado"
    val minutes = seconds / 60
    val remaining = seconds % 60
    return when {
        minutes == 0 -> seconds.toString() + "s"
        remaining == 0 -> minutes.toString() + "min"
        else -> minutes.toString() + "min " + remaining + "s"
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
    val exerciseNotes = remember(routine.id) { mutableStateMapOf<String, String>() }
    val restDurations = remember(routine.id) { mutableStateMapOf<String, Int>() }

    val elapsedSecondsState = remember(routine.id) { mutableIntStateOf(0) }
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
            elapsedSecondsState.intValue += 1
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
        // O botão Voltar do Android retorna diretamente à tela anterior.
        // O botão de seta da interface continua oferecendo a confirmação de descarte.
        timerRunning = false
        restRunning = false
        onBack()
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

    fun removeWorkoutSet(exerciseId: String, index: Int, count: Int) {
        if (count <= 1) return
        val saved = (0 until count).mapNotNull { oldIndex ->
            if (oldIndex == index) null
            else setLogs[exerciseId + ":" + oldIndex]?.let { Pair(oldIndex, it) }
        }
        for (oldIndex in 0 until count) setLogs.remove(exerciseId + ":" + oldIndex)
        setCounts[exerciseId] = count - 1
        saved.forEach { (oldIndex, log) ->
            val newIndex = if (oldIndex > index) oldIndex - 1 else oldIndex
            setLogs[exerciseId + ":" + newIndex] = log
        }
    }

    fun removeWorkoutExercise(exercise: Exercise) {
        val count = setCounts[exercise.id] ?: exercise.sets
        for (index in 0 until count) setLogs.remove(exercise.id + ":" + index)
        setCounts.remove(exercise.id)
        exerciseNotes.remove(exercise.id)
        restDurations.remove(exercise.id)
        sessionExercises.removeAll { it.id == exercise.id }
    }

    fun finishWorkout() {
        val entry = JSONObject()
            .put("id", java.util.UUID.randomUUID().toString())
            .put("routineName", routine.name)
            .put("finishedAt", System.currentTimeMillis())
            .put("durationSeconds", elapsedSecondsState.intValue)
            .put("completedSets", completedSets)
            .put("totalSets", totalSets)
            .put("volumeKg", completedVolume)

        val exerciseResults = JSONArray()
        sessionExercises.forEach { exercise ->
            val count = setCounts[exercise.id] ?: exercise.sets
            val setsArray = JSONArray()
            for (index in 0 until count) {
                val key = exercise.id + ":" + index
                val oldSet = setLogs[key] ?: WorkoutSetLog()
                setsArray.put(
                    JSONObject()
                        .put("setNumber", index + 1)
                        .put("loadKg", oldSet.loadKg)
                        .put("reps", oldSet.reps)
                        .put("rir", oldSet.rir)
                        .put("setType", oldSet.setType)
                        .put("completed", oldSet.completed)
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
                    .put("restSeconds", restDurations[exercise.id] ?: exercise.rest)
                    .put("note", exerciseNotes[exercise.id].orEmpty())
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
                .padding(start = 7.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showExitDialog = true },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Descartar ou sair", tint = WorkoutText)
            }
            Column(Modifier.weight(1f)) {
                Text("Registrar treino", color = WorkoutText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(routine.name, color = WorkoutMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                color = WorkoutPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, WorkoutBorder)
            ) {
                Row(
                    modifier = Modifier.padding(start = 7.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Timer, null, tint = WorkoutAccent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    WorkoutElapsedText(elapsedSecondsState, WorkoutText, 11.sp, FontWeight.SemiBold)
                    IconButton(
                        onClick = { timerRunning = !timerRunning },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (timerRunning) "Pausar cronômetro" else "Retomar cronômetro",
                            tint = WorkoutText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(5.dp))
            Button(
                onClick = { showFinishDialog = true },
                modifier = Modifier.height(37.dp),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WorkoutAccent, contentColor = Color.White)
            ) {
                Text("Finalizar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = WorkoutAccent,
            trackColor = WorkoutBorder
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WorkoutPanel)
                .padding(horizontal = 19.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkoutElapsedMetric(elapsedSecondsState)
            WorkoutMetric("VOLUME", "%.1f kg".format(completedVolume), Alignment.CenterHorizontally)
            WorkoutMetric("SÉRIES", completedSets.toString() + "/" + totalSets, Alignment.End)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 12.dp)
        ) {
            itemsIndexed(sessionExercises, key = { _, exercise -> exercise.id }) { exerciseIndex, exercise ->
                val previous = remember(historyRaw, exercise.id, exercise.name) {
                    previousExercise(exercise)
                }
                val previousSets = previous?.optJSONArray("sets")
                val exerciseSetCount = setCounts[exercise.id] ?: exercise.sets
                val restSeconds = restDurations[exercise.id] ?: exercise.rest
                var exerciseMenuExpanded by remember(exercise.id) { mutableStateOf(false) }
                var restMenuExpanded by remember(exercise.id) { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 11.dp, bottom = 13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = WorkoutRaised,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.FitnessCenter, null, tint = WorkoutAccent, modifier = Modifier.size(17.dp))
                            }
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                exercise.name,
                                color = WorkoutAccent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                exercise.muscle + " · " + exerciseSetCount + " séries",
                                color = WorkoutMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box {
                            IconButton(onClick = { exerciseMenuExpanded = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Opções do exercício", tint = WorkoutMuted)
                            }
                            DropdownMenu(
                                expanded = exerciseMenuExpanded,
                                onDismissRequest = { exerciseMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Mover para cima") },
                                    leadingIcon = { Icon(Icons.Filled.ArrowUpward, null) },
                                    enabled = exerciseIndex > 0,
                                    onClick = {
                                        val item = sessionExercises.removeAt(exerciseIndex)
                                        sessionExercises.add(exerciseIndex - 1, item)
                                        exerciseMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Mover para baixo") },
                                    leadingIcon = { Icon(Icons.Filled.ArrowDownward, null) },
                                    enabled = exerciseIndex < sessionExercises.lastIndex,
                                    onClick = {
                                        val item = sessionExercises.removeAt(exerciseIndex)
                                        sessionExercises.add(exerciseIndex + 1, item)
                                        exerciseMenuExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Remover do treino") },
                                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) },
                                    onClick = {
                                        removeWorkoutExercise(exercise)
                                        exerciseMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = exerciseNotes[exercise.id].orEmpty(),
                        onValueChange = { exerciseNotes[exercise.id] = it.take(240) },
                        modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 3.dp),
                        placeholder = { Text("Adicionar anotação...", color = WorkoutMuted, fontSize = 11.sp) },
                        textStyle = TextStyle(color = WorkoutText, fontSize = 11.sp),
                        singleLine = false,
                        maxLines = 2,
                        shape = RoundedCornerShape(9.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Timer, null, tint = WorkoutAccent, modifier = Modifier.size(15.dp))
                        Box {
                            TextButton(
                                onClick = { restMenuExpanded = true },
                                contentPadding = PaddingValues(start = 5.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Text("Rest timer: " + formatRestTime(restSeconds), color = WorkoutAccent, fontSize = 11.sp)
                            }
                            DropdownMenu(
                                expanded = restMenuExpanded,
                                onDismissRequest = { restMenuExpanded = false }
                            ) {
                                listOf(0, 30, 45, 60, 90, 120, 150, 180, 240).forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(formatRestTime(option)) },
                                        onClick = {
                                            restDurations[exercise.id] = option
                                            restMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkoutTableLabel("SET", 0.48f)
                        WorkoutTableLabel("ANTERIOR", 0.94f)
                        WorkoutTableLabel("KG", 0.82f)
                        WorkoutTableLabel("REPS", 0.82f)
                        WorkoutTableLabel("RIR", 0.62f)
                        Spacer(Modifier.weight(0.43f))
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
                        val oldType = oldSet?.optString("setType").orEmpty().ifBlank { "normal" }
                        val current = setLogs[key] ?: WorkoutSetLog(
                            loadKg = oldLoad,
                            reps = oldReps,
                            setType = oldType
                        )
                        var setMenuExpanded by remember(key) { mutableStateOf(false) }
                        var rirExpanded by remember(key) { mutableStateOf(false) }
                        val typeLabel = when (current.setType) {
                            "warmup" -> "W"
                            "failure" -> "F"
                            else -> (index + 1).toString()
                        }
                        val typeColor = when (current.setType) {
                            "warmup" -> WorkoutWarmup
                            "failure" -> WorkoutFailure
                            else -> WorkoutText
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (current.completed) WorkoutSuccess else Color.Transparent)
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.weight(0.48f)) {
                                TextButton(
                                    onClick = { setMenuExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(typeLabel, color = typeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                DropdownMenu(
                                    expanded = setMenuExpanded,
                                    onDismissRequest = { setMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Série normal") },
                                        onClick = {
                                            setLogs[key] = current.copy(setType = "normal")
                                            setMenuExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Aquecimento (W)") },
                                        onClick = {
                                            setLogs[key] = current.copy(setType = "warmup")
                                            setMenuExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Falha (F)") },
                                        onClick = {
                                            setLogs[key] = current.copy(setType = "failure")
                                            setMenuExpanded = false
                                        }
                                    )
                                    if (exerciseSetCount > 1) {
                                        DropdownMenuItem(
                                            text = { Text("Remover série") },
                                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) },
                                            onClick = {
                                                removeWorkoutSet(exercise.id, index, exerciseSetCount)
                                                setMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Text(
                                if (oldLoad.isBlank() && oldReps.isBlank()) "—"
                                else oldLoad.ifBlank { "—" } + " × " + oldReps.ifBlank { "—" },
                                modifier = Modifier.weight(0.94f),
                                color = if (current.completed) Color(0xFFD1EBD9) else WorkoutMuted,
                                fontSize = 9.sp,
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
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        current.rir.ifBlank { "—" },
                                        color = if (current.rir.isBlank()) WorkoutMuted else WorkoutText,
                                        fontSize = 12.sp,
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
                                    .weight(0.43f)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(if (current.completed) WorkoutSuccess else WorkoutRaised)
                                    .border(1.dp, if (current.completed) WorkoutSuccess else WorkoutBorder, CircleShape)
                                    .clickable {
                                        val updated = current.copy(completed = !current.completed)
                                        setLogs[key] = updated
                                        if (updated.completed) {
                                            restRemaining = restSeconds
                                            restRunning = restRemaining > 0
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Marcar série como concluída",
                                    tint = if (current.completed) Color.White else WorkoutMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { setCounts[exercise.id] = exerciseSetCount + 1 },
                        modifier = Modifier.fillMaxWidth().padding(top = 5.dp).height(37.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, WorkoutBorder),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkoutText)
                    ) {
                        Icon(Icons.Filled.Add, null, tint = WorkoutMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Adicionar série", color = WorkoutMuted, fontSize = 11.sp)
                    }
                }
                HorizontalDivider(color = WorkoutBorder.copy(alpha = 0.75f), thickness = 1.dp)
            }

            item {
                OutlinedButton(
                    onClick = { showExercisePicker = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WorkoutAccent.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkoutAccent)
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(7.dp))
                    Text("Adicionar exercício", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TextButton(
                    onClick = { showExitDialog = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp)
                ) {
                    Text("Descartar treino", color = WorkoutMuted, fontSize = 11.sp)
                }
            }
        }

        if (restRemaining > 0) {
            Surface(
                color = WorkoutPanel,
                border = BorderStroke(1.dp, WorkoutBorder),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Timer, null, tint = WorkoutAccent, modifier = Modifier.size(17.dp))
                    Column(Modifier.weight(1f)) {
                        Text("DESCANSO", color = WorkoutMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "%02d:%02d".format(restRemaining / 60, restRemaining % 60),
                            color = WorkoutText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(
                        onClick = { restRemaining = (restRemaining - 15).coerceAtLeast(0) },
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) { Text("−15", color = WorkoutMuted, fontSize = 10.sp) }
                    IconButton(
                        onClick = { restRunning = !restRunning },
                        modifier = Modifier.size(31.dp)
                    ) {
                        Icon(
                            if (restRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Pausar ou retomar descanso",
                            tint = WorkoutAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TextButton(
                        onClick = { restRemaining = (restRemaining + 15).coerceAtMost(3600) },
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) { Text("+15", color = WorkoutMuted, fontSize = 10.sp) }
                    IconButton(onClick = { restRemaining = 0; restRunning = false }, modifier = Modifier.size(31.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Pular descanso", tint = WorkoutAccent)
                    }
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
                shape = RoundedCornerShape(19.dp),
                color = WorkoutPanel,
                border = BorderStroke(1.dp, WorkoutBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Adicionar exercício", color = WorkoutText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Biblioteca de exercícios", color = WorkoutMuted, fontSize = 10.sp)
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
                        shape = RoundedCornerShape(10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            items(matchingExercises, key = { it.name }) { item ->
                                val alreadyAdded = sessionExercises.any { it.name.equals(item.name, ignoreCase = true) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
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
                                        .padding(horizontal = 7.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, color = WorkoutText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(item.muscle + " · " + item.equipment, color = WorkoutMuted, fontSize = 10.sp)
                                    }
                                    Text(
                                        if (alreadyAdded) "Adicionado" else "Adicionar",
                                        color = if (alreadyAdded) WorkoutMuted else WorkoutAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                HorizontalDivider(color = WorkoutBorder.copy(alpha = 0.6f))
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
                    "Duração: " + formatWorkoutTime(elapsedSecondsState.intValue) +
                        " · Séries: " + completedSets + "/" + totalSets +
                        " · Volume: %.1f kg".format(completedVolume) +
                        ". O treino será salvo no histórico.",
                    color = WorkoutMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { showFinishDialog = false; timerRunning = false; finishWorkout() }) {
                    Text("Finalizar e salvar", color = WorkoutAccent, fontWeight = FontWeight.Bold)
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
            title = { Text("Descartar treino?", color = WorkoutText) },
            text = {
                Text(
                    "O treino em andamento ainda não foi salvo no histórico. Deseja descartar esta sessão?",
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
                ) { Text("Descartar", color = WorkoutAccent) }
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
private fun WorkoutElapsedText(
    elapsedSeconds: androidx.compose.runtime.MutableIntState,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight
) {
    Text(
        formatWorkoutTime(elapsedSeconds.intValue),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight
    )
}

@Composable
private fun WorkoutElapsedMetric(elapsedSeconds: androidx.compose.runtime.MutableIntState) {
    WorkoutMetric("DURAÇÃO", formatWorkoutTime(elapsedSeconds.intValue), Alignment.Start)
}

@Composable
private fun WorkoutMetric(
    label: String,
    value: String,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(label, color = WorkoutMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Text(value, color = WorkoutText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RowScope.WorkoutTableLabel(label: String, weight: Float) {
    Text(
        label,
        modifier = Modifier.weight(weight),
        color = WorkoutMuted,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun WorkoutNumberField(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(WorkoutRaised)
            .border(1.dp, WorkoutBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
            textStyle = TextStyle(
                color = WorkoutText,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            ),
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (value.isBlank()) {
                        Text(
                            placeholder,
                            color = WorkoutMuted,
                            fontSize = 9.sp,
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
