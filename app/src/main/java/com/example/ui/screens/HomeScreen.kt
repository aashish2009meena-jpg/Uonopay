package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.WalletProfile
import com.example.ui.components.GeometricEmeraldCard
import com.example.ui.components.SupportFloatingBadge
import com.example.ui.components.formatInr
import com.example.ui.components.formatNumber
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldTintCard
import com.example.ui.theme.HomeActionTileBg
import com.example.ui.theme.IndigoBannerEnd
import com.example.ui.theme.IndigoBannerStart
import com.example.ui.theme.OutlineSubtle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    profile: WalletProfile,
    activeTaskCount: Int,
    onCopyId: (String) -> Unit,
    onNotificationsClick: () -> Unit,
    onBalanceDetailClick: () -> Unit,
    onDepositClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onUsdtClick: () -> Unit,
    onTasksClick: () -> Unit,
    onTeamClick: () -> Unit,
    onOrderClick: () -> Unit,
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_new_year_banner) else null
    val previewRewards = if (LocalInspectionMode.current) painterResource(R.drawable.img_rewards_banner) else null
    val previewAvatar = if (LocalInspectionMode.current) painterResource(R.drawable.img_avatar_user) else null

    val banners = listOf(
        Triple("New Year Event", "10% commission reward on Level 1–7 orders", "Open Orders"),
        Triple("Refer & Earn", "Earn 1% Level A & 0.5% Level B bonus", "View Team"),
    )
    val pagerState = rememberPagerState(pageCount = { banners.size })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Header Profile Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = R.drawable.img_avatar_user,
                        contentDescription = stringResource(R.string.cd_avatar),
                        placeholder = previewAvatar,
                        error = previewAvatar,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(2.dp, EmeraldBorder, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = profile.username,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "ID: ${profile.userCode}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onCopyId(profile.userCode) }
                                    .testTag("copy_id_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldSoftBg)
                                        .border(1.dp, EmeraldBorder, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_id),
                                        tint = EmeraldDark,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("notifications_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EmeraldSoftBg)
                                .border(1.dp, EmeraldBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = stringResource(R.string.cd_notifications),
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            if (activeTaskCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CoralAlert)
                                        .align(Alignment.TopEnd),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Hero Banner Carousel
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(20.dp)),
                    ) { page ->
                        val (title, subtitle, cta) = banners[page]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(IndigoBannerStart, IndigoBannerEnd)
                                    )
                                )
                                .clickable {
                                    if (page == 0) onOrderClick() else onTeamClick()
                                }
                                .testTag("hero_banner_$page"),
                        ) {
                            AsyncImage(
                                model = if (page == 0) R.drawable.img_new_year_banner else R.drawable.img_hero_promo,
                                contentDescription = null,
                                placeholder = previewHero,
                                error = previewHero,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xD9421800),
                                                Color(0x736B2B00),
                                                Color.Transparent,
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                                    .fillMaxWidth(0.72f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = Color(0xFFFFC107).copy(alpha = 0.28f),
                                ) {
                                    Text(
                                        text = if (page == 0) "NEW YEAR • 10%" else "TEAM REWARDS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = Color(0xFFFFE082),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 2,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = Color(0xFFFFC107),
                                ) {
                                    Text(
                                        text = cta,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color(0xFF472300),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Pager dots overlapping softly at the bottom edge
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(banners.size) { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (isSelected) 18.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) EmeraldPrimary else EmeraldBorder
                                    ),
                            )
                        }
                    }
                }
            }

            // 3. Available Balance Card (matching screenshot emerald geometric motif)
            item {
                GeometricEmeraldCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .testTag("balance_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.TopStart),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.available_balance),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = Color.White.copy(alpha = 0.96f),
                            )
                            Text(
                                text = formatInr(profile.balance, 2),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }

                        Surface(
                            onClick = onBalanceDetailClick,
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .height(48.dp)
                                .testTag("balance_detail_button"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 26.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.detail),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Deposit / Withdrawal Split Card
            item {
                GeometricEmeraldCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp)
                        .testTag("deposit_withdraw_card"),
                    cornerRadius = 18,
                    invertedCircles = true,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDepositClick() }
                                .padding(vertical = 6.dp)
                                .testTag("home_deposit_button"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = Color(0xFFFFF59D),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = stringResource(R.string.deposit),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = formatInr(profile.totalDeposit, 0),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(46.dp)
                                .background(Color.White.copy(alpha = 0.45f)),
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onWithdrawClick() }
                                .padding(vertical = 6.dp)
                                .testTag("home_withdraw_button"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = Color(0xFFFFCCBC),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = stringResource(R.string.withdrawal),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = formatInr(profile.totalWithdrawal, 0),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // 5. Quick Actions Row (USDT / Task / Team / Order)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    QuickActionTile(
                        label = stringResource(R.string.usdt),
                        icon = Icons.Outlined.CurrencyExchange,
                        badgeText = "${formatNumber(profile.usdtRate, 0)}INR",
                        testTag = "quick_usdt",
                        onClick = onUsdtClick,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = stringResource(R.string.task),
                        icon = Icons.Outlined.FormatListBulleted,
                        badgeText = if (activeTaskCount > 0) "$activeTaskCount" else null,
                        testTag = "quick_task",
                        onClick = onTasksClick,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = stringResource(R.string.team),
                        icon = Icons.Outlined.PersonAdd,
                        testTag = "quick_team",
                        onClick = onTeamClick,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = stringResource(R.string.order),
                        icon = Icons.Outlined.Assignment,
                        testTag = "quick_order",
                        onClick = onOrderClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 6. Newcomer Rewards Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFB300), Color(0xFFEF6C00))
                            )
                        )
                        .clickable { onTasksClick() }
                        .testTag("newcomer_rewards_card"),
                ) {
                    AsyncImage(
                        model = R.drawable.img_rewards_banner,
                        contentDescription = null,
                        placeholder = previewRewards,
                        error = previewRewards,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xD9D84315),
                                        Color(0x66EF6C00),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth(0.68f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.newcomer_rewards),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = Color.White,
                            )
                            Text(
                                text = if (activeTaskCount > 0) stringResource(R.string.in_progress) else "All claimed!",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.newcomer_subtitle),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White.copy(alpha = 0.24f),
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Text(
                                text = stringResource(R.string.multi_day_task),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        Surface(
                            onClick = onTasksClick,
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .height(48.dp)
                                .testTag("rewards_view_details_button"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.view_details),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = AzureBlue,
                                    maxLines = 1,
                                    softWrap = false,
                                )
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
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(HomeActionTileBg)
                    .border(1.dp, EmeraldBorder, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = EmeraldPrimary,
                    modifier = Modifier.offset(x = 8.dp, y = (-2).dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
        )
    }
}
