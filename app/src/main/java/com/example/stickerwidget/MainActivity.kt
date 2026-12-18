package com.example.stickerwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnPinWidget = findViewById<Button>(R.id.btn_pin_widget)
        btnPinWidget.setOnClickListener {
            pinStickerWidget()
        }
    }

    private fun pinStickerWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val myProvider = ComponentName(this, StickerWidgetProvider::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(myProvider, null, null)
        } else {
            Toast.makeText(
                this,
                "Halte deinen Homescreen gedrückt und wähle 'Widgets' -> 'Sticker Widget'.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

