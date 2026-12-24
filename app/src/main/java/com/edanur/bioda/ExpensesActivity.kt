package com.edanur.bioda

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

class ExpensesActivity : AppCompatActivity() {

    private data class FixedItem(
        val key: String,
        val title: String,
        val amountInput: EditText,
        val btnPayer: MaterialButton,
        val btnStatus: MaterialButton
    )

    private data class ExtraExpense(
        val id: String,
        val name: String,
        val category: String,
        val amount: Long,
        var payer: String,
        var paid: Boolean
    )

    private data class MonthHistoryItem(
        val monthKey: String,
        val monthLabel: String,
        val people: Int,
        val total: Long,
        val perPerson: Double,
        val paidCount: Int,
        val totalCount: Int
    )

    private lateinit var prefs: SharedPreferences
    private lateinit var swExpensesEnabled: SwitchCompat
    private lateinit var swRoommateApproval: SwitchCompat
    private lateinit var tvApprovalStatus: TextView
    private lateinit var cardDisabledNote: MaterialCardView
    private lateinit var tvDisabledNote: TextView
    private lateinit var layoutExpenseContent: LinearLayout
    private lateinit var btnPrevMonth: MaterialButton
    private lateinit var tvCurrentMonth: TextView
    private lateinit var btnNextMonth: MaterialButton
    private lateinit var rgPeople: RadioGroup
    private lateinit var etRent: EditText
    private lateinit var etElectric: EditText
    private lateinit var etWater: EditText
    private lateinit var etGas: EditText
    private lateinit var etInternet: EditText
    private lateinit var containerExtraExpenses: LinearLayout
    private lateinit var btnAddExpense: MaterialButton
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvPerPersonSubtitle: TextView
    private lateinit var tvPerPersonAmount: TextView
    private lateinit var tvPaidStatusSummary: TextView
    private lateinit var containerBalanceSummary: LinearLayout
    private lateinit var btnSaveMonthHistory: MaterialButton
    private lateinit var tvNoHistory: TextView
    private lateinit var containerMonthHistory: LinearLayout
    private lateinit var btnGentleReminder: MaterialButton

    private lateinit var fixedItems: List<FixedItem>
    private val extraExpenses = mutableListOf<ExtraExpense>()
    private val monthHistory = mutableListOf<MonthHistoryItem>()
    private val currentCalendar: Calendar = Calendar.getInstance()

