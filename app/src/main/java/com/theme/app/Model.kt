package com.theme.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

const val COLS = 4
const val ROWS = 6

enum class Kind(val label: String, val defW: Int, val defH: Int, val minW: Int, val minH: Int) {
    ANALOG_DIGITAL_WIDE("Analog and digital clock", 4, 2, 3, 2),
    ANALOG_DIGITAL_DARK("Analog and digital clock, dark", 4, 2, 3, 2),
    CLOCK_GRAY("Analog clock with digital time", 3, 2, 2, 2),
    DIGITAL_DATE("Digital clock and date", 2, 1, 2, 1),
    QUOTE_DAILY("Daily quote", 2, 2, 2, 1),
    QUOTE_STILL_BECOMING("Still becoming", 3, 1, 2, 1),
    QUOTE_CUSTOM("Custom quote", 2, 2, 2, 1),
    MUSIC_LARGE("Music player, large", 4, 2, 3, 2),
    MUSIC_DESIGN("Music player, designed", 4, 2, 3, 2),
    MUSIC_MEDIUM("Music player, medium", 2, 2, 2, 2),
    MUSIC_ICON("Music icon", 1, 1, 1, 1),
    MUSIC_CARD("Music card with art", 2, 3, 2, 3),
    MUSIC_SQUARE("Music square", 2, 2, 2, 2),
    CALENDAR_MONTH("Calendar month", 2, 2, 2, 2),
    CALENDAR_LARGE_MONTH("Calendar with large month", 2, 2, 2, 2),
    CALENDAR_WEEK("Calendar with today", 3, 2, 3, 2),
    TASKS("Task list", 4, 2, 2, 1);

    val isMusic: Boolean get() = name.startsWith("MUSIC")
    val isEditableText: Boolean get() = this == QUOTE_CUSTOM || this == TASKS
}

data class Item(
    val id: String,
    val kind: Kind,
    val page: Int,
    val col: Int,
    val row: Int,
    val w: Int,
    val h: Int,
    val text: String = "",
    val art: String = ""
)

fun newId(): String = UUID.randomUUID().toString()

fun defaultItems(): List<Item> = listOf(
    Item(newId(), Kind.ANALOG_DIGITAL_WIDE, 0, 0, 0, 4, 2),
    Item(newId(), Kind.QUOTE_DAILY, 0, 0, 2, 2, 2),
    Item(newId(), Kind.MUSIC_MEDIUM, 0, 2, 2, 2, 2),
    Item(newId(), Kind.CALENDAR_MONTH, 0, 0, 4, 2, 2),
    Item(newId(), Kind.TASKS, 0, 2, 4, 2, 2, text = "Study for MHT-CET\nGym")
)

fun fits(items: List<Item>, ignoreId: String?, page: Int, col: Int, row: Int, w: Int, h: Int): Boolean {
    if (w < 1 || h < 1 || col < 0 || row < 0 || col + w > COLS || row + h > ROWS) return false
    return items.none { o ->
        o.id != ignoreId && o.page == page &&
            col < o.col + o.w && o.col < col + w && row < o.row + o.h && o.row < row + h
    }
}

fun findSpot(items: List<Item>, page: Int, w: Int, h: Int): Pair<Int, Int>? {
    for (r in 0..(ROWS - h)) for (c in 0..(COLS - w)) {
        if (fits(items, null, page, c, r, w, h)) return c to r
    }
    return null
}

object Store {
    private const val PREFS = "theme_prefs"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadItems(ctx: Context): List<Item>? {
        val raw = prefs(ctx).getString("items", null) ?: return null
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Item(
                    id = o.getString("id"),
                    kind = Kind.valueOf(o.getString("kind")),
                    page = o.getInt("page"),
                    col = o.getInt("col"),
                    row = o.getInt("row"),
                    w = o.getInt("w"),
                    h = o.getInt("h"),
                    text = o.optString("text", ""),
                    art = o.optString("art", "")
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    fun saveItems(ctx: Context, items: List<Item>) {
        val arr = JSONArray()
        items.forEach { it ->
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("kind", it.kind.name)
                    .put("page", it.page)
                    .put("col", it.col)
                    .put("row", it.row)
                    .put("w", it.w)
                    .put("h", it.h)
                    .put("text", it.text)
                    .put("art", it.art)
            )
        }
        prefs(ctx).edit().putString("items", arr.toString()).apply()
    }

    fun loadPages(ctx: Context): Int = prefs(ctx).getInt("pages", 2)

    fun savePages(ctx: Context, pages: Int) {
        prefs(ctx).edit().putInt("pages", pages).apply()
    }

    fun loadDock(ctx: Context): List<String> =
        prefs(ctx).getString("dock", "")!!.split(",").filter { it.isNotBlank() }

    fun saveDock(ctx: Context, packages: List<String>) {
        prefs(ctx).edit().putString("dock", packages.joinToString(",")).apply()
    }
}
