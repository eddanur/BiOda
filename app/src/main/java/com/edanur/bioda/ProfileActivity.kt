package com.edanur.bioda

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class ProfileActivity : AppCompatActivity() {

    private var currentStep = 1

    private val cleanlinessOptions = arrayOf("Rahat", "Orta", "Düzenli")
    private val sleepOptions = arrayOf("Gece kuşu (01:00+)", "23:00 civarı", "Erken (22:00 öncesi)")
    private val noiseOptions = arrayOf("Yüksek sese açık", "Makul", "Sessiz saatlere dikkat")
    private val guestOptions = arrayOf("Sık misafir uygun", "Önceden haber verilsin", "Nadiren")
    private val smokingOptions = arrayOf("Kullanıyor", "Dışarıda / balkonda", "Kullanmıyor")
    private val alcoholOptions = arrayOf("Kullanıyor", "Nadiren", "Kullanmıyor")
    private val foodOptions = arrayOf("Ortak yemek", "Esnek", "Ayrı hazırlar")
    private val careOptions = arrayOf("Rahat", "Orta", "Titiz")

    private var cleanlinessIdx = 2
    private var sleepIdx = 1
    private var noiseIdx = 2
    private var guestIdx = 1
    private var smokingIdx = 2
    private var alcoholIdx = 2
    private var foodIdx = 1
    private var careIdx = 2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val prefs = getSharedPreferences("bioda_prefs", Context.MODE_PRIVATE)

        // Önceden kaydedilen tercihler varsa yükle
        cleanlinessIdx = prefs.getInt("cleanliness", 2)
        sleepIdx = prefs.getInt("sleep_schedule", 1)
        noiseIdx = prefs.getInt("noise_tolerance", 2)
        guestIdx = prefs.getInt("guest_policy", 1)
        smokingIdx = prefs.getInt("smoking", 2)
        alcoholIdx = prefs.getInt("alcohol", 2)
        foodIdx = prefs.getInt("food_habit", 1)
        careIdx = prefs.getInt("personal_care", 2)

        val tvStepLabel = findViewById<TextView>(R.id.tvStepLabel)
        val pbStep = findViewById<ProgressBar>(R.id.pbStep)
        val layoutStep1 = findViewById<LinearLayout>(R.id.layoutStep1)
        val layoutStep2 = findViewById<LinearLayout>(R.id.layoutStep2)
        val btnBack = findViewById<MaterialButton>(R.id.btnBack)
        val btnNext = findViewById<MaterialButton>(R.id.btnNext)

        val tvCleanlinessValue = findViewById<TextView>(R.id.tvCleanlinessValue)
        val tvSleepValue = findViewById<TextView>(R.id.tvSleepValue)
        val tvNoiseValue = findViewById<TextView>(R.id.tvNoiseValue)
        val tvGuestValue = findViewById<TextView>(R.id.tvGuestValue)
        val tvSmokingValue = findViewById<TextView>(R.id.tvSmokingValue)
        val tvAlcoholValue = findViewById<TextView>(R.id.tvAlcoholValue)
        val tvFoodValue = findViewById<TextView>(R.id.tvFoodValue)
        val tvCareValue = findViewById<TextView>(R.id.tvCareValue)

        fun refreshTexts() {
            tvCleanlinessValue.text = cleanlinessOptions[cleanlinessIdx]
            tvSleepValue.text = sleepOptions[sleepIdx]
            tvNoiseValue.text = noiseOptions[noiseIdx]
            tvGuestValue.text = guestOptions[guestIdx]
            tvSmokingValue.text = smokingOptions[smokingIdx]
            tvAlcoholValue.text = alcoholOptions[alcoholIdx]
            tvFoodValue.text = foodOptions[foodIdx]
            tvCareValue.text = careOptions[careIdx]
        }
        refreshTexts()

        fun showPicker(title: String, options: Array<String>, currentIdx: Int, onPicked: (Int) -> Unit) {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(options, currentIdx) { dialog, which ->
                    onPicked(which)
                    refreshTexts()
                    dialog.dismiss()
                }
                .setNegativeButton("Vazgeç", null)
                .show()
        }

        findViewById<MaterialCardView>(R.id.cardCleanliness).setOnClickListener {
            showPicker("Temizlik ve düzen", cleanlinessOptions, cleanlinessIdx) { cleanlinessIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardSleep).setOnClickListener {
            showPicker("Uyku düzeni", sleepOptions, sleepIdx) { sleepIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardNoise).setOnClickListener {
            showPicker("Gürültü", noiseOptions, noiseIdx) { noiseIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardGuest).setOnClickListener {
            showPicker("Misafir", guestOptions, guestIdx) { guestIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardSmoking).setOnClickListener {
            showPicker("Sigara kullanımı", smokingOptions, smokingIdx) { smokingIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardAlcohol).setOnClickListener {
            showPicker("Alkol kullanımı", alcoholOptions, alcoholIdx) { alcoholIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardFood).setOnClickListener {
            showPicker("Yemek alışkanlığı", foodOptions, foodIdx) { foodIdx = it }
        }
        findViewById<MaterialCardView>(R.id.cardCare).setOnClickListener {
            showPicker("Kişisel bakım", careOptions, careIdx) { careIdx = it }
        }

        fun updateStepUi() {
            if (currentStep == 1) {
                layoutStep1.visibility = View.VISIBLE
                layoutStep2.visibility = View.GONE
                tvStepLabel.text = "Adım 1 / 2 · Temel alışkanlıklar"
                pbStep.progress = 50
                btnNext.text = "Sonraki adım"
            } else {
                layoutStep1.visibility = View.GONE
                layoutStep2.visibility = View.VISIBLE
                tvStepLabel.text = "Adım 2 / 2 · Ek alışkanlıklar"
                pbStep.progress = 100
                btnNext.text = "Kaydet ve devam et"
            }
        }
        updateStepUi()

        btnBack.setOnClickListener {
            if (currentStep == 2) {
                currentStep = 1
                updateStepUi()
            } else {
                finish()
            }
        }

        btnNext.setOnClickListener {
            if (currentStep == 1) {
                currentStep = 2
                updateStepUi()
            } else {
                prefs.edit()
                    .putInt("cleanliness", cleanlinessIdx)
                    .putInt("sleep_schedule", sleepIdx)
                    .putInt("noise_tolerance", noiseIdx)
                    .putInt("guest_policy", guestIdx)
                    .putInt("smoking", smokingIdx)
                    .putInt("alcohol", alcoholIdx)
                    .putInt("food_habit", foodIdx)
                    .putInt("personal_care", careIdx)
                    .apply()

                Toast.makeText(this, "Yaşam tercihlerin kaydedildi!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, DiscoverActivity::class.java))
            }
        }
    }
}