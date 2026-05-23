package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.ExpenseRepository
import com.example.sms.SmsInboxScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class Currency(val code: String, val symbol: String) {
    INR("INR", "₹"),
    USD("USD", "$"),
    EUR("EUR", "€"),
    GBP("GBP", "£"),
    JPY("JPY", "¥")
}

class ExpenseViewModel(private val repository: ExpenseRepository) : ViewModel() {

    private val _selectedCurrency = MutableStateFlow(Currency.INR)
    val selectedCurrency: StateFlow<Currency> = _selectedCurrency.asStateFlow()

    fun loadCurrency(context: Context) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val savedCode = prefs.getString("selected_currency", Currency.INR.name) ?: Currency.INR.name
        _selectedCurrency.value = try { Currency.valueOf(savedCode) } catch (e: Exception) { Currency.INR }
    }

    fun setCurrency(context: Context, currency: Currency) {
        _selectedCurrency.value = currency
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("selected_currency", currency.name).apply()
    }

    val allExpenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allCategories: StateFlow<List<ExpenseCategory>> = repository.allCategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addExpense(
        amount: Double,
        description: String,
        date: Long,
        categoryId: Int,
        source: String,
        sender: String? = null
    ) {
        viewModelScope.launch {
            val expense = Expense(
                amount = amount,
                date = date,
                description = description,
                categoryId = categoryId,
                source = source,
                sender = sender
            )
            repository.insertExpense(expense)
        }
    }

    fun deleteExpense(id: Int) {
        viewModelScope.launch {
            repository.deleteExpense(id)
        }
    }

    fun addCategory(name: String, colorHex: String, iconName: String) {
        viewModelScope.launch {
            val category = ExpenseCategory(
                name = name,
                colorHex = colorHex,
                iconName = iconName
            )
            repository.insertCategory(category)
        }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    // Scan inbox for SMS transactions and insert non-duplicate items
    fun syncInboxSms(context: Context, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val inboxExpenses = SmsInboxScanner.scanInbox(context)
            if (inboxExpenses.isEmpty()) {
                onComplete(0)
                return@launch
            }

            val existingList = allExpenses.value
            var insertedCount = 0

            for (inboxExp in inboxExpenses) {
                // Deduplicate check: look if another expense has the identical amount, date rounded, and description
                val exists = existingList.any { existing ->
                    existing.amount == inboxExp.amount &&
                            Math.abs(existing.date - inboxExp.date) < 1000 * 60 * 60 && // within same hour
                            existing.description.equals(inboxExp.description, ignoreCase = true)
                }

                if (!exists) {
                    repository.insertExpense(inboxExp)
                    insertedCount++
                }
            }
            onComplete(insertedCount)
        }
    }

    // Helper to calculate the 13-month statistics
    fun get13MonthsTrend(expenses: List<Expense>): List<Pair<String, Double>> {
        val result = mutableListOf<Pair<String, Double>>()
        val sdf = SimpleDateFormat("MMM yy", Locale.getDefault())

        val buckets = mutableListOf<Calendar>()
        for (i in 0 until 13) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -i)
            buckets.add(cal)
        }

        // Display Chronologically oldest first to newest last
        buckets.reverse()

        for (bucket in buckets) {
            val label = sdf.format(bucket.time)
            val year = bucket.get(Calendar.YEAR)
            val month = bucket.get(Calendar.MONTH)

            val sum = expenses.filter { exp ->
                val expCal = Calendar.getInstance().apply { timeInMillis = exp.date }
                expCal.get(Calendar.YEAR) == year && expCal.get(Calendar.MONTH) == month
            }.sumOf { it.amount }

            result.add(Pair(label, sum))
        }

        return result
    }

    // Helper to extract category shares for a given month offset
    // offset 0 = current month, offset 1 = 1 month ago etc
    fun getCategorySharesForMonth(
        expenses: List<Expense>,
        categories: List<ExpenseCategory>,
        monthOffset: Int
    ): List<Pair<ExpenseCategory, Double>> {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, -monthOffset)
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)

        val monthExpenses = expenses.filter { exp ->
            val expCal = Calendar.getInstance().apply { timeInMillis = exp.date }
            expCal.get(Calendar.YEAR) == year && expCal.get(Calendar.MONTH) == month
        }

        val categoryMap = categories.associateBy { it.id }

        return monthExpenses.groupBy { it.categoryId }
            .map { (catId, list) ->
                val category = categoryMap[catId] ?: ExpenseCategory(id = catId, name = "Others", colorHex = "#A1887F", iconName = "category")
                Pair(category, list.sumOf { it.amount })
            }.sortedByDescending { it.second }
    }
}

class ExpenseViewModelFactory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExpenseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
