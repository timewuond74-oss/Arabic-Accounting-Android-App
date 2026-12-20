package com.accounting.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*

class MainActivity : AppCompatActivity() {
    private lateinit var txtInputs: List<EditText>
    private lateinit var lblHeaders: List<TextView>
    private lateinit var txtMonthTitle1: TextView; private lateinit var txtMonthTitle2: TextView
    private lateinit var txtMonthVal1: EditText; private lateinit var txtMonthVal2: EditText
    private lateinit var txtYearVal1: EditText; private lateinit var txtYearVal2: EditText
    private lateinit var txtYearTitle1: TextView; private lateinit var txtYearTitle2: TextView
    private lateinit var ivSheetIcon: ImageView
    private lateinit var tableRecords: TableLayout
    private lateinit var dbHelper: DatabaseHelper
    private var currentSheet = "الايداع والسحب"
    private var currentHeaders = listOf<String>()
    private var selectedRecordId: Int? = null
    private var selectedRowView: TableRow? = null
    private var currentRecordsList = listOf<AccountingRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        dbHelper = DatabaseHelper(this)
        initViews()
        applyInteractiveRoundedStyles()
        setupSpinners()
        setupButtons()
        setupAutoDateListeners()
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 101)
        }
    }

    private fun initViews() {
        txtInputs = listOf(findViewById(R.id.txt1), findViewById(R.id.txt2), findViewById(R.id.txt3), findViewById(R.id.txt4), findViewById(R.id.txt5), findViewById(R.id.txt6))
        lblHeaders = listOf(findViewById(R.id.txt7), findViewById(R.id.txt8), findViewById(R.id.txt9), findViewById(R.id.txt10), findViewById(R.id.txt11), findViewById(R.id.txt12))
        txtMonthTitle1 = findViewById(R.id.txt13); txtMonthTitle2 = findViewById(R.id.txt14)
        txtMonthVal1 = findViewById(R.id.txt15); txtMonthVal2 = findViewById(R.id.txt16)
        txtYearVal1 = findViewById(R.id.txt18); txtYearVal2 = findViewById(R.id.txt19)
        txtYearTitle1 = findViewById(R.id.txt20); txtYearTitle2 = findViewById(R.id.txt21)
        ivSheetIcon = findViewById(R.id.ivSheetIcon)
        tableRecords = findViewById(R.id.tableRecords)

        lblHeaders.forEach { it.gravity = Gravity.CENTER }
        txtInputs.forEach { it.gravity = Gravity.CENTER }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun applyInteractiveRoundedStyles() {
        fun createInteractiveDrawable(normalColor: String, pressedColor: String, strokeColor: String, radius: Float = 24f): android.graphics.drawable.Drawable {
            val normalDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.parseColor(normalColor))
                setStroke(3, Color.parseColor(strokeColor))
            }
            val pressedDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(Color.parseColor(pressedColor))
                setStroke(3, Color.WHITE)
            }
            val states = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), pressedDrawable)
                addState(intArrayOf(), normalDrawable)
            }
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                RippleDrawable(ColorStateList.valueOf(Color.parseColor("#66FFFFFF")), states, normalDrawable)
            } else {
                states
            }
        }

        fun makeButtonTactile(btn: Button, normal: String, pressed: String, stroke: String, radius: Float = 24f) {
            btn.background = createInteractiveDrawable(normal, pressed, stroke, radius)
            btn.setTextColor(Color.WHITE)
            btn.elevation = 6f
            btn.setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80).start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                    }
                }
                false
            }
        }

        val skyBlue = "#03A9F4"
        val skyBlueDark = "#0277BD"

        makeButtonTactile(findViewById(R.id.btnSearch), skyBlue, "#0288D1", skyBlueDark, 24f)
        makeButtonTactile(findViewById(R.id.btnClear), "#5E35B1", "#4527A0", "#311B92", 24f)
        makeButtonTactile(findViewById(R.id.btnAdd), "#2E7D32", "#1B5E20", "#144D18", 24f)
        makeButtonTactile(findViewById(R.id.btnEdit), "#F57C00", "#E65100", "#BF360C", 24f)
        makeButtonTactile(findViewById(R.id.btnDelete), "#C62828", "#8E0000", "#7F0000", 24f)
        makeButtonTactile(findViewById(R.id.btnExportPdf), "#1565C0", "#0D47A1", "#082E6B", 28f)

        findViewById<Spinner>(R.id.cmbSheets).background = createInteractiveDrawable(skyBlue, "#0288D1", skyBlueDark, 26f)
        findViewById<Spinner>(R.id.cmbMonth).background = createInteractiveDrawable("#E1F5FE", "#B3E5FC", skyBlue, 22f)
        findViewById<Spinner>(R.id.cmbYear).background = createInteractiveDrawable("#E1F5FE", "#B3E5FC", skyBlue, 22f)
    }

    private fun setupAutoDateListeners() {
        val w = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val d = AccountingEngine.getAutoDate(currentSheet, txtInputs[0].text.toString(), txtInputs[1].text.toString(), txtInputs[2].text.toString())
                if (d.isNotEmpty() && txtInputs[0].text.toString() != d) txtInputs[0].setText(d)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }
        txtInputs[1].addTextChangedListener(w); txtInputs[2].addTextChangedListener(w)
    }

    private fun currentInputsRecord(id: Int = 0) = AccountingRecord(
        id = id, sheetType = currentSheet,
        col1 = txtInputs[0].text.toString().trim(), col2 = txtInputs[1].text.toString().trim(),
        col3 = txtInputs[2].text.toString().trim(), col4 = txtInputs[3].text.toString().trim(),
        col5 = txtInputs[4].text.toString().trim(), col6 = txtInputs[5].text.toString().trim()
    )

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun setupButtons() {
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            clearFields()
            findViewById<EditText>(R.id.etSearch).text.clear()
            refreshTableAndTotals()
            toast("تم مسح الحقول")
        }
        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            if (txtInputs.all { it.text.toString().isBlank() }) {
                toast("أدخل بيانات السجل أولاً")
                return@setOnClickListener
            }
            dbHelper.insertRecord(currentInputsRecord())
            clearFields()
            recalculateSheetAndRefresh()
            toast("تمت الإضافة وتصفير الحقول")
        }
        findViewById<Button>(R.id.btnEdit).setOnClickListener {
            val id = selectedRecordId
            if (id == null) {
                toast("اضغط على صف في الجدول أولاً")
                return@setOnClickListener
            }
            dbHelper.updateRecord(currentInputsRecord(id))
            clearFields()
            recalculateSheetAndRefresh()
            toast("تم التعديل وتصفير الحقول")
        }
        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            val id = selectedRecordId
            if (id == null) {
                toast("اضغط على صف في الجدول أولاً")
                return@setOnClickListener
            }
            dbHelper.deleteRecord(id)
            clearFields()
            recalculateSheetAndRefresh()
            toast("تم الحذف وتصفير الحقول")
        }
        findViewById<Button>(R.id.btnSearch).setOnClickListener {
            refreshTableAndTotals(findViewById<EditText>(R.id.etSearch).text.toString().trim())
        }
        findViewById<Button>(R.id.btnExportPdf).setOnClickListener {
            ExportManager.exportToPdf(this, currentSheet, currentHeaders, currentRecordsList)
        }
    }

    private fun setupSpinners() {
        val sheets = arrayOf("الايداع والسحب", "الحركة اليومية", "المصروفات", "التغذية", "البترول", "الديزل")
        val months = arrayOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12")
        val years = arrayOf("2025", "2026", "2027", "2028", "2029", "2030")
        val cmbSheets = findViewById<Spinner>(R.id.cmbSheets)
        val cmbMonth = findViewById<Spinner>(R.id.cmbMonth)
        val cmbYear = findViewById<Spinner>(R.id.cmbYear)

        val sheetsAdapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, sheets) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.gravity = Gravity.CENTER
                view.textAlignment = View.TEXT_ALIGNMENT_CENTER
                view.setPadding(0, 0, 0, 0)
                view.setTextColor(Color.WHITE)
                view.setTypeface(null, Typeface.BOLD)
                view.textSize = 15f
                return view
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getDropDownView(position, convertView, parent) as TextView
                view.gravity = Gravity.CENTER
                view.textAlignment = View.TEXT_ALIGNMENT_CENTER
                view.setTypeface(null, Typeface.BOLD)
                view.textSize = 15f
                return view
            }
        }

        fun createDateAdapter(items: Array<String>): ArrayAdapter<String> {
            return object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, items) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val view = super.getView(position, convertView, parent) as TextView
                    view.gravity = Gravity.CENTER
                    view.textAlignment = View.TEXT_ALIGNMENT_CENTER
                    view.setPadding(0, 0, 0, 0)
                    view.setTypeface(null, Typeface.BOLD)
                    view.textSize = 14f
                    return view
                }

                override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val view = super.getDropDownView(position, convertView, parent) as TextView
                    view.gravity = Gravity.CENTER
                    view.textAlignment = View.TEXT_ALIGNMENT_CENTER
                    view.setTypeface(null, Typeface.BOLD)
                    view.textSize = 15f
                    return view
                }
            }
        }

        cmbSheets.adapter = sheetsAdapter
        cmbMonth.adapter = createDateAdapter(months)
        cmbYear.adapter = createDateAdapter(years)

        val cal = Calendar.getInstance()
        cmbMonth.setSelection(cal.get(Calendar.MONTH))
        val yIdx = years.indexOf(cal.get(Calendar.YEAR).toString())
        if (yIdx >= 0) cmbYear.setSelection(yIdx)

        cmbSheets.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (sheets[pos] != currentSheet) updateSheetHeaders(sheets[pos])
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        val dL = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { refreshTableAndTotals() }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        cmbMonth.onItemSelectedListener = dL
        cmbYear.onItemSelectedListener = dL
        updateSheetHeaders(currentSheet)
    }

    private fun updateInteractiveSheetIcon(sheetName: String) {
        val iconRes = when (sheetName) {
            "التغذية" -> R.drawable.ic_sheet_taeenat
            "الايداع والسحب" -> R.drawable.ic_sheet_bank
            "الحركة اليومية" -> R.drawable.ic_sheet_daily
            "المصروفات" -> R.drawable.ic_sheet_expenses
            "البترول", "الديزل" -> R.drawable.ic_sheet_fuel_pump
            else -> R.drawable.ic_sheet_bank
        }
        ivSheetIcon.setImageResource(iconRes)
        ivSheetIcon.scaleX = 0.7f
        ivSheetIcon.scaleY = 0.7f
        ivSheetIcon.animate().scaleX(1f).scaleY(1f).setDuration(220).start()
    }

    private fun recalculateSheetAndRefresh() {
        val recalculated = AccountingEngine.recalculateAllRecords(currentSheet, dbHelper.getRecordsBySheet(currentSheet, "").reversed())
        for (rec in recalculated) dbHelper.updateRecord(rec)
        refreshTableAndTotals(findViewById<EditText>(R.id.etSearch).text.toString().trim())
    }

    private fun refreshTableAndTotals(q: String = "") {
        currentRecordsList = dbHelper.getRecordsBySheet(currentSheet, q)
        buildTableUI(currentRecordsList)
        val all = dbHelper.getRecordsBySheet(currentSheet, "")
        val y = findViewById<Spinner>(R.id.cmbYear).selectedItem?.toString() ?: "2026"
        val m = findViewById<Spinner>(R.id.cmbMonth).selectedItem?.toString() ?: "01"
        val monthRecords = all.filter { matchesMonthYear(it.col1, m, y) }
        val mTot = AccountingEngine.calculateTotals(currentSheet, monthRecords, y)
        txtMonthVal1.setText(String.format(Locale.ENGLISH, "%.2f", mTot.first))
        txtMonthVal2.setText(String.format(Locale.ENGLISH, "%.2f", mTot.second))
        val yTot = AccountingEngine.calculateTotals(currentSheet, all, y)
        txtYearVal1.setText(String.format(Locale.ENGLISH, "%.2f", yTot.first))
        txtYearVal2.setText(String.format(Locale.ENGLISH, "%.2f", yTot.second))
    }

    private fun matchesMonthYear(date: String, month: String, year: String): Boolean {
        val ascii = date.map { c ->
            when (c) {
                in '٠'..'٩' -> '0' + (c - '٠')
                in '۰'..'۹' -> '0' + (c - '۰')
                else -> c
            }
        }.joinToString("")
        val parts = Regex("[0-9]+").findAll(ascii).map { it.value }.toList()
        if (parts.size < 3) return false
        val y = parts.firstOrNull { it.length == 4 } ?: return false
        return y == year && parts[1].toIntOrNull() == month.toIntOrNull()
    }

    private fun rowBackground(idx: Int) = if (idx % 2 == 0) Color.WHITE else Color.parseColor("#F5F7FA")

    private fun buildTableUI(records: List<AccountingRecord>) {
        tableRecords.removeAllViews(); selectedRowView = null
        val hRow = TableRow(this).apply { setBackgroundColor(Color.parseColor("#1A237E")) }
        for (h in currentHeaders) hRow.addView(TextView(this).apply { text = h; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(24, 18, 24, 18); textSize = 14f })
        tableRecords.addView(hRow)
        records.forEachIndexed { idx, rec ->
            val row = TableRow(this)
            row.tag = idx
            row.setBackgroundColor(rowBackground(idx))
            row.setOnClickListener {
                selectedRowView?.let { prev -> prev.setBackgroundColor(rowBackground(prev.tag as? Int ?: 0)) }
                row.setBackgroundColor(Color.parseColor("#BBDEFB")); selectedRowView = row; selectedRecordId = rec.id
                txtInputs[0].setText(rec.col1); txtInputs[1].setText(rec.col2); txtInputs[2].setText(rec.col3); txtInputs[3].setText(rec.col4); txtInputs[4].setText(rec.col5); txtInputs[5].setText(rec.col6)
            }
            for (v in listOf(rec.col1, rec.col2, rec.col3, rec.col4, rec.col5, rec.col6)) row.addView(TextView(this).apply { text = if (v.isEmpty()) "-" else v; setTextColor(Color.BLACK); gravity = Gravity.CENTER; setPadding(24, 16, 24, 16); textSize = 13f })
            tableRecords.addView(row)
            tableRecords.addView(View(this).apply { layoutParams = TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, 2); setBackgroundColor(Color.parseColor("#E0E0E0")) })
        }
    }

    private fun clearFields() { txtInputs.forEach { it.text.clear() }; selectedRecordId = null; selectedRowView = null }

    private fun updateSheetHeaders(s: String) {
        currentSheet = s
        clearFields()
        updateInteractiveSheetIcon(s)
        currentHeaders = when (s) {
            "التغذية" -> listOf("التاريخ", "نوع الخصلة", "الكمية المستلمة", "الكمية المنصرفة", "مخزون", "ملاحظات")
            "المصروفات" -> listOf("التاريخ", "المشتروات", "مبلغ المشتروات", "المدفوعات", "مبلغ المدفوعات", "اجمالي اليوم")
            "الحركة اليومية" -> listOf("التاريخ", "المبالغ الواردة", "جهة التوريد", "المبالغ المنصرفة", "الجهة المستفيدة", "المتبقي")
            "الديزل", "البترول" -> listOf("التاريخ", "الكمية المستلمة", "الكمية المنصرفة", "الجهة المستفيدة", "رقم القيد", "اجمالي المتبقي")
            "الايداع والسحب" -> listOf("التاريخ", "البنك/الصرافة", "مبلغ الايداع", "مبلغ السحب", "الرصيد", "ملاحظات")
            else -> listOf("", "", "", "", "", "")
        }
        for (i in 0..5) lblHeaders[i].text = currentHeaders[i]
        val t = when (s) {
            "التغذية" -> Pair("إجمالي المستلم", "إجمالي المنصرف")
            "المصروفات" -> Pair("إجمالي المشتروات", "إجمالي المدفوعات")
            "الحركة اليومية" -> Pair("إجمالي الوارد", "إجمالي المنصرف")
            "الديزل", "البترول" -> Pair("إجمالي المستلم", "إجمالي المنصرف")
            "الايداع والسحب" -> Pair("إجمالي الإيداع", "إجمالي السحب")
            else -> Pair("الإجمالي 1", "الإجمالي 2")
        }
        txtMonthTitle1.text = "${t.first} (شهري)"; txtMonthTitle2.text = "${t.second} (شهري)"
        txtYearTitle1.text = "${t.first} (سنوي)"; txtYearTitle2.text = "${t.second} (سنوي)"
        recalculateSheetAndRefresh()
    }
}
