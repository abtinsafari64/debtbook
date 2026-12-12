package com.example.debtbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.parseColor("#0F766E")
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot(vm: DebtViewModel = viewModel()) {
    val debts by vm.debts.collectAsState()
    var selected by remember { mutableStateOf<String?>(null) }
    // null = بسته، false = ثبت بدهی، true = ثبت پرداخت
    var dialog by remember { mutableStateOf<Boolean?>(null) }
    var showEdit by remember { mutableStateOf(false) }

    BackHandler(enabled = selected != null) { selected = null }

    val name = selected
    if (name == null) {
        DebtorListScreen(
            debts = debts,
            onOpen = { selected = it },
            onAdd = { dialog = false }
        )
    } else {
        DebtorDetailScreen(
            name = name,
            debts = debts.filter { it.debtorName == name },
            onBack = { selected = null },
            onAddDebt = { dialog = false },
            onAddPayment = { dialog = true },
            onEdit = { showEdit = true },
            onDelete = vm::delete
        )
    }

    if (showEdit && name != null) {
        val currentPhone = debts.firstOrNull { it.debtorName == name && it.phone.isNotBlank() }?.phone ?: ""
        EditDebtorDialog(
            name = name,
            phone = currentPhone,
            onDismiss = { showEdit = false },
            onSave = { newName, newPhone ->
                vm.renameDebtor(name, newName, newPhone)
                selected = newName
                showEdit = false
            }
        )
    }

    dialog?.let { isPayment ->
        val phoneHint = debts.firstOrNull { it.debtorName == name && it.phone.isNotBlank() }?.phone ?: ""
        AddEntryDialog(
            isPayment = isPayment,
            initialName = name ?: "",
            initialPhone = phoneHint,
            nameLocked = name != null,
            knownNames = debts.map { it.debtorName }.distinct(),
            onDismiss = { dialog = null },
            onSave = { n, p, d, a, t ->
                vm.add(n, p, d, a, isPayment, t)
                dialog = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorListScreen(
    debts: List<Debt>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit
) {
    val groups = debts.groupBy { it.debtorName }
    val total = debts.balance()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "ثبت بدهکار جدید")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("مجموع طلب‌های وصول‌نشده")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        Fmt.money(if (total < 0) 0 else total),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (groups.isEmpty()) {
                Text(
                    "هنوز بدهکاری ثبت نشده است.\nبا دکمه + اولین بدهی را ثبت کنید.",
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groups.entries.toList(), key = { it.key }) { (name, list) ->
                        val remaining = list.balance()
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onOpen(name) }
                        ) {
                            Row(
                                Modifier.padding(16.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${list.size} مورد",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Text(
                                    if (remaining <= 0L) "تسویه شده" else Fmt.money(remaining),
                                    fontWeight = FontWeight.Bold,
                                    color = if (remaining <= 0L) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorDetailScreen(
    name: String,
    debts: List<Debt>,
    onBack: () -> Unit,
    onAddDebt: () -> Unit,
    onAddPayment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (Debt) -> Unit
) {
    val context = LocalContext.current
    val activeList = debts.filter { !it.isPaid }.sortedBy { it.createdAt }
    val remaining = activeList.balance()
    val phone = debts.firstOrNull { it.phone.isNotBlank() }?.phone ?: ""
    var toDelete by remember { mutableStateOf<Debt?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("مانده بدهی")
                    Text(
                        if (remaining <= 0L) "تسویه شده" else Fmt.money(remaining),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (phone.isNotBlank()) Text("تلفن: $phone", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Button(onClick = onAddDebt, modifier = Modifier.weight(1f)) {
                            Text("ثبت بدهی")
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(onClick = onAddPayment, modifier = Modifier.weight(1f)) {
                            Text("ثبت پرداخت")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        OutlinedButton(
                            onClick = { InvoiceHelper.sharePdf(context, name, activeList) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ارسال فاکتور")
                        }
                        if (phone.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { InvoiceHelper.sendSms(context, name, phone, activeList) },
                                modifier = Modifier.weight(1f)
                            ) { Text("پیامک") }
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(debts, key = { it.id }) { d ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (d.isPayment) "پرداخت" else "بدهی",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (d.isPayment) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    d.description,
                                    textDecoration = if (d.isPaid) TextDecoration.LineThrough else null
                                )
                                Text(
                                    "${Fmt.money(d.amount)} • ${Fmt.date(d.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { toDelete = d }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("حذف") },
            text = { Text("این مورد حذف شود؟") },
            confirmButton = {
                TextButton(onClick = { onDelete(d); toDelete = null }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun AddEntryDialog(
    isPayment: Boolean,
    initialName: String,
    initialPhone: String,
    nameLocked: Boolean,
    knownNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, description: String, amount: Long, createdAt: Long) -> Unit
) {
    val today = remember { Fmt.todayJalali() }
    var yearText by remember { mutableStateOf(today.first) }
    var monthText by remember { mutableStateOf(today.second) }
    var dayText by remember { mutableStateOf(today.third) }
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val suggestions = if (!nameLocked && name.isNotBlank())
        knownNames.filter { it.contains(name.trim()) && it != name.trim() }.take(3)
    else emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPayment) "ثبت پرداخت" else "ثبت بدهی") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام بدهکار") },
                    singleLine = true,
                    enabled = !nameLocked
                )
                if (suggestions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggestions.forEach { s ->
                            TextButton(onClick = { name = s }) { Text(s) }
                        }
                    }
                }
                if (!isPayment) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("شماره تماس (اختیاری)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isPayment) "توضیحات (اختیاری)" else "توضیحات بدهی") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = Fmt.groupInput(it) },
                    label = { Text(if (isPayment) "مبلغ پرداختی (تومان)" else "مبلغ (تومان)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Text("تاریخ (شمسی)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.take(4) },
                        label = { Text("سال") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = monthText,
                        onValueChange = { monthText = it.take(2) },
                        label = { Text("ماه") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { dayText = it.take(2) },
                        label = { Text("روز") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = Fmt.parseAmount(amountText)
                val time = Fmt.jalaliToMillis(
                    Fmt.parseAmount(yearText),
                    Fmt.parseAmount(monthText),
                    Fmt.parseAmount(dayText)
                )
                when {
                    name.isBlank() -> error = "نام بدهکار را وارد کنید"
                    !isPayment && description.isBlank() -> error = "توضیحات را وارد کنید"
                    amount == null || amount <= 0 -> error = "مبلغ معتبر وارد کنید"
                    time == null -> error = "تاریخ معتبر نیست (مثلاً ۱۴۰۵ / ۹ / ۲۱)"
                    else -> onSave(
                        name,
                        phone,
                        if (description.isBlank()) "پرداخت" else description,
                        amount,
                        time
                    )
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun EditDebtorDialog(
    name: String,
    phone: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String) -> Unit
) {
    var newName by remember { mutableStateOf(name) }
    var newPhone by remember { mutableStateOf(phone) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش بدهکار") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("نام بدهکار") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = newPhone,
                    onValueChange = { newPhone = it },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (newName.isBlank()) error = "نام بدهکار را وارد کنید"
                else onSave(newName.trim(), newPhone.trim())
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
