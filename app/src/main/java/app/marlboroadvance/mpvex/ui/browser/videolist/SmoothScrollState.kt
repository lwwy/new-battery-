package app.marlboroadvance.mpvex.ui.browser.videolist

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * A [ScrollableState] wrapper dedicated to the reorderable library's auto-scroll.
 *
 * The library drives edge auto-scroll as a chain of independent
 * `animateScrollBy(diff, tween(100ms, LinearEasing))` segments. Between two
 * segments there is a coroutine/channel gap during which nothing scrolls,
 * which is perceived as stutter ("one cell at a time") even though every
 * segment itself is linear. Tuning speed/threshold cannot remove that gap.
 *
 * This wrapper is passed ONLY to [sh.calvin.reorderable.rememberScroller];
 * the real LazyListState is still used by the list and by the reorderable
 * state, so user flings and drag/item-swap behaviour are untouched.
 *
 * Mechanism:
 *  - The library's `animateScrollBy` calls `scroll { ... scrollBy(delta) }`.
 *    We override `scroll` and capture each frame's delta into [pendingDelta]
 *    instead of applying it immediately.
 *  - A frame-driven pump consumes [pendingDelta] every frame. When the
 *    library is between segments (no new delta for a frame or two) the pump
 *    keeps scrolling with a decaying residual velocity, filling the gap so
 *    motion stays continuous.
 *  - When dragging stops, requests cease; the pump decays to zero and cancels
 *    itself, so there is no permanent per-frame cost.
 */
class SmoothScrollState(
  private val delegate: ScrollableState,
  private val scope: CoroutineScope,
) : ScrollableState by delegate {

  private var pendingDelta = 0f
  private var residualVelocity = 0f // normalized to a 16ms frame
  private var framesSinceRequest = 0
  private var pumpJob: Job? = null
  private var lastFrameNanos = 0L

  private fun ensurePump() {
    if (pumpJob?.isActive == true) return
    lastFrameNanos = 0L
    framesSinceRequest = 0
    pumpJob =
      scope.launch {
        while (isActive) {
          withFrameNanos { now ->
            val dt =
              if (lastFrameNanos == 0L) 16_000_000L else (now - lastFrameNanos)
            lastFrameNanos = now
            val frameMs = (dt / 1_000_000f).coerceIn(8f, 32f)

            val step: Float
            if (pendingDelta != 0f) {
              // Library produced delta this frame: apply it verbatim and
              // remember the speed so we can bridge the upcoming gap.
              step = pendingDelta
              pendingDelta = 0f
              residualVelocity = step / frameMs * 16f
              framesSinceRequest = 0
            } else if (framesSinceRequest < 4 && abs(residualVelocity) > 0.1f) {
              // Between library segments (or just after the last one):
              // continue with a decaying velocity so motion is continuous.
              step = residualVelocity
              framesSinceRequest++
              residualVelocity *= 0.7f
            } else {
              step = 0f
            }

            if (step != 0f) {
              val consumed = delegate.dispatchRawDelta(step)
              if (consumed == 0f) {
                // Hit a list boundary: drop any queued motion.
                pendingDelta = 0f
                residualVelocity = 0f
                framesSinceRequest = 4
              }
            }

            // Idle for a while -> stop the per-frame pump entirely.
            if (step == 0f && framesSinceRequest >= 4) {
              pumpJob?.cancel()
            }
          }
        }
      }
  }

  override suspend fun scroll(
    scrollPriority: MutatePriority,
    block: suspend ScrollScope.() -> Unit,
  ) {
    ensurePump()
    val capture =
      object : ScrollScope {
        override fun scrollBy(pixels: Float): Float {
          if (pixels != 0f) {
            pendingDelta += pixels
            framesSinceRequest = 0
          }
          return pixels
        }
      }
    // Let the library's tween animation run to completion; its per-frame
    // scrollBy calls are captured above instead of scrolling immediately.
    block(capture)
  }
}
