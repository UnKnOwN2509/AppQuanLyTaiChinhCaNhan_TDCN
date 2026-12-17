package com.tdcn.luongngay.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tdcn.luongngay.data.AppUiState
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.model.TransactionRecord
import com.tdcn.luongngay.model.TransactionType
import com.tdcn.luongngay.ui.components.VndMoneyField
import com.tdcn.luongngay.ui.theme.PrimaryBlue
import com.tdcn.luongngay.ui.theme.SafeGreen
import com.tdcn.luongngay.ui.theme.SoftAlertOrange
import com.tdcn.luongngay.ui.theme.TextDark
import com.tdcn.luongngay.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: AppUiState,
    onAddManualTransaction: (TransactionType, Long, String) -> Unit,
    onExportCsv: () -> Unit,
    onNavigateToUpgrade: () -> Unit
) {
    var selectedFilter by remember { mutableIntStateOf(0) } // 0: Tat ca, 1: Chi, 2: Thu
    var showAddDialog by remember { mutableStateOf(false) }

    val isPro = uiState.budgetState.effectiveTier.hasProFeatures

    val totalIncome = uiState.transactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amountVnd }
    val totalPersonalExpense = uiState.transactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amountVnd }

    val filteredTransactions = when (selectedFilter) {
        1 -> uiState.transactions.filter { it.type == TransactionType.EXPENSE }
        2 -> uiState.transactions.filter { it.type == TransactionType.INCOME }
        else -> uiState.transactions
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tom tat thu chi & nut hanh dong
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Biến động thu chi cục bộ",
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryPill(
                            label = "Tổng thu tự động",
                            value = "+${BudgetCalculator.formatVnd(totalIncome)}",
                            color = SafeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryPill(
                            label = "Tổng chi ghi nhận",
                            value = "-${BudgetCalculator.formatVnd(totalPersonalExpense)}",
                            color = TextDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ghi thu / chi", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { if (isPro) onExportCsv() else onNavigateToUpgrade() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isPro) Color.White else Color(0xFFF1F5F9),
                                contentColor = if (isPro) PrimaryBlue else TextMuted
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isPro) Color(0xFFCBD5E1) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (isPro) 1f else 0.55f)
                        ) {
                            Icon(
                                imageVector = if (isPro) Icons.Default.Download else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isPro) PrimaryBlue else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPro) "Xuất CSV" else "Xuất CSV (Pro)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPro) PrimaryBlue else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Bo loc 3 chip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tất cả", "Chi tiêu", "Thu nhập").forEachIndexed { idx, label ->
                    val selected = selectedFilter == idx
                    if (selected) {
                        Button(
                            onClick = { selectedFilter = idx },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectedFilter = idx },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Danh sach giao dich hoac trang thai trong
        if (filteredTransactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Chưa có giao dịch nào",
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "SafeSpend sẽ tự động ghi nhận khi có thông báo biến động số dư từ 6 ngân hàng/ví, hoặc bạn có thể bấm nút Ghi thu / chi tiền mặt ở trên.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                HistoryTransactionRow(tx)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AddManualTransactionDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { type, amount, note ->
                onAddManualTransaction(type, amount, note)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(text = value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun HistoryTransactionRow(tx: TransactionRecord) {
    val timeText = remember(tx.timestampMillis) {
        SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(Date(tx.timestampMillis))
    }
    val amountPrefix = if (tx.type == TransactionType.INCOME) "+" else "-"
    val amountColor = if (tx.type == TransactionType.INCOME) SafeGreen else TextDark

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.bankName,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = tx.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2
                )
                Text(text = timeText, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$amountPrefix${BudgetCalculator.formatVnd(tx.amountVnd)}",
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun AddManualTransactionDialog(
    onDismiss: () -> Unit,
    onConfirm: (TransactionType, Long, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ghi thu / chi tiền mặt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedType == TransactionType.EXPENSE) {
                        Button(
                            onClick = { selectedType = TransactionType.EXPENSE },
                            colors = ButtonDefaults.buttonColors(containerColor = SoftAlertOrange),
                            modifier = Modifier.weight(1f)
                        ) { Text("Chi tiêu (-)") }
                        OutlinedButton(
                            onClick = { selectedType = TransactionType.INCOME },
                            modifier = Modifier.weight(1f)
                        ) { Text("Thu nhập (+)") }
                    } else {
                        OutlinedButton(
                            onClick = { selectedType = TransactionType.EXPENSE },
                            modifier = Modifier.weight(1f)
                        ) { Text("Chi tiêu (-)") }
                        Button(
                            onClick = { selectedType = TransactionType.INCOME },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("Thu nhập (+)") }
                    }
                }

                VndMoneyField(
                    label = "Số tiền",
                    digitsValue = amountText,
                    onDigitsChange = { amountText = it },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Ghi chú (VD: Cơm trưa, Tiền xe)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = amountText.toLongOrNull() ?: 0L
                if (amount > 0L) {
                    onConfirm(selectedType, amount, noteText)
                }
            }) {
                Text("Lưu giao dịch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}
