package com.edanur.bioda

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class DiscoverActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var tvFilterInfo: TextView
    private lateinit var cardCandidate: MaterialCardView
    private lateinit var tvDeckCounter: TextView
    private lateinit var tvAvatarInitial: TextView
    private lateinit var tvUsername: TextView
    private lateinit var tvCityDistrict: TextView
    private lateinit var tvMatchScore: TextView
    private lateinit var tvSleepStatus: TextView
    private lateinit var tvCleanStatus: TextView
    private lateinit var tvNoiseStatus: TextView
    private lateinit var layoutActions: LinearLayout
    private lateinit var layoutEmpty: MaterialCardView
    private lateinit var tvEmptySummary: TextView
    private lateinit var btnOpenConnections: MaterialButton

    private var rankedMatches: List<MatchResult> = emptyList()
    private var currentIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_discover)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        prefs = getSharedPreferences("bioda_prefs", Context.MODE_PRIVATE)

        tvFilterInfo = findViewById(R.id.tvFilterInfo)
        cardCandidate = findViewById(R.id.cardCandidate)
        tvDeckCounter = findViewById(R.id.tvDeckCounter)
        tvAvatarInitial = findViewById(R.id.tvAvatarInitial)
        tvUsername = findViewById(R.id.tvUsername)
        tvCityDistrict = findViewById(R.id.tvCityDistrict)
        tvMatchScore = findViewById(R.id.tvMatchScore)
        tvSleepStatus = findViewById(R.id.tvSleepStatus)
        tvCleanStatus = findViewById(R.id.tvCleanStatus)
        tvNoiseStatus = findViewById(R.id.tvNoiseStatus)
        layoutActions = findViewById(R.id.layoutActions)
        layoutEmpty = findViewById(R.id.layoutEmpty)
        tvEmptySummary = findViewById(R.id.tvEmptySummary)
        btnOpenConnections = findViewById(R.id.btnOpenConnections)

        val btnInspect = findViewById<MaterialButton>(R.id.btnInspect)
        val btnPass = findViewById<MaterialCardView>(R.id.btnPass)
        val btnLike = findViewById<MaterialCardView>(R.id.btnLike)
        val btnRestart = findViewById<MaterialButton>(R.id.btnRestart)
        val btnBackProfile = findViewById<MaterialButton>(R.id.btnBackProfile)
        val btnOpenSearch = findViewById<MaterialButton>(R.id.btnOpenSearch)

        btnPass.setOnClickListener {
            if (currentIndex < rankedMatches.size) {
                val name = rankedMatches[currentIndex].profile.username
                Toast.makeText(this, "$name geçildi", Toast.LENGTH_SHORT).show()
                currentIndex++
                renderCurrentCard()
            }
        }

        btnLike.setOnClickListener {
            if (currentIndex < rankedMatches.size) {
                val name = rankedMatches[currentIndex].profile.username
                val liked = prefs.getStringSet("liked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
                liked.add(name)
                prefs.edit().putStringSet("liked_users", liked).apply()

                updateConnectionsButtonText()
                Toast.makeText(this, "$name beğenilenlere eklendi!", Toast.LENGTH_SHORT).show()
                currentIndex++
                renderCurrentCard()
            }
        }

        btnInspect.setOnClickListener {
            if (currentIndex >= rankedMatches.size) return@setOnClickListener
            val match = rankedMatches[currentIndex]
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
                    val liked = prefs.getStringSet("liked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
                    liked.remove(match.profile.username)
                    val requests = prefs.getStringSet("sent_requests", emptySet())?.toMutableSet() ?: mutableSetOf()
                    requests.remove(match.profile.username)

                    prefs.edit()
                        .putStringSet("blocked_users", blocked)
                        .putStringSet("liked_users", liked)
                        .putStringSet("sent_requests", requests)
                        .apply()

                    Toast.makeText(this, "${match.profile.username} engellendi.", Toast.LENGTH_SHORT).show()
                    loadMatches()
                    updateConnectionsButtonText()
                    renderCurrentCard()
                }
                .show()
        }

        btnRestart.setOnClickListener {
            currentIndex = 0
            loadMatches()
            renderCurrentCard()
        }

        btnBackProfile.setOnClickListener {
            finish()
        }

        btnOpenSearch.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        btnOpenConnections.setOnClickListener {
            startActivity(Intent(this, ConnectionsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (prefs.getBoolean("reset_deck", false)) {
            currentIndex = 0
            prefs.edit().putBoolean("reset_deck", false).apply()
        }
        loadMatches()
        updateConnectionsButtonText()
        renderCurrentCard()
    }

    private fun updateConnectionsButtonText() {
        val likedSet = prefs.getStringSet("liked_users", emptySet()) ?: emptySet()
        val blockedSet = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
        val likedCount = MatchingEngine.sampleProfiles.count {
            likedSet.contains(it.username) && !blockedSet.contains(it.username)
        }
        val blockedCount = MatchingEngine.sampleProfiles.count {
            blockedSet.contains(it.username)
        }
        btnOpenConnections.text = "Beğenilenler ($likedCount) · Engellenenler ($blockedCount)"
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

    private fun loadMatches() {
        val me = buildMyProfile()
        val blocked = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
        val minScore = prefs.getInt("min_match_score", 0)

        rankedMatches = MatchingEngine.sampleProfiles
            .filter { !blocked.contains(it.username) }
            .map { MatchingEngine.calculateMatch(me, it) }
            .filter { it.scorePercent >= minScore }
            .sortedByDescending { it.scorePercent }

        tvFilterInfo.text = if (minScore > 0) {
            "Minimum %$minScore uyum filtresi aktif."
        } else {
            "Öneriler ağırlıklı uyum puanına göre sıralanır."
        }
    }

    private fun renderCurrentCard() {
        if (currentIndex >= rankedMatches.size) {
            cardCandidate.visibility = View.GONE
            layoutActions.visibility = View.GONE
            layoutEmpty.visibility = View.VISIBLE

            val likedSet = prefs.getStringSet("liked_users", emptySet()) ?: emptySet()
            val blockedSet = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
            val likedCount = MatchingEngine.sampleProfiles.count {
                likedSet.contains(it.username) && !blockedSet.contains(it.username)
            }
            tvEmptySummary.text = "Toplam $likedCount profili beğendin. Filtreleri değiştirip listeyi yenileyebilirsin."
            return
        }

        cardCandidate.visibility = View.VISIBLE
        layoutActions.visibility = View.VISIBLE
        layoutEmpty.visibility = View.GONE

        val match = rankedMatches[currentIndex]
        val initial = match.profile.username
            .removePrefix("@")
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString() ?: "?"

        tvDeckCounter.text = "${currentIndex + 1} / ${rankedMatches.size}"
        tvAvatarInitial.text = initial
        tvUsername.text = match.profile.username
        tvCityDistrict.text = match.profile.cityDistrict
        tvMatchScore.text = "${match.scorePercent}% uyum"
        tvSleepStatus.text = match.criterionDetails["Uyku düzeni"] ?: "-"
        tvCleanStatus.text = match.criterionDetails["Temizlik"] ?: "-"
        tvNoiseStatus.text = match.criterionDetails["Gürültü"] ?: "-"
    }
}