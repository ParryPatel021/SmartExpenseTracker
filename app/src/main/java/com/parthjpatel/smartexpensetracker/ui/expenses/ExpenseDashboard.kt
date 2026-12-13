package com.parthjpatel.smartexpensetracker.ui.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.parthjpatel.smartexpensetracker.data.local.ExpenseEntity
import com.parthjpatel.smartexpensetracker.ui.theme.BillsColor
import com.parthjpatel.smartexpensetracker.ui.theme.FoodColor
import com.parthjpatel.smartexpensetracker.ui.theme.HealthColor
import com.parthjpatel.smartexpensetracker.ui.theme.OtherColor
import com.parthjpatel.smartexpensetracker.ui.theme.ShoppingColor
import com.parthjpatel.smartexpensetracker.ui.theme.TravelColor
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDashboard(
    uiState: ExpenseUiState,
    onSave: (ExpenseFormData, (String?) -> Unit) -> Unit,
    onDelete: (ExpenseEntity) -> Unit,
    onRestore: (ExpenseEntity) -> Unit,
    onEditBudget: () -> Unit,
    onSeeAll: () -> Unit,
    onOpenExpense: (Long) -> Unit
) {
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showNewExpenseDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ExpenseEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DashboardTopBar() },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewExpenseDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Filled.Add, contentDescription = "Add expense") }
        }
    ) { contentPadding ->
        if (uiState.recentExpenses.isEmpty()) {
            EmptyDashboard(Modifier.padding(contentPadding), uiState.budget, { showNewExpenseDialog = true }, onEditBudget)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(contentPadding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp, 8.dp, 20.dp, 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { MonthlyBudgetCard(uiState.budget, onEditBudget) }
                item { CategorySummary(uiState.categorySpending, uiState.currentMonthTotalPaise) }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("Recent transactions")
                        TextButton(onClick = onSeeAll) { Text("See all") }
                    }
                }
                items(uiState.recentExpenses, key = { it.id }) { expense ->
                    TransactionRow(expense, { onOpenExpense(expense.id) }, { editingExpense = expense }, { deleteCandidate = expense })
                }
            }
        }
    }

    if (showNewExpenseDialog) ExpenseBottomSheet(null, { showNewExpenseDialog = false }) { form, completion ->
        onSave(form) { error -> completion(error); if (error == null) showNewExpenseDialog = false }
    }
    editingExpense?.let { expense -> ExpenseBottomSheet(expense, { editingExpense = null }) { form, completion ->
        onSave(form) { error -> completion(error); if (error == null) editingExpense = null }
    } }
    deleteCandidate?.let { expense ->
        DeleteConfirmationDialog(expense, { deleteCandidate = null }) {
            onDelete(expense)
            deleteCandidate = null
            scope.launch {
                if (snackbarHostState.showSnackbar("Expense deleted", "Undo") == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    onRestore(expense)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardTopBar() {
    val month = YearMonth.now()
    TopAppBar(title = {
        Column {
            Text("Smart Expense", fontWeight = FontWeight.Bold)
            Text(
                "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    })
}

@Composable
private fun MonthlyBudgetCard(budget: BudgetSummary, onEditBudget: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Monthly budget", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onEditBudget) { Text(if (budget.budgetPaise == null) "Set budget" else "Edit budget") }
            }
            if (budget.budgetPaise == null) {
                Text("Set a budget to track your remaining amount.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(formatRupees(budget.spentPaise), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("spent of ${formatRupees(budget.budgetPaise)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(
                    progress = { budget.utilization.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                    color = if (budget.overspentPaise > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                if (budget.overspentPaise > 0) {
                    Text("Over budget by ${formatRupees(budget.overspentPaise)}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                } else {
                    Text("Remaining ${formatRupees(budget.remainingPaise)} · ${(budget.utilization * 100).toInt()}% used", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CategorySummary(categories: List<CategorySpending>, totalPaise: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Spending by category")
        if (categories.isEmpty()) {
            Text("No spending recorded this month.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else Card(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                categories.forEachIndexed { index, summary ->
                    CategoryProgress(summary, totalPaise)
                    if (index < categories.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CategoryProgress(summary: CategorySpending, totalPaise: Long) {
    val fraction = if (totalPaise > 0) summary.amountPaise.toFloat() / totalPaise.toFloat() else 0f
    val color = summary.category.color()
    Row(verticalAlignment = Alignment.CenterVertically) {
        CategoryBadge(summary.category, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(summary.category.displayName, fontWeight = FontWeight.Medium)
                    Text(formatPercentage(fraction), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(formatRupees(summary.amountPaise), fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = color,
                trackColor = color.copy(alpha = 0.16f)
            )
        }
    }
}

@Composable
private fun TransactionRow(expense: ExpenseEntity, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(ExpenseCategory.fromDisplayName(expense.category), 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(expense.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text("${expense.category} · ${formatDate(expense.dateMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (expense.note.isNotBlank()) Text(expense.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(formatRupees(expense.amountPaise), fontWeight = FontWeight.Bold)
                Box {
                    IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Filled.MoreVert, "Transaction actions") }
                    DropdownMenu(menuExpanded, { menuExpanded = false }) {
                        DropdownMenuItem({ Text("Edit") }, { menuExpanded = false; onEdit() }, leadingIcon = { Icon(Icons.Filled.Edit, null) })
                        DropdownMenuItem({ Text("Delete") }, { menuExpanded = false; onDelete() }, leadingIcon = { Icon(Icons.Filled.Delete, null) })
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDashboard(modifier: Modifier, budget: BudgetSummary, onAddExpense: () -> Unit, onEditBudget: () -> Unit) {
    Column(modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Text("₹", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(20.dp))
        Text("Start tracking your spending", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Add an expense to see your monthly spending insights here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAddExpense) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Add expense") }
        TextButton(onClick = onEditBudget) { Text(if (budget.budgetPaise == null) "Set monthly budget" else "Edit monthly budget") }
    }
}

@Composable private fun SectionTitle(title: String) = Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

@Composable
private fun CategoryBadge(category: ExpenseCategory, size: Dp) {
    val color = category.color()
    Box(Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
        Text(category.symbol(), style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseBottomSheet(expense: ExpenseEntity?, onDismiss: () -> Unit, onSave: (ExpenseFormData, (String?) -> Unit) -> Unit) {
    var title by remember(expense?.id) { mutableStateOf(expense?.title.orEmpty()) }
    var amount by remember(expense?.id) { mutableStateOf(expense?.amountPaise?.let(::paiseToInput).orEmpty()) }
    var note by remember(expense?.id) { mutableStateOf(expense?.note.orEmpty()) }
    var category by remember(expense?.id) { mutableStateOf(ExpenseCategory.fromDisplayName(expense?.category.orEmpty())) }
    var dateMillis by remember(expense?.id) { mutableStateOf(expense?.dateMillis ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val save = {
        onSave(ExpenseFormData(expense?.id ?: 0, title, amount, category, note, dateMillis)) { error = it }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (expense == null) "Add expense" else "Edit expense", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(title, { title = it; error = null }, label = { Text("Expense title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    amount, { amount = it; error = null }, label = { Text("Amount (₹)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }), modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                CategorySelector(selected = category, onSelected = { category = it })
                OutlinedTextField(
                    formatDate(dateMillis), {}, readOnly = true, label = { Text("Date") },
                    trailingIcon = { IconButton({ showDatePicker = true }) { Text("📅") } }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(4.dp))
            Button(onClick = save, modifier = Modifier.fillMaxWidth()) { Text(if (expense == null) "Save expense" else "Save changes") }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            Spacer(Modifier.height(20.dp))
        }
    }
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog({ showDatePicker = false }, confirmButton = {
            TextButton(onClick = { pickerState.selectedDateMillis?.let { dateMillis = it }; showDatePicker = false }) { Text("OK") }
        }, dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }) { DatePicker(pickerState) }
    }
}

@Composable
private fun DeleteConfirmationDialog(expense: ExpenseEntity, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete expense?") },
        text = { Text("Delete ${expense.title}? You can undo this immediately afterwards.") },
        confirmButton = { TextButton(onClick = onConfirm, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CategorySelector(selected: ExpenseCategory, onSelected: (ExpenseCategory) -> Unit) {
    val categories = ExpenseCategory.entries.toList()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    val isSelected = option == selected
                    val color = option.color()
                    Card(
                        modifier = Modifier.weight(1f),
                        onClick = { onSelected(option) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) color.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, color) else null
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(option.symbol())
                            Text(option.displayName, style = MaterialTheme.typography.labelSmall, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

private fun ExpenseCategory.color(): Color = when (this) {
    ExpenseCategory.FOOD -> FoodColor; ExpenseCategory.TRAVEL -> TravelColor; ExpenseCategory.SHOPPING -> ShoppingColor
    ExpenseCategory.BILLS -> BillsColor; ExpenseCategory.HEALTH -> HealthColor; ExpenseCategory.OTHER -> OtherColor
}
private fun ExpenseCategory.symbol(): String = when (this) {
    ExpenseCategory.FOOD -> "🍽"; ExpenseCategory.TRAVEL -> "✈"; ExpenseCategory.SHOPPING -> "🛍"
    ExpenseCategory.BILLS -> "▣"; ExpenseCategory.HEALTH -> "✚"; ExpenseCategory.OTHER -> "•"
}
private fun transactionCountLabel(count: Int) = "$count ${if (count == 1) "transaction" else "transactions"}"
private fun formatPercentage(fraction: Float): String = "${(fraction * 100).toInt()}% of monthly spending"
private fun formatRupees(amountPaise: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(BigDecimal.valueOf(amountPaise, 2))
private fun paiseToInput(amountPaise: Long) = "${amountPaise / 100}.${(amountPaise % 100).toString().padStart(2, '0')}"
private fun formatDate(dateMillis: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(dateMillis))