    private val monthNames = arrayOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )
    private val categories = arrayOf(
        "Mutfak", "Temizlik", "Kira", "Elektrik", "Su", "Doğal gaz", "İnternet", "Diğer"
    )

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
        swRoommateApproval = findViewById(R.id.swRoommateApproval)
        tvApprovalStatus = findViewById(R.id.tvApprovalStatus)
        cardDisabledNote = findViewById(R.id.cardDisabledNote)
        tvDisabledNote = findViewById(R.id.tvDisabledNote)
        layoutExpenseContent = findViewById(R.id.layoutExpenseContent)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        rgPeople = findViewById(R.id.rgPeople)
        etRent = findViewById(R.id.etRent)
        etElectric = findViewById(R.id.etElectric)
        etWater = findViewById(R.id.etWater)
        etGas = findViewById(R.id.etGas)
        etInternet = findViewById(R.id.etInternet)
        containerExtraExpenses = findViewById(R.id.containerExtraExpenses)
        btnAddExpense = findViewById(R.id.btnAddExpense)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        tvPerPersonSubtitle = findViewById(R.id.tvPerPersonSubtitle)
        tvPerPersonAmount = findViewById(R.id.tvPerPersonAmount)
        tvPaidStatusSummary = findViewById(R.id.tvPaidStatusSummary)
        containerBalanceSummary = findViewById(R.id.containerBalanceSummary)
        btnSaveMonthHistory = findViewById(R.id.btnSaveMonthHistory)
        tvNoHistory = findViewById(R.id.tvNoHistory)
        containerMonthHistory = findViewById(R.id.containerMonthHistory)
        btnGentleReminder = findViewById(R.id.btnGentleReminder)

        val btnBackFromExpenses = findViewById<MaterialButton>(R.id.btnBackFromExpenses)
        val btnGoHome = findViewById<MaterialButton>(R.id.btnGoHome)

        fixedItems = listOf(
            FixedItem("rent", "Kira", etRent, findViewById(R.id.btnPayerRent), findViewById(R.id.btnStatusRent)),
            FixedItem("electric", "Elektrik", etElectric, findViewById(R.id.btnPayerElectric), findViewById(R.id.btnStatusElectric)),
            FixedItem("water", "Su", etWater, findViewById(R.id.btnPayerWater), findViewById(R.id.btnStatusWater)),
            FixedItem("gas", "Doğal gaz", etGas, findViewById(R.id.btnPayerGas), findViewById(R.id.btnStatusGas)),
            FixedItem("internet", "İnternet / aidat", etInternet, findViewById(R.id.btnPayerInternet), findViewById(R.id.btnStatusInternet))
        )

        val myApproved = prefs.getBoolean("expenses_enabled", true)
        val roommateApproved = prefs.getBoolean("expenses_roommate_approval", false)
        swExpensesEnabled.isChecked = myApproved
        swRoommateApproval.isChecked = roommateApproved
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

        updateEnabledUi(myApproved, roommateApproved)
        updateReminderButton()
        loadMonthHistory()
        renderMonthHistory()
        refreshMonthState()

        swExpensesEnabled.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("expenses_enabled", checked).apply()
            updateEnabledUi(checked, swRoommateApproval.isChecked)
        }

        swRoommateApproval.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("expenses_roommate_approval", checked).apply()
            updateEnabledUi(swExpensesEnabled.isChecked, checked)
        }

        btnPrevMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, -1)
            refreshMonthState()
        }

        btnNextMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, 1)
            refreshMonthState()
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

        fixedItems.forEach { item ->
            item.amountInput.addTextChangedListener(watcher)
            item.btnPayer.setOnClickListener {
                showPayerDialog(item.title) { selected ->
                    setFixedPayer(item.key, selected)
                    updateFixedButtons(item)
                    recalculateAndSave()
                }
            }
            item.btnStatus.setOnClickListener {
                val nextPaid = !getFixedPaid(item.key)
                setFixedPaid(item.key, nextPaid)
                updateFixedButtons(item)
                recalculateAndSave()
            }
        }

        btnAddExpense.setOnClickListener {
            showAddExtraExpenseDialog()
        }

        btnSaveMonthHistory.setOnClickListener {
            saveCurrentMonthToHistory()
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun currentMonthKey(): String {
        val year = currentCalendar.get(Calendar.YEAR)
        val month = currentCalendar.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    private fun currentMonthLabel(): String {
        val year = currentCalendar.get(Calendar.YEAR)
        val monthName = monthNames[currentCalendar.get(Calendar.MONTH)]
        return "$monthName $year"
    }

    private fun refreshMonthState() {
        tvCurrentMonth.text = currentMonthLabel()
        fixedItems.forEach { updateFixedButtons(it) }
        loadExtraExpenses()
        renderExtraExpenses()
        recalculateAndSave()
    }

    private fun getFixedPayer(itemKey: String): String {
        return prefs.getString("expense_payer_${currentMonthKey()}_$itemKey", "") ?: ""
    }

    private fun setFixedPayer(itemKey: String, payer: String) {
        prefs.edit().putString("expense_payer_${currentMonthKey()}_$itemKey", payer).apply()
    }

    private fun getFixedPaid(itemKey: String): Boolean {
        return prefs.getBoolean("expense_paid_${currentMonthKey()}_$itemKey", false)
    }

    private fun setFixedPaid(itemKey: String, paid: Boolean) {
        prefs.edit().putBoolean("expense_paid_${currentMonthKey()}_$itemKey", paid).apply()
    }

    private fun stylePayerButton(button: MaterialButton, payer: String) {
        if (payer.isBlank()) {
            button.text = "Ödeyen: Seç"
            button.setTextColor(ContextCompat.getColor(this, R.color.bioda_text_muted))
            button.strokeColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bioda_border))
        } else {
            button.text = "Ödeyen: $payer"
            button.setTextColor(ContextCompat.getColor(this, R.color.bioda_text_dark))
            button.strokeColor = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bioda_purple))
        }
    }

    private fun styleStatusButton(button: MaterialButton, paid: Boolean) {
        if (paid) {
            button.text = "Ödendi ✓"
            button.setTextColor(ContextCompat.getColor(this, R.color.bioda_teal))
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bioda_teal_light))
        } else {
            button.text = "Bekliyor"
            button.setTextColor(ContextCompat.getColor(this, R.color.bioda_purple))
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bioda_purple_light))
        }
    }

    private fun updateFixedButtons(item: FixedItem) {
        stylePayerButton(item.btnPayer, getFixedPayer(item.key))
        styleStatusButton(item.btnStatus, getFixedPaid(item.key))
    }

    private fun getParticipants(): List<String> {
        val people = getPersonCount()
        return buildList {
            add("Ben")
            for (i in 2..people) {
                add("Oda arkadaşı $i")
            }
        }
    }

    private fun showPayerDialog(title: String, onSelected: (String) -> Unit) {
        val options = (listOf("Seçilmedi") + getParticipants()).toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("$title · Ödeyen")
            .setItems(options) { _, which ->
                val selected = if (which == 0) "" else options[which]
                onSelected(selected)
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun showAddExtraExpenseDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }

        val labelCategory = TextView(this).apply {
            text = "Kategori"
            textSize = 13f
            setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_muted))
        }

        val spinnerCategory = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@ExpensesActivity,
                android.R.layout.simple_spinner_dropdown_item,
                categories
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        }

        val etTitle = EditText(this).apply {
            hint = "Gider adı (ör. Ortak mutfak)"
            inputType = InputType.TYPE_CLASS_TEXT
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        }

        val etAmount = EditText(this).apply {
            hint = "Tutar (TL)"
            inputType = InputType.TYPE_CLASS_NUMBER
            maxLines = 1
        }

        layout.addView(labelCategory)
        layout.addView(spinnerCategory)
        layout.addView(etTitle)
        layout.addView(etAmount)

        AlertDialog.Builder(this)
            .setTitle("Ek gider ekle")
            .setView(layout)
            .setPositiveButton("Ekle") { _, _ ->
                val amount = etAmount.text.toString().trim().toLongOrNull() ?: 0L
                if (amount <= 0L) {
                    Toast.makeText(this, "Lütfen 0'dan büyük bir tutar gir.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val category = spinnerCategory.selectedItem?.toString() ?: "Diğer"
                val name = etTitle.text.toString().trim().ifEmpty { category }
                extraExpenses.add(
                    ExtraExpense(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        category = category,
                        amount = amount,
                        payer = "",
                        paid = false
                    )
                )
                saveExtraExpenses()
                renderExtraExpenses()
                recalculateAndSave()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun loadExtraExpenses() {
        extraExpenses.clear()
        val raw = prefs.getString("extra_expenses_${currentMonthKey()}", null) ?: return
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                extraExpenses.add(
                    ExtraExpense(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.optString("name", "Ek gider"),
                        category = obj.optString("category", "Diğer"),
                        amount = obj.optLong("amount", 0L),
                        payer = obj.optString("payer", ""),
                        paid = obj.optBoolean("paid", false)
                    )
                )
            }
        } catch (_: Exception) {
            extraExpenses.clear()
        }
    }

    private fun saveExtraExpenses() {
        val array = JSONArray()
        extraExpenses.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("category", item.category)
                    put("amount", item.amount)
                    put("payer", item.payer)
                    put("paid", item.paid)
                }
            )
        }
        prefs.edit().putString("extra_expenses_${currentMonthKey()}", array.toString()).apply()
    }

    private fun renderExtraExpenses() {
        containerExtraExpenses.removeAllViews()
        extraExpenses.forEach { item ->
            val card = MaterialCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(10)
                }
                radius = dp(14).toFloat()
                cardElevation = 0f
                strokeWidth = dp(1)
                strokeColor = ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_border)
                setCardBackgroundColor(ContextCompat.getColor(this@ExpensesActivity, R.color.white))
            }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val titleCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvName = TextView(this).apply {
                text = item.name
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_dark))
            }

            val tvCategory = TextView(this).apply {
                text = item.category
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_muted))
            }
            titleCol.addView(tvName)
            titleCol.addView(tvCategory)

            val tvAmount = TextView(this).apply {
                text = "${trNumberFormat.format(item.amount)} TL"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_dark))
                setPadding(dp(8), 0, dp(10), 0)
            }

            val tvDelete = TextView(this).apply {
                text = "Sil"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_purple))
                setPadding(dp(8), dp(4), dp(4), dp(4))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    extraExpenses.removeAll { it.id == item.id }
                    saveExtraExpenses()
                    renderExtraExpenses()
                    recalculateAndSave()
                }
            }

            topRow.addView(titleCol)
            topRow.addView(tvAmount)
            topRow.addView(tvDelete)

            val btnRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(8)
                }
            }

            val btnPayer = MaterialButton(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                    marginEnd = dp(8)
                }
                isAllCaps = false
                textSize = 12f
                cornerRadius = dp(8)
                insetTop = 0
                insetBottom = 0
                minimumWidth = 0
                minimumHeight = 0
                setMinWidth(0)
                setMinHeight(0)
                strokeWidth = dp(1)
                backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this@ExpensesActivity, R.color.white))
                maxLines = 1
                setPadding(dp(10), 0, dp(10), 0)
            }
            stylePayerButton(btnPayer, item.payer)
            btnPayer.setOnClickListener {
                showPayerDialog(item.name) { selected ->
                    item.payer = selected
                    saveExtraExpenses()
                    stylePayerButton(btnPayer, selected)
                    recalculateAndSave()
                }
            }

            val btnStatus = MaterialButton(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(36)
                )
                isAllCaps = false
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                cornerRadius = dp(8)
                insetTop = 0
                insetBottom = 0
                minimumWidth = dp(92)
                minimumHeight = 0
                setMinWidth(dp(92))
                setMinHeight(0)
                setPadding(dp(12), 0, dp(12), 0)
            }
            styleStatusButton(btnStatus, item.paid)
            btnStatus.setOnClickListener {
                item.paid = !item.paid
                saveExtraExpenses()
                styleStatusButton(btnStatus, item.paid)
                recalculateAndSave()
            }

            btnRow.addView(btnPayer)
            btnRow.addView(btnStatus)
            root.addView(topRow)
            root.addView(btnRow)
            card.addView(root)
            containerExtraExpenses.addView(card)
        }
    }

    private fun updateEnabledUi(myApproved: Boolean, roommateApproved: Boolean) {
        val bothApproved = myApproved && roommateApproved
        layoutExpenseContent.visibility = if (bothApproved) View.VISIBLE else View.GONE
        cardDisabledNote.visibility = if (bothApproved) View.GONE else View.VISIBLE

        when {
            bothApproved -> {
                tvApprovalStatus.text = "İki taraf da onayladı · Pano açık"
                tvApprovalStatus.setTextColor(ContextCompat.getColor(this, R.color.bioda_teal))
            }
            myApproved && !roommateApproved -> {
                tvApprovalStatus.text = "Diğer tarafın onayı bekleniyor"
                tvApprovalStatus.setTextColor(ContextCompat.getColor(this, R.color.bioda_text_muted))
                tvDisabledNote.text = "Diğer tarafın onayı bekleniyor. Ev arkadaşın da onay verdiğinde ortak gider tablosu ve ödeme takibi burada açılır."
            }
            !myApproved && roommateApproved -> {
                tvApprovalStatus.text = "Senin onayın bekleniyor"
                tvApprovalStatus.setTextColor(ContextCompat.getColor(this, R.color.bioda_text_muted))
                tvDisabledNote.text = "Ev arkadaşın onay verdi. Ortak gider tablosunu açmak için yukarıdaki 'Benim onayım' anahtarını açabilirsin."
            }
            else -> {
                tvApprovalStatus.text = "İki tarafın onayı da kapalı"
                tvApprovalStatus.setTextColor(ContextCompat.getColor(this, R.color.bioda_text_muted))
                tvDisabledNote.text = "Ortak gider takibi şu an kapalı. İki taraf da onay verdiğinde gider tablosu burada açılır."
            }
        }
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
        val people = getPersonCount()
        val fixedTotal = fixedItems.sumOf { parseAmount(it.amountInput) }
        val extraTotal = extraExpenses.sumOf { it.amount }
        val total = fixedTotal + extraTotal
        val perPerson = total.toDouble() / people

        tvTotalAmount.text = "${trNumberFormat.format(total)} TL"
        tvPerPersonSubtitle.text = "Payınıza düşen tutar ($people kişi)"
        tvPerPersonAmount.text = "${trNumberFormat.format(perPerson)} TL"

        val fixedPaidCount = fixedItems.count { getFixedPaid(it.key) }
        val extraPaidCount = extraExpenses.count { it.paid }
        val paidCount = fixedPaidCount + extraPaidCount
        val totalCount = fixedItems.size + extraExpenses.size
        tvPaidStatusSummary.text = "Ödendi: $paidCount / $totalCount • Bekliyor: ${totalCount - paidCount}"

        renderBalanceSummary(people)

        prefs.edit()
            .putInt("expense_people", people)
            .putString("expense_rent", etRent.text.toString().trim())
            .putString("expense_electric", etElectric.text.toString().trim())
            .putString("expense_water", etWater.text.toString().trim())
            .putString("expense_gas", etGas.text.toString().trim())
            .putString("expense_internet", etInternet.text.toString().trim())
            .apply()
    }

    private fun renderBalanceSummary(people: Int) {
        containerBalanceSummary.removeAllViews()
        val participants = getParticipants()
        val paidByPerson = mutableMapOf<String, Long>()
        participants.forEach { paidByPerson[it] = 0L }

        fixedItems.forEach { item ->
            val payer = getFixedPayer(item.key)
            val amount = parseAmount(item.amountInput)
            if (getFixedPaid(item.key) && payer.isNotBlank() && amount > 0L) {
                paidByPerson[payer] = (paidByPerson[payer] ?: 0L) + amount
            }
        }

        extraExpenses.forEach { item ->
            if (item.paid && item.payer.isNotBlank() && item.amount > 0L) {
                paidByPerson[item.payer] = (paidByPerson[item.payer] ?: 0L) + item.amount
            }
        }

        val totalPaid = paidByPerson.values.sum()
        if (totalPaid == 0L) {
            containerBalanceSummary.addView(
                TextView(this).apply {
                    text = "Borç/alacak özeti için ödenen kalemlerde 'Ödeyen' seçip 'Ödendi' yap."
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_muted))
                }
            )
            return
        }

        val fairShare = totalPaid.toDouble() / people
        paidByPerson.forEach { (person, paidAmount) ->
            val diff = paidAmount.toDouble() - fairShare
            val outsideNote = if (!participants.contains(person)) " (kişi sayısı dışı)" else ""
            val statusText = when {
                abs(diff) < 0.5 -> "$person: Dengede$outsideNote"
                diff > 0 -> "$person: ${trNumberFormat.format(diff)} TL alacaklı$outsideNote"
                else -> "$person: ${trNumberFormat.format(-diff)} TL borçlu$outsideNote"
            }
            val textColor = when {
                diff > 0.5 -> R.color.bioda_teal
                diff < -0.5 -> R.color.bioda_purple
                else -> R.color.bioda_text_dark
            }

            containerBalanceSummary.addView(
                TextView(this).apply {
                    text = statusText
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(this@ExpensesActivity, textColor))
                    setPadding(0, dp(2), 0, dp(2))
                }
            )
        }
    }

    private fun saveCurrentMonthToHistory() {
        val people = getPersonCount()
        val total = fixedItems.sumOf { parseAmount(it.amountInput) } + extraExpenses.sumOf { it.amount }
        val perPerson = total.toDouble() / people
        val paidCount = fixedItems.count { getFixedPaid(it.key) } + extraExpenses.count { it.paid }
        val totalCount = fixedItems.size + extraExpenses.size
        val key = currentMonthKey()
        val label = currentMonthLabel()

        monthHistory.removeAll { it.monthKey == key }
        monthHistory.add(
            MonthHistoryItem(
                monthKey = key,
                monthLabel = label,
                people = people,
                total = total,
                perPerson = perPerson,
                paidCount = paidCount,
                totalCount = totalCount
            )
        )
        monthHistory.sortByDescending { it.monthKey }
        saveMonthHistory()
        renderMonthHistory()
        Toast.makeText(this, "$label özeti kaydedildi.", Toast.LENGTH_SHORT).show()
    }

    private fun loadMonthHistory() {
        monthHistory.clear()
        val raw = prefs.getString("expense_history_json", null) ?: return
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                monthHistory.add(
                    MonthHistoryItem(
                        monthKey = obj.optString("monthKey", ""),
                        monthLabel = obj.optString("monthLabel", ""),
                        people = obj.optInt("people", 2),
                        total = obj.optLong("total", 0L),
                        perPerson = obj.optDouble("perPerson", 0.0),
                        paidCount = obj.optInt("paidCount", 0),
                        totalCount = obj.optInt("totalCount", 0)
                    )
                )
            }
            monthHistory.sortByDescending { it.monthKey }
        } catch (_: Exception) {
            monthHistory.clear()
        }
    }

    private fun saveMonthHistory() {
        val array = JSONArray()
        monthHistory.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("monthKey", item.monthKey)
                    put("monthLabel", item.monthLabel)
                    put("people", item.people)
                    put("total", item.total)
                    put("perPerson", item.perPerson)
                    put("paidCount", item.paidCount)
                    put("totalCount", item.totalCount)
                }
            )
        }
        prefs.edit().putString("expense_history_json", array.toString()).apply()
    }

    private fun renderMonthHistory() {
        containerMonthHistory.removeAllViews()
        if (monthHistory.isEmpty()) {
            tvNoHistory.visibility = View.VISIBLE
            return
        }
        tvNoHistory.visibility = View.GONE

        monthHistory.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_bg))
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(8)
                }
            }

            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            infoCol.addView(
                TextView(this).apply {
                    text = item.monthLabel
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_dark))
                }
            )

            infoCol.addView(
                TextView(this).apply {
                    text = "Toplam: ${trNumberFormat.format(item.total)} TL • Kişi başı: ${trNumberFormat.format(item.perPerson)} TL (${item.people} kişi) • Ödendi: ${item.paidCount}/${item.totalCount}"
                    textSize = 11f
                    setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_text_muted))
                    setPadding(0, dp(2), 0, 0)
                }
            )

            val tvDelete = TextView(this).apply {
                text = "Sil"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@ExpensesActivity, R.color.bioda_purple))
                setPadding(dp(10), dp(4), dp(4), dp(4))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    monthHistory.removeAll { it.monthKey == item.monthKey }
                    saveMonthHistory()
                    renderMonthHistory()
                }
            }

            row.addView(infoCol)
            row.addView(tvDelete)
            containerMonthHistory.addView(row)
        }
    }
}