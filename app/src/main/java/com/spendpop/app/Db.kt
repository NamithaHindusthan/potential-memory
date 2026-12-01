package com.spendpop.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

val CATEGORIES = listOf(
    "Food", "Groceries", "Transport", "Shopping", "Bills",
    "Rent", "Health", "Entertainment", "Friends", "Other"
)

data class Expense(
    val id: Long,
    val amount: Double,
    val payee: String,
    val category: String,
    val time: Long
)

class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "spendpop.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE expenses (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "amount REAL, payee TEXT, category TEXT, time INTEGER)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {}

    fun add(amount: Double, payee: String, category: String, time: Long = System.currentTimeMillis()) {
        val cv = ContentValues().apply {
            put("amount", amount); put("payee", payee)
            put("category", category); put("time", time)
        }
        writableDatabase.insert("expenses", null, cv)
    }

    fun delete(id: Long) {
        writableDatabase.delete("expenses", "id=?", arrayOf(id.toString()))
    }

    fun all(): List<Expense> {
        val out = mutableListOf<Expense>()
        readableDatabase.rawQuery(
            "SELECT id, amount, payee, category, time FROM expenses ORDER BY time DESC", null
        ).use { c ->
            while (c.moveToNext()) {
                out += Expense(c.getLong(0), c.getDouble(1), c.getString(2), c.getString(3), c.getLong(4))
            }
        }
        return out
    }
}
