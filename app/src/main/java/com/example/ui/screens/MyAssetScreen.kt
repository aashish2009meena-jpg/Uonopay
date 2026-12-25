package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.components.formatInr
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.AzureSoft
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldTintCard
import com.example.ui.theme.GoldAction
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.PurpleIconTint
import com.example.ui.theme.PurpleSoft

@Composable
fun MyAssetScreen(
    profile: WalletProfile,
    onWalletClick: () -> Unit,
    onIntegralClick: () -> Unit,
    onServiceClick: () -> Unit,
    onMessageClick: () -> Unit,
    onPinClick: () -> Unit,
    onTutorialClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.title_my_asset),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        // Top asset summary card (Deposit / Withdraw / Commission)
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
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AssetMiniCard(
                            label = stringResource(R.string.deposit),
                            value = formatInr(profile.totalDeposit, 0),
                            icon = Icons.Rounded.CreditCard,
                            iconBg = AzureSoft,
                            iconTint = AzureBlue,
                            modifier = Modifier.weight(1f),
                        )
                        AssetMiniCard(
                            label = stringResource(R.string.withdraw),
                            value = formatInr(profile.totalWithdrawal, 0),
                            icon = Icons.Rounded.Payments,
                            iconBg = PurpleSoft,
                            iconTint = PurpleIconTint,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AssetMiniCard(
                            label = stringResource(R.string.commission),
                            value = formatInr(profile.totalCommission, 2),
                            icon = Icons.Rounded.Autorenew,
                            iconBg = GoldSoft,
                            iconTint = Color(0xFFD9A61A),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // 3x2 Menu Grid Card (Wallet, Integral, Service, Message, Pin, Tutorial + v1.0.6)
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
                        .padding(horizontal = 12.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        MenuGridTile(
                            label = stringResource(R.string.menu_wallet),
                            icon = Icons.Outlined.AccountBalanceWallet,
                            testTag = "menu_wallet",
                            onClick = onWalletClick,
                            modifier = Modifier.weight(1f),
                        )
                        MenuGridTile(
                            label = stringResource(R.string.menu_integral),
                            icon = Icons.Outlined.MonetizationOn,
                            testTag = "menu_integral",
                            onClick = onIntegralClick,
                            modifier = Modifier.weight(1f),
                        )
                        MenuGridTile(
                            label = stringResource(R.string.menu_service),
                            icon = Icons.Outlined.HeadsetMic,
                            testTag = "menu_service",
                            onClick = onServiceClick,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        MenuGridTile(
                            label = stringResource(R.string.menu_message),
                            icon = Icons.Outlined.ChatBubbleOutline,
                            testTag = "menu_message",
                            onClick = onMessageClick,
                            modifier = Modifier.weight(1f),
                        )
                        MenuGridTile(
                            label = stringResource(R.string.menu_pin),
                            icon = Icons.Outlined.VerifiedUser,
                            showDot = profile.securityPinSet,
                            testTag = "menu_pin",
                            onClick = onPinClick,
                            modifier = Modifier.weight(1f),
                        )
                        MenuGridTile(
                            label = stringResource(R.string.menu_tutorial),
                            icon = Icons.Outlined.MenuBook,
                            testTag = "menu_tutorial",
                            onClick = onTutorialClick,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = stringResource(R.string.app_version),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = EmeraldPrimary.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(end = 10.dp),
                    )
                }
            }
        }

        // Full-width emerald Logout button
        item {
            Button(
                onClick = onLogoutClick,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(52.dp)
                    .testTag("logout_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_logout),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun AssetMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldTintCard)
            .border(1.dp, EmeraldBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MenuGridTile(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(EmeraldSoftBg)
                    .border(1.dp, EmeraldBorder, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            if (showDot) {
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(GoldAction),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
        )
    }
}
