package com.pocketpilot.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.AmountInput
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.FormInput
import com.pocketpilot.core.ui.components.PocketPilotBrandHeader
import com.pocketpilot.core.ui.components.PocketPilotBrandMark
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.model.AccountType
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    initialCurrency: CurrencyCode,
    onCreateFirstAccount: suspend (name: String, type: AccountType, openingBalance: Money) -> Unit,
    onCreateOptionalGoal: suspend (title: String, target: Money) -> Unit,
    onCompleteOnboarding: suspend (
        profileName: String,
        preferredCurrency: CurrencyCode,
        notificationsEnabled: Boolean,
        leadDays: Int,
        startWithDemoData: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    var profileName by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf(initialCurrency) }
    var accountName by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf(AccountType.SAVINGS) }
    var openingBalanceText by remember { mutableStateOf("") }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val totalSteps = 4

    val heroGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF071610),
            Color(0xFF0F2D20),
            Color(0xFF08140F),
        ),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(heroGradient)
            .safeDrawingPadding(),
    ) {
        val isWide = maxWidth >= 860.dp

        val visualArtwork: @Composable (Modifier) -> Unit = { artMod ->
            Box(
                modifier = artMod,
                contentAlignment = Alignment.Center,
            ) {
                // Soft emerald radial halo behind tilted card
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF6FE38B).copy(alpha = 0.28f), Color.Transparent),
                            ),
                        ),
                )

                // Back subtle card silhouette
                Box(
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .fillMaxWidth(0.84f)
                        .height(176.dp)
                        .graphicsLayer {
                            rotationZ = 7f
                            translationY = -14f
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF174A33).copy(alpha = 0.55f)),
                )

                // Front tilted digital account card (updates live on Step 3!)
                val previewCardName = accountName.trim().ifBlank { "Primary Savings" }
                val previewAmount = Money.parse(openingBalanceText.ifBlank { "0" }, selectedCurrency)
                    ?: Money.zero(selectedCurrency)
                Box(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth(0.86f)
                        .height(186.dp)
                        .graphicsLayer {
                            rotationZ = if (step == 3) 0f else -7f
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = when {
                                    step == 1 -> listOf(Color(0xFF123254), Color(0xFF1F6399))
                                    step == 3 && accountType == AccountType.CREDIT -> listOf(Color(0xFF5A1E28), Color(0xFF9C3A47))
                                    step == 3 && accountType == AccountType.CURRENT -> listOf(Color(0xFF122D4F), Color(0xFF215B96))
                                    else -> listOf(Color(0xFF196D45), Color(0xFF5CD982))
                                },
                            ),
                        )
                        .padding(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PocketPilotBrandMark(size = 28.dp)
                                Text(
                                    text = if (step == 3) previewCardName else "PocketPilot AI",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF062114),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF062114).copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = if (step == 3) accountType.label else selectedCurrency.code,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (step == 1 || (step == 3 && accountType != AccountType.SAVINGS)) Color.White else Color(0xFF062114),
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when (step) {
                                    0 -> "Smart Ledger"
                                    1 -> "100% Local & Private"
                                    2 -> profileName.trim().ifBlank { "Your Workspace" }
                                    else -> "Opening Balance"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (step == 1 || (step == 3 && accountType != AccountType.SAVINGS)) {
                                    Color.White.copy(alpha = 0.78f)
                                } else {
                                    Color(0xFF062114).copy(alpha = 0.75f)
                                },
                            )
                            Text(
                                text = when (step) {
                                    0 -> "Plan. Track. Grow."
                                    1 -> "Zero Cloud Lock-In"
                                    2 -> "${selectedCurrency.symbol} ${selectedCurrency.code}"
                                    else -> previewAmount.format()
                                },
                                style = PocketPilotThemeTokens.numeric.display.copy(fontSize = 26.sp),
                                color = if (step == 1 || (step == 3 && accountType != AccountType.SAVINGS)) Color.White else Color(0xFF062114),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        val formContent: @Composable (Modifier) -> Unit = { contentMod ->
            Column(
                modifier = contentMod
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top brand bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PocketPilotBrandHeader(showTagline = false, markSize = 32.dp)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Text(
                            text = "${step + 1} / $totalSteps",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = PocketPilotThemeTokens.numeric.label,
                            color = Color(0xFF6FE38B),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!isWide) {
                    visualArtwork(Modifier.fillMaxWidth().height(230.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                }

                val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (fadeIn(tween(200)) + slideInHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                initialOffsetX = { if (targetState > initialState) it / 4 else -it / 4 },
                            )) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(
                                targetOffsetX = { if (targetState > initialState) -it / 6 else it / 6 },
                            ))
                        }
                    },
                ) { activeStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (activeStep) {
                            0 -> {
                                Text(
                                    text = "Smarter Finance For\nYour Everyday Life",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 30.sp,
                                        lineHeight = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFFF4F8F5),
                                )
                                Text(
                                    text = "Track accounts, budgets, bills, savings goals, and private AI insights in one fast app.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFFB2C2B8),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    IntroFeaturePill(Icons.Outlined.AutoAwesome, "Private AI", Modifier.weight(1f))
                                    IntroFeaturePill(Icons.Outlined.Shield, "Offline-First", Modifier.weight(1f))
                                }
                            }

                            1 -> {
                                Text(
                                    text = "Built For Speed\n& Total Privacy",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 30.sp,
                                        lineHeight = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFFF4F8F5),
                                )
                                Text(
                                    text = "Your financial data stays securely on your device. No forced accounts, no ads, no tracking.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFFB2C2B8),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    IntroFeaturePill(Icons.Outlined.Lock, "PIN Lock", Modifier.weight(1f))
                                    IntroFeaturePill(Icons.Outlined.AccountBalance, "Multi-Account", Modifier.weight(1f))
                                }
                            }

                            2 -> {
                                Text(
                                    text = "Personalize Your\nWorkspace",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFFF4F8F5),
                                )
                                FormInput(
                                    value = profileName,
                                    onValueChange = { profileName = it },
                                    label = "Your Name (optional)",
                                    placeholder = "e.g., Abhishek",
                                )
                                Text("Currency", style = MaterialTheme.typography.labelMedium, color = Color(0xFFB2C2B8))
                                FilterBar(
                                    items = CurrencyCode.entries.map { "${it.code} (${it.symbol})" to (it == selectedCurrency) },
                                    onSelect = { idx -> selectedCurrency = CurrencyCode.entries[idx] },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = Color(0xFF6FE38B), modifier = Modifier.size(18.dp))
                                        Text("Bill & budget alerts", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFF4F8F5))
                                    }
                                    PocketToggle(
                                        checked = notificationsEnabled,
                                        onCheckedChange = { notificationsEnabled = it },
                                        contentDescriptionText = "Enable bill and budget alerts",
                                    )
                                }
                            }

                            3 -> {
                                Text(
                                    text = "Add First Account",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                    color = Color(0xFFF4F8F5),
                                )
                                FormInput(
                                    value = accountName,
                                    onValueChange = { accountName = it; errorMessage = null },
                                    label = "Account Name",
                                    placeholder = "e.g., HDFC Savings, Cash Wallet",
                                )
                                FilterBar(
                                    items = AccountType.entries.map { it.label to (it == accountType) },
                                    onSelect = { idx -> accountType = AccountType.entries[idx] },
                                )
                                AmountInput(
                                    value = openingBalanceText,
                                    onValueChange = { openingBalanceText = it; errorMessage = null },
                                    currencySymbol = selectedCurrency.symbol,
                                    label = "Current Balance (optional)",
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage!!, style = MaterialTheme.typography.bodyMedium, color = colors.expenseCoral)
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Page dot indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(totalSteps) { idx ->
                        val active = idx == step
                        val w by animateDpAsState(targetValue = if (active) 24.dp else 7.dp)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = w, height = 7.dp)
                                .clip(CircleShape)
                                .background(if (active) Color(0xFF6FE38B) else Color.White.copy(alpha = 0.25f)),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom action pills: Skip + Let's Get Started ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = {
                            if (!isBusy) {
                                if (step > 0 && step < totalSteps - 1) {
                                    step--
                                } else {
                                    isBusy = true
                                    scope.launch {
                                        onCompleteOnboarding(profileName, selectedCurrency, notificationsEnabled, 3, false)
                                        isBusy = false
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (step == 0 || step == totalSteps - 1) "Skip" else "Back",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (isBusy) return@Surface
                            errorMessage = null
                            if (step < totalSteps - 1) {
                                step++
                            } else {
                                isBusy = true
                                scope.launch {
                                    try {
                                        if (accountName.isNotBlank()) {
                                            val parsed = Money.parse(openingBalanceText.ifBlank { "0" }, selectedCurrency)
                                                ?: Money.zero(selectedCurrency)
                                            onCreateFirstAccount(accountName.trim(), accountType, parsed)
                                        }
                                        onCompleteOnboarding(profileName, selectedCurrency, notificationsEnabled, 3, false)
                                    } catch (e: Throwable) {
                                        errorMessage = e.message ?: "Could not save account"
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF6FE38B),
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (step) {
                                    0 -> "Let's Get Started"
                                    totalSteps - 1 -> if (accountName.isNotBlank()) "Create & Start" else "Open App"
                                    else -> "Continue"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF062114),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF062114),
                                modifier = Modifier.size(34.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = Color(0xFF6FE38B),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                visualArtwork(Modifier.weight(1f).fillMaxHeight())
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    formContent(Modifier.widthIn(max = 520.dp).fillMaxWidth())
                }
            }
        } else {
            formContent(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun IntroFeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF6FE38B), modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFF4F8F5),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
