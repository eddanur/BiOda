package com.edanur.bioda

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val prefs = getSharedPreferences("bioda_prefs", Context.MODE_PRIVATE)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val cardAnonymous = findViewById<MaterialCardView>(R.id.cardAnonymous)
        val cbAnonymous = findViewById<CheckBox>(R.id.cbAnonymous)
        val tvAnonymousDesc = findViewById<TextView>(R.id.tvAnonymousDesc)
        val swShareOptional = findViewById<SwitchCompat>(R.id.swShareOptional)
        val swAllowEdit = findViewById<SwitchCompat>(R.id.swAllowEdit)
        val swBlockUnwanted = findViewById<SwitchCompat>(R.id.swBlockUnwanted)
        val btnContinue = findViewById<MaterialButton>(R.id.btnContinue)

        // Önceden kaydedilmiş ayar varsa ekrana geri yükle
        etUsername.setText(prefs.getString("username", ""))
        cbAnonymous.isChecked = prefs.getBoolean("is_anonymous", true)
        swShareOptional.isChecked = prefs.getBoolean("share_optional", true)
        swAllowEdit.isChecked = prefs.getBoolean("allow_edit", true)
        swBlockUnwanted.isChecked = prefs.getBoolean("block_unwanted", true)

        fun updateAnonymousText(checked: Boolean) {
            tvAnonymousDesc.text = if (checked) {
                "Gerçek adın gösterilmez"
            } else {
                "Profilin kullanıcı adınla birlikte görünür"
            }
        }
        updateAnonymousText(cbAnonymous.isChecked)

        // Mor kartın herhangi bir yerine tıklayınca anonim seçeneğini değiştir
        cardAnonymous.setOnClickListener {
            val newState = !cbAnonymous.isChecked
            cbAnonymous.isChecked = newState
            updateAnonymousText(newState)
        }

        btnContinue.setOnClickListener {
            val rawName = etUsername.text.toString().trim()
            if (rawName.isEmpty()) {
                etUsername.error = "Lütfen bir kullanıcı adı gir"
                etUsername.requestFocus()
                return@setOnClickListener
            }

            val formattedUsername = if (rawName.startsWith("@")) rawName else "@$rawName"

            prefs.edit()
                .putString("username", formattedUsername)
                .putBoolean("is_anonymous", cbAnonymous.isChecked)
                .putBoolean("share_optional", swShareOptional.isChecked)
                .putBoolean("allow_edit", swAllowEdit.isChecked)
                .putBoolean("block_unwanted", swBlockUnwanted.isChecked)
                .apply()

            Toast.makeText(
                this,
                "$formattedUsername için gizlilik ayarları kaydedildi!",
                Toast.LENGTH_SHORT
            ).show()

            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }
}