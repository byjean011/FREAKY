package com.freaky.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private data class WorkoutSetLog(
    val loadKg: String = "",
    val reps: String = "",
    val rir: String = "",
    val completed: Boolean = false
)

@Composable
internal fun AdvancedWorkoutPage(
    routine: Routine,
    historyRaw: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onFinish: (JSONObject) -> Unit
) {
    val setLogs = remember(routine.id) { mutableStateMapOf<String, WorkoutSetLog>() }
    var restRemaining by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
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

    val totalSets = routine.exercises.sumOf { it.sets }
    val completedSets = setLogs.values.count { it.completed }
    val completedVolume = setLogs.values.filter { it.completed }.sumOf {
        val kg = it.loadKg.replace(",", ".").toDoubleOrNull() ?: 0.0
        val reps = it.reps.toIntOrNull() ?: 0
        kg * reps
    }

    fun previousExercise(exercise: Exercise): JSONObject? {
        return try {
            val entries = JSONArray(historyRaw)
            for (i in entries.length() - 1 downTo 0) {
                val exercises = entries.optJSONObject(i)?.optJSONArray("exercises") ?: continue
                for (j in 0 until exercises.length()) {
                    val item = exercises.optJSONObject(j) ?: continue
                    if (item.optString("exerciseId") == exercise.id ||
                        item.optString("name").equals(exercise.name, ignoreCase = true)) return item
                }
            }
            null
        } catch (_: Exception) { null }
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
        routine.exercises.forEach { exercise ->
            val setsArray = JSONArray()
            for (index in 0 until exercise.sets) {
                val log = setLogs["${exercise.id}:$index"] ?: WorkoutSetLog(reps = exercise.reps)
                setsArray.put(JSONObject()
                    .put("setNumber", index + 1)
                    .put("loadKg", log.loadKg)
                    .put("reps", log.reps)
                    .put("rir", log.rir)
                    .put("completed", log.completed))
            }
            exerciseResults.put(JSONObject()
                .put("exerciseId", exercise.id)
                .put("name", exercise.name)
                .put("setsCompleted", (0 until exercise.sets).count {
                    setLogs["${exercise.id}:$it"]?.completed == true
                })
                .put("sets", setsArray))
        }
        entry.put("exercises", exerciseResults)
        onFinish(entry)
    }

    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 15.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 26.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showExitDialog = true }) {
                    Icon(Icons.Filled.ArrowBack, "Sair do treino", tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("TREINO EM ANDAMENTO", color = Color(0xFF999999), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(routine.name, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
                Text("%02d:%02d".format(elapsedSeconds / 3600, (elapsedSeconds % 3600) / 60),
                    color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$completedSets/$totalSets séries", color = Color(0xFFBDBDBD), modifier = Modifier.weight(1f), fontSize = 12.sp)
                Text("%.0f kg de volume".format(completedVolume), color = Color(0xFFBDBDBD), fontSize = 12.sp)
            }
            LinearProgressIndicator(
                progress = { if (totalSets == 0) 0f else completedSets.toFloat() / totalSets },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(6.dp),
                color = Color.White, trackColor = Color(0xFF292929)
            )
        }

        if (restRemaining > 0) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202020)), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("DESCANSO", color = Color(0xFF999999), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("%02d:%02d".format(restRemaining / 60, restRemaining % 60),
                            color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { restRunning = !restRunning }) {
                                Icon(if (restRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null)
                                Text(if (restRunning) "Pausar" else "Retomar")
                            }
                            OutlinedButton(onClick = { restRemaining = (restRemaining + 15).coerceAtMost(3600) }) { Text("+15s") }
                            Button(onClick = { restRemaining = 0; restRunning = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                                Icon(Icons.Filled.SkipNext, null); Text("Pular")
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(routine.exercises, key = { _, exercise -> exercise.id }) { _, exercise ->
            val previous = remember(historyRaw, exercise.id, exercise.name) { previousExercise(exercise) }
            val previousSets = previous?.optJSONArray("sets")
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF191919)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(exercise.muscle.uppercase(), color = Color(0xFF999999), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(exercise.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Anterior: " + if (previous != null) {
                        val oldSets = previous.optInt("setsCompleted", 0)
                        "$oldSets séries registradas"
                    } else "Sem registro anterior",
                        color = Color(0xFFBDBDBD), fontSize = 10.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("SÉRIE", modifier = Modifier.weight(.55f), color = Color(0xFF999999), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("KG", modifier = Modifier.weight(1f), color = Color(0xFF999999), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("REPS", modifier = Modifier.weight(1f), color = Color(0xFF999999), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("RIR", modifier = Modifier.weight(.7f), color = Color(0xFF999999), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(42.dp))
                    }
                    for (index in 0 until exercise.sets) {
                        val key = "${exercise.id}:$index"
                        val oldSet = previousSets?.let { if (index < it.length()) it.optJSONObject(index) else null }
                        val oldLoad = oldSet?.optString("loadKg").orEmpty().ifBlank {
                            if (previousSets == null && index == 0) previous?.optString("loadKg").orEmpty() else ""
                        }
                        val oldReps = oldSet?.optString("reps").orEmpty().ifBlank {
                            if (previousSets == null && index == 0) previous?.optString("reps").orEmpty() else ""
                        }
                        val current = setLogs[key] ?: WorkoutSetLog(
                            loadKg = oldLoad,
                            reps = oldReps.ifBlank { exercise.reps }
                        )
                        var rirExpanded by remember(key) { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("${index + 1}", modifier = Modifier.weight(.55f), color = Color.White, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = current.loadKg,
                                onValueChange = { setLogs[key] = current.copy(loadKg = it.filter { c -> c.isDigit() || c == '.' || c == ',' }) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text(oldLoad.ifBlank { "0" }, fontSize = 11.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(9.dp)
                            )
                            OutlinedTextField(
                                value = current.reps,
                                onValueChange = { setLogs[key] = current.copy(reps = it.filter(Char::isDigit).take(3)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text("Reps", fontSize = 11.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(9.dp)
                            )
                            Box(Modifier.weight(.7f)) {
                                TextButton(
                                    onClick = { rirExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(current.rir.ifBlank { "—" }, color = Color.White, fontSize = 13.sp)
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
                                }
                            }
                            /* old RIR text field removed */
                                onValueChange = { setLogs[key] = current.copy(rir = it.filter(Char::isDigit).take(2)) },
                                modifier = Modifier.weight(.7f),
                                singleLine = true,
                                placeholder = { Text("—", fontSize = 11.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                                shape = RoundedCornerShape(9.dp)
                            )
                            IconButton(
                                onClick = {
                                    val updated = current.copy(completed = !current.completed)
                                    setLogs[key] = updated
                                    if (updated.completed) {
                                        restRemaining = exercise.rest
                                        restRunning = restRemaining > 0
                                    }
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Filled.Check, "Marcar série", tint = if (current.completed) Color(0xFF66BB6A) else Color(0xFF999999))
                            }
                        }
                        if (oldLoad.isNotBlank() || oldReps.isNotBlank()) {
                            Text("Anterior: ${oldLoad.ifBlank { "—" }} kg × ${oldReps.ifBlank { "—" }}",
                                color = Color(0xFF777777), fontSize = 9.sp, modifier = Modifier.padding(start = 25.dp))
                        }
                    }
                    Text("Meta: ${exercise.reps} reps · descanso ${exercise.rest}s",
                        color = Color(0xFF999999), fontSize = 10.sp)
                }
            }
        }

        item {
            Button(
                onClick = { showFinishDialog = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Finalizar treino", fontWeight = FontWeight.Bold) }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            containerColor = Color(0xFF191919),
            title = { Text("Finalizar treino?", color = Color.White) },
            text = { Text("Você concluiu $completedSets de $totalSets séries. O registro será salvo no histórico.", color = Color(0xFFBDBDBD)) },
            confirmButton = {
                TextButton(onClick = { showFinishDialog = false; finishWorkout() }) {
                    Text("Finalizar", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showFinishDialog = false }) { Text("Continuar", color = Color(0xFF999999)) } }
        )
    }
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF191919),
            title = { Text("Sair do treino?", color = Color.White) },
            text = { Text("O treino em andamento não será registrado no histórico.", color = Color(0xFFBDBDBD)) },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; onBack() }) { Text("Sair", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("Continuar treinando", color = Color(0xFF999999)) } }
        )
    }
}
