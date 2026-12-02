package com.pocketpilot.feature.wellness

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.charts.GoalProgressBar
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.wellness.WellnessReport

@Composable
fun WellnessScreen(
    report: WellnessReport,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Financial Wellness", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text(
                "Explainable habit score, milestones, and saving challenges (not an official credit score)",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }

        item {
            PocketCard(
                containerColor = colors.elevatedSurface,
                borderColor = colors.emeraldAccent.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Habit Wellness Indicator", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        Text(
                            text = "${report.totalScore} / 100",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.emeraldAccent,
                        )
                    }
                    MetricBadge(
                        text = report.bandLabel,
                        containerColor = colors.emeraldAccent,
                        contentColor = colors.emeraldAccent,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                GoalProgressBar(progressFraction = report.totalScore / 100f, accentColor = colors.emeraldAccent)
                Spacer(modifier = Modifier.height(8.dp))
                Text(report.disclaimer, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Score Breakdown (Transparent Factors)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                            GoalProgressBar(
                                progressFraction = factor.score.toFloat() / factor.maxScore.toFloat(),
                                accentColor = colors.infoBlue,
                            )
                            Text(factor.explanation, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                }
            }
        }

        item {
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
                            GoalProgressBar(
                                progressFraction = challenge.progressPercent / 100f,
                                accentColor = colors.emeraldAccent,
                            )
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
