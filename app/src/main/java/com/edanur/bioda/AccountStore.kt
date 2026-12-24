package com.edanur.bioda

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

object AccountStore {

    private const val PREFS_NAME = "bioda_accounts_prefs"
    private const val LEGACY_PREFS_NAME = "bioda_prefs"

    private const val KEY_ACCOUNTS = "accounts_json"
    private const val KEY_CURRENT_USER = "current_username"
    private const val KEY_REVIEWS = "reviews_json"
    private const val KEY_ADMIN_PIN_HASH = "admin_pin_hash"
    private const val KEY_ADMIN_PIN_SALT = "admin_pin_salt"

    const val STATUS_PENDING = "PENDING"
    const val STATUS_APPROVED = "APPROVED"
    const val STATUS_REJECTED = "REJECTED"

    data class Account(
        val username: String,
        val passwordHash: String,
        val passwordSalt: String,
        val fullName: String,
        val education: String = "",
        val age: Int = 0,
        val gender: String = "",
        val budget: Long = 0L,
        val profession: String = "",
        val hobbies: String = "",
        val photoPath: String = "",
        val createdAt: Long = System.currentTimeMillis()
    )

    data class RoommateReview(
        val id: String,
        val targetUsername: String,
        val authorUsername: String,
        val rating: Int,
        val comment: String,
        val stayedTogether: Boolean,
        val status: String,
        val createdAt: Long,
        val reviewedAt: Long = 0L
    )

    data class AuthResult(
        val ok: Boolean,
        val message: String,
        val account: Account? = null
    )

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun syncLegacyUsername(context: Context, username: String) {
        context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("username", username)
            .apply()
    }

    fun normalizeUsername(raw: String): String {
        val cleaned = raw.trim().replace("\\s+".toRegex(), "_")
        if (cleaned.isEmpty()) return ""
        return if (cleaned.startsWith("@")) cleaned else "@$cleaned"
    }

    fun isValidUsername(raw: String): Boolean {
        val normalized = normalizeUsername(raw)
        val stripped = normalized.removePrefix("@")
        val regex = Regex("^[a-zA-Z0-9._çğıöşüÇĞİÖŞÜ]{3,24}$")
        return regex.matches(stripped)
    }

