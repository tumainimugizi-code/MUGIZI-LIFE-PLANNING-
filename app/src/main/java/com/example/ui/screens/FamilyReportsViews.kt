package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.AppStrings

@Composable
fun FamilyModuleView(
    strings: AppStrings,
    userDisplayName: String,
    userEmail: String?,
    families: List<FamilyGroupModel>,
    familyMembers: List<FamilyMemberModel>,
    onCreateFamilyGroup: (name: String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("family_view"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = strings.privateCloudBadge,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.familyTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = strings.familySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Current authenticated account card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userDisplayName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(userDisplayName, style = MaterialTheme.typography.titleSmall)
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = strings.privateCloudBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = strings.privateCloudBadge,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (families.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        message = strings.noFamilyYet
                    )
                }
            } else {
                items(families, key = { "fam_group_${it.id}" }) { group ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(group.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                            Text(
                                text = "${strings.inviteCodeLabel}: ${group.inviteCode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.familyMembersTitle}: ${group.memberUids.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (familyMembers.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.familyMembersTitle)
                }
                items(familyMembers, key = { "fam_member_${it.id}" }) { m ->
                    val badgeColor = when (m.role) {
                        "OWNER" -> MaterialTheme.colorScheme.primary
                        "SPOUSE" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.tertiary
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = m.displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${m.role} • ${strings.privateCloudBadge}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.familyJoinNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_family_fab")
        ) {
            Icon(Icons.Rounded.GroupAdd, contentDescription = strings.createFamilyGroup)
        }
    }

    if (showCreateDialog) {
        var groupName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.createFamilyGroup) },
            text = {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(strings.familyGroupNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("family_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFamilyGroup(groupName.trim())
                        showCreateDialog = false
                    },
                    enabled = groupName.isNotBlank(),
                    modifier = Modifier.testTag("family_save_btn")
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun ReportsModuleView(
    strings: AppStrings,
    goals: List<GoalModel>,
    tasks: List<TaskModel>,
    transactions: List<TransactionModel>,
    healthLogs: List<HealthLogModel>,
    businessEntries: List<BusinessEntryModel>,
    projects: List<ProjectModel>
) {
    var period by remember { mutableStateOf("DAILY") }

    val taskPct = if (tasks.isEmpty()) 0 else (tasks.count { it.completed } * 100 / tasks.size)
    val goalPct = if (goals.isEmpty()) 0 else goals.map {
        if (it.completed) 100 else it.progressPercent.coerceIn(0, 99)
    }.average().toInt()
    val projectPct = if (projects.isEmpty()) 0 else projects.map {
        it.progressPercent.coerceIn(0, 100)
    }.average().toInt()
    val avgWater = if (healthLogs.isEmpty()) 0f else healthLogs.map { it.waterGlasses }.average().toFloat()
    val waterPct = ((avgWater / 8f) * 100).toInt().coerceIn(0, 100)

    val daysWindow = when (period) {
        "DAILY" -> 1
        "WEEKLY" -> 7
        else -> 30
    }
    val cutoff = DateUtils.offsetIso(-daysWindow + 1)
    val filteredTx = transactions.filter { it.date >= cutoff }
    val income = filteredTx.filter { it.type == "INCOME" }.sumOf { it.amountTsh }
    val expense = filteredTx.filter { it.type == "EXPENSE" }.sumOf { it.amountTsh }
    val savings = filteredTx.filter { it.type == "SAVING" }.sumOf { it.amountTsh }
    val bizSales = businessEntries.filter { it.entryType == "SALE" && it.date >= cutoff }.sumOf { it.amountTsh }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reports_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionHeader(title = strings.reportsTitle) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAILY" to strings.reportDaily, "WEEKLY" to strings.reportWeekly, "MONTHLY" to strings.reportMonthly).forEach { (k, label) ->
                    FilterChip(
                        selected = period == k,
                        onClick = { period = k },
                        label = { Text(label) },
                        modifier = Modifier.testTag("report_period_${k.lowercase()}")
                    )
                }
            }
        }

        // Progress Rings Row
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LabeledRing(strings.tabTasks, taskPct, primaryColor)
                    LabeledRing(strings.tabGoals, goalPct, secondaryColor)
                    LabeledRing(strings.tabProjects, projectPct, tertiaryColor)
                    LabeledRing(strings.tabHealth, waterPct, primaryColor)
                }
            }
        }

        // Canvas Bar Chart comparing Income / Expenses / Savings / Business Sales
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.financeTitle, style = MaterialTheme.typography.titleSmall)
                    val maxVal = listOf(income, expense, savings, bizSales).maxOrNull()?.coerceAtLeast(1L) ?: 1L
                    val bars = listOf(
                        Triple(strings.income, income, primaryColor),
                        Triple(strings.expense, expense, errorColor),
                        Triple(strings.saving, savings, secondaryColor),
                        Triple(strings.bizSales, bizSales, tertiaryColor)
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val barCount = bars.size
                        val slotW = size.width / barCount
                        val barW = slotW * 0.5f
                        bars.forEachIndexed { idx, (_, amount, color) ->
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(16f, 16f)
                            )
                            val frac = (amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            val h = size.height * frac
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(16f, 16f)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        bars.forEach { (label, amount, color) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                                    Text(label, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(DateUtils.formatTsh(amount), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledRing(label: String, pct: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProgressRing(progress = pct / 100f, color = color, size = 56.dp, strokeWidth = 6.dp, label = "$pct%")
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun LifeHubScreen(
    strings: AppStrings,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    userDisplayName: String,
    userEmail: String?,
    goals: List<GoalModel>,
    tasks: List<TaskModel>,
    transactions: List<TransactionModel>,
    healthLogs: List<HealthLogModel>,
    businessEntries: List<BusinessEntryModel>,
    projects: List<ProjectModel>,
    families: List<FamilyGroupModel>,
    familyMembers: List<FamilyMemberModel>,
    onUpdateTodayHealth: (Int, Int, Int, Float?, String?) -> Unit,
    onAddBusinessEntry: (String, String, Int, Long, String) -> Unit,
    onDeleteBusinessEntry: (BusinessEntryModel) -> Unit,
    onSaveProject: (ProjectModel?, String, String, String, Long, Long, Int, String) -> Unit,
    onDeleteProject: (ProjectModel) -> Unit,
    onCreateFamilyGroup: (String) -> Unit
) {
    val tabs = listOf(strings.tabHealth, strings.tabBusiness, strings.tabProjects, strings.tabFamily, strings.tabReports)

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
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
                    modifier = Modifier.testTag("life_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> HealthModuleView(strings, healthLogs, onUpdateTodayHealth)
            1 -> BusinessModuleView(strings, businessEntries, onAddBusinessEntry, onDeleteBusinessEntry)
            2 -> ProjectsModuleView(strings, projects, onSaveProject, onDeleteProject)
            3 -> FamilyModuleView(strings, userDisplayName, userEmail, families, familyMembers, onCreateFamilyGroup)
            4 -> ReportsModuleView(strings, goals, tasks, transactions, healthLogs, businessEntries, projects)
        }
    }
}
