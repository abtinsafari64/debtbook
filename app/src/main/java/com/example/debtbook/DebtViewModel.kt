package com.example.debtbook

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

class DebtViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).debtDao()

    val debts: StateFlow<List<Debt>> =
        dao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(name: String, phone: String, description: String, amount: Long, isPayment: Boolean = false) {
        viewModelScope.launch {
            dao.insert(
                Debt(
                    debtorName = name.trim(),
                    phone = phone.trim(),
                    description = description.trim(),
                    amount = amount,
                    isPayment = isPayment
                )
            )
        }
    }

    fun togglePaid(debt: Debt) {
        viewModelScope.launch { dao.update(debt.copy(isPaid = !debt.isPaid)) }
    }

    fun delete(debt: Debt) {
        viewModelScope.launch { dao.delete(debt) }
    }
}

object Fmt {
    private val nf: NumberFormat = NumberFormat.getInstance(Locale("fa", "IR"))

    fun money(v: Long): String = nf.format(v) + " تومان"

    fun date(ms: Long): String {
        val f = SimpleDateFormat("yyyy/MM/dd", ULocale("fa_IR@calendar=persian"))
        return f.format(Date(ms))
    }

    /** تبدیل ارقام فارسی/عربی به لاتین و حذف هر چیز غیر از عدد */
    fun parseAmount(s: String): Long? {
        val sb = StringBuilder()
        for (c in s) {
            when (c) {
                in '0'..'9' -> sb.append(c)
                in '۰'..'۹' -> sb.append('0' + (c - '۰'))
                in '٠'..'٩' -> sb.append('0' + (c - '٠'))
            }
        }
        return sb.toString().toLongOrNull()
    }
}
