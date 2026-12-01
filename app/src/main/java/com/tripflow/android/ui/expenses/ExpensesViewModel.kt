package com.tripflow.android.ui.expenses

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tripflow.android.data.local.TripFlowDatabase
import com.tripflow.android.data.local.entity.ExpenseEntity
import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.data.model.Expense
import com.tripflow.android.data.session.UserSessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class ExpensesViewModel(application: Application) : AndroidViewModel(application) {
    private val database = TripFlowDatabase.getDatabase(application)
    private val expenseDao = database.expenseDao()
    private val tripDao = database.tripDao()
    private val sessionManager = UserSessionManager.getInstance(application)

    @OptIn(ExperimentalCoroutinesApi::class)
    val expenses: StateFlow<List<Expense>> = sessionManager.activeUserId
        .flatMapLatest { uid ->
            if (uid <= 0L) {
                flowOf(emptyList())
            } else {
                expenseDao.getExpensesByUser(uid).map { storedExpenses ->
                    storedExpenses.map { it.toModel() }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val trips: StateFlow<List<TripEntity>> = sessionManager.activeUserId
        .flatMapLatest { uid ->
            if (uid <= 0L) {
                flowOf(emptyList())
            } else {
                tripDao.getTripsByUser(uid)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addExpense(expense: Expense) {
        val tripId = expense.tripId.toLongOrNull() ?: return
        val activeUid = sessionManager.activeUserId.value
        if (activeUid <= 0L) return

        viewModelScope.launch {
            val trip = tripDao.getTripById(tripId)
            if (trip != null && trip.userId == activeUid) {
                expenseDao.insertExpense(
                    ExpenseEntity(
                        tripId = tripId,
                        title = expense.title,
                        amount = expense.amount,
                        category = expense.category,
                        date = expense.createdAt.ifBlank { LocalDate.now().toString() }
                    )
                )
            }
        }
    }

    private fun ExpenseEntity.toModel() = Expense(
        id = id.toString(),
        tripId = tripId.toString(),
        title = title,
        amount = amount,
        category = category,
        createdAt = date
    )
}
