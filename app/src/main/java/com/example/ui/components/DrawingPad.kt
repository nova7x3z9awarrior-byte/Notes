package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.CryptoManager
import com.example.security.decodeSampledBitmapFromBytes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBentoColors
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DrawnStroke(
  val points: List<Offset>,
  val color: Color,
  val strokeWidthPx: Float,
)

private fun fitCenterBounds(
  srcW: Int,
  srcH: Int,
  dstW: Int,
  dstH: Int,
): Pair<IntOffset, IntSize> {
  if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) {
    return IntOffset.Zero to IntSize(dstW.coerceAtLeast(1), dstH.coerceAtLeast(1))
  }
  val scale = min(dstW.toFloat() / srcW.toFloat(), dstH.toFloat() / srcH.toFloat())
  val scaledW = (srcW * scale).roundToInt().coerceAtLeast(1)
  val scaledH = (srcH * scale).roundToInt().coerceAtLeast(1)
  val left = ((dstW - scaledW) / 2).coerceAtLeast(0)
  val top = ((dstH - scaledH) / 2).coerceAtLeast(0)
  return IntOffset(left, top) to IntSize(scaledW, scaledH)
}

@Composable
fun FullScreenSketchModal(
  existingImagePath: String?,
  createOutputFile: () -> File,
  onCancel: () -> Unit,
  onSaved: (String) -> Unit,
) {
  val colors = LocalBentoColors.current
  val scope = rememberCoroutineScope()
  val isDark = colors.isDark
  val shellBg = if (isDark) Color(0xFF0B0B0B) else Color(0xFFF6F6F8)
  val barBg = if (isDark) Color(0xFF161616) else Color.White
  val canvasBg = if (isDark) Color(0xFF141414) else Color.White
  val borderCol = if (isDark) Color(0xFF262626) else Color(0xFFE2E2E8)
  val crimson = Color(0xFFE13227)
  val defaultInk = if (isDark) Color.White else Color(0xFF141416)

  val palette = remember(defaultInk) {
    listOf(
      defaultInk,
      crimson,
      Color(0xFFEAB308),
      Color(0xFF3B82F6),
    )
  }

  var activeColor by remember(defaultInk) { mutableStateOf(defaultInk) }
  var strokeWidthPx by remember { mutableFloatStateOf(7f) }
  val strokes = remember { mutableStateListOf<DrawnStroke>() }
  var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var canvasSize by remember { mutableStateOf(IntSize(900, 1200)) }
  var backgroundCleared by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var baseBitmap by remember(existingImagePath, backgroundCleared) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(existingImagePath, backgroundCleared) {
    baseBitmap = if (!backgroundCleared && !existingImagePath.isNullOrBlank()) {
      withContext(Dispatchers.IO) {
        val f = File(existingImagePath)
        val bytes = CryptoManager.readDecryptedMediaBytes(f)
        bytes?.let { decodeSampledBitmapFromBytes(it, 1600) }
      }
    } else {
      null
    }
  }

  fun exportAndSave() {
    if (isSaving) return
    isSaving = true
    val width = canvasSize.width.coerceAtLeast(320)
    val height = canvasSize.height.coerceAtLeast(320)
    val strokesSnapshot = strokes.map { it.copy(points = it.points.toList()) }
    val bgSnap = baseBitmap
    val canvasArgb = canvasBg.toArgb()

    scope.launch {
      val savedPath = withContext(Dispatchers.IO) {
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
          val androidCanvas = android.graphics.Canvas(outBitmap)
          androidCanvas.drawColor(canvasArgb)

          bgSnap?.let { bmp ->
            val (offset, fitSize) = fitCenterBounds(bmp.width, bmp.height, width, height)
            val dest = android.graphics.Rect(
              offset.x,
              offset.y,
              offset.x + fitSize.width,
              offset.y + fitSize.height
            )
            androidCanvas.drawBitmap(bmp, null, dest, null)
          }

          val paint = AndroidPaint().apply {
            isAntiAlias = true
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
          }

          strokesSnapshot.forEach { stroke ->
            if (stroke.points.isNotEmpty()) {
              paint.color = stroke.color.toArgb()
              paint.strokeWidth = stroke.strokeWidthPx
              val path = AndroidPath()
              path.moveTo(stroke.points.first().x, stroke.points.first().y)
              for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].x, stroke.points[i].y)
              }
              if (stroke.points.size == 1) {
                path.lineTo(stroke.points.first().x + 0.5f, stroke.points.first().y + 0.5f)
              }
              androidCanvas.drawPath(path, paint)
            }
          }

          val outFile = createOutputFile()
          val pngBytes = ByteArrayOutputStream().use { out ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            out.toByteArray()
          }
          CryptoManager.writeEncryptedMediaFile(outFile, pngBytes)
          outFile.absolutePath
        } finally {
          outBitmap.recycle()
        }
      }
      isSaving = false
      onSaved(savedPath)
    }
  }

  BackHandler { onCancel() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(shellBg)
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("sketch_modal")
  ) {
    // Top Modal Header (Cancel, SKETCH, Done)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        onClick = onCancel,
        color = Color.Transparent,
        modifier = Modifier
          .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("sketch_cancel_button")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "Cancel",
            fontSize = 14.sp,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
          )
        }
      }

      Text(
        text = "SKETCH",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.2.sp,
        color = colors.textPrimary
      )

      Surface(
        onClick = { exportAndSave() },
        enabled = !isSaving,
        shape = CircleShape,
        color = crimson,
        modifier = Modifier
          .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
          .testTag("sketch_done_button")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = if (isSaving) "..." else "Done",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
          )
        }
      }
    }

    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(borderCol))

    // Unconstrained Full-Bleed Canvas (no scroll gesture conflict)
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .background(canvasBg)
        .onSizeChanged { canvasSize = it }
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(activeColor, strokeWidthPx) {
            detectDragGestures(
              onDragStart = { offset ->
                currentPoints = listOf(offset)
              },
              onDrag = { change, _ ->
                change.consume()
                currentPoints = currentPoints + change.position
              },
              onDragEnd = {
                if (currentPoints.isNotEmpty()) {
                  strokes.add(DrawnStroke(currentPoints, activeColor, strokeWidthPx))
                  currentPoints = emptyList()
                }
              },
              onDragCancel = {
                currentPoints = emptyList()
              }
            )
          }
      ) {
        baseBitmap?.let { bmp ->
          val (dstOffset, dstSize) = fitCenterBounds(
            srcW = bmp.width,
            srcH = bmp.height,
            dstW = size.width.toInt(),
            dstH = size.height.toInt()
          )
          drawImage(
            image = bmp.asImageBitmap(),
            dstOffset = dstOffset,
            dstSize = dstSize
          )
        }

        val allStrokes = if (currentPoints.isNotEmpty()) {
          strokes + DrawnStroke(currentPoints, activeColor, strokeWidthPx)
        } else {
          strokes
        }

        allStrokes.forEach { stroke ->
          if (stroke.points.isNotEmpty()) {
            val path = Path().apply {
              moveTo(stroke.points.first().x, stroke.points.first().y)
              for (i in 1 until stroke.points.size) {
                lineTo(stroke.points[i].x, stroke.points[i].y)
              }
            }
            drawPath(
              path = path,
              color = stroke.color,
              style = Stroke(
                width = stroke.strokeWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
              )
            )
          }
        }
      }
    }

    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(borderCol))

    // Bottom Pen Toolbar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(barBg)
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        palette.forEach { swatch ->
          val selected = activeColor == swatch
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(swatch)
              .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) crimson else borderCol,
                shape = CircleShape
              )
              .clickable { activeColor = swatch }
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        IconButton(
          onClick = {
            if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
          },
          enabled = strokes.isNotEmpty(),
          modifier = Modifier.size(40.dp)
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Undo,
            contentDescription = "Undo stroke",
            tint = if (strokes.isNotEmpty()) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp)
          )
        }

        Surface(
          onClick = {
            strokes.clear()
            backgroundCleared = true
          },
          shape = RoundedCornerShape(10.dp),
          color = if (isDark) Color(0xFF262626) else Color(0xFFE8E8EE),
          modifier = Modifier.testTag("sketch_clear_button")
        ) {
          Text(
            text = "Clear",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
          )
        }
      }
    }
  }
}
