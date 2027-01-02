package app.marlboroadvance.mpvex.ui.player.controls

import android.content.res.Configuration.ORIENTATION_PORTRAIT
import androidx.activity.compose.LocalActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import app.marlboroadvance.mpvex.R
import app.marlboroadvance.mpvex.database.repository.OperaTitleMarkRepository
import app.marlboroadvance.mpvex.preferences.AppearancePreferences
import app.marlboroadvance.mpvex.preferences.AudioPreferences
import app.marlboroadvance.mpvex.preferences.PlayerPreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState
import app.marlboroadvance.mpvex.preferences.preference.deleteAndGet
import app.marlboroadvance.mpvex.preferences.preference.minusAssign
import app.marlboroadvance.mpvex.preferences.preference.plusAssign
import app.marlboroadvance.mpvex.ui.BatteryIndicator
import app.marlboroadvance.mpvex.ui.player.Decoder.Companion.getDecoderFromValue
import app.marlboroadvance.mpvex.ui.player.Panels
import app.marlboroadvance.mpvex.ui.player.PlayerActivity
import app.marlboroadvance.mpvex.ui.player.PlayerUpdates
import app.marlboroadvance.mpvex.ui.player.PlayerViewModel
import app.marlboroadvance.mpvex.ui.player.Sheets
import app.marlboroadvance.mpvex.ui.player.controls.components.AnimatedLockIcon
import app.marlboroadvance.mpvex.ui.player.controls.components.BrightnessSlider
import app.marlboroadvance.mpvex.ui.player.controls.components.CompactSpeedIndicator
import app.marlboroadvance.mpvex.ui.player.controls.components.ControlsButton
import app.marlboroadvance.mpvex.ui.player.controls.components.MultipleSpeedPlayerUpdate
import app.marlboroadvance.mpvex.ui.player.controls.components.OperaTitleOverlay
import app.marlboroadvance.mpvex.ui.player.controls.components.SeekbarWithTimers
import app.marlboroadvance.mpvex.ui.player.controls.components.SpeedControlSlider
import app.marlboroadvance.mpvex.ui.player.controls.components.TextPlayerUpdate
import app.marlboroadvance.mpvex.ui.player.controls.components.VolumeSlider
import app.marlboroadvance.mpvex.ui.player.controls.components.sheets.toFixed
import app.marlboroadvance.mpvex.ui.theme.controlColor
import app.marlboroadvance.mpvex.ui.theme.playerRippleConfiguration
import app.marlboroadvance.mpvex.ui.theme.spacing
import app.marlboroadvance.mpvex.utils.media.OperaTitleUtils
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.MPVLib
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import org.koin.compose.koinInject
import kotlin.math.abs

@Suppress("CompositionLocalAllowlist")
val LocalPlayerButtonsClickEvent = staticCompositionLocalOf { {} }

fun <T> playerControlsExitAnimationSpec(): FiniteAnimationSpec<T> =
  tween(
    durationMillis = 300,
    easing = FastOutSlowInEasing,
  )

fun <T> playerControlsEnterAnimationSpec(): FiniteAnimationSpec<T> =
  tween(
    durationMillis = 100,
    easing = LinearOutSlowInEasing,
  )

