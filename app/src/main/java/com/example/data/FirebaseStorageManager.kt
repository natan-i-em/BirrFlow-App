package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object FirebaseStorageManager {

  private const val MAX_SIDE_PX = 1280
  private const val MAX_BYTES = 450_000 // ~600 KB after base64, safely under 1 MiB

  suspend fun uploadPaymentReceipt(
    context: Context,
    uri: Uri
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      val resolver = context.contentResolver

      // 1) Read only the dimensions
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return@withContext Result.failure(IllegalArgumentException("Could not read the selected image"))
      }

      // 2) Decode at reduced size (saves memory)
      var sample = 1
      while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE_PX) sample *= 2
      val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
      } ?: return@withContext Result.failure(IllegalArgumentException("Could not decode the selected image"))

      // 3) Scale so the longest side is at most MAX_SIDE_PX
      val longest = maxOf(decoded.width, decoded.height)
      val bitmap = if (longest > MAX_SIDE_PX) {
        val scale = MAX_SIDE_PX.toFloat() / longest
        Bitmap.createScaledBitmap(
          decoded,
          (decoded.width * scale).toInt().coerceAtLeast(1),
          (decoded.height * scale).toInt().coerceAtLeast(1),
          true
        ).also { decoded.recycle() }
      } else decoded

      // 4) Lower the JPEG quality until it fits
      var quality = 80
      var bytes = ByteArray(0)
      do {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        quality -= 10
      } while (bytes.size > MAX_BYTES && quality >= 40)

      bitmap.recycle()

      if (bytes.size > MAX_BYTES) {
        return@withContext Result.failure(IllegalStateException("Image is too large, please use a smaller screenshot"))
      }

      Result.success("data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}