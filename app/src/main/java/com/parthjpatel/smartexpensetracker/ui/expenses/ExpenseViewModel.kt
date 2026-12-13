package com.parthjpatel.smartexpensetracker.ui.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.parthjpatel.smartexpensetracker.data.local.ExpenseEntity
import com.parthjpatel.smartexpensetracker.data.repository.ExpenseRepository
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExpenseViewModel(private val repository: ExpenseRepository) : ViewModel() {
    private val currentMonth = YearMonth.now()
    private val monthKey = currentMonth.toString()
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val selectedExpenseId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<ExpenseUiState> = combine(
        repository.expenses,
        repository.observeBudget(monthKey)
    ) { expenses, budget -> toUiState(expenses, budget?.amountPaise) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExpenseUiState())

    val transactionsUiState: StateFlow<TransactionsUiState> = combine(
        repository.expenses,
        searchQuery,
        categoryFilter
    ) { expenses, query, category ->
        TransactionsUiState(query, category, filterExpenses(expenses, query, category))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    val selectedExpense: StateFlow<ExpenseEntity?> = selectedExpenseId
        .flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(null) else repository.observeExpense(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveExpense(form: ExpenseFormData, onComplete: (String?) -> Unit) {
        val validationError = validate(form)
        if (validationError != null) {
            onComplete(validationError)
            return
        }

        viewModelScope.launch {
            val amountPaise = amountTextToPaise(form.amountText)!!
            val expense = ExpenseEntity(
                id = form.id,
                title = form.title.trim(),
                amountPaise = amountPaise,
                category = form.category.displayName,
                dateMillis = form.dateMillis,
                note = form.note.trim()
            )
            if (form.id == 0L) repository.addExpense(expense) else repository.updateExpense(expense)
            onComplete(null)
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repository.deleteExpense(expense) }
    }

    fun restoreExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repository.restoreExpense(expense) }
    }

    fun saveMonthlyBudget(amountText: String, onComplete: (String?) -> Unit) {
        val amountPaise = amountTextToPaise(amountText)
        if (amountPaise == null) {
            onComplete("Enter a valid monthly budget greater than ₹0.")
            return
        }
        viewModelScope.launch {
            repository.saveBudget(monthKey, amountPaise)
            onComplete(null)
        }
    }

    fun updateSearch(query: String) { searchQuery.value = query }

    fun updateCategoryFilter(category: ExpenseCategory?) { categoryFilter.value = category }

    fun selectExpense(id: Long?) { selectedExpenseId.value = id }

    private fun validate(form: ExpenseFormData): String? = when {
        form.title.isBlank() -> "Enter an expense title."
        amountTextToPaise(form.amountText) == null -> "Enter a valid amount greater than ₹0."
        else -> null
    }

    private fun toUiState(expenses: List<ExpenseEntity>, budgetPaise: Long?): ExpenseUiState =
        createUiState(expenses, currentMonth, budgetPaise)

    companion object {
        fun createUiState(
            expenses: List<ExpenseEntity>,
            currentMonth: YearMonth = YearMonth.now(),
            budgetPaise: Long? = null
        ): ExpenseUiState {
        val monthExpenses = expenses.filter {
            YearMonth.from(Instant.ofEpochMilli(it.dateMillis).atZone(ZoneId.systemDefault())) == currentMonth
        }
        val categories = ExpenseCategory.entries.map { category ->
            val total = monthExpenses
                .filter { it.category == category.displayName }
                .sumOf { it.amountPaise }
            CategorySpending(category, total)
        }
        val spent = monthExpenses.sumOf { it.amountPaise }
        return ExpenseUiState(
            currentMonthTotalPaise = spent,
            currentMonthTransactionCount = monthExpenses.size,
            categorySpending = categories,
            recentExpenses = expenses.take(5),
            allExpenses = expenses,
            budget = createBudgetSummary(currentMonth.toString(), budgetPaise, spent)
        )
        }

        fun createBudgetSummary(monthKey: String, budgetPaise: Long?, spentPaise: Long): BudgetSummary {
            if (budgetPaise == null) return BudgetSummary(monthKey = monthKey, spentPaise = spentPaise)
            val remaining = (budgetPaise - spentPaise).coerceAtLeast(0)
            val overspent = (spentPaise - budgetPaise).coerceAtLeast(0)
            return BudgetSummary(
                monthKey = monthKey,
                budgetPaise = budgetPaise,
                spentPaise = spentPaise,
                remainingPaise = remaining,
                overspentPaise = overspent,
                utilization = if (budgetPaise == 0L) 1f else spentPaise.toFloat() / budgetPaise.toFloat()
            )
        }

        fun filterExpenses(
            expenses: List<ExpenseEntity>,
            query: String,
            category: ExpenseCategory?
        ): List<ExpenseEntity> = expenses.filter { expense ->
            expense.title.contains(query.trim(), ignoreCase = true) &&
                (category == null || expense.category == category.displayName)
        }

        fun amountTextToPaise(amountText: String): Long? {
            return try {
                val normalized = amountText.trim().replace(",", "")
                if (normalized.isBlank()) return null
                BigDecimal(normalized)
                    .setScale(2, RoundingMode.UNNECESSARY)
                    .movePointRight(2)
                    .longValueExact()
                    .takeIf { it > 0 }
            } catch (_: NumberFormatException) {
                null
            } catch (_: ArithmeticException) {
                null
            }
        }
    }
}

class ExpenseViewModelFactory(
    private val repository: ExpenseRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ExpenseViewModel::class.java))
        return ExpenseViewModel(repository) as T
    }
}
