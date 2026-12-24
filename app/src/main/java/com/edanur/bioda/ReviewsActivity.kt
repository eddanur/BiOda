package com.edanur.bioda

import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReviewsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TARGET_USERNAME = "extra_target_username"
        const val EXTRA_TARGET_FULL_NAME = "extra_target_full_name"
        const val EXTRA_TARGET_INFO = "extra_target_info"
        private const val STATE_RATING = "state_rating"
    }

    private lateinit var tvProfileInitial: TextView
    private lateinit var ivTargetPhoto: ImageView
    private lateinit var tvTargetFullName: TextView
    private lateinit var tvTargetUsername: TextView
    private lateinit var tvTargetDetails: TextView
    private lateinit var tvAverageRating: TextView
    private lateinit var tvReviewCount: TextView

    private lateinit var tvSelfProfileNote: TextView
    private lateinit var cardReviewForm: MaterialCardView
    private lateinit var starViews: List<TextView>
    private lateinit var tvSelectedRatingLabel: TextView
    private lateinit var etReviewComment: EditText
    private lateinit var cbStayedTogether: CheckBox
    private lateinit var btnSubmitReview: MaterialButton

    private lateinit var cardNoApprovedReviews: MaterialCardView
    private lateinit var containerApprovedReviews: LinearLayout

    private var targetUsername = ""
    private var selectedRating = 5

    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", trLocale)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_reviews)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val currentAccount = AccountStore.getCurrentAccount(this)
        val rawTarget = intent.getStringExtra(EXTRA_TARGET_USERNAME)?.trim().orEmpty()
        targetUsername = AccountStore.normalizeUsername(
            rawTarget.ifEmpty { currentAccount?.username.orEmpty() }
        )

        if (targetUsername.isEmpty()) {
            Toast.makeText(this, "Görüntülenecek profil bulunamadı.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        selectedRating = savedInstanceState?.getInt(STATE_RATING, 5)?.coerceIn(1, 5) ?: 5

        tvProfileInitial = findViewById(R.id.tvProfileInitial)
        ivTargetPhoto = findViewById(R.id.ivTargetPhoto)
        tvTargetFullName = findViewById(R.id.tvTargetFullName)
        tvTargetUsername = findViewById(R.id.tvTargetUsername)
        tvTargetDetails = findViewById(R.id.tvTargetDetails)
        tvAverageRating = findViewById(R.id.tvAverageRating)
        tvReviewCount = findViewById(R.id.tvReviewCount)

        tvSelfProfileNote = findViewById(R.id.tvSelfProfileNote)
        cardReviewForm = findViewById(R.id.cardReviewForm)
        starViews = listOf(
            findViewById(R.id.star1),
            findViewById(R.id.star2),
            findViewById(R.id.star3),
            findViewById(R.id.star4),
            findViewById(R.id.star5)
        )
        tvSelectedRatingLabel = findViewById(R.id.tvSelectedRatingLabel)
        etReviewComment = findViewById(R.id.etReviewComment)
        cbStayedTogether = findViewById(R.id.cbStayedTogether)
        btnSubmitReview = findViewById(R.id.btnSubmitReview)

        cardNoApprovedReviews = findViewById(R.id.cardNoApprovedReviews)
        containerApprovedReviews = findViewById(R.id.containerApprovedReviews)

        findViewById<MaterialButton>(R.id.btnBackFromReviews).setOnClickListener {
            finish()
        }

        starViews.forEachIndexed { index, starView ->
            starView.setOnClickListener {
                selectedRating = index + 1
                renderStarSelector()
            }
        }
        renderStarSelector()

        renderTargetProfile()
        configureReviewFormVisibility(currentAccount)

        btnSubmitReview.setOnClickListener {
            val author = AccountStore.getCurrentAccount(this)
            if (author == null) {
                Toast.makeText(this, "Yorum yazmak için önce giriş yapmalısın.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            etReviewComment.error = null
            val comment = etReviewComment.text.toString().trim()
            val stayed = cbStayedTogether.isChecked

            val (ok, message) = AccountStore.submitReview(
                context = this,
                targetUsername = targetUsername,
                authorUsername = author.username,
                rating = selectedRating,
                comment = comment,
                stayedTogether = stayed
            )

            if (ok) {
                etReviewComment.text?.clear()
                cbStayedTogether.isChecked = false
                selectedRating = 5
                renderStarSelector()
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            } else {
                if (comment.length < 5 && stayed) {
                    etReviewComment.error = message
                    etReviewComment.requestFocus()
                } else {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        renderTargetProfile()
        renderApprovedReviews()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_RATING, selectedRating)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun renderTargetProfile() {
        val account = AccountStore.getAccountByUsername(this, targetUsername)
        val fallbackName = intent.getStringExtra(EXTRA_TARGET_FULL_NAME)?.trim().orEmpty()
        val fallbackInfo = intent.getStringExtra(EXTRA_TARGET_INFO)?.trim().orEmpty()

        val displayName = account?.fullName?.ifBlank { fallbackName }
            ?: fallbackName.ifBlank { targetUsername.removePrefix("@") }

        tvTargetFullName.text = displayName
        tvTargetUsername.text = targetUsername
        tvProfileInitial.text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

        val detailParts = mutableListOf<String>()
        if (account != null) {
            if (account.age > 0) detailParts.add("${account.age} yaş")
            if (account.gender.isNotBlank() && account.gender != "Belirtmek istemiyorum") {
                detailParts.add(account.gender)
            }
            if (account.education.isNotBlank()) detailParts.add(account.education)
            if (account.profession.isNotBlank()) detailParts.add(account.profession)
            if (account.budget > 0L) {
                val formattedBudget = NumberFormat.getIntegerInstance(trLocale).format(account.budget)
                detailParts.add("Bütçe: $formattedBudget TL")
            }
            if (account.hobbies.isNotBlank()) detailParts.add("Hobiler: ${account.hobbies}")
        } else if (fallbackInfo.isNotBlank()) {
            detailParts.add(fallbackInfo)
        }

        if (detailParts.isNotEmpty()) {
            tvTargetDetails.visibility = View.VISIBLE
            tvTargetDetails.text = detailParts.joinToString(" • ")
        } else {
            tvTargetDetails.visibility = View.GONE
        }

        val photoPath = account?.photoPath.orEmpty()
        val photoFile = if (photoPath.isNotBlank()) File(photoPath) else null
        if (photoFile != null && photoFile.exists()) {
            val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
            if (bitmap != null) {
                ivTargetPhoto.setImageBitmap(bitmap)
                ivTargetPhoto.visibility = View.VISIBLE
                tvProfileInitial.visibility = View.GONE
                return
            }
        }
        ivTargetPhoto.setImageDrawable(null)
        ivTargetPhoto.visibility = View.GONE
        tvProfileInitial.visibility = View.VISIBLE
    }

    private fun configureReviewFormVisibility(currentAccount: AccountStore.Account?) {
        when {
            currentAccount == null -> {
                cardReviewForm.visibility = View.GONE
                tvSelfProfileNote.visibility = View.VISIBLE
                tvSelfProfileNote.text = "Yorum ve yıldız puanı göndermek için önce hesabına giriş yapmalısın."
            }
            currentAccount.username.lowercase(Locale.ROOT) == targetUsername.lowercase(Locale.ROOT) -> {
                cardReviewForm.visibility = View.GONE
                tvSelfProfileNote.visibility = View.VISIBLE
                tvSelfProfileNote.text = "Bu senin profilin. Yönetici tarafından onaylanan yıldızların ve yorumların burada görünür."
            }
            else -> {
                cardReviewForm.visibility = View.VISIBLE
                tvSelfProfileNote.visibility = View.GONE
            }
        }
    }

    private fun renderStarSelector() {
        val activeColor = ContextCompat.getColor(this, R.color.bioda_teal)
        val inactiveColor = ContextCompat.getColor(this, R.color.bioda_border)
        starViews.forEachIndexed { index, starView ->
            val filled = index < selectedRating
            starView.text = if (filled) "★" else "☆"
            starView.setTextColor(if (filled) activeColor else inactiveColor)
        }
        tvSelectedRatingLabel.text = "$selectedRating / 5"
    }

    private fun formatStars(rating: Int): String {
        val clamped = rating.coerceIn(1, 5)
        return "★".repeat(clamped) + "☆".repeat(5 - clamped)
    }

    private fun renderApprovedReviews() {
        val (avg, count) = AccountStore.getAverageRatingFor(this, targetUsername)
        if (count > 0) {
            val formattedAvg = String.format(trLocale, "%.1f", avg)
            tvAverageRating.text = "★ $formattedAvg / 5"
            tvReviewCount.text = "$count onaylı yorum"
        } else {
            tvAverageRating.text = "Henüz puanlanmadı"
            tvReviewCount.text = "0 onaylı yorum"
        }

        val approved = AccountStore.getApprovedReviewsFor(this, targetUsername)
        containerApprovedReviews.removeAllViews()

        if (approved.isEmpty()) {
            cardNoApprovedReviews.visibility = View.VISIBLE
            return
        }

        cardNoApprovedReviews.visibility = View.GONE

        approved.forEach { review ->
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
                strokeColor = ContextCompat.getColor(this@ReviewsActivity, R.color.bioda_border)
                setCardBackgroundColor(ContextCompat.getColor(this@ReviewsActivity, R.color.white))
            }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
            }

            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvAuthor = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = review.authorUsername
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@ReviewsActivity, R.color.bioda_purple))
            }

            val tvDate = TextView(this).apply {
                text = dateFormat.format(Date(review.createdAt))
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@ReviewsActivity, R.color.bioda_text_muted))
            }

            headerRow.addView(tvAuthor)
            headerRow.addView(tvDate)

            val tvStars = TextView(this).apply {
                text = "${formatStars(review.rating)} (${review.rating}/5) • Birlikte kaldı ✓"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@ReviewsActivity, R.color.bioda_teal))
                setPadding(0, dp(4), 0, dp(6))
            }

            val tvComment = TextView(this).apply {
                text = review.comment
                textSize = 14f
                setTextColor(ContextCompat.getColor(this@ReviewsActivity, R.color.bioda_text_dark))
            }

            root.addView(headerRow)
            root.addView(tvStars)
            root.addView(tvComment)
            card.addView(root)
            containerApprovedReviews.addView(card)
        }
    }
}