package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CustomerWithBalance
import com.example.data.model.Transaction
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AppScreen
import java.util.Locale

@Composable
fun HomeScreen(
    settings: AppSettings,
    totalDebts: Double,
    totalPayments: Double,
    customerCount: Int,
    recentTransactions: List<Transaction>,
    customers: List<CustomerWithBalance>,
    pendingTransfersCount: Int,
    onNavigate: (AppScreen) -> Unit,
    onOpenSettings: () -> Unit,
    onRecordDebtClick: () -> Unit,
    onRecordPaymentClick: () -> Unit,
    onAddCustomerClick: () -> Unit,
    onAddTransferClick: () -> Unit,
    onImportDbClick: () -> Unit,
    onDeleteTransaction: (Transaction) -> Unit
) {
    val customerMap = customers.associate { it.customer.id to it.customer.name }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "محفظة جيب للديون",
                storeName = settings.storeName,
                pendingTransfersCount = pendingTransfersCount,
                onOpenSettings = onOpenSettings,
                onNotificationsClick = { onNavigate(AppScreen.TRANSFERS) },
                onImportDbClick = onImportDbClick,
                canNavigateBack = false
            )
        },
        containerColor = JeebBackground
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Jeeb Master Wallet Card (البطاقة الذكية لمحفظة جيب الحزمي)
            item {
                JeebMasterWalletCard(
                    totalDebts = totalDebts,
                    totalPayments = totalPayments,
                    customerCount = customerCount,
                    currency = settings.currency,
                    onRecordDebt = onRecordDebtClick,
                    onRecordPayment = onRecordPaymentClick,
                    onTransferClick = onAddTransferClick,
                    onImportDbClick = onImportDbClick,
                    modifier = Modifier.testTag("jeeb_master_wallet_card")
                )
            }

            // Section 2: Jeeb 4-Column Quick Services Grid (شبكة خدمات جيب)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "خدمات جيب السريعة",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = JeebPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = JeebSurfaceMint
                        ) {
                            Text(
                                text = "نمط الحزمي المالي",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = JeebPrimaryDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Grid Row 1 (4 items)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickServiceItem(
                            title = "دفتر العملاء",
                            icon = Icons.Default.People,
                            color = JeebPrimary,
                            backgroundColor = JeebSurfaceMint,
                            onClick = { onNavigate(AppScreen.CUSTOMERS) },
                            modifier = Modifier.weight(1f).testTag("service_customers_btn")
                        )

                        QuickServiceItem(
                            title = "سجل العمليات",
                            icon = Icons.Default.ReceiptLong,
                            color = TurquoiseAccent,
                            backgroundColor = TurquoiseLight,
                            onClick = { onNavigate(AppScreen.TRANSACTIONS) },
                            modifier = Modifier.weight(1f).testTag("service_txns_btn")
                        )

                        QuickServiceItem(
                            title = "حوالات جيب",
                            icon = Icons.Default.SwapHoriz,
                            color = JeebGoldDark,
                            backgroundColor = JeebGoldLight,
                            onClick = { onNavigate(AppScreen.TRANSFERS) },
                            modifier = Modifier.weight(1f).testTag("service_transfers_btn")
                        )

                        QuickServiceItem(
                            title = "استيراد DB",
                            icon = Icons.Default.FolderOpen,
                            color = JeebPrimary,
                            backgroundColor = JeebSurfaceMint,
                            onClick = onImportDbClick,
                            modifier = Modifier.weight(1f).testTag("service_import_db_btn")
                        )
                    }

                    // Grid Row 2 (4 items)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickServiceItem(
                            title = "رسائل SMS",
                            icon = Icons.Default.Sms,
                            color = PurpleAccent,
                            backgroundColor = PurpleLight,
                            onClick = { onNavigate(AppScreen.SMS_REMINDERS) },
                            modifier = Modifier.weight(1f).testTag("service_sms_btn")
                        )

                        QuickServiceItem(
                            title = "كشف الحساب",
                            icon = Icons.Default.Description,
                            color = JeebPrimary,
                            backgroundColor = JeebSurfaceMint,
                            onClick = { onNavigate(AppScreen.REPORTS) },
                            modifier = Modifier.weight(1f).testTag("service_reports_btn")
                        )

                        QuickServiceItem(
                            title = "ذكاء Gemini",
                            icon = Icons.Default.AutoAwesome,
                            color = Color(0xFF0284C7),
                            backgroundColor = Color(0xFFE0F2FE),
                            onClick = { onNavigate(AppScreen.AI_ASSISTANT) },
                            modifier = Modifier.weight(1f).testTag("service_gemini_btn")
                        )

                        QuickServiceItem(
                            title = "الرسوم البيانية",
                            icon = Icons.Default.PieChart,
                            color = Color(0xFF7C3AED),
                            backgroundColor = Color(0xFFEDE9FE),
                            onClick = { onNavigate(AppScreen.CHARTS) },
                            modifier = Modifier.weight(1f).testTag("service_charts_btn")
                        )
                    }

                    // Grid Row 3 (4 items)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickServiceItem(
                            title = "إضافة عميل",
                            icon = Icons.Default.PersonAdd,
                            color = JeebPrimary,
                            backgroundColor = JeebSurfaceMint,
                            onClick = onAddCustomerClick,
                            modifier = Modifier.weight(1f).testTag("service_add_customer_btn")
                        )

                        QuickServiceItem(
                            title = "تنبيه المتأخرين",
                            icon = Icons.Default.AccessAlarm,
                            color = RedDebt,
                            backgroundColor = RedDebtLight,
                            onClick = { onNavigate(AppScreen.SMS_REMINDERS) },
                            modifier = Modifier.weight(1f).testTag("service_overdue_btn")
                        )

                        QuickServiceItem(
                            title = "النسخ السحابي",
                            icon = Icons.Default.CloudSync,
                            color = GreenPayment,
                            backgroundColor = GreenPaymentLight,
                            onClick = { onNavigate(AppScreen.BACKUP_RESTORE) },
                            modifier = Modifier.weight(1f).testTag("service_backup_btn")
                        )

                        QuickServiceItem(
                            title = "الإعدادات",
                            icon = Icons.Default.Settings,
                            color = JeebTextPrimary,
                            backgroundColor = JeebSurfaceMint,
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f).testTag("service_settings_btn")
                        )
                    }
                }
            }

            // Section 3: Recent Transactions Header & List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أحدث العمليات والحركات المالية",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = JeebPrimary
                    )

                    TextButton(
                        onClick = { onNavigate(AppScreen.TRANSACTIONS) },
                        modifier = Modifier.testTag("view_all_transactions_btn")
                    ) {
                        Text(
                            text = "عرض الكل",
                            fontSize = 13.sp,
                            color = JeebPrimaryLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (recentTransactions.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لا توجد معاملات مسجلة حتى الآن",
                                fontSize = 14.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "اضغط على زر (+ قيد دين) أو (استيراد DB) لبدء إدخال الحسابات",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(recentTransactions, key = { it.id }) { txn ->
                    TransactionCard(
                        transaction = txn,
                        customerName = customerMap[txn.customerId] ?: "عميل",
                        currency = settings.currency,
                        onDelete = { onDeleteTransaction(txn) }
                    )
                }
            }
        }
    }
}
