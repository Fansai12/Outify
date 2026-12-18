package cc.tomko.outify.ui.screens.player

import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayDisabled
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cc.tomko.outify.ALBUM_COVER_URL
import cc.tomko.outify.R
import cc.tomko.outify.core.model.Artist
import cc.tomko.outify.core.model.CoverSize
import cc.tomko.outify.core.model.Episode
import cc.tomko.outify.core.model.PlayableAudio
import cc.tomko.outify.core.model.getCover
import cc.tomko.outify.data.setting.LocalUiSettings
import cc.tomko.outify.playback.model.RepeatMode
import cc.tomko.outify.ui.GlobalPopupController
import cc.tomko.outify.ui.Haptics
import cc.tomko.outify.ui.PopupSpec
import cc.tomko.outify.ui.components.DraggableMarquee
import cc.tomko.outify.ui.components.SmartImage
import cc.tomko.outify.ui.components.ToggleSegmentButton
import cc.tomko.outify.ui.components.WavyMusicSlider
import cc.tomko.outify.ui.model.player.PlayerAction
import cc.tomko.outify.ui.viewmodel.player.PlayerViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

// ───────────────────────────── Liquid Glass ─────────────────────────────

private val GlassFill = Color.White.copy(alpha = 0.14f)

private val GlassBorderBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.60f),
        Color.White.copy(alpha = 0.18f),
        Color.Transparent,
    )
)

private val GlassContentColor = Color.White.copy(alpha = 0.92f)
private val GlassSecondaryColor = Color.White.copy(alpha = 0.72f)
private val GlassShadowColor = Color.Black.copy(alpha = 0.35f)

private val PlayButtonContainer = Color.White.copy(alpha = 0.92f)
private val PlayButtonContent = Color(0xFF1B1B1F)

private val CoverShape = RoundedCornerShape(24.dp)
private val ProgressPanelShape = RoundedCornerShape(24.dp)
private val PlaybackPanelShape = RoundedCornerShape(40.dp)

/**
 * Жидкое стекло: мягкая тень глубины, полупрозрачная заливка 0.14f и тонкая
 * 1.dp рамка-блик с вертикальным градиентом (яркая сверху → прозрачная снизу).
 */
private fun Modifier.liquidGlass(
    shape: Shape,
    shadowElevation: Dp = 12.dp,
): Modifier = this
    .shadow(
        elevation = shadowElevation,
        shape = shape,
        clip = false,
        ambientColor = GlassShadowColor,
        spotColor = GlassShadowColor,
    )
    .clip(shape)
    .background(GlassFill)
    .border(width = 1.dp, brush = GlassBorderBrush, shape = shape)

/**
 * Фон плеера: сильно размытая и затемнённая обложка текущего трека.
 * На Android 12+ используется Modifier.blur, на старых версиях blur недоступен,
 * поэтому затемнение делается плотнее.
 */
@Composable
private fun PlayerBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
) {
    val monochrome = LocalUiSettings.current.monochromePlayer
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scrim = remember(canBlur) {
        if (canBlur) {
            Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.52f))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.75f))
            )
        }
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .clipToBounds()
    ) {
        Crossfade(
            targetState = artworkUrl,
            animationSpec = tween(durationMillis = 700),
            label = "playerBackdrop",
            modifier = Modifier.fillMaxSize()
        ) { url ->
            if (url != null) {
                SmartImage(
                    url = url,
                    monochrome = monochrome,
                    shape = RectangleShape,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // небольшой запас, чтобы края размытия не просвечивали
                            scaleX = 1.2f
                            scaleY = 1.2f
                        }
                        .blur(64.dp, BlurredEdgeTreatment.Unbounded)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrim)
        )
    }
}

// ───────────────────────────── Снегопад ─────────────────────────────

private const val TWO_PI = 6.2831855f
private const val THIRD_PI = 1.0471976f

/**
 * Данные частиц в плоских массивах: ни одной аллокации в кадре.
 * Координаты x/y нормированы (0..1), скорость — в высотах экрана за секунду.
 */
