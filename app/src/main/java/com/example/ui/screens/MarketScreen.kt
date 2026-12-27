package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MarketOrder
import com.example.data.PendingSettlement
import com.example.ui.OrderSort
import com.example.ui.components.SupportFloatingBadge
import com.example.ui.components.WalletProviderLogo
import com.example.ui.components.formatInr
import com.example.ui.components.formatNumber
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.AzureBright
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldTintCard
import com.example.ui.theme.GoldAction
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.OnGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MARKET_LEVELS = listOf("L1", "L2", "L3", "L4", "L5", "L6", "L7")

@Composable
fun MarketScreen(
    orders: List<MarketOrder>,
    selectedLevel: String,
    selectedType: String,
    selectedSort: OrderSort,
    searchQuery: String,
    isRefreshing: Boolean,
    orderHistory: List<PendingSettlement> = emptyList(),
    nowMillis: Long = System.currentTimeMillis(),
    pendingCount: Int = 0,
    nextSettlementSeconds: Int = 0,
    onSelectLevel: (String) -> Unit,
    onSelectType: (String) -> Unit,
    onSelectSort: (OrderSort) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onClaimOrder: (MarketOrder) -> Unit,
    onOpenHistoryOrder: (PendingSettlement) -> Unit = {},
    onLockHistoryOrder: (PendingSettlement) -> Unit = {},
    onCancelHistoryOrder: (PendingSettlement) -> Unit = {},
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var historyStatusFilter by remember { mutableStateOf("ALL") }
    var confirmCancelHistoryItem by remember { mutableStateOf<PendingSettlement?>(null) }

    val isHistoryTab = selectedType == "HISTORY"

    val filteredOrders = remember(orders, selectedLevel, selectedSort, searchQuery) {
        val base = orders.filter { order ->
            order.level == selectedLevel &&
                order.type == "BUY" &&
                order.quantity > 0 &&
                (searchQuery.isBlank() ||
                    formatNumber(order.amount, 1).contains(searchQuery.trim(), ignoreCase = true) ||
                    formatNumber(order.reward, 2).contains(searchQuery.trim(), ignoreCase = true))
        }
        when (selectedSort) {
            OrderSort.RECOMMENDED -> base.sortedBy { it.sortOrder }
            OrderSort.LOW_TO_HIGH -> base.sortedBy { it.amount }
            OrderSort.HIGH_TO_LOW -> base.sortedByDescending { it.amount }
            OrderSort.HIGHEST_REWARD -> base.sortedByDescending { it.reward }
        }
    }

    val tierRangeLabel = when (selectedLevel) {
        "L1" -> "₹1 – ₹500"
        "L2" -> "₹500 – ₹1,000"
        "L3" -> "₹1,000 – ₹2,000"
        "L4" -> "₹2,000 – ₹3,000"
        "L5" -> "₹3,000 – ₹5,000"
        "L6" -> "₹5,000 – ₹8,000"
        else -> "₹8,000 – ₹12,000"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EmeraldPrimary),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact emerald header matching screenshot style
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EmeraldPrimary, EmeraldBright, EmeraldDark),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 450f),
                        )
                    ),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = GoldAction.copy(alpha = 0.28f),
                        radius = size.height * 0.65f,
                        center = Offset(size.width * 0.92f, size.height * 0.14f),
                    )
                    drawCircle(
                        color = AzureBright.copy(alpha = 0.26f),
                        radius = size.height * 0.62f,
                        center = Offset(size.width * 0.96f, size.height * 0.92f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = size.height * 0.55f,
                        center = Offset(size.width * 0.06f, size.height * 0.95f),
                    )
                }

                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    // L1-L7 pills + search toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MARKET_LEVELS.forEach { level ->
                                val active = level == selectedLevel
                                val chipBg by animateColorAsState(
                                    targetValue = if (active) Color.White else Color.White.copy(alpha = 0.20f),
                                    label = "level_chip_bg",
                                )
                                Box(
                                    modifier = Modifier
                                        .clickable { onSelectLevel(level) }
                                        .padding(vertical = 6.dp)
                                        .testTag("level_chip_$level"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(50.dp))
                                            .background(chipBg)
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = level,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                            ),
                                            color = if (active) EmeraldPrimary else Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) onSearchChange("")
                            },
                            modifier = Modifier.testTag("market_search_toggle"),
                        ) {
                            Icon(
                                imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.FindInPage,
                                contentDescription = stringResource(R.string.cd_search_orders),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSearch,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Filter by amount or reward...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White.copy(alpha = 0.94f),
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("market_search_input"),
                        )
                    }

                    // Sort dropdown + Refresh row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box {
                            Surface(
                                onClick = { showSortMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("market_sort_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = selectedSort.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = Color.White,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                OrderSort.entries.forEach { sort ->
                                    DropdownMenuItem(
                                        text = { Text(sort.label) },
                                        onClick = {
                                            onSelectSort(sort)
                                            showSortMenu = false
                                        },
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onRefresh,
                            enabled = !isRefreshing,
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.20f),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("market_refresh_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.refresh),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.refresh),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // Airy rounded soft-mint sheet below compact emerald header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(softScreenMintBrush()),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Buy RP / Order History segmented toggle on soft mint pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(EmeraldSoftBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            Triple("BUY", stringResource(R.string.buy_rp), Icons.Rounded.ShoppingBag),
                            Triple("HISTORY", stringResource(R.string.order_history), Icons.Rounded.History),
                        ).forEach { (key, label, icon) ->
                            val active = selectedType == key
                            val tabBg by animateColorAsState(
                                targetValue = if (active) Color.White else Color.Transparent,
                                label = "order_type_bg",
                            )
                            Surface(
                                onClick = { onSelectType(key) },
                                shape = RoundedCornerShape(50.dp),
                                color = tabBg,
                                shadowElevation = if (active) 1.5.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("order_type_$key"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (active) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (active) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    // Range / History header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isHistoryTab) {
                                "Order History • ${orderHistory.size} order(s)"
                            } else {
                                "$selectedLevel Range • $tierRangeLabel"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = EmeraldSoftBg,
                        ) {
                            Text(
                                text = "5.2% Reward",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (isHistoryTab) {
                        val pendingCountAll = remember(orderHistory) {
                            orderHistory.count { it.status == "SETTLING" }
                        }
                        val successCountAll = remember(orderHistory) {
                            orderHistory.count { it.status == "COMPLETED" }
                        }
                        val cancelledCountAll = remember(orderHistory) {
                            orderHistory.count { it.status == "CANCELLED" }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "ALL" to "All (${orderHistory.size})",
                                "PENDING" to "Pending ($pendingCountAll)",
                                "SUCCESS" to "Success ($successCountAll)",
                                "CANCELLED" to "Cancelled ($cancelledCountAll)",
                            ).forEach { (key, label) ->
                                val selected = historyStatusFilter == key
                                Surface(
                                    onClick = { historyStatusFilter = key },
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (selected) EmeraldPrimary else Color.White,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) EmeraldPrimary else EmeraldBorder,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("history_filter_$key"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        val filteredHistory = remember(orderHistory, searchQuery, historyStatusFilter) {
                            val byStatus = when (historyStatusFilter) {
                                "PENDING" -> orderHistory.filter { it.status == "SETTLING" }
                                "SUCCESS" -> orderHistory.filter { it.status == "COMPLETED" }
                                "CANCELLED" -> orderHistory.filter { it.status == "CANCELLED" }
                                else -> orderHistory
                            }
                            val q = searchQuery.trim()
                            if (q.isBlank()) byStatus
                            else byStatus.filter {
                                it.orderRefId.contains(q, ignoreCase = true) ||
                                    it.beneficiaryName.contains(q, ignoreCase = true) ||
                                    it.utrNumber.contains(q, ignoreCase = true) ||
                                    it.walletProvider.contains(q, ignoreCase = true) ||
                                    it.status.contains(q, ignoreCase = true)
                            }
                        }
                        if (filteredHistory.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = EmeraldPrimary.copy(alpha = 0.5f),
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        text = if (orderHistory.isEmpty()) "No order history yet" else "No $historyStatusFilter orders",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Orders you tap, lock, cancel, or complete appear here with live status.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("order_history_list"),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                itemsIndexed(filteredHistory, key = { idx, item -> item.id.ifBlank { "hist_$idx" } }) { _, item ->
                                    OrderHistoryCard(
                                        item = item,
                                        nowMillis = nowMillis,
                                        onOpenOrder = { onOpenHistoryOrder(item) },
                                        onLockOrder = { onLockHistoryOrder(item) },
                                        onCancelOrder = { confirmCancelHistoryItem = item },
                                    )
                                }
                            }
                        }
                    } else if (filteredOrders.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "No matching $selectedLevel orders",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = "Tap Refresh to load available orders.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            itemsIndexed(filteredOrders, key = { _, o -> o.id }) { _, order ->
                                Surface(
                                    shape = RoundedCornerShape(15.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.7f)),
                                    shadowElevation = 1.2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    MarketOrderRow(
                                        order = order,
                                        onAction = { onClaimOrder(order) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SupportFloatingBadge(
            tint = EmeraldPrimary,
            onClick = onSupportClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 18.dp),
        )
    }

    val pendingCancel = confirmCancelHistoryItem
    if (pendingCancel != null) {
        AlertDialog(
            onDismissRequest = { confirmCancelHistoryItem = null },
            title = {
                Text(
                    text = "Cancel Order?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to cancel order ${pendingCancel.orderRefId}? Its status will change to Cancelled in History.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmCancelHistoryItem = null
                        onCancelHistoryOrder(pendingCancel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
                    modifier = Modifier.testTag("confirm_cancel_history_order"),
                ) {
                    Text("Yes, Cancel", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancelHistoryItem = null }) {
                    Text("Keep Order")
                }
            },
        )
    }
}

@Composable
private fun MarketOrderRow(
    order: MarketOrder,
    onAction: () -> Unit,
) {
    val finalTotal = order.amount + order.reward
    val actionLabel = stringResource(R.string.receive)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAction() }
            .padding(start = 14.dp, end = 12.dp, top = 11.dp, bottom = 11.dp)
            .testTag("market_order_${order.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Order: ₹${formatNumber(order.amount, if (order.amount % 1.0 == 0.0) 0 else 1)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = EmeraldSoftBg,
                ) {
                    Text(
                        text = "Qty ${order.quantity}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
                        color = EmeraldDark,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = EmeraldPrimary, fontWeight = FontWeight.Bold)) {
                        append("Reward +₹${formatNumber(order.reward, 2)}")
                    }
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                        append("  •  Final: ")
                    }
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)) {
                        append("₹${formatNumber(finalTotal, 2)}")
                    }
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .height(48.dp)
                .clickable { onAction() }
                .testTag("claim_order_${order.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = EmeraldPrimary,
                contentColor = Color.White,
                modifier = Modifier.height(38.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(
    item: PendingSettlement,
    nowMillis: Long,
    onOpenOrder: () -> Unit,
    onLockOrder: () -> Unit,
    onCancelOrder: () -> Unit,
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    val remainingSec = ((item.unlockAtMillis - nowMillis) / 1000L).toInt().coerceAtLeast(0)
    val clock = String.format(Locale.US, "%02d:%02d", remainingSec / 60, remainingSec % 60)
    val isUnsubmittedPending = item.status == "SETTLING" && item.utrNumber.isBlank()
    val isSubmittedSettling = item.status == "SETTLING" && item.utrNumber.isNotBlank()

    val statusBg: Color
    val statusFg: Color
    val statusLabel: String
    val statusIcon = when {
        item.status == "COMPLETED" -> {
            statusBg = EmeraldSoftBg
            statusFg = EmeraldPrimary
            statusLabel = "SUCCESS"
            Icons.Rounded.CheckCircle
        }
        item.status == "CANCELLED" -> {
            statusBg = CoralSoft
            statusFg = CoralAlert
            statusLabel = "CANCELLED"
            Icons.Rounded.Close
        }
        isSubmittedSettling -> {
            statusBg = GoldSoft
            statusFg = OnGold
            statusLabel = "PENDING • $clock"
            Icons.Rounded.Schedule
        }
        item.stage == "LOCKED" -> {
            statusBg = GoldSoft
            statusFg = OnGold
            statusLabel = "PENDING • LOCKED"
            Icons.Rounded.Lock
        }
        else -> {
            statusBg = GoldSoft
            statusFg = OnGold
            statusLabel = "PENDING"
            Icons.Rounded.Schedule
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.75f)),
        shadowElevation = 1.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isUnsubmittedPending) {
                    Modifier.clickable { onOpenOrder() }
                } else {
                    Modifier
                }
            )
            .testTag("history_order_${item.orderRefId}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    WalletProviderLogo(
                        provider = item.walletProvider.ifBlank { "PhonePe" },
                        size = 34.dp,
                    )
                    Column {
                        Text(
                            text = "${item.orderLevel} • ${item.walletProvider.ifBlank { "Select Wallet" }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "ID: ${item.orderRefId.ifBlank { item.id.take(10) }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = statusBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusFg,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldTintCard)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Order Amount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatInr(item.amount, 2),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Reward (5.2%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "+${formatInr(item.reward, 2)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (item.beneficiaryName.isNotBlank()) {
                        Text(
                            text = "Beneficiary: ${item.beneficiaryName}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                    }
                    if (item.utrNumber.isNotBlank()) {
                        Text(
                            text = "UTR: ${item.utrNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    } else if (isUnsubmittedPending) {
                        Text(
                            text = "Tap to reopen • Lock or Cancel order",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = EmeraldPrimary,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = dateFmt.format(Date(item.createdAtMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isUnsubmittedPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onLockOrder,
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("history_lock_${item.orderRefId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (item.stage == "LOCKED") "Resume Lock" else "Lock Order",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    OutlinedButton(
                        onClick = onCancelOrder,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.2.dp, CoralAlert.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("history_cancel_${item.orderRefId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cancel",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
