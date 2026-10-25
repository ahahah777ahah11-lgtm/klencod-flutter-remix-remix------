package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Transaction
import com.example.ui.theme.*
import com.example.viewmodel.AppScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    storeName: String? = null,
    pendingTransfersCount: Int = 0,
    onOpenSettings: () -> Unit,
    onNotificationsClick: () -> Unit,
    onImportDbClick: (() -> Unit)? = null,
    canNavigateBack: Boolean = false,
    onBack: () -> Unit = {}
) {
    Surface(
        color = CardWhite,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (canNavigateBack) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("top_bar_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowForward, // RTL back arrow points forward/right
                                contentDescription = "رجوع",
                                tint = JeebPrimary
                            )
                        }
                    } else {
                        // Jeeb verified wallet avatar badge
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(JeebPrimaryDark)
                                .border(1.5.dp, JeebGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = JeebGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = JeebPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!canNavigateBack) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = JeebGoldLight,
                                    modifier = Modifier.padding(start = 2.dp)
                                ) {
                                    Text(
                                        text = "جيب",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = JeebGoldDark,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (!storeName.isNullOrBlank()) {
                            Text(
                                text = storeName,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // DB Import quick shortcut button
                    if (onImportDbClick != null) {
                        IconButton(
                            onClick = onImportDbClick,
                            modifier = Modifier.testTag("top_bar_import_db_btn")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = JeebSurfaceMint,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = "استيراد دفتر الحسابات .db",
                                        tint = JeebPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Notifications with badge
                    Box {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.testTag("top_bar_notifications_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "الإشعارات",
                                tint = JeebPrimary
                            )
                        }
                        if (pendingTransfersCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(RedDebt),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pendingTransfersCount.toString(),
                                    color = CardWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Settings Button
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("top_bar_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "الإعدادات",
                            tint = JeebPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JeebMasterWalletCard(
    totalDebts: Double,
    totalPayments: Double,
    customerCount: Int,
    currency: String,
    onRecordDebt: () -> Unit,
    onRecordPayment: () -> Unit,
    onTransferClick: () -> Unit,
    onImportDbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val netBalance = totalDebts - totalPayments
    var isBalanceHidden by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            JeebPrimaryDark,
                            JeebPrimary,
                            Color(0xFF0F7A47)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            // Subtle decorative wave accents inspired by Yemeni currency & Jeeb app curves
            Canvas(modifier = Modifier.matchParentSize()) {
                val path = Path().apply {
                    moveTo(size.width * 0.35f, 0f)
                    cubicTo(size.width * 0.65f, size.height * 0.25f, size.width * 0.55f, size.height * 0.75f, size.width, size.height * 0.5f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(path, color = Color.White.copy(alpha = 0.04f))
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Header of card: Brand + Eye Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = JeebGold,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = JeebPrimaryDark,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "محفظة جيب للديون والحسابات",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CardWhite.copy(alpha = 0.95f)
                        )
                    }

                    // Eye privacy toggle button
                    IconButton(
                        onClick = { isBalanceHidden = !isBalanceHidden },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isBalanceHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "إخفاء الرصيد",
                            tint = CardWhite.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Net Balance Display
                Text(
                    text = "صافي الرصيد المستحق (الذمم القائمة)",
                    fontSize = 11.sp,
                    color = CardWhite.copy(alpha = 0.75f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBalanceHidden) "••••••••••" else "%,.2f".format(Locale.US, netBalance),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = CardWhite
                    )

                    // Currency badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CardWhite.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, JeebGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = currency,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = JeebGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Financial Sub-counters (Debts / Payments / Customers)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Debts (المطلوب)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardWhite.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TrendingDown, contentDescription = null, tint = Color(0xFFFF8A80), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("المطلوب (ديون)", fontSize = 10.sp, color = CardWhite.copy(alpha = 0.85f))
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceHidden) "••••" else "%,.1f".format(Locale.US, totalDebts),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CardWhite
                            )
                        }
                    }

                    // Payments (المحصل)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardWhite.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFFA7F3D0), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("المحصل (سداد)", fontSize = 10.sp, color = CardWhite.copy(alpha = 0.85f))
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceHidden) "••••" else "%,.1f".format(Locale.US, totalPayments),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CardWhite
                            )
                        }
                    }

                    // Customers Count
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardWhite.copy(alpha = 0.12f),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.People, contentDescription = null, tint = JeebGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("الحسابات", fontSize = 10.sp, color = CardWhite.copy(alpha = 0.85f))
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$customerCount عميل",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CardWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4 Direct Action Pill Buttons on Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JeebCardActionButton(
                        title = "+ قيد دين",
                        icon = Icons.Default.ArrowDownward,
                        accentColor = Color(0xFFFF8A80),
                        onClick = onRecordDebt,
                        modifier = Modifier.weight(1f)
                    )
                    JeebCardActionButton(
                        title = "↙ سداد دفعة",
                        icon = Icons.Default.ArrowUpward,
                        accentColor = Color(0xFFA7F3D0),
                        onClick = onRecordPayment,
                        modifier = Modifier.weight(1f)
                    )
                    JeebCardActionButton(
                        title = "⇆ حوالة",
                        icon = Icons.Default.SwapHoriz,
                        accentColor = JeebGold,
                        onClick = onTransferClick,
                        modifier = Modifier.weight(1f)
                    )
                    JeebCardActionButton(
                        title = "📂 استيراد .db",
                        icon = Icons.Default.FolderOpen,
                        accentColor = Color(0xFF67E8F9),
                        onClick = onImportDbClick,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }
    }
}

