package com.edanur.bioda

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class ProfileDetailsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_EDIT_MODE = "edit_mode"
        private const val STATE_PENDING_PHOTO = "state_pending_photo"
        private const val PHOTO_DIR_NAME = "profile_photos"
        private const val MAX_PHOTO_PX = 512
    }

    private lateinit var tvModeBadge: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvPhotoInitial: TextView
    private lateinit var ivProfilePhoto: ImageView
    private lateinit var btnPickPhoto: MaterialButton
    private lateinit var btnRemovePhoto: MaterialButton

    private lateinit var etFullName: EditText
    private lateinit var etUsername: EditText
    private lateinit var spinnerEducation: Spinner
    private lateinit var etAge: EditText
    private lateinit var spinnerGender: Spinner
    private lateinit var etBudget: EditText
    private lateinit var etProfession: EditText
    private lateinit var etHobbies: EditText

    private lateinit var btnSaveProfile: MaterialButton
    private lateinit var btnSkipOrBack: MaterialButton

    private val educationOptions = arrayOf(
        "Seçilmedi",
        "Lise",
        "Ön lisans",
        "Lisans",
        "Yüksek lisans",
        "Doktora",
        "Diğer"
    )

    private val genderOptions = arrayOf(
        "Belirtmek istemiyorum",
        "Kadın",
        "Erkek",
        "Diğer"
    )

    private var editMode = false
    private var accountUsername = ""
    private var originalPhotoPath = ""
    private var pendingPhotoPath = ""
    private var didSave = false

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val savedPath = saveResizedPhotoFromUri(uri)
        if (savedPath == null) {
            Toast.makeText(this, "Fotoğraf okunamadı. Başka bir görsel dene.", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        if (pendingPhotoPath != originalPhotoPath) {
            deleteIfOwnedPhoto(pendingPhotoPath)
        }
        pendingPhotoPath = savedPath
        renderPhoto(pendingPhotoPath)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile_details)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val current = AccountStore.getCurrentAccount(this)
        if (current == null) {
            Toast.makeText(this, "Önce giriş yapmalısın.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
            return
        }

        editMode = intent.getBooleanExtra(EXTRA_EDIT_MODE, false)
        accountUsername = current.username
        originalPhotoPath = current.photoPath
        pendingPhotoPath = savedInstanceState?.getString(STATE_PENDING_PHOTO) ?: originalPhotoPath

        tvModeBadge = findViewById(R.id.tvModeBadge)
        tvTitle = findViewById(R.id.tvTitle)
        tvSubtitle = findViewById(R.id.tvSubtitle)
        tvPhotoInitial = findViewById(R.id.tvPhotoInitial)
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto)
        btnPickPhoto = findViewById(R.id.btnPickPhoto)
        btnRemovePhoto = findViewById(R.id.btnRemovePhoto)

        etFullName = findViewById(R.id.etFullName)
        etUsername = findViewById(R.id.etUsername)
        spinnerEducation = findViewById(R.id.spinnerEducation)
        etAge = findViewById(R.id.etAge)
        spinnerGender = findViewById(R.id.spinnerGender)
        etBudget = findViewById(R.id.etBudget)
        etProfession = findViewById(R.id.etProfession)
        etHobbies = findViewById(R.id.etHobbies)

        btnSaveProfile = findViewById(R.id.btnSaveProfile)
        btnSkipOrBack = findViewById(R.id.btnSkipOrBack)

        spinnerEducation.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            educationOptions
        )
        spinnerGender.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            genderOptions
        )

        if (editMode) {
            tvModeBadge.text = "Ayarlar"
            tvTitle.text = "Profilini güncelle"
            tvSubtitle.text = "Bilgilerini ve profil fotoğrafını dilediğinde düzenleyebilirsin."
            btnSaveProfile.text = "Değişiklikleri kaydet"
            btnSkipOrBack.text = "Geri"
        } else {
            tvModeBadge.text = "Profil oluştur"
            tvTitle.text = "Kişisel bilgilerini tamamla"
            tvSubtitle.text = "Eğitim, bütçe, meslek ve hobilerini ekle; istersen profil fotoğrafı seç."
            btnSaveProfile.text = "Kaydet ve devam et"
            btnSkipOrBack.text = "Şimdilik atla"
        }

        if (savedInstanceState == null) {
            etFullName.setText(current.fullName)
            etUsername.setText(current.username)
            if (current.age > 0) etAge.setText(current.age.toString())
            if (current.budget > 0L) etBudget.setText(current.budget.toString())
            etProfession.setText(current.profession)
            etHobbies.setText(current.hobbies)

            val eduIndex = educationOptions.indexOf(current.education)
            spinnerEducation.setSelection(if (eduIndex >= 0) eduIndex else 0)

            val genderIndex = genderOptions.indexOf(current.gender)
            spinnerGender.setSelection(if (genderIndex >= 0) genderIndex else 0)
        }

        updateInitialLetter(current.fullName, current.username)
        renderPhoto(pendingPhotoPath)

        btnPickPhoto.setOnClickListener {
            pickPhotoLauncher.launch("image/*")
        }

        btnRemovePhoto.setOnClickListener {
            if (pendingPhotoPath != originalPhotoPath) {
                deleteIfOwnedPhoto(pendingPhotoPath)
            }
            pendingPhotoPath = ""
            updateInitialLetter(etFullName.text.toString(), etUsername.text.toString())
            renderPhoto("")
        }

        btnSaveProfile.setOnClickListener {
            saveProfile()
        }

        btnSkipOrBack.setOnClickListener {
            if (editMode) {
                finish()
            } else {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING_PHOTO, pendingPhotoPath)
    }

    override fun onDestroy() {
        if (isFinishing && !didSave && pendingPhotoPath != originalPhotoPath) {
            deleteIfOwnedPhoto(pendingPhotoPath)
        }
        super.onDestroy()
    }

    private fun updateInitialLetter(fullName: String, username: String) {
        val source = fullName.trim().ifEmpty { username.trim().removePrefix("@") }
        tvPhotoInitial.text = source.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }

    private fun renderPhoto(path: String) {
        val file = if (path.isNotBlank()) File(path) else null
        if (file != null && file.exists()) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap != null) {
                ivProfilePhoto.setImageBitmap(bitmap)
                ivProfilePhoto.visibility = View.VISIBLE
                tvPhotoInitial.visibility = View.GONE
                btnRemovePhoto.visibility = View.VISIBLE
                return
            }
        }
        ivProfilePhoto.setImageDrawable(null)
        ivProfilePhoto.visibility = View.GONE
        tvPhotoInitial.visibility = View.VISIBLE
        btnRemovePhoto.visibility = View.GONE
    }

    private fun saveProfile() {
        etFullName.error = null
        etUsername.error = null
        etAge.error = null
        etBudget.error = null

        val fullName = etFullName.text.toString().trim()
        val rawUsername = etUsername.text.toString().trim()
        val ageText = etAge.text.toString().trim()
        val budgetText = etBudget.text.toString().trim()
        val profession = etProfession.text.toString().trim()
        val hobbies = etHobbies.text.toString().trim()

        val selectedEducation = spinnerEducation.selectedItem?.toString().orEmpty()
        val education = if (selectedEducation == "Seçilmedi") "" else selectedEducation
        val gender = spinnerGender.selectedItem?.toString().orEmpty()

        if (fullName.length < 2) {
            etFullName.error = "Lütfen ad ve soyadını gir"
            etFullName.requestFocus()
            return
        }
        if (!AccountStore.isValidUsername(rawUsername)) {
            etUsername.error = "3-24 karakter olmalı (harf, rakam, _, .)"
            etUsername.requestFocus()
            return
        }

        val age = ageText.toIntOrNull()
        if (age == null || age !in 16..99) {
            etAge.error = "Lütfen 16-99 arasında bir yaş gir"
            etAge.requestFocus()
            return
        }

        val budget = budgetText.toLongOrNull()
        if (budget == null || budget <= 0L) {
            etBudget.error = "Lütfen geçerli bir aylık bütçe gir"
            etBudget.requestFocus()
            return
        }

        val result = AccountStore.updateProfile(
            context = this,
            oldUsername = accountUsername,
            newRawUsername = rawUsername,
            fullName = fullName,
            education = education,
            age = age,
            gender = gender,
            budget = budget,
            profession = profession,
            hobbies = hobbies,
            photoPath = pendingPhotoPath
        )

        if (!result.ok) {
            etUsername.error = result.message
            etUsername.requestFocus()
            return
        }

        didSave = true
        if (originalPhotoPath != pendingPhotoPath) {
            deleteIfOwnedPhoto(originalPhotoPath)
            originalPhotoPath = pendingPhotoPath
        }
        accountUsername = result.account?.username ?: AccountStore.normalizeUsername(rawUsername)

        Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
        if (editMode) {
            finish()
        } else {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun saveResizedPhotoFromUri(uri: Uri): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_PHOTO_PX)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotation = getExifRotationDegrees(uri)
            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } else {
                decoded
            }

            val largerSide = max(rotated.width, rotated.height)
            val finalBitmap = if (largerSide > MAX_PHOTO_PX) {
                val scale = MAX_PHOTO_PX.toFloat() / largerSide
                val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
            } else {
                rotated
            }

            val photoDir = File(filesDir, PHOTO_DIR_NAME).apply { mkdirs() }
            val outFile = File(photoDir, "avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }

            if (finalBitmap !== rotated) finalBitmap.recycle()
            if (rotated !== decoded) rotated.recycle()
            decoded.recycle()

            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDim * 2 || height / inSampleSize > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun getExifRotationDegrees(uri: Uri): Float {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } else {
                0f
            }
        } catch (_: Exception) {
            0f
        }
    }

    private fun deleteIfOwnedPhoto(path: String) {
        if (path.isBlank()) return
        try {
            val dir = File(filesDir, PHOTO_DIR_NAME).canonicalFile
            val file = File(path).canonicalFile
            if (file.parentFile == dir && file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }
}