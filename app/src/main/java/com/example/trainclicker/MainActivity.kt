package com.example.trainclicker

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var scoreText: TextView
    private lateinit var infoText: TextView
    private lateinit var trainName: TextView
    private lateinit var trainImage: ImageView
    private lateinit var clickBtn: Button
    private lateinit var autoBtn: Button

    private var score = 0L
    private var perClick = 1L
    private var autoRate = 0L
    private var taps = 0L

    private var trainFiles: List<String> = emptyList()
    private var shownIndex = -1
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            if (autoRate > 0) {
                score += autoRate
                refresh()
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("save", MODE_PRIVATE)
        score = prefs.getLong("score", 0)
        perClick = prefs.getLong("perClick", 1)
        autoRate = prefs.getLong("autoRate", 0)
        taps = prefs.getLong("taps", 0)

        trainFiles = (assets.list("trains") ?: emptyArray())
            .filter { it.lowercase().matches(Regex(".*\\.(jpg|jpeg|png|webp)")) }
            .sorted()

        buildUi()
        refresh()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 48, 32, 32)
            setBackgroundColor(Color.parseColor("#F4F1EA"))
        }

        scoreText = TextView(this).apply {
            textSize = 34f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
        }
        infoText = TextView(this).apply {
            textSize = 15f
            gravity = Gravity.CENTER
        }
        trainName = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 8)
        }
        trainImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setOnClickListener { onTap() }
        }
        clickBtn = Button(this).apply { setOnClickListener { buyClick() } }
        autoBtn = Button(this).apply { setOnClickListener { buyAuto() } }

        root.addView(scoreText)
        root.addView(infoText)
        root.addView(trainName)
        root.addView(
            trainImage,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )
        root.addView(clickBtn)
        root.addView(autoBtn)
        setContentView(root)
    }

    private fun onTap() {
        score += perClick
        taps++
        trainImage.animate().scaleX(0.95f).scaleY(0.95f).setDuration(40).withEndAction {
            trainImage.animate().scaleX(1f).scaleY(1f).setDuration(60).start()
        }.start()
        refresh()
    }

    private fun clickCost() = perClick * 50
    private fun autoCost() = (autoRate + 1) * 100

    private fun buyClick() {
        if (score >= clickCost()) {
            score -= clickCost()
            perClick++
            refresh()
        }
    }

    private fun buyAuto() {
        if (score >= autoCost()) {
            score -= autoCost()
            autoRate++
            refresh()
        }
    }

    private fun refresh() {
        scoreText.text = "$score tåg"
        infoText.text = "$perClick per tryck  •  $autoRate per sekund"
        clickBtn.text = "Starkare lok (+1 per tryck) – ${clickCost()}"
        autoBtn.text = "Ny lokförare (+1 per sekund) – ${autoCost()}"
        clickBtn.isEnabled = score >= clickCost()
        autoBtn.isEnabled = score >= autoCost()

        // Change train every 100 taps
        val index = if (trainFiles.isEmpty()) 0 else ((taps / 100) % trainFiles.size).toInt()
        if (index != shownIndex) {
            shownIndex = index
            showTrain(index)
        }
    }

    private fun showTrain(index: Int) {
        if (trainFiles.isEmpty()) {
            trainImage.setImageBitmap(placeholderTrain())
            trainName.text = "Lägg till foton i assets/trains/"
            return
        }
        val file = trainFiles[index]
        val bmp = decodeAsset("trains/$file", 1200)
        if (bmp != null) trainImage.setImageBitmap(bmp) else trainImage.setImageBitmap(placeholderTrain())
        trainName.text = file.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
    }

    private fun decodeAsset(path: String, maxSize: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            assets.open(path).use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: Exception) {
            null
        }
    }

    private fun placeholderTrain(): Bitmap {
        val w = 800
        val h = 450
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.parseColor("#BFE3F5"); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.color = Color.parseColor("#6B8E4E"); c.drawRect(0f, 330f, w.toFloat(), h.toFloat(), p)
        p.color = Color.DKGRAY; c.drawRect(0f, 320f, w.toFloat(), 335f, p)
        p.color = Color.parseColor("#F2F2F2"); c.drawRoundRect(RectF(60f, 160f, 740f, 310f), 30f, 30f, p)
        p.color = Color.parseColor("#1A3C8C"); c.drawRect(60f, 250f, 740f, 275f, p)
        p.color = Color.parseColor("#2B2B2B")
        for (i in 0 until 6) c.drawRect(100f + i * 105f, 185f, 175f + i * 105f, 235f, p)
        p.color = Color.BLACK
        for (i in 0 until 8) c.drawCircle(120f + i * 80f, 315f, 12f, p)
        return bmp
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(ticker, 1000)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
        prefs.edit()
            .putLong("score", score)
            .putLong("perClick", perClick)
            .putLong("autoRate", autoRate)
            .putLong("taps", taps)
            .apply()
    }
}
