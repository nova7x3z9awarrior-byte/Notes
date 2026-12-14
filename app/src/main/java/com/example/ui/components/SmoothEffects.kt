package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Adds a tactile spring vertical stretch overscroll effect when pulling past
 * the top or bottom boundary of any scrollable container.
 */
fun Modifier.stretchOverscroll(
  maxStretchDp: Float = 84f,
  maxScaleDelta: Float = 0.042f,
): Modifier = composed {
  val density = LocalDensity.current
  val maxPullPx = remember(maxStretchDp, density) { with(density) { maxStretchDp.dp.toPx() } }
  val scope = rememberCoroutineScope()
  val settleAnim = remember { Animatable(0f) }
  var rawPullPx by remember { mutableFloatStateOf(0f) }

  val connection = remember(maxPullPx) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val current = rawPullPx
        if (current > 0.5f && available.y < 0f) {
          val next = (current + available.y * 0.55f).coerceAtLeast(0f)
          rawPullPx = next
          scope.launch { settleAnim.snapTo(next) }
          return Offset(0f, available.y)
        }
        if (current < -0.5f && available.y > 0f) {
          val next = (current + available.y * 0.55f).coerceAtMost(0f)
          rawPullPx = next
          scope.launch { settleAnim.snapTo(next) }
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        val resistance = 0.34f * (1f - (abs(rawPullPx) / maxPullPx).coerceIn(0f, 0.88f))
        val updated = (rawPullPx + available.y * resistance).coerceIn(-maxPullPx, maxPullPx)
        rawPullPx = updated
        scope.launch { settleAnim.snapTo(updated) }
        return Offset(0f, available.y)
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (abs(rawPullPx) > 0.5f) {
          rawPullPx = 0f
          settleAnim.animateTo(
            targetValue = 0f,
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMediumLow
            )
          )
        }
        return Velocity.Zero
      }

      override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (abs(rawPullPx) > 0.5f || abs(settleAnim.value) > 0.5f) {
          rawPullPx = 0f
          settleAnim.animateTo(
            targetValue = 0f,
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMediumLow
            )
          )
        }
        return Velocity.Zero
      }
    }
  }

  val offsetVal = settleAnim.value
  val progress = (offsetVal / maxPullPx).coerceIn(-1f, 1f)
  val absProgress = abs(progress)

  this
    .nestedScroll(connection)
    .graphicsLayer {
      if (absProgress > 0.001f) {
        scaleY = 1f + absProgress * maxScaleDelta
        scaleX = 1f - absProgress * (maxScaleDelta * 0.18f)
        translationY = offsetVal * 0.22f
        transformOrigin = if (offsetVal >= 0f) {
          TransformOrigin(0.5f, 0f)
        } else {
          TransformOrigin(0.5f, 1f)
        }
      }
    }
}
