package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.i18n.AppStrings

@Composable
fun PlannerHubScreen(
    strings: AppStrings,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    tasks: List<TaskModel>,
    goals: List<GoalModel>,
    reminders: List<ReminderModel>,
    soundEnabled: Boolean,
    onAddTask: (title: String, priority: String, dayOfWeek: Int, date: String, time: String, recurrence: String, category: String) -> Unit,
    onToggleTask: (TaskModel) -> Unit,
    onDeleteTask: (TaskModel) -> Unit,
    onSaveGoal: (existing: GoalModel?, title: String, category: String, targetDate: String, progress: Int, notes: String) -> Unit,
    onToggleGoal: (GoalModel) -> Unit,
    onDeleteGoal: (GoalModel) -> Unit,
    onAddReminder: (title: String, message: String, date: String, hour: Int, minute: Int, repeat: String, sound: Boolean) -> Unit,
    onToggleReminder: (ReminderModel) -> Unit,
    onDeleteReminder: (ReminderModel) -> Unit,
    onToggleSoundPref: (Boolean) -> Unit,
    onTestReminder: () -> Unit
) {
    val tabs = listOf(strings.tabTasks, strings.tabGoals, strings.tabReminders)

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { onSelectTab(idx) },
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("plan_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> TasksPlannerView(
                strings = strings,
                tasks = tasks,
                onAddTask = onAddTask,
                onToggleTask = onToggleTask,
                onDeleteTask = onDeleteTask
            )
            1 -> GoalsView(
                strings = strings,
                goals = goals,
                onSaveGoal = onSaveGoal,
                onToggleGoal = onToggleGoal,
                onDeleteGoal = onDeleteGoal
            )
            2 -> RemindersView(
                strings = strings,
                reminders = reminders,
                soundEnabled = soundEnabled,
                onAddReminder = onAddReminder,
                onToggleReminder = onToggleReminder,
                onDeleteReminder = onDeleteReminder,
                onToggleSoundPref = onToggleSoundPref,
                onTestReminder = onTestReminder
            )
        }
    }
}

@Composable
private fun TasksPlannerView(
    strings: AppStrings,
    tasks: List<TaskModel>,
    onAddTask: (title: String, priority: String, dayOfWeek: Int, date: String, time: String, recurrence: String, category: String) -> Unit,
    onToggleTask: (TaskModel) -> Unit,
    onDeleteTask: (TaskModel) -> Unit
) {
    var weeklyMode by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableIntStateOf(DateUtils.todayDayOfWeek()) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = if (weeklyMode) {
        tasks.filter { it.dayOfWeek == selectedDay || it.recurrence == "DAILY" }
    } else {
        tasks
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tasks_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !weeklyMode,
                        onClick = { weeklyMode = false },
                        label = { Text(strings.dailySchedule) },
                        leadingIcon = { Icon(Icons.Rounded.Today, null, Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = weeklyMode,
                        onClick = { weeklyMode = true },
                        label = { Text(strings.weeklySchedule) },
                        leadingIcon = { Icon(Icons.Rounded.DateRange, null, Modifier.size(18.dp)) }
                    )
                }
            }

            if (weeklyMode) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..7).toList()) { dow ->
                            FilterChip(
                                selected = selectedDay == dow,
                                onClick = { selectedDay = dow },
                                label = { Text(strings.dayShort(dow)) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(icon = Icons.Rounded.EventAvailable, message = strings.emptyList)
                }
            } else {
                items(filtered, key = { it.id }) { task ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { onToggleTask(task) },
                                modifier = Modifier.testTag("task_toggle_${task.id}")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (task.completed) MaterialTheme.colorScheme.primaryContainer
                                        else when (task.priority) {
                                            "HIGH" -> MaterialTheme.colorScheme.errorContainer
                                            "MEDIUM" -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = if (task.completed) strings.done else task.priority,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${task.scheduledDate} ${task.scheduledTime} • ${task.recurrence}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteTask(task) },
                                modifier = Modifier.testTag("task_delete_${task.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                .testTag("add_task_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addTask)
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            strings = strings,
            defaultDay = selectedDay,
            onDismiss = { showAddDialog = false },
            onSave = { title, priority, day, date, time, recurrence, cat ->
                onAddTask(title, priority, day, date, time, recurrence, cat)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddTaskDialog(
    strings: AppStrings,
    defaultDay: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("HIGH") }
    var date by remember { mutableStateOf(DateUtils.todayIso()) }
    var time by remember { mutableStateOf("09:00") }
    var recurrence by remember { mutableStateOf("NONE") }
    var day by remember { mutableIntStateOf(defaultDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addTask) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("HH:mm") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HIGH" to strings.priorityHigh, "MEDIUM" to strings.priorityMedium, "LOW" to strings.priorityLow).forEach { (key, label) ->
                        FilterChip(selected = priority == key, onClick = { priority = key }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NONE" to strings.repeatNone, "DAILY" to strings.repeatDaily, "WEEKLY" to strings.repeatWeekly).forEach { (key, label) ->
                        FilterChip(selected = recurrence == key, onClick = { recurrence = key }, label = { Text(label) })
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items((1..7).toList()) { dow ->
                        FilterChip(selected = day == dow, onClick = { day = dow }, label = { Text(strings.dayShort(dow)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, priority, day, date, time, recurrence, "PERSONAL") },
                enabled = title.isNotBlank() && DateUtils.isValidIsoDate(date) && DateUtils.isValidTime(time),
                modifier = Modifier.testTag("task_save_btn")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
