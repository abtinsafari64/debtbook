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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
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
        setContent {
            MaterialTheme {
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
    var showAdd by remember { mutableStateOf(false) }

    BackHandler(enabled = selected != null) { selected = null }

    val name = selected
    if (name == null) {
        DebtorListScreen(
            debts = debts,
            onOpen = { selected = it },
            onAdd = { showAdd = true }
        )
    } else {
        DebtorDetailScreen(
            name = name,
            debts = debts.filter { it.debtorName == name },
            onBack = { selected = null },
            onAdd = { showAdd = true },
            onToggle = vm::togglePaid,
            onDelete = vm::delete
        )
    }

    if (showAdd) {
        val phoneHint = debts.firstOrNull { it.debtorName == name && it.phone.isNotBlank() }?.phone ?: ""
        AddDebtDialog(
            initialName = name ?: "",
            initialPhone = phoneHint,
            nameLocked = name != null,
            knownNames = debts.map { it.debtorName }.distinct(),
            onDismiss = { showAdd = false },
            onSave = { n, p, d, a ->
                vm.add(n, p, d, a)
                showAdd = false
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
    val totalUnpaid = debts.filter { !it.isPaid }.sumOf { it.amount }

    Scaffold(
        topBar = { TopAppBar(title = { Text("دفتر بدهی") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "ثبت بدهی جدید")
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
                        Fmt.money(totalUnpaid),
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
                        val unpaid = list.filter { !it.isPaid }.sumOf { it.amount }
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
                                    if (unpaid == 0L) "تسویه شده" else Fmt.money(unpaid),
                                    fontWeight = FontWeight.Bold,
                                    color = if (unpaid == 0L) MaterialTheme.colorScheme.primary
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
    onAdd: () -> Unit,
    onToggle: (Debt) -> Unit,
    onDelete: (Debt) -> Unit
) {
    val context = LocalContext.current
    val unpaidList = debts.filter { !it.isPaid }.sortedBy { it.createdAt }
    val unpaidTotal = unpaidList.sumOf { it.amount }
    val phone = debts.firstOrNull { it.phone.isNotBlank() }?.phone ?: ""
    var toDelete by remember { mutableStateOf<Debt?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "افزودن بدهی")
            }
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
                        Fmt.money(unpaidTotal),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (phone.isNotBlank()) Text("تلفن: $phone", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Button(
                            onClick = { InvoiceHelper.sharePdf(context, name, unpaidList) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ارسال فاکتور")
                        }
                        if (phone.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { InvoiceHelper.sendSms(context, name, phone, unpaidList) },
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
                            Modifier.padding(8.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = d.isPaid, onCheckedChange = { onToggle(d) })
                            Column(Modifier.weight(1f)) {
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
            title = { Text("حذف بدهی") },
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
fun AddDebtDialog(
    initialName: String,
    initialPhone: String,
    nameLocked: Boolean,
    knownNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, description: String, amount: Long) -> Unit
) {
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
        title = { Text("ثبت بدهی جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("شماره تماس (اختیاری)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات بدهی") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("مبلغ (تومان)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = Fmt.parseAmount(amountText)
                when {
                    name.isBlank() -> error = "نام بدهکار را وارد کنید"
                    description.isBlank() -> error = "توضیحات را وارد کنید"
                    amount == null || amount <= 0 -> error = "مبلغ معتبر وارد کنید"
                    else -> onSave(name, phone, description, amount)
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
