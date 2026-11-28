package com.divine.hydroflow

import android.app.Activity
import android.app.NotificationManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class PopupActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val id = intent.getLongExtra("id", -1L)
        val label = intent.getStringExtra("label") ?: "Pani peene ka time"
        val isTest = id == 0L
        val bottle = Prefs.bottles(this).firstOrNull() ?: 250
        val db = Db(this)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            minimumWidth = dp(290)
            setPadding(dp(24), dp(28), dp(24), dp(20))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF1E88E5.toInt(), 0xFF0A1F44.toInt())).apply { cornerRadius = dp(28).toFloat() }
        }

        card.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_drop)
            setColorFilter(Color.WHITE)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x33FFFFFF) }
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(dp(80), dp(80))
        })
        card.addView(TextView(this).apply {
            text = "Pani peene ka time!"; textSize = 22f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(4))
        })
        card.addView(TextView(this).apply {
            text = label; textSize = 14f; setTextColor(0xB3FFFFFF.toInt()); gravity = Gravity.CENTER
        })
        card.addView(TextView(this).apply {
            text = "Pi liya (+$bottle ml)"; textSize = 16f; setTextColor(0xFF0D47A1.toInt())
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(28).toFloat() }
            setPadding(dp(24), dp(14), dp(24), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) }
            setOnClickListener {
                if (!isTest) db.addWater(bottle)
                getSystemService(NotificationManager::class.java).cancel(id.toInt())
                db.close()
                finish()
            }
        })
        card.addView(TextView(this).apply {
            text = "Baad me"; textSize = 14f; setTextColor(0xB3FFFFFF.toInt()); gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(4))
            setOnClickListener { db.close(); finish() }
        })
        setContentView(card)
    }
}
