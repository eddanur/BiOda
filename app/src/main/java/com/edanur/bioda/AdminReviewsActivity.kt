package com.edanur.bioda

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminReviewsActivity : AppCompatActivity() {

    companion object {
        private const val STATE_UNLOCKED = "state_unlocked"
        private const val STATE_TAB = "state_tab"
    }

    private lateinit var layoutPinSetup: LinearLayout
    private lateinit var etNewPin: EditText
    private lateinit var etConfirmPin: EditText

    private lateinit var layoutPinVerify: LinearLayout
    private lateinit var etVerifyPin: EditText

    private lateinit var layoutModerationPanel: LinearLayout
    private lateinit var btnTabPending: MaterialButton
    private lateinit var btnTabApproved: MaterialButton
    private lateinit var btnTabRejected: MaterialButton
    private lateinit var cardEmptyReviews: MaterialCardView
    private lateinit var tvEmptyReviews: TextView
    private lateinit var containerReviews: LinearLayout

    private var isUnlocked = false
    private var activeStatus = AccountStore.STATUS_PENDING

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_reviews)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        layoutPinSetup = findViewById(R.id.layoutPinSetup)
        etNewPin = findViewById(R.id.etNewPin)
        etConfirmPin = findViewById(R.id.etConfirmPin)

        layoutPinVerify = findViewById(R.id.layoutPinVerify)
        etVerifyPin = findViewById(R.id.etVerifyPin)

        layoutModerationPanel = findViewById(R.id.layoutModerationPanel)
        btnTabPending = findViewById(R.id.btnTabPending)
        btnTabApproved = findViewById(R.id.btnTabApproved)
        btnTabRejected = findViewById(R.id.btnTabRejected)
        cardEmptyReviews = findViewById(R.id.cardEmptyReviews)
        tvEmptyReviews = findViewById(R.id.tvEmptyReviews)
        containerReviews = findViewById(R.id.containerReviews)

        val btnSavePin = findViewById<MaterialButton>(R.id.btnSavePin)
        val btnCancelSetup = findViewById<MaterialButton>(R.id.btnCancelSetup)
        val btnVerifyPin = findViewById<MaterialButton>(R.id.btnVerifyPin)
        val btnCancelVerify = findViewById<MaterialButton>(R.id.btnCancelVerify)
        val btnChangePin = findViewById<MaterialButton>(R.id.btnChangePin)
        val btnBackFromAdmin = findViewById<MaterialButton>(R.id.btnBackFromAdmin)

        isUnlocked = savedInstanceState?.getBoolean(STATE_UNLOCKED, false) ?: false
        activeStatus = savedInstanceState?.getString(STATE_TAB) ?: AccountStore.STATUS_PENDING

        btnCancelSetup.setOnClickListener { finish() }
        btnCancelVerify.setOnClickListener { finish() }
        btnBackFromAdmin.setOnClickListener { finish() }

        btnSavePin.setOnClickListener {
            etNewPin.error = null
            etConfirmPin.error = null
            val pin = etNewPin.text.toString().trim()
            val confirm = etConfirmPin.text.toString().trim()

            if (pin.length < 4) {
                etNewPin.error = "PIN en az 4 karakter olmalı"
                etNewPin.requestFocus()
                return@setOnClickListener
            }
            if (pin != confirm) {
                etConfirmPin.error = "PIN'ler eşleşmiyor"
                etConfirmPin.requestFocus()
                return@setOnClickListener
            }

            if (AccountStore.setAdminPin(this, pin)) {
                etNewPin.text?.clear()
                etConfirmPin.text?.clear()
                isUnlocked = true
                Toast.makeText(this, "Yönetici PIN'i kaydedildi.", Toast.LENGTH_SHORT).show()
                updateScreenState()
            } else {
                Toast.makeText(this, "PIN kaydedilemedi.", Toast.LENGTH_SHORT).show()
            }
        }

        btnVerifyPin.setOnClickListener {
            etVerifyPin.error = null
            val pin = etVerifyPin.text.toString().trim()
            if (pin.isEmpty()) {
                etVerifyPin.error = "Lütfen PIN'i gir"
                etVerifyPin.requestFocus()
                return@setOnClickListener
            }

            if (AccountStore.verifyAdminPin(this, pin)) {
                etVerifyPin.text?.clear()
                isUnlocked = true
                updateScreenState()
            } else {
                etVerifyPin.error = "Yönetici PIN'i hatalı"
                etVerifyPin.requestFocus()
            }
        }

        btnTabPending.setOnClickListener {
            activeStatus = AccountStore.STATUS_PENDING
            renderReviews()
        }

        btnTabApproved.setOnClickListener {
            activeStatus = AccountStore.STATUS_APPROVED
            renderReviews()
        }

        btnTabRejected.setOnClickListener {
            activeStatus = AccountStore.STATUS_REJECTED
            renderReviews()
        }

        btnChangePin.setOnClickListener {
            showChangePinDialog()
        }

        updateScreenState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_UNLOCKED, isUnlocked)
        outState.putString(STATE_TAB, activeStatus)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun updateScreenState() {
        val pinSet = AccountStore.isAdminPinSet(this)
        when {
            !pinSet -> {
                layoutPinSetup.visibility = View.VISIBLE
                layoutPinVerify.visibility = View.GONE
                layoutModerationPanel.visibility = View.GONE
            }
            !isUnlocked -> {
                layoutPinSetup.visibility = View.GONE
                layoutPinVerify.visibility = View.VISIBLE
                layoutModerationPanel.visibility = View.GONE
            }
            else -> {
                layoutPinSetup.visibility = View.GONE
                layoutPinVerify.visibility = View.GONE
                layoutModerationPanel.visibility = View.VISIBLE
                renderReviews()
            }
        }
    }

    private fun styleTab(button: MaterialButton, selected: Boolean) {
        if (selected) {
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bioda_teal))
            button.setTextColor(ContextCompat.getColor(this, R.color.white))
        } else {
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bioda_purple_light))
            button.setTextColor(ContextCompat.getColor(this, R.color.bioda_purple))
        }
    }

    private fun formatStars(rating: Int): String {
        val clamped = rating.coerceIn(1, 5)
        return "★".repeat(clamped) + "☆".repeat(5 - clamped)
    }

    private fun renderReviews() {
        val all = AccountStore.getAllReviews(this)
        val pendingCount = all.count { it.status == AccountStore.STATUS_PENDING }
        val approvedCount = all.count { it.status == AccountStore.STATUS_APPROVED }
        val rejectedCount = all.count { it.status == AccountStore.STATUS_REJECTED }

        btnTabPending.text = "Bekleyen ($pendingCount)"
        btnTabApproved.text = "Onaylı ($approvedCount)"
        btnTabRejected.text = "Ret ($rejectedCount)"

        styleTab(btnTabPending, activeStatus == AccountStore.STATUS_PENDING)
        styleTab(btnTabApproved, activeStatus == AccountStore.STATUS_APPROVED)
        styleTab(btnTabRejected, activeStatus == AccountStore.STATUS_REJECTED)

        val filtered = all.filter { it.status == activeStatus }
        containerReviews.removeAllViews()

        if (filtered.isEmpty()) {
            cardEmptyReviews.visibility = View.VISIBLE
            tvEmptyReviews.text = when (activeStatus) {
                AccountStore.STATUS_PENDING -> "Onay bekleyen yorum yok."
                AccountStore.STATUS_APPROVED -> "Henüz onaylanmış yorum yok."
                else -> "Reddedilmiş yorum yok."
            }
            return
        }

        cardEmptyReviews.visibility = View.GONE

        filtered.forEach { review ->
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
                strokeColor = ContextCompat.getColor(this@AdminReviewsActivity, R.color.bioda_border)
                setCardBackgroundColor(ContextCompat.getColor(this@AdminReviewsActivity, R.color.white))
            }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val tvTarget = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "Profil: ${review.targetUsername}"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@AdminReviewsActivity, R.color.bioda_text_dark))
            }

            val badgeText = when (review.status) {
                AccountStore.STATUS_APPROVED -> "Onaylı"
                AccountStore.STATUS_REJECTED -> "Reddedildi"
                else -> "Bekliyor"
            }
            val badgeBg = when (review.status) {
                AccountStore.STATUS_APPROVED -> R.color.bioda_teal_light
                else -> R.color.bioda_purple_light
            }
            val badgeColor = when (review.status) {
                AccountStore.STATUS_APPROVED -> R.color.bioda_teal
                else -> R.color.bioda_purple
            }

            val tvBadge = TextView(this).apply {
                text = badgeText
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@AdminReviewsActivity, badgeColor))
                setBackgroundColor(ContextCompat.getColor(this@AdminReviewsActivity, badgeBg))
                setPadding(dp(8), dp(4), dp(8), dp(4))
            }

            topRow.addView(tvTarget)
            topRow.addView(tvBadge)

            val tvStars = TextView(this).apply {
                text = "${formatStars(review.rating)} (${review.rating}/5)"
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@AdminReviewsActivity, R.color.bioda_teal))
                setPadding(0, dp(6), 0, dp(2))
            }

            val stayTag = if (review.stayedTogether) "Birlikte kaldı ✓" else "Doğrulanmadı"
            val formattedDate = dateFormat.format(Date(review.createdAt))
            val tvMeta = TextView(this).apply {
                text = "Yazan: ${review.authorUsername} • $stayTag • $formattedDate"
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@AdminReviewsActivity, R.color.bioda_text_muted))
                setPadding(0, 0, 0, dp(8))
            }

            val tvComment = TextView(this).apply {
                text = review.comment
                textSize = 14f
                setTextColor(ContextCompat.getColor(this@AdminReviewsActivity, R.color.bioda_text_dark))
                setPadding(0, 0, 0, dp(12))
            }

            val actionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            when (review.status) {
                AccountStore.STATUS_PENDING -> {
                    val btnApprove = createActionButton(
                        label = "Onayla",
                        bgRes = R.color.bioda_teal,
                        textRes = R.color.white,
                        addEndMargin = true
                    ) {
                        AccountStore.moderateReview(this, review.id, approve = true)
                        Toast.makeText(this, "Yorum onaylandı ve yayınlandı.", Toast.LENGTH_SHORT).show()
                        renderReviews()
                    }
                    val btnReject = createActionButton(
                        label = "Reddet",
                        bgRes = R.color.bioda_purple_light,
                        textRes = R.color.bioda_purple,
                        addEndMargin = false
                    ) {
                        AccountStore.moderateReview(this, review.id, approve = false)
                        Toast.makeText(this, "Yorum reddedildi.", Toast.LENGTH_SHORT).show()
                        renderReviews()
                    }
                    actionRow.addView(btnApprove)
                    actionRow.addView(btnReject)
                }

                AccountStore.STATUS_APPROVED -> {
                    val btnUnpublish = createActionButton(
                        label = "Yayından kaldır",
                        bgRes = R.color.bioda_purple_light,
                        textRes = R.color.bioda_purple,
                        addEndMargin = true
                    ) {
                        AccountStore.moderateReview(this, review.id, approve = false)
                        Toast.makeText(this, "Yorum yayından kaldırıldı.", Toast.LENGTH_SHORT).show()
                        renderReviews()
                    }
                    val btnDelete = createActionButton(
                        label = "Sil",
                        bgRes = R.color.white,
                        textRes = R.color.bioda_purple,
                        strokeRes = R.color.bioda_border,
                        addEndMargin = false
                    ) {
                        confirmDeleteReview(review.id)
                    }
                    actionRow.addView(btnUnpublish)
                    actionRow.addView(btnDelete)
                }

                else -> {
                    val btnApprove = createActionButton(
                        label = "Onayla",
                        bgRes = R.color.bioda_teal,
                        textRes = R.color.white,
                        addEndMargin = true
                    ) {
                        AccountStore.moderateReview(this, review.id, approve = true)
                        Toast.makeText(this, "Yorum onaylandı ve yayınlandı.", Toast.LENGTH_SHORT).show()
                        renderReviews()
                    }
                    val btnDelete = createActionButton(
                        label = "Sil",
                        bgRes = R.color.white,
                        textRes = R.color.bioda_purple,
                        strokeRes = R.color.bioda_border,
                        addEndMargin = false
                    ) {
                        confirmDeleteReview(review.id)
                    }
                    actionRow.addView(btnApprove)
                    actionRow.addView(btnDelete)
                }
            }

            root.addView(topRow)
            root.addView(tvStars)
            root.addView(tvMeta)
            root.addView(tvComment)
            root.addView(actionRow)
            card.addView(root)
            containerReviews.addView(card)
        }
    }

    private fun createActionButton(
        label: String,
        bgRes: Int,
        textRes: Int,
        strokeRes: Int? = null,
        addEndMargin: Boolean,
        onClick: () -> Unit
    ): MaterialButton {
        return MaterialButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                if (addEndMargin) marginEnd = dp(8)
            }
            text = label
            isAllCaps = false
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            cornerRadius = dp(10)
            insetTop = 0
            insetBottom = 0
            minimumWidth = 0
            minimumHeight = 0
            setMinWidth(0)
            setMinHeight(0)
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this@AdminReviewsActivity, bgRes))
            setTextColor(ContextCompat.getColor(this@AdminReviewsActivity, textRes))
            if (strokeRes != null) {
                strokeWidth = dp(1)
                strokeColor = ColorStateList.valueOf(ContextCompat.getColor(this@AdminReviewsActivity, strokeRes))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun confirmDeleteReview(reviewId: String) {
        AlertDialog.Builder(this)
            .setTitle("Yorumu sil")
            .setMessage("Bu yorumu kalıcı olarak silmek istediğine emin misin?")
            .setPositiveButton("Sil") { _, _ ->
                AccountStore.deleteReview(this, reviewId)
                Toast.makeText(this, "Yorum silindi.", Toast.LENGTH_SHORT).show()
                renderReviews()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun showChangePinDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }

        val etCurrent = EditText(this).apply {
            hint = "Mevcut yönetici PIN'i"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etNext = EditText(this).apply {
            hint = "Yeni PIN (en az 4 karakter)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etNextConfirm = EditText(this).apply {
            hint = "Yeni PIN tekrar"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        layout.addView(etCurrent)
        layout.addView(etNext)
        layout.addView(etNextConfirm)

        AlertDialog.Builder(this)
            .setTitle("Yönetici PIN'ini değiştir")
            .setView(layout)
            .setPositiveButton("Kaydet") { _, _ ->
                val cur = etCurrent.text.toString().trim()
                val next = etNext.text.toString().trim()
                val confirm = etNextConfirm.text.toString().trim()
                when {
                    !AccountStore.verifyAdminPin(this, cur) ->
                        Toast.makeText(this, "Mevcut PIN hatalı.", Toast.LENGTH_SHORT).show()
                    next.length < 4 ->
                        Toast.makeText(this, "Yeni PIN en az 4 karakter olmalı.", Toast.LENGTH_SHORT).show()
                    next != confirm ->
                        Toast.makeText(this, "Yeni PIN'ler eşleşmiyor.", Toast.LENGTH_SHORT).show()
                    else -> {
                        AccountStore.setAdminPin(this, next)
                        Toast.makeText(this, "Yönetici PIN'i güncellendi.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }
}