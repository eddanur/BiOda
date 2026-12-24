package com.edanur.bioda

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import android.widget.ScrollView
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
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class DiscoverActivity : AppCompatActivity() {

    private data class SwipeAction(
        val username: String,
        val index: Int,
        val liked: Boolean,
        val wasAlreadyLiked: Boolean
    )

    private lateinit var prefs: SharedPreferences
    private lateinit var tvFilterInfo: TextView
    private lateinit var cardCandidate: MaterialCardView
    private lateinit var tvDeckCounter: TextView
    private lateinit var tvAvatarInitial: TextView
    private lateinit var tvUsername: TextView
    private lateinit var tvCityDistrict: TextView
    private lateinit var tvMatchScore: TextView
    private lateinit var tvRatingBadge: TextView
    private lateinit var tvSleepStatus: TextView
    private lateinit var tvCleanStatus: TextView
    private lateinit var tvNoiseStatus: TextView
    private lateinit var tvSwipePassBadge: TextView
    private lateinit var tvSwipeLikeBadge: TextView
    private lateinit var tvSwipeHint: TextView
    private lateinit var btnReviews: MaterialButton
    private lateinit var layoutActions: LinearLayout
    private lateinit var btnUndo: MaterialCardView
    private lateinit var layoutEmpty: MaterialCardView
    private lateinit var tvEmptySummary: TextView
    private lateinit var btnUndoEmpty: MaterialButton
    private lateinit var btnOpenConnections: MaterialButton

    private var rankedMatches: List<MatchResult> = emptyList()
    private val actionHistory = mutableListOf<SwipeAction>()
    private var currentIndex = 0
    private var isAnimating = false
    private var touchSlop = 0

    // MatchingEngine.kt ile birebir aynı kriter ağırlıkları (toplam = 100)
    private val criterionWeights = listOf(
        "Temizlik" to 20,
        "Gürültü" to 20,
        "Uyku düzeni" to 15,
        "Misafir" to 15,
        "Sigara" to 15,
        "Alkol" to 5,
        "Yemek" to 5,
        "Kişisel bakım" to 5
    )

    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val trNumberFormat = NumberFormat.getNumberInstance(trLocale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }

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
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        tvFilterInfo = findViewById(R.id.tvFilterInfo)
        cardCandidate = findViewById(R.id.cardCandidate)
        tvDeckCounter = findViewById(R.id.tvDeckCounter)
        tvAvatarInitial = findViewById(R.id.tvAvatarInitial)
        tvUsername = findViewById(R.id.tvUsername)
        tvCityDistrict = findViewById(R.id.tvCityDistrict)
        tvMatchScore = findViewById(R.id.tvMatchScore)
        tvRatingBadge = findViewById(R.id.tvRatingBadge)
        tvSleepStatus = findViewById(R.id.tvSleepStatus)
        tvCleanStatus = findViewById(R.id.tvCleanStatus)
        tvNoiseStatus = findViewById(R.id.tvNoiseStatus)
        tvSwipePassBadge = findViewById(R.id.tvSwipePassBadge)
        tvSwipeLikeBadge = findViewById(R.id.tvSwipeLikeBadge)
        tvSwipeHint = findViewById(R.id.tvSwipeHint)
        btnReviews = findViewById(R.id.btnReviews)
        layoutActions = findViewById(R.id.layoutActions)
        btnUndo = findViewById(R.id.btnUndo)
        layoutEmpty = findViewById(R.id.layoutEmpty)
        tvEmptySummary = findViewById(R.id.tvEmptySummary)
        btnUndoEmpty = findViewById(R.id.btnUndoEmpty)
        btnOpenConnections = findViewById(R.id.btnOpenConnections)

        val btnInspect = findViewById<MaterialButton>(R.id.btnInspect)
        val btnPass = findViewById<MaterialCardView>(R.id.btnPass)
        val btnLike = findViewById<MaterialCardView>(R.id.btnLike)
        val btnRestart = findViewById<MaterialButton>(R.id.btnRestart)
        val btnBackProfile = findViewById<MaterialButton>(R.id.btnBackProfile)
        val btnOpenSearch = findViewById<MaterialButton>(R.id.btnOpenSearch)

        setupCardSwipe()

        btnPass.setOnClickListener {
            performSwipe(liked = false)
        }

        btnLike.setOnClickListener {
            performSwipe(liked = true)
        }

        btnUndo.setOnClickListener {
            undoLastAction()
        }

        btnUndoEmpty.setOnClickListener {
            undoLastAction()
        }

        btnInspect.setOnClickListener {
            if (currentIndex >= rankedMatches.size) return@setOnClickListener
            showMatchBreakdownDialog(rankedMatches[currentIndex])
        }

        btnReviews.setOnClickListener {
            if (currentIndex >= rankedMatches.size) return@setOnClickListener
            openReviewsFor(rankedMatches[currentIndex])
        }

        tvRatingBadge.setOnClickListener {
            if (currentIndex >= rankedMatches.size) return@setOnClickListener
            openReviewsFor(rankedMatches[currentIndex])
        }

        btnRestart.setOnClickListener {
            cancelCardAnimation()
            actionHistory.clear()
            currentIndex = 0
            loadMatches()
            resetCardTransform()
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
        cancelCardAnimation()
        if (prefs.getBoolean("reset_deck", false)) {
            currentIndex = 0
            actionHistory.clear()
            prefs.edit().putBoolean("reset_deck", false).apply()
        }
        loadMatches()
        resetCardTransform()
        updateConnectionsButtonText()
        renderCurrentCard()
    }

    override fun onDestroy() {
        cancelCardAnimation()
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun openReviewsFor(match: MatchResult) {
        val intent = Intent(this, ReviewsActivity::class.java).apply {
            putExtra(ReviewsActivity.EXTRA_TARGET_USERNAME, match.profile.username)
            putExtra(ReviewsActivity.EXTRA_TARGET_FULL_NAME, match.profile.username.removePrefix("@"))
            putExtra(
                ReviewsActivity.EXTRA_TARGET_INFO,
                "${match.profile.cityDistrict} • %${match.scorePercent} uyum"
            )
        }
        startActivity(intent)
    }

    private fun swipeThreshold(): Float {
        val width = if (cardCandidate.width > 0) cardCandidate.width else dp(320)
        return (width * 0.28f).coerceAtLeast(dp(90).toFloat())
    }

    private fun cancelCardAnimation() {
        cardCandidate.animate().setListener(null).cancel()
        isAnimating = false
    }

    private fun resetCardTransform() {
        cardCandidate.translationX = 0f
        cardCandidate.rotation = 0f
        cardCandidate.alpha = 1f
        tvSwipePassBadge.alpha = 0f
        tvSwipeLikeBadge.alpha = 0f
    }

    private fun resetCardAnimated() {
        isAnimating = true
        tvSwipePassBadge.alpha = 0f
        tvSwipeLikeBadge.alpha = 0f
        cardCandidate.animate()
            .translationX(0f)
            .rotation(0f)
            .alpha(1f)
            .setDuration(180L)
            .withEndAction {
                if (isFinishing || isDestroyed) return@withEndAction
                isAnimating = false
                resetCardTransform()
            }
            .start()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupCardSwipe() {
        var downX = 0f
        var downY = 0f
        var isDragging = false

        cardCandidate.setOnTouchListener { v, event ->
            if (isAnimating || currentIndex >= rankedMatches.size) return@setOnTouchListener false

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY

                    if (!isDragging) {
                        if (abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                            isDragging = true
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        } else if (abs(dy) > touchSlop && abs(dy) > abs(dx)) {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            return@setOnTouchListener false
                        }
                    }

                    if (isDragging) {
                        cardCandidate.translationX = dx
                        cardCandidate.rotation = (dx / 28f).coerceIn(-12f, 12f)
                        val progress = (abs(dx) / swipeThreshold()).coerceIn(0f, 1f)
                        if (dx > 0f) {
                            tvSwipeLikeBadge.alpha = progress
                            tvSwipePassBadge.alpha = 0f
                        } else {
                            tvSwipePassBadge.alpha = progress
                            tvSwipeLikeBadge.alpha = 0f
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                    if (!isDragging) {
                        v.performClick()
                        return@setOnTouchListener true
                    }
                    val dx = event.rawX - downX
                    val threshold = swipeThreshold()
                    isDragging = false

                    when {
                        dx > threshold -> performSwipe(liked = true)
                        dx < -threshold -> performSwipe(liked = false)
                        else -> resetCardAnimated()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                    isDragging = false
                    resetCardAnimated()
                    true
                }

                else -> false
            }
        }
    }

    private fun performSwipe(liked: Boolean) {
        if (isAnimating || currentIndex >= rankedMatches.size) return

        val match = rankedMatches[currentIndex]
        val indexBefore = currentIndex
        isAnimating = true

        if (liked) {
            tvSwipeLikeBadge.alpha = 1f
            tvSwipePassBadge.alpha = 0f
        } else {
            tvSwipePassBadge.alpha = 1f
            tvSwipeLikeBadge.alpha = 0f
        }

        val distance = (if (cardCandidate.width > 0) cardCandidate.width else resources.displayMetrics.widthPixels) * 1.15f
        val targetX = if (liked) distance else -distance
        val targetRotation = if (liked) 14f else -14f

        cardCandidate.animate()
            .translationX(targetX)
            .rotation(targetRotation)
            .alpha(0f)
            .setDuration(220L)
            .withEndAction {
                if (isFinishing || isDestroyed) return@withEndAction
                isAnimating = false

                val likedSet = prefs.getStringSet("liked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
                val wasAlreadyLiked = likedSet.contains(match.profile.username)

                if (liked) {
                    likedSet.add(match.profile.username)
                    prefs.edit().putStringSet("liked_users", likedSet).apply()
                    Toast.makeText(this, "${match.profile.username} beğenilenlere eklendi!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "${match.profile.username} geçildi", Toast.LENGTH_SHORT).show()
                }

                actionHistory.add(
                    SwipeAction(
                        username = match.profile.username,
                        index = indexBefore,
                        liked = liked,
                        wasAlreadyLiked = wasAlreadyLiked
                    )
                )

                currentIndex++
                updateConnectionsButtonText()
                resetCardTransform()
                renderCurrentCard()
            }
            .start()
    }

    private fun undoLastAction() {
        if (isAnimating || actionHistory.isEmpty()) return

        val last = actionHistory.removeAt(actionHistory.lastIndex)
        if (last.liked && !last.wasAlreadyLiked) {
            val likedSet = prefs.getStringSet("liked_users", emptySet())?.toMutableSet() ?: mutableSetOf()
            likedSet.remove(last.username)
            prefs.edit().putStringSet("liked_users", likedSet).apply()
        }

        val foundIndex = rankedMatches.indexOfFirst { it.profile.username == last.username }
        currentIndex = if (foundIndex >= 0) {
            foundIndex
        } else {
            last.index.coerceIn(0, (rankedMatches.size - 1).coerceAtLeast(0))
        }

        updateConnectionsButtonText()
        resetCardTransform()
        renderCurrentCard()

        if (currentIndex < rankedMatches.size) {
            cardCandidate.alpha = 0.6f
            cardCandidate.translationX = if (last.liked) dp(40).toFloat() else -dp(40).toFloat()
            cardCandidate.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(180L)
                .start()
        }

        Toast.makeText(this, "${last.username} geri alındı.", Toast.LENGTH_SHORT).show()
    }

    private fun updateUndoUi() {
        val canUndo = actionHistory.isNotEmpty()
        btnUndo.isEnabled = canUndo
        btnUndo.isClickable = canUndo
        btnUndo.alpha = if (canUndo) 1f else 0.4f
        btnUndoEmpty.visibility = if (canUndo && currentIndex >= rankedMatches.size) View.VISIBLE else View.GONE
    }

    private fun showMatchBreakdownDialog(match: MatchResult) {
        val (avgRating, approvedCount) = AccountStore.getAverageRatingFor(this, match.profile.username)
        val ratingSummary = if (approvedCount > 0) {
            "★ ${String.format(trLocale, "%.1f", avgRating)} / 5 ($approvedCount onaylı yorum)"
        } else {
            "Henüz onaylanmış yorum yok"
        }

        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(8))
        }

        val tvHeader = TextView(this).apply {
            text = "Şehir: ${match.profile.cityDistrict}\nToplam uyum: %${match.scorePercent}\nPuan: $ratingSummary\nGizlilik: Anonim profil (gerçek ad gösterilmez)"
            textSize = 13f
            setTextColor(ContextCompat.getColor(this@DiscoverActivity, R.color.bioda_text_muted))
            setPadding(0, 0, 0, dp(12))
        }
        container.addView(tvHeader)

        val tvSectionTitle = TextView(this).apply {
            text = "Ağırlıklı kriter kırılımı"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@DiscoverActivity, R.color.bioda_text_dark))
            setPadding(0, 0, 0, dp(8))
        }
        container.addView(tvSectionTitle)

        for ((criterion, weight) in criterionWeights) {
            val status = match.criterionDetails[criterion] ?: "-"
            val factor = when (status) {
                "Yüksek uyum" -> 1.0
                "Benzer" -> 0.5
                else -> 0.0
            }
            val earned = weight * factor
            val barColorRes = when (status) {
                "Yüksek uyum" -> R.color.bioda_teal
                "Benzer" -> R.color.bioda_purple
                else -> R.color.bioda_border
            }

            val rowBlock = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(10)
                }
            }

            val labelRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvCriterion = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "$criterion (%$weight)"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@DiscoverActivity, R.color.bioda_text_dark))
            }

            val tvPoints = TextView(this).apply {
                text = "$status · ${trNumberFormat.format(earned)}/$weight"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(
                    ContextCompat.getColor(
                        this@DiscoverActivity,
                        if (status == "Düşük uyum") R.color.bioda_text_muted else barColorRes
                    )
                )
            }

            labelRow.addView(tvCriterion)
            labelRow.addView(tvPoints)

            val track = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 1f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(7)
                ).apply {
                    topMargin = dp(4)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(4).toFloat()
                    setColor(ContextCompat.getColor(this@DiscoverActivity, R.color.bioda_purple_light))
                }
            }

            if (factor > 0.0) {
                val fill = View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, factor.toFloat())
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(4).toFloat()
                        setColor(ContextCompat.getColor(this@DiscoverActivity, barColorRes))
                    }
                }
                track.addView(fill)
            }

            rowBlock.addView(labelRow)
            rowBlock.addView(track)
            container.addView(rowBlock)
        }

        scroll.addView(container)

        AlertDialog.Builder(this)
            .setTitle(match.profile.username)
            .setView(scroll)
            .setPositiveButton("Kapat", null)
            .setNegativeButton("Yorumlar / Puanla") { _, _ ->
                openReviewsFor(match)
            }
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

                actionHistory.removeAll { it.username == match.profile.username }
                Toast.makeText(this, "${match.profile.username} engellendi.", Toast.LENGTH_SHORT).show()
                loadMatches()
                updateConnectionsButtonText()
                renderCurrentCard()
            }
            .show()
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

        val validUsernames = rankedMatches.map { it.profile.username }.toSet()
        actionHistory.removeAll { !validUsernames.contains(it.username) }

        tvFilterInfo.text = if (minScore > 0) {
            "Minimum %$minScore uyum filtresi aktif."
        } else {
            "Öneriler ağırlıklı uyum puanına göre sıralanır."
        }
    }

    private fun renderCurrentCard() {
        if (currentIndex >= rankedMatches.size) {
            cardCandidate.visibility = View.GONE
            tvSwipeHint.visibility = View.GONE
            layoutActions.visibility = View.GONE
            layoutEmpty.visibility = View.VISIBLE

            val likedSet = prefs.getStringSet("liked_users", emptySet()) ?: emptySet()
            val blockedSet = prefs.getStringSet("blocked_users", emptySet()) ?: emptySet()
            val likedCount = MatchingEngine.sampleProfiles.count {
                likedSet.contains(it.username) && !blockedSet.contains(it.username)
            }
            tvEmptySummary.text = "Toplam $likedCount profili beğendin. Filtreleri değiştirip listeyi yenileyebilirsin."
            updateUndoUi()
            return
        }

        cardCandidate.visibility = View.VISIBLE
        tvSwipeHint.visibility = View.VISIBLE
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

        val (avgRating, approvedCount) = AccountStore.getAverageRatingFor(this, match.profile.username)
        if (approvedCount > 0) {
            val formattedAvg = String.format(trLocale, "%.1f", avgRating)
            tvRatingBadge.text = "★ $formattedAvg / 5 · $approvedCount onaylı yorum"
            btnReviews.text = "Yorumlar ($approvedCount) ve puanla"
        } else {
            tvRatingBadge.text = "☆ Henüz puanlanmadı"
            btnReviews.text = "Yorumlar ve puanla"
        }

        tvSleepStatus.text = match.criterionDetails["Uyku düzeni"] ?: "-"
        tvCleanStatus.text = match.criterionDetails["Temizlik"] ?: "-"
        tvNoiseStatus.text = match.criterionDetails["Gürültü"] ?: "-"
        updateUndoUi()
    }
}