@Composable
fun JeebCardActionButton(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardWhite.copy(alpha = 0.18f),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardWhite.copy(alpha = 0.25f)),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CardWhite,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SummaryStatCard(
    title: String,
    value: String,
    currency: String,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
                if (currency.isNotBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = currency,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickServiceItem(
    title: String,
    icon: ImageVector,
    color: Color,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryNavy,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionCard(
    transaction: Transaction,
    customerName: String,
    currency: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDebt = transaction.type == "DEBT"
    val accentColor = if (isDebt) RedDebt else GreenPayment
    val bgColor = if (isDebt) RedDebtLight else GreenPaymentLight
    val typeTitle = if (isDebt) "دين مسجل" else "سداد دفعة"
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale.getDefault()) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Badge
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDebt) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = customerName.ifBlank { "عميل" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "${if (isDebt) "+" else "-"} ${"%,.2f".format(Locale.US, transaction.amount)} $currency",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BackgroundIce,
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = typeTitle,
                                fontSize = 10.sp,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (transaction.category.isNotBlank()) {
                            Text(
                                text = transaction.category,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = dateFormat.format(Date(transaction.date)),
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }

                if (transaction.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ملاحظة: ${transaction.note}",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AppBottomNavigation(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    onCenterFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CardWhite,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                // Home Tab
                BottomNavItem(
                    title = "الرئيسية",
                    icon = Icons.Default.Home,
                    isSelected = currentScreen == AppScreen.HOME,
                    onClick = { onNavigate(AppScreen.HOME) },
                    modifier = Modifier.weight(1f)
                )

                // Customers Tab
                BottomNavItem(
                    title = "العملاء",
                    icon = Icons.Default.People,
                    isSelected = currentScreen == AppScreen.CUSTOMERS || currentScreen == AppScreen.CUSTOMER_DETAILS,
                    onClick = { onNavigate(AppScreen.CUSTOMERS) },
                    modifier = Modifier.weight(1f)
                )

                // Central Placeholder space for FAB
                Spacer(modifier = Modifier.width(64.dp))

                // Transfers Tab
                BottomNavItem(
                    title = "الحوالات",
                    icon = Icons.Default.SwapHoriz,
                    isSelected = currentScreen == AppScreen.TRANSFERS,
                    onClick = { onNavigate(AppScreen.TRANSFERS) },
                    modifier = Modifier.weight(1f)
                )

                // Reports Tab
                BottomNavItem(
                    title = "التقارير",
                    icon = Icons.Default.BarChart,
                    isSelected = currentScreen == AppScreen.REPORTS,
                    onClick = { onNavigate(AppScreen.REPORTS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Central Floating Action Button (Jeeb Gold & Forest Green)
            FloatingActionButton(
                onClick = onCenterFabClick,
                shape = CircleShape,
                containerColor = JeebPrimaryDark,
                contentColor = JeebGold,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-14).dp)
                    .size(56.dp)
                    .border(2.5.dp, JeebGold, CircleShape)
                    .testTag("center_quick_action_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "عملية مالية سريعة",
                    tint = JeebGold,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isSelected) JeebPrimary else TextSecondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        if (isSelected) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = JeebSurfaceMint,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = JeebPrimary,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .size(20.dp)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = tint
        )
    }
}
