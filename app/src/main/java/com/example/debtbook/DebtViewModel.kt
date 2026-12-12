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
import android.icu.util.Calendar
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

class DebtViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).debtDao()

    val debts: StateFlow<List<Debt>> =
        dao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(name: String, phone: String, description: String, amount: Long, isPayment: Boolean = false, createdAt: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            dao.insert(
                Debt(
                    debtorName = name.trim(),
                    phone = phone.trim(),
                    description = description.trim(),
                    amount = amount,
                    isPayment = isPayment,
                    createdAt = createdAt
                )
            )
        }
    }

    fun togglePaid(debt: Debt) {
        viewModelScope.launch { dao.update(debt.copy(isPaid = !debt.isPaid)) }
    }

    fun renameDebtor(oldName: String, newName: String, phone: String) {
        viewModelScope.launch { dao.renameDebtor(oldName, newName.trim(), phone.trim()) }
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

    private fun faDigits(s: String): String =
        s.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

    /** مبلغ تایپ‌شده را با جداکننده‌ی هزارگان برمی‌گرداند (۱٬۰۰۰٬۰۰۰) */
    fun groupInput(s: String): String {
        val v = parseAmount(s) ?: return ""
        return nf.format(v)
    }

    /** تاریخ امروز شمسی به صورت (سال، ماه، روز) */
    fun todayJalali(): Triple<String, String, String> {
        val c = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))
        return Triple(
            faDigits(c.get(Calendar.YEAR).toString()),
            faDigits((c.get(Calendar.MONTH) + 1).toString()),
            faDigits(c.get(Calendar.DAY_OF_MONTH).toString())
        )
    }

    /** تاریخ شمسی را به میلی‌ثانیه تبدیل می‌کند؛ اگر نامعتبر بود null */
    fun jalaliToMillis(y: Long?, m: Long?, d: Long?): Long? {
        if (y == null || m == null || d == null) return null
        if (y !in 1300..1600 || m !in 1..12 || d !in 1..31) return null
        return try {
            val c = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))
            c.setLenient(false)
            c.clear()
            c.set(Calendar.YEAR, y.toInt())
            c.set(Calendar.MONTH, m.toInt() - 1)
            c.set(Calendar.DAY_OF_MONTH, d.toInt())
            c.set(Calendar.HOUR_OF_DAY, 12)
            c.timeInMillis
        } catch (e: Exception) {
            null
        }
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
