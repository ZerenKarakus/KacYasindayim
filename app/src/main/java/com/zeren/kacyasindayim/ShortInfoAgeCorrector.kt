package com.zeren.kacyasindayim

import kotlin.math.roundToInt

data class ShortInfoCorrectionResult(
    val rawAge: Float,
    val correction: Float,
    val correctedAge: Float,
    val roundedAge: Int
)

/**
 * Xception'in goruntuden urettigi ham yas tahminini, kullanicinin verdigi
 * kisa bilgilere gore sinirli ve kural tabanli olarak duzeltir.
 *
 * Katsayi duzeyleri:
 * - Guclu etki: 1.00
 * - Orta etki: 0.50
 * - Dusuk / deneysel etki: 0.25
 *
 * Olumsuz yasam tarzi etkenleri yuzun kronolojik yastan daha yasli
 * gorunmesine yol acabilecegi icin ham tahminden cikarilir. Koruyucu
 * etkenler ise ham tahmine eklenir.
 */
object ShortInfoAgeCorrector {

    private const val MIN_CORRECTION = -3.0f
    private const val MAX_CORRECTION = 2.0f
    private const val MIN_AGE = 1.0f
    private const val MAX_AGE = 100.0f

    fun correctAge(
        rawAge: Float,
        sleepHours: Float,
        smokingStatus: String,
        skinCareStatus: String,
        stressLevel: String
    ): ShortInfoCorrectionResult {
        require(rawAge.isFinite()) {
            "Ham yas tahmini gecerli bir sayi olmalidir."
        }

        val totalCorrection = (
                smokingCorrection(smokingStatus) +
                        sleepCorrection(rawAge, sleepHours) +
                        skinCareCorrection(skinCareStatus) +
                        stressCorrection(stressLevel)
                ).coerceIn(MIN_CORRECTION, MAX_CORRECTION)

        val correctedAge =
            (rawAge + totalCorrection).coerceIn(MIN_AGE, MAX_AGE)

        return ShortInfoCorrectionResult(
            rawAge = rawAge,
            correction = totalCorrection,
            correctedAge = correctedAge,
            roundedAge = correctedAge.roundToInt()
        )
    }

    private fun smokingCorrection(smokingStatus: String): Float =
        when (smokingStatus) {
            "Kullanıyorum" -> -1.00f
            "Kullanmıyorum" -> 0.25f
            else -> 0.00f
        }

    private fun skinCareCorrection(skinCareStatus: String): Float =
        when (skinCareStatus) {
            "Yapıyorum" -> 0.50f
            "Yapmıyorum" -> -0.50f
            else -> 0.00f
        }

    private fun stressCorrection(stressLevel: String): Float =
        when (stressLevel) {
            "Düşük" -> 0.25f
            "Orta" -> 0.00f
            "Yüksek" -> -0.25f
            else -> 0.00f
        }

    /**
     * Uyku araligi, Xception'in ham tahmininden belirlenen yas grubuna gore
     * degerlendirilir. Onerilen araligin hem altinda hem ustunde kalmak
     * negatif duzeltme uretir.
     */
    private fun sleepCorrection(
        rawAge: Float,
        sleepHours: Float
    ): Float {
        val recommendedRange = recommendedSleepRange(rawAge)

        if (sleepHours in recommendedRange) {
            return 0.50f
        }

        val distanceFromRange = when {
            sleepHours < recommendedRange.start ->
                recommendedRange.start - sleepHours

            else ->
                sleepHours - recommendedRange.endInclusive
        }

        return when {
            distanceFromRange <= 1.0f -> -0.25f
            distanceFromRange <= 2.0f -> -0.50f
            else -> -1.00f
        }
    }

    private fun recommendedSleepRange(
        rawAge: Float
    ): ClosedFloatingPointRange<Float> =
        when {
            rawAge < 6.0f -> 10.0f..14.0f
            rawAge < 13.0f -> 9.0f..12.0f
            rawAge < 18.0f -> 8.0f..10.0f
            rawAge < 65.0f -> 7.0f..9.0f
            else -> 7.0f..8.0f
        }
}