package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppThemeStyle
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.LocalBentoColors
import com.example.ui.theme.RoseAccent
import java.io.File

data class DrawnStroke(
  val points: List<Offset>,
  val color: Color,
  val strokeWidthPx: Float,
)

@Composable
fun DrawingPad(
  existingImagePath: String?,
  createOutputFile: () -> File,
  onDrawingUpdated: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalBentoColors.current
  val isMobileBento = LocalAppThemeStyle.current == AppThemeStyle.MOBILE_BENTO
  val clearTint = if (isMobileBento) RoseAccent else colors.accent
  val defaultInk = if (colors.isDark) Color(0xFFF5F5F7) else Color(0xFF111111)
  val palette = remember(defaultInk, colors.accent) {
    listOf(
      defaultInk,
      colors.accent,
      Color(0xFF4B8BFF),
      Color(0xFF34C77B),
      Color(0xFFE5A93B),
    )
  }

  var activeColor by remember(defaultInk) { mutableStateOf(defaultInk) }
  var strokeWidthPx by remember { mutableFloatStateOf(7f) }
  val strokes = remember { mutableStateListOf<DrawnStroke>() }
  var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var canvasSize by remember { mutableStateOf(IntSize(720, 420)) }
  var backgroundCleared by remember { mutableStateOf(false) }

  val baseBitmap = remember(existingImagePath, backgroundCleared) {
    if (!backgroundCleared && !existingImagePath.isNullOrBlank()) {
      val f = File(existingImagePath)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    } else {
      null
    }
  }

  val targetFile = remember {
    existingImagePath?.let { File(it) } ?: createOutputFile()
  }

  fun exportToPng() {
    if (canvasSize.width <= 0 || canvasSize.height <= 0) return
    val outBitmap = Bitmap.createBitmap(canvasSize.width, canvasSize.height, Bitmap.Config.ARGB_8888)
    try {
      val androidCanvas = android.graphics.Canvas(outBitmap)
      androidCanvas.drawColor(colors.subtleFill.toArgb())

      baseBitmap?.let { bmp ->
        val dest = android.graphics.Rect(0, 0, canvasSize.width, canvasSize.height)
        androidCanvas.drawBitmap(bmp, null, dest, null)
      }

      val paint = AndroidPaint().apply {
        isAntiAlias = true
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
      }

      strokes.forEach { stroke ->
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

      runCatching {
        targetFile.outputStream().use { out ->
          outBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        onDrawingUpdated(targetFile.absolutePath)
      }
    } finally {
      outBitmap.recycle()
    }
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = colors.cardSurface,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          palette.forEach { swatch ->
            val selected = activeColor == swatch
            Box(
              modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) colors.accent else colors.borderSubtle,
                  shape = CircleShape
                )
                .clickable { activeColor = swatch }
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          listOf(5f to "S", 9f to "M", 15f to "L").forEach { (width, lbl) ->
            val selected = strokeWidthPx == width
            Box(
              modifier = Modifier
                .padding(horizontal = 2.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(if (selected) colors.accent else colors.subtleFill)
                .clickable { strokeWidthPx = width },
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = lbl,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else colors.textSecondary
              )
            }
          }

          IconButton(
            onClick = {
              if (strokes.isNotEmpty()) {
                strokes.removeAt(strokes.lastIndex)
                exportToPng()
              }
            },
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = "Undo stroke",
              tint = colors.textPrimary,
              modifier = Modifier.size(16.dp)
            )
          }

          IconButton(
            onClick = {
              strokes.clear()
              backgroundCleared = true
              exportToPng()
            },
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteSweep,
              contentDescription = "Clear sketchpad",
              tint = clearTint,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(colors.subtleFill)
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
                    exportToPng()
                  }
                },
                onDragCancel = {
                  currentPoints = emptyList()
                }
              )
            }
        ) {
          baseBitmap?.let { bmp ->
            drawImage(
              image = bmp.asImageBitmap(),
              dstSize = IntSize(size.width.toInt(), size.height.toInt())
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
    }
  }
}
