package com.simba.tradingbot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.os.Handler
import android.os.Looper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var panel: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private val clockFormat = SimpleDateFormat("HH:mm:ss", Locale("en", "ZA")).apply {
        timeZone = TimeZone.getTimeZone("Africa/Johannesburg")
    }
    private var clockView: TextView? = null

    private val markets = listOf(
        "EUR/USD OTC", "GBP/USD OTC", "USD/JPY OTC", "AUD/USD OTC", "BTC/USD OTC",
        "EUR/GBP OTC", "CAD/JPY OTC", "CHF/JPY OTC", "EUR/HUF OTC", "EUR/RUB OTC",
        "NZD/JPY OTC", "OMR/CNY OTC", "TND/USD OTC"
    )
    private val frames = listOf("5 seconds", "15 seconds", "30 seconds", "1 minute", "5 minutes")
    private val clockTask = object : Runnable {
        override fun run() {
            clockView?.text = "SAST  ${clockFormat.format(Date())}"
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun createNotification() {
        val channelId = "simba_overlay"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Simba floating dashboard", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
        startForeground(41, builder.setContentTitle("Simba Mini")
            .setContentText("Floating market companion is active")
            .setSmallIcon(android.R.drawable.ic_dialog_info).build())
    }

    private fun label(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(Color.rgb(183, 197, 185))
        setPadding(0, 7, 0, 3)
    }

    private fun spinner(items: List<String>): Spinner {
        return Spinner(this).apply {
            adapter = ArrayAdapter(this@OverlayService, android.R.layout.simple_spinner_dropdown_item, items)
            setPadding(0, 0, 0, 0)
        }
    }

    private fun showPanel() {
        val bg = GradientDrawable().apply {
            setColor(Color.rgb(18, 28, 21))
            setStroke(1, Color.rgb(70, 91, 68))
            cornerRadius = 18f
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 10, 12, 10)
            background = bg
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.simba_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        header.addView(logo, LinearLayout.LayoutParams(42, 42))
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8, 0, 0, 0) }
        val title = TextView(this).apply {
            text = "SIMBA MINI  •  DRAG"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(181, 243, 106))
        }
        clockView = TextView(this).apply { textSize = 10f; setTextColor(Color.LTGRAY) }
        titleBox.addView(title); titleBox.addView(clockView)
        header.addView(titleBox, LinearLayout.LayoutParams(0, -2, 1f))
        val close = TextView(this).apply {
            text = "×"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(8, 0, 2, 0)
            setOnClickListener { stopSelf() }
        }
        header.addView(close)
        container.addView(header)

        val mode = spinner(listOf("Manual market", "Auto scan 13 markets"))
        container.addView(label("SCAN MODE")); container.addView(mode)
        val market = spinner(markets)
        container.addView(label("MARKET")); container.addView(market)
        mode.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                market.isEnabled = position == 0
                market.alpha = if (position == 0) 1f else 0.45f
            }
        }
        val timeframe = spinner(frames)
        container.addView(label("TIMEFRAME")); container.addView(timeframe)

        val signal = TextView(this).apply {
            text = "WAIT"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(255, 209, 102))
            setPadding(0, 8, 0, 0)
        }
        val status = TextView(this).apply {
            text = "Live market feed not connected\nBUY / SELL locked — validated 98% model unavailable"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, 8)
        }
        val analyze = Button(this).apply {
            text = "ANALYZE MARKET"
            isAllCaps = false
            setOnClickListener {
                signal.text = "WAIT"
                status.text = "${if (mode.selectedItemPosition == 1) "Auto scan" else market.selectedItem} • ${timeframe.selectedItem}\nNo verified live feed or validated model. No trade signal."
            }
        }
        container.addView(signal); container.addView(status); container.addView(analyze)
        val creator = TextView(this).apply {
            text = "Created by Sean Thembani Dube"
            textSize = 8f
            gravity = Gravity.END
            setTextColor(Color.rgb(135, 153, 139))
            setPadding(0, 5, 0, 0)
        }
        container.addView(creator)

        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            dp(278), WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(10); y = dp(110) }

        var startX = 0; var startY = 0; var touchX = 0f; var touchY = 0f
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; touchX = event.rawX; touchY = event.rawY; true }
                MotionEvent.ACTION_MOVE -> { params.x = startX + (event.rawX - touchX).toInt(); params.y = startY + (event.rawY - touchY).toInt(); windowManager.updateViewLayout(container, params); true }
                else -> false
            }
        }
        panel = container
        windowManager.addView(container, params)
        handler.post(clockTask)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(clockTask)
        panel?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
