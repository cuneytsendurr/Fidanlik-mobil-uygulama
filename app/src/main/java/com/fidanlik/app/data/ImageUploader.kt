package com.fidanlik.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

// Cloudinary'ye "unsigned" (imzasız) yükleme yapar. API Key/Secret gerekmez,
// bu iki değer gizli bilgi değildir.
class ImageUploader(
    private val client: OkHttpClient = OkHttpClient()
) {
    companion object {
        private const val CLOUD_NAME = "ujt4ecky"
        private const val UPLOAD_PRESET = "fidanlik_unsigned"
        private const val MAX_SIDE = 1280 // uzun kenar en fazla bu kadar piksel
    }

    // Seçilen fotoğrafı küçültüp yükler, Cloudinary'nin verdiği https bağlantısını döndürür
    suspend fun upload(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val bytes = compress(context, uri)

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", UPLOAD_PRESET)
            .addFormDataPart("file", "product.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = try {
                    JSONObject(text).getJSONObject("error").getString("message")
                } catch (e: Exception) {
                    "HTTP ${response.code}"
                }
                throw IOException("Fotoğraf yüklenemedi: $message")
            }
            JSONObject(text).getString("secure_url")
        }
    }

    // Fotoğrafı küçültür, gerekirse döndürür ve JPEG baytlarına çevirir
    private fun compress(context: Context, uri: Uri): ByteArray {
        val resolver = context.contentResolver

        // 1) Önce sadece boyutları oku (belleği şişirmemek için)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        var sample = 1
        while (bounds.outWidth / sample > MAX_SIDE * 2 || bounds.outHeight / sample > MAX_SIDE * 2) {
            sample *= 2
        }

        // 2) Küçültülmüş olarak oku
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Fotoğraf okunamadı")

        // 3) Tam istenen boyuta ölçekle
        val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(bitmap.width, bitmap.height))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else bitmap

        // 4) Telefonla çekilmiş fotoğraflar yan dönük gelebilir, EXIF bilgisine göre düzelt
        val orientation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val finalBitmap = if (rotation != 0f) {
            Bitmap.createBitmap(
                scaled, 0, 0, scaled.width, scaled.height,
                Matrix().apply { postRotate(rotation) }, true
            )
        } else scaled

        val out = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return out.toByteArray()
    }
}