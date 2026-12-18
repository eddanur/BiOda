package com.edanur.bioda

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.NumberFormat
import java.util.Locale

class ExpensesActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var swExpensesEnabled: SwitchCompat
    private lateinit var cardDisabledNote: MaterialCardView
    private lateinit var layoutExpenseContent: LinearLayout
    private lateinit var rgPeople: RadioGroup
    private lateinit var etRent: EditText
    private lateinit var etElectric: EditText
    private lateinit var etWater: EditText
    private lateinit var etGas: EditText
    private lateinit var etInternet: EditText
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvPerPersonSubtitle: TextView
    private lateinit var tvPerPersonAmount: TextView
    private lateinit var btnGentleReminder: MaterialButton

    private val trNumberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

    private var remindersEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_expenses)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        prefs = getSharedPreferences("bioda_prefs", Context.MODE_PRIVATE)

        swExpensesEnabled = findViewById(R.id.swExpensesEnabled)
        cardDisabledNote = findViewById(R.id.cardDisabledNote)
        layoutExpenseContent = findViewById(R.id.layoutExpenseContent)
        rgPeople = findViewById(R.id.rgPeople)
        etRent = findViewById(R.id.etRent)
        etElectric = findViewById(R.id.etElectric)
        etWater = findViewById(R.id.etWater)
        etGas = findViewById(R.id.etGas)
        etInternet = findViewById(R.id.etInternet)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        tvPerPersonSubtitle = findViewById(R.id.tvPerPersonSubtitle)
        tvPerPersonAmount = findViewById(R.id.tvPerPersonAmount)
        btnGentleReminder = findViewById(R.id.btnGentleReminder)

        val btnBackFromExpenses = findViewById<MaterialButton>(R.id.btnBackFromExpenses)
        val btnGoHome = findViewById<MaterialButton>(R.id.btnGoHome)

        // Kayıtlı değerleri yükle (yoksa EK-1 örnekleri)
        val isEnabled = prefs.getBoolean("expenses_enabled", true)
        swExpensesEnabled.isChecked = isEnabled
        remindersEnabled = prefs.getBoolean("gentle_reminders", false)

        when (prefs.getInt("expense_people", 2)) {
            3 -> rgPeople.check(R.id.rb3)
            4 -> rgPeople.check(R.id.rb4)
            else -> rgPeople.check(R.id.rb2)
        }

        etRent.setText(prefs.getString("expense_rent", "15000"))
        etElectric.setText(prefs.getString("expense_electric", "1200"))
        etWater.setText(prefs.getString("expense_water", "350"))
        etGas.setText(prefs.getString("expense_gas", "900"))
        etInternet.setText(prefs.getString("expense_internet", "1000"))

        updateEnabledUi(isEnabled)
        updateReminderButton()
        recalculateAndSave()

        swExpensesEnabled.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("expenses_enabled", checked).apply()
            updateEnabledUi(checked)
        }

        rgPeople.setOnCheckedChangeListener { _, _ ->
            recalculateAndSave()
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                recalculateAndSave()
            }
        }

        listOf(etRent, etElectric, etWater, etGas, etInternet).forEach {
            it.addTextChangedListener(watcher)
        }

        btnGentleReminder.setOnClickListener {
            remindersEnabled = !remindersEnabled
            prefs.edit().putBoolean("gentle_reminders", remindersEnabled).apply()
            updateReminderButton()

            val msg = if (remindersEnabled) {
                "Aylık sabit gider hatırlatmaları açıldı."
            } else {
                "Nazik hatırlatmalar kapatıldı."
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        btnBackFromExpenses.setOnClickListener {
            finish()
        }

        btnGoHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
        }
    }

    private fun updateEnabledUi(enabled: Boolean) {
        layoutExpenseContent.visibility = if (enabled) View.VISIBLE else View.GONE
        cardDisabledNote.visibility = if (enabled) View.GONE else View.VISIBLE
    }

    private fun updateReminderButton() {
        btnGentleReminder.text = if (remindersEnabled) {
            "Nazik hatırlatmalar açık ✓"
        } else {
            "Nazik hatırlatmaları aç"
        }
    }

    private fun parseAmount(editText: EditText): Long {
        return editText.text.toString().trim().toLongOrNull() ?: 0L
    }

    private fun getPersonCount(): Int {
        return when (rgPeople.checkedRadioButtonId) {
            R.id.rb3 -> 3
            R.id.rb4 -> 4
            else -> 2
        }
    }

    private fun recalculateAndSave() {
        val rent = parseAmount(etRent)
        val electric = parseAmount(etElectric)
        val water = parseAmount(etWater)
        val gas = parseAmount(etGas)
        val internet = parseAmount(etInternet)
        val people = getPersonCount()

        val total = rent + electric + water + gas + internet
        val perPerson = total.toDouble() / people

        tvTotalAmount.text = "${trNumberFormat.format(total)} TL"
        tvPerPersonSubtitle.text = "Payınıza düşen tutar ($people kişi)"
        tvPerPersonAmount.text = "${trNumberFormat.format(perPerson)} TL"

        prefs.edit()
            .putInt("expense_people", people)
            .putString("expense_rent", etRent.text.toString().trim())
            .putString("expense_electric", etElectric.text.toString().trim())
            .putString("expense_water", etWater.text.toString().trim())
            .putString("expense_gas", etGas.text.toString().trim())
            .putString("expense_internet", etInternet.text.toString().trim())
            .apply()
    }
}