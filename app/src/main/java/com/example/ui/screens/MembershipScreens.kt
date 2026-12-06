package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.FuturisticBackdrop
import com.example.ui.components.GlassPanel
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun MembershipSelectionScreen(
    onSelectFree: () -> Unit,
    onSelectPremium: () -> Unit,
    canNavigateBack: Boolean = false,
    onBack: () -> Unit = {}
) {
    if (canNavigateBack) {
        BackHandler { onBack() }
    }

    val pulseTransition = rememberInfiniteTransition(label = "membershipPulse")
    val shimmerAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "goldShimmer"
    )

    FuturisticBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                if (canNavigateBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("membership_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }
                Text(
                    text = "CHOOSE YOUR TIER",
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = OrbitronFontFamily),
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Select your NOW GLIDE visual engine and Dynamic Island feature suite.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )

                Spacer(Modifier.height(22.dp))

                // FREE PLAN CARD (Red & Dark Glass)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF230A12), Color(0xFF0E070B))
                            )
                        )
                        .border(
                            1.5.dp,
                            CrimsonRed.copy(alpha = 0.65f),
                            RoundedCornerShape(26.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FREE PLAN",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = OrbitronFontFamily
                                ),
                                color = CrimsonRed
                            )
                            Text(
                                text = "RED DARK GLASS",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = Color(0xFFFF8CA1)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val freePerks = listOf(
                            "Dynamic Island overlay & live preview",
                            "iPhone Inspired & Red Edition presets",
                            "Standard spring & fluid animations",
                            "Basic notification & charging island",
                            "Quick Panel & live sports scoreboards"
                        )
                        freePerks.forEach { perk ->
                            PerkRow(text = perk, tint = CrimsonRed)
                        }
                        Spacer(Modifier.height(18.dp))
                        OutlinedButton(
                            onClick = onSelectFree,
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, CrimsonRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("free_plan_button")
                        ) {
                            Text(
                                text = "CONTINUE WITH FREE",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // PREMIUM PLAN CARD (Black & Metallic Golden)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1A1405), ObsidianBlack, Color(0xFF221A07))
                            )
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    MetallicGold.copy(alpha = shimmerAlpha),
                                    BrushedGold,
                                    MetallicGold.copy(alpha = shimmerAlpha)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.WorkspacePremium,
                                    contentDescription = "Premium",
                                    tint = MetallicGold,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "PREMIUM PLAN",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = OrbitronFontFamily
                                    ),
                                    color = MetallicGold
                                )
                            }
                            Text(
                                text = "ROYAL GOLD",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = MetallicGold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val premiumPerks = listOf(
                            "Black & Metallic Golden futuristic UI theme",
                            "All 6 Studio themes (Royal Gold, Neon Blue, Cyber Purple, Glass)",
                            "Hyper Glide 3D & Neon Pulse kinetic animations",
                            "Advanced charging & border glow intensity effects",
                            "Full Quick Panel controls & exclusive visual FX"
                        )
                        premiumPerks.forEach { perk ->
                            PerkRow(text = perk, tint = MetallicGold)
                        }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onSelectPremium,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MetallicGold,
                                contentColor = ObsidianBlack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("premium_plan_button")
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ACTIVATE PREMIUM WITH CODE",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerkRow(text: String, tint: Color) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.9f)
        )
    }
}

@Composable
fun PremiumActivationScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onActivate: (String) -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var activationCode by remember { mutableStateOf("") }
    var revealCode by remember { mutableStateOf(false) }

    FuturisticBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 520.dp)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("activation_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MetallicGold.copy(alpha = 0.16f))
                        .border(1.5.dp, MetallicGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.WorkspacePremium,
                        contentDescription = "Premium Shield",
                        tint = MetallicGold,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = "PREMIUM ACTIVATION",
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = OrbitronFontFamily),
                    color = MetallicGold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Enter your authorized activation code to unlock Premium Royal Gold membership on your account.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )

                Spacer(Modifier.height(24.dp))

                GlassPanel(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = activationCode,
                        onValueChange = {
                            activationCode = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text("Activation Code") },
                        singleLine = true,
                        visualTransformation = if (revealCode) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { revealCode = !revealCode }) {
                                Icon(
                                    imageVector = if (revealCode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (revealCode) "Hide code" else "Show code",
                                    tint = MetallicGold
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isLoading && activationCode.isNotBlank()) {
                                    onActivate(activationCode)
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MetallicGold,
                            unfocusedBorderColor = MetallicGold.copy(alpha = 0.4f),
                            focusedLabelColor = MetallicGold,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_code_input")
                    )

                    if (errorMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = { onActivate(activationCode) },
                        enabled = !isLoading && activationCode.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MetallicGold,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("activate_premium_submit_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = ObsidianBlack,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.LockOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "VERIFY & UNLOCK PREMIUM",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
