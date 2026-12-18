package cc.tomko.outify.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.tomko.outify.R
import cc.tomko.outify.ui.Haptics
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// ───────────────────────────── Настроения волны ─────────────────────────────

enum class WaveMood(
    @StringRes val label: Int,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
) {
    ForMe(R.string.wave_mood_for_me, Color(0xFF7C5CFF), Color(0xFF2EC4FF), Color(0xFFFF6FD8)),
    Energy(R.string.wave_mood_energy, Color(0xFFFF6A3D), Color(0xFFFFC145), Color(0xFFFF3D81)),
    Calm(R.string.wave_mood_calm, Color(0xFF2BC4A8), Color(0xFF4A90FF), Color(0xFF9BE7FF)),
    Focus(R.string.wave_mood_focus, Color(0xFF3D5AFE), Color(0xFF00E5FF), Color(0xFF7C4DFF)),
    Night(R.string.wave_mood_night, Color(0xFF512DA8), Color(0xFF3F51B5), Color(0xFFD05CE3)),
}

// ───────────────────────────── Стекло ─────────────────────────────

private const val WaveTwoPi = 6.2831855f
private val WaveBackground = Color(0xFF0A0A0D)
private val WaveGlassFill = Color.White.copy(alpha = 0.14f)
private val WaveShadow = Color.Black.copy(alpha = 0.35f)
private val WaveGlassBorder = Brush.verticalGradient(
    listOf(
        Color.White.copy(alpha = 0.60f),
        Color.White.copy(alpha = 0.18f),
        Color.Transparent,
    )
)

private fun Modifier.waveGlass(shape: Shape, elevation: Dp = 12.dp): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = WaveShadow,
        spotColor = WaveShadow,
    )
    .clip(shape)
    .background(WaveGlassFill)
    .border(width = 1.dp, brush = WaveGlassBorder, shape = shape)

// ───────────────────────────── Пейджер: страница 1 — волна, страница 2 — всё остальное ─────────────────────────────

/**
 * Главная из двух страниц. Первая — "Моя волна", вторая — [secondPage]
 * (сюда вставляется существующее содержимое главной).
 *
 * Логики воспроизведения тут нет: [onWaveToggle] нужно подключить к уже имеющемуся
 * радио/автоплею, а [isWavePlaying] — к его состоянию.
 */
@Composable
fun WaveHomePager(
    isWavePlaying: Boolean,
    selectedMood: WaveMood,
    onMoodSelected: (WaveMood) -> Unit,
    onWaveToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    secondPage: @Composable () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val waveVisible by remember { derivedStateOf { pagerState.currentPage == 0 } }

    Box(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            if (page == 0) {
                WavePage(
                    isPlaying = isWavePlaying,
                    animate = waveVisible,
                    mood = selectedMood,
                    onMoodSelected = onMoodSelected,
                    onToggle = onWaveToggle,
                    onOpenCollections = {
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    contentPadding = contentPadding,
                )
            } else {
                secondPage()
            }
        }

        WavePageDots(
            pagerState = pagerState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + 8.dp),
        )
    }
}

@Composable
private fun WavePageDots(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .waveGlass(CircleShape, elevation = 6.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pagerState.pageCount) { index ->
            val selected = pagerState.currentPage == index
            val dotWidth by animateDpAsState(
                targetValue = if (selected) 18.dp else 6.dp,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                label = "waveDotWidth"
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(dotWidth)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (selected) 0.95f else 0.40f))
            )
        }
    }
}

// ───────────────────────────── Страница "Моя волна" ─────────────────────────────

@Composable
private fun WavePage(
    isPlaying: Boolean,
    animate: Boolean,
    mood: WaveMood,
    onMoodSelected: (WaveMood) -> Unit,
    onToggle: () -> Unit,
    onOpenCollections: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current

    // State не делегируем: цвета читаются только в фазе рисования
    val color1 = animateColorAsState(mood.primary, tween(700), label = "waveColor1")
    val color2 = animateColorAsState(mood.secondary, tween(700), label = "waveColor2")
    val color3 = animateColorAsState(mood.tertiary, tween(700), label = "waveColor3")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WaveBackground)
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(color1.value.copy(alpha = 0.30f), Color.Transparent),
                        endY = size.height * 0.65f,
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Шапка
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.wave_title),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.wave_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }

                Row(
                    modifier = Modifier
                        .waveGlass(RoundedCornerShape(50), elevation = 8.dp)
                        .clickable(onClick = onOpenCollections)
                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.wave_collections),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
            }

            // Сфера
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val orbSize = minOf(maxWidth * 0.74f, maxHeight - 64.dp).coerceAtLeast(160.dp)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WaveOrb(
                        orbSize = orbSize,
                        isPlaying = isPlaying,
                        animate = animate,
                        color1 = color1,
                        color2 = color2,
                        color3 = color3,
                        onToggle = {
                            Haptics.toggle(context, view)
                            onToggle()
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isPlaying) {
                            stringResource(R.string.wave_playing, stringResource(mood.label))
                        } else {
                            stringResource(R.string.wave_tap_to_play)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
            }

            // Настроения
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(WaveMood.values()) { item ->
                    WaveMoodChip(
                        mood = item,
                        selected = item == mood,
                        onClick = {
                            Haptics.toggle(context, view)
                            onMoodSelected(item)
                        },
                    )
                }
            }

            // место под индикатор страниц
            Spacer(Modifier.height(56.dp))
        }
    }
}

