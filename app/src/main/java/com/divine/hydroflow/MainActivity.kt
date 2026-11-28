package com.divine.hydroflow

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.*
import java.io.File
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var db: Db
    private lateinit var body: LinearLayout
    private lateinit var nav: LinearLayout
    private lateinit var foodList: LinearLayout
    private var tab = 0
    private var meal = "Breakfast"
    private var query = ""
    private val tabNames = listOf("Home", "Remind", "Food", "Stats", "Learn", "Settings")
    private val presets = listOf("Every 15 min" to 15, "Every 30 min" to 30, "Every 1 hr" to 60,
        "Every 2 hr" to 120, "Every 3 hr" to 180)

    override fun onCreate(b: Bundle?) {
        Pal.dark = Prefs.dark(this)
        setTheme(if (Pal.dark) android.R.style.Theme_Material_NoActionBar
                 else android.R.style.Theme_Material_Light_NoActionBar)
        super.onCreate(b)
        db = Db(this)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        Reminders.armAll(this)
        window.statusBarColor = Pal.bgTop
        window.navigationBarColor = Pal.bgBot

        val root = vbox().apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Pal.bgTop, Pal.bgBot))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        body = vbox().apply { setPadding(dp(18), dp(22), dp(18), dp(24)) }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        nav = hbox().apply { setPadding(dp(4), dp(6), dp(4), dp(8)); background = rr(Pal.card, 0f) }
        root.addView(nav, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        show(0)
    }

    override fun onResume() {
        super.onResume()
        if (::body.isInitialized) show(tab)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::db.isInitialized) db.close()
    }

    private fun show(i: Int) {
        tab = i
        body.removeAllViews()
        when (i) {
            0 -> home()
            1 -> remind()
            2 -> food()
            3 -> stats()
            4 -> learn()
            else -> settings()
        }
        navBar()
    }

    private fun navBar() {
        nav.removeAllViews()
        tabNames.forEachIndexed { idx, name ->
            nav.addView(tv(name, 11f, if (idx == tab) Pal.accent else Pal.dim, idx == tab).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener { show(idx) }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun header(title: String, sub: String) {
        body.addView(vbox().apply {
            addView(tv(title, 26f, Pal.text, true))
            addView(tv(sub, 13f, Pal.dim))
        })
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun hhmm(t: Long): String =
        java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date(t))

    private fun streak(goal: Int): Int {
        var d = LocalDate.now()
        if (db.waterOn(d.toString()) < goal) d = d.minusDays(1)
        var n = 0
        while (n < 366 && db.waterOn(d.toString()) >= goal) { n++; d = d.minusDays(1) }
        return n
    }

    // ================= HOME =================
    private fun home() {
        val today = db.today()
        val ml = db.waterOn(today)
        val goal = Prefs.goal(this)
        val frac = ml.toFloat() / goal
        val pct = (frac * 100).toInt().coerceAtMost(100)
        val left = (goal - ml).coerceAtLeast(0)

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_drop)
            setColorFilter(Color.WHITE)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Pal.deep) }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
        }
        body.addView(hbox().apply {
            addView(logo)
            addView(vbox().apply {
                setPadding(dp(12), 0, 0, 0)
                addView(hbox().apply {
                    addView(tv("Hydro", 22f, Pal.text, true))
                    addView(tv("Flow", 22f, Pal.accent, true))
                })
                addView(tv("Stay hydrated. Stay healthy.", 12f, Pal.dim))
            })
        })

        val ring = Ring(this).apply { setValue(frac, "$pct%", "of goal") }
        val hero = card(18).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Pal.deep, Pal.accent))
                .apply { cornerRadius = dp(26).toFloat() }
        }
        hero.addView(hbox().apply {
            addView(vbox().apply {
                addView(tv("Today's Hydration", 14f, 0xDDFFFFFF.toInt()))
                addView(tv("$ml ml", 34f, Color.WHITE, true))
                addView(tv("of $goal ml goal", 13f, 0xCCFFFFFF.toInt()))
                addView(tv(if (left > 0) "$left ml baaki" else "Goal poora! Shabaash",
                    13f, Color.WHITE, true).apply { setPadding(0, dp(8), 0, 0) })
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(ring, LinearLayout.LayoutParams(dp(120), dp(120)))
        })
        body.addView(hero)

        body.addView(tv("Quick add", 16f, Pal.text, true).apply { setPadding(0, dp(18), 0, dp(8)) })
        body.addView(hbox().apply {
            Prefs.bottles(this@MainActivity).forEach { bottle ->
                addView(pill("+$bottle ml", Pal.card, Pal.text) { db.addWater(bottle); show(0) },
                    LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
            }
            addView(pill("Undo", Pal.card, Pal.dim) { db.undoWater(); show(0) },
                LinearLayout.LayoutParams(-2, -2))
        })

        val glasses = ml / 250
        val goalGlasses = (goal + 249) / 250
        val next = db.schedules().filter { it.enabled }.minByOrNull { it.nextAt }
        body.addView(hbox().apply {
            addView(card(12).apply {
                addView(tv("Glasses", 13f, Pal.dim))
                addView(tv("$glasses / $goalGlasses", 22f, Pal.text, true))
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
            addView(card(12).apply {
                addView(tv("Next reminder", 13f, Pal.dim))
                addView(tv(if (next != null) hhmm(next.nextAt) else "Off", 22f, Pal.text, true))
                addView(tv(next?.label ?: "Remind tab me schedule on karo", 12f, Pal.dim))
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
        })

        val s = streak(goal)
        body.addView(card().apply {
            addView(tv("Streak", 13f, Pal.dim))
            addView(tv(if (s > 0) "$s din lagatar goal poora" else "Aaj goal poora karo, streak shuru ho jayegi", 16f, Pal.text, true))
        })
    }

    // ================= REMINDERS =================
    private fun scheduleRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit): LinearLayout =
        hbox().apply {
            addView(vbox().apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(tv(title, 15f, Pal.text, true))
                addView(tv(sub, 12f, Pal.dim))
            })
            addView(Switch(this@MainActivity).apply {
                isChecked = on
                setOnCheckedChangeListener { _, v -> onChange(v) }
            })
        }

    private fun remind() {
        header("Reminders", "Preset chuno ya apna custom schedule banao. Sleep hours me reminder nahi aayega.")

        body.addView(tv("Presets", 16f, Pal.text, true).apply { setPadding(0, dp(16), 0, 0) })
        val presetCard = card(8)
        presets.forEach { (label, mins) ->
            val s = db.presetFor(mins)
            presetCard.addView(scheduleRow(label, "Pehla reminder $mins min baad", s?.enabled == true) { on ->
                if (on) Reminders.enable(this, db, s?.id, label, mins, true)
                else if (s != null) Reminders.disable(this, db, s.id)
                show(1)
            }.apply { setPadding(0, dp(8), 0, dp(8)) })
        }
        body.addView(presetCard)

        body.addView(tv("Apna custom schedule", 16f, Pal.text, true).apply { setPadding(0, dp(18), 0, 0) })
        val labelIn = input("Label (jaise Office me pani)", "Pani peena")
        val minIn = input("Har kitne minute (jaise 45)", "45", true)
        val makeCard = card(8)
        makeCard.addView(labelIn)
        makeCard.addView(minIn)
        makeCard.addView(pill("Schedule karo", Color.WHITE, 0xFF0D47A1.toInt()) {
            val m = minIn.text.toString().toIntOrNull() ?: 0
            if (m < 5) { toast("Kam se kam 5 minute rakho"); return@pill }
            Reminders.enable(this, db, null, labelIn.text.toString().ifBlank { "Custom" }, m, false)
            show(1)
        }.apply { layoutParams = lp(top = 12) })
        body.addView(makeCard)

        val custom = db.schedules().filter { !it.preset }
        if (custom.isNotEmpty()) {
            body.addView(tv("Mere schedules", 16f, Pal.text, true).apply { setPadding(0, dp(18), 0, 0) })
        }
        custom.forEach { s ->
            body.addView(card(8).apply {
                addView(scheduleRow(s.label, "Har ${s.interval} min", s.enabled) { on ->
                    if (on) Reminders.enable(this@MainActivity, db, s.id, s.label, s.interval, false)
                    else Reminders.disable(this@MainActivity, db, s.id)
                    show(1)
                })
                addView(tv("Delete schedule", 12f, Pal.red, true).apply {
                    setPadding(0, dp(8), 0, 0)
                    setOnClickListener {
                        Reminders.disable(this@MainActivity, db, s.id)
                        db.deleteSchedule(s.id)
                        show(1)
                    }
                })
            })
        }

        body.addView(tv("Sleep: ${Prefs.sleepStart(this)}:00 se ${Prefs.sleepEnd(this)}:00 tak reminder band. Settings me change karo.",
            12f, Pal.dim).apply { setPadding(0, dp(16), 0, 0) })
    }

    // ================= FOOD =================
    private fun food() {
        header("Food tracker", "Meal chuno, food select karo, grams daalo. Nutrition values estimated hain.")

        val m = db.macrosOn(db.today())
        body.addView(card(14).apply {
            addView(tv("Aaj ka total (estimated)", 13f, Pal.dim))
            addView(tv("${m[0].toInt()} kcal", 24f, Pal.text, true))
            addView(tv("Protein ${m[1].toInt()} g   Carbs ${m[2].toInt()} g   Fat ${m[3].toInt()} g", 13f, Pal.text))
        })

        body.addView(tv("Aaj ka log", 16f, Pal.text, true).apply { setPadding(0, dp(16), 0, 0) })
        val rows = db.foodOn(db.today())
        if (rows.isEmpty()) body.addView(tv("Abhi kuch add nahi kiya.", 13f, Pal.dim).apply { setPadding(0, dp(6), 0, 0) })
        rows.forEach { r ->
            body.addView(card(6).apply {
                addView(hbox().apply {
                    addView(vbox().apply {
                        layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                        addView(tv("${r.meal} · ${r.name}", 14f, Pal.text, true))
                        addView(tv("${r.grams.toInt()} g · ${r.kcal.toInt()} kcal (estimated)", 12f, Pal.dim))
                    })
                    addView(tv("Delete", 12f, Pal.red, true).apply {
                        setOnClickListener { db.deleteFood(r.id); show(2) }
                    })
                })
            })
        }

        body.addView(tv("Add food", 16f, Pal.text, true).apply { setPadding(0, dp(18), 0, 0) })
        body.addView(hbox().apply {
            listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { mt ->
                addView(tv(mt, 12f, if (mt == meal) Color.WHITE else Pal.text, true).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(10), 0, dp(10))
                    background = rr(if (mt == meal) Pal.accent else Pal.card, dp(20).toFloat())
                    setOnClickListener { meal = mt; show(2) }
                }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(4) })
            }
        }.apply { setPadding(0, dp(10), 0, 0) })

        val search = input("Food search karo (jaise rice, egg)", query).apply {
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                    query = s?.toString() ?: ""
                    fillFoodList()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        body.addView(search)
        foodList = vbox()
        body.addView(foodList)
        fillFoodList()

        body.addView(pill("+ Custom food save karo", Pal.card, Pal.accent) { customFoodDialog() }
            .apply { layoutParams = lp(top = 12) })
    }

    private fun fillFoodList() {
        foodList.removeAllViews()
        (Catalog.foods + db.customFoods())
            .filter { it.name.contains(query, ignoreCase = true) }
            .take(30)
            .forEach { f ->
                foodList.addView(card(8).apply {
                    setOnClickListener { gramsDialog(f) }
                    addView(tv(f.name, 15f, Pal.text, true))
                    addView(tv("${f.kcal.toInt()} kcal · P ${f.p}g · C ${f.c}g · F ${f.f}g per 100 g (estimated)", 12f, Pal.dim))
                })
            }
    }

    private fun gramsDialog(f: FoodDef) {
        val g = input("Grams", "100", true)
        AlertDialog.Builder(this)
            .setTitle(f.name)
            .setView(g)
            .setPositiveButton("Add") { _, _ ->
                db.addFood(meal, f, g.text.toString().toFloatOrNull() ?: 100f)
                show(2)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun customFoodDialog() {
        val box = vbox().apply { setPadding(dp(16), dp(8), dp(16), 0) }
        val n = input("Naam")
        val k = input("kcal per 100 g", "", true)
        val p = input("Protein g per 100 g", "", true)
        val c = input("Carbs g per 100 g", "", true)
        val fa = input("Fat g per 100 g", "", true)
        listOf(n, k, p, c, fa).forEach { box.addView(it) }
        AlertDialog.Builder(this)
            .setTitle("Custom food")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val name = n.text.toString().trim()
                if (name.isNotEmpty()) {
                    db.saveCustom(FoodDef(name,
                        k.text.toString().toFloatOrNull() ?: 0f,
                        p.text.toString().toFloatOrNull() ?: 0f,
                        c.text.toString().toFloatOrNull() ?: 0f,
                        fa.text.toString().toFloatOrNull() ?: 0f))
                    show(2)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ================= STATS =================
    private fun stats() {
        header("Stats", "Weekly, monthly aur achievements")
        val goal = Prefs.goal(this)
        val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
        val vals = days.map { db.waterOn(it.toString()).toFloat() }
        val labels = days.map { it.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }

        body.addView(card(14).apply {
            addView(tv("Last 7 days (ml)", 14f, Pal.dim))
            addView(Bars(this@MainActivity, vals, labels, goal.toFloat()),
                LinearLayout.LayoutParams(-1, dp(190)))
        })

        val weekAvg = vals.sum().toInt() / 7
        val monthVals = (0..29).map { db.waterOn(LocalDate.now().minusDays(it.toLong()).toString()) }
        val monthMet = monthVals.count { it >= goal }
        body.addView(hbox().apply {
            addView(card(12).apply {
                addView(tv("Week average", 12f, Pal.dim))
                addView(tv("$weekAvg ml/day", 17f, Pal.text, true))
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
            addView(card(12).apply {
                addView(tv("Last 30 din me goal", 12f, Pal.dim))
                addView(tv("$monthMet / 30 din", 17f, Pal.text, true))
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6) })
        })

        val m = db.macrosOn(db.today())
        body.addView(card(12).apply {
            addView(tv("Nutrition aaj (estimated)", 12f, Pal.dim))
            addView(tv("${m[0].toInt()} kcal · P ${m[1].toInt()}g · C ${m[2].toInt()}g · F ${m[3].toInt()}g", 15f, Pal.text, true))
        })

        val total = db.waterTotal()
        val s = streak(goal)
        body.addView(tv("Achievements", 16f, Pal.text, true).apply { setPadding(0, dp(18), 0, 0) })
        listOf(
            Triple("First sip", "Pehla glass pani piya", total > 0),
            Triple("Goal crusher", "Aaj ka goal poora", db.waterOn(db.today()) >= goal),
            Triple("3-day streak", "Teen din lagatar goal", s >= 3),
            Triple("7-day streak", "Ek hafta lagatar goal", s >= 7),
            Triple("10 litre club", "Total 10 litre pani", total >= 10000)
        ).forEach { (t, d, ok) ->
            body.addView(card(8).apply {
                addView(hbox().apply {
                    addView(vbox().apply {
                        layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                        addView(tv(t, 15f, Pal.text, true))
                        addView(tv(d, 12f, Pal.dim))
                    })
                    addView(tv(if (ok) "Unlocked" else "Locked", 12f, if (ok) Pal.good else Pal.dim, true))
                })
            })
        }

        body.addView(pill("Export data (CSV)", Pal.card, Pal.accent) { exportCsv() }
            .apply { layoutParams = lp(top = 16) })
    }

    private fun exportCsv() {
        val dir = getExternalFilesDir(null) ?: filesDir
        val f = File(dir, "hydroflow_export.csv")
        f.bufferedWriter().use { w ->
            w.write("type,date,detail,value\n")
            val today = LocalDate.now()
            for (i in 0..89) {
                val d = today.minusDays(i.toLong()).toString()
                val ml = db.waterOn(d)
                if (ml > 0) w.write("water,$d,,$ml\n")
                db.foodOn(d).forEach { r ->
                    w.write("food,$d,\"${r.meal} ${r.name} ${r.grams}g\",${r.kcal.toInt()}\n")
                }
            }
        }
        toast("Saved: ${f.absolutePath}")
    }

    // ================= LEARN =================
    private fun learn() {
        header("Nutrition guide", "Protein, carbs, fats, vitamins aur minerals. Ye general knowledge hai, medical advice nahi.")
        LearnContent.sections.forEach { s ->
            body.addView(card(14).apply {
                addView(tv(s.title, 18f, Pal.accent, true))
                addView(tv(s.body, 14f, Pal.text).apply {
                    setPadding(0, dp(8), 0, dp(8))
                    setLineSpacing(dp(3).toFloat(), 1f)
                })
                addView(tv("Kahan milta hai: ${s.foods}", 13f, Pal.dim))
            })
        }
    }

    // ================= SETTINGS =================
    private fun settings() {
        header("Settings", "Goal, bottles, sleep, theme aur permissions")

        val goalIn = input("Daily goal (ml)", Prefs.goal(this).toString(), true)
        val botIn = input("Bottle sizes (ml, comma se)", Prefs.bottles(this).joinToString(","))
        val ssIn = input("Sleep start (0-23 hour)", Prefs.sleepStart(this).toString(), true)
        val seIn = input("Wake time (0-23 hour)", Prefs.sleepEnd(this).toString(), true)

        body.addView(card(14).apply {
            addView(tv("Hydration & sleep", 16f, Pal.text, true))
            addView(goalIn); addView(botIn); addView(ssIn); addView(seIn)
            addView(pill("Save", Pal.accent, Color.WHITE) {
                Prefs.setInt(this@MainActivity, "goal", goalIn.text.toString().toIntOrNull()?.coerceIn(500, 6000) ?: 2000)
                val bl = botIn.text.toString().split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 50..2000 }
                Prefs.setStr(this@MainActivity, "bottles", (if (bl.isEmpty()) listOf(250) else bl).joinToString(","))
                Prefs.setInt(this@MainActivity, "ss", ssIn.text.toString().toIntOrNull()?.coerceIn(0, 23) ?: 23)
                Prefs.setInt(this@MainActivity, "se", seIn.text.toString().toIntOrNull()?.coerceIn(0, 23) ?: 7)
                Reminders.armAll(this@MainActivity)
                toast("Saved")
                show(5)
            }.apply { layoutParams = lp(top = 12) })
        })

        body.addView(card(14).apply {
            addView(hbox().apply {
                addView(tv("Dark mode", 15f, Pal.text, true).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                addView(Switch(this@MainActivity).apply {
                    isChecked = Pal.dark
                    setOnCheckedChangeListener { _, v ->
                        Prefs.setBool(this@MainActivity, "dark", v)
                        this@MainActivity.recreate()
                    }
                })
            })
        })

        body.addView(card(14).apply {
            addView(tv("Alerts & permissions", 16f, Pal.text, true))
            addView(pill("Test alert (notification + sound + popup)", Pal.card, Pal.text) {
                Notifier.show(this@MainActivity, "Test reminder", 0L)
            }.apply { layoutParams = lp(top = 10) })
            addView(pill("Popup permission (Display over other apps)", Pal.card, Pal.text) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }.apply { layoutParams = lp(top = 8) })
            addView(pill("Exact alarm allow karo", Pal.card, Pal.text) {
                if (Build.VERSION.SDK_INT >= 31)
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            }.apply { layoutParams = lp(top = 8) })
            addView(pill("Battery optimization band karo", Pal.card, Pal.text) {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            }.apply { layoutParams = lp(top = 8) })
        })

        body.addView(tv("HydroFlow v3.0", 12f, Pal.dim).apply { setPadding(0, dp(18), 0, 0); gravity = Gravity.CENTER })
    }
}
