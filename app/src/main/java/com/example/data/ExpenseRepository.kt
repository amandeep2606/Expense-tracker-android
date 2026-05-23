package com.example.data

import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val expenseDao: ExpenseDao) {
    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()
    val allCategories: Flow<List<ExpenseCategory>> = expenseDao.getAllCategories()

    suspend fun insertExpense(expense: Expense): Long {
        return expenseDao.insertExpense(expense)
    }

    suspend fun insertCategory(category: ExpenseCategory): Long {
        return expenseDao.insertCategory(category)
    }

    suspend fun deleteExpense(id: Int) {
        expenseDao.deleteExpense(id)
    }

    suspend fun deleteCategory(id: Int) {
        expenseDao.deleteCategory(id)
    }

    suspend fun getCategoryById(id: Int): ExpenseCategory? {
        return expenseDao.getCategoryById(id)
    }

    suspend fun getCategoryByName(name: String): ExpenseCategory? {
        return expenseDao.getCategoryByName(name)
    }

    fun getExpensesInRange(start: Long, end: Long): Flow<List<Expense>> {
        return expenseDao.getExpensesInRange(start, end)
    }
}
