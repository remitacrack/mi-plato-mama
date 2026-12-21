package com.ivan.miplato

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {

    companion object {
        const val APP_URL = "https://claude.ai/artifact/8PMDTNcm4yQcDeQpP7wsU1"
        val PERMS = setOf(HealthPermission.getReadPermission(StepsRecord::class))
        val PLUM = Color.parseColor("#4A1D5E")
        val PINK = Color.parseColor("#FF4F81")
        val SUN = Color.parseColor("#FFD23F")
        val SOFT = Color.parseColor("#ECDCF3")
    }

    private lateinit var status: TextView
    private lateinit var big: TextView

    private val askPerms = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(PERMS)) syncAndOpen()
        else status.text = "Sin permiso para leer los pasos.\nPuedes abrir la app igual y escribirlos a mano."
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun pill(text: String, bg: Int, fg: Int, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 17f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(fg)
        background = GradientDrawable().apply { cornerRadius = dp(28).toFloat(); setColor(bg) }
        stateListAnimator = null
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(56)).apply { topMargin = dp(12) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = PLUM
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(40), dp(28), dp(40))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(PLUM, Color.parseColor("#7B2CBF")))
        }
        root.addView(TextView(this).apply {
            text = "Mi plato del día 🌸"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Tus pasos de hoy"
            textSize = 16f
            setTextColor(SOFT)
            gravity = Gravity.CENTER
            setPadding(0, dp(28), 0, dp(10))
        })
        big = TextView(this).apply {
            text = "…"
            textSize = 44f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(PLUM)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(SUN); setStroke(dp(8), PINK)
            }
            layoutParams = LinearLayout.LayoutParams(dp(200), dp(200)).apply { gravity = Gravity.CENTER_HORIZONTAL }
        }
        root.addView(big)
        status = TextView(this).apply {
            text = "Leyendo tus pasos…"
            textSize = 16f
            setTextColor(SOFT)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(12))
        }
        root.addView(status)
        root.addView(pill("👟 Guardar pasos y abrir", PINK, Color.WHITE) { start() })
        root.addView(pill("Abrir sin pasos", Color.parseColor("#33FFFFFF"), Color.WHITE) { open(null) })
        setContentView(root, LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        big.scaleX = 0.6f; big.scaleY = 0.6f; big.alpha = 0f
        big.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(600).start()
        start()
    }

    private fun start() {
        when (HealthConnectClient.getSdkStatus(this)) {
            HealthConnectClient.SDK_AVAILABLE -> lifecycleScope.launch {
                val client = HealthConnectClient.getOrCreate(this@MainActivity)
                val have = client.permissionController.getGrantedPermissions()
                if (have.containsAll(PERMS)) syncAndOpen() else askPerms.launch(PERMS)
            }
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                big.text = "—"
                status.text = "Instala o actualiza Health Connect desde Play Store para contar los pasos."
                try {
                    startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=com.google.android.apps.healthdata")))
                } catch (_: Exception) { }
            }
            else -> { big.text = "—"; status.text = "Este celular no tiene Health Connect.\nAbre la app y escribe los pasos a mano." }
        }
    }

    private fun syncAndOpen() {
        lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(this@MainActivity)
                val zone = ZoneId.systemDefault()
                val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
                val res = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfDay, Instant.now())
                    )
                )
                val steps = res[StepsRecord.COUNT_TOTAL] ?: 0L
                big.text = "%,d".format(steps)
                status.text = "¡Muy bien! Guardando y abriendo tu diario…"
                delay(1200)
                open(steps)
            } catch (e: Exception) {
                big.text = "—"
                status.text = "No pude leer los pasos. Abre la app y escríbelos a mano."
            }
        }
    }

    private fun open(steps: Long?) {
        val url = if (steps != null) "$APP_URL#pasos-$steps" else APP_URL
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
