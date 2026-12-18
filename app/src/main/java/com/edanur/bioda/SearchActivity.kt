package com.edanur.bioda

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.util.Locale

class SearchActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var etSearchCity: EditText
    private lateinit var sbMinScore: SeekBar
    private lateinit var tvMinScoreLabel: TextView
    private lateinit var tvResultCount: TextView
    private lateinit var containerResults: LinearLayout
    private lateinit var tvNoResults: TextView

    private val trLocale = Locale.forLanguageTag("tr-TR")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        prefs = getSharedPreferences("bioda_prefs", Context.MODE_PRIVATE)

        etSearchCity = findViewById(R.id.etSearchCity)
        sbMinScore = findViewById(R.id.sbMinScore)
        tvMinScoreLabel = findViewById(R.id.tvMinScoreLabel)
        tvResultCount = findViewById(R.id.tvResultCount)
        containerResults = findViewById(R.id.containerResults)
        tvNoResults = findViewById(R.id.tvNoResults)

        val tvClearFilter = findViewById<TextView>(R.id.tvClearFilter)
        val btnBackDiscover = findViewById<MaterialButton>(R.id.btnBackDiscover)
        val btnShowResults = findViewById<MaterialButton>(R.id.btnShowResults)
        val btnOpenExpenses = findViewById<MaterialButton>(R.id.btnOpenExpenses)

        val savedMinScore = prefs.getInt("min_match_score", 0)
        sbMinScore.progress = savedMinScore
        updateScoreLabel(savedMinScore)

        sbMinScore.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updateScoreLabel(progress)
                renderResults()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        etSearchCity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                renderResults()
            }
        })

        tvClearFilter.setOnClickListener {
            etSearchCity.setText("")
            sbMinScore.progress = 0
            updateScoreLabel(0)
            renderResults()
        }

        btnBackDiscover.setOnClickListener {
            finish()
        }

        btnShowResults.setOnClickListener {
            val selectedMin = sbMinScore.progress
            prefs.edit()
                .putInt("min_match_score", selectedMin)
                .putBoolean("reset_deck", true)
                .apply()

            val message = if (selectedMin > 0) {
                "Minimum %$selectedMin eşleşme filtresi uygulandı."
            } else {
                "Tüm aday profiller kart keşfinde gösteriliyor."
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            finish()
        }

        btnOpenExpenses.setOnClickListener {
            startActivity(Intent(this, ExpensesActivity::class.java))
        }

        renderResults()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun updateScoreLabel(score: Int) {
        tvMinScoreLabel.text = if (score == 0) {
            "%0 (Tüm adaylar gösterilir)"
        } else {
            "En az %$score uyum"
        }
    }

    private fun buildMyProfile(): UserProfile {
        return UserProfile(
            username = prefs.getString("username", "@ben") ?: "@ben",
            cityDistrict = "Burdur / Bucak",
            isAnonymous = prefs.getBoolean("is_anonymous", true),
            shareExtraInfo = prefs.getBoolean("share_optional", true),
            cleanliness = prefs.getInt("cleanliness", 2),
            sleepSchedule = prefs.getInt("sleep_schedule", 1),
            noiseTolerance = prefs.getInt("noise_tolerance", 2),
            guestPolicy = prefs.getInt("guest_policy", 1),
            smoking = prefs.getInt("smoking", 2),
            alcohol = prefs.getInt("alcohol", 2),
            foodHabit = prefs.getInt("food_habit", 1),
            personalCare = prefs.getInt("personal_care", 2)
        )
    }

    private fun renderResults() {
        containerResults.removeAllViews()

        val me = buildMyProfile()
        val blocked = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
        val minScore = sbMinScore.progress
        val query = etSearchCity.text.toString().trim().lowercase(trLocale)

        val filtered = MatchingEngine.sampleProfiles
            .filter { !blocked.contains(it.username) }
            .filter { profile ->
                query.isEmpty() ||
                        profile.cityDistrict.lowercase(trLocale).contains(query) ||
                        profile.username.lowercase(trLocale).contains(query)
            }
            .map { MatchingEngine.calculateMatch(me, it) }
            .filter { it.scorePercent >= minScore }
            .sortedByDescending { it.scorePercent }

        tvResultCount.text = "${filtered.size} profil bulundu"

        if (filtered.isEmpty()) {
            tvNoResults.visibility = View.VISIBLE
            return
        }
        tvNoResults.visibility = View.GONE

        for (match in filtered) {
            containerResults.addView(createProfileRowCard(match))
        }
    }

    private fun createProfileRowCard(match: MatchResult): View {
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
            strokeColor = ContextCompat.getColor(this@SearchActivity, R.color.bioda_border)
            setCardBackgroundColor(ContextCompat.getColor(this@SearchActivity, R.color.white))
            isClickable = true
            isFocusable = true
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        val avatarCircle = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            radius = dp(22).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            setCardBackgroundColor(ContextCompat.getColor(this@SearchActivity, R.color.bioda_purple_light))
        }
        val initial = match.profile.username
            .removePrefix("@")
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString() ?: "?"

        val avatarText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            gravity = Gravity.CENTER
            text = initial
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@SearchActivity, R.color.bioda_purple))
        }
        avatarCircle.addView(avatarText)

        val infoCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(12)
                marginEnd = dp(10)
            }
        }

        val tvName = TextView(this).apply {
            text = match.profile.username
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@SearchActivity, R.color.bioda_text_dark))
        }

        val topCriteria = match.criterionDetails.entries
            .filter { it.value == "Yüksek uyum" }
            .take(2)
            .joinToString(" · ") { it.key }
            .ifEmpty { "Kriter karşılaştırması" }

        val tvSub = TextView(this).apply {
            text = "${match.profile.cityDistrict} • $topCriteria"
            textSize = 12f
            setTextColor(ContextCompat.getColor(this@SearchActivity, R.color.bioda_text_muted))
            setPadding(0, dp(2), 0, 0)
        }
        infoCol.addView(tvName)
        infoCol.addView(tvSub)

        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(ContextCompat.getColor(this@SearchActivity, R.color.bioda_teal_light))
        }

        val tvBadge = TextView(this).apply {
            text = "%${match.scorePercent}"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@SearchActivity, R.color.bioda_teal))
            background = badgeBg
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

        row.addView(avatarCircle)
        row.addView(infoCol)
        row.addView(tvBadge)
        card.addView(row)

        card.setOnClickListener {
            showMatchDialog(match)
        }

        return card
    }

    private fun showMatchDialog(match: MatchResult) {
        val detailsText = buildString {
            append("Şehir: ${match.profile.cityDistrict}\n")
            append("Toplam uyum: %${match.scorePercent}\n")
            append("Gizlilik: Anonim profil (gerçek ad gösterilmez)\n\n")
            match.criterionDetails.forEach { (criterion, status) ->
                append("• $criterion: $status\n")
            }
        }

        AlertDialog.Builder(this)
            .setTitle(match.profile.username)
            .setMessage(detailsText.trim())
            .setPositiveButton("Kapat", null)
            .setNeutralButton("Engelle / Şikâyet Et") { _, _ ->
                val blocked = prefs.getStringSet("blocked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
                blocked.add(match.profile.username)
                prefs.edit().putStringSet("blocked_users", blocked).apply()
                Toast.makeText(this, "${match.profile.username} engellendi.", Toast.LENGTH_SHORT).show()
                renderResults()
            }
            .show()
    }
}