package com.ivan.miplato

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            setPadding(48, 48, 48, 48)
            textSize = 16f
            text = "Mi plato 🌸 solo lee tus pasos del día desde Health Connect para enviarlos a tu diario de comidas. " +
                "No los guarda en este celular ni los comparte con nadie más."
        })
    }
}
