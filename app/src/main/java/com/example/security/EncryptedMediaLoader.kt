package com.example.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaDataSource
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.pxOrElse
import java.io.File
import kotlin.math.min

/**
 * In-memory MediaDataSource so encrypted voice memos stream straight from decrypted bytes
 * into MediaPlayer without creating unencrypted temporary files on disk.
 */
class ByteArrayMediaDataSource(private val data: ByteArray) : MediaDataSource() {
  override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
    if (position >= data.size) return -1
    val available = (data.size - position.toInt()).coerceAtLeast(0)
    val toCopy = min(size, available)
    if (toCopy <= 0) return 0
    System.arraycopy(data, position.toInt(), buffer, offset, toCopy)
    return toCopy
  }

  override fun getSize(): Long = data.size.toLong()

  override fun close() = Unit
}

/**
 * Coil Fetcher that transparently decrypts MYN_ENC1 media files off the main thread
 * and downsamples bitmaps to fit the target view dimensions.
 */
class EncryptedMediaFetcher(
  private val file: File,
  private val options: Options,
) : Fetcher {

  override suspend fun fetch(): FetchResult? {
    val bytes = CryptoManager.readDecryptedMediaBytes(file) ?: return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val reqW = options.size.width.pxOrElse { 1440 }.coerceAtMost(2048)
    val reqH = options.size.height.pxOrElse { 1440 }.coerceAtMost(2048)
    val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)

    val decodeOpts = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
    return DrawableResult(
      drawable = BitmapDrawable(options.context.resources, bitmap),
      isSampled = sampleSize > 1,
      dataSource = DataSource.DISK
    )
  }

  class Factory : Fetcher.Factory<File> {
    override fun create(data: File, options: Options, imageLoader: ImageLoader): Fetcher? {
      if (!CryptoManager.isEncryptedMediaFile(data)) return null
      return EncryptedMediaFetcher(data, options)
    }
  }
}

fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
  var inSampleSize = 1
  if (srcH > reqH || srcW > reqW) {
    val halfH = srcH / 2
    val halfW = srcW / 2
    while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
      inSampleSize *= 2
    }
  }
  return inSampleSize.coerceAtLeast(1)
}

fun decodeSampledBitmapFromBytes(bytes: ByteArray, maxDimPx: Int = 1600): Bitmap? {
  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
  val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx, maxDimPx)
  val opts = BitmapFactory.Options().apply { inSampleSize = sample }
  return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

object EncryptedMediaCoil {
  @Volatile
  private var initialized = false

  fun ensureInstalled(context: Context) {
    if (initialized) return
    synchronized(this) {
      if (initialized) return
      val loader = ImageLoader.Builder(context.applicationContext)
        .components {
          add(EncryptedMediaFetcher.Factory())
        }
        .build()
      Coil.setImageLoader(loader)
      initialized = true
    }
  }
}