@Composable
private fun WaveMoodChip(
    mood: WaveMood,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.26f) else Color.Transparent,
        animationSpec = tween(250),
        label = "waveChipBackground"
    )

    Box(
        modifier = Modifier
            .waveGlass(RoundedCornerShape(50), elevation = 8.dp)
            .drawBehind { drawRect(background.value) }
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(mood.label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = if (selected) 1f else 0.85f),
        )
    }
}

// ───────────────────────────── Сфера ─────────────────────────────

/**
 * Фаза анимации считается через withFrameNanos и читается только в фазе рисования,
 * поэтому кадры идут без рекомпозиций. Когда страница волны не на экране
 * ([animate] == false), кадры не запрашиваются совсем.
 * Все периоды (12, 15, 20, 4) делят 60, поэтому фаза зацикливается без скачка.
 */
@Composable
private fun WaveOrb(
    orbSize: Dp,
    isPlaying: Boolean,
    animate: Boolean,
    color1: State<Color>,
    color2: State<Color>,
    color3: State<Color>,
    onToggle: () -> Unit,
) {
    val speed = animateFloatAsState(if (isPlaying) 1f else 0.25f, tween(900), label = "waveSpeed")
    val rings = animateFloatAsState(if (isPlaying) 1f else 0f, tween(600), label = "waveRings")
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            phase = (phase + dt * speed.value) % 60f
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "waveOrbPress"
    )

    Box(
        modifier = Modifier
            .size(orbSize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onToggle,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Расходящиеся кольца, пока волна играет
        Canvas(modifier = Modifier.requiredSize(orbSize * 1.4f)) {
            val strength = rings.value
            if (strength > 0.01f) {
                val orbRadius = this.size.minDimension / 2f / 1.4f
                for (k in 0 until 2) {
                    val t = ((phase / 4f) + k * 0.5f) % 1f
                    drawCircle(
                        color = color2.value.copy(alpha = (1f - t) * 0.40f * strength),
                        radius = orbRadius * (1.02f + 0.34f * t),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
        }

        // Сама сфера
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = WaveShadow,
                    spotColor = WaveShadow,
                )
                .clip(CircleShape)
        ) {
            val r = this.size.minDimension / 2f
            val ctr = Offset(r, r)

            drawRect(Color(0xFF0F0F16))

            waveBlob(ctr, phase * (WaveTwoPi / 12f), r * 0.38f, r * 0.85f, color1.value)
            waveBlob(ctr, -phase * (WaveTwoPi / 15f) + 2.1f, r * 0.45f, r * 0.75f, color2.value)
            waveBlob(ctr, phase * (WaveTwoPi / 20f) + 4.2f, r * 0.30f, r * 0.70f, color3.value)

            // затемнение к краю: объём
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                    center = ctr,
                    radius = r,
                ),
                radius = r,
                center = ctr,
            )

            // блик
            val glintCenter = Offset(r * 0.70f, r * 0.50f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = glintCenter,
                    radius = r * 0.55f,
                ),
                radius = r * 0.55f,
                center = glintCenter,
            )

            // тонкая рамка-блик: сверху ярче, снизу прозрачная
            drawCircle(
                brush = WaveGlassBorder,
                radius = r - 1.dp.toPx(),
                center = ctr,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Стеклянная кнопка по центру
        Box(
            modifier = Modifier
                .size(88.dp)
                .waveGlass(CircleShape, elevation = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = isPlaying, label = "wavePlayPause") { playing ->
                Icon(
                    imageVector = if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = stringResource(
                        if (playing) R.string.wave_pause else R.string.wave_play
                    ),
                    tint = Color.White,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }
}

private fun DrawScope.waveBlob(
    center: Offset,
    angle: Float,
    orbit: Float,
    radius: Float,
    color: Color,
) {
    val blobCenter = Offset(
        x = center.x + cos(angle) * orbit,
        y = center.y + sin(angle) * orbit,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.85f), Color.Transparent),
            center = blobCenter,
            radius = radius,
        ),
        radius = radius,
        center = blobCenter,
        blendMode = BlendMode.Screen,
    )
}
