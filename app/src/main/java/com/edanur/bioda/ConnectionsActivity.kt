package com.edanur.bioda

import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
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

class ConnectionsActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var btnTabLiked: MaterialButton
    private lateinit var btnTabBlocked: MaterialButton
    private lateinit var containerList: LinearLayout
    private lateinit var tvEmptyList: TextView

    private var showingLikedTab = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_connections)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        prefs = getSharedPreferences("bioda_prefs", Context.MODE_PRIVATE)

        btnTabLiked = findViewById(R.id.btnTabLiked)
        btnTabBlocked = findViewById(R.id.btnTabBlocked)
        containerList = findViewById(R.id.containerList)
        tvEmptyList = findViewById(R.id.tvEmptyList)
        val btnBackToDiscover = findViewById<MaterialButton>(R.id.btnBackToDiscover)

        btnTabLiked.setOnClickListener {
            showingLikedTab = true
            updateTabStyles()
            renderList()
        }

        btnTabBlocked.setOnClickListener {
            showingLikedTab = false
            updateTabStyles()
            renderList()
        }

        btnBackToDiscover.setOnClickListener {
            finish()
        }

        updateTabStyles()
        renderList()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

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

    private fun getLikedProfiles(): List<UserProfile> {
        val likedSet = prefs.getStringSet("liked_users", emptySet()) ?: emptySet()
        val blockedSet = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
        return MatchingEngine.sampleProfiles.filter {
            likedSet.contains(it.username) && !blockedSet.contains(it.username)
        }
    }

    private fun getBlockedProfiles(): List<UserProfile> {
        val blockedSet = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
        return MatchingEngine.sampleProfiles.filter { blockedSet.contains(it.username) }
    }

    private fun updateTabStyles() {
        val likedCount = getLikedProfiles().size
        val blockedCount = getBlockedProfiles().size

        btnTabLiked.text = "Beğenilenler ($likedCount)"
        btnTabBlocked.text = "Engellenenler ($blockedCount)"

        val teal = ContextCompat.getColor(this, R.color.bioda_teal)
        val purple = ContextCompat.getColor(this, R.color.bioda_purple)
        val purpleLight = ContextCompat.getColor(this, R.color.bioda_purple_light)
        val white = ContextCompat.getColor(this, R.color.white)

        if (showingLikedTab) {
            btnTabLiked.backgroundTintList = ColorStateList.valueOf(teal)
            btnTabLiked.setTextColor(white)
            btnTabBlocked.backgroundTintList = ColorStateList.valueOf(purpleLight)
            btnTabBlocked.setTextColor(purple)
        } else {
            btnTabLiked.backgroundTintList = ColorStateList.valueOf(purpleLight)
            btnTabLiked.setTextColor(purple)
            btnTabBlocked.backgroundTintList = ColorStateList.valueOf(teal)
            btnTabBlocked.setTextColor(white)
        }
    }

    private fun renderList() {
        containerList.removeAllViews()

        if (showingLikedTab) {
            val me = buildMyProfile()
            val sentRequests = prefs.getStringSet("sent_requests", emptySet()) ?: emptySet()
            val likedMatches = getLikedProfiles()
                .map { MatchingEngine.calculateMatch(me, it) }
                .sortedByDescending { it.scorePercent }

            if (likedMatches.isEmpty()) {
                tvEmptyList.text = "Henüz beğendiğin profil yok.\nKart keşfi ekranından kalp (♥) ile profil ekleyebilirsin."
                tvEmptyList.visibility = View.VISIBLE
                return
            }

            tvEmptyList.visibility = View.GONE
            for (match in likedMatches) {
                val requestSent = sentRequests.contains(match.profile.username)
                containerList.addView(createLikedCard(match, requestSent))
            }
        } else {
            val blockedProfiles = getBlockedProfiles()

            if (blockedProfiles.isEmpty()) {
                tvEmptyList.text = "Engellediğin herhangi bir profil bulunmuyor."
                tvEmptyList.visibility = View.VISIBLE
                return
            }

            tvEmptyList.visibility = View.GONE
            for (profile in blockedProfiles) {
                containerList.addView(createBlockedCard(profile))
            }
        }
    }

    private fun createLikedCard(match: MatchResult, requestSent: Boolean): View {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
            radius = dp(14).toFloat()
            cardElevation = 0f
            strokeWidth = dp(1)
            strokeColor = ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_border)
            setCardBackgroundColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.white))
        }

        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        // Üst satır: Avatar + Bilgi + Uyum Rozeti
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val avatarCircle = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            radius = dp(22).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            setCardBackgroundColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple_light))
        }

        val initial = match.profile.username
            .removePrefix("@")
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString() ?: "?"

        avatarCircle.addView(TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            gravity = Gravity.CENTER
            text = initial
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple))
        })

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

        infoCol.addView(TextView(this).apply {
            text = match.profile.username
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_text_dark))
        })

        val statusNote = if (requestSent) " • İstek gönderildi" else ""
        infoCol.addView(TextView(this).apply {
            text = "${match.profile.cityDistrict}$statusNote"
            textSize = 12f
            setTextColor(
                ContextCompat.getColor(
                    this@ConnectionsActivity,
                    if (requestSent) R.color.bioda_teal else R.color.bioda_text_muted
                )
            )
            setPadding(0, dp(2), 0, 0)
        })

        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_teal_light))
        }

        val tvBadge = TextView(this).apply {
            text = "%${match.scorePercent}"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_teal))
            background = badgeBg
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

        topRow.addView(avatarCircle)
        topRow.addView(infoCol)
        topRow.addView(tvBadge)

        // Alt satır: İncele & Tanışma İsteği butonları
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }

        val btnDetails = MaterialButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(8)
            }
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(10)
            isAllCaps = false
            text = "İncele / Kaldır"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple_light)
            )
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple))
            setOnClickListener {
                showLikedDetailsDialog(match)
            }
        }

        val btnRequest = MaterialButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(10)
            isAllCaps = false
            text = if (requestSent) "İstek gönderildi ✓" else "Tanışma isteği"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    this@ConnectionsActivity,
                    if (requestSent) R.color.bioda_teal_light else R.color.bioda_teal
                )
            )
            setTextColor(
                ContextCompat.getColor(
                    this@ConnectionsActivity,
                    if (requestSent) R.color.bioda_teal else R.color.white
                )
            )
            setOnClickListener {
                if (requestSent) {
                    Toast.makeText(
                        this@ConnectionsActivity,
                        "${match.profile.username} için tanışma isteğin zaten kayıtlı.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    showIntroRequestDialog(match.profile.username)
                }
            }
        }

        btnRow.addView(btnDetails)
        btnRow.addView(btnRequest)

        wrapper.addView(topRow)
        wrapper.addView(btnRow)
        card.addView(wrapper)

        return card
    }

    private fun createBlockedCard(profile: UserProfile): View {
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
            strokeColor = ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_border)
            setCardBackgroundColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.white))
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        val avatarCircle = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
            radius = dp(21).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            setCardBackgroundColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple_card))
        }

        val initial = profile.username
            .removePrefix("@")
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString() ?: "?"

        avatarCircle.addView(TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            gravity = Gravity.CENTER
            text = initial
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_text_muted))
        })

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

        infoCol.addView(TextView(this).apply {
            text = profile.username
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_text_dark))
        })

        infoCol.addView(TextView(this).apply {
            text = "${profile.cityDistrict} • Engellendi"
            textSize = 12f
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_text_muted))
            setPadding(0, dp(2), 0, 0)
        })

        val btnUnblock = MaterialButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(40)
            )
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(10)
            isAllCaps = false
            text = "Engeli kaldır"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple_light)
            )
            setTextColor(ContextCompat.getColor(this@ConnectionsActivity, R.color.bioda_purple))
            setPadding(dp(14), 0, dp(14), 0)
            setOnClickListener {
                val blocked = prefs.getStringSet("blocked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
                blocked.remove(profile.username)
                prefs.edit()
                    .putStringSet("blocked_users", blocked)
                    .putBoolean("reset_deck", true)
                    .apply()

                Toast.makeText(
                    this@ConnectionsActivity,
                    "${profile.username} engeli kaldırıldı.",
                    Toast.LENGTH_SHORT
                ).show()
                updateTabStyles()
                renderList()
            }
        }

        row.addView(avatarCircle)
        row.addView(infoCol)
        row.addView(btnUnblock)
        card.addView(row)

        return card
    }

    private fun showLikedDetailsDialog(match: MatchResult) {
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
            .setNeutralButton("Beğeniyi kaldır") { _, _ ->
                val liked = prefs.getStringSet("liked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
                liked.remove(match.profile.username)
                val requests = prefs.getStringSet("sent_requests", emptySet())?.toMutableSet() ?: mutableSetOf()
                requests.remove(match.profile.username)

                prefs.edit()
                    .putStringSet("liked_users", liked)
                    .putStringSet("sent_requests", requests)
                    .apply()

                Toast.makeText(this, "${match.profile.username} beğenilenlerden kaldırıldı.", Toast.LENGTH_SHORT).show()
                updateTabStyles()
                renderList()
            }
            .show()
    }

    private fun showIntroRequestDialog(targetUsername: String) {
        val presetMessages = arrayOf(
            "Merhaba! Uyum oranımız yüksek görünüyor, ortak yaşam beklentilerimizi konuşabiliriz.",
            "Selam, temizlik ve uyku düzenlerimiz benziyor. Kısaca tanışmak ister misin?",
            "Merhaba, uygun bir zamanında bütçe ve ev kuralları üzerine sohbet edebiliriz."
        )
        var selectedIdx = 0

        AlertDialog.Builder(this)
            .setTitle("$targetUsername için tanışma isteği")
            .setSingleChoiceItems(presetMessages, 0) { _, which ->
                selectedIdx = which
            }
            .setPositiveButton("Gönder") { _, _ ->
                val requests = prefs.getStringSet("sent_requests", emptySet())?.toMutableSet() ?: mutableSetOf()
                requests.add(targetUsername)
                prefs.edit().putStringSet("sent_requests", requests).apply()

                Toast.makeText(
                    this,
                    "Tanışma isteği kaydedildi (prototip): \"${presetMessages[selectedIdx].take(28)}...\"",
                    Toast.LENGTH_LONG
                ).show()
                renderList()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }
}