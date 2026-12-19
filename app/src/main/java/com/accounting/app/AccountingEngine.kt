package com.accounting.app
import java.text.SimpleDateFormat
import java.util.*

object AccountingEngine {
    fun getAutoDate(sheetName: String, currentCol1: String, col2: String, col3: String): String {
        if (sheetName == "العملاء" || currentCol1.isNotEmpty()) return currentCol1
        if (col2.isNotEmpty() || col3.isNotEmpty()) return SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
        return ""
    }

    fun recalculateAllRecords(sheetName: String, recordsAsc: List<AccountingRecord>): List<AccountingRecord> {
        val updatedList = mutableListOf<AccountingRecord>()
        var continuousBalance = 0.0
        val expMap = mutableMapOf<String, Double>()
        val movInMap = mutableMapOf<String, Double>()
        val movOutMap = mutableMapOf<String, Double>()
        val fuelInMap = mutableMapOf<String, Double>()
        val fuelOutMap = mutableMapOf<String, Double>()

        for (rec in recordsAsc) {
            val d = rec.col1.trim()
            val c2 = rec.col2.toDoubleOrNull() ?: 0.0
            val c3 = rec.col3.toDoubleOrNull() ?: 0.0
            val c4 = rec.col4.toDoubleOrNull() ?: 0.0
            val c5 = rec.col5.toDoubleOrNull() ?: 0.0
            when (sheetName) {
                "المصروفات" -> expMap[d] = (expMap[d] ?: 0.0) + c3 + c5
                "الحركة اليومية" -> { movInMap[d] = (movInMap[d] ?: 0.0) + c2; movOutMap[d] = (movOutMap[d] ?: 0.0) + c4 }
                "الديزل", "البترول" -> { fuelInMap[d] = (fuelInMap[d] ?: 0.0) + c2; fuelOutMap[d] = (fuelOutMap[d] ?: 0.0) + c3 }
            }
        }

        for (rec in recordsAsc) {
            val d = rec.col1.trim()
            val c3 = rec.col3.toDoubleOrNull() ?: 0.0
            val c4 = rec.col4.toDoubleOrNull() ?: 0.0
            val pRec = when (sheetName) {
                "المصروفات" -> rec.copy(col6 = String.format(Locale.ENGLISH, "%.2f", expMap[d] ?: 0.0))
                "الحركة اليومية" -> rec.copy(col6 = String.format(Locale.ENGLISH, "%.2f", (movInMap[d] ?: 0.0) - (movOutMap[d] ?: 0.0)))
                "الديزل", "البترول" -> rec.copy(col6 = String.format(Locale.ENGLISH, "%.2f", (fuelInMap[d] ?: 0.0) - (fuelOutMap[d] ?: 0.0)))
                "الايداع والسحب" -> { continuousBalance += (c3 - c4); rec.copy(col5 = String.format(Locale.ENGLISH, "%.2f", continuousBalance)) }
                else -> rec
            }
            updatedList.add(pRec)
        }
        return updatedList
    }

    fun calculateTotals(sheetName: String, records: List<AccountingRecord>, filterPrefix: String): Pair<Double, Double> {
        val list = if (sheetName == "العملاء" || filterPrefix.isEmpty()) records else records.filter { it.col1.startsWith(filterPrefix) }
        var s1 = 0.0; var s2 = 0.0
        for (r in list) {
            when (sheetName) {
                "العملاء" -> { s1 += r.col4.toDoubleOrNull() ?: 0.0; s2 += r.col5.toDoubleOrNull() ?: 0.0 }
                "المصروفات" -> { s1 += r.col3.toDoubleOrNull() ?: 0.0; s2 += r.col5.toDoubleOrNull() ?: 0.0 }
                "الحركة اليومية" -> { s1 += r.col2.toDoubleOrNull() ?: 0.0; s2 += r.col4.toDoubleOrNull() ?: 0.0 }
                "الديزل", "البترول" -> { s1 += r.col2.toDoubleOrNull() ?: 0.0; s2 += r.col3.toDoubleOrNull() ?: 0.0 }
                "الايداع والسحب" -> { s1 += r.col3.toDoubleOrNull() ?: 0.0; s2 += r.col4.toDoubleOrNull() ?: 0.0 }
            }
        }
        return Pair(s1, s2)
    }
}
