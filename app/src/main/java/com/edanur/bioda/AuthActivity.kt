package com.edanur.bioda

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class AuthActivity : AppCompatActivity() {

    private enum class Section { LANDING, LOGIN, REGISTER }

    private lateinit var mainScroll: ScrollView
    private lateinit var layoutLanding: LinearLayout
    private lateinit var layoutLogin: LinearLayout
    private lateinit var layoutRegister: LinearLayout

    private lateinit var cardActiveSession: MaterialCardView
    private lateinit var tvActiveSessionUser: TextView

    private lateinit var etLoginUsername: EditText
    private lateinit var etLoginPassword: EditText

    private lateinit var etRegFullName: EditText
    private lateinit var etRegUsername: EditText
    private lateinit var etRegPassword: EditText
    private lateinit var etRegPasswordConfirm: EditText

    private var currentSection = Section.LANDING

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_auth)

        mainScroll = findViewById(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainScroll) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        layoutLanding = findViewById(R.id.layoutLanding)
        layoutLogin = findViewById(R.id.layoutLogin)
        layoutRegister = findViewById(R.id.layoutRegister)

        cardActiveSession = findViewById(R.id.cardActiveSession)
        tvActiveSessionUser = findViewById(R.id.tvActiveSessionUser)

        etLoginUsername = findViewById(R.id.etLoginUsername)
        etLoginPassword = findViewById(R.id.etLoginPassword)

        etRegFullName = findViewById(R.id.etRegFullName)
        etRegUsername = findViewById(R.id.etRegUsername)
        etRegPassword = findViewById(R.id.etRegPassword)
        etRegPasswordConfirm = findViewById(R.id.etRegPasswordConfirm)

        val btnContinueSession = findViewById<MaterialButton>(R.id.btnContinueSession)
        val btnLogoutSession = findViewById<MaterialButton>(R.id.btnLogoutSession)
        val btnOpenLogin = findViewById<MaterialButton>(R.id.btnOpenLogin)
        val btnOpenRegister = findViewById<MaterialButton>(R.id.btnOpenRegister)

        val btnSubmitLogin = findViewById<MaterialButton>(R.id.btnSubmitLogin)
        val btnSwitchToRegister = findViewById<MaterialButton>(R.id.btnSwitchToRegister)
        val btnLoginBack = findViewById<MaterialButton>(R.id.btnLoginBack)

        val btnSubmitRegister = findViewById<MaterialButton>(R.id.btnSubmitRegister)
        val btnSwitchToLogin = findViewById<MaterialButton>(R.id.btnSwitchToLogin)
        val btnRegBack = findViewById<MaterialButton>(R.id.btnRegBack)

        // Telefonun geri tuşu: Giriş/Kayıt ekranındayken uygulamayı kapatmak yerine açılışa döner
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentSection != Section.LANDING) {
                    showSection(Section.LANDING)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        btnOpenLogin.setOnClickListener { showSection(Section.LOGIN) }
        btnOpenRegister.setOnClickListener { showSection(Section.REGISTER) }
        btnSwitchToRegister.setOnClickListener { showSection(Section.REGISTER) }
        btnSwitchToLogin.setOnClickListener { showSection(Section.LOGIN) }
        btnLoginBack.setOnClickListener { showSection(Section.LANDING) }
        btnRegBack.setOnClickListener { showSection(Section.LANDING) }

        btnContinueSession.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        btnLogoutSession.setOnClickListener {
            AccountStore.logout(this)
            refreshActiveSessionCard()
            Toast.makeText(this, "Oturum kapatıldı.", Toast.LENGTH_SHORT).show()
        }

        btnSubmitLogin.setOnClickListener {
            clearErrors()
            val rawUser = etLoginUsername.text.toString().trim()
            val password = etLoginPassword.text.toString()

            if (rawUser.isEmpty()) {
                etLoginUsername.error = "Lütfen kullanıcı adını gir"
                etLoginUsername.requestFocus()
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                etLoginPassword.error = "Lütfen şifreni gir"
                etLoginPassword.requestFocus()
                return@setOnClickListener
            }

            val result = AccountStore.login(this, rawUser, password)
            if (result.ok) {
                etLoginPassword.text?.clear()
                Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
            } else {
                if (result.message.contains("Şifre")) {
                    etLoginPassword.error = result.message
                    etLoginPassword.requestFocus()
                } else {
                    etLoginUsername.error = result.message
                    etLoginUsername.requestFocus()
                }
            }
        }

        btnSubmitRegister.setOnClickListener {
            clearErrors()
            val fullName = etRegFullName.text.toString().trim()
            val rawUser = etRegUsername.text.toString().trim()
            val password = etRegPassword.text.toString()
            val passwordConfirm = etRegPasswordConfirm.text.toString()

            if (fullName.length < 2) {
                etRegFullName.error = "Lütfen ad ve soyadını gir"
                etRegFullName.requestFocus()
                return@setOnClickListener
            }
            if (!AccountStore.isValidUsername(rawUser)) {
                etRegUsername.error = "3-24 karakter olmalı (harf, rakam, _, .)"
                etRegUsername.requestFocus()
                return@setOnClickListener
            }
            if (password.length < 4) {
                etRegPassword.error = "Şifre en az 4 karakter olmalı"
                etRegPassword.requestFocus()
                return@setOnClickListener
            }
            if (password != passwordConfirm) {
                etRegPasswordConfirm.error = "Şifreler eşleşmiyor"
                etRegPasswordConfirm.requestFocus()
                return@setOnClickListener
            }

            val result = AccountStore.registerAccount(
                context = this,
                fullName = fullName,
                rawUsername = rawUser,
                password = password
            )

            if (result.ok) {
                etRegPassword.text?.clear()
                etRegPasswordConfirm.text?.clear()
                Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
                val intent = Intent(this, ProfileDetailsActivity::class.java).apply {
                    putExtra(ProfileDetailsActivity.EXTRA_EDIT_MODE, false)
                }
                startActivity(intent)
            } else {
                etRegUsername.error = result.message
                etRegUsername.requestFocus()
            }
        }

        showSection(Section.LANDING)
    }

    override fun onResume() {
        super.onResume()
        refreshActiveSessionCard()
    }

    private fun refreshActiveSessionCard() {
        val current = AccountStore.getCurrentAccount(this)
        if (current != null) {
            cardActiveSession.visibility = View.VISIBLE
            tvActiveSessionUser.text = "${current.fullName} (${current.username})"
        } else {
            cardActiveSession.visibility = View.GONE
        }
    }

    private fun showSection(section: Section) {
        currentSection = section
        clearErrors()
        layoutLanding.visibility = if (section == Section.LANDING) View.VISIBLE else View.GONE
        layoutLogin.visibility = if (section == Section.LOGIN) View.VISIBLE else View.GONE
        layoutRegister.visibility = if (section == Section.REGISTER) View.VISIBLE else View.GONE
        mainScroll.post { mainScroll.smoothScrollTo(0, 0) }
    }

    private fun clearErrors() {
        etLoginUsername.error = null
        etLoginPassword.error = null
        etRegFullName.error = null
        etRegUsername.error = null
        etRegPassword.error = null
        etRegPasswordConfirm.error = null
    }
}