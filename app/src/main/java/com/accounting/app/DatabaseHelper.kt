package com.accounting.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, "AccountingDB", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sheetType TEXT,
                col1 TEXT,
                col2 TEXT,
                col3 TEXT,
                col4 TEXT,
                col5 TEXT,
                col6 TEXT
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS records")
        onCreate(db)
    }

    fun insertRecord(rec: AccountingRecord): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("sheetType", rec.sheetType)
            put("col1", rec.col1)
            put("col2", rec.col2)
            put("col3", rec.col3)
            put("col4", rec.col4)
            put("col5", rec.col5)
            put("col6", rec.col6)
        }
        return db.insert("records", null, values)
    }

    fun updateRecord(rec: AccountingRecord): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("col1", rec.col1)
            put("col2", rec.col2)
            put("col3", rec.col3)
            put("col4", rec.col4)
            put("col5", rec.col5)
            put("col6", rec.col6)
        }
        return db.update("records", values, "id=?", arrayOf(rec.id.toString()))
    }

    fun deleteRecord(id: Int): Int {
        val db = writableDatabase
        return db.delete("records", "id=?", arrayOf(id.toString()))
    }

    fun getRecordsBySheet(sheetType: String, searchQuery: String = ""): List<AccountingRecord> {
        val list = mutableListOf<AccountingRecord>()
        val db = readableDatabase
        val query = if (searchQuery.isEmpty()) {
            "SELECT * FROM records WHERE sheetType = ? ORDER BY id DESC"
        } else {
            "SELECT * FROM records WHERE sheetType = ? AND (col1 LIKE ? OR col2 LIKE ? OR col3 LIKE ? OR col4 LIKE ? OR col5 LIKE ? OR col6 LIKE ?) ORDER BY id DESC"
        }
        val args = if (searchQuery.isEmpty()) {
            arrayOf(sheetType)
        } else {
            val q = "%$searchQuery%"
            arrayOf(sheetType, q, q, q, q, q, q)
        }

        val cursor = db.rawQuery(query, args)
        if (cursor.moveToFirst()) {
            do {
                list.add(
                    AccountingRecord(
                        id = cursor.getInt(0),
                        sheetType = cursor.getString(1),
                        col1 = cursor.getString(2),
                        col2 = cursor.getString(3),
                        col3 = cursor.getString(4),
                        col4 = cursor.getString(5),
                        col5 = cursor.getString(6),
                        col6 = cursor.getString(7)
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }
}
