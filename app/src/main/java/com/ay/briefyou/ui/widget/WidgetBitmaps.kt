package com.ay.briefyou.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.ay.briefyou.R
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * Brief You: widgets cannot use the app's fonts (Glance only knows the system's), so the pieces
 * that carry the design (the number in its cookie, the hero background, the card headline) are
 * drawn into pictures here with Google Sans Flex and Literata. Pictures stay under 600 x 600
 * pixels: Android 17 refuses bigger ones in a widget.
 */
object WidgetBitmaps {

    const val MAX_SIDE = 600

    private var sans: Typeface? = null
    private var serif: Typeface? = null

    /** Google Sans Flex, bold and round like the app's display text; falls back to the system font. */
    fun sans(context: Context): Typeface =
        sans
            ?: runCatching {
                    Typeface.Builder(fontFile(context, R.font.google_sans_flex, "gsf.ttf"))
                        .setFontVariationSettings("'wght' 700, 'ROND' 100")
                        .build()
                }
                .getOrNull()
                ?.also { sans = it }
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

    /** Literata, bold, for headlines; falls back to the system serif. */
    fun serif(context: Context): Typeface =
        serif
            ?: runCatching {
                    Typeface.Builder(fontFile(context, R.font.literata, "literata.ttf"))
                        .setFontVariationSettings("'wght' 700")
                        .build()
                }
                .getOrNull()
                ?.also { serif = it }
            ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)

    /** A variable font has to be a file for Typeface.Builder, so a copy lives in the cache. */
    private fun fontFile(context: Context, res: Int, name: String): File {
        val file = File(context.cacheDir, name)
        if (!file.exists() || file.length() == 0L) {
            context.resources.openRawResource(res).use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
        }
        return file
    }

    private fun density(context: Context) = context.resources.displayMetrics.density

    private fun px(context: Context, dp: Float) = dp * density(context)

    /** Scales a size in dp to pixels, keeping both sides within [MAX_SIDE] and the shape. */
    fun fit(context: Context, widthDp: Float, heightDp: Float): Pair<Int, Int> {
        var w = px(context, widthDp)
        var h = px(context, heightDp)
        val scale = minOf(1f, MAX_SIDE / w, MAX_SIDE / h)
        w *= scale
        h *= scale
        return w.toInt().coerceAtLeast(1) to h.toInt().coerceAtLeast(1)
    }

    /** The nine-sided cookie of the app's Home screen as a path in a [size] square. */
    private fun cookiePath(size: Float): Path {
        val path = Path()
        val c = size / 2f
        val steps = 180
        for (i in 0..steps) {
            val t = Math.PI * 2 * i / steps
            val r = c * (0.88f + 0.09f * cos(9 * t).toFloat())
            val x = c + r * cos(t).toFloat()
            val y = c + r * sin(t).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    /**
     * The Unread widget's hero background: the Home hero's gradient from [top] to [bottom] with
     * two faint cookies, like the card in the app. Corners stay square: the widget rounds them.
     */
    fun hero(context: Context, widthDp: Float, heightDp: Float, top: Int, bottom: Int, shape: Int): Bitmap {
        val (w, h) = fit(context, widthDp, heightDp)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = shape
        val big = h * 1.1f
        drawCookie(canvas, paint, w - big * 0.55f, -big * 0.35f, big)
        val small = h * 0.5f
        drawCookie(canvas, paint, -small * 0.25f, h - small * 0.7f, small)
        return bitmap
    }

    private fun drawCookie(canvas: Canvas, paint: Paint, x: Float, y: Float, size: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.drawPath(cookiePath(size), paint)
        canvas.restore()
    }

    /** A number in a cookie ([sizeDp] square), the widget's way of showing the unread count. */
    fun cookieCount(context: Context, sizeDp: Float, text: String, cookie: Int, ink: Int): Bitmap {
        val size = minOf(px(context, sizeDp), MAX_SIDE.toFloat()).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cookie }
        canvas.drawPath(cookiePath(size.toFloat()), paint)
        val textPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                typeface = sans(context)
                textAlign = Paint.Align.CENTER
                // Four digits and more get smaller so they stay inside the cookie.
                textSize = size * if (text.length <= 2) 0.46f else if (text.length == 3) 0.38f else 0.3f
            }
        val baseline = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(text, size / 2f, baseline, textPaint)
        return bitmap
    }

    /**
     * Text in the app's own fonts as a picture: [widthDp] wide, as many lines as fit in [maxLines],
     * the last one ending in an ellipsis. The picture is as tall as the text.
     */
    fun text(
        context: Context,
        text: String,
        widthDp: Float,
        textSp: Float,
        color: Int,
        serif: Boolean,
        maxLines: Int,
        lineHeight: Float = 1.2f,
    ): Bitmap {
        val width = minOf(px(context, widthDp), MAX_SIDE.toFloat()).toInt().coerceAtLeast(1)
        val scaledDensity = density(context) * context.resources.configuration.fontScale
        val paint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                typeface = if (serif) serif(context) else sans(context)
                textSize = textSp * scaledDensity
            }
        val layout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setLineSpacing(0f, lineHeight)
                .build()
        val height = layout.height.coerceIn(1, MAX_SIDE)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        layout.draw(Canvas(bitmap))
        return bitmap
    }
}
