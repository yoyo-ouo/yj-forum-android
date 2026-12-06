package top.crazying.forum.feature.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 相册头像预处理：解码 → 居中裁剪 → 缩放到 400×400 → 压为 JPEG 写入 cacheDir。
 * 服务端头像接口只收图片文件，统一在这里把尺寸与格式收口。
 */
internal object AvatarImageProcessor {

    private const val TARGET_SIZE = 400
    private const val JPEG_QUALITY = 90

    suspend fun prepare(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("无法读取该图片")
        }

        // 先按 2×目标尺寸降采样，避免大图直接解码占满内存。
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, TARGET_SIZE * 2)
        }
        val source = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: error("无法解码该图片")

        try {
            val output = cropToSquare(source)
            try {
                val file = File(context.cacheDir, "avatar_upload_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { stream ->
                    if (!output.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)) {
                        error("头像压缩失败")
                    }
                }
                file
            } finally {
                output.recycle()
            }
        } finally {
            source.recycle()
        }
    }

    private fun sampleSize(width: Int, height: Int, maxSize: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= maxSize && height / (sample * 2) >= maxSize) {
            sample *= 2
        }
        return sample
    }

    private fun cropToSquare(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val output = androidx.core.graphics.createBitmap(TARGET_SIZE, TARGET_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        // JPEG 无透明通道：先铺白底，避免透明 PNG 的空白区域被压成黑色。
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left, top, left + side, top + side),
            Rect(0, 0, TARGET_SIZE, TARGET_SIZE),
            paint,
        )
        return output
    }
}
