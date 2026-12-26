package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.GoalModel
import com.example.data.ReminderModel
import com.example.reminders.ReminderScheduler
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProgressRing
import com.example.ui.i18n.AppStrings
import java.util.Locale

@Composable
fun GoalsView(
    strings: AppStrings,
    goals: List<GoalModel>,
    onSaveGoal: (existing: GoalModel?, title: String, category: String, targetDate: String, progress: Int, notes: String) -> Unit,
    onToggleGoal: (GoalModel) -> Unit,
    onDeleteGoal: (GoalModel) -> Unit
) {
    var editingGoal by remember { mutableStateOf<GoalModel?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("goals_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    EmptyStateCard(icon = Icons.Rounded.Flag, message = strings.emptyList)
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    val displayPct = if (goal.completed) 100 else goal.progressPercent.coerceIn(0, 99)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ProgressRing(
                                    progress = displayPct / 100f,
                                    color = if (goal.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    size = 54.dp,
                                    strokeWidth = 5.dp,
                                    label = "$displayPct%"
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (goal.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${goal.category} • ${goal.targetDate} • ${if (goal.completed) strings.done else strings.active}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (goal.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (goal.notes.isNotBlank()) {
                                        Text(
                                            text = goal.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onToggleGoal(goal) }) {
                                    Icon(
                                        imageVector = if (goal.completed) Icons.Rounded.Replay else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (goal.completed) strings.active else strings.done)
                                }
                                IconButton(onClick = {
                                    editingGoal = goal
                                    showDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteGoal(goal) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingGoal = null
                showDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_goal_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addGoal)
        }
    }

    if (showDialog) {
        GoalDialog(
            strings = strings,
            existing = editingGoal,
            onDismiss = { showDialog = false },
            onSave = { title, cat, date, prog, notes ->
                onSaveGoal(editingGoal, title, cat, date, prog, notes)
                showDialog = false
            }
        )
    }
}

@Composable
private fun GoalDialog(
    strings: AppStrings,
    existing: GoalModel?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "PERSONAL") }
    var targetDate by remember { mutableStateOf(existing?.targetDate ?: "2027-12-31") }
    var progress by remember { mutableFloatStateOf((existing?.progressPercent ?: 0).toFloat()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.addGoal else strings.editGoal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("PERSONAL", "FINANCE", "HEALTH", "BUSINESS", "PROJECT", "FAMILY")) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = { Text(strings.targetDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column {
                    val intPct = progress.toInt()
                    val statusLabel = if (intPct >= 100) strings.done else strings.active
                    Text("${strings.progressLabel}: $intPct% ($statusLabel)", style = MaterialTheme.typography.labelLarge)
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, targetDate, progress.toInt(), notes) },
                enabled = title.isNotBlank() && DateUtils.isValidIsoDate(targetDate)
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun RemindersView(
    strings: AppStrings,
    reminders: List<ReminderModel>,
    soundEnabled: Boolean,
    onAddReminder: (title: String, message: String, date: String, hour: Int, minute: Int, repeat: String, sound: Boolean) -> Unit,
    onToggleReminder: (ReminderModel) -> Unit,
    onDeleteReminder: (ReminderModel) -> Unit,
    onToggleSoundPref: (Boolean) -> Unit,
    onTestReminder: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            Toast.makeText(context, strings.notifEnabledMsg, Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("reminders_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.notifHint, style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.soundSetting, style = MaterialTheme.typography.titleSmall)
                            Switch(checked = soundEnabled, onCheckedChange = onToggleSoundPref)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                FilledTonalButton(
                                    onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.allowNotifications)
                                }
                            }
                            Button(
                                onClick = {
                                    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onTestReminder()
                                },
                                modifier = Modifier.testTag("test_reminder_btn")
                            ) {
                                Icon(Icons.Rounded.VolumeUp, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.testNotification)
                            }
                        }
                    }
                }
            }

            if (reminders.isEmpty()) {
                item {
                    EmptyStateCard(icon = Icons.Rounded.AlarmAdd, message = strings.emptyList)
                }
            } else {
                items(reminders, key = { it.id }) { rem ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", rem.hour, rem.minute),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rem.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = rem.scheduledDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = rem.repeatInterval,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rem.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rem.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = rem.enabled,
                                onCheckedChange = { onToggleReminder(rem) }
                            )
                            IconButton(onClick = { onDeleteReminder(rem) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_reminder_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addReminder)
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            strings = strings,
            onDismiss = { showAddDialog = false },
            onSave = { title, msg, date, h, m, repeat, sound ->
                onAddReminder(title, msg, date, h, m, repeat, sound)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddReminderDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var scheduledDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var hourText by remember { mutableStateOf("08") }
    var minuteText by remember { mutableStateOf("00") }
    var repeat by remember { mutableStateOf("DAILY") }
    var sound by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addReminder) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scheduledDate,
                    onValueChange = { scheduledDate = it },
                    label = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                        label = { Text("Min (0-59)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NONE" to strings.repeatNone, "DAILY" to strings.repeatDaily, "WEEKLY" to strings.repeatWeekly).forEach { (k, label) ->
                        FilterChip(selected = repeat == k, onClick = { repeat = k }, label = { Text(label) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.soundSetting)
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        message,
                        scheduledDate,
                        (hourText.toIntOrNull() ?: 8).coerceIn(0, 23),
                        (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59),
                        repeat,
                        sound
                    )
                },
                enabled = title.isNotBlank() && DateUtils.isValidIsoDate(scheduledDate)
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
