package com.example.stickerwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.widget.RemoteViews
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class StickerWidgetProvider : AppWidgetProvider() {

    companion object {
        const val PREFS_NAME = "StickerWidgetPrefs"

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val shape = prefs.getString("shape_$appWidgetId", "STAR") ?: "STAR"
            val color = prefs.getInt("color_$appWidgetId", Color.parseColor("#FF595E"))
            val rotation = prefs.getFloat("rotation_$appWidgetId", 0f)
            val scale = prefs.getFloat("scale_$appWidgetId", 1.0f)

            val bitmap = drawStickerBitmap(context, appWidgetId, shape, color, rotation, scale)

            val views = RemoteViews(context.packageName, R.layout.widget_sticker)
            views.setImageViewBitmap(R.id.sticker_image, bitmap)

            val configIntent = Intent(context, StickerConfigActivity::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun drawStickerBitmap(
            context: Context,
            appWidgetId: Int,
            shape: String,
            fillColor: Int,
            rotationDegrees: Float,
            scale: Float
        ): Bitmap {
            val size = 512
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            canvas.save()
            canvas.scale(scale, scale, size / 2f, size / 2f)
            canvas.rotate(rotationDegrees, size / 2f, size / 2f)

            if (shape == "CUSTOM_IMAGE") {
                val imgFile = File(context.filesDir, "sticker_$appWidgetId.png")
                if (imgFile.exists()) {
                    val rawBmp = BitmapFactory.decodeFile(imgFile.absolutePath)
                    if (rawBmp != null) {
                        val pad = 65f
                        val targetRect = RectF(pad, pad, size - pad, size - pad)

                        // Weißer Sticker-Rahmen um das Foto
                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.WHITE
                            style = Paint.Style.FILL
                        }
                        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(45, 0, 0, 0)
                            style = Paint.Style.FILL
                        }

                        val borderRect = RectF(pad - 18f, pad - 18f, size - pad + 18f, size - pad + 18f)
                        val shadowRect = RectF(borderRect.left, borderRect.top + 8f, borderRect.right, borderRect.bottom + 8f)

                        canvas.drawRoundRect(shadowRect, 48f, 48f, shadowPaint)
                        canvas.drawRoundRect(borderRect, 48f, 48f, borderPaint)

                        // Bild abgerundet zuschneiden
                        val clipPath = Path().apply {
                            addRoundRect(targetRect, 36f, 36f, Path.Direction.CW)
                        }
                        canvas.clipPath(clipPath)
                        canvas.drawBitmap(rawBmp, null, targetRect, Paint(Paint.FILTER_BITMAP_FLAG))
                        canvas.restore()
                        return bitmap
                    }
                }
            }

            val path = createShapePath(shape, size.toFloat())

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(45, 0, 0, 0)
                style = Paint.Style.STROKE
                strokeWidth = 42f
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
            }

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 34f
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
            }

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillColor
                style = Paint.Style.FILL
            }

            canvas.save()
            canvas.translate(0f, 8f)
            canvas.drawPath(path, shadowPaint)
            canvas.restore()

            canvas.drawPath(path, borderPaint)
            canvas.drawPath(path, fillPaint)
            canvas.restore()

            return bitmap
        }

        private fun createShapePath(shape: String, size: Float): Path {
            val path = Path()
            val pad = 85f
            val cx = size / 2f
            val cy = size / 2f
            val r = (size / 2f) - pad

            when (shape) {
                "CIRCLE" -> path.addCircle(cx, cy, r, Path.Direction.CW)
                "SQUARE" -> {
                    val rect = RectF(pad, pad, size - pad, size - pad)
                    path.addRoundRect(rect, 65f, 65f, Path.Direction.CW)
                }
                "TRIANGLE" -> {
                    path.moveTo(cx, pad)
                    path.lineTo(size - pad, size - pad)
                    path.lineTo(pad, size - pad)
                    path.close()
                }
                "HEART" -> {
                    val w = size - pad * 2
                    val h = size - pad * 2
                    path.moveTo(cx, pad + h * 0.92f)
                    path.cubicTo(pad - w * 0.1f, pad + h * 0.55f, pad + w * 0.05f, pad, cx, pad + h * 0.28f)
                    path.cubicTo(size - pad - w * 0.05f, pad, size - pad + w * 0.1f, pad + h * 0.55f, cx, pad + h * 0.92f)
                    path.close()
                }
                "STAR" -> {
                    val points = 5
                    val innerR = r * 0.45f
                    var angle = -Math.PI / 2.0
                    val step = Math.PI / points
                    for (i in 0 until points * 2) {
                        val currR = if (i % 2 == 0) r else innerR
                        val x = (cx + cos(angle) * currR).toFloat()
                        val y = (cy + sin(angle) * currR).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        angle += step
                    }
                    path.close()
                }
            }
            return path
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        for (id in appWidgetIds) {
            prefs.remove("shape_$id").remove("color_$id").remove("rotation_$id").remove("scale_$id")
            val imgFile = File(context.filesDir, "sticker_$id.png")
            if (imgFile.exists()) imgFile.delete()
        }
        prefs.apply()
    }
}

