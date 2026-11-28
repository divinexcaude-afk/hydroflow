package com.divine.hydroflow

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

data class Sched(val id: Long, val label: String, val interval: Int, val preset: Boolean, val enabled: Boolean, val nextAt: Long)
data class FoodDef(val name: String, val kcal: Float, val p: Float, val c: Float, val f: Float) // per 100 g, estimated
data class FoodRow(val id: Long, val meal: String, val name: String, val grams: Float, val kcal: Float, val p: Float, val c: Float, val f: Float)

class Db(ctx: Context) : SQLiteOpenHelper(ctx, "hydroflow.db", null, 1) {
    override fun onCreate(d: SQLiteDatabase) {
        d.execSQL("CREATE TABLE water(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, date TEXT, ml INTEGER)")
        d.execSQL("CREATE TABLE food(id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER, date TEXT, meal TEXT, name TEXT, grams REAL, kcal REAL, p REAL, c REAL, f REAL)")
        d.execSQL("CREATE TABLE custom_food(name TEXT PRIMARY KEY, kcal REAL, p REAL, c REAL, f REAL)")
        d.execSQL("CREATE TABLE schedule(id INTEGER PRIMARY KEY AUTOINCREMENT, label TEXT, interval_min INTEGER, preset INTEGER, enabled INTEGER, next_at INTEGER)")
    }
    override fun onUpgrade(d: SQLiteDatabase, a: Int, b: Int) {}

    private fun q(sql: String, args: Array<String>): Cursor = readableDatabase.rawQuery(sql, args)
    private fun now() = System.currentTimeMillis()
    fun today(): String = LocalDate.now().toString()

    // ---- water ----
    fun addWater(ml: Int) = writableDatabase.insert("water", null, ContentValues().apply {
        put("ts", now()); put("date", today()); put("ml", ml) })

    fun undoWater() = writableDatabase.execSQL(
        "DELETE FROM water WHERE id=(SELECT MAX(id) FROM water WHERE date=?)", arrayOf<Any>(today()))

    fun waterOn(date: String): Int = q("SELECT COALESCE(SUM(ml),0) FROM water WHERE date=?", arrayOf(date)).use { it.moveToFirst(); it.getInt(0) }
    fun waterTotal(): Int = q("SELECT COALESCE(SUM(ml),0) FROM water", arrayOf<String>()).use { it.moveToFirst(); it.getInt(0) }

    // ---- food ----
    fun addFood(meal: String, d: FoodDef, grams: Float) {
        val k = grams / 100f
        writableDatabase.insert("food", null, ContentValues().apply {
            put("ts", now()); put("date", today()); put("meal", meal); put("name", d.name); put("grams", grams)
            put("kcal", d.kcal * k); put("p", d.p * k); put("c", d.c * k); put("f", d.f * k)
        })
    }

    fun foodOn(date: String): List<FoodRow> {
        val out = mutableListOf<FoodRow>()
        q("SELECT id,meal,name,grams,kcal,p,c,f FROM food WHERE date=? ORDER BY ts", arrayOf(date)).use { c ->
            while (c.moveToNext()) out.add(FoodRow(c.getLong(0), c.getString(1), c.getString(2),
                c.getFloat(3), c.getFloat(4), c.getFloat(5), c.getFloat(6), c.getFloat(7)))
        }
        return out
    }

    fun deleteFood(id: Long) = writableDatabase.delete("food", "id=?", arrayOf(id.toString()))

    fun macrosOn(date: String): FloatArray =
        q("SELECT COALESCE(SUM(kcal),0),COALESCE(SUM(p),0),COALESCE(SUM(c),0),COALESCE(SUM(f),0) FROM food WHERE date=?", arrayOf(date))
            .use { it.moveToFirst(); floatArrayOf(it.getFloat(0), it.getFloat(1), it.getFloat(2), it.getFloat(3)) }

    fun saveCustom(d: FoodDef) = writableDatabase.insertWithOnConflict("custom_food", null, ContentValues().apply {
        put("name", d.name); put("kcal", d.kcal); put("p", d.p); put("c", d.c); put("f", d.f) }, SQLiteDatabase.CONFLICT_REPLACE)

