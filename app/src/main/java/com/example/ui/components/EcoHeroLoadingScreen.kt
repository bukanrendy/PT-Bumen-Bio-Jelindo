package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandLime
import com.example.ui.theme.BrandNavyDeep
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class EcoHeroFact(
    val title: String,
    val fact: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color
)

private val ECO_HERO_FACTS = listOf(
    EcoHeroFact(
        title = "Lindungi Air Bersih",
        fact = "1 liter minyak jelantah yang dibuang ke saluran dapat mencemari hingga 1.000 liter air bersih.",
        badge = "EDUKASI AIR",
        icon = Icons.Rounded.WaterDrop,
        accent = BrandLime
    ),
    EcoHeroFact(
        title = "Jadi Biodiesel Hijau",
        fact = "Minyak jelantah bekas dapat diolah kembali menjadi bahan bakar nabati (biodiesel) ramah lingkungan.",
        badge = "ENERGI BERSIH",
        icon = Icons.Rounded.Recycling,
        accent = BrandGreen
    ),
    EcoHeroFact(
        title = "Jaga Bumi Hari Ini",
        fact = "Daur ulang jelantah mencegah penyumbatan pipa saluran dan membantu menekan emisi karbon.",
        badge = "PAHLAWAN BUMI",
        icon = Icons.Rounded.Public,
        accent = BrandLime
    ),
    EcoHeroFact(
        title = "Jelantah Jadi Cuan",
        fact = "Kumpulkan minyak bekas di jerigen tertutup — dapatkan penghasilan plus bonus Coin setiap penjemputan.",
        badge = "AKSI HIJAU",
        icon = Icons.Rounded.VolunteerActivism,
        accent = BrandGreen
    ),
    EcoHeroFact(
        title = "Jemput Aman & Transparan",
        fact = "Driver datang ke lokasi, minyak ditimbang langsung di depan Anda, dan bukti tercatat permanen.",
        badge = "BUMEN BIO",
        icon = Icons.Rounded.LocalShipping,
        accent = BrandLime
    )
)

/**
 * Interactive full-screen eco-hero loading experience ("Pahlawan Lingkungan")
 * with tap-to-burst oil droplet particles, live impact counter, and interactive
 * educational recycling facts for PT Bumen Bio Jelindo.
 */
@Composable
fun EcoHeroLoadingScreen(
    roleHint: String? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var slideIndex by remember { mutableIntStateOf(0) }
    var lastInteractionMs by remember { mutableLongStateOf(0L) }
    var savedLiters by remember { mutableIntStateOf(0) }
    var tapBounceTarget by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(1f) }

    // Auto-advance educational facts, pausing briefly after user taps
    LaunchedEffect(lastInteractionMs) {
        if (lastInteractionMs > 0L) delay(4500L)
        while (true) {
            delay(3600L)
            slideIndex = (slideIndex + 1) % ECO_HERO_FACTS.size
        }
    }

    val currentFact = ECO_HERO_FACTS[slideIndex]

    fun triggerEcoHeroInteraction(nextIndex: Int? = null) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        lastInteractionMs = System.currentTimeMillis()
        savedLiters += 1
        slideIndex = nextIndex ?: ((slideIndex + 1) % ECO_HERO_FACTS.size)
        scope.launch {
            tapBounceTarget = true
            launch {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
            }
            delay(140L)
            tapBounceTarget = false
        }
    }

    val infinite = rememberInfiniteTransition(label = "eco_hero_loading")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val tapScale by animateFloatAsState(
        targetValue = if (tapBounceTarget) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tap_scale"
    )
    val ripple1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_1"
    )
    val ripple2 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_2"
    )

    val orbitIcons = remember {
        listOf(
            Icons.Rounded.WaterDrop to 0,
            Icons.Rounded.Recycling to 1,
            Icons.Rounded.Public to 2,
            Icons.Rounded.LocalShipping to 4
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandNavyDeep, ForestGreen, BioGreen)
                )
            )
            .drawBehind {
                drawCircle(
                    color = BrandLime.copy(alpha = 0.08f),
                    radius = size.width * 0.56f,
                    center = Offset(size.width * 0.88f, size.height * 0.14f)
                )
                drawCircle(
                    color = PureWhite.copy(alpha = 0.05f),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.12f, size.height * 0.88f)
                )
            }
            .testTag("eco_hero_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Subtle interactive prompt chip
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = PureWhite.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, BrandLime.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.TouchApp, null, tint = BrandLime, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (savedLiters == 0) {
                            "Ketuk ikon pahlawan untuk belajar daur ulang"
                        } else {
                            "Keren! Teruskan aksi hijau Anda"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Interactive Hero Badge with Orbiting Fact Nodes & Tap Burst Particles
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f

                    // Expanding eco ripples
                    listOf(ripple1, ripple2).forEach { progress ->
                        val r = maxR * (0.42f + 0.56f * progress)
                        drawCircle(
                            color = BrandLime.copy(alpha = (1f - progress) * 0.28f),
                            radius = r,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }

                    // Orbit ring
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.20f),
                        radius = maxR * 0.78f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Sweeping energy arc
                    drawArc(
                        color = BrandLime,
                        startAngle = orbitAngle,
                        sweepAngle = 78f,
                        useCenter = false,
                        topLeft = Offset(center.x - maxR * 0.78f, center.y - maxR * 0.78f),
                        size = Size(maxR * 1.56f, maxR * 1.56f),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Radial droplet/leaf burst particles on tap
                    val b = burstProgress.value
                    if (b < 0.99f) {
                        val particleCount = 10
                        for (i in 0 until particleCount) {
                            val angle = (i * (360f / particleCount)) * PI / 180.0
                            val dist = maxR * (0.38f + 0.60f * b)
                            val px = center.x + (cos(angle) * dist).toFloat()
                            val py = center.y + (sin(angle) * dist).toFloat()
                            val r = (1f - b) * 7.dp.toPx()
                            drawCircle(
                                color = (if (i % 2 == 0) BrandLime else PureWhite).copy(alpha = (1f - b) * 0.9f),
                                radius = r.coerceAtLeast(0.5f),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Interactive Orbiting Eco Icons (each jumps to its matching educational fact!)
                val orbitRadiusPx = with(LocalDensity.current) { 86.dp.toPx() }
                orbitIcons.forEachIndexed { idx, (icon, targetFactIdx) ->
                    val angleRad = ((orbitAngle + idx * 90f) * PI / 180.0)
                    val dx = (cos(angleRad) * orbitRadiusPx).roundToInt()
                    val dy = (sin(angleRad) * orbitRadiusPx).roundToInt()
                    val isSelected = slideIndex == targetFactIdx
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dx, dy) }
                            .minimumInteractiveComponentSize()
                            .size(if (isSelected) 40.dp else 36.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) BrandLime else PureWhite.copy(alpha = 0.94f))
                            .border(2.dp, if (isSelected) PureWhite else BrandLime, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { triggerEcoHeroInteraction(targetFactIdx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = "Lihat fakta lingkungan",
                            tint = if (isSelected) BrandNavyDeep else ForestGreen,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Central Tappable Eco-Hero Emblem
                Box(
                    modifier = Modifier
                        .size(98.dp)
                        .graphicsLayer {
                            val s = pulseScale * tapScale
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .background(PureWhite)
                        .border(4.dp, BrandLime, CircleShape)
                        .clickable { triggerEcoHeroInteraction() }
                        .testTag("eco_hero_interactive_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = currentFact.icon,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                        label = "eco_hero_icon"
                    ) { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = "Ketuk Pahlawan Lingkungan",
                            tint = BioGreen,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }

            // Live Interactive Eco Impact Pill
            AnimatedVisibility(visible = savedLiters > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BrandLime,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Eco, null, tint = BrandNavyDeep, modifier = Modifier.size(15.dp))
                        Text(
                            text = "+$savedLiters L simulasi ≈ ${savedLiters * 1000} L air terjaga",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                color = BrandNavyDeep,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Interactive Educational Fact Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { triggerEcoHeroInteraction() }
                    .testTag("eco_hero_fact_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedContent(
                        targetState = currentFact,
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInVertically { it / 4 }) togetherWith
                                (fadeOut(tween(180)) + slideOutVertically { -it / 4 })
                        },
                        label = "eco_hero_fact"
                    ) { item ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = BrandLime.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Lightbulb, null, tint = BrandLime, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = item.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = BrandLime,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.sp
                                        )
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = item.fact,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = PureWhite.copy(alpha = 0.92f),
                                    lineHeight = 19.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Indicator Dots + Next Fact hint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ECO_HERO_FACTS.forEachIndexed { idx, _ ->
                                val active = idx == slideIndex
                                val w by animateDpAsState(
                                    targetValue = if (active) 20.dp else 7.dp,
                                    animationSpec = spring(),
                                    label = "fact_dot_w"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(w)
                                        .clip(CircleShape)
                                        .background(if (active) BrandLime else PureWhite.copy(alpha = 0.35f))
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Fakta Berikutnya",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BrandLime,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = BrandLime,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            EcoLoadingDots(dotColor = BrandLime)

            if (!roleHint.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = roleHint,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = PureWhite.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Compact interactive eco-hero loader for in-tab loading states (e.g. orders list).
 * Tapping cycles through bite-sized used cooking oil recycling facts.
 */
@Composable
fun EcoHeroLoadingInline(
    message: String = "Menyiapkan aksi hijau Anda...",
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var factIdx by remember { mutableIntStateOf(0) }
    val fact = ECO_HERO_FACTS[factIdx]

    LaunchedEffect(Unit) {
        while (true) {
            delay(3800L)
            factIdx = (factIdx + 1) % ECO_HERO_FACTS.size
        }
    }

    val infinite = rememberInfiniteTransition(label = "eco_inline_loading")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eco_inline_pulse"
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(BioGreen, BrandGreen)))
                .border(3.dp, BrandLime, CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    factIdx = (factIdx + 1) % ECO_HERO_FACTS.size
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fact.icon,
                contentDescription = "Ketuk untuk fakta daur ulang",
                tint = PureWhite,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Pahlawan Lingkungan",
            style = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.ExtraBold
            )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, EmeraldPill.copy(alpha = 0.25f)),
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    factIdx = (factIdx + 1) % ECO_HERO_FACTS.size
                }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Tahukah kamu? · Ketuk untuk ganti",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = BioGreen,
                        fontWeight = FontWeight.Bold
                    )
                )
                AnimatedContent(
                    targetState = fact.fact,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "inline_fact_text"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        EcoLoadingDots(dotColor = EmeraldPill)
    }
}

@Composable
private fun EcoLoadingDots(dotColor: Color) {
    val transition = rememberInfiniteTransition(label = "eco_dots")
    val scales = listOf(0, 150, 300).map { delayMs ->
        transition.animateFloat(
            initialValue = 0.5f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, delayMillis = delayMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eco_dot_$delayMs"
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        scales.forEach { s ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer {
                        scaleX = s.value
                        scaleY = s.value
                    }
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.9f))
            )
        }
    }
}
