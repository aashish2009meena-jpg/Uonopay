package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PulsePayRepository
import com.example.data.TeamMember
import com.example.ui.components.GeometricEmeraldCard
import com.example.ui.components.formatInr
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.EmeraldBorder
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

@Composable
fun TeamScreen(
    userCode: String,
    members: List<TeamMember>,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inviteCode = "PP-$userCode"
    var selectedTier by remember { mutableStateOf("ALL") } // "ALL", "A", "B"
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    val levelAMembers = remember(members) { members.filter { it.tier == "A" } }
    val levelBMembers = remember(members) { members.filter { it.tier == "B" } }
    val levelAEarned = remember(levelAMembers) { levelAMembers.sumOf { it.commissionEarned } }
    val levelBEarned = remember(levelBMembers) { levelBMembers.sumOf { it.commissionEarned } }
    val totalEarned = levelAEarned + levelBEarned

    val filteredMembers = remember(members, selectedTier) {
        when (selectedTier) {
            "A" -> levelAMembers
            "B" -> levelBMembers
            else -> members
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        // Transparent top bar over mint wash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 4.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("team_screen_back"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = "Referral & Team",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                ),
                color = EmeraldPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Invite Code Card
            item {
                GeometricEmeraldCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Your Referral Code",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.92f),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = inviteCode,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                ),
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = { onCopyCode(inviteCode) },
                                    shape = RoundedCornerShape(50.dp),
                                    color = Color.White,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy invite code",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Copy",
                                            color = EmeraldPrimary,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onShareCode(inviteCode) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(GoldAction),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share referral code",
                                        tint = OnGold,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }

                        // Level A / Level B commission rate pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Level A (Direct)", color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp)
                                    Text(
                                        "${PulsePayRepository.REFERRAL_LEVEL_A_PERCENT}% Commission",
                                        color = GoldAction,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Level B (Sub-team)", color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp)
                                    Text(
                                        "${PulsePayRepository.REFERRAL_LEVEL_B_PERCENT}% Commission",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Team Stats Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TeamStatBox(
                        label = "Level A",
                        count = "${levelAMembers.size}",
                        sub = formatInr(levelAEarned, 2),
                        modifier = Modifier.weight(1f),
                    )
                    TeamStatBox(
                        label = "Level B",
                        count = "${levelBMembers.size}",
                        sub = formatInr(levelBEarned, 2),
                        modifier = Modifier.weight(1f),
                    )
                    TeamStatBox(
                        label = "Total Bonus",
                        count = formatInr(totalEarned, 2),
                        sub = "${members.size} members",
                        highlight = true,
                        modifier = Modifier.weight(1.15f),
                    )
                }
            }

            // Tier filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50.dp))
                        .background(EmeraldSoftBg)
                        .border(1.dp, EmeraldBorder, RoundedCornerShape(50.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "ALL" to "All (${members.size})",
                        "A" to "Level A (1%)",
                        "B" to "Level B (0.5%)",
                    ).forEach { (key, label) ->
                        val active = selectedTier == key
                        Surface(
                            onClick = { selectedTier = key },
                            shape = RoundedCornerShape(50.dp),
                            color = if (active) Color.White else Color.Transparent,
                            shadowElevation = if (active) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("team_filter_$key"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (active) EmeraldPrimary else EmeraldDark,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            if (filteredMembers.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldSoftBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = "No team members yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Share your code $inviteCode during registration to earn 1% on Level A and 0.5% on Level B orders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            OutlinedButton(
                                onClick = { onShareCode(inviteCode) },
                                shape = RoundedCornerShape(50.dp),
                                border = BorderStroke(1.5.dp, EmeraldPrimary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimary),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Invite Code", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filteredMembers, key = { it.id }) { member ->
                    val isLevelA = member.tier == "A"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isLevelA) EmeraldSoftBg else GoldSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (isLevelA) EmeraldPrimary else OnGold,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = member.memberUsername,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = if (isLevelA) EmeraldSoftBg else GoldSoft,
                                    ) {
                                        Text(
                                            text = if (isLevelA) "Level A • 1%" else "Level B • 0.5%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isLevelA) EmeraldPrimary else OnGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "UID: ${member.memberUid} • Joined ${dateFmt.format(Date(member.joinedAtMillis))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "+${formatInr(member.commissionEarned, 2)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamStatBox(
    label: String,
    count: String,
    sub: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) EmeraldTintCard else Color.White,
        border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) EmeraldPrimary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldPrimary,
                maxLines = 1,
            )
        }
    }
}
