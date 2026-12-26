package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BudgetModel
import com.example.data.DateUtils
import com.example.data.TransactionModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.AppStrings

@Composable
fun FinanceScreen(
    strings: AppStrings,
    transactions: List<TransactionModel>,
    budgets: List<BudgetModel>,
    onAddTransaction: (type: String, category: String, title: String, amountTsh: Long, notes: String) -> Unit,
    onDeleteTransaction: (TransactionModel) -> Unit,
    onAddBudget: (category: String, limitTsh: Long) -> Unit,
    onDeleteBudget: (BudgetModel) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddBudgetDialog by remember { mutableStateOf(false) }

    val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amountTsh }
    val expense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountTsh }
    val saving = transactions.filter { it.type == "SAVING" }.sumOf { it.amountTsh }
    val debt = transactions.filter { it.type == "DEBT" }.sumOf { it.amountTsh }
    val net = income - expense

    val filtered = if (selectedFilter == "ALL") transactions else transactions.filter { it.type == selectedFilter }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("finance_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF0D5C46), Color(0xFF147A5E))))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(strings.netBalance, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                            Text(DateUtils.formatTsh(net), style = MaterialTheme.typography.displaySmall, color = Color.White)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FinanceMiniStat(strings.income, DateUtils.formatTsh(income), Color(0xFFBDF7DF), Modifier.weight(1f))
                            FinanceMiniStat(strings.expense, DateUtils.formatTsh(expense), Color(0xFFFFD1CC), Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FinanceMiniStat(strings.saving, DateUtils.formatTsh(saving), Color(0xFFF5B959), Modifier.weight(1f))
                            FinanceMiniStat(strings.debt, DateUtils.formatTsh(debt), Color(0xFFFFE6C2), Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                SectionHeader(title = strings.budgets, actionLabel = "+ ${strings.add}", onActionClick = { showAddBudgetDialog = true })
            }
            if (budgets.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.PieChartOutline, message = strings.emptyList) }
            } else {
                items(budgets, key = { "bud_${it.id}" }) { budget ->
                    val spent = transactions
                        .filter { it.type == "EXPENSE" && it.category.equals(budget.category, ignoreCase = true) }
                        .sumOf { it.amountTsh }
                    val ratio = if (budget.monthlyLimitTsh > 0) (spent.toFloat() / budget.monthlyLimitTsh).coerceIn(0f, 1f) else 0f
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(budget.category, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    text = "${DateUtils.formatTsh(spent)} / ${DateUtils.formatTsh(budget.monthlyLimitTsh)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (spent > budget.monthlyLimitTsh) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(onClick = { onDeleteBudget(budget) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                                }
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = if (spent > budget.monthlyLimitTsh) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.recentTransactions)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val filters = listOf(
                            "ALL" to strings.seeAll,
                            "INCOME" to strings.income,
                            "EXPENSE" to strings.expense,
                            "SAVING" to strings.saving,
                            "DEBT" to strings.debt
                        )
                        items(filters) { (key, label) ->
                            FilterChip(selected = selectedFilter == key, onClick = { selectedFilter = key }, label = { Text(label) })
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.ReceiptLong, message = strings.emptyList) }
            } else {
                items(filtered, key = { "tx_${it.id}" }) { tx ->
                    val (icon, tint) = when (tx.type) {
                        "INCOME" -> Icons.Rounded.ArrowDownward to MaterialTheme.colorScheme.primary
                        "SAVING" -> Icons.Rounded.Savings to MaterialTheme.colorScheme.secondary
                        "DEBT" -> Icons.Rounded.CreditCard to MaterialTheme.colorScheme.error
                        else -> Icons.Rounded.ArrowUpward to MaterialTheme.colorScheme.error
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
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = tx.type, tint = tint, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tx.category} • ${tx.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(DateUtils.formatTsh(tx.amountTsh), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tint)
                            IconButton(onClick = { onDeleteTransaction(tx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddTxDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("add_transaction_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addTransaction)
        }
    }

    if (showAddTxDialog) {
        var type by remember { mutableStateOf("EXPENSE") }
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Chakula") }
        var amountText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTxDialog = false },
            title = { Text(strings.addTransaction) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("INCOME" to strings.income, "EXPENSE" to strings.expense, "SAVING" to strings.saving, "DEBT" to strings.debt)) { (k, l) ->
                            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text(strings.titleLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(category, { category = it }, label = { Text(strings.categoryLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(amountText, { amountText = it.filter(Char::isDigit) }, label = { Text(strings.amountTshLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text(strings.notesLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTransaction(type, category, title, amountText.toLongOrNull() ?: 0L, notes)
                        showAddTxDialog = false
                    },
                    enabled = title.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddTxDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showAddBudgetDialog) {
        var category by remember { mutableStateOf("") }
        var limitText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text(strings.addBudget) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(category, { category = it }, label = { Text(strings.categoryLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(limitText, { limitText = it.filter(Char::isDigit) }, label = { Text(strings.amountTshLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddBudget(category, limitText.toLongOrNull() ?: 0L)
                        showAddBudgetDialog = false
                    },
                    enabled = category.isNotBlank() && (limitText.toLongOrNull() ?: 0L) > 0L
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddBudgetDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun FinanceMiniStat(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.12f)) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
