package com.pocketpilot.feature.security

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.ui.components.PocketPilotBrandMark
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.security.BiometricAuthenticator
import com.pocketpilot.domain.security.BiometricResult
import com.pocketpilot.domain.security.PinHasher
import com.pocketpilot.domain.security.PinLockoutTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

/**
 * Premium PIN + Biometric Lock Screen with tactile spring-pressed keypad,
 * animated PIN dot indicators, error shake physics, and off-thread PBKDF2 verification.
 */
@Composable
fun PinLockScreen(
    pinSalt: String,
    pinHash: String,
    biometricEnabled: Boolean,
    lockoutTracker: PinLockoutTracker,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
    val scope = rememberCoroutineScope()

    val biometricAvailable = remember { BiometricAuthenticator.isBiometricAvailable() }
    val showBiometric = biometricEnabled && biometricAvailable

    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var biometricPromptedOnce by remember { mutableStateOf(false) }
    var lockoutSeconds by remember { mutableLongStateOf(0L) }

    val shakeOffset = remember { Animatable(0f) }

    suspend fun triggerShake() {
        if (reducedMotion) return
        val keyframes = listOf(-18f, 16f, -12f, 10f, -6f, 0f)
        for (target in keyframes) {
            shakeOffset.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
            )
        }
    }

    fun launchBiometricPrompt() {
        if (!showBiometric || isVerifying) return
        scope.launch {
            when (val res = BiometricAuthenticator.authenticate("Unlock PocketPilot AI")) {
                is BiometricResult.Success -> {
                    lockoutTracker.reset()
                    pinInput = ""
                    pinError = null
                    onUnlocked()
                }
                is BiometricResult.Cancelled -> {
                    // User chose PIN fallback; keep keypad ready.
                }
                is BiometricResult.Failed -> {
                    pinError = res.reason
                    triggerShake()
                }
                is BiometricResult.Unavailable -> {
                    pinError = res.reason
                }
            }
        }
    }

    fun submitPin() {
        if (isVerifying || pinInput.length < 4) {
            if (pinInput.length < 4) {
                pinError = "Enter at least 4 digits"
                scope.launch { triggerShake() }
            }
            return
        }
        val now = Clock.System.now().toEpochMilliseconds()
        if (lockoutTracker.isLockedOut(now)) {
            lockoutSeconds = lockoutTracker.remainingLockoutSeconds(now)
            pinError = "Too many attempts. Try again in ${lockoutSeconds}s."
            scope.launch { triggerShake() }
            return
        }

        val candidate = pinInput
        isVerifying = true
        pinError = null
        scope.launch {
            val valid = withContext(Dispatchers.Default) {
                PinHasher.verifyPin(candidate, pinSalt, pinHash)
            }
            isVerifying = false
            if (valid) {
                lockoutTracker.reset()
                pinInput = ""
                pinError = null
                onUnlocked()
            } else {
                val failTime = Clock.System.now().toEpochMilliseconds()
                lockoutTracker.recordFailure(failTime)
                val secs = lockoutTracker.remainingLockoutSeconds(failTime)
                lockoutSeconds = secs
                pinInput = ""
                pinError = if (secs > 0) "Incorrect PIN. Locked for ${secs}s." else "Incorrect PIN. Please try again."
                triggerShake()
            }
        }
    }

    // Live countdown while locked out
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            val now = Clock.System.now().toEpochMilliseconds()
            val remaining = lockoutTracker.remainingLockoutSeconds(now)
            lockoutSeconds = remaining
            if (remaining == 0L && pinError?.startsWith("Too many") == true) {
                pinError = null
            }
        }
    }

    // Auto-trigger biometric prompt once when lock screen opens
    LaunchedEffect(showBiometric) {
        if (showBiometric && !biometricPromptedOnce) {
            biometricPromptedOnce = true
            delay(180L)
            launchBiometricPrompt()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.midnightBackground)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.emeraldAccent.copy(alpha = 0.14f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.22f),
                        radius = size.minDimension * 0.65f,
                    ),
                )
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || isVerifying) return@onPreviewKeyEvent false
                val digit = when (event.key) {
                    Key.Zero, Key.NumPad0 -> "0"
                    Key.One, Key.NumPad1 -> "1"
                    Key.Two, Key.NumPad2 -> "2"
                    Key.Three, Key.NumPad3 -> "3"
                    Key.Four, Key.NumPad4 -> "4"
                    Key.Five, Key.NumPad5 -> "5"
                    Key.Six, Key.NumPad6 -> "6"
                    Key.Seven, Key.NumPad7 -> "7"
                    Key.Eight, Key.NumPad8 -> "8"
                    Key.Nine, Key.NumPad9 -> "9"
                    else -> null
                }
                when {
                    digit != null && pinInput.length < 8 -> {
                        pinInput += digit
                        pinError = null
                        true
                    }
                    event.key == Key.Backspace -> {
                        if (pinInput.isNotEmpty()) {
                            pinInput = pinInput.dropLast(1)
                            pinError = null
                        }
                        true
                    }
                    event.key == Key.Enter || event.key == Key.NumPadEnter -> {
                        submitPin()
                        true
                    }
                    else -> false
                }
            }
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Brand + Lock Badge
            Box(contentAlignment = Alignment.BottomEnd) {
                PocketPilotBrandMark(size = 56.dp)
                Surface(
                    shape = CircleShape,
                    color = colors.emeraldAccent,
                    border = BorderStroke(2.dp, colors.midnightBackground),
                    modifier = Modifier.size(22.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = Color(0xFF062114),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "PocketPilot AI Locked",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (showBiometric) "Use biometrics or enter your PIN" else "Enter your PIN to unlock your ledger",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }

            // Animated PIN Dots Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shakeOffset.value },
                shape = RoundedCornerShape(22.dp),
                color = colors.deepSurface,
                border = BorderStroke(
                    1.dp,
                    if (pinError != null) colors.expenseCoral.copy(alpha = 0.7f) else colors.cardBorder,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val dotSlots = maxOf(6, pinInput.length).coerceAtMost(8)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(dotSlots) { idx ->
                            val filled = idx < pinInput.length
                            val dotColor by animateColorAsState(
                                targetValue = when {
                                    pinError != null -> colors.expenseCoral
                                    filled -> colors.emeraldAccent
                                    else -> colors.cardBorder
                                },
                                animationSpec = tween(140),
                            )
                            val dotScale by animateFloatAsState(
                                targetValue = if (filled) 1.25f else 1f,
                                animationSpec = if (reducedMotion) tween(0) else spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .background(dotColor, CircleShape),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = pinError != null || isVerifying,
                        enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.95f),
                        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.95f),
                    ) {
                        if (isVerifying) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.emeraldAccent,
                                )
                                Text(
                                    text = "Verifying PIN…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        } else if (pinError != null) {
                            Text(
                                text = pinError!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.expenseCoral,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Tactile Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("BIO", "0", "DEL"),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "BIO" -> {
                                    if (showBiometric) {
                                        PinPadActionKey(
                                            icon = Icons.Outlined.Fingerprint,
                                            contentDescription = "Unlock with biometrics",
                                            tint = colors.emeraldAccent,
                                            enabled = !isVerifying && lockoutSeconds == 0L,
                                            onClick = { launchBiometricPrompt() },
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).height(56.dp))
                                    }
                                }
                                "DEL" -> {
                                    PinPadActionKey(
                                        icon = Icons.AutoMirrored.Outlined.Backspace,
                                        contentDescription = "Backspace",
                                        tint = colors.textSecondary,
                                        enabled = !isVerifying && pinInput.isNotEmpty(),
                                        onClick = {
                                            if (pinInput.isNotEmpty()) {
                                                pinInput = pinInput.dropLast(1)
                                                pinError = null
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                else -> {
                                    val interaction = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = {
                                            if (!isVerifying && lockoutSeconds == 0L && pinInput.length < 8) {
                                                pinInput += key
                                                pinError = null
                                            }
                                        },
                                        interactionSource = interaction,
                                        enabled = !isVerifying && lockoutSeconds == 0L,
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.deepSurface,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .pocketSpringPress(interaction, pressedScale = 0.94f),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                style = PocketPilotThemeTokens.numeric.title.copy(
                                                    fontSize = 22.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PocketPrimaryButton(
                text = if (lockoutSeconds > 0L) "Locked (${lockoutSeconds}s)" else "Unlock",
                enabled = !isVerifying && lockoutSeconds == 0L && pinInput.length >= 4,
                onClick = { submitPin() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PinPadActionKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = colors.secondarySurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, colors.cardBorder.copy(alpha = 0.7f)),
        modifier = modifier
            .height(56.dp)
            .pocketSpringPress(interaction, pressedScale = 0.94f)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else colors.textMuted,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
