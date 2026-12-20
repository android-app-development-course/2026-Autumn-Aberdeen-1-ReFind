package com.refind.app.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.material.icons.outlined.Search
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.refind.app.R
import com.refind.app.ui.str
import com.refind.app.ui.tr
import com.refind.app.data.DemoData
import androidx.compose.animation.core.animateFloat
import com.refind.app.data.ItemMatch
import com.refind.app.data.ItemReport
import com.refind.app.data.ItemStatus
import com.refind.app.ui.components.StatusBadge
import com.refind.app.ui.components.categoryIcon
import com.refind.app.ui.components.staggerIn
import com.refind.app.ui.theme.WarningAmber
import com.refind.app.ui.theme.WarningAmberContainer
import com.refind.app.ui.theme.BrandContainer
import com.refind.app.ui.theme.BrandPrimary

/**
 * Detail page for a single report. When the matcher paired this report with
 * an opposite-side one, [match] carries the real computed score and the
 * match card exposes it; otherwise the radar card reports how many opposite
 * reports have actually been compared so far.
 */
@Composable
fun ItemDetailScreen(
    item: ItemReport,
    match: ItemMatch?,
    candidateCount: Int,
    onBack: () -> Unit,
    onMatchClick: () -> Unit,
    onChatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLost = item.status == ItemStatus.LOST
    val isMine = item.reporter == DemoData.USER_NAME
    val heroBrush = Brush.verticalGradient(
        listOf(
            if (isLost) WarningAmberContainer else BrandContainer,
            MaterialTheme.colorScheme.background,
        ),
    )

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(heroBrush),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(onClick = {}) {
                    Icon(
                        Icons.Outlined.IosShare,
                        contentDescription = "Share",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            StatusBadge(
                item.status,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 10.dp),
            )
            Icon(
                categoryIcon(item.category),
                contentDescription = item.category.label.str(),
                tint = if (isLost) WarningAmber else BrandPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 26.dp)
                    .size(72.dp),
            )
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = item.title.str(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.avatar_default),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = item.reporter,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isMine) {
                            tr(R.string.label_reporter_you)
                        } else {
                            tr(R.string.label_reporter_friends, 2)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Facts grid
            val facts = listOf(
                Triple(Icons.Outlined.Place, tr(R.string.label_location), item.location.str()),
                Triple(Icons.Outlined.Schedule, tr(R.string.label_reported), item.timeAgo.str()),
                Triple(Icons.Outlined.Palette, tr(R.string.label_colour), item.colour?.label?.str() ?: tr(R.string.not_specified)),
                Triple(
                    categoryIcon(item.category),
                    tr(R.string.label_category),
                    item.category.label.str(),
                ),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.staggerIn(0),
            ) {
                facts.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (icon, label, value) ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (match != null) {
                Spacer(Modifier.height(18.dp))
                // Real match callout: score comes from the matching engine.
                Card(
                    onClick = onMatchClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggerIn(1),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tr(R.string.potential_match),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = tr(R.string.potential_match_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${match.score}%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (isMine && match == null) {
                // Own report, no match yet: show that the system keeps
                // searching instead of a chat button with nobody to talk to.
                Spacer(Modifier.height(18.dp))
                MatchingInProgressCard(
                    comparedCount = candidateCount,
                    modifier = Modifier.staggerIn(1),
                )
            } else {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onChatClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(
                        text = if (match != null) {
                            tr(R.string.open_match_chat)
                        } else {
                            tr(R.string.contact_reporter, item.reporter)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Pulsing "radar" card: the matcher keeps working for the owner. */
@Composable
private fun MatchingInProgressCard(comparedCount: Int, modifier: Modifier = Modifier) {
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "matchPulse")
    val wave by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1600, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "matchWave",
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val ring = MaterialTheme.colorScheme.primary
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    // Two staggered expanding rings, fading as they grow.
                    listOf(wave, (wave + 0.5f) % 1f).forEach { t ->
                        drawCircle(
                            color = ring.copy(alpha = (1f - t) * 0.45f),
                            radius = maxR * (0.35f + 0.65f * t),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = ring,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = tr(R.string.matching_in_progress),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = tr(R.string.matching_in_progress_desc, comparedCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
