package com.edanur.bioda

import kotlin.math.abs
import kotlin.math.round

/**
 * Kullanıcı yaşam tercihleri ve mahremiyet bilgilerini tutan model.
 * Kriter değerleri 0, 1 veya 2 olarak ölçeklenir.
 */
data class UserProfile(
    val username: String,
    val cityDistrict: String,
    val isAnonymous: Boolean = true,
    val shareExtraInfo: Boolean = false,
    val cleanliness: Int,    // 0: Rahat, 1: Orta, 2: Düzenli
    val sleepSchedule: Int,  // 0: Gece kuşu (01:00+), 1: 23:00 civarı, 2: Erken (22:00 öncesi)
    val noiseTolerance: Int, // 0: Yüksek sese açık, 1: Makul, 2: Sessiz saatlere dikkat
    val guestPolicy: Int,    // 0: Sık misafir uygun, 1: Önceden haber verilsin, 2: Nadiren
    val smoking: Int,        // 0: Kullanıyor, 1: Dışarıda / balkonda, 2: Kullanmıyor
    val alcohol: Int,        // 0: Kullanıyor, 1: Nadiren, 2: Kullanmıyor
    val foodHabit: Int,      // 0: Ortak yemek, 1: Esnek, 2: Ayrı hazırlar
    val personalCare: Int    // 0: Rahat, 1: Orta, 2: Titiz
)

data class MatchResult(
    val profile: UserProfile,
    val scorePercent: Int,
    val criterionDetails: Map<String, String>
)

object MatchingEngine {

    // İki değer arasındaki farka göre 0.0 - 1.0 arası uyum puanı (s_i)
    private fun similarity(a: Int, b: Int): Double {
        return when (abs(a - b)) {
            0 -> 1.0
            1 -> 0.5
            else -> 0.0
        }
    }

    private fun labelFor(sim: Double): String {
        return when {
            sim >= 1.0 -> "Yüksek uyum"
            sim >= 0.5 -> "Benzer"
            else -> "Düşük uyum"
        }
    }

    // E(A,B) = 100 * (Toplam(w_i * s_i)) / Toplam(w_i)
    fun calculateMatch(me: UserProfile, candidate: UserProfile): MatchResult {
        // Prototip başlangıç ağırlıkları (toplam = 100). Pilot test sonrası güncellenebilir.
        val criteria = listOf(
            Triple("Temizlik", 20.0, similarity(me.cleanliness, candidate.cleanliness)),
            Triple("Uyku düzeni", 15.0, similarity(me.sleepSchedule, candidate.sleepSchedule)),
            Triple("Gürültü", 20.0, similarity(me.noiseTolerance, candidate.noiseTolerance)),
            Triple("Misafir", 15.0, similarity(me.guestPolicy, candidate.guestPolicy)),
            Triple("Sigara", 15.0, similarity(me.smoking, candidate.smoking)),
            Triple("Alkol", 5.0, similarity(me.alcohol, candidate.alcohol)),
            Triple("Yemek", 5.0, similarity(me.foodHabit, candidate.foodHabit)),
            Triple("Kişisel bakım", 5.0, similarity(me.personalCare, candidate.personalCare))
        )

        var weightedSum = 0.0
        var totalWeight = 0.0
        val details = mutableMapOf<String, String>()

        for ((name, weight, sim) in criteria) {
            weightedSum += weight * sim
            totalWeight += weight
            details[name] = labelFor(sim)
        }

        val score = round((weightedSum / totalWeight) * 100.0).toInt()
        return MatchResult(candidate, score, details)
    }

    // Arayüzde ve aramada kullanılacak örnek aday profilleri
    val sampleProfiles = listOf(
        UserProfile(
            username = "@deniz_24",
            cityDistrict = "Burdur / Bucak",
            cleanliness = 2, sleepSchedule = 1, noiseTolerance = 2,
            guestPolicy = 1, smoking = 2, alcohol = 2, foodHabit = 1, personalCare = 2
        ),
        UserProfile(
            username = "@ada_18",
            cityDistrict = "Bursa / Nilüfer",
            cleanliness = 2, sleepSchedule = 2, noiseTolerance = 2,
            guestPolicy = 1, smoking = 2, alcohol = 1, foodHabit = 2, personalCare = 2
        ),
        UserProfile(
            username = "@mavi_06",
            cityDistrict = "Burdur / Merkez",
            cleanliness = 1, sleepSchedule = 1, noiseTolerance = 2,
            guestPolicy = 0, smoking = 2, alcohol = 1, foodHabit = 1, personalCare = 1
        ),
        UserProfile(
            username = "@yolcu_31",
            cityDistrict = "Bursa / Görükle",
            cleanliness = 1, sleepSchedule = 0, noiseTolerance = 1,
            guestPolicy = 1, smoking = 1, alcohol = 1, foodHabit = 0, personalCare = 1
        ),
        UserProfile(
            username = "@kuzey_16",
            cityDistrict = "Bursa / Osmangazi",
            cleanliness = 0, sleepSchedule = 0, noiseTolerance = 0,
            guestPolicy = 0, smoking = 0, alcohol = 0, foodHabit = 0, personalCare = 0
        )
    )
}