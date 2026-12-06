package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CricketMatch
import com.example.domain.model.FootballMatch
import com.example.domain.model.SportsFeedState
import com.example.ui.components.GlassPanel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNowGlidePalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun SportsScreen(
    initialTab: Int,
    cricketFeed: SportsFeedState<CricketMatch>,
    footballFeed: SportsFeedState<FootballMatch>,
    onRefresh: () -> Unit,
    onPinCricket: (CricketMatch) -> Unit,
    onPinFootball: (FootballMatch) -> Unit
) {
    val palette = LocalNowGlidePalette.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIVE SCOREBOARDS",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OrbitronFontFamily),
                color = Color.White
            )
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("sports_refresh_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh sports feeds", tint = palette.primaryGlow)
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = palette.primaryGlow,
            modifier = Modifier.widthIn(max = 760.dp)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Cricket") },
                icon = { Icon(Icons.Filled.SportsCricket, contentDescription = null) },
                modifier = Modifier.testTag("sports_tab_cricket")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Football") },
                icon = { Icon(Icons.Filled.SportsSoccer, contentDescription = null) },
                modifier = Modifier.testTag("sports_tab_football")
            )
        }

        if (selectedTab == 0) {
            CricketFeedList(
                feed = cricketFeed,
                onPinCricket = onPinCricket
            )
        } else {
            FootballFeedList(
                feed = footballFeed,
                onPinFootball = onPinFootball
            )
        }
    }
}

@Composable
private fun SourceStatusBanner(
    sourceLabel: String,
    isLiveConfigured: Boolean,
    errorMessage: String?
) {
    val badgeColor = if (isLiveConfigured && errorMessage == null) EmeraldSuccess else AmberWarning
    GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isLiveConfigured && errorMessage == null) "LIVE API" else "DEMO DATA",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }
        if (errorMessage != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CricketFeedList(
    feed: SportsFeedState<CricketMatch>,
    onPinCricket: (CricketMatch) -> Unit
) {
    val palette = LocalNowGlidePalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            SourceStatusBanner(
                sourceLabel = feed.sourceLabel,
                isLiveConfigured = feed.isLiveApiConfigured,
                errorMessage = feed.errorMessage
            )
        }

        if (feed.loading) {
            item {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.primaryGlow)
                }
            }
        } else {
            items(feed.items, key = { it.id }) { match ->
                var expanded by remember { mutableStateOf(false) }
                GlassPanel(
                    highlightBorder = match.live,
                    onClick = { expanded = !expanded },
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (match.demoData) "DEMO • ${match.seriesName}" else match.seriesName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (match.demoData) AmberWarning else palette.primaryGlow
                        )
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Expand scoreboard",
                            tint = TextSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(match.teamA, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            match.scoreA,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(match.teamB, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            match.scoreB,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(match.statusText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Innings: ${match.currentInnings}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Overs: ${match.overs}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Wickets: ${match.wickets}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Run Rate: ${match.runRate}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onPinCricket(match) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryGlow,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Pin to Dynamic Island")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FootballFeedList(
    feed: SportsFeedState<FootballMatch>,
    onPinFootball: (FootballMatch) -> Unit
) {
    val palette = LocalNowGlidePalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            SourceStatusBanner(
                sourceLabel = feed.sourceLabel,
                isLiveConfigured = feed.isLiveApiConfigured,
                errorMessage = feed.errorMessage
            )
        }

        if (feed.loading) {
            item {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.primaryGlow)
                }
            }
        } else {
            items(feed.items, key = { it.id }) { match ->
                var expanded by remember { mutableStateOf(false) }
                GlassPanel(
                    highlightBorder = match.live,
                    onClick = { expanded = !expanded },
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (match.demoData) "DEMO • ${match.leagueName}" else match.leagueName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (match.demoData) AmberWarning else palette.primaryGlow
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = match.matchTimer,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Expand match",
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            match.homeTeam,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${match.homeScore}  -  ${match.awayScore}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = palette.primaryGlow
                        )
                        Text(
                            match.awayTeam,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(match.statusText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            Spacer(Modifier.height(10.dp))
                            if (match.events.isNotEmpty()) {
                                Text("Match Events", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                Spacer(Modifier.height(6.dp))
                                match.events.forEach { ev ->
                                    Text(
                                        text = "${ev.minute}  ${ev.team}: ${ev.detail}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onPinFootball(match) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primaryGlow,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Pin to Dynamic Island")
                            }
                        }
                    }
                }
            }
        }
    }
}
