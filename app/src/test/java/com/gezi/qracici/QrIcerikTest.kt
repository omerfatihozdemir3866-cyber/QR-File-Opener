package com.gezi.qracici

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrIcerikTest {

    @Test
    fun baglantiyiTanir() {
        assertEquals(QrIcerik.Baglanti("https://example.com/a.pdf"), QrIcerik.coz(" https://example.com/a.pdf\n"))
        assertEquals(QrIcerik.Baglanti("HTTP://EXAMPLE.COM"), QrIcerik.coz("HTTP://EXAMPLE.COM"))
    }

    @Test
    fun dosyaAdiniTanir() {
        assertEquals(QrIcerik.DosyaAdi("Müze.pdf"), QrIcerik.coz("Müze.pdf"))
        assertEquals(QrIcerik.DosyaAdi("1. Durak"), QrIcerik.coz("1. Durak"))
        assertEquals(QrIcerik.DosyaAdi("Müze.pdf"), QrIcerik.coz("Gezi/Ankara/Müze.pdf"))
        assertEquals(QrIcerik.DosyaAdi("Müze.pdf"), QrIcerik.coz("Gezi\\Müze.pdf"))
    }

    @Test
    fun digerlerineMetinDer() {
        for (yazi in listOf("WIFI:T:WPA;S:Ev;P:gizli;;", "tel:112", "BEGIN:VCARD\nFN:Ali", "a\nb", "", "/", "x".repeat(300))) {
            assertEquals(QrIcerik.Metin(yazi), QrIcerik.coz(yazi))
        }
    }

    @Test
    fun adlariKarsilastirir() {
        assertTrue(ayniDosya("müze", "Müze.pdf"))
        assertTrue(ayniDosya("MÜZE.PDF", "Müze.pdf"))
        assertTrue(ayniDosya("IĞDIR", "Iğdır.pdf"))
        assertTrue(ayniDosya("İSTANBUL", "istanbul.pdf"))
        assertTrue(ayniDosya("Mu\u0308ze", "Müze.pdf"))
        assertFalse(ayniDosya("Müze", "Müze 2.pdf"))
        assertFalse(ayniDosya("Durak 1", "Durak 11.pdf"))
    }
}
