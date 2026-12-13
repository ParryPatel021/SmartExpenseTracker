package com.parthjpatel.smartexpensetracker.ui.expenses

enum class ExpenseCategory(val displayName: String) {
    FOOD("Food"),
    TRAVEL("Travel"),
    SHOPPING("Shopping"),
    BILLS("Bills"),
    HEALTH("Health"),
    OTHER("Other");

    companion object {
        fun fromDisplayName(value: String): ExpenseCategory =
            entries.firstOrNull { it.displayName == value } ?: OTHER
    }
}
