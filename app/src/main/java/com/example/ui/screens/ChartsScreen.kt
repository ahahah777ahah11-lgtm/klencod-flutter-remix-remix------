package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CustomerWithBalance
import com.example.data.model.Transaction
import com.example.ui.components.AppTopBar
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.atan2

enum class ChartType {
    PIE_DONUT,
    BAR_CHART
}

data class PieSliceData(
    val title: String,
    val value: Double,
    val color: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartsScreen(
    customers: List<CustomerWithBalance>,
    transactions: List<Transaction>,
    settings: AppSettings,
    totalDebts: Double,
    totalPayments: Double,
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit
) {
    val context = LocalContext.current
    var selectedChartType by remember { mutableStateOf(ChartType.PIE_DONUT) }
    var selectedSliceIndex by remember { mutableStateOf<Int?>(null) }

    val overdueDebts = remember(customers) {
        customers.filter { it.hasOverdueDebt && it.currentBalance > 0 }
    }
    val totalOverdueAmount = remember(overdueDebts) {
        overdueDebts.sumOf { it.currentBalance }
    }
    val activeNormalDebts = (totalDebts - totalPayments - totalOverdueAmount).coerceAtLeast(0.0)

    val netRemaining = (totalDebts - totalPayments).coerceAtLeast(0.0)
    val collectionRate = if (totalDebts > 0) ((totalPayments / totalDebts) * 100).coerceIn(0.0, 100.0) else 100.0

    val pieSlices = remember(totalPayments, activeNormalDebts, totalOverdueAmount) {
        listOf(
            PieSliceData(
                title = "المبالغ المحصلة (سداد)",
                value = totalPayments,
                color = GreenPayment,
                icon = Icons.Default.CheckCircle
            ),
            PieSliceData(
                title = "ديون جارية (ضمن الأجل)",
                value = activeNormalDebts,
                color = SecondaryBlue,
                icon = Icons.Default.AccessTime
            ),
            PieSliceData(
                title = "ديون متأخرة (تجاوزت الاستحقاق)",
                value = totalOverdueAmount,
                color = RedDebt,
                icon = Icons.Default.Warning
            )
        ).filter { it.value > 0.0 }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "الرسوم البيانية والإحصائيات",
                storeName = "تحليل الديون والمتحصلات بصرياً",
                onOpenSettings = {},
                onNotificationsClick = {},
                canNavigateBack = true,
                onBack = onBack
            )
        },
        containerColor = BackgroundIce
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Chart Type Selector Tabs
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedChartType == ChartType.PIE_DONUT) SecondaryBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedChartType = ChartType.PIE_DONUT }
                                .testTag("tab_pie_chart")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.PieChart,
                                    contentDescription = null,
                                    tint = if (selectedChartType == ChartType.PIE_DONUT) CardWhite else PrimaryNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "رسم دائري (Pie Chart)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedChartType == ChartType.PIE_DONUT) CardWhite else PrimaryNavy
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedChartType == ChartType.BAR_CHART) SecondaryBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedChartType = ChartType.BAR_CHART }
                                .testTag("tab_bar_chart")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.BarChart,
                                    contentDescription = null,
                                    tint = if (selectedChartType == ChartType.BAR_CHART) CardWhite else PrimaryNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "رسم عمودي (Bar Chart)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedChartType == ChartType.BAR_CHART) CardWhite else PrimaryNavy
                                )
                            }
                        }
                    }
                }
            }

            // Main Graphical Chart Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (selectedChartType == ChartType.PIE_DONUT) "توزيع الديون والتحصيل (دائري)" else "مقارنة أكبر المدينين (أعمدة)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = if (selectedChartType == ChartType.PIE_DONUT) "انقر على أي جزء لمعاينة التفاصيل الدقيقة" else "مقارنة الديون المتبقية لكبار العملاء",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }

                            IconButton(
                                onClick = {
                                    val sb = StringBuilder()
                                    sb.append("📊 تقرير الرسوم البيانية - ${settings.storeName}\n")
                                    sb.append("• إجمالي الديون: ${"%,.2f".format(Locale.US, totalDebts)} ${settings.currency}\n")
                                    sb.append("• إجمالي المحصل: ${"%,.2f".format(Locale.US, totalPayments)} ${settings.currency}\n")
                                    sb.append("• ديون متأخرة تجاوزت الاستحقاق: ${"%,.2f".format(Locale.US, totalOverdueAmount)} ${settings.currency}\n")
                                    sb.append("• نسبة التحصيل العامة: ${"%.1f".format(Locale.US, collectionRate)}%\n")

                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, sb.toString())
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "مشاركة الإحصائيات"))
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = SecondaryBlue)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (selectedChartType == ChartType.PIE_DONUT) {
                            InteractiveDonutChart(
                                slices = pieSlices,
                                currency = settings.currency,
                                selectedSliceIndex = selectedSliceIndex,
                                onSliceSelected = { selectedSliceIndex = it }
                            )
                        } else {
                            InteractiveBarChart(
                                customers = customers.filter { it.currentBalance > 0 }.take(6),
                                currency = settings.currency,
                                onCustomerClick = onCustomerClick
                            )
                        }
                    }
                }
            }

            // Legend / Category Breakdown Cards
            item {
                Text(
                    text = "تفاصيل مؤشرات المحفظة المالية",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryNavy
                )
            }

            items(pieSlices) { slice ->
                val totalSum = pieSlices.sumOf { it.value }
                val pct = if (totalSum > 0) (slice.value / totalSum) * 100 else 0.0

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(slice.color.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(slice.icon, contentDescription = null, tint = slice.color, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(slice.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryNavy)
                                Text("${"%.1f".format(Locale.US, pct)}% من الإجمالي", fontSize = 11.sp, color = TextSecondary)
                            }
                        }

                        Text(
                            text = "${"%,.2f".format(Locale.US, slice.value)} ${settings.currency}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = slice.color
                        )
                    }
                }
            }

            // Overdue Debt Quick Alert Card
            if (totalOverdueAmount > 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RedDebtLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(RedDebt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.HourglassBottom, contentDescription = null, tint = CardWhite, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("ديون متأخرة تجاوزت موعد الاستحقاق!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RedDebt)
                                    Text("يوجد ${overdueDebts.size} عميل تأخروا عن السداد بإجمالي ${"%,.2f".format(Locale.US, totalOverdueAmount)} ${settings.currency}", fontSize = 11.sp, color = PrimaryNavy)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom Animated Canvas Donut / Pie Chart with Interactive Slice Tap
 */
@Composable
fun InteractiveDonutChart(
    slices: List<PieSliceData>,
    currency: String,
    selectedSliceIndex: Int?,
    onSliceSelected: (Int?) -> Unit
) {
    val total = remember(slices) { slices.sumOf { it.value } }
    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(slices) {
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = Modifier
            .size(240.dp)
            .testTag("donut_chart_canvas"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slices, total) {
                    detectTapGestures { offset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        if (angle < 0) angle += 360f

                        var currentStart = 0f
                        var tappedIndex: Int? = null
                        for (i in slices.indices) {
                            val sweep = if (total > 0) (slices[i].value / total * 360f).toFloat() else 0f
                            if (angle in currentStart..(currentStart + sweep)) {
                                tappedIndex = i
                                break
                            }
                            currentStart += sweep
                        }
                        onSliceSelected(tappedIndex)
                    }
                }
        ) {
            val strokeWidth = 36.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            var startAngle = -90f

            slices.forEachIndexed { index, slice ->
                val sweepAngle = if (total > 0) {
                    (slice.value / total * 360f * animationProgress.value).toFloat()
                } else 0f

                val isSelected = selectedSliceIndex == index
                val actualStrokeWidth = if (isSelected) strokeWidth * 1.25f else strokeWidth

                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = actualStrokeWidth, cap = StrokeCap.Butt)
                )

                startAngle += sweepAngle
            }
        }

        // Center Content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 30.dp)
        ) {
            if (selectedSliceIndex != null && selectedSliceIndex in slices.indices) {
                val selected = slices[selectedSliceIndex]
                val pct = if (total > 0) (selected.value / total * 100) else 0.0
                Text(
                    text = selected.title.take(16),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${"%.1f".format(Locale.US, pct)}%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = selected.color
                )
                Text(
                    text = "${"%,.0f".format(Locale.US, selected.value)} $currency",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryNavy
                )
            } else {
                Text(
                    text = "إجمالي المحفظة",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "%,.0f".format(Locale.US, total),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PrimaryNavy
                )
                Text(
                    text = currency,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

/**
 * Custom Canvas Bar Chart for Comparative Debtor / Payment Analysis
 */
@Composable
fun InteractiveBarChart(
    customers: List<CustomerWithBalance>,
    currency: String,
    onCustomerClick: (Long) -> Unit
) {
    if (customers.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("لا توجد ديون قائمة لعرضها في الرسم البياني", fontSize = 13.sp, color = TextSecondary)
        }
        return
    }

    val maxVal = remember(customers) { (customers.maxOfOrNull { it.currentBalance } ?: 1.0).coerceAtLeast(1.0) }
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(customers) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bar_chart_container")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val barCount = customers.size
            val availableWidth = size.width
            val barSpacing = 16.dp.toPx()
            val totalSpacing = barSpacing * (barCount + 1)
            val barWidth = ((availableWidth - totalSpacing) / barCount).coerceIn(16.dp.toPx(), 44.dp.toPx())

            // Grid baseline
            drawLine(
                color = TextSecondary.copy(alpha = 0.2f),
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 2.dp.toPx()
            )

            customers.forEachIndexed { index, item ->
                val x = barSpacing + index * (barWidth + barSpacing)
                val barHeight = ((item.currentBalance / maxVal) * (size.height - 20.dp.toPx()) * animProgress.value).toFloat()
                val y = size.height - barHeight

                val barColor = if (item.hasOverdueDebt) RedDebt else SecondaryBlue

                // Draw bar with rounded top corners
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal labels row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            customers.forEach { item ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCustomerClick(item.customer.id) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.customer.name.take(6),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "%,.0f".format(Locale.US, item.currentBalance),
                        fontSize = 9.sp,
                        color = if (item.hasOverdueDebt) RedDebt else TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
