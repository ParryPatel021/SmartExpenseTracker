package com.parthjpatel.smartexpensetracker

import com.parthjpatel.smartexpensetracker.data.local.ExpenseEntity
import com.parthjpatel.smartexpensetracker.ui.expenses.ExpenseViewModel
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseViewModelTest {
    @Test
    fun `amount text converts exactly to paise`() {
        assertEquals(125_050L, ExpenseViewModel.amountTextToPaise("1,250.50"))
        assertEquals(100L, ExpenseViewModel.amountTextToPaise("1"))
        assertNull(ExpenseViewModel.amountTextToPaise("12.345"))
        assertNull(ExpenseViewModel.amountTextToPaise("0"))
    }

    @Test
    fun `dashboard summary includes only the chosen month while retaining recent expenses`() {
        val targetMonth = YearMonth.of(2026, 12)
        val zone = ZoneId.systemDefault()
        val thisMonth = targetMonth.atDay(10).atStartOfDay(zone).toInstant().toEpochMilli()
        val priorMonth = targetMonth.minusMonths(1).atDay(10).atStartOfDay(zone).toInstant().toEpochMilli()
        val expenses = listOf(
            ExpenseEntity(1, "Lunch", 25_000, "Food", thisMonth),
            ExpenseEntity(2, "Taxi", 12_500, "Travel", thisMonth),
            ExpenseEntity(3, "Old bill", 99_900, "Bills", priorMonth)
        )

        val state = ExpenseViewModel.createUiState(expenses, targetMonth)

        assertEquals(37_500, state.currentMonthTotalPaise)
        assertEquals(2, state.currentMonthTransactionCount)
        assertEquals(25_000, state.categorySpending.first { it.category.displayName == "Food" }.amountPaise)
        assertEquals(3, state.recentExpenses.size)
    }
}
