package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegexTest {
    @Test fun sartlar_dogru_cikar() {
        fun s(k: String, vararg l: String?) = assertEquals(k, if (l[0] == null) null else l.toList(), Regex.sartlar(k))
        s("sinav kaygisi nasil gecer", "sinav kaygisi nasil gecer"); s("(?:benim )?oyun(?:a)? bagimli\\w*", " bagimli"); s("kedi|kopek", "kedi", "kopek")
        s("(?:kedi|kopek) (?:mama|su)si", "kopek".let { "kedi" }, "kopek"); s("abc?", "ab"); s("abc*d", "ab"); s("abc+d", "abc"); s("ab{2,3}cde", "cde")
        s("\\d+", null); s("kedi|\\d+", null); s("(?:kedi)?", null); s("(?:kedi|) x", " x"); s("(?i)kedi", null); s("(?!kedi)kopek", "kopek"); s("(?<=masa)\\s", null); s("[abc]def[^x]", "def"); s("[]x]kuzu", "kuzu")
        s("a|b", null); s("kedi\\.kopek", "kopek"); s("\\p{L}kedi", "kedi"); s(Regex.escape("a(b|c"), "a(b|c")
    }

    @Test fun kotlin_ile_ayni_sonucu_verir() {
        val kaliplar = listOf("kedi", "(?:bir )?kedi(?:ler)?", "ke+di", "k(e|a)di\\w*", "(\\d+) kedi", "kedi|kopek|\\d{3}", "(?!kedi)\\w+", "(?:kara|ak) (?:kedi|kopek)", "x?kedi$", "^kopek")
        val sozler = listOf("", "kedi", "bir kedi", "kadi", "kediler", "3 kedi", "kara kedi", "ak kopek", "kopek 123", "keeedi", "xkedi", "masa")
        for (k in kaliplar) for (x in sozler) {
            val a = Regex(k); val b = kotlin.text.Regex(k)
            assertEquals("$k $x", b.matches(x), a.matches(x)); assertEquals("$k $x", b.containsMatchIn(x), a.containsMatchIn(x)); assertEquals("$k $x", b.find(x)?.groupValues, a.find(x)?.groupValues)
            assertEquals("$k $x", b.matchEntire(x)?.groupValues, a.matchEntire(x)?.groupValues); assertEquals("$k $x", b.replace(x, "-"), x.replace(a, "-")); assertEquals("$k $x", b.split(x), x.split(a)); assertEquals("$k $x", b.findAll(x).map { it.value }.toList(), a.findAll(x).map { it.value }.toList())
        }
        assertTrue("KEDI" matches Regex("kedi", RegexOption.IGNORE_CASE)); assertFalse("KEDI" matches Regex("kedi"))
    }
}
