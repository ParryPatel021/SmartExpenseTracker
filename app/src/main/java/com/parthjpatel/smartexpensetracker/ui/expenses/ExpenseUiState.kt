package com.parthjpatel.smartexpensetracker.ui.expenses

import com.parthjpatel.smartexpensetracker.data.local.ExpenseEntity

data class CategorySpending(
    val category: ExpenseCategory,
    val amountPaise: Long
)

data class ExpenseUiState(
    val currentMonthTotalPaise: Long = 0,
    val currentMonthTransactionCount: Int = 0,
    val categorySpending: List<CategorySpending> = emptyList(),
    val recentExpenses: List<ExpenseEntity> = emptyList(),
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val budget: BudgetSummary = BudgetSummary()
)

data class BudgetSummary(
    val monthKey: String = "",
    val budgetPaise: Long? = null,
    val spentPaise: Long = 0,
    val remainingPaise: Long = 0,
    val overspentPaise: Long = 0,
    val utilization: Float = 0f
)

data class TransactionsUiState(
    val searchQuery: String = "",
    val category: ExpenseCategory? = null,
    val expenses: List<ExpenseEntity> = emptyList()
)

data class ExpenseFormData(
    val id: Long = 0,
    val title: String,
    val amountText: String,
    val category: ExpenseCategory,
    val note: String,
    val dateMillis: Long
)
