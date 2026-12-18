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
        audio?.getCover(CoverSize.LARGE)?.uri?.let { ALBUM_COVER_URL + it }
    }

    // Снег не крутим, пока плеер свёрнут (экономия кадров)
    val currentExpansionProvider by rememberUpdatedState(expansionFractionProvider)
    val isExpanded by remember { derivedStateOf { currentExpansionProvider() > 0.02f } }

    val albumCoverSection: @Composable (Modifier) -> Unit = { modifier ->
        AlbumCoverContent(
            audio = audio,
            isPlaying = isPlaying,
            playbackSpeed = uiState.playbackSpeed,
            setPlaybackSpeed = viewModel::setPlaybackSpeed,
            modifier = modifier,
        )
    }

    val playerProgressSection: @Composable (landscape: Boolean) -> Unit = { landscape ->
        PlayerProgressContent(
            elapsedState = positionState,
            duration = audio?.duration ?: 0L,
            isPlaying = isPlaying,
            onSeek = {
                viewModel.onAction(PlayerAction.SeekTo(it))
            },
            textStyle = if (landscape) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
        )
    }

    val controlsSection: @Composable (height: Dp) -> Unit = { height ->
        PlayerControlsContent(
            isShuffleEnabled = isShuffling,
            repeatMode = repeatMode,
            isFavorite = isFavorite,
            onShuffleToggle = {
                viewModel.onAction(PlayerAction.ShuffleToggle)
                Haptics.toggle(context, view)
            },
            onRepeatToggle = {
                viewModel.onAction(PlayerAction.RepeatToggle)
                Haptics.toggle(context, view)
            },
            onFavoriteToggle = {
                viewModel.toggleFavorite()
                Haptics.toggle(context, view)
            },
            height = height,
        )
    }

    val moreActions: @Composable () -> Unit = {
        MoreActionsSection(
            onQueueClick = { onShowQueue() },
            onLyricsClick = { GlobalPopupController.show(PopupSpec.Lyrics(audio!!.sourceTrack!!)) },
            onMoreClick = {
                GlobalPopupController.show(
                    PopupSpec.TrackInfo(
                        audio!!.sourceTrack!!,
                        isLiked = isFavorite
                    )
                )
            }
        )
    }

    val playbackControls: @Composable (height: Dp) -> Unit = { height ->
        PlaybackControls(
            onPrevious = { viewModel.onAction(PlayerAction.Previous) },
            onNext = { viewModel.onAction(PlayerAction.Next) },
            onRewind = {
                val position = (positionState.value - forwardMilliseconds).coerceAtLeast(0)
                viewModel.onAction(PlayerAction.SeekTo(position))
            },
            onFastForward = {
                val position = (positionState.value + forwardMilliseconds).coerceAtMost(uiState.totalLengthMs)
                viewModel.onAction(PlayerAction.SeekTo(position))
            },
            onPlayPause = { viewModel.onAction(PlayerAction.PlayPause) },
            canFastForward = forwardMilliseconds > 0,
            isAudioSet = audio != null,
            isBuffering = uiState.isBuffering,
            isPlaying = isPlaying,
            height = height,
        )
    }

    val trackMetadataSection: @Composable (landscape: Boolean) -> Unit = { landscape ->
        AudioMetadataSection(
            audio = audio,
            textColor = textColor,
            artistTextColor = artistTextColor,
            onArtistClick = onArtistClick,
            onShowClick = onShowClick,
            expansionFractionProvider = expansionFractionProvider,
            isPlaying = isPlaying,
            titleStyle = if (landscape) {
                MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            } else {
                MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            },
            artistStyle = if (landscape) {
                MaterialTheme.typography.bodySmall.copy(
                    letterSpacing = 0.sp,
                    color = artistTextColor
                )
            } else {
                MaterialTheme.typography.titleMedium.copy(
                    letterSpacing = 0.sp,
                    color = artistTextColor
                )
            },
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val itemHeight = maxHeight

        // Слой 1: размытая затемнённая обложка
        PlayerBackdrop(
            artworkUrl = artworkUrl,
            modifier = Modifier.fillMaxSize()
        )

        // Слой 2: снег (над фоном, под контентом; касания не перехватывает)
        SnowfallOverlay(
            isActive = isPlaying && isExpanded,
            modifier = Modifier.fillMaxSize()
        )

        // Слой 3: контент плеера
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                val itemModifier = Modifier.height(itemHeight)
                val isEpisode = audio?.isEpisode() ?: false

                if (isLandscape) {
                    FullPlayerLandscapeContent(
                        paddingValues,
                        modifier = itemModifier,
                        albumCoverSection = albumCoverSection,
                        trackMetadataSection = { trackMetadataSection(true) },
                        playerProgressSection = { playerProgressSection(true) },
                        playbackControlsSection = playbackControls,
                        controlsSection = controlsSection,
                        moreActions = moreActions,
                        isEpisode = isEpisode
                    )
                } else {
                    FullPlayerPortraitContent(
                        paddingValues,
                        modifier = itemModifier,
                        albumCoverSection = albumCoverSection,
                        trackMetadataSection = { trackMetadataSection(false) },
                        playerProgressSection = { playerProgressSection(false) },
                        playbackControlsSection = playbackControls,
                        controlsSection = controlsSection,
                        moreActions = moreActions,
                        isEpisode = isEpisode
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumCoverContent(
    audio: PlayableAudio?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    setPlaybackSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val artworkUrl = audio?.getCover(CoverSize.LARGE)?.uri?.let { ALBUM_COVER_URL + it }

    val imageScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.95f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "albumArtScale"
    )

    var showExtraSettings by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .liquidGlass(CoverShape, shadowElevation = 16.dp)
            .clickable {
                showExtraSettings = !showExtraSettings
            },
        contentAlignment = Alignment.Center,
    ) {
        SmartImage(
            url = artworkUrl,
            monochrome = LocalUiSettings.current.monochromePlayer,
            shape = CoverShape,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = imageScale
                    scaleY = imageScale
                }
        )

        AnimatedVisibility(visible = showExtraSettings) {
            PlaybackSpeedControl(
                currentSpeed = playbackSpeed,
                onSpeedChange = setPlaybackSpeed,
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0L)
    return "%02d:%02d".format(s / 60, s % 60)
}

@Composable
private fun PlayerProgressContent(
    elapsedState: State<Long>,
    duration: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    val elapsed = elapsedState.value

    var isDragging by remember { mutableStateOf(false) }
    var targetSliderValue by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(elapsed, duration, isDragging) {
        if (!isDragging && duration > 0) {
            targetSliderValue = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
        }
    }

    val animatedSliderValue by animateFloatAsState(
        targetValue = targetSliderValue,
        animationSpec = tween(durationMillis = 300),
        label = "sliderAnimation"
    )

    val currentValue = if (isDragging) targetSliderValue else animatedSliderValue

    val displayedMs = (currentValue * duration).toLong().coerceIn(0L, duration)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(ProgressPanelShape, shadowElevation = 10.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Text(
                text = formatTime(displayedMs),
                style = textStyle,
                color = GlassContentColor,
            )

            Text(
                text = formatTime(duration),
                style = textStyle,
                color = GlassContentColor,
            )
        }
        WavyMusicSlider(
            value = currentValue,
            onValueChange = {
                isDragging = true
                targetSliderValue = it.coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                onSeek((targetSliderValue * duration).toLong().coerceIn(0L, duration))
                isDragging = false
            },
            isPlaying = isPlaying
        )
    }
}

private enum class PlaybackIconState { Buffering, Playing, Paused, NotPlaying }

private enum class PlaybackButtonType { NONE, REWIND, PREVIOUS, PLAY_PAUSE, NEXT, FAST_FORWARD }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerControlsContent(
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    height: Dp,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier,
    activeColorMain: Color = Color.White.copy(alpha = 0.92f),
    onActiveColorMain: Color = Color(0xFF1B1B1F),
    inactiveColor: Color = Color.White.copy(alpha = 0.10f),
    inactiveContentColor: Color = Color.White.copy(alpha = 0.85f),
) {
    val rowCorners = 60.dp

    val glassShape = remember {
        AbsoluteSmoothCornerShape(
            cornerRadiusBL = rowCorners,
            smoothnessAsPercentTR = 60,
            cornerRadiusBR = rowCorners,
            smoothnessAsPercentBL = 60,
            cornerRadiusTL = rowCorners,
            smoothnessAsPercentBR = 60,
            cornerRadiusTR = rowCorners,
            smoothnessAsPercentTL = 60
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier.height(height)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .liquidGlass(glassShape, shadowElevation = 10.dp)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val commonModifier = Modifier.weight(1f)

                ToggleSegmentButton(
                    modifier = commonModifier
                        .clip(
                            AbsoluteSmoothCornerShape(
                                cornerRadiusBL = rowCorners,
                                cornerRadiusBR = 0.dp,
                                cornerRadiusTL = rowCorners,
                                cornerRadiusTR = 0.dp,
                            )
                        ),
                    active = isShuffleEnabled,
                    activeColor = activeColorMain,
                    activeCornerRadius = rowCorners,
                    activeContentColor = onActiveColorMain,
                    inactiveColor = inactiveColor,
                    inactiveContentColor = inactiveContentColor,
                    onClick = onShuffleToggle,
                    iconId = R.drawable.shuffle,
                    contentDesc = stringResource(R.string.common_shuffle)
                )

                ToggleSegmentButton(
                    modifier = commonModifier
                        .clip(
                            AbsoluteSmoothCornerShape(
                                cornerRadiusBL = 0.dp,
                                cornerRadiusBR = 0.dp,
                                cornerRadiusTL = 0.dp,
                                cornerRadiusTR = 0.dp,
                            )
                        ),
                    active = repeatMode != RepeatMode.NONE,
                    activeColor = activeColorMain,
                    activeCornerRadius = rowCorners,
                    activeContentColor = onActiveColorMain,
                    inactiveColor = inactiveColor,
                    inactiveContentColor = inactiveContentColor,
                    onClick = onRepeatToggle,
                    imageVector = if (!repeatMode.repeatTrack) Icons.Default.Repeat else Icons.Default.RepeatOne,
                    contentDesc = stringResource(R.string.common_repeat)
                )

                ToggleSegmentButton(
                    modifier = commonModifier
                        .clip(
                            AbsoluteSmoothCornerShape(
                                cornerRadiusBR = rowCorners,
                                cornerRadiusBL = 0.dp,
                                cornerRadiusTR = rowCorners,
                                cornerRadiusTL = 0.dp,
                            )
                        ),
                    active = isFavorite,
                    activeColor = activeColorMain,
                    activeCornerRadius = rowCorners,
                    activeContentColor = onActiveColorMain,
                    inactiveColor = inactiveColor,
                    inactiveContentColor = inactiveContentColor,
                    onClick = onFavoriteToggle,
                    imageVector = Icons.Default.Favorite,
                    contentDesc = stringResource(R.string.cd_favorite)
                )
            }
        }
    }
}

@Composable
private fun MoreActionsSection(
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = GlassContentColor,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .liquidGlass(CircleShape, shadowElevation = 10.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onLyricsClick) {
                Icon(
                    imageVector = Icons.Default.Lyrics,
                    contentDescription = stringResource(R.string.common_lyrics),
                    tint = contentColor
                )
            }

            IconButton(onClick = onQueueClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = stringResource(R.string.common_queue),
                    tint = contentColor
                )
            }

            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.about_more_information),
                    tint = contentColor
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlaybackControls(
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit,
    onPlayPause: () -> Unit,
    canFastForward: Boolean,
    isAudioSet: Boolean,
    isBuffering: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 90.dp,
    baseWeight: Float = 1f,
    expansionWeight: Float = 1.1f,
    compressionWeight: Float = 0.65f,
    pressAnimationSpec: AnimationSpec<Float> = spring(
        Spring.DampingRatioMediumBouncy,
        Spring.StiffnessMediumLow
    ),
) {
    val iconState = when {
        !isAudioSet -> PlaybackIconState.NotPlaying
        isBuffering -> PlaybackIconState.Buffering
        isPlaying -> PlaybackIconState.Playing
        else -> PlaybackIconState.Paused
    }

    var lastClicked by remember {
        mutableStateOf<PlaybackButtonType?>(null)
    }

    var clickTrigger by remember {
        mutableIntStateOf(0)
    }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current

    LaunchedEffect(lastClicked, clickTrigger) {
        lastClicked = null
    }

    fun weightFor(button: PlaybackButtonType): Float =
        when (lastClicked) {
            button -> expansionWeight
            null -> baseWeight
            else -> compressionWeight
        }

    val playPauseScale = 1.5f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height, max = height * playPauseScale)
            .liquidGlass(PlaybackPanelShape, shadowElevation = 14.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Previous
        val prevWeight by animateFloatAsState(
            targetValue = weightFor(PlaybackButtonType.PREVIOUS),
            animationSpec = pressAnimationSpec,
            label = "prevWeight"
        )

        IconButton(
            onClick = {
                lastClicked = PlaybackButtonType.PREVIOUS
                clickTrigger++

                Haptics.textHandleMove(context, view)

                coroutineScope.launch {
                    onPrevious()
                }
            },
            modifier = Modifier
                .weight(prevWeight)
                .wrapContentHeight()
        ) {
            Icon(
                Icons.Default.SkipPrevious,
                contentDescription = stringResource(R.string.common_previous),
                tint = GlassContentColor
            )
        }

        // Rewind
        if (canFastForward) {
            val rewindWeight by animateFloatAsState(
                targetValue = weightFor(PlaybackButtonType.REWIND),
                animationSpec = pressAnimationSpec,
                label = "rewindWeight"
            )

            IconButton(
                onClick = {
                    lastClicked = PlaybackButtonType.REWIND
                    clickTrigger++

                    Haptics.textHandleMove(context, view)

                    coroutineScope.launch {
                        onRewind()
                    }
                },
                modifier = Modifier
                    .weight(rewindWeight)
                    .wrapContentHeight()
            ) {
                Icon(
                    Icons.Default.FastRewind,
                    contentDescription = stringResource(R.string.player_fr),
                    tint = GlassContentColor,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Play / Pause
        FilledIconButton(
            onClick = {
                lastClicked = PlaybackButtonType.PLAY_PAUSE
                clickTrigger++

                Haptics.textHandleMove(context, view)

                onPlayPause()
            },
            shape = MaterialShapes.Cookie9Sided.toShape(),
            modifier = Modifier
                .size(height * playPauseScale)
                .align(Alignment.CenterVertically),
            enabled = iconState != PlaybackIconState.NotPlaying,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = PlayButtonContainer,
                contentColor = PlayButtonContent,
                disabledContentColor = Color.White.copy(alpha = 0.6f),
                disabledContainerColor = Color.White.copy(alpha = 0.25f),
            )
        ) {
            AnimatedContent(
                targetState = iconState,
                transitionSpec = {
                    (
                            scaleIn(
                                spring(
                                    Spring.DampingRatioMediumBouncy,
                                    Spring.StiffnessMediumLow
                                )
                            ) + fadeIn()
                            ) togetherWith (
                            scaleOut() + fadeOut()
                            )
                },
                label = "playPauseIcon"
            ) { state ->
                val padding = 8.dp
                val iconSize = 56.dp

                when (state) {
                    PlaybackIconState.Buffering -> {
                        LoadingIndicator(
                            modifier = Modifier.size(48.dp),
                            color = PlayButtonContent
                        )
                    }

                    PlaybackIconState.Playing -> {
                        Icon(
                            Icons.Outlined.Pause,
                            contentDescription = stringResource(R.string.common_pause),
                            modifier = Modifier
                                .padding(padding)
                                .size(iconSize)
                        )
                    }

                    PlaybackIconState.Paused -> {
                        Icon(
                            Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.common_play),
                            modifier = Modifier
                                .padding(padding)
                                .size(iconSize)
                        )
                    }

                    PlaybackIconState.NotPlaying -> {
                        Icon(
                            Icons.Default.PlayDisabled,
                            contentDescription = stringResource(R.string.player_play_not_available),
                            modifier = Modifier
                                .padding(padding)
                                .size(iconSize / 2)
                        )
                    }
                }
            }
        }

        // Fast forward
        if (canFastForward) {
            val ffWeight by animateFloatAsState(
                targetValue = weightFor(PlaybackButtonType.FAST_FORWARD),
                animationSpec = pressAnimationSpec,
                label = "ffWeight"
            )

            IconButton(
                onClick = {
                    lastClicked = PlaybackButtonType.FAST_FORWARD
                    clickTrigger++

                    Haptics.textHandleMove(context, view)

                    coroutineScope.launch {
                        onFastForward()
                    }
                },
                modifier = Modifier
                    .weight(ffWeight)
                    .wrapContentHeight()
            ) {
                Icon(
                    Icons.Default.FastForward,
                    contentDescription = stringResource(R.string.player_ff),
                    tint = GlassContentColor,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Next
        val nextWeight by animateFloatAsState(
            targetValue = weightFor(PlaybackButtonType.NEXT),
            animationSpec = pressAnimationSpec,
            label = "nextWeight"
        )

        IconButton(
            onClick = {
                lastClicked = PlaybackButtonType.NEXT
                clickTrigger++

                Haptics.textHandleMove(context, view)

                coroutineScope.launch {
                    onNext()
                }
            },
            modifier = Modifier
                .weight(nextWeight)
                .wrapContentHeight()
        ) {
            Icon(
                Icons.Default.SkipNext,
                contentDescription = stringResource(R.string.common_next),
                tint = GlassContentColor
            )
        }
    }
}

@Composable
private fun AudioMetadataSection(
    audio: PlayableAudio?,
    textColor: Color,
    artistTextColor: Color,
    onArtistClick: (Artist) -> Unit,
    onShowClick: (Episode?) -> Unit,
    expansionFractionProvider: () -> Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        color = textColor,
    ),
    artistStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(
        letterSpacing = 0.sp,
        color = artistTextColor
    )
) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier
            .padding(vertical = 4.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val fraction = expansionFractionProvider()
                alpha = fraction
                translationY = (1f - fraction) * 24f
            }
    ) {

        DraggableMarquee(
            contentKey = audio?.uri to audio?.name,
            expansionFractionProvider = expansionFractionProvider,
            canScroll = isPlaying,
        ) {
            Text(
                text = audio?.name ?: "Not playing",
                style = titleStyle,
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        val artists = audio?.artists.orEmpty()
        val subtitle = artists.takeIf { it.isNotEmpty() }?.joinToString { it.name }
            ?: audio?.showName
            ?: stringResource(R.string.player_unknown_source)

        DraggableMarquee(
            contentKey = audio?.uri to subtitle,
            expansionFractionProvider = expansionFractionProvider,
            canScroll = isPlaying,
        ) {
            if (audio?.isEpisode() ?: true) {
                Text(
                    text = subtitle,
                    style = artistStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.clickable { onShowClick(audio?.sourceEpisode) },
                )
            } else if (artists.isEmpty()) {
                Text(text = subtitle, style = artistStyle, maxLines = 1, softWrap = false)
            } else {
                artists.forEachIndexed { index, artist ->
                    Text(
                        text = artist.name + if (index < artists.lastIndex) ", " else "",
                        style = artistStyle,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.clickable { onArtistClick(artist) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FullPlayerLandscapeContent(
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
    albumCoverSection: @Composable (Modifier) -> Unit,
    trackMetadataSection: @Composable () -> Unit,
    playerProgressSection: @Composable () -> Unit,
    playbackControlsSection: @Composable (height: Dp) -> Unit,
    controlsSection: @Composable (height: Dp) -> Unit,
    moreActions: @Composable () -> Unit,
    isEpisode: Boolean,
) {
    // Прозрачный контейнер: фон (размытая обложка + снег) рисуется слоями ниже
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(end = 12.dp)
    ) {
        val playbackControlsHeight = maxHeight * 0.17f
        val segmentedControlsHeight = maxHeight * 0.05f
        val artSize = minOf(maxWidth * 0.85f, maxHeight * 0.35f)

        Column(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier.size(artSize),
                contentAlignment = Alignment.CenterStart,
            ) {
                albumCoverSection(Modifier.fillMaxSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                trackMetadataSection()
                playerProgressSection()
            }

            playbackControlsSection(playbackControlsHeight)
            controlsSection(segmentedControlsHeight)

            if (!isEpisode) {
                moreActions()
            }
        }
    }
}

@Composable
private fun FullPlayerPortraitContent(
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
    albumCoverSection: @Composable (Modifier) -> Unit,
    trackMetadataSection: @Composable () -> Unit,
    playerProgressSection: @Composable () -> Unit,
    playbackControlsSection: @Composable (height: Dp) -> Unit,
    controlsSection: @Composable (height: Dp) -> Unit,
    moreActions: @Composable () -> Unit,
    isEpisode: Boolean,
) {
    // Без сплошного background: сквозь контент видны размытая обложка и снег
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        val horizontalPadding = maxWidth * 0.06f
        val playbackControlsHeight = maxHeight * 0.12f
        val segmentedControlsHeight = maxHeight * 0.09f
        val artSize = minOf(maxWidth * 0.88f, maxHeight * 0.37f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(artSize),
                contentAlignment = Alignment.Center,
            ) {
                albumCoverSection(Modifier.fillMaxSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding * 0.65f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trackMetadataSection()
                playerProgressSection()
            }

            playbackControlsSection(playbackControlsHeight)
            controlsSection(segmentedControlsHeight)

            if (!isEpisode) {
                moreActions()
            }
        }
    }
}