private class SnowParticles(val count: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val speed = FloatArray(count)
    val sizeDp = FloatArray(count)
    val alpha = FloatArray(count)
    val swayDp = FloatArray(count)
    val swayFreq = FloatArray(count)
    val phase = FloatArray(count)
    val isFlake = BooleanArray(count)

    init {
        val flakeCount = (count * 0.3f).toInt()
        for (i in 0 until count) {
            val flake = i < flakeCount
            // дальний план: depth 0..0.6 (точки), ближний: 0.6..1 (снежинки)
            val depth = if (flake) rnd(0.6f, 1f) else rnd(0f, 0.6f)
            isFlake[i] = flake
            sizeDp[i] = lerp(2f, 6f, depth)
            alpha[i] = lerp(0.2f, 0.75f, depth)
            speed[i] = lerp(0.04f, 0.11f, depth)
            swayDp[i] = lerp(4f, 14f, depth)
            swayFreq[i] = rnd(0.6f, 1.3f)
            phase[i] = rnd(0f, TWO_PI)
            x[i] = Random.nextFloat()
            y[i] = Random.nextFloat()
        }
    }

    fun step(dt: Float) {
        for (i in 0 until count) {
            y[i] += speed[i] * dt
            phase[i] += swayFreq[i] * dt
            if (phase[i] > TWO_PI) phase[i] -= TWO_PI
            if (y[i] > 1.05f) {
                y[i] = -0.05f
                x[i] = Random.nextFloat()
            }
        }
    }

    private fun rnd(min: Float, max: Float): Float = min + Random.nextFloat() * (max - min)
}

/**
 * Лёгкий снегопад на Canvas. Кадры считаются через withFrameNanos только пока
 * [isActive] == true: на паузе корутина отменяется и кадры больше не запрашиваются.
 * Состояние кадра читается только в фазе рисования, рекомпозиций нет.
 *
 * Размеры: мягкие точки на дальнем плане (диаметр 2–4.4.dp), 6-лучевые снежинки
 * на ближнем (радиус лучей до 6.dp). Прозрачность 0.2–0.75.
 */
@Composable
fun SnowfallOverlay(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    particleCount: Int = 50,
    snowColor: Color = Color.White,
) {
    val particles = remember(particleCount) { SnowParticles(particleCount) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isActive, particles) {
        if (!isActive) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            particles.step(dt)
            frameTick = now
        }
    }

    Canvas(modifier = modifier) {
        // чтение состояния только здесь → инвалидируется лишь фаза рисования
        if (frameTick == Long.MIN_VALUE) return@Canvas

        val w = size.width
        val h = size.height
        val dp = density

        for (i in 0 until particles.count) {
            val cx = particles.x[i] * w + sin(particles.phase[i]) * particles.swayDp[i] * dp
            val cy = particles.y[i] * h
            val a = particles.alpha[i]
            val s = particles.sizeDp[i] * dp

            if (particles.isFlake[i]) {
                drawSnowflake(
                    center = Offset(cx, cy),
                    radius = s,
                    rotation = particles.phase[i] * 0.4f,
                    color = snowColor.copy(alpha = a),
                )
            } else {
                val center = Offset(cx, cy)
                // мягкое гало + ядро
                drawCircle(snowColor.copy(alpha = a * 0.30f), radius = s, center = center)
                drawCircle(snowColor.copy(alpha = a), radius = s * 0.5f, center = center)
            }
        }
    }
}

private fun DrawScope.drawSnowflake(
    center: Offset,
    radius: Float,
    rotation: Float,
    color: Color,
) {
    val stroke = (radius * 0.22f).coerceAtLeast(1f)
    for (k in 0 until 3) {
        val angle = rotation + k * THIRD_PI
        val dx = cos(angle) * radius
        val dy = sin(angle) * radius
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

// ───────────────────────────── Экран плеера ─────────────────────────────

@Composable
fun PlayerContent(
    viewModel: PlayerViewModel,
    expansionFractionProvider: () -> Float,
    onShowQueue: () -> Unit,
    onArtistClick: (Artist) -> Unit,
    onShowClick: (Episode?) -> Unit,
    listState: LazyListState,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current

    val audio by viewModel.currentAudio.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isShuffling by viewModel.isShuffling.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.NONE)
    val isFavorite by viewModel.isLiked.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    // State не делегируем: позиция обновляется очень часто, читаем её только
    // внутри PlayerProgressContent, чтобы не рекомпозировать весь экран.
    val positionState = viewModel.positionMs.collectAsStateWithLifecycle()
    val forwardMilliseconds by viewModel.forwardMilliseconds.collectAsState(15_000)

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val textColor = Color.White
    val artistTextColor = GlassSecondaryColor

    val artworkUrl = remember(audio) {