    private fun usernameKey(username: String): String {
        return normalizeUsername(username).lowercase(Locale.ROOT)
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashSecret(secret: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$secret".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(digest.digest(input), Base64.NO_WRAP)
    }

    private fun verifySecret(secret: String, salt: String, expectedHash: String): Boolean {
        val actual = Base64.decode(hashSecret(secret, salt), Base64.NO_WRAP)
        val expected = try {
            Base64.decode(expectedHash, Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        return MessageDigest.isEqual(actual, expected)
    }

    private fun loadAccounts(context: Context): MutableList<Account> {
        val raw = prefs(context).getString(KEY_ACCOUNTS, null) ?: return mutableListOf()
        val list = mutableListOf<Account>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    Account(
                        username = obj.optString("username", ""),
                        passwordHash = obj.optString("passwordHash", ""),
                        passwordSalt = obj.optString("passwordSalt", ""),
                        fullName = obj.optString("fullName", ""),
                        education = obj.optString("education", ""),
                        age = obj.optInt("age", 0),
                        gender = obj.optString("gender", ""),
                        budget = obj.optLong("budget", 0L),
                        profession = obj.optString("profession", ""),
                        hobbies = obj.optString("hobbies", ""),
                        photoPath = obj.optString("photoPath", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {
            return mutableListOf()
        }
        return list
    }

    private fun saveAccounts(context: Context, accounts: List<Account>) {
        val array = JSONArray()
        accounts.forEach { acc ->
            array.put(
                JSONObject().apply {
                    put("username", acc.username)
                    put("passwordHash", acc.passwordHash)
                    put("passwordSalt", acc.passwordSalt)
                    put("fullName", acc.fullName)
                    put("education", acc.education)
                    put("age", acc.age)
                    put("gender", acc.gender)
                    put("budget", acc.budget)
                    put("profession", acc.profession)
                    put("hobbies", acc.hobbies)
                    put("photoPath", acc.photoPath)
                    put("createdAt", acc.createdAt)
                }
            )
        }
        prefs(context).edit().putString(KEY_ACCOUNTS, array.toString()).apply()
    }

    fun registerAccount(
        context: Context,
        fullName: String,
        rawUsername: String,
        password: String,
        education: String = "",
        age: Int = 0,
        gender: String = "",
        budget: Long = 0L,
        profession: String = "",
        hobbies: String = "",
        photoPath: String = ""
    ): AuthResult {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return AuthResult(false, "Lütfen ad ve soyadını gir.")
        }
        if (!isValidUsername(rawUsername)) {
            return AuthResult(false, "Kullanıcı adı 3-24 karakter olmalı (harf, rakam, _, .).")
        }
        if (password.length < 4) {
            return AuthResult(false, "Şifre en az 4 karakter olmalı.")
        }

        val normalized = normalizeUsername(rawUsername)
        val accounts = loadAccounts(context)
        if (accounts.any { usernameKey(it.username) == usernameKey(normalized) }) {
            return AuthResult(false, "Bu kullanıcı adı zaten kayıtlı.")
        }

        val salt = generateSalt()
        val account = Account(
            username = normalized,
            passwordHash = hashSecret(password, salt),
            passwordSalt = salt,
            fullName = cleanName,
            education = education.trim(),
            age = age,
            gender = gender.trim(),
            budget = budget,
            profession = profession.trim(),
            hobbies = hobbies.trim(),
            photoPath = photoPath.trim()
        )

        accounts.add(account)
        saveAccounts(context, accounts)
        prefs(context).edit().putString(KEY_CURRENT_USER, account.username).apply()
        syncLegacyUsername(context, account.username)

        return AuthResult(true, "Hesabın oluşturuldu!", account)
    }

    fun login(context: Context, rawUsername: String, password: String): AuthResult {
        val normalized = normalizeUsername(rawUsername)
        if (normalized.isEmpty()) {
            return AuthResult(false, "Lütfen kullanıcı adını gir.")
        }
        if (password.isEmpty()) {
            return AuthResult(false, "Lütfen şifreni gir.")
        }

        val account = loadAccounts(context)
            .firstOrNull { usernameKey(it.username) == usernameKey(normalized) }
            ?: return AuthResult(false, "Bu kullanıcı adıyla kayıtlı hesap bulunamadı.")

        if (!verifySecret(password, account.passwordSalt, account.passwordHash)) {
            return AuthResult(false, "Şifre hatalı.")
        }

        prefs(context).edit().putString(KEY_CURRENT_USER, account.username).apply()
        syncLegacyUsername(context, account.username)
        return AuthResult(true, "Hoş geldin, ${account.fullName}!", account)
    }

    fun logout(context: Context) {
        prefs(context).edit().remove(KEY_CURRENT_USER).apply()
    }

    fun getCurrentAccount(context: Context): Account? {
        val current = prefs(context).getString(KEY_CURRENT_USER, null) ?: return null
        return getAccountByUsername(context, current)
    }

    fun getAccountByUsername(context: Context, username: String): Account? {
        val key = usernameKey(username)
        if (key.isEmpty()) return null
        return loadAccounts(context).firstOrNull { usernameKey(it.username) == key }
    }

    fun updateProfile(
        context: Context,
        oldUsername: String,
        newRawUsername: String,
        fullName: String,
        education: String,
        age: Int,
        gender: String,
        budget: Long,
        profession: String,
        hobbies: String,
        photoPath: String
    ): AuthResult {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return AuthResult(false, "Ad soyad en az 2 karakter olmalı.")
        }
        if (!isValidUsername(newRawUsername)) {
            return AuthResult(false, "Kullanıcı adı 3-24 karakter olmalı (harf, rakam, _, .).")
        }

        val newNormalized = normalizeUsername(newRawUsername)
        val oldKey = usernameKey(oldUsername)
        val newKey = usernameKey(newNormalized)

        val accounts = loadAccounts(context)
        val index = accounts.indexOfFirst { usernameKey(it.username) == oldKey }
        if (index < 0) {
            return AuthResult(false, "Hesap bulunamadı.")
        }

        if (oldKey != newKey && accounts.any { usernameKey(it.username) == newKey }) {
            return AuthResult(false, "Bu kullanıcı adı başka bir hesapta kullanılıyor.")
        }

        val updated = accounts[index].copy(
            username = newNormalized,
            fullName = cleanName,
            education = education.trim(),
            age = age,
            gender = gender.trim(),
            budget = budget,
            profession = profession.trim(),
            hobbies = hobbies.trim(),
            photoPath = photoPath.trim()
        )
        accounts[index] = updated
        saveAccounts(context, accounts)

        if (oldKey != newKey) {
            val reviews = loadReviews(context).map { review ->
                review.copy(
                    targetUsername = if (usernameKey(review.targetUsername) == oldKey) newNormalized else review.targetUsername,
                    authorUsername = if (usernameKey(review.authorUsername) == oldKey) newNormalized else review.authorUsername
                )
            }
            saveReviews(context, reviews)
        }

        val current = prefs(context).getString(KEY_CURRENT_USER, null)
        if (current != null && usernameKey(current) == oldKey) {
            prefs(context).edit().putString(KEY_CURRENT_USER, updated.username).apply()
            syncLegacyUsername(context, updated.username)
        }

        return AuthResult(true, "Profil bilgilerin güncellendi.", updated)
    }

    // --- Yorum ve Yıldız Puanı (Yönetici Onaylı) ---

    private fun loadReviews(context: Context): MutableList<RoommateReview> {
        val raw = prefs(context).getString(KEY_REVIEWS, null) ?: return mutableListOf()
        val list = mutableListOf<RoommateReview>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    RoommateReview(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        targetUsername = obj.optString("targetUsername", ""),
                        authorUsername = obj.optString("authorUsername", ""),
                        rating = obj.optInt("rating", 5).coerceIn(1, 5),
                        comment = obj.optString("comment", ""),
                        stayedTogether = obj.optBoolean("stayedTogether", false),
                        status = obj.optString("status", STATUS_PENDING),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        reviewedAt = obj.optLong("reviewedAt", 0L)
                    )
                )
            }
        } catch (_: Exception) {
            return mutableListOf()
        }
        return list
    }

