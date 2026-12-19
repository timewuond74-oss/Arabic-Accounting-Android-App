package com.accounting.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val prefs = getSharedPreferences("AccountingAuthPrefs", Context.MODE_PRIVATE)
        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvChangePassword = findViewById<TextView>(R.id.tvChangePassword)

        if (prefs.contains("saved_password")) {
            etPassword.hint = "كلمة المرور"
        }

        btnLogin.setOnClickListener {
            val user = etUsername.text.toString().trim()
            val pass = etPassword.text.toString().trim()
            val currentSavedPass = prefs.getString("saved_password", "1234")

            if (user == "admin" && pass == currentSavedPass) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "بيانات الدخول غير صحيحة", Toast.LENGTH_SHORT).show()
            }
        }

        tvChangePassword.setOnClickListener {
            showChangePasswordDialog(prefs, etPassword)
        }
    }

    private fun showChangePasswordDialog(
        prefs: android.content.SharedPreferences,
        etPasswordMain: EditText
    ) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        }

        val etOldPass = EditText(this).apply {
            hint = "كلمة المرور الحالية"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etNewPass = EditText(this).apply {
            hint = "كلمة المرور الجديدة"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etConfirmPass = EditText(this).apply {
            hint = "تأكيد كلمة المرور الجديدة"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        layout.addView(etOldPass)
        layout.addView(etNewPass)
        layout.addView(etConfirmPass)

        AlertDialog.Builder(this)
            .setTitle("تغيير كلمة المرور")
            .setView(layout)
            .setPositiveButton("حفظ") { _, _ ->
                val oldPass = etOldPass.text.toString().trim()
                val newPass = etNewPass.text.toString().trim()
                val confirmPass = etConfirmPass.text.toString().trim()
                val currentSavedPass = prefs.getString("saved_password", "1234")

                when {
                    oldPass != currentSavedPass -> {
                        Toast.makeText(this, "كلمة المرور الحالية غير صحيحة", Toast.LENGTH_SHORT).show()
                    }
                    newPass.isEmpty() -> {
                        Toast.makeText(this, "يرجى إدخال كلمة مرور جديدة", Toast.LENGTH_SHORT).show()
                    }
                    newPass != confirmPass -> {
                        Toast.makeText(this, "كلمة المرور الجديدة غير متطابقة", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        prefs.edit().putString("saved_password", newPass).apply()
                        etPasswordMain.hint = "كلمة المرور"
                        Toast.makeText(this, "تم تغيير كلمة المرور بنجاح", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