    fun customFoods(): List<FoodDef> {
        val out = mutableListOf<FoodDef>()
        q("SELECT name,kcal,p,c,f FROM custom_food ORDER BY name", arrayOf<String>()).use { c ->
            while (c.moveToNext()) out.add(FoodDef(c.getString(0), c.getFloat(1), c.getFloat(2), c.getFloat(3), c.getFloat(4)))
        }
        return out
    }

    // ---- schedules ----
    fun schedules(): List<Sched> {
        val out = mutableListOf<Sched>()
        q("SELECT id,label,interval_min,preset,enabled,next_at FROM schedule ORDER BY interval_min,id", arrayOf<String>()).use { c ->
            while (c.moveToNext()) out.add(Sched(c.getLong(0), c.getString(1), c.getInt(2), c.getInt(3) == 1, c.getInt(4) == 1, c.getLong(5)))
        }
        return out
    }
    fun schedule(id: Long): Sched? = schedules().find { it.id == id }
    fun presetFor(interval: Int): Sched? = schedules().find { it.preset && it.interval == interval }

    fun insertSchedule(label: String, interval: Int, preset: Boolean, next: Long): Long =
        writableDatabase.insert("schedule", null, ContentValues().apply {
            put("label", label); put("interval_min", interval); put("preset", if (preset) 1 else 0)
            put("enabled", 1); put("next_at", next) })

    fun updateSchedule(id: Long, enabled: Boolean, next: Long) =
        writableDatabase.update("schedule", ContentValues().apply {
            put("enabled", if (enabled) 1 else 0); put("next_at", next) }, "id=?", arrayOf(id.toString()))

    fun deleteSchedule(id: Long) = writableDatabase.delete("schedule", "id=?", arrayOf(id.toString()))
}

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("hf", Context.MODE_PRIVATE)
    fun goal(c: Context) = p(c).getInt("goal", 2000)
    fun sleepStart(c: Context) = p(c).getInt("ss", 23)
    fun sleepEnd(c: Context) = p(c).getInt("se", 7)
    fun dark(c: Context) = p(c).getBoolean("dark", true)
    fun bottles(c: Context): List<Int> =
        (p(c).getString("bottles", "150,250,500") ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(250) }
    fun setInt(c: Context, k: String, v: Int) = p(c).edit().putInt(k, v).apply()
    fun setBool(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()
    fun setStr(c: Context, k: String, v: String) = p(c).edit().putString(k, v).apply()
}

object Catalog {
    // Approximate values per 100 g. Estimated only, not lab data.
    val foods = listOf(
        FoodDef("Boiled rice", 130f, 2.7f, 28f, 0.3f),
        FoodDef("Wheat roti", 264f, 8.7f, 50f, 3.5f),
        FoodDef("Dal (cooked lentils)", 116f, 9f, 20f, 0.4f),
        FoodDef("Paneer", 265f, 18f, 1.2f, 21f),
        FoodDef("Grilled chicken breast", 165f, 31f, 0f, 3.6f),
        FoodDef("Boiled egg", 155f, 13f, 1.1f, 11f),
        FoodDef("Toned milk", 58f, 3.4f, 4.8f, 3f),
        FoodDef("Plain curd", 61f, 3.5f, 4.7f, 3.3f),
        FoodDef("Banana", 89f, 1.1f, 23f, 0.3f),
        FoodDef("Apple", 52f, 0.3f, 14f, 0.2f),
        FoodDef("Oats (dry)", 389f, 17f, 66f, 7f),
        FoodDef("Whole wheat bread", 247f, 13f, 41f, 3.4f),
        FoodDef("Boiled potato", 87f, 1.9f, 20f, 0.1f),
        FoodDef("Broccoli", 34f, 2.8f, 7f, 0.4f),
        FoodDef("Almonds", 579f, 21f, 22f, 50f),
        FoodDef("Peanut butter", 588f, 25f, 20f, 50f),
        FoodDef("Whey protein (per 100 g)", 380f, 80f, 8f, 5f)
    )
}
