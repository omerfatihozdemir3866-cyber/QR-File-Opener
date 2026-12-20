package com.gezi.qracici

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var sonucYazisi: TextView
    private lateinit var klasorYazisi: TextView
    private lateinit var baglantiDugmesi: Button

    /** Klasör seçilince aranacak dosya. */
    private var bekleyenDosya: String? = null
    private var baglanti: String? = null

    private val arkaPlan = Executors.newSingleThreadExecutor()
    private val ayarlar by lazy { getSharedPreferences(AYARLAR, MODE_PRIVATE) }

    private val qrTarayici = registerForActivityResult(ScanContract()) { sonuc ->
        val icerik = sonuc.contents
        if (icerik == null) {
            sonucYazisi.setText(R.string.tarama_iptal)
        } else {
            qrOkundu(icerik)
        }
    }

    private val klasorSecici = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { agac ->
        if (agac != null) klasorSecildi(agac)
    }

    private val pdfSecici = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pdfAc(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sonucYazisi = findViewById(R.id.scanResultText)
        klasorYazisi = findViewById(R.id.folderText)
        baglantiDugmesi = findViewById(R.id.btnOpenLink)

        findViewById<Button>(R.id.btnScan).setOnClickListener { qrTara() }
        findViewById<Button>(R.id.btnPickFolder).setOnClickListener { klasorSec() }
        findViewById<Button>(R.id.btnPickPdf).setOnClickListener {
            ac { pdfSecici.launch(arrayOf(PdfKlasoru.PDF_TURU)) }
        }
        baglantiDugmesi.setOnClickListener {
            baglanti?.let { adres ->
                ac { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adres).normalizeScheme())) }
            }
        }

        bekleyenDosya = savedInstanceState?.getString(BEKLEYEN)
        baglantiyiAyarla(savedInstanceState?.getString(BAGLANTI))
        klasoruGoster()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(BEKLEYEN, bekleyenDosya)
        outState.putString(BAGLANTI, baglanti)
    }

    override fun onDestroy() {
        arkaPlan.shutdown()
        super.onDestroy()
    }

    private fun qrTara() {
        val secenekler = ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt(getString(R.string.tarama_istemi))
            .setBeepEnabled(true)
            .setOrientationLocked(false)
        qrTarayici.launch(secenekler)
    }

    private fun qrOkundu(yazi: String) {
        bekleyenDosya = null
        baglantiyiAyarla(null)
        when (val icerik = QrIcerik.coz(yazi)) {
            is QrIcerik.Baglanti -> {
                // Bağlantı kendiliğinden açılmaz, önce adres görünür.
                sonucYazisi.text = getString(R.string.baglanti_bulundu, icerik.adres)
                baglantiyiAyarla(icerik.adres)
            }
            is QrIcerik.DosyaAdi -> dosyayiAra(icerik.ad)
            is QrIcerik.Metin -> sonucYazisi.text = getString(R.string.duz_metin, icerik.yazi)
        }
    }

    private fun dosyayiAra(ad: String) {
        val agac = izinliKlasor()
        if (agac == null) {
            bekleyenDosya = ad
            sonucYazisi.text = getString(R.string.once_klasor, ad)
            klasorSec()
            return
        }

        sonucYazisi.text = getString(R.string.araniyor, ad)
        arkaPlan.execute {
            val sonuc = runCatching { PdfKlasoru(contentResolver, agac).bul(ad) }
            runOnUiThread {
                if (!isDestroyed) aramaBitti(ad, sonuc)
            }
        }
    }

    private fun aramaBitti(ad: String, sonuc: Result<List<PdfDosyasi>>) {
        val dosyalar = sonuc.getOrElse {
            sonucYazisi.setText(R.string.klasor_okunamadi)
            return
        }
        when (dosyalar.size) {
            0 -> sonucYazisi.text = getString(R.string.bulunamadi, ad)
            1 -> bulunaniAc(dosyalar.single())
            else -> {
                val yollar = dosyalar.map { klasorAdi(DocumentsContract.getDocumentId(it.uri)) }
                AlertDialog.Builder(this)
                    .setTitle(R.string.birden_fazla)
                    .setItems(yollar.toTypedArray()) { _, sira -> bulunaniAc(dosyalar[sira]) }
                    .show()
            }
        }
    }

    private fun bulunaniAc(dosya: PdfDosyasi) {
        sonucYazisi.text = getString(R.string.acildi, dosya.ad)
        pdfAc(dosya.uri)
    }

    private fun pdfAc(uri: Uri) {
        val goster = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, PdfKlasoru.PDF_TURU)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ac { startActivity(Intent.createChooser(goster, getString(R.string.pdf_uygulamasi))) }
    }

    private fun klasorSec() {
        // Seçim ekranı, varsa daha önce seçilen klasörden başlar.
        val baslangic = kayitliKlasor()?.let {
            DocumentsContract.buildDocumentUriUsingTree(it, DocumentsContract.getTreeDocumentId(it))
        }
        ac { klasorSecici.launch(baslangic) }
    }

    private fun klasorSecildi(agac: Uri) {
        val eski = kayitliKlasor()
        contentResolver.takePersistableUriPermission(agac, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (eski != null && eski != agac && izinVar(eski)) {
            contentResolver.releasePersistableUriPermission(eski, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ayarlar.edit().putString(KLASOR, agac.toString()).apply()
        klasoruGoster()

        bekleyenDosya?.let {
            bekleyenDosya = null
            dosyayiAra(it)
        }
    }

    private fun klasoruGoster() {
        val agac = izinliKlasor()
        klasorYazisi.text = if (agac == null) {
            getString(R.string.klasor_yok)
        } else {
            getString(R.string.klasor_secili, klasorAdi(DocumentsContract.getTreeDocumentId(agac)))
        }
    }

    private fun baglantiyiAyarla(adres: String?) {
        baglanti = adres
        baglantiDugmesi.visibility = if (adres == null) View.GONE else View.VISIBLE
    }

    private fun kayitliKlasor(): Uri? = ayarlar.getString(KLASOR, null)?.let(Uri::parse)

    private fun izinliKlasor(): Uri? = kayitliKlasor()?.takeIf(::izinVar)

    private fun izinVar(agac: Uri) =
        contentResolver.persistedUriPermissions.any { it.uri == agac && it.isReadPermission }

    /** "primary:Documents/Gezi" yerine "Documents/Gezi" gösterir. */
    private fun klasorAdi(kimlik: String) = kimlik.substringAfter(':').ifEmpty { kimlik }

    private fun ac(baslat: () -> Unit) {
        try {
            baslat()
        } catch (e: ActivityNotFoundException) {
            sonucYazisi.setText(R.string.uygulama_yok)
        }
    }

    companion object {
        const val AYARLAR = "ayarlar"
        const val KLASOR = "klasor"
        private const val BEKLEYEN = "bekleyenDosya"
        private const val BAGLANTI = "baglanti"
    }
}
