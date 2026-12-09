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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AlphaAnimation
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var panel: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private var clockView: TextView? = null
    private var scanView: TextView? = null
    private var body: LinearLayout? = null
    private var signalView: TextView? = null
    private var statusView: TextView? = null
    private var probabilityView: TextView? = null
    private var signalCard: LinearLayout? = null
    private var currentState = DisplayState.WAIT

    private val gold = Color.rgb(255, 205, 25)
    private val cyan = Color.rgb(0, 190, 255)
    private val green = Color.rgb(0, 245, 75)
    private val red = Color.rgb(255, 35, 55)
    private val white = Color.WHITE
    private val markets = listOf(
        "EUR/USD OTC", "GBP/USD OTC", "USD/JPY OTC", "AUD/USD OTC", "BTC/USD OTC",
        "EUR/GBP OTC", "CAD/JPY OTC", "CHF/JPY OTC", "EUR/HUF OTC", "EUR/RUB OTC",
        "NZD/JPY OTC", "OMR/CNY OTC", "TND/USD OTC"
    )
    private val frames = listOf("5 seconds", "15 seconds", "30 seconds", "1 minute", "5 minutes",
        "15 minutes", "30 minutes", "1 hour")
    private val clockFormat = SimpleDateFormat("HH:mm:ss", Locale("en", "ZA")).apply {
        timeZone = TimeZone.getTimeZone("Africa/Johannesburg")
    }

    private enum class DisplayState { WAIT, ANALYSING, BUY, SELL }

    private val clockTask = object : Runnable {
        override fun run() {
            clockView?.text = "SAST  ${clockFormat.format(Date())}  (UTC+2)"
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
        renderState(DisplayState.WAIT)
    }

    private fun createNotification() {
        val channelId = "simba_overlay"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId, "Simba floating dashboard", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, channelId) else Notification.Builder(this)
        startForeground(41, builder.setContentTitle("Simba Mini")
            .setContentText("Floating market companion is active")
            .setSmallIcon(android.R.drawable.ic_dialog_info).build())
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun panelBackground(color: Int, fill: Int = Color.BLACK): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            setStroke(dp(2), color)
            cornerRadius = dp(17).toFloat()
        }

    private fun label(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(Color.rgb(210, 215, 220))
        setPadding(0, dp(5), 0, dp(2))
    }

    private fun spinner(items: List<String>): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(this@OverlayService,
            android.R.layout.simple_spinner_dropdown_item, items)
        setPadding(0, 0, 0, 0)
    }

    private fun addRule(parent: LinearLayout) {
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(48, 55, 62)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply {
                topMargin = dp(4)
                bottomMargin = dp(4)
            })
    }

    private fun showPanel() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = panelBackground(gold, Color.rgb(2, 3, 5))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.simba_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Simba Mini lion logo"
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(48), dp(48)))
        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }
        titleBox.addView(TextView(this).apply {
            text = "SIMBA MINI"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        })
        titleBox.addView(TextView(this).apply {
            text = "Trading Bot"
            textSize = 12f
            setTextColor(white)
        })
        header.addView(titleBox, LinearLayout.LayoutParams(0, -2, 1f))

        val minimize = TextView(this).apply {
            text = "—"
            textSize = 25f
            setTextColor(white)
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { body?.visibility =
                if (body?.visibility == View.GONE) View.VISIBLE else View.GONE }
        }
        val close = TextView(this).apply {
            text = "×"
            textSize = 27f
            setTextColor(white)
            setPadding(dp(8), 0, 0, 0)
            setOnClickListener { stopSelf() }
        }
        header.addView(minimize)
        header.addView(close)
        container.addView(header)

        val creator = TextView(this).apply {
            text = "Created by Sean Thembani Dube"
            textSize = 9f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(6))
        }
        container.addView(creator)
        addRule(container)

        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val mode = spinner(listOf("Manual market", "Auto scan 13 markets"))
        body!!.addView(label("SCAN MODE"))
        body!!.addView(mode)

        val market = spinner(markets)
        body!!.addView(label("MARKET"))
        body!!.addView(market)
        mode.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?,
                position: Int, id: Long) {
                market.isEnabled = position == 0
                market.alpha = if (position == 0) 1f else 0.45f
            }
        }

        val timeframe = spinner(frames)
        body!!.addView(label("TIMEFRAME"))
        body!!.addView(timeframe)
        addRule(body!!)

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusRow.addView(TextView(this).apply {
            text = "STATUS:"
            textSize = 11f
            setTextColor(white)
        })
        statusView = TextView(this).apply {
            text = "  ●  WAITING"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold)
            setPadding(dp(12), dp(5), 0, dp(5))
        }
        statusRow.addView(statusView)
        body!!.addView(statusRow)

        signalCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = panelBackground(gold, Color.rgb(5, 5, 7))
        }
        val lion = ImageView(this).apply {
            setImageResource(R.drawable.simba_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Neutral Simba lion"
        }
        signalCard!!.addView(lion, LinearLayout.LayoutParams(dp(64), dp(64)))
        signalView = TextView(this).apply {
            text = "WAIT  »"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(white)
        }
        signalCard!!.addView(signalView, LinearLayout.LayoutParams(0, -2, 1f))
        body!!.addView(label("SIGNAL"))
        body!!.addView(signalCard)

        probabilityView = TextView(this).apply {
            text = "✓  Probability:  --.--%"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(5))
        }
        body!!.addView(probabilityView)

        val analyze = Button(this).apply {
            text = "ANALYZE MARKET"
            isAllCaps = false
            setOnClickListener {
                val chosen = if (mode.selectedItemPosition == 1) "Auto scan: 13 OTC markets"
                    else market.selectedItem.toString()
                statusView?.text = "  ●  $chosen • ${timeframe.selectedItem}"
                renderState(DisplayState.ANALYSING)
                handler.postDelayed({
                    renderState(DisplayState.WAIT)
                    statusView?.text = "  ●  LIVE FEED UNAVAILABLE"
                }, 1800)
            }
        }
        body!!.addView(analyze, LinearLayout.LayoutParams(-1, dp(46)).apply {
            topMargin = dp(8)
        })
        body!!.addView(TextView(this).apply {
            text = "No verified Pocket Option feed. Signals locked until live data and a validated 98% model are available."
            textSize = 9f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(6), 0, dp(2))
        })
        container.addView(body)
        addRule(container)

        clockView = TextView(this).apply {
            textSize = 10f
            setTextColor(gold)
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        container.addView(clockView)

        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            dp(300), WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(10)
            y = dp(100)
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = event.rawX; touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    try { windowManager.updateViewLayout(container, params) } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }

        panel = container
        windowManager.addView(container, params)
        handler.post(clockTask)
    }

    private fun renderState(state: DisplayState) {
        currentState = state
        val accent = when (state) {
            DisplayState.WAIT -> gold
            DisplayState.ANALYSING -> cyan
            DisplayState.BUY -> green
            DisplayState.SELL -> red
        }
        val title = when (state) {
            DisplayState.WAIT -> "WAIT  »"
            DisplayState.ANALYSING -> "SCANNING MARKET..."
            DisplayState.BUY -> "BUY / CALL  »"
            DisplayState.SELL -> "SELL / PUT  »"
        }
        val status = when (state) {
            DisplayState.WAIT -> "  ●  WAITING"
            DisplayState.ANALYSING -> "  ●  ANALYSING..."
            DisplayState.BUY -> "  ●  BUY SIGNAL"
            DisplayState.SELL -> "  ●  SELL SIGNAL"
        }
        signalView?.text = title
        signalView?.setTextColor(white)
        statusView?.text = status
        statusView?.setTextColor(accent)
        probabilityView?.text = "✓  Probability:  --.--%"
        probabilityView?.setTextColor(accent)
        signalCard?.background = panelBackground(accent, Color.rgb(5, 5, 7))
        (panel?.background as? GradientDrawable)?.setStroke(dp(2), accent)

        scanView?.clearAnimation()
        if (state == DisplayState.ANALYSING) {
            val pulse = AlphaAnimation(0.35f, 1f).apply {
                duration = 500
                repeatMode = AlphaAnimation.REVERSE
                repeatCount = AlphaAnimation.INFINITE
            }
            signalView?.startAnimation(pulse)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        panel?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
