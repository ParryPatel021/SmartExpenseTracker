package com.parthjpatel.smartexpensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.parthjpatel.smartexpensetracker.data.local.ExpenseDatabase
import com.parthjpatel.smartexpensetracker.data.local.ExpenseDatabase.Companion.MIGRATION_1_2
import com.parthjpatel.smartexpensetracker.data.repository.ExpenseRepository
import com.parthjpatel.smartexpensetracker.ui.expenses.BudgetEditorScreen
import com.parthjpatel.smartexpensetracker.ui.expenses.ExpenseBottomSheet
import com.parthjpatel.smartexpensetracker.ui.expenses.ExpenseDashboard
import com.parthjpatel.smartexpensetracker.ui.expenses.ExpenseViewModel
import com.parthjpatel.smartexpensetracker.ui.expenses.ExpenseViewModelFactory
import com.parthjpatel.smartexpensetracker.ui.expenses.TransactionDetailsScreen
import com.parthjpatel.smartexpensetracker.ui.expenses.TransactionsScreen
import com.parthjpatel.smartexpensetracker.ui.theme.SmartExpenseTrackerTheme

private enum class AppScreen {
    DASHBOARD,
    TRANSACTIONS,
    DETAILS,
    BUDGET
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = Room.databaseBuilder(
            applicationContext,
            ExpenseDatabase::class.java,
            "expense_tracker.db"
        ).addMigrations(MIGRATION_1_2)
            .build()
        val viewModelFactory = ExpenseViewModelFactory(
            ExpenseRepository(
                database.expenseDao(),
                database.monthlyBudgetDao()
            )
        )

        setContent {
            SmartExpenseTrackerTheme {
                val expenseViewModel: ExpenseViewModel = viewModel(factory = viewModelFactory)
                val uiState by expenseViewModel.uiState.collectAsStateWithLifecycle()
                val transactionsState by expenseViewModel.transactionsUiState
                    .collectAsStateWithLifecycle()
                val selectedExpense by expenseViewModel.selectedExpense
                    .collectAsStateWithLifecycle()

                var currentScreen by remember {
                    mutableStateOf(AppScreen.DASHBOARD)
                }
                var previousScreen by remember {
                    mutableStateOf(AppScreen.DASHBOARD)
                }
                var showEditSheet by remember {
                    mutableStateOf(false)
                }

                BackHandler(enabled = currentScreen != AppScreen.DASHBOARD) {
                    currentScreen = when (currentScreen) {
                        AppScreen.DETAILS -> previousScreen
                        else -> AppScreen.DASHBOARD
                    }
                }

                when (currentScreen) {
                    AppScreen.DASHBOARD -> {
                        ExpenseDashboard(
                            uiState = uiState,
                            onSave = expenseViewModel::saveExpense,
                            onDelete = expenseViewModel::deleteExpense,
                            onRestore = expenseViewModel::restoreExpense,
                            onEditBudget = {
                                currentScreen = AppScreen.BUDGET
                            },
                            onSeeAll = {
                                currentScreen = AppScreen.TRANSACTIONS
                            },
                            onOpenExpense = { id ->
                                previousScreen = AppScreen.DASHBOARD
                                expenseViewModel.selectExpense(id)
                                currentScreen = AppScreen.DETAILS
                            }
                        )
                    }

                    AppScreen.TRANSACTIONS -> {
                        TransactionsScreen(
                            state = transactionsState,
                            onSearch = expenseViewModel::updateSearch,
                            onCategorySelected = expenseViewModel::updateCategoryFilter,
                            onOpenExpense = { id ->
                                previousScreen = AppScreen.TRANSACTIONS
                                expenseViewModel.selectExpense(id)
                                currentScreen = AppScreen.DETAILS
                            },
                            onBack = {
                                currentScreen = AppScreen.DASHBOARD
                            }
                        )
                    }

                    AppScreen.DETAILS -> {
                        TransactionDetailsScreen(
                            expense = selectedExpense,
                            onEdit = { showEditSheet = true },
                            onDelete = {
                                selectedExpense?.let(expenseViewModel::deleteExpense)
                                expenseViewModel.selectExpense(null)
                                showEditSheet = false
                                currentScreen = previousScreen
                            },
                            onBack = {
                                expenseViewModel.selectExpense(null)
                                currentScreen = previousScreen
                            }
                        )

                        if (showEditSheet && selectedExpense != null) {
                            ExpenseBottomSheet(
                                expense = selectedExpense,
                                onDismiss = { showEditSheet = false },
                                onSave = { form, completion ->
                                    expenseViewModel.saveExpense(form) { error ->
                                        completion(error)
                                        if (error == null) {
                                            showEditSheet = false
                                        }
                                    }
                                }
                            )
                        }
                    }

                    AppScreen.BUDGET -> {
                        BudgetEditorScreen(
                            budget = uiState.budget,
                            onSave = { amount, completion ->
                                expenseViewModel.saveMonthlyBudget(amount) { error ->
                                    completion(error)
                                    if (error == null) {
                                        currentScreen = AppScreen.DASHBOARD
                                    }
                                }
                            },
                            onBack = {
                                currentScreen = AppScreen.DASHBOARD
                            }
                        )
                    }
                }
            }
        }
    }
}