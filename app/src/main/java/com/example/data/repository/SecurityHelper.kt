package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

object SecurityHelper {

    // SHA-256 of "BENKAN_OWNER_2026:<secret>" verified against owner's secret decoder
    private const val OWNER_SALT = "BENKAN_OWNER_2026:"
    private const val EXPECTED_OWNER_DIGEST =
        "9ab3f050ea7b101b31194795965c245a4e32f92b2d38384797e360ca497d7743"

    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun verifyAdminDecoder(input: String): Boolean {
        val candidate = sha256Hex("$OWNER_SALT${input.trim()}")
        return constantTimeEquals(candidate, EXPECTED_OWNER_DIGEST)
    }

    fun computeAuditHash(
        previousHash: String,
        actorId: String,
        actionType: String,
        targetType: String,
        targetId: String,
        timestamp: Long,
        details: String
    ): String {
        val payload = "$previousHash|$actorId|$actionType|$targetType|$targetId|$timestamp|$details"
        return sha256Hex(payload)
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}

object LocalPhotoStorage {
    fun loadBitmapFromUri(context: Context, uri: Uri, maxDimension: Int = 1024): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxSide / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun saveCroppedBitmap(
        context: Context,
        source: Bitmap,
        zoom: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        aspectWidth: Int = 1,
        aspectHeight: Int = 1
    ): String? {
        return try {
            val targetAspect = aspectWidth.toFloat() / aspectHeight.toFloat()
            val srcW = source.width.toFloat()
            val srcH = source.height.toFloat()
            val baseCropW: Float
            val baseCropH: Float
            if (srcW / srcH > targetAspect) {
                baseCropH = srcH
                baseCropW = srcH * targetAspect
            } else {
                baseCropW = srcW
                baseCropH = srcW / targetAspect
            }
            val safeZoom = zoom.coerceIn(1f, 3f)
            val cropW = (baseCropW / safeZoom).toInt().coerceIn(16, source.width)
            val cropH = (baseCropH / safeZoom).toInt().coerceIn(16, source.height)
            val maxShiftX = ((source.width - cropW) / 2f).coerceAtLeast(0f)
            val maxShiftY = ((source.height - cropH) / 2f).coerceAtLeast(0f)
            val left = (((source.width - cropW) / 2f) - offsetXFraction * maxShiftX)
                .toInt()
                .coerceIn(0, (source.width - cropW).coerceAtLeast(0))
            val top = (((source.height - cropH) / 2f) - offsetYFraction * maxShiftY)
                .toInt()
                .coerceIn(0, (source.height - cropH).coerceAtLeast(0))

            val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH, Matrix(), true)
            val dir = File(context.filesDir, "product_photos").apply { mkdirs() }
            val outFile = File(dir, "benkan_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            if (cropped !== source) cropped.recycle()
            "file://${outFile.absolutePath}"
        } catch (_: Exception) {
            null
        }
    }
}
