package com.divine.hydroflow

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

object Pal {
    var dark = true
    val bgTop: Int get() = if (dark) 0xFF0A1F44.toInt() else 0xFFEAF2FC.toInt()
    val bgBot: Int get() = if (dark) 0xFF13306B.toInt() else 0xFFD5E5F8.toInt()
    val card: Int get() = if (dark) 0x26FFFFFF else 0xFFFFFFFF.toInt()
    val text: Int get() = if (dark) 0xFFFFFFFF.toInt() else 0xFF0B1F3A.toInt()
    val dim: Int get() = if (dark) 0xFFA9C2E4.toInt() else 0xFF5B6E8C.toInt()
    val accent = 0xFF29B6F6.toInt()
    val deep = 0xFF1565C0.toInt()
    val good = 0xFF66BB6A.toInt()
    val red = 0xFFEF5350.toInt()
}

fun rr(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

fun Context.tv(t: String, size: Float, color: Int = Pal.text, bold: Boolean = false) = TextView(this).apply {
    text = t; textSize = size; setTextColor(color)
    if (bold) typeface = Typeface.DEFAULT_BOLD
}

fun Context.vbox() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

fun Context.hbox() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }

fun Context.lp(w: Int = -1, h: Int = -2, top: Int = 0, weight: Float = 0f) =
    LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top) }

fun Context.card(top: Int = 12) = vbox().apply {
    background = rr(Pal.card, dp(20).toFloat())
    setPadding(dp(16), dp(16), dp(16), dp(16))
    layoutParams = lp(top = top)
}

fun Context.pill(t: String, bg: Int, fg: Int, onClick: () -> Unit) = TextView(this).apply {
    text = t; textSize = 14f; setTextColor(fg); gravity = Gravity.CENTER
    typeface = Typeface.DEFAULT_BOLD
    background = rr(bg, dp(24).toFloat())
    setPadding(dp(14), dp(12), dp(14), dp(12))
    setOnClickListener { onClick() }
}

fun Context.input(hint: String, value: String = "", numeric: Boolean = false) = EditText(this).apply {
    setHint(hint); setText(value)
    setTextColor(Pal.text); setHintTextColor(Pal.dim)
    background = rr(Pal.card, dp(12).toFloat())
    setPadding(dp(14), dp(12), dp(14), dp(12))
    if (numeric) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    layoutParams = lp(top = 8)
}

/** Circular progress ring with a centre label. */
class Ring(c: Context) : View(c) {
    private var frac = 0f
    private var center = ""
    private var sub = ""
    private val tr = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0x33FFFFFF; strokeCap = Paint.Cap.ROUND }
    private val pr = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0xFFFFFFFF.toInt(); strokeCap = Paint.Cap.ROUND }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt(); textAlign = Paint.Align.CENTER }
    private val rect = RectF()

    fun setValue(f: Float, c: String, s: String) {
        frac = f.coerceIn(0f, 1f); center = c; sub = s; invalidate()
    }

    override fun onDraw(cv: Canvas) {
        val w = width.toFloat()
        val sw = w * 0.09f
        tr.strokeWidth = sw; pr.strokeWidth = sw
        val i = sw / 2 + 4f
        rect.set(i, i, w - i, w - i)
        cv.drawArc(rect, 0f, 360f, false, tr)
        if (frac > 0f) cv.drawArc(rect, -90f, 360f * frac, false, pr)
        tp.textSize = w * 0.2f
        cv.drawText(center, w / 2, w / 2 + w * 0.02f, tp)
        sp.textSize = w * 0.075f
        if (sub.isNotEmpty()) cv.drawText(sub, w / 2, w / 2 + w * 0.17f, sp)
    }
}

/** Simple bar chart for daily totals. */
class Bars(c: Context, private val vals: List<Float>, private val labels: List<String>, private val goal: Float) : View(c) {
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 12f * resources.displayMetrics.density; color = Pal.dim }
    private val rect = RectF()

    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val labelH = lbl.textSize * 1.8f
        val top = 10f
        val chartH = h - labelH - top
        val n = vals.size.coerceAtLeast(1)
        val slot = w / n
        val bw = slot * 0.52f
        val mx = maxOf(goal, vals.maxOrNull() ?: 0f, 1f)
        for (i in vals.indices) {
            val v = vals[i]
            val bh = chartH * (v / mx)
            val x = i * slot + (slot - bw) / 2
            bp.color = if (v >= goal) Pal.accent else 0x665EA6E8
            rect.set(x, top + chartH - bh.coerceAtLeast(6f), x + bw, top + chartH)
            cv.drawRoundRect(rect, 12f, 12f, bp)
            cv.drawText(labels[i], x + bw / 2, h - 6f, lbl)
        }
    }
}
