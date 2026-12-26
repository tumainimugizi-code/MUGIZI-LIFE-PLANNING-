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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.AppStrings
import java.util.Locale

@Composable
fun HealthModuleView(
    strings: AppStrings,
    healthLogs: List<HealthLogModel>,
    onUpdateTodayHealth: (waterDelta: Int, mealsDelta: Int, exerciseDelta: Int, sleepHours: Float?, mood: String?) -> Unit
) {
    val today = DateUtils.todayIso()
    val log = healthLogs.firstOrNull { it.date == today }
    val water = log?.waterGlasses ?: 0
    val meals = log?.mealsCount ?: 0
    val exercise = log?.exerciseMinutes ?: 0
    val sleep = (log?.sleepHours ?: 7.0).toFloat()
    val mood = log?.mood ?: "GOOD"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("health_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = strings.healthTitle)
        }

        // Water & Exercise Stepper Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    WellnessStepperRow(
                        icon = Icons.Rounded.WaterDrop,
                        label = strings.waterLabel,
                        valueText = "$water / 8",
                        progress = water / 8f,
                        minusTag = "water_minus_btn",
                        plusTag = "water_plus_btn",
                        onMinus = { onUpdateTodayHealth(-1, 0, 0, null, null) },
                        onPlus = { onUpdateTodayHealth(1, 0, 0, null, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    WellnessStepperRow(
                        icon = Icons.Rounded.Restaurant,
                        label = strings.mealsLabel,
                        valueText = "$meals / 3",
                        progress = meals / 3f,
                        minusTag = "meals_minus_btn",
                        plusTag = "meals_plus_btn",
                        onMinus = { onUpdateTodayHealth(0, -1, 0, null, null) },
                        onPlus = { onUpdateTodayHealth(0, 1, 0, null, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    WellnessStepperRow(
                        icon = Icons.Rounded.DirectionsRun,
                        label = strings.exerciseLabel,
                        valueText = "$exercise min",
                        progress = exercise / 45f,
                        minusTag = "exercise_minus_btn",
                        plusTag = "exercise_plus_btn",
                        onMinus = { onUpdateTodayHealth(0, 0, -10, null, null) },
                        onPlus = { onUpdateTodayHealth(0, 0, 10, null, null) }
                    )
                }
            }
        }

        // Sleep Slider & Mood Card
        item {
            var sliderSleep by remember(sleep) { mutableFloatStateOf(sleep) }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.sleepLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            String.format(Locale.US, "%.1f h", sliderSleep),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Slider(
                        value = sliderSleep,
                        onValueChange = { sliderSleep = it },
                        onValueChangeFinished = { onUpdateTodayHealth(0, 0, 0, sliderSleep, null) },
                        valueRange = 3f..12f,
                        steps = 17,
                        modifier = Modifier.testTag("sleep_slider")
                    )
                    Text(strings.moodLabel, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("GREAT", "GOOD", "TIRED", "STRESSED")) { m ->
                            FilterChip(
                                selected = mood == m,
                                onClick = { onUpdateTodayHealth(0, 0, 0, null, m) },
                                label = { Text(m) },
                                modifier = Modifier.testTag("mood_chip_${m.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        if (healthLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FavoriteBorder,
                    message = strings.noHealthLogsYet
                )
            }
        } else {
            items(healthLogs.take(14), key = { "hl_${it.id}" }) { h ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.date, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${h.waterGlasses} water • ${String.format(Locale.US, "%.1f", h.sleepHours)}h sleep • ${h.exerciseMinutes}m • ${h.mealsCount} meals",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(h.mood, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WellnessStepperRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    progress: Float,
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                Text(label, style = MaterialTheme.typography.titleSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onMinus, modifier = Modifier.testTag(minusTag)) {
                    Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "-")
                }
                Text(valueText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onPlus, modifier = Modifier.testTag(plusTag)) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = "+")
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun BusinessModuleView(
    strings: AppStrings,
    entries: List<BusinessEntryModel>,
    onAddEntry: (item: String, type: String, qty: Int, amountTsh: Long, note: String) -> Unit,
    onDeleteEntry: (BusinessEntryModel) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val sales = entries.filter { it.entryType == "SALE" }.sumOf { it.amountTsh }
    val expenses = entries.filter { it.entryType == "EXPENSE" }.sumOf { it.amountTsh }
    val profit = sales - expenses

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("business_view"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(title = strings.bizTitle)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniMetricCard(strings.bizSales, DateUtils.formatTsh(sales), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MiniMetricCard(strings.bizExpenses, DateUtils.formatTsh(expenses), MaterialTheme.colorScheme.error, Modifier.weight(1f))
                }
            }
            item {
                MiniMetricCard(strings.bizProfit, DateUtils.formatTsh(profit), MaterialTheme.colorScheme.secondary, Modifier.fillMaxWidth())
            }

            if (entries.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.MenuBook, strings.emptyList) }
            } else {
                items(entries, key = { "biz_${it.id}" }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.itemName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${entry.entryType} • Qty ${entry.quantity} • ${entry.date}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (entry.customerOrNote.isNotBlank()) {
                                    Text(entry.customerOrNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                text = DateUtils.formatTsh(entry.amountTsh),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (entry.entryType == "SALE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            IconButton(onClick = { onDeleteEntry(entry) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_business_fab")
        ) { Icon(Icons.Rounded.Add, contentDescription = strings.addBizEntry) }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("SALE") }
        var qty by remember { mutableStateOf("1") }
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(strings.addBizEntry) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SALE" to strings.saleType, "EXPENSE" to strings.expense, "INVENTORY" to strings.inventoryType).forEach { (k, l) ->
                            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.titleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("biz_item_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qty,
                            onValueChange = { qty = it.filter(Char::isDigit) },
                            label = { Text("Qty") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it.filter(Char::isDigit) },
                            label = { Text(strings.amountTshLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(2f).testTag("biz_amount_input")
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.notesLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddEntry(name.trim(), type, (qty.toIntOrNull() ?: 1).coerceAtLeast(1), amount.toLongOrNull() ?: 0L, note.trim())
                        showDialog = false
                    },
                    enabled = name.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L,
                    modifier = Modifier.testTag("biz_save_btn")
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun ProjectsModuleView(
    strings: AppStrings,
    projects: List<ProjectModel>,
    onSaveProject: (existing: ProjectModel?, name: String, type: String, location: String, budget: Long, spent: Long, progress: Int, milestone: String) -> Unit,
    onDeleteProject: (ProjectModel) -> Unit
) {
    var editing by remember { mutableStateOf<ProjectModel?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("projects_view"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader(title = strings.projectsTitle) }
            if (projects.isEmpty()) {
                item { EmptyStateCard(Icons.Rounded.HomeWork, strings.emptyList) }
            } else {
                items(projects, key = { "proj_${it.id}" }) { p ->
                    val pct = p.progressPercent.coerceIn(0, 100)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ProgressRing(
                                    progress = pct / 100f,
                                    color = if (p.projectType == "CONSTRUCTION") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    size = 54.dp,
                                    strokeWidth = 5.dp,
                                    label = "$pct%"
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${p.projectType} • ${p.location.ifBlank { "-" }} • ${if (pct == 100) strings.done else strings.active}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "${strings.spentVsBudget}: ${DateUtils.formatTsh(p.spentTsh)} / ${DateUtils.formatTsh(p.budgetTsh)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (p.nextMilestone.isNotBlank()) {
                                Text("→ ${p.nextMilestone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { editing = p; showDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteProject(p) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { editing = null; showDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_project_fab")
        ) { Icon(Icons.Rounded.Add, contentDescription = strings.addProject) }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name.orEmpty()) }
        var type by remember { mutableStateOf(editing?.projectType ?: "CONSTRUCTION") }
        var location by remember { mutableStateOf(editing?.location.orEmpty()) }
        var budget by remember { mutableStateOf(editing?.budgetTsh?.toString().orEmpty()) }
        var spent by remember { mutableStateOf(editing?.spentTsh?.toString().orEmpty()) }
        var progress by remember { mutableFloatStateOf((editing?.progressPercent ?: 0).toFloat()) }
        var milestone by remember { mutableStateOf(editing?.nextMilestone.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) strings.addProject else strings.edit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.titleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("project_name_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("CONSTRUCTION" to strings.constructionType, "LAND" to strings.landType, "OTHER" to strings.otherType)) { (k, l) ->
                            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(if (strings.isSwahili) "Eneo" else "Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = budget,
                            onValueChange = { budget = it.filter(Char::isDigit) },
                            label = { Text(if (strings.isSwahili) "Bajeti (TSh)" else "Budget (TSh)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = spent,
                            onValueChange = { spent = it.filter(Char::isDigit) },
                            label = { Text(if (strings.isSwahili) "Matumizi (TSh)" else "Spent (TSh)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("${strings.progressLabel}: ${progress.toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                    OutlinedTextField(
                        value = milestone,
                        onValueChange = { milestone = it },
                        label = { Text(if (strings.isSwahili) "Hatua Inayofuata" else "Next milestone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProject(
                            editing, name.trim(), type, location.trim(),
                            budget.toLongOrNull() ?: 0L,
                            spent.toLongOrNull() ?: 0L,
                            progress.toInt().coerceIn(0, 100), milestone.trim()
                        )
                        showDialog = false
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.testTag("project_save_btn")
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun MiniMetricCard(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
