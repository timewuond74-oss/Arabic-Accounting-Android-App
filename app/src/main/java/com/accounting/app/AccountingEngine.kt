package com.accounting.app

import java.text.SimpleDateFormat
import java.util.*

object AccountingEngine {

    fun getAutoDate(sheetName: String, currentCol1: String, col2: String, col3: String): String {
        if (sheetName == "العملاء") return currentCol1
        if (currentCol1.isNotEmpty()) return currentCol1
        if (col2.isNotEmpty() || col3.isNotEmpty()) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            return sdf.format(Date())
        }
        return ""
    }

    fun calculateRow(sheetName: String, record: AccountingRecord): AccountingRecord {
        val c2 = record.col2.toDoubleOrNull() ?: 0.0
        val c3 = record.col3.toDoubleOrNull() ?: 0.0
        val c4 = record.col4.toDoubleOrNull() ?: 0.0
        val c5 = record.col5.toDoubleOrNull() ?: 0.0

        return when (sheetName) {
            "العملاء" -> record
            "المصروفات" -> {
                val totalDay = c3 + c5
                record.copy(col6 = String.format(Locale.ENGLISH, "%.2f", totalDay))
            }
            "الحركة اليومية" -> {
                val remaining = c2 - c4
                record.copy(col6 = String.format(Locale.ENGLISH, "%.2f", remaining))
            }
            "الديزل", "البترول" -> {
                val fuelRemaining = c2 - c3
                record.copy(col6 = String.format(Locale.ENGLISH, "%.2f", fuelRemaining))
            }
            "الايداع والسحب" -> {
                val balance = c3 - c4
                record.copy(col5 = String.format(Locale.ENGLISH, "%.2f", balance))
            }
            else -> record
        }
    }

    fun calculateTotals(sheetName: String, records: List<AccountingRecord>, filterPrefix: String): Pair<Double, Double> {
        val filteredList = if (sheetName == "العملاء" || filterPrefix.isEmpty()) {
            records
        } else {
            records.filter { it.col1.startsWith(filterPrefix) }
        }

        var sum1 = 0.0
        var sum2 = 0.0

        for (rec in filteredList) {
            when (sheetName) {
                "العملاء" -> {
                    sum1 += rec.col4.toDoubleOrNull() ?: 0.0
                    sum2 += rec.col5.toDoubleOrNull() ?: 0.0
                }
                "المصروفات" -> {
                    sum1 += rec.col3.toDoubleOrNull() ?: 0.0
                    sum2 += rec.col5.toDoubleOrNull() ?: 0.0
                }
                "الحركة اليومية" -> {
                    sum1 += rec.col2.toDoubleOrNull() ?: 0.0
                    sum2 += rec.col4.toDoubleOrNull() ?: 0.0
                }
                "الديزل", "البترول" -> {
                    sum1 += rec.col2.toDoubleOrNull() ?: 0.0
                    sum2 += rec.col3.toDoubleOrNull() ?: 0.0
                }
                "الايداع والسحب" -> {
                    sum1 += rec.col3.toDoubleOrNull() ?: 0.0
                    sum2 += rec.col4.toDoubleOrNull() ?: 0.0
                }
            }
        }
        return Pair(sum1, sum2)
    }
}
