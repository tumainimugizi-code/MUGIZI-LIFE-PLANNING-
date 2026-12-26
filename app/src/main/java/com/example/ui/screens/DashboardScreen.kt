package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.i18n.AppStrings
import java.util.Locale

@Composable
fun DashboardScreen(
    strings: AppStrings,
    memberName: String,
    isLoading: Boolean,
    goals: List<GoalModel>,
    tasks: List<TaskModel>,
    reminders: List<ReminderModel>,
    transactions: List<TransactionModel>,
    healthLogs: List<HealthLogModel>,
    onToggleTask: (TaskModel) -> Unit,
    onNavigatePlanTab: (Int) -> Unit,
    onNavigateFinance: () -> Unit,
    onNavigateLifeTab: (Int) -> Unit,
    onNavigateAi: () -> Unit
) {
    val today = DateUtils.todayIso()
    val todayTasks = tasks.filter { it.scheduledDate == today || it.recurrence == "DAILY" }
    val completedTasks = tasks.count { it.completed }
    val taskPct = if (tasks.isEmpty()) 0 else (completedTasks * 100) / tasks.size
    val avgGoalProgress = if (goals.isEmpty()) 0 else goals.map {
        if (it.completed) 100 else it.progressPercent.coerceIn(0, 99)
    }.average().toInt()
    val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amountTsh }
    val expenses = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountTsh }
    val savings = transactions.filter { it.type == "SAVING" }.sumOf { it.amountTsh }
    val balance = income - expenses
    val todayHealth = healthLogs.firstOrNull { it.date == today }
    val waterGlasses = todayHealth?.waterGlasses ?: 0
    val activeReminders = reminders.filter { it.enabled }.take(3)

    val heroPreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_dashboard_hero)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Sunrise Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_dashboard_hero,
                        contentDescription = strings.heroSubtitle,
                        placeholder = heroPreviewPainter,
                        error = heroPreviewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x99082E23), Color(0xCC06241B))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = DateUtils.formattedHeaderDate(if (strings.isSwahili) "sw" else "en"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                onClick = onNavigateAi,
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFF5B959),
                                modifier = Modifier.testTag("hero_ai_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = strings.navAi,
                                        tint = Color(0xFF2E1B00),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.navAi,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E1B00)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.greeting}, $memberName",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.heroSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            ProgressRing(
                                progress = avgGoalProgress / 100f,
                                color = Color(0xFFF5B959),
                                trackColor = Color.White.copy(alpha = 0.25f),
                                size = 56.dp,
                                strokeWidth = 5.dp,
                                label = null
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 20.dp)
                            .size(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$avgGoalProgress%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        // Personal Statistics 2x2 Grid (Strictly computed from real authenticated records)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.lifeStats)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTileCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = strings.netBalance,
                        value = DateUtils.formatTsh(balance),
                        subtitle = "${strings.saving}: ${DateUtils.formatTsh(savings)}",
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateFinance,
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        icon = Icons.Rounded.TaskAlt,
                        label = strings.tasksDone,
                        value = "$completedTasks / ${tasks.size}",
                        subtitle = "$taskPct% ${strings.done}",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigatePlanTab(0) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatTileCard(
                        icon = Icons.Rounded.Flag,
                        label = strings.overallProgress,
                        value = "$avgGoalProgress%",
                        subtitle = "${goals.size} ${strings.tabGoals.lowercase()}",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigatePlanTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        icon = Icons.Rounded.WaterDrop,
                        label = strings.waterToday,
                        value = "$waterGlasses / 8",
                        subtitle = strings.tabHealth,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigateLifeTab(0) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Module Shortcuts
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.quickModules)
                val shortcuts = listOf(
                    QuickShortcut(strings.tabGoals, Icons.Rounded.Flag, MaterialTheme.colorScheme.primary) { onNavigatePlanTab(1) },
                    QuickShortcut(strings.tabReminders, Icons.Rounded.NotificationsActive, MaterialTheme.colorScheme.secondary) { onNavigatePlanTab(2) },
                    QuickShortcut(strings.tabHealth, Icons.Rounded.Favorite, MaterialTheme.colorScheme.tertiary) { onNavigateLifeTab(0) },
                    QuickShortcut(strings.tabBusiness, Icons.Rounded.MenuBook, MaterialTheme.colorScheme.primary) { onNavigateLifeTab(1) },
                    QuickShortcut(strings.tabProjects, Icons.Rounded.HomeWork, MaterialTheme.colorScheme.secondary) { onNavigateLifeTab(2) },
                    QuickShortcut(strings.tabFamily, Icons.Rounded.Groups, MaterialTheme.colorScheme.tertiary) { onNavigateLifeTab(3) },
                    QuickShortcut(strings.tabReports, Icons.Rounded.BarChart, MaterialTheme.colorScheme.primary) { onNavigateLifeTab(4) }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shortcuts) { sc ->
                        Surface(
                            onClick = sc.onClick,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(86.dp)
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(sc.color.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = sc.icon,
                                        contentDescription = sc.label,
                                        tint = sc.color,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = sc.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Today's Priorities
        item {
            SectionHeader(
                title = strings.todayPriorities,
                actionLabel = strings.seeAll,
                onActionClick = { onNavigatePlanTab(0) }
            )
        }
        if (todayTasks.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Rounded.CheckCircleOutline, message = strings.emptyList)
            }
        } else {
            items(todayTasks.take(4), key = { "dash_task_${it.id}" }) { task ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleTask(task) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = task.completed,
                            onCheckedChange = { onToggleTask(task) },
                            modifier = Modifier.testTag("dash_task_check_${task.id}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${task.scheduledTime} • ${task.priority} • ${if (task.completed) strings.done else strings.active}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (task.completed) MaterialTheme.colorScheme.primary else if (task.priority == "HIGH") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Active Goals Preview
        item {
            SectionHeader(
                title = strings.activeGoals,
                actionLabel = strings.seeAll,
                onActionClick = { onNavigatePlanTab(1) }
            )
        }
        if (goals.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Rounded.Flag, message = strings.emptyList)
            }
        } else {
            items(goals.take(3), key = { "dash_goal_${it.id}" }) { goal ->
                val displayPct = if (goal.completed) 100 else goal.progressPercent.coerceIn(0, 99)
                Surface(
                    onClick = { onNavigatePlanTab(1) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProgressRing(
                            progress = displayPct / 100f,
                            color = if (goal.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            size = 48.dp,
                            strokeWidth = 5.dp,
                            label = "$displayPct%"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${goal.category} • ${goal.targetDate} • ${if (goal.completed) strings.done else strings.active}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Reminders Preview
        item {
            SectionHeader(
                title = strings.upcomingReminders,
                actionLabel = strings.seeAll,
                onActionClick = { onNavigatePlanTab(2) }
            )
        }
        if (activeReminders.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Rounded.NotificationsNone, message = strings.emptyList)
            }
        } else {
            items(activeReminders, key = { "dash_rem_${it.id}" }) { rem ->
                Surface(
                    onClick = { onNavigatePlanTab(2) },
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
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = rem.title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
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
                                text = "${rem.scheduledDate} • ${rem.repeatInterval}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", rem.hour, rem.minute),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class QuickShortcut(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)
