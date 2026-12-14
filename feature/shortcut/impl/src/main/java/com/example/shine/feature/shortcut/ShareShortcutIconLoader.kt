package com.example.shine.feature.shortcut

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.model.ConversationType
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.min

@Singleton
class ShareShortcutIconLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun loadIcon(target: ShareShortcutTarget): IconCompat = withContext(ioDispatcher) {
        if (target.type == ConversationType.DIRECT || target.type == ConversationType.GROUP) {
            val url = target.avatarUrl ?: AppShortcutManager.DEFAULT_DM_AVATAR_URL
            loadRemoteBitmapIcon(url)?.let { return@withContext it }
        }
        createMonogramIcon(target.name, target.type)
    }

    private suspend fun loadRemoteBitmapIcon(url: String): IconCompat? = runCatching {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(AVATAR_SIZE_PX, AVATAR_SIZE_PX)
            .scale(Scale.FILL)
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null
        val sourceBitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return null
        IconCompat.createWithAdaptiveBitmap(sourceBitmap.toCenterCroppedSquare(AVATAR_SIZE_PX))
    }.getOrNull()

    fun createMonogramIcon(name: String, type: ConversationType): IconCompat {
        val bitmap = createBitmap(AVATAR_SIZE_PX, AVATAR_SIZE_PX)
        val canvas = Canvas(bitmap)

        val bgColor = PALETTE[abs(name.hashCode()) % PALETTE.size]
        canvas.drawColor(bgColor)

        val monogram = extractMonogram(name, type)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = AVATAR_SIZE_PX * MONOGRAM_TEXT_RATIO
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val yOffset = (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(monogram, AVATAR_SIZE_PX / 2f, AVATAR_SIZE_PX / 2f - yOffset, textPaint)

        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    private fun Bitmap.toCenterCroppedSquare(targetSize: Int): Bitmap {
        val side = min(width, height)
        val left = (width - side) / 2
        val top = (height - side) / 2
        val srcRect = Rect(left, top, left + side, top + side)
        val dstRect = Rect(0, 0, targetSize, targetSize)
        val output = createBitmap(targetSize, targetSize)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(this, srcRect, dstRect, paint)
        return output
    }

    internal companion object {
        private const val AVATAR_SIZE_PX = 128
        private const val MONOGRAM_TEXT_RATIO = 0.32f

        private val PALETTE = intArrayOf(
            0xFF4F46E5.toInt(),
            0xFF0891B2.toInt(),
            0xFF059669.toInt(),
            0xFFD97706.toInt(),
            0xFFDB2777.toInt(),
            0xFF7C3AED.toInt(),
            0xFF2563EB.toInt(),
        )

        internal fun extractMonogram(name: String, type: ConversationType): String {
            val cleaned = name.trim().removePrefix("#").trim()
            if (cleaned.isEmpty()) {
                return if (type == ConversationType.CHANNEL) "#" else "?"
            }
            val tokens = cleaned
                .split(' ', '-', '_')
                .filter { it.isNotBlank() }
            return if (tokens.size >= 2) {
                "${tokens[0].first().uppercaseChar()}${tokens[1].first().uppercaseChar()}"
            } else {
                cleaned.first().uppercaseChar().toString()
            }
        }
    }
}
