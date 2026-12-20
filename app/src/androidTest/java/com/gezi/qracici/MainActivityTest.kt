package com.gezi.qracici

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.journeyapps.barcodescanner.CaptureActivity
import java.util.regex.Pattern
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.endsWith
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    private val arac = InstrumentationRegistry.getInstrumentation()
    private val uygulama = arac.targetContext
    private val telefon = UiDevice.getInstance(arac)
    private lateinit var ekran: ActivityScenario<MainActivity>

    @Before
    fun hazirla() {
        telefon.executeShellCommand("rm -rf /sdcard/Documents/Gezi")
        telefon.executeShellCommand("mkdir -p /sdcard/Documents/Gezi/Ankara")
        telefon.executeShellCommand("cp /system/etc/hosts /sdcard/Documents/Gezi/Ankara/Muze.pdf")
        telefon.executeShellCommand("cp /system/etc/hosts /sdcard/Documents/Gezi/Muze.txt")
        val dosyalar = telefon.executeShellCommand("ls -R /sdcard/Documents/Gezi")
        assertTrue("Deneme dosyaları oluşmadı: $dosyalar", "Muze.pdf" in dosyalar && "Muze.txt" in dosyalar)

        uygulama.contentResolver.persistedUriPermissions.forEach {
            uygulama.contentResolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // İzni olmayan eski kayıt: seçim ekranı bu klasörden açılır.
        uygulama.getSharedPreferences(MainActivity.AYARLAR, Context.MODE_PRIVATE).edit()
            .putString(MainActivity.KLASOR, GEZI).commit()

        Intents.init()
        ekran = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun bitir() {
        ekran.close()
        Intents.release()
    }

    private fun qrOkut(icerik: String?) {
        val sonuc = if (icerik == null) {
            ActivityResult(Activity.RESULT_CANCELED, Intent())
        } else {
            ActivityResult(Activity.RESULT_OK, Intent().putExtra("SCAN_RESULT", icerik))
        }
        intending(hasComponent(CaptureActivity::class.java.name)).respondWith(sonuc)
        onView(withId(R.id.btnScan)).perform(scrollTo(), click())
    }

    private fun sonuc(yazi: Int, vararg parca: Any) {
        onView(withId(R.id.scanResultText)).check(matches(withText(uygulama.getString(yazi, *parca))))
    }

    private fun klasorIzniVer() {
        val kullan = telefon.wait(
            Until.findObject(By.clickable(true).text(Pattern.compile("(use this folder|allow access to.*)", Pattern.CASE_INSENSITIVE))),
            20_000
        )
        assertNotNull("Klasör seçme ekranı açılmadı", kullan)
        kullan.click()
        val izin = telefon.wait(
            Until.findObject(By.clickable(true).text(Pattern.compile("allow", Pattern.CASE_INSENSITIVE))),
            20_000
        )
        assertNotNull("İzin sorusu çıkmadı", izin)
        izin.click()
        assertTrue(telefon.wait(Until.hasObject(By.res(uygulama.packageName, "folderText")), 20_000))
    }

    private fun sonucuBekle(yazi: Int, vararg parca: Any) {
        val beklenen = uygulama.getString(yazi, *parca)
        val geldi = telefon.wait(Until.hasObject(By.text(beklenen)), 20_000)
        val ekrandaki = telefon.findObjects(By.text(Pattern.compile(".+", Pattern.DOTALL))).map { it.text }
        assertTrue("Beklenen: $beklenen, ekrandaki: $ekrandaki", geldi)
    }

    @Test
    fun iptalEdilenTarama() {
        qrOkut(null)
        sonuc(R.string.tarama_iptal)
    }

    @Test
    fun baglantiSoruluncaAcilir() {
        val adres = "https://example.com/gezi"
        intending(hasAction(Intent.ACTION_VIEW)).respondWith(ActivityResult(Activity.RESULT_OK, null))
        qrOkut(adres)
        sonuc(R.string.baglanti_bulundu, adres)

        ekran.recreate()
        sonuc(R.string.baglanti_bulundu, adres)
        onView(withId(R.id.btnOpenLink)).perform(scrollTo(), click())
        intended(allOf(hasAction(Intent.ACTION_VIEW), hasData(Uri.parse(adres))))
    }

    @Test
    fun duzMetin() {
        qrOkut("tel:112")
        sonuc(R.string.duz_metin, "tel:112")
        onView(withId(R.id.btnOpenLink)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun qrdakiDosyaKlasordeBulunupAcilir() {
        intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(ActivityResult(Activity.RESULT_OK, null))

        // Klasör izni yok: uygulama klasörü sorar, sonra dosyayı kendisi bulur.
        qrOkut("muze")
        klasorIzniVer()
        sonucuBekle(R.string.acildi, "Muze.pdf")

        val secici = Intents.getIntents().last { it.action == Intent.ACTION_CHOOSER }
        @Suppress("DEPRECATION")
        val goster = secici.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_VIEW, goster.action)
        assertEquals("application/pdf", goster.type)
        assertTrue(goster.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        uygulama.contentResolver.openInputStream(goster.data!!)!!.use { assertTrue(it.read() >= 0) }

        // Uygulama kapanıp açılınca klasör hatırlanır, yeniden sorulmaz.
        ekran.close()
        ekran = ActivityScenario.launch(MainActivity::class.java)
        // Android 10 aynı klasöre "Gezi", yenileri "Documents/Gezi" der.
        onView(withId(R.id.folderText)).check(matches(withText(endsWith("Gezi"))))
        qrOkut("olmayan.pdf")
        sonucuBekle(R.string.bulunamadi, "olmayan.pdf")
    }

    private companion object {
        const val GEZI = "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FGezi"
    }
}
