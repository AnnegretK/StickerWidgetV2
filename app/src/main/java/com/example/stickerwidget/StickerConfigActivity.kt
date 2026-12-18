package com.example.stickerwidget

import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.Button
import android.widget.ImageView
import java.io.File
import java.io.FileOutputStream
import kotlin.math.atan2

class StickerConfigActivity : Activity() {

    companion object {
        private const val REQUEST_PICK_IMAGE = 1001
    }

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var selectedShape = "STAR"
    private var selectedColor = Color.parseColor("#FF595E")
    private var selectedRotation = 0f
    private var selectedScale = 1.0f

    private lateinit var previewImage: ImageView
    private lateinit var scaleDetector: ScaleGestureDetector
    private var lastAngle = 0f

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_sticker_config)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val prefs = getSharedPreferences(StickerWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        selectedShape = prefs.getString("shape_$appWidgetId", "STAR") ?: "STAR"
        selectedColor = prefs.getInt("color_$appWidgetId", Color.parseColor("#FF595E"))
        selectedRotation = prefs.getFloat("rotation_$appWidgetId", 0f)
        selectedScale = prefs.getFloat("scale_$appWidgetId", 1.0f)

        previewImage = findViewById(R.id.preview_image)
        updatePreview()

        // Galerie öffnen
        findViewById<Button>(R.id.btn_pick_image).setOnClickListener {
            val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
            }
            startActivityForResult(Intent.createChooser(pickIntent, "Sticker-Bild auswählen"), REQUEST_PICK_IMAGE)
        }

        // Zwei-Finger-Zoom
        scaleDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                selectedScale = (selectedScale * detector.scaleFactor).coerceIn(0.4f, 1.35f)
                updatePreview()
                return true
            }
        })

        // Zwei-Finger-Drehen + Zoom
        previewImage.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)

            if (event.pointerCount == 2) {
                val currentAngle = getRotationAngle(event)
                when (event.actionMasked) {
                    MotionEvent.ACTION_POINTER_DOWN -> lastAngle = currentAngle
                    MotionEvent.ACTION_MOVE -> {
                        val deltaAngle = currentAngle - lastAngle
                        selectedRotation = (selectedRotation + deltaAngle) % 360f
                        lastAngle = currentAngle
                        updatePreview()
                    }
                }
            }
            true
        }

        // Form-Buttons
        findViewById<Button>(R.id.btn_star).setOnClickListener { selectedShape = "STAR"; updatePreview() }
        findViewById<Button>(R.id.btn_heart).setOnClickListener { selectedShape = "HEART"; updatePreview() }
        findViewById<Button>(R.id.btn_circle).setOnClickListener { selectedShape = "CIRCLE"; updatePreview() }
        findViewById<Button>(R.id.btn_square).setOnClickListener { selectedShape = "SQUARE"; updatePreview() }
        findViewById<Button>(R.id.btn_triangle).setOnClickListener { selectedShape = "TRIANGLE"; updatePreview() }

        // Farb-Buttons
        findViewById<Button>(R.id.col_red).setOnClickListener { selectedColor = Color.parseColor("#FF595E"); updatePreview() }
        findViewById<Button>(R.id.col_yellow).setOnClickListener { selectedColor = Color.parseColor("#FFCA3A"); updatePreview() }
        findViewById<Button>(R.id.col_blue).setOnClickListener { selectedColor = Color.parseColor("#1982C4"); updatePreview() }
        findViewById<Button>(R.id.col_green).setOnClickListener { selectedColor = Color.parseColor("#8AC926"); updatePreview() }
        findViewById<Button>(R.id.col_purple).setOnClickListener { selectedColor = Color.parseColor("#6A4C93"); updatePreview() }
        findViewById<Button>(R.id.col_orange).setOnClickListener { selectedColor = Color.parseColor("#FF924C"); updatePreview() }

        // Speichern & Anpinnen
        findViewById<Button>(R.id.btn_save).setOnClickListener {
            prefs.edit()
                .putString("shape_$appWidgetId", selectedShape)
                .putInt("color_$appWidgetId", selectedColor)
                .putFloat("rotation_$appWidgetId", selectedRotation)
                .putFloat("scale_$appWidgetId", selectedScale)
                .apply()

            val appWidgetManager = AppWidgetManager.getInstance(this)
            StickerWidgetProvider.updateAppWidget(this, appWidgetManager, appWidgetId)

            val resultValue = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(RESULT_OK, resultValue)
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_IMAGE && resultCode == RESULT_OK) {
            val imageUri: Uri = data?.data ?: return
            saveResizedImageToInternalStorage(imageUri)
            selectedShape = "CUSTOM_IMAGE"
            updatePreview()
        }
    }

    private fun saveResizedImageToInternalStorage(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return
            val original = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (original != null) {
                val scaled = Bitmap.createScaledBitmap(original, 400, 400, true)
                val file = File(filesDir, "sticker_$appWidgetId.png")
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getRotationAngle(event: MotionEvent): Float {
        val dx = (event.getX(0) - event.getX(1)).toDouble()
        val dy = (event.getY(0) - event.getY(1)).toDouble()
        return Math.toDegrees(atan2(dy, dx)).toFloat()
    }

    private fun updatePreview() {
        val bitmap = StickerWidgetProvider.drawStickerBitmap(
            this,
            appWidgetId,
            selectedShape,
            selectedColor,
            selectedRotation,
            selectedScale
        )
        previewImage.setImageBitmap(bitmap)
    }
}