    private fun saveReviews(context: Context, reviews: List<RoommateReview>) {
        val array = JSONArray()
        reviews.forEach { review ->
            array.put(
                JSONObject().apply {
                    put("id", review.id)
                    put("targetUsername", review.targetUsername)
                    put("authorUsername", review.authorUsername)
                    put("rating", review.rating)
                    put("comment", review.comment)
                    put("stayedTogether", review.stayedTogether)
                    put("status", review.status)
                    put("createdAt", review.createdAt)
                    put("reviewedAt", review.reviewedAt)
                }
            )
        }
        prefs(context).edit().putString(KEY_REVIEWS, array.toString()).apply()
    }

    fun submitReview(
        context: Context,
        targetUsername: String,
        authorUsername: String,
        rating: Int,
        comment: String,
        stayedTogether: Boolean
    ): Pair<Boolean, String> {
        if (!stayedTogether) {
            return false to "Yorum göndermek için birlikte evde kaldığını onaylamalısın."
        }
        val cleanComment = comment.trim()
        if (cleanComment.length < 5) {
            return false to "Lütfen en az 5 karakterlik bir yorum yaz."
        }
        val normTarget = normalizeUsername(targetUsername)
        val normAuthor = normalizeUsername(authorUsername)
        if (usernameKey(normTarget) == usernameKey(normAuthor)) {
            return false to "Kendi profiline yorum yapamazsın."
        }

        val reviews = loadReviews(context)
        reviews.add(
            RoommateReview(
                id = UUID.randomUUID().toString(),
                targetUsername = normTarget,
                authorUsername = normAuthor,
                rating = rating.coerceIn(1, 5),
                comment = cleanComment,
                stayedTogether = true,
                status = STATUS_PENDING,
                createdAt = System.currentTimeMillis()
            )
        )
        saveReviews(context, reviews)
        return true to "Yorumun yönetici onayına gönderildi. Onaylandığında profilde görünecek."
    }

    fun getApprovedReviewsFor(context: Context, targetUsername: String): List<RoommateReview> {
        val key = usernameKey(targetUsername)
        return loadReviews(context)
            .filter { usernameKey(it.targetUsername) == key && it.status == STATUS_APPROVED }
            .sortedByDescending { it.createdAt }
    }

    fun getAverageRatingFor(context: Context, targetUsername: String): Pair<Double, Int> {
        val approved = getApprovedReviewsFor(context, targetUsername)
        if (approved.isEmpty()) return 0.0 to 0
        val avg = approved.map { it.rating }.average()
        return avg to approved.size
    }

    fun getPendingReviews(context: Context): List<RoommateReview> {
        return loadReviews(context)
            .filter { it.status == STATUS_PENDING }
            .sortedByDescending { it.createdAt }
    }

    fun getAllReviews(context: Context): List<RoommateReview> {
        return loadReviews(context).sortedByDescending { it.createdAt }
    }

    fun moderateReview(context: Context, reviewId: String, approve: Boolean): Boolean {
        val reviews = loadReviews(context)
        val index = reviews.indexOfFirst { it.id == reviewId }
        if (index < 0) return false
        reviews[index] = reviews[index].copy(
            status = if (approve) STATUS_APPROVED else STATUS_REJECTED,
            reviewedAt = System.currentTimeMillis()
        )
        saveReviews(context, reviews)
        return true
    }

    fun deleteReview(context: Context, reviewId: String): Boolean {
        val reviews = loadReviews(context)
        val removed = reviews.removeAll { it.id == reviewId }
        if (removed) saveReviews(context, reviews)
        return removed
    }

    // --- Yönetici PIN Kontrolü ---

    fun isAdminPinSet(context: Context): Boolean {
        return !prefs(context).getString(KEY_ADMIN_PIN_HASH, null).isNullOrEmpty()
    }

    fun setAdminPin(context: Context, pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length < 4) return false
        val salt = generateSalt()
        prefs(context).edit()
            .putString(KEY_ADMIN_PIN_SALT, salt)
            .putString(KEY_ADMIN_PIN_HASH, hashSecret(clean, salt))
            .apply()
        return true
    }

    fun verifyAdminPin(context: Context, pin: String): Boolean {
        val salt = prefs(context).getString(KEY_ADMIN_PIN_SALT, null) ?: return false
        val hash = prefs(context).getString(KEY_ADMIN_PIN_HASH, null) ?: return false
        return verifySecret(pin.trim(), salt, hash)
    }
}