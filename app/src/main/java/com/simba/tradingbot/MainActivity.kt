package com.simba.tradingbot

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val requestCodeOverlay = 4102

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun makeButton(textValue: String, primary: Boolean): Button {
        return Button(this).apply {
            text = textValue
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (primary) Color.BLACK else Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(if (primary) Color.rgb(163, 230, 53)
                         else Color.rgb(27, 39, 31))
                setStroke(dp(1), Color.rgb(83, 120, 64))
            }
            stateListAnimator = null
            elevation = 0f
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(7, 12, 9)
        window.navigationBarColor = Color.rgb(7, 12, 9)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(26), dp(24), dp(26), dp(22))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.rgb(7, 15, 10),
                    Color.rgb(13, 23, 16),
                    Color.rgb(5, 10, 7)
                )
            )
        }

        val topSpace = View(this)
        root.addView(topSpace, LinearLayout.LayoutParams(1, 0, 0.5f))

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.simba_logo)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            alpha = 0.86f
            contentDescription = "Simba Mini lion logo"
        }
        root.addView(logo, LinearLayout.LayoutParams(dp(220), dp(190)))

        val title = TextView(this).apply {
            text = "SIMBA MINI"
            textSize = 27f
            letterSpacing = 0.16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(4))
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "OTC MARKET COMPANION"
            textSize = 11f
            letterSpacing = 0.18f
            setTextColor(Color.rgb(163, 230, 53))
            gravity = Gravity.CENTER
        }
        root.addView(subtitle)

        val info = TextView(this).apply {
            text = "Select your market and timeframe in the floating window. Signals remain on WAIT until verified live data and a genuinely validated 98% model are available."
            textSize = 13f
            setTextColor(Color.rgb(205, 215, 207))
            gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(5), dp(22), dp(5), dp(22))
        }
        root.addView(info)

        val start = makeButton("OPEN FLOATING SIMBA", true)
        start.setOnClickListener { enableOverlay() }
        root.addView(start, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ).apply { bottomMargin = dp(12) })

        val stop = makeButton("CLOSE FLOATING SIMBA", false)
        stop.setOnClickListener {
            stopService(Intent(this, OverlayService::class.java))
        }
        root.addView(stop, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ))

        val creator = TextView(this).apply {
            text = "Created by Sean Thembani Dube"
            textSize = 10f
            setTextColor(Color.rgb(135, 153, 139))
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
        }
        root.addView(creator)

        val bottomSpace = View(this)
        root.addView(bottomSpace, LinearLayout.LayoutParams(1, 0, 0.5f))

        setContentView(root)
    }

    private fun enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, requestCodeOverlay)
            return
        }

        val service = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(service)
        } else {
            startService(service)
        }
    }

    @Deprecated("Retained for Android compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCodeOverlay &&
            Settings.canDrawOverlays(this)) {
            enableOverlay()
        }
    }
}
