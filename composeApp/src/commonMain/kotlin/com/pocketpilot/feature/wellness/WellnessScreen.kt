package com.pocketpilot.feature.wellness

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.charts.RadialScoreGauge
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketAnimatedProgressBar
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.wellness.WellnessReport

@Composable
fun WellnessScreen(
    report: WellnessReport,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Financial Wellness",
                subtitle = "Explainable habit score & saving challenges",
            )
        }

        item(key = "hero") {
            PocketPhysicsReveal(index = 1) {
                val heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF071F15), Color(0xFF0E3E2A), Color(0xFF165B3E)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(heroGradient)
                    .padding(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "HABIT WELLNESS SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        ) {
                            Text(
                                text = "LVL ${1 + report.totalScore / 20} • ${report.bandLabel}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF4CE88A),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    RadialScoreGauge(
                        progressFraction = report.totalScore / 100f,
                        centerValue = "${report.totalScore}",
                        centerLabel = "of 100",
                        accentColor = Color(0xFF4CE88A),
                        trackColor = Color.White.copy(alpha = 0.14f),
                        textColor = Color.White,
                        subtitleColor = Color.White.copy(alpha = 0.74f),
                        size = 156.dp,
                    )

                    Text(
                        text = "Calculated live from your budgets, savings rate & goals",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.76f),
                    )
                }
            }
            }
        }

        item(key = "breakdown") {
            PocketPhysicsReveal(index = 2) {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Score Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    report.factors.forEach { factor ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(factor.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(
                                    "${factor.score} / ${factor.maxScore}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.emeraldAccent,
                                )
                            }
                            PocketAnimatedProgressBar(
                                progress = factor.score.toFloat() / factor.maxScore.toFloat(),
                                color = colors.emeraldAccent,
                            )
                            Text(factor.explanation, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                }
            }
            }
        }

        item(key = "challenges") {
            PocketPhysicsReveal(index = 3) {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Monthly Saving Challenges", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.challenges.forEach { challenge ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(challenge.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(challenge.statusLabel, style = MaterialTheme.typography.labelMedium, color = colors.emeraldAccent)
                            }
                            PocketAnimatedProgressBar(
                                progress = challenge.progressPercent / 100f,
                                color = colors.emeraldAccent,
                            )
                        }
                    }
                }
            }
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Savings Milestones", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.milestones.forEach { m ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (m.achieved) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (m.achieved) colors.emeraldAccent else colors.textMuted,
                            )
                            Column {
                                Text(m.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(m.detail, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Actionable Recommendations", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.recommendations.forEach { rec ->
                        Text("• $rec", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
