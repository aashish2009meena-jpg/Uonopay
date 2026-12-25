package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppTab
import com.example.ui.theme.AzureBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.BottomBarBg
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.GoldAction
import com.example.ui.theme.InactiveNavGreen
import com.example.ui.theme.MarketOrange
import com.example.ui.theme.NeutralBg
import com.example.ui.theme.OnGold
import com.example.ui.theme.ScreenBgMidMint
import com.example.ui.theme.ScreenBgTopMint
import java.util.Locale

fun softScreenMintBrush(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to ScreenBgTopMint,
        0.30f to ScreenBgMidMint,
        0.70f to NeutralBg,
        1.0f to ScreenBgMidMint,
    ),
)

fun formatInr(amount: Double, decimals: Int = 2): String {
    return if (decimals == 0) {
        String.format(Locale.US, "₹ %.0f", amount)
    } else {
        String.format(Locale.US, "₹ %.2f", amount)
    }
}

fun formatNumber(amount: Double, decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", amount)

/**
 * Emerald card decorated with geometric yellow & sky-blue circles
 * echoing the visual signature from the reference screenshots.
 */
@Composable
fun GeometricEmeraldCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 20,
    invertedCircles: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(EmeraldPrimary, EmeraldBright, EmeraldDark),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 400f),
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (!invertedCircles) {
                drawCircle(
                    color = GoldAction.copy(alpha = 0.85f),
                    radius = size.height * 0.62f,
                    center = Offset(size.width * 0.90f, size.height * 0.14f),
                )
                drawCircle(
                    color = AzureBright.copy(alpha = 0.82f),
                    radius = size.height * 0.64f,
                    center = Offset(size.width * 0.95f, size.height * 0.72f),
                )
                drawCircle(
                    color = Color(0xFF068652).copy(alpha = 0.55f),
                    radius = size.height * 0.42f,
                    center = Offset(size.width * 0.08f, size.height * 1.05f),
                )
            } else {
                drawCircle(
                    color = AzureBright.copy(alpha = 0.80f),
                    radius = size.height * 0.78f,
                    center = Offset(size.width * 0.06f, size.height * 0.28f),
                )
                drawCircle(
                    color = GoldAction.copy(alpha = 0.90f),
                    radius = size.height * 0.72f,
                    center = Offset(size.width * 0.92f, size.height * 0.76f),
                )
            }
        }
        content()
    }
}

/**
 * Custom 5-slot bottom navigation bar with the iconic elevated golden wallet center button.
 * Properly applies WindowInsets.navigationBars so content never clips behind gesture pill / 3-button nav.
 */
@Composable
fun PulsePayBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMarket = selectedTab == AppTab.MARKET

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BottomBarBg)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Soft mint top border line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EmeraldBorder)
                .align(Alignment.TopCenter),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            BottomNavItem(
                label = stringResource(R.string.nav_home),
                icon = if (selectedTab == AppTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                selected = selectedTab == AppTab.HOME,
                testTag = "nav_home",
                onClick = { onSelectTab(AppTab.HOME) },
                modifier = Modifier.weight(1f),
            )
            BottomNavItem(
                label = stringResource(R.string.nav_payment),
                icon = if (selectedTab == AppTab.PAYMENT) Icons.Rounded.CreditCard else Icons.Outlined.CreditCard,
                selected = selectedTab == AppTab.PAYMENT,
                testTag = "nav_payment",
                onClick = { onSelectTab(AppTab.PAYMENT) },
                modifier = Modifier.weight(1f),
            )

            // Center wallet FAB cleanly inset without top clipping
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(if (isMarket) EmeraldPrimary else GoldAction)
                        .border(
                            width = 2.5.dp,
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = { onSelectTab(AppTab.MARKET) },
                        )
                        .testTag("nav_market_fab"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = stringResource(R.string.nav_market),
                        tint = if (isMarket) Color.White else OnGold,
                        modifier = Modifier.size(27.dp),
                    )
                }
            }

            BottomNavItem(
                label = stringResource(R.string.nav_statistics),
                icon = if (selectedTab == AppTab.STATISTICS) Icons.Rounded.Groups else Icons.Outlined.Groups,
                selected = selectedTab == AppTab.STATISTICS,
                testTag = "nav_statistics",
                onClick = { onSelectTab(AppTab.STATISTICS) },
                modifier = Modifier.weight(1f),
            )
            BottomNavItem(
                label = stringResource(R.string.nav_my),
                icon = if (selectedTab == AppTab.MY) Icons.Rounded.SentimentSatisfiedAlt else Icons.Outlined.AccountCircle,
                selected = selectedTab == AppTab.MY,
                testTag = "nav_my",
                onClick = { onSelectTab(AppTab.MY) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColor = EmeraldPrimary
    val inactiveColor = InactiveNavGreen
    val contentColor = if (selected) activeColor else inactiveColor

    Column(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
                onClick = onClick,
            )
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(if (selected) EmeraldSoftBg else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(23.dp),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 11.sp,
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SupportFloatingBadge(
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tint,
        shadowElevation = 6.dp,
        modifier = modifier
            .size(52.dp)
            .border(3.dp, Color.White, CircleShape)
            .testTag("support_fab"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.SupportAgent,
                contentDescription = stringResource(R.string.cd_support),
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}


/**
 * Airy soft mint-tinted background fading smoothly into cool off-white (#F4F7FC),
 * echoing the reference screenshots without making the entire screen heavy green.
 */
@Composable
fun ScreenMintBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        content()
    }
}
