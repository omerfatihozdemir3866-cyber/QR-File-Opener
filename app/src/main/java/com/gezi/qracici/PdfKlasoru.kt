package com.gezi.qracici

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

data class PdfDosyasi(val ad: String, val uri: Uri)

/** Kullanıcının seçtiği klasör. Alt klasörlerde de arar. */
class PdfKlasoru(private val resolver: ContentResolver, private val agac: Uri) {

    /** Klasör okunamazsa istisna fırlatır. */
    fun bul(aranan: String): List<PdfDosyasi> {
        val bulunanlar = mutableListOf<PdfDosyasi>()
        val kok = DocumentsContract.getTreeDocumentId(agac)
        val gezilecek = ArrayDeque(listOf(kok))
        val gezilen = mutableSetOf(kok)

        while (gezilecek.isNotEmpty()) {
            val klasor = gezilecek.removeFirst()
            val icindekiler = DocumentsContract.buildChildDocumentsUriUsingTree(agac, klasor)
            val satirlar = resolver.query(icindekiler, SUTUNLAR, null, null, null)
                ?: error("Klasör okunamadı")
            satirlar.use {
                while (it.moveToNext()) {
                    val kimlik = it.getString(0)
                    val ad = it.getString(1) ?: continue
                    val tur = it.getString(2)
                    if (tur == Document.MIME_TYPE_DIR) {
                        if (gezilen.add(kimlik)) gezilecek.add(kimlik)
                    } else if (pdfMi(ad, tur) && ayniDosya(aranan, ad)) {
                        val uri = DocumentsContract.buildDocumentUriUsingTree(agac, kimlik)
                        bulunanlar.add(PdfDosyasi(ad, uri))
                    }
                }
            }
        }
        return bulunanlar
    }

    private fun pdfMi(ad: String, tur: String?) =
        tur == PDF_TURU || ad.endsWith(".pdf", ignoreCase = true)

    companion object {
        const val PDF_TURU = "application/pdf"
        private val SUTUNLAR = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE
        )
    }
}
