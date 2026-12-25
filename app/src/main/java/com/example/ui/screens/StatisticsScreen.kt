package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WalletProfile
import com.example.ui.components.SupportFloatingBadge
import com.example.ui.components.formatInr
import com.example.ui.components.formatNumber
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldTintCard
import com.example.ui.theme.GoldAction
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.OnGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatisticsScreen(
    profile: WalletProfile,
    onRefreshRate: () -> Unit,
    onToggleSelling: () -> Unit,
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayLabel = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
    val estimatedIncome = profile.inProcessAmount * (profile.commissionRatePercent / 100.0)

    val buttonColor by animateColorAsState(
        targetValue = if (profile.isSellingActive) EmeraldPrimary else GoldAction,
        label = "selling_button_color",
    )
    val buttonTextColor = if (profile.isSellingActive) Color.White else OnGold

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.title_statistics),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                        ),
                        color = EmeraldPrimary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            // Main combined white statistics card matching screenshot
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SectionHeading(
                            title = "Statistics",
                            subtitle = "($todayLabel)",
                        )

                        // 2x2 Summary Metrics Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StatIconTile(
                                label = "Balance",
                                value = formatInr(profile.balance, 2),
                                icon = Icons.Rounded.CreditCard,
                                iconBg = AzureBlue,
                                modifier = Modifier.weight(1f),
                            )
                            StatIconTile(
                                label = "Sell",
                                value = formatInr(profile.todaySell, 2),
                                icon = Icons.Rounded.SwapHoriz,
                                iconBg = GoldAction,
                                iconTint = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StatIconTile(
                                label = stringResource(R.string.deposit),
                                value = formatInr(profile.todayDeposit, 2),
                                icon = Icons.Rounded.MonetizationOn,
                                iconBg = EmeraldPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            StatIconTile(
                                label = stringResource(R.string.commission),
                                value = formatInr(profile.todayCommission, 2),
                                icon = Icons.Rounded.Autorenew,
                                iconBg = CoralAlert,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        SectionHeading(title = stringResource(R.string.section_payment))

                        // Exchange rate highlight bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldSoftBg)
                                .border(1.dp, EmeraldBorder, RoundedCornerShape(12.dp))
                                .clickable { onRefreshRate() }
                                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("exchange_rate_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.exchange_rate_label),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                ),
                                color = EmeraldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = formatNumber(profile.usdtRate, if (profile.usdtRate % 1.0 == 0.0) 0 else 2),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = EmeraldPrimary,
                            )
                            IconButton(
                                onClick = onRefreshRate,
                                modifier = Modifier.testTag("refresh_rate_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh rate",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // 2x2 Payment Process Metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MiniProcessTile(
                                label = stringResource(R.string.in_process_amount),
                                value = formatInr(profile.inProcessAmount, 2),
                                modifier = Modifier.weight(1f),
                            )
                            MiniProcessTile(
                                label = stringResource(R.string.in_process_orders),
                                value = "${profile.inProcessOrders}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MiniProcessTile(
                                label = stringResource(R.string.commission_rate),
                                value = "${formatNumber(profile.commissionRatePercent, 2)} %",
                                modifier = Modifier.weight(1f),
                            )
                            MiniProcessTile(
                                label = stringResource(R.string.estimated_income),
                                value = formatInr(estimatedIncome, 2),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Big Pill CTA Button (Closed Selling / Selling Active)
            item {
                Button(
                    onClick = onToggleSelling,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonColor,
                        contentColor = buttonTextColor,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(54.dp)
                        .testTag("toggle_selling_button"),
                ) {
                    Text(
                        text = if (profile.isSellingActive) {
                            stringResource(R.string.selling_active)
                        } else {
                            stringResource(R.string.closed_selling)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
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
}

@Composable
private fun SectionHeading(
    title: String,
    subtitle: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(EmeraldPrimary),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatIconTile(
    label: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldTintCard)
            .border(1.dp, EmeraldBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun MiniProcessTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldTintCard)
            .border(1.dp, EmeraldBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(EmeraldSoftBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}