@OptIn(
  ExperimentalAnimationGraphicsApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
@Suppress("CyclomaticComplexMethod", "ViewModelForwarding")
fun PlayerControls(
  viewModel: PlayerViewModel,
  onBackPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = MaterialTheme.spacing
  val appearancePreferences = koinInject<AppearancePreferences>()
  val hideBackground by appearancePreferences.hidePlayerButtonsBackground.collectAsState()
  val playerPreferences = koinInject<PlayerPreferences>()
  val audioPreferences = koinInject<AudioPreferences>()
  val interactionSource = remember { MutableInteractionSource() }
  val controlsShown by viewModel.controlsShown.collectAsState()
  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val seekBarShown by viewModel.seekBarShown.collectAsState()
  val pausedForCache by MPVLib.propBoolean["paused-for-cache"].collectAsState()
  val paused by MPVLib.propBoolean["pause"].collectAsState()
  val playbackSpeed by MPVLib.propFloat["speed"].collectAsState()
  val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
  val doubleTapSeekAmount by viewModel.doubleTapSeekAmount.collectAsState()
  val showDoubleTapOvals by playerPreferences.showDoubleTapOvals.collectAsState()
  val showSeekTime by playerPreferences.showSeekTimeWhileSeeking.collectAsState()
  var isSeeking by remember { mutableStateOf(false) }
  var resetControlsTimestamp by remember { mutableStateOf(0L) }
  val seekText by viewModel.seekText.collectAsState()
  val onSeekValueChange: (Float) -> Unit = {
    isSeeking = true
    resetControlsTimestamp = System.currentTimeMillis()
    viewModel.seekTo(it.toInt())
  }
  val onSeekValueChangeFinished: () -> Unit = {
    isSeeking = false
    resetControlsTimestamp = System.currentTimeMillis()
  }
  val onDurationTimerClick: () -> Unit = {
    resetControlsTimestamp = System.currentTimeMillis()
    playerPreferences.invertDuration.set(!playerPreferences.invertDuration.get())
  }
  val currentChapter by MPVLib.propInt["chapter"].collectAsState()
  val mpvDecoder by MPVLib.propString["hwdec-current"].collectAsState()
  val decoder by remember { derivedStateOf { getDecoderFromValue(mpvDecoder ?: "auto") } }
  val isSpeedNonOne by remember(playbackSpeed) {
    derivedStateOf { abs((playbackSpeed ?: 1f) - 1f) > 0.001f }
  }
  val playerTimeToDisappear by playerPreferences.playerTimeToDisappear.collectAsState()
  val chapters by viewModel.chapters.collectAsState(persistentListOf())
  val playlistMode by playerPreferences.playlistMode.collectAsState()
  val sheetShown by viewModel.sheetShown.collectAsState()
  val panelShown by viewModel.panelShown.collectAsState()

  val onOpenSheet: (Sheets) -> Unit = {
    viewModel.sheetShown.update { _ -> it }
    if (it == Sheets.None) {
      viewModel.showControls()
    } else {
      viewModel.hideControls()
      viewModel.panelShown.update { Panels.None }
    }
  }

  val onOpenPanel: (Panels) -> Unit = {
    viewModel.panelShown.update { _ -> it }
    if (it == Panels.None) {
      viewModel.showControls()
    } else {
      viewModel.hideControls()
      viewModel.sheetShown.update { Sheets.None }
    }
  }

  val topRightControlsPref by appearancePreferences.topRightControls.collectAsState()
  val bottomRightControlsPref by appearancePreferences.bottomRightControls.collectAsState()
  val bottomLeftControlsPref by appearancePreferences.bottomLeftControls.collectAsState()
  val portraitBottomControlsPref by appearancePreferences.portraitBottomControls.collectAsState()

  // 独立锁图标的显隐由对应角的配置驱动；用独立 usedButtons 解析，避免其它角先占用导致误判
  val bottomLeftHasLock =
    remember(bottomLeftControlsPref) {
      appearancePreferences.parseButtons(
        bottomLeftControlsPref,
        mutableSetOf(),
      ).contains(app.marlboroadvance.mpvex.preferences.PlayerButton.LOCK_CONTROLS)
    }
  val portraitBottomHasLock =
    remember(portraitBottomControlsPref) {
      appearancePreferences.parseButtons(
        portraitBottomControlsPref,
        mutableSetOf(),
      ).contains(app.marlboroadvance.mpvex.preferences.PlayerButton.LOCK_CONTROLS)
    }

  val (topRightButtons, bottomRightButtons, bottomLeftButtons) =
    remember(
      topRightControlsPref,
      bottomRightControlsPref,
      bottomLeftControlsPref,
    ) {
      val usedButtons = mutableSetOf<app.marlboroadvance.mpvex.preferences.PlayerButton>()
      val topR = appearancePreferences.parseButtons(topRightControlsPref, usedButtons)
      val bottomR = appearancePreferences.parseButtons(bottomRightControlsPref, usedButtons)
      val bottomL = appearancePreferences.parseButtons(bottomLeftControlsPref, usedButtons)
      // 锁按钮改为独立常驻组件，从普通按钮组中移除，避免重复显示
      listOf(topR, bottomR, bottomL).map { list ->
        list.filter { it != app.marlboroadvance.mpvex.preferences.PlayerButton.LOCK_CONTROLS }
      }
    }

  val portraitBottomButtons =
    remember(portraitBottomControlsPref) {
      appearancePreferences.parseButtons(portraitBottomControlsPref, mutableSetOf())
        .filter { it != app.marlboroadvance.mpvex.preferences.PlayerButton.LOCK_CONTROLS }
    }

  LaunchedEffect(
    controlsShown,
    paused,
    isSeeking,
    resetControlsTimestamp,
  ) {
    if (controlsShown && !isSeeking) {
      delay(playerTimeToDisappear.toLong())
      viewModel.hideControls()
    }
  }

  GestureHandler(
    viewModel = viewModel,
    interactionSource = interactionSource,
  )

  DoubleTapToSeekOvals(doubleTapSeekAmount, seekText, showDoubleTapOvals, showSeekTime, showSeekTime, interactionSource)

  CompositionLocalProvider(
    LocalRippleConfiguration provides playerRippleConfiguration,
    LocalPlayerButtonsClickEvent provides { resetControlsTimestamp = System.currentTimeMillis() },
    LocalContentColor provides Color.White,
  ) {
    CompositionLocalProvider(
      LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
      val configuration = LocalConfiguration.current
      val isPortrait by remember(configuration) {
        derivedStateOf { configuration.orientation == ORIENTATION_PORTRAIT }
      }

      ConstraintLayout(
        modifier = modifier.fillMaxSize(),
      ) {
        val (topLeftControls, topRightControls) = createRefs()
        val (volumeSlider, brightnessSlider) = createRefs()
        val unlockControlsButton = createRef()
        val (bottomRightControls, bottomLeftControls) = createRefs()
        val playerPauseButton = createRef()
        val seekbar = createRef()
        val (playerUpdates) = createRefs()
        val batteryIndicator = createRef()
        val operaTitleOverlay = createRef()

        val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()
        val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
        val brightness by viewModel.currentBrightness.collectAsState()
        val volume by viewModel.currentVolume.collectAsState()
        val mpvVolume by MPVLib.propInt["volume"].collectAsState()
        val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()
        val reduceMotion by playerPreferences.reduceMotion.collectAsState()

        val activity = LocalActivity.current as PlayerActivity
        val aspect by playerPreferences.videoAspect.collectAsState()
        val currentZoom by viewModel.videoZoom.collectAsState()

        val rawMediaTitle by MPVLib.propString["media-title"].collectAsState()
        val mediaTitle by remember(rawMediaTitle, activity) {
          derivedStateOf {
            rawMediaTitle?.takeIf { it.isNotBlank() }
              ?: activity.getTitleForControls()
          }
        }

        // Opera title overlay: shown only when enabled and the current video is marked.
        val showOperaTitle by playerPreferences.showOperaTitle.collectAsState()
        val operaTitleMarks = koinInject<OperaTitleMarkRepository>()
        val markedOperaNames by operaTitleMarks.markedNames.collectAsState()
        val mpvVideoPath by MPVLib.propString["path"].collectAsState()
        val videoOutWidth by MPVLib.propInt["video-out-params/dw"].collectAsState()
        val videoOutHeight by MPVLib.propInt["video-out-params/dh"].collectAsState()
        val operaVideoAspect by remember(videoOutWidth, videoOutHeight, mpvVideoPath) {
          derivedStateOf {
            val w = videoOutWidth ?: MPVLib.getPropertyInt("video-out-params/dw") ?: 0
            val h = videoOutHeight ?: MPVLib.getPropertyInt("video-out-params/dh") ?: 0
            if (w > 0 && h > 0) {
              w.toFloat() / h.toFloat()
            } else {
              MPVLib.getPropertyDouble("video-params/aspect")?.toFloat()
            }
          }
        }
        val operaTitle = remember(mediaTitle) { OperaTitleUtils.parse(mediaTitle) }
        val shouldShowOperaTitle by remember(showOperaTitle, mediaTitle, markedOperaNames, operaTitle) {
          derivedStateOf {
            showOperaTitle && mediaTitle in markedOperaNames && operaTitle.isNotBlank()
          }
        }
        val localView = LocalView.current
        val cutoutOrientation = LocalConfiguration.current.orientation
        var operaCutoutLeftPx by remember { mutableIntStateOf(0) }
        LaunchedEffect(localView, cutoutOrientation) {
          fun readCutoutLeft(): Int =
            ViewCompat.getRootWindowInsets(localView)
              ?.getInsets(WindowInsetsCompat.Type.displayCutout())
              ?.left ?: 0
          operaCutoutLeftPx = readCutoutLeft()
          withFrameNanos { }
          operaCutoutLeftPx = readCutoutLeft()
        }

        val sliderDisplayDuration = 1000L

        val volumeSliderTimestamp by viewModel.volumeSliderTimestamp.collectAsState()
        val brightnessSliderTimestamp by viewModel.brightnessSliderTimestamp.collectAsState()

        LaunchedEffect(volumeSliderTimestamp) {
          if (isVolumeSliderShown && volumeSliderTimestamp > 0) {
            delay(sliderDisplayDuration)
            viewModel.isVolumeSliderShown.update { false }
          }
        }

        LaunchedEffect(brightnessSliderTimestamp) {
          if (isBrightnessSliderShown && brightnessSliderTimestamp > 0) {
            delay(sliderDisplayDuration)
            viewModel.isBrightnessSliderShown.update { false }
          }
        }

        val areSlidersShown = isBrightnessSliderShown || isVolumeSliderShown

        AnimatedVisibility(
          isBrightnessSliderShown,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) {
                if (swapVolumeAndBrightness) -it else it
              } + fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) {
                if (swapVolumeAndBrightness) -it else it
              } + fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(brightnessSlider) {
              if (swapVolumeAndBrightness) {
                start.linkTo(parent.start, spacing.extraLarge)
              } else {
                end.linkTo(parent.end, spacing.extraLarge)
              }
              top.linkTo(parent.top, spacing.larger)
              bottom.linkTo(parent.bottom, spacing.larger)
            },
        ) { BrightnessSlider(brightness, 0f..1f) }

        AnimatedVisibility(
          isVolumeSliderShown,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) {
                if (swapVolumeAndBrightness) it else -it
              } + fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) {
                if (swapVolumeAndBrightness) it else -it
              } + fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(volumeSlider) {
              if (swapVolumeAndBrightness) {
                end.linkTo(parent.end, spacing.extraLarge)
              } else {
                start.linkTo(parent.start, spacing.extraLarge)
              }
              top.linkTo(parent.top, spacing.larger)
              bottom.linkTo(parent.bottom, spacing.larger)
            },
        ) {
          val boostCap by audioPreferences.volumeBoostCap.collectAsState()
          val displayVolumeAsPercentage by playerPreferences.displayVolumeAsPercentage.collectAsState()
          VolumeSlider(
            volume,
            mpvVolume = mpvVolume ?: 100,
            range = 0..viewModel.maxVolume,
            boostRange = if (boostCap > 0) 0..audioPreferences.volumeBoostCap.get() else null,
            displayAsPercentage = displayVolumeAsPercentage,
          )
        }

        val holdForMultipleSpeed by playerPreferences.holdForMultipleSpeed.collectAsState()
        val currentPlayerUpdate by viewModel.playerUpdate.collectAsState()
        val aspectRatio by playerPreferences.videoAspect.collectAsState()
        val videoZoom by viewModel.videoZoom.collectAsState()

        LaunchedEffect(currentPlayerUpdate, aspectRatio, videoZoom) {
          if (currentPlayerUpdate is PlayerUpdates.MultipleSpeed ||
            currentPlayerUpdate is PlayerUpdates.DynamicSpeedControl ||
            currentPlayerUpdate is PlayerUpdates.None
          ) {
            return@LaunchedEffect
          }
          delay(2000)
          viewModel.playerUpdate.update { PlayerUpdates.None }
        }

        AnimatedVisibility(
          currentPlayerUpdate !is PlayerUpdates.None,
          enter = fadeIn(playerControlsEnterAnimationSpec()),
          exit = fadeOut(playerControlsExitAnimationSpec()),
          modifier =
            Modifier.constrainAs(playerUpdates) {
              linkTo(parent.start, parent.end)
              linkTo(parent.top, parent.bottom, bias = 0.2f)
            },
        ) {
          when (currentPlayerUpdate) {
            is PlayerUpdates.MultipleSpeed -> MultipleSpeedPlayerUpdate(currentSpeed = holdForMultipleSpeed)
            is PlayerUpdates.DynamicSpeedControl -> {
              val speedUpdate = currentPlayerUpdate as PlayerUpdates.DynamicSpeedControl
              val currentSpeed = speedUpdate.speed
              val showDynamicSpeedOverlay by playerPreferences.showDynamicSpeedOverlay.collectAsState()
              val shouldShowFull = speedUpdate.showFullOverlay
              var isCollapsed by remember { mutableStateOf(false) }

              LaunchedEffect(currentSpeed, shouldShowFull) {
                if (shouldShowFull) {
                  isCollapsed = false
                  delay(1500)
                  isCollapsed = true
                } else {
                  isCollapsed = true
                }
              }

              if (showDynamicSpeedOverlay) {
                if (isCollapsed) {
                  CompactSpeedIndicator(currentSpeed = currentSpeed)
                } else {
                  SpeedControlSlider(currentSpeed = currentSpeed)
                }
              } else {
                CompactSpeedIndicator(currentSpeed = currentSpeed)
              }
            }
            is PlayerUpdates.AspectRatio -> TextPlayerUpdate(stringResource(aspectRatio.titleRes))
            is PlayerUpdates.ShowText ->
              TextPlayerUpdate(
                (currentPlayerUpdate as PlayerUpdates.ShowText).value,
              )

            is PlayerUpdates.VideoZoom -> {
              val zoomPercentage = (videoZoom * 100).toInt()
              TextPlayerUpdate("缩放：$zoomPercentage%")
            }

            is PlayerUpdates.RepeatMode -> {
              val mode = (currentPlayerUpdate as PlayerUpdates.RepeatMode).mode
              val text =
                when (mode) {
                  app.marlboroadvance.mpvex.ui.player.RepeatMode.OFF -> "循环：关闭"
                  app.marlboroadvance.mpvex.ui.player.RepeatMode.ONE -> "循环：单曲循环"
                  app.marlboroadvance.mpvex.ui.player.RepeatMode.ALL -> {
                    if (playlistMode && viewModel.hasPlaylistSupport()) {
                      "循环：列表循环"
                    } else {
                      "循环：单曲循环"
                    }
                  }
                }
              TextPlayerUpdate(text)
            }

            is PlayerUpdates.Shuffle -> {
              val enabled = (currentPlayerUpdate as PlayerUpdates.Shuffle).enabled
              val text =
                if (enabled) {
                  if (playlistMode && viewModel.hasPlaylistSupport()) {
                    "随机播放：开"
                  } else {
                    "随机播放：不可用"
                  }
                } else {
                  "随机播放：关"
                }
              TextPlayerUpdate(text)
            }

            is PlayerUpdates.FrameInfo -> {
              val frameInfo = (currentPlayerUpdate as PlayerUpdates.FrameInfo)
              val text =
                if (frameInfo.totalFrames > 0) {
                  "帧：${frameInfo.currentFrame}/${frameInfo.totalFrames}"
                } else {
                  "帧：${frameInfo.currentFrame}"
                }
              TextPlayerUpdate(text)
            }

            else -> {}
          }
        }
        // 锁图标跟随 controlsShown 显隐（自动隐藏 / 点屏幕都能隐藏）；
        // 锁定态 areControlsLocked 作为「必定显示」的充分条件放进 && 内，
        // 既保证任何时候都能点它解锁退出，又不至于恒真导致无法隐藏
        AnimatedVisibility(
          visible =
            controlsShown &&
              (areControlsLocked || (if (isPortrait) portraitBottomHasLock else bottomLeftHasLock)),
          enter = EnterTransition.None,
          exit = ExitTransition.None,
          modifier =
            Modifier.constrainAs(unlockControlsButton) {
              start.linkTo(parent.start, spacing.medium)
              if (isPortrait) {
                // 竖屏保持底部居中原位，与竖屏底部按钮组错开
                bottom.linkTo(parent.bottom, 80.dp)
                end.linkTo(parent.end, spacing.medium)
              } else {
                // 横屏：锁定态与未锁定态共用同一个固定锚点（seekbar 高 48dp + 底距 12dp，
                // 原未锁定位置 = parent.bottom - 75dp），切换锁定不跳变；
                // 以锁身（非锁梁）为视觉中心再上移 2dp → 统一 77dp，与右下角图标对齐。
                bottom.linkTo(parent.bottom, 77.dp)
              }
            },
        ) {
          ControlsButton(
            Icons.Default.LockOpen,
            onClick = {
              if (areControlsLocked) viewModel.unlockControls() else viewModel.lockControls()
            },
            color = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(if (isPortrait) 44.dp else 42.dp),
            iconSize = 20.dp,
            iconPadding = 0.dp,
            noBackground = true,
            rippleEnabled = false,
            customContent = {
              AnimatedLockIcon(
                locked = areControlsLocked,
                color = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            },
          )
        }

        AnimatedVisibility(
          visible =
            (controlsShown && !areControlsLocked || gestureSeekAmount != null) || pausedForCache == true,
          enter = fadeIn(playerControlsEnterAnimationSpec()),
          exit = fadeOut(playerControlsExitAnimationSpec()),
          modifier =
            Modifier.constrainAs(playerPauseButton) {
              end.linkTo(parent.absoluteRight)
              start.linkTo(parent.absoluteLeft)
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
            },
        ) {
          val showLoadingCircle by playerPreferences.showLoadingCircle.collectAsState()
          val icon = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_to_pause)
          val interaction = remember { MutableInteractionSource() }

          when {
            gestureSeekAmount != null -> {
              Text(
                stringResource(
                  R.string.player_gesture_seek_indicator,
                  if (gestureSeekAmount!!.second >= 0) '+' else '-',
                  Utils.prettyTime(abs(gestureSeekAmount!!.second)),
                  Utils.prettyTime(gestureSeekAmount!!.first + gestureSeekAmount!!.second),
                ),
                style =
                  MaterialTheme.typography.headlineMedium.copy(
                    shadow = Shadow(Color.Black, blurRadius = 5f),
                  ),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
            }

            pausedForCache == true && showLoadingCircle -> {
              LoadingIndicator(
                modifier = Modifier.size(96.dp),
              )
            }

            controlsShown && !areControlsLocked -> {
              if (playlistMode && viewModel.hasPlaylistSupport()) {
                androidx.compose.foundation.layout.Row(
                  horizontalArrangement = Arrangement.spacedBy(24.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    modifier =
                      Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable(
                          enabled = viewModel.hasPrevious(),
                          onClick = {
                            resetControlsTimestamp = System.currentTimeMillis()
                            if (viewModel.hasPrevious()) viewModel.playPrevious()
                          },
                        ),
                    shape = CircleShape,
                    color =
                      if (hideBackground) {
                        Color.Black.copy(alpha = 0.42f)
                      } else {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                      },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border =
                      if (!hideBackground) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                      } else {
                        null
                      },
                  ) {
                    Icon(
                      imageVector = Icons.Default.SkipPrevious,
                      contentDescription = "上一个",
                      tint =
                        if (viewModel.hasPrevious()) {
                          if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface
                        } else {
                          if (hideBackground) {
                            controlColor.copy(alpha = 0.38f)
                          } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                          }
                        },
                      modifier =
                        Modifier
                          .fillMaxSize()
                          .padding(MaterialTheme.spacing.small),
                    )
                  }

                  Surface(
                    modifier =
                      Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable(interaction, ripple(), onClick = {
                          resetControlsTimestamp = System.currentTimeMillis()
                          viewModel.pauseUnpause()
                        }),
                    shape = CircleShape,
                    color =
                      if (hideBackground) {
                        Color.Black.copy(alpha = 0.42f)
                      } else {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                      },
                    contentColor = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border =
                      if (!hideBackground) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                      } else {
                        null
                      },
                  ) {
                    Image(
                      painter = rememberAnimatedVectorPainter(icon, paused == false),
                      modifier =
                        Modifier
                          .fillMaxSize()
                          .padding(MaterialTheme.spacing.medium),
                      contentDescription = null,
                      colorFilter = ColorFilter.tint(LocalContentColor.current),
                    )
                  }

                  Surface(
                    modifier =
                      Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable(
                          enabled = viewModel.hasNext(),
                          onClick = {
                            resetControlsTimestamp = System.currentTimeMillis()
                            if (viewModel.hasNext()) viewModel.playNext()
                          },
                        ),
                    shape = CircleShape,
                    color =
                      if (hideBackground) {
                        Color.Black.copy(alpha = 0.42f)
                      } else {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                      },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border =
                      if (!hideBackground) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                      } else {
                        null
                      },
                  ) {
                    Icon(
                      imageVector = Icons.Default.SkipNext,
                      contentDescription = "下一个",
                      tint =
                        if (viewModel.hasNext()) {
                          if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface
                        } else {
                          if (hideBackground) {
                            controlColor.copy(alpha = 0.38f)
                          } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                          }
                        },
                      modifier =
                        Modifier
                          .fillMaxSize()
                          .padding(MaterialTheme.spacing.small),
                    )
                  }
                }
              } else {
                Surface(
                  modifier =
                    Modifier
                      .size(64.dp)
                      .clip(CircleShape)
                      .clickable(interaction, ripple(), onClick = {
                        resetControlsTimestamp = System.currentTimeMillis()
                        viewModel.pauseUnpause()
                      }),
                  shape = CircleShape,
                  color =
                    if (hideBackground) {
                      Color.Black.copy(alpha = 0.42f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                    },
                  contentColor = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
                  tonalElevation = 0.dp,
                  shadowElevation = 0.dp,
                  border =
                    if (!hideBackground) {
                      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    } else {
                      null
                    },
                ) {
                  Image(
                    painter = rememberAnimatedVectorPainter(icon, paused == false),
                    modifier =
                      Modifier
                        .fillMaxSize()
                        .padding(MaterialTheme.spacing.medium),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(LocalContentColor.current),
                  )
                }
              }
            }
          }
        }

        AnimatedVisibility(
          visible = (controlsShown || seekBarShown) && !areControlsLocked,
          enter =
            if (!reduceMotion) {
              slideInVertically(playerControlsEnterAnimationSpec()) { it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutVertically(playerControlsExitAnimationSpec()) { it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(seekbar) {
              bottom.linkTo(parent.bottom, if (isPortrait) spacing.larger else spacing.small)
              start.linkTo(parent.start, spacing.medium)
              end.linkTo(parent.end, spacing.medium)
            },
        ) {
          PlayerSeekbar(
            viewModel = viewModel,
            chapters = chapters,
            paused = paused ?: false,
            onValueChange = onSeekValueChange,
            onValueChangeFinished = onSeekValueChangeFinished,
            onDurationTimerClick = onDurationTimerClick,
          )
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { -it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { -it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(topLeftControls) {
              top.linkTo(parent.top, if (isPortrait) spacing.extraLarge else spacing.small)
              start.linkTo(parent.start, spacing.medium)
              if (isPortrait) {
                width = Dimension.fillToConstraints
                end.linkTo(parent.end, spacing.medium)
              } else {
                width = Dimension.fillToConstraints
                end.linkTo(topRightControls.start, spacing.extraSmall)
              }
            },
        ) {
          if (isPortrait) {
            TopPlayerControlsPortrait(
              mediaTitle = mediaTitle,
              hideBackground = hideBackground,
              onBackPress = onBackPress,
              viewModel = viewModel,
            )
          } else {
            TopLeftPlayerControlsLandscape(
              mediaTitle = mediaTitle,
              hideBackground = hideBackground,
              onBackPress = onBackPress,
              viewModel = viewModel,
            )
          }
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isPortrait,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(topRightControls) {
              top.linkTo(parent.top, spacing.small)
              end.linkTo(parent.end, spacing.medium)
            },
        ) {
          TopRightPlayerControlsLandscape(
            buttons = topRightButtons,
            chapters = chapters,
            currentChapter = currentChapter,
            isSpeedNonOne = isSpeedNonOne,
            currentZoom = currentZoom,
            aspect = aspect,
            mediaTitle = mediaTitle,
            hideBackground = hideBackground,
            decoder = decoder,
            playbackSpeed = playbackSpeed ?: 1f,
            onBackPress = onBackPress,
            onOpenSheet = onOpenSheet,
            onOpenPanel = onOpenPanel,
            viewModel = viewModel,
            activity = activity,
          )
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !areSlidersShown,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(bottomRightControls) {
              bottom.linkTo(seekbar.top, spacing.small)
              if (isPortrait) {
                start.linkTo(parent.start, spacing.medium)
                end.linkTo(parent.end, spacing.medium)
                width = Dimension.fillToConstraints
              } else {
                end.linkTo(parent.end, spacing.medium)
              }
            },
        ) {
          if (isPortrait) {
            BottomPlayerControlsPortrait(
              buttons = portraitBottomButtons,
              chapters = chapters,
              currentChapter = currentChapter,
              isSpeedNonOne = isSpeedNonOne,
              currentZoom = currentZoom,
              aspect = aspect,
              mediaTitle = mediaTitle,
              hideBackground = hideBackground,
              decoder = decoder,
              playbackSpeed = playbackSpeed ?: 1f,
              onBackPress = onBackPress,
              onOpenSheet = onOpenSheet,
              onOpenPanel = onOpenPanel,
              viewModel = viewModel,
              activity = activity,
            )
          } else {
            BottomRightPlayerControlsLandscape(
              buttons = bottomRightButtons,
              chapters = chapters,
              currentChapter = currentChapter,
              isSpeedNonOne = isSpeedNonOne,
              currentZoom = currentZoom,
              aspect = aspect,
              mediaTitle = mediaTitle,
              hideBackground = hideBackground,
              decoder = decoder,
              playbackSpeed = playbackSpeed ?: 1f,
              onBackPress = onBackPress,
              onOpenSheet = onOpenSheet,
              onOpenPanel = onOpenPanel,
              viewModel = viewModel,
              activity = activity,
            )
          }
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isPortrait && !areSlidersShown,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { -it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { -it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(bottomLeftControls) {
              bottom.linkTo(seekbar.top, spacing.small)
              start.linkTo(parent.start, spacing.medium)
              width = Dimension.fillToConstraints
              end.linkTo(bottomRightControls.start, spacing.small)
            },
        ) {
          BottomLeftPlayerControlsLandscape(
            // 左下角专供锁开关，不再渲染其它图标（锁由独立组件在 seekbar 上方绘制）
            buttons = emptyList(),
            chapters = chapters,
            currentChapter = currentChapter,
            isSpeedNonOne = isSpeedNonOne,
            currentZoom = currentZoom,
            aspect = aspect,
            mediaTitle = mediaTitle,
            hideBackground = hideBackground,
            decoder = decoder,
            playbackSpeed = playbackSpeed ?: 1f,
            onBackPress = onBackPress,
            onOpenSheet = onOpenSheet,
            onOpenPanel = onOpenPanel,
            viewModel = viewModel,
            activity = activity,
          )
        }

        BatteryIndicator(
          modifier =
            Modifier
              .constrainAs(batteryIndicator) {
                top.linkTo(parent.top, margin = 14.dp)
                end.linkTo(parent.end, margin = 16.dp)
              },
        )

        AnimatedVisibility(
          visible =
            shouldShowOperaTitle &&
              !controlsShown &&
              sheetShown == Sheets.None &&
              panelShown == Panels.None,
          enter = fadeIn(tween(200)),
          exit = fadeOut(tween(200)),
          modifier =
            Modifier.constrainAs(operaTitleOverlay) {
              linkTo(parent.start, parent.end)
              linkTo(parent.top, parent.bottom)
              width = Dimension.fillToConstraints
              height = Dimension.fillToConstraints
            },
        ) {
          OperaTitleOverlay(
            title = operaTitle,
            videoAspect = operaVideoAspect,
            cutoutLeftPx = operaCutoutLeftPx,
          )
        }
      }
    }


    val subtitles by viewModel.subtitleTracks.collectAsState(persistentListOf())
    val audioTracks by viewModel.audioTracks.collectAsState(persistentListOf())
    val sleepTimerTimeRemaining by viewModel.remainingTime.collectAsState()
    val speedPresets by playerPreferences.speedPresets.collectAsState()

    PlayerSheets(
      viewModel = viewModel,
      sheetShown = sheetShown,
      subtitles = subtitles.toImmutableList(),
      onAddSubtitle = viewModel::addSubtitle,
      onToggleSubtitle = viewModel::toggleSubtitle,
      isSubtitleSelected = viewModel::isSubtitleSelected,
      onRemoveSubtitle = viewModel::removeSubtitle,
      audioTracks = audioTracks.toImmutableList(),
      onAddAudio = viewModel::addAudio,
      onSelectAudio = {
        if (MPVLib.getPropertyInt("aid") == it.id) {
          MPVLib.setPropertyBoolean("aid", false)
        } else {
          MPVLib.setPropertyInt("aid", it.id)
        }
      },
      chapter = chapters.getOrNull(currentChapter ?: 0),
      chapters = chapters.toImmutableList(),
      onSeekToChapter = {
        MPVLib.setPropertyInt("chapter", it)
        viewModel.unpause()
      },
      decoder = decoder,
      onUpdateDecoder = { MPVLib.setPropertyString("hwdec", it.value) },
      speed = playbackSpeed ?: playerPreferences.defaultSpeed.get(),
      onSpeedChange = { MPVLib.setPropertyFloat("speed", it.toFixed(2)) },
      onMakeDefaultSpeed = { playerPreferences.defaultSpeed.set(it.toFixed(2)) },
      onAddSpeedPreset = { playerPreferences.speedPresets += it.toFixed(2).toString() },
      onRemoveSpeedPreset = { playerPreferences.speedPresets -= it.toFixed(2).toString() },
      onResetSpeedPresets = playerPreferences.speedPresets::delete,
      speedPresets = speedPresets.map { it.toFloat() }.sorted(),
      onResetDefaultSpeed = {
        MPVLib.setPropertyFloat("speed", playerPreferences.defaultSpeed.deleteAndGet().toFixed(2))
      },
      sleepTimerTimeRemaining = sleepTimerTimeRemaining,
      onStartSleepTimer = viewModel::startTimer,
      onOpenPanel = onOpenPanel,
      onShowSheet = onOpenSheet,
      onDismissRequest = { onOpenSheet(Sheets.None) },
    )

    val panel by viewModel.panelShown.collectAsState()
    PlayerPanels(
      panelShown = panel,
      onDismissRequest = { onOpenPanel(Panels.None) },
    )
  }
}

/**
 * Isolated seek-bar composable.
 *
 * High-frequency playback states (`time-pos`, `duration`, demuxer-cache, cache-buffering)
 * are collected here instead of in [PlayerControls], so that `time-pos` updates
 * (~10 Hz while playing) only recompose this subtree rather than the entire control tree.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerSeekbar(
  viewModel: PlayerViewModel,
  chapters: List<Segment>,
  paused: Boolean,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
  onDurationTimerClick: () -> Unit,
) {
  val playerPreferences = koinInject<PlayerPreferences>()
  val appearancePreferences = koinInject<AppearancePreferences>()
  val invertDuration by playerPreferences.invertDuration.collectAsState()
  val seekbarStyle by appearancePreferences.seekbarStyle.collectAsState()
  val position by MPVLib.propInt["time-pos"].collectAsState()
  val duration by MPVLib.propInt["duration"].collectAsState()
  val demuxerCacheDuration by MPVLib.propFloat["demuxer-cache-duration"].collectAsState()
  val cacheBufferingState by MPVLib.propInt["cache-buffering-state"].collectAsState()
  val chaptersImmutable = remember(chapters) { chapters.toImmutableList() }
  val readAheadPosition by remember(position, demuxerCacheDuration, cacheBufferingState, duration) {
    derivedStateOf {
      val currentPos = position?.toFloat() ?: 0f
      val cacheDuration = demuxerCacheDuration ?: 0f
      val totalDuration = duration?.toFloat() ?: 0f
      val isBuffering = cacheBufferingState ?: 0

      if (cacheDuration > 0.1f) {
        (currentPos + cacheDuration).coerceAtMost(totalDuration)
      } else if (isBuffering > 0 && isBuffering < 100) {
        val estimatedBuffer = (isBuffering / 100f) * 60f
        (currentPos + estimatedBuffer).coerceAtMost(totalDuration)
      } else {
        (currentPos + 60f).coerceAtMost(totalDuration)
      }
    }
  }

  SeekbarWithTimers(
    position = position?.toFloat() ?: 0f,
    duration = duration?.toFloat() ?: 0f,
    onValueChange = onValueChange,
    onValueChangeFinished = onValueChangeFinished,
    timersInverted = Pair(false, invertDuration),
    durationTimerOnCLick = onDurationTimerClick,
    positionTimerOnClick = {},
    chapters = chaptersImmutable,
    paused = paused,
    readAheadValue = readAheadPosition,
    seekbarStyle = seekbarStyle,
  )
}
