package com.parthjpatel.smartexpensetracker.data.repository

import com.parthjpatel.smartexpensetracker.data.local.ExpenseDao
import com.parthjpatel.smartexpensetracker.data.local.ExpenseEntity
import com.parthjpatel.smartexpensetracker.data.local.MonthlyBudgetDao
import com.parthjpatel.smartexpensetracker.data.local.MonthlyBudgetEntity
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val monthlyBudgetDao: MonthlyBudgetDao
) {
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.observeAll()

    suspend fun addExpense(expense: ExpenseEntity) = expenseDao.insert(expense)

    suspend fun updateExpense(expense: ExpenseEntity) = expenseDao.update(expense)

    suspend fun deleteExpense(expense: ExpenseEntity) = expenseDao.delete(expense)

    suspend fun restoreExpense(expense: ExpenseEntity) = expenseDao.insert(expense)

    fun observeExpense(id: Long): Flow<ExpenseEntity?> = expenseDao.observeById(id)

    fun observeBudget(monthKey: String): Flow<MonthlyBudgetEntity?> = monthlyBudgetDao.observe(monthKey)

    suspend fun saveBudget(monthKey: String, amountPaise: Long) =
        monthlyBudgetDao.upsert(MonthlyBudgetEntity(monthKey, amountPaise))
}
