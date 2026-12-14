package com.example.kelyra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.data.model.User
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.ui.theme.*

@Composable
fun MysticalHeader(
    user: User?,
    tagline: String,
    unreadNotifCount: Int,
    onNotifClick: () -> Unit,
    onLangClick: () -> Unit,
    onWalletClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = user?.language ?: "id"

    Surface(
        color = MysticalDarkBg,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Logo & Tagline Branding
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = com.example.kelyra.R.drawable.kelyra_mascot_icon),
                        contentDescription = "Kelyra Official Logo",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.2.dp, KelyraGoldenYellow, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "kelyra",
                                style = MaterialTheme.typography.headlineSmall,
                                color = KelyraWarmCream,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(KelyraPlumPurple)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "OFFICIAL",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KelyraGoldenYellow,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                        Text(
                            text = tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                // Controls: Lang, Notif, Wallet
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Language Switcher / Menu Trigger
                    val langOption = KelyraStrings.getLanguageOption(lang)
                    IconButton(
                        onClick = onLangClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MysticalSurface)
                            .border(1.dp, MysticGoldAccent.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Text(
                            text = langOption.flag,
                            fontSize = 16.sp
                        )
                    }

                    // Notification Bell with Badge
                    Box {
                        IconButton(
                            onClick = onNotifClick,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticalSurface)
                                .border(1.dp, MysticalCardBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Wangsit",
                                tint = TextCream,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (unreadNotifCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(MysticCoral),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$unreadNotifCount",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Ticket & Crystal Pill
                    if (user != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MysticalSurfaceLight, MysticalSurface)
                                    )
                                )
                                .border(1.dp, MysticalCardBorder, RoundedCornerShape(20.dp))
                                .clickable { onWalletClick() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Tickets
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ConfirmationNumber,
                                    contentDescription = "Tiket",
                                    tint = MysticGoldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${user.tickets}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextCream
                                )
                            }

                            Divider(
                                color = TextMuted.copy(alpha = 0.3f),
                                modifier = Modifier
                                    .height(12.dp)
                                    .width(1.dp)
                            )

                            // Crystals
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Diamond,
                                    contentDescription = "Kristal",
                                    tint = MysticPurpleLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${user.crystals}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextCream
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
