package com.accounting.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var txtInputs: List<EditText>
    private lateinit var lblHeaders: List<TextView>
    private lateinit var txtMonthTitle1: TextView
    private lateinit var txtMonthTitle2: TextView
    private lateinit var txtMonthVal1: EditText
    private lateinit var txtMonthVal2: EditText
    private lateinit var txtYearVal1: EditText
    private lateinit var txtYearVal2: EditText
    private lateinit var txtYearTitle1: TextView
    private lateinit var txtYearTitle2: TextView

    private lateinit var dbHelper: DatabaseHelper
    private var currentSheet = "العملاء"
    private var currentHeaders = listOf<String>()
    private var selectedRecordId: Int? = null
    private var currentRecordsList = listOf<AccountingRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)
        initViews()
        setupSpinners()
        setupButtons()
        setupAutoDateListeners()
    }

    private fun initViews() {
        txtInputs = listOf(
            findViewById(R.id.txt1), findViewById(R.id.txt2), findViewById(R.id.txt3),
            findViewById(R.id.txt4), findViewById(R.id.txt5), findViewById(R.id.txt6)
        )
        lblHeaders = listOf(
            findViewById(R.id.txt7), findViewById(R.id.txt8), findViewById(R.id.txt9),
            findViewById(R.id.txt10), findViewById(R.id.txt11), findViewById(R.id.txt12)
        )
        txtMonthTitle1 = findViewById(R.id.txt13)
        txtMonthTitle2 = findViewById(R.id.txt14)
        txtMonthVal1 = findViewById(R.id.txt15)
        txtMonthVal2 = findViewById(R.id.txt16)
        txtYearVal1 = findViewById(R.id.txt18)
        txtYearVal2 = findViewById(R.id.txt19)
        txtYearTitle1 = findViewById(R.id.txt20)
        txtYearTitle2 = findViewById(R.id.txt21)
    }

    private fun updateSheetHeaders(sheetName: String) {
        currentSheet = sheetName
        clearFields()
        currentHeaders = when (sheetName) {
            "العملاء" -> listOf("اسم العميل", "رقم هاتف العميل", "عنوان العميل", "دائن", "مديون", "ملاحظات")
            "المصروفات" -> listOf("التاريخ", "المشتروات", "مبلغ المشتروات", "المدفوعات", "مبلغ المدفوعات", "اجمالي اليوم")
            "الحركة اليومية" -> listOf("التاريخ", "المبالغ الواردة", "جهة التوريد", "المبالغ المنصرفة", "الجهة المستفيدة", "المتبقي")
            "الديزل", "البترول" -> listOf("التاريخ", "الكمية المستلمة", "الكمية المنصرفة", "الجهة المستفيدة", "رقم القيد", "اجمالي المتبقي")
            "الايداع والسحب" -> listOf("التاريخ", "البنك/الصرافة", "مبلغ الايداع", "مبلغ السحب", "الرصيد", "ملاحظات")
            else -> listOf("", "", "", "", "", "")
        }

        for (i in 0..5) {
            lblHeaders[i].text = currentHeaders[i]
        }

        val totalTitles = when (sheetName) {
            "العملاء" -> Pair("إجمالي الدائن", "إجمالي المديون")
            "المصروفات" -> Pair("إجمالي المشتروات", "إجمالي المدفوعات")
            "الحركة اليومية" -> Pair("إجمالي الوارد", "إجمالي المنصرف")
            "الديزل", "البترول" -> Pair("إجمالي المستلم", "إجمالي المنصرف")
            "الايداع والسحب" -> Pair("إجمالي الإيداع", "إجمالي السحب")
            else -> Pair("الإجمالي 1", "الإجمالي 2")
        }

        txtMonthTitle1.text = "${totalTitles.first} (شهري)"
        txtMonthTitle2.text = "${totalTitles.second} (شهري)"
        txtYearTitle1.text = "${totalTitles.first} (سنوي)"
        txtYearTitle2.text = "${totalTitles.second} (سنوي)"

        refreshDataAndTotals()
    }

    private fun setupAutoDateListeners() {
        val watcher = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val autoDate = AccountingEngine.getAutoDate(
                    currentSheet,
                    txtInputs[0].text.toString(),
                    txtInputs[1].text.toString(),
                    txtInputs[2].text.toString()
                )
                if (autoDate.isNotEmpty() && txtInputs[0].text.toString() != autoDate) {
                    txtInputs[0].setText(autoDate)
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }
        txtInputs[1].addTextChangedListener(watcher)
        txtInputs[2].addTextChangedListener(watcher)
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            var newRec = AccountingRecord(
                sheetType = currentSheet,
                col1 = txtInputs[0].text.toString().trim(),
                col2 = txtInputs[1].text.toString().trim(),
                col3 = txtInputs[2].text.toString().trim(),
                col4 = txtInputs[3].text.toString().trim(),
                col5 = txtInputs[4].text.toString().trim(),
                col6 = txtInputs[5].text.toString().trim()
            )
            newRec = AccountingEngine.calculateRow(currentSheet, newRec)
            dbHelper.insertRecord(newRec)
            clearFields()
            refreshDataAndTotals()
            Toast.makeText(this, "تمت الإضافة بنجاح", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnEdit).setOnClickListener {
            val id = selectedRecordId
            if (id == null) {
                Toast.makeText(this, "اختر صفاً من القائمة أولاً للتعديل", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            var updatedRec = AccountingRecord(
                id = id,
                sheetType = currentSheet,
                col1 = txtInputs[0].text.toString().trim(),
                col2 = txtInputs[1].text.toString().trim(),
                col3 = txtInputs[2].text.toString().trim(),
                col4 = txtInputs[3].text.toString().trim(),
                col5 = txtInputs[4].text.toString().trim(),
                col6 = txtInputs[5].text.toString().trim()
            )
            updatedRec = AccountingEngine.calculateRow(currentSheet, updatedRec)
            dbHelper.updateRecord(updatedRec)
            clearFields()
            refreshDataAndTotals()
            Toast.makeText(this, "تم التعديل بنجاح", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            val id = selectedRecordId
            if (id == null) {
                Toast.makeText(this, "اختر صفاً من القائمة أولاً للحذف", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            dbHelper.deleteRecord(id)
            clearFields()
            refreshDataAndTotals()
            Toast.makeText(this, "تم الحذف بنجاح", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnSearch).setOnClickListener {
            val q = findViewById<EditText>(R.id.etSearch).text.toString().trim()
            refreshDataAndTotals(q)
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            clearFields()
            findViewById<EditText>(R.id.etSearch).text.clear()
            refreshDataAndTotals()
        }

        findViewById<Button>(R.id.btnExportExcel).setOnClickListener {
            ExportManager.exportToExcel(this, currentSheet, currentHeaders, currentRecordsList)
        }

        findViewById<Button>(R.id.btnExportPdf).setOnClickListener {
            ExportManager.exportToPdf(this, currentSheet, currentHeaders, currentRecordsList)
        }
    }

    private fun setupSpinners() {
        val sheets = arrayOf("العملاء", "المصروفات", "الحركة اليومية", "الديزل", "البترول", "الايداع والسحب")
        val months = arrayOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12")
        val years = arrayOf("2025", "2026", "2027", "2028", "2029", "2030")

        val cmbSheets = findViewById<Spinner>(R.id.cmbSheets)
        val cmbMonth = findViewById<Spinner>(R.id.cmbMonth)
        val cmbYear = findViewById<Spinner>(R.id.cmbYear)

        cmbSheets.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sheets)
        cmbMonth.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, months)
        cmbYear.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, years)

        val cal = Calendar.getInstance()
        cmbMonth.setSelection(cal.get(Calendar.MONTH))
        val currentYearStr = cal.get(Calendar.YEAR).toString()
        val yearIndex = years.indexOf(currentYearStr)
        if (yearIndex >= 0) cmbYear.setSelection(yearIndex)

        cmbSheets.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                updateSheetHeaders(sheets[pos])
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }

        val dateListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                refreshDataAndTotals()
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
        cmbMonth.onItemSelectedListener = dateListener
        cmbYear.onItemSelectedListener = dateListener

        findViewById<ListView>(R.id.listViewRecords).setOnItemClickListener { _, _, position, _ ->
            val rec = currentRecordsList[position]
            selectedRecordId = rec.id
            txtInputs[0].setText(rec.col1)
            txtInputs[1].setText(rec.col2)
            txtInputs[2].setText(rec.col3)
            txtInputs[3].setText(rec.col4)
            txtInputs[4].setText(rec.col5)
            txtInputs[5].setText(rec.col6)
        }
    }

    private fun refreshDataAndTotals(searchQuery: String = "") {
        currentRecordsList = dbHelper.getRecordsBySheet(currentSheet, searchQuery)

        val displayList = currentRecordsList.map {
            "${it.col1} | ${it.col2} | ${it.col3} | ${it.col4} | ${it.col5} | ${it.col6}"
        }
        val listView = findViewById<ListView>(R.id.listViewRecords)
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)

        val selectedYear = findViewById<Spinner>(R.id.cmbYear).selectedItem?.toString() ?: "2026"
        val selectedMonth = findViewById<Spinner>(R.id.cmbMonth).selectedItem?.toString() ?: "01"

        val monthTotals = AccountingEngine.calculateTotals(currentSheet, currentRecordsList, "$selectedYear-$selectedMonth")
        txtMonthVal1.setText(String.format(Locale.ENGLISH, "%.2f", monthTotals.first))
        txtMonthVal2.setText(String.format(Locale.ENGLISH, "%.2f", monthTotals.second))

        val yearTotals = AccountingEngine.calculateTotals(currentSheet, currentRecordsList, selectedYear)
        txtYearVal1.setText(String.format(Locale.ENGLISH, "%.2f", yearTotals.first))
        txtYearVal2.setText(String.format(Locale.ENGLISH, "%.2f", yearTotals.second))
    }

    private fun clearFields() {
        txtInputs.forEach { it.text.clear() }
        selectedRecordId = null
    }
}
