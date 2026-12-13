package com.parthjpatel.smartexpensetracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ExpenseEntity::class, MonthlyBudgetEntity::class], version = 2, exportSchema = false)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun monthlyBudgetDao(): MonthlyBudgetDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS `monthly_budgets` (
                `monthKey` TEXT NOT NULL,
                `amountPaise` INTEGER NOT NULL,
                PRIMARY KEY(`monthKey`)
            )
            """.trimIndent()
                )
            }
        }

        
    }


}
