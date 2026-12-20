package com.gezi.qracici

import java.text.Normalizer
import java.util.Locale

/** QR kodunun içinde ne olduğu. */
sealed class QrIcerik {
    data class Baglanti(val adres: String) : QrIcerik()
    data class DosyaAdi(val ad: String) : QrIcerik()
    data class Metin(val yazi: String) : QrIcerik()

    companion object {
        private val BAGLANTI = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
        private val BASKA_TUR = Regex("[a-z][a-z0-9+.-]*:.*", RegexOption.IGNORE_CASE)
        private const val EN_UZUN_AD = 255

        fun coz(icerik: String): QrIcerik {
            val yazi = icerik.trim()
            if (BAGLANTI.matches(yazi)) return Baglanti(yazi)

            // "Gezi/Müze.pdf" gibi bir yol yazılmışsa son parçası dosya adıdır.
            val ad = yazi.substringAfterLast('/').substringAfterLast('\\').trim()
            val dosyaAdiOlabilir = ad.isNotEmpty() &&
                ad.length <= EN_UZUN_AD &&
                yazi.none { it.isISOControl() } &&
                !BASKA_TUR.matches(yazi) // WIFI:, tel:, mailto: gibi
            return if (dosyaAdiOlabilir) DosyaAdi(ad) else Metin(yazi)
        }
    }
}

/**
 * QR kodundaki ad ile klasördeki dosyanın adını karşılaştırır.
 * Büyük/küçük harf ve sondaki ".pdf" önemli değildir.
 */
fun ayniDosya(aranan: String, dosyaAdi: String): Boolean = sadelestir(aranan) == sadelestir(dosyaAdi)

private fun sadelestir(ad: String): String =
    Normalizer.normalize(ad.trim(), Normalizer.Form.NFC)
        // I/ı ve İ/i çiftleri telefonun diline göre farklı küçültülür, o yüzden hepsi i sayılır.
        .replace('İ', 'i')
        .replace('I', 'i')
        .replace('ı', 'i')
        .lowercase(Locale.ROOT)
        .removeSuffix(".pdf")
        .trim()
