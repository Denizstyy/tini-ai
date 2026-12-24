package com.tini.ai

import java.io.IOException
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class Uygulama(val no: String, val ad: String)
data class Kisi(val ad: String, val numara: String)
enum class Tus { OYNAT, DURAKLAT, SONRAKI, ONCEKI }

/** Tini'nin telefonda dokunabildiği şeyler; denemelerde sahtesi kullanılır. */
interface Telefon {
    fun uygulamalar(): List<Uygulama>
    fun ac(uygulama: Uygulama): Boolean
    /** Bir adresi (site, harita, YouTube araması) uygun uygulamada açar. */
    fun adresAc(adres: String): Boolean
    fun alarmKur(saat: Int, dakika: Int): Boolean
    fun sayacKur(saniye: Int, not: String): Boolean
    fun fener(acik: Boolean): Boolean
    /** Medya sesi, yüzde. */
    var ses: Int
    fun medya(tus: Tus)
    fun durum(): String
    /** Rehberde arar; izin yoksa null. */
    fun rehber(ad: String): List<Kisi>?
    fun numaraCevir(numara: String): Boolean
}

/** Notların durduğu yer. */
interface Notlar {
    fun oku(): List<String>
    fun yaz(notlar: List<String>)
}

sealed interface ElSonucu {
    /** İş yapıldı ya da cevap belli; modele sorulmaz. */
    data class Cevap(
        val metin: String,
        /** Başka uygulama ya da müzik açıldı: sesli sohbet burada biter ki mikrofon onu dinlemesin. */
        val bitir: Boolean = false,
    ) : ElSonucu
    /** Model cevaplasın; [bilgi] internetten bulunanlar. */
    data class Bilgi(val bilgi: String) : ElSonucu
}

/**
 * Tini'nin elleri. Söylenen sözde bir iş varsa onu burada, modele sormadan yapar: telefondaki küçük
 * model araçları güvenilir kullanamıyor, yapmadığı işi yaptım diyebiliyor. İş yoksa null döner ve
 * sözü model cevaplar.
 */
class Eller(
    private val telefon: Telefon,
    private val internet: Internet,
    private val notlar: Notlar,
    private val ayar: () -> Ayar,
    private val sehirYaz: (String) -> Unit,
    private val simdi: () -> LocalDateTime = LocalDateTime::now,
) {
    /** "Hangi şehir?" diye sordu; sıradaki söz şehir adı olabilir. true: yarın soruldu. */
    private var sehirBekliyor: Boolean? = null

    fun yap(soz: String, anlat: (String) -> Unit = {}): ElSonucu? {
        val t = Sayilar.rakamla(sade(soz)).replace(Regex("^(?:(?:hey|tini|lutfen|hadi|acaba|simdi|bana|bi) )+(?=\\S)"), "")
            .replace(Regex(" (?:lutfen|tini|hadi)$"), "")
        if (t.isEmpty()) return null
        if (ACIL.containsMatchIn(t)) return ElSonucu.Cevap(ACIL_CEVAP)
        val yarin = sehirBekliyor
        sehirBekliyor = null
        if (yarin != null && t.split(' ').size <= 3 && !t.contains(Regex("\\b(bosver|vazgec|hayir|neyse|ac|kapat)\\b"))) return hava(soz, yarin, anlat)
        return saatTarih(t) ?: alarm(t) ?: sayac(t) ?: fener(t) ?: not(soz, t) ?: muzik(t) ?: ses(t) ?: durum(t)
            ?: havaSor(soz, t, anlat) ?: hesap(t) ?: harita(soz, t) ?: youtube(soz, t) ?: arama(soz, t, anlat)
            ?: numara(t) ?: kisiAra(soz, t) ?: yapamam(t) ?: ac(soz, t) ?: guncel(soz, t, anlat)
    }

    private fun cevap(metin: String) = ElSonucu.Cevap(metin)
    private fun yapildi(oldu: Boolean, metin: String, olmadi: String) = cevap(if (oldu) metin else olmadi)
    private fun acildi(oldu: Boolean, metin: String, olmadi: String = ACILMADI) = ElSonucu.Cevap(if (oldu) metin else olmadi, bitir = oldu)

    // --- saat, tarih, hesap ---
    private fun saatTarih(t: String): ElSonucu? {
        val z = simdi()
        if (Regex("(simdi |su an )?saat kac( oldu)?( acaba)?|saati? soyle.*").matches(t)) return cevap("Saat ${z.format(DateTimeFormatter.ofPattern("H.mm"))}.")
        if (Regex("(bugun )?(gunlerden ne|ayin kaci|hangi gun(deyiz)?|tarih ne|ne gunu)|(bugunun )?tarihi? (ne|kac)").matches(t)) {
            return cevap("Bugün ${gunYaz(z.toLocalDate())}.")
        }
        Regex("(\\d{1,4}) gun (sonra|once)(?:si|sinin)? (?:gunlerden ne|ayin kaci|hangi gun|tarih ne|ne gun).*").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toLong().let { if (m.groupValues[2] == "once") -it else it }
            return cevap("${m.groupValues[1]} gün ${if (n < 0) "önce" else "sonra"}: ${gunYaz(z.toLocalDate().plusDays(n))}.")
        }
        Regex("yarin (gunlerden ne|ayin kaci|hangi gun|ne gunu).*").matchEntire(t)?.let { return cevap("Yarın ${gunYaz(z.toLocalDate().plusDays(1))}.") }
        return null
    }

    private fun gunYaz(g: LocalDate) = g.format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TR))

    private fun hesap(t: String): ElSonucu? {
        var s = t.replace(Regex("\\b(kac eder|kac yapar|kac|eder|ne eder|esittir|hesapla|nedir|sonucu|ne)\\b"), " ")
        s = s.replace(Regex("(\\d) (?:in|un|nin|nun) yuzde (?:si |i |u )?(\\d+)(?: ?(?:si|i|u|sini|ini))?(?= |$)"), "$1 * $2 / 100")
            .replace(Regex("(\\d) in yuzde"), "$1 yuzde")
            .replace(Regex("\\b(?:arti|toplam)\\b"), "+").replace(Regex("\\b(?:eksi|cikar)\\b"), "-")
            .replace(Regex("\\b(?:carpi|kere|x)\\b"), "*").replace(Regex("\\b(?:bolu)\\b"), "/")
            .replace(Regex("(?<=\\d) ?x ?(?=\\d)"), "*").replace(",", ".").trim()
        if (!Regex("[-\\d. +*/()]+").matches(s) || !Regex("\\d[ )]*[-+*/][ (]*[-\\d]").containsMatchIn(s)) return null
        val sonuc = try { Hesap(s).coz() } catch (e: IllegalArgumentException) { return null }
        if (!sonuc.isFinite()) return cevap("Sıfıra bölünmez ki.")
        val yazi = java.math.BigDecimal(sonuc).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
        return cevap("Sonuç $yazi.")
    }

    // --- alarm ve sayaç ---
    private fun alarm(t: String): ElSonucu? {
        val acik = Regex("\\b(alarm\\w*|uyandir\\w*)\\b").containsMatchIn(t) && Regex("\\b(kur\\w*|ayarla\\w*|uyandir\\w*|koy|ekle)\\b").containsMatchIn(t)
        // Kulak "alarm" sözünü bazen "alan", "ağlarım" duyuyor; saat söylenip "kur" denmişse yine alarmdır.
        val yanlisDuyulan = Regex("\\bkur(ar ?misin|sana|un)?$").containsMatchIn(t) && !Regex("\\b(zamanlayici|sayac|kronometre)").containsMatchIn(t) &&
            Regex("\\b(sabah\\w*|aksam\\w*|yarin|saat|gece|\\d{1,2}[.:]\\d{2}|\\d{1,2} bucu\\w*)\\b").containsMatchIn(t) && saatBul(t) != null
        if (!acik && !yanlisDuyulan) return null
        val z = simdi()
        sureBul(t)?.let { sn ->
            val s = z.plusSeconds(sn.toLong())
            return yapildi(telefon.alarmKur(s.hour, s.minute), "Alarmı ${saatYaz(s.hour, s.minute)} için kurdum.", ALARM_YOK)
        }
        val (saat, dakika) = saatBul(t) ?: return cevap("Saat kaça kurayım? \"Yedi buçuğa alarm kur\" gibi söyle.")
        return yapildi(telefon.alarmKur(saat, dakika), "Alarmı ${saatYaz(saat, dakika)} için kurdum.", ALARM_YOK)
    }

    private fun sayac(t: String): ElSonucu? {
        val sn = sureBul(t) ?: return if (Regex("\\b(zamanlayici|sayac|kronometre)\\w* (kur|baslat|ac)\\w*").containsMatchIn(t)) cevap("Kaç dakika sayayım?") else null
        if (!Regex("\\b(hatirlat\\w*|zamanlayici\\w*|sayac\\w*|haber ver|say|sure tut)\\b").containsMatchIn(t)) return null
        val not = if ("hatirlat" in t) t.substringAfter("sonra", "").replace(Regex("\\b(bana|beni|hatirlat\\w*)\\b"), "").trim() else ""
        val yazi = sureYaz(sn)
        return yapildi(telefon.sayacKur(sn, not.ifEmpty { "Tini" }), if ("hatirlat" in t) "Tamam, $yazi sonra haber veririm." else "$yazi için sayacı başlattım.", ALARM_YOK)
    }

    private fun saatYaz(s: Int, d: Int) = "%d.%02d".format(s, d)

    // --- telefon ---
    private fun fener(t: String): ElSonucu? {
        if (!Regex("\\b(fener\\w*|el feneri\\w*|flas\\w*)\\b").containsMatchIn(t)) return null
        val kapat = Regex("\\b(kapat\\w*|sondur\\w*)\\b").containsMatchIn(t)
        if (!kapat && !Regex("\\b(ac\\w*|yak\\w*)\\b").containsMatchIn(t)) return null
        return yapildi(telefon.fener(!kapat), if (kapat) "Feneri kapattım." else "Feneri açtım.", "Fenere ulaşamadım. Kamera açıksa önce onu kapat.")
    }

    private fun not(soz: String, t: String): ElSonucu? {
        if (Regex("notlar(im|imi)?( neler| ne)?( oku\\w*| goster\\w*| soyle\\w*)?|ne not aldi\\w*").matches(t)) {
            val n = notlar.oku()
            return cevap(if (n.isEmpty()) "Hiç notun yok." else "Notların: " + n.joinToString("; ") + ".")
        }
        if (Regex("(butun |tum )?notlar(im|imi) (sil|temizle)\\w*").matches(t)) {
            notlar.yaz(emptyList())
            return cevap("Notlarını sildim.")
        }
        val m = Regex("^.*?\\b(?:not al|not et|bunu yaz|şunu yaz|sunu yaz)\\w*\\b[\\s:,.]*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(soz.trim())
        if (m != null) {
            notlar.yaz(notlar.oku() + m.groupValues[1].trim().trimEnd('.'))
            return cevap("Not aldım: ${m.groupValues[1].trim().trimEnd('.')}.")
        }
        return if (Regex("(bana )?not (al|et)\\w*").matches(t)) cevap("Ne yazayım? \"Not al: süt alınacak\" gibi söyle.") else null
    }

    private fun muzik(t: String): ElSonucu? {
        val m = "\\b(muzi[kg]\\w*|sarki\\w*|video\\w*|parca\\w*)"
        val tus = when {
            Regex("$m.*\\b(durdur\\w*|duraklat\\w*|kapat\\w*|sustur\\w*|kes)\\b").containsMatchIn(t) || t in setOf("durdur", "duraklat") -> Tus.DURAKLAT
            Regex("\\b(sonraki|siradaki|diger|baska) (sarki|parca|muzik|video)\\w*|\\b(sarki|parca)\\w* (gec|atla|degistir)\\w*").containsMatchIn(t) -> Tus.SONRAKI
            Regex("\\bonceki (sarki|parca|muzik|video)\\w*").containsMatchIn(t) -> Tus.ONCEKI
            Regex("(muzi[kg]\\w*|sarki\\w*|video\\w*)( devam)? (oynat|cal|baslat|devam et|devam ettir|surdur|et)\\w*|devam et(tir)?").matches(t) -> Tus.OYNAT
            else -> return null
        }
        telefon.medya(tus)
        return ElSonucu.Cevap(
            when (tus) {
                Tus.DURAKLAT -> "Durdurdum."
                Tus.OYNAT -> "Oynatıyorum. Ses gelmezse önce bir müzik uygulaması aç."
                Tus.SONRAKI -> "Sonrakine geçtim."
                Tus.ONCEKI -> "Öncekine döndüm."
            },
            bitir = tus != Tus.DURAKLAT,
        )
    }

    private fun ses(t: String): ElSonucu? {
        if (!Regex("^(telefonun |medya |muzigin )?ses(i|in|ini)?\\b|\\bsesi\\b").containsMatchIn(t) || Regex("\\b(kayit|kayd\\w*|mesaj\\w*)\\b").containsMatchIn(t)) return null
        val yuzde = Regex("(?:yuzde|%) ?(\\d{1,3})|(\\d{1,3}) ?%").find(t)?.let { m -> m.groupValues.drop(1).first { it.isNotEmpty() }.toInt() }
        val yeni = when {
            yuzde != null && Regex("\\b(yap|ayarla|getir|olsun|cikar|indir|ac|kis|al)\\w*\\b").containsMatchIn(t) -> yuzde
            Regex("\\b(sonuna kadar|en yuksek|full|ful)\\b").containsMatchIn(t) -> 100
            Regex("\\b(kis|azalt|dusur|alcalt|indir)\\w*\\b").containsMatchIn(t) -> telefon.ses - 20
            Regex("\\b(ac|artir|yukselt|cikar)\\w*\\b").containsMatchIn(t) -> telefon.ses + 20
            Regex("\\b(kapat|sustur)\\w*\\b").containsMatchIn(t) -> 0
            else -> return null
        }.coerceIn(0, 100)
        telefon.ses = yeni
        return cevap(if (yeni == 0) "Medya sesini kapattım." else "Medya sesi yüzde $yeni oldu.")
    }

    private fun durum(t: String): ElSonucu? =
        if (Regex("\\b(pil\\w*|sarj\\w*|batarya\\w*) (yuzde )?(kac|ne kadar|ne durumda|durumu|kaldi)\\b.*|\\b(telefonun|cihazin) durumu.*|(bos yer\\w*|depolama\\w*|hafiza\\w*|ram\\w*) (ne kadar|kac|durumu|kaldi|var)\\b.*|ne kadar (sarj|pil|yer)\\w*.*").containsMatchIn(t)) cevap(telefon.durum()) else null

    // --- internet ---
    private fun havaSor(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        if (!Regex("\\bhava(lar)? (durumu\\w*|nasil|kac derece|soguk mu|sicak mi)|\\b(durumu|kac derece)$|\\b(yagmur|kar) (yag\\w*|var mi)").containsMatchIn(t) || !Regex("\\b(hava\\w*|derece|yagmur|kar)\\b").containsMatchIn(t)) return null
        val yarin = Regex("\\byarin\\w*\\b").containsMatchIn(t)
        val sozler = soz.replace(Regex("['’]\\p{L}+"), "|").replace(Regex("[^\\p{L}| -]"), " ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        val yer = sozler.filter { sade(it) !in HAVA_SOZU && !sade(it).startsWith("yag") }.joinToString(" ").replace("|", "'")
        if (yer.isBlank()) {
            val s = ayar().sehir
            if (s.isEmpty()) {
                sehirBekliyor = yarin
                return cevap("Hangi şehirdesin? Bir kere söyle, sonra hatırlarım.")
            }
            return havaGetir(listOf(s), yarin, anlat)
        }
        return hava(yer, yarin, anlat)
    }

    private fun hava(yer: String, yarin: Boolean, anlat: (String) -> Unit): ElSonucu {
        val ad = yer.trim().trimEnd('.', '!', '?')
        val sade = if (ad.contains(Regex("['’]"))) ad.substringBefore('\'').substringBefore('’') else ad
        val eksiz = sade.replace(Regex("(?<=\\p{L}{3})(da|de|ta|te|dayım|deyim|tayım|teyim|dayiz|deyiz)$", RegexOption.IGNORE_CASE), "")
        // "İstanbulda" için önce "İstanbul"; "Niğde" gibi adlar için sonra olduğu gibi.
        return havaGetir(listOf(sade, eksiz).distinct().let { if (sade in SEHIR_DE) it else it.reversed() }, yarin, anlat)
    }

    private fun havaGetir(adlar: List<String>, yarin: Boolean, anlat: (String) -> Unit): ElSonucu {
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        anlat("Havaya bakıyorum")
        return try {
            for (ad in adlar) internet.hava(ad, yarin)?.let { (yer, metin) ->
                if (ayar().sehir.isEmpty()) sehirYaz(yer)
                return cevap(metin)
            }
            cevap("${adlar.last()} diye bir yer bulamadım.")
        } catch (e: IOException) {
            cevap(BAGLANTI_YOK)
        } catch (e: RuntimeException) {
            cevap("Hava durumunu okuyamadım, biraz sonra yine sor.")
        }
    }

    private fun arama(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        if (!Regex("\\b(internet\\w*|google\\w*|web\\w*)\\b.*\\b(ara|arar|arat|bak|arastir|bul)\\w*\\b|\\barastir\\w*$").containsMatchIn(t)) return null
        val sorgu = soz.replace(Regex("(?i)\\b(internette|internetten|internete|google'?da|google’da|google'?dan|webde|bana|benim için|lütfen|tini)\\b"), " ")
            .replace(Regex("(?i)\\s+(ara(sana|r mısın)?|arat|bak(sana|ar mısın)?|araştır(ır mısın|sana)?|bul(ur musun|sana)?)\\s*[.!?]*\\s*$"), "").replace(Regex("\\s+"), " ").trim()
        if (sorgu.isEmpty()) return cevap("Neyi arayayım?")
        return bul(sorgu, anlat)
    }

    private fun guncel(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        if (!GUNCEL.containsMatchIn("$t ")) return null
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        return bul(soz.trim(), anlat)
    }

    private fun bul(sorgu: String, anlat: (String) -> Unit): ElSonucu {
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        anlat("İnternette arıyorum")
        val s = try { internet.ara(sorgu) } catch (e: IOException) { return cevap(BAGLANTI_YOK) }
        if (s.isEmpty()) return cevap("Bununla ilgili bir şey bulamadım. \"Google'da ${sorgu.take(40)} aç\" dersen tarayıcıda açarım.")
        return ElSonucu.Bilgi(s.take(4).joinToString("\n") { "- ${it.baslik.take(100)}: ${it.ozet.take(260)}" })
    }

    // --- açma ---
    private fun harita(soz: String, t: String): ElSonucu? {
        val m = Regex("(?i)^(.*?)(?:['’]?\\s?(?:[yn]?[ea]))?\\s+(?:yol tarifi|nasıl gid\\w*|nasil gid\\w*)").find(soz.trim())
        val yer = m?.groupValues?.get(1)?.trim()
            ?: Regex("(?i)haritada\\s+(.+?)(?:['’]?[yn]?[ıiuü])?\\s+(?:göster|aç|bul)\\w*").find(soz)?.groupValues?.get(1)
            ?: return null
        if (yer.isEmpty()) return null
        val a = if ("tarif" in t || "gid" in t) "https://www.google.com/maps/dir/?api=1&destination=${kod(yer)}" else "https://www.google.com/maps/search/?api=1&query=${kod(yer)}"
        return acildi(telefon.adresAc(a), "$yer için haritayı açtım.")
    }

    private fun youtube(soz: String, t: String): ElSonucu? {
        val yt = Regex("(?i)youtube(?:['’]?(?:da|de|dan|den))\\s+(.+?)\\s+(?:aç|ac|ara|oynat|çal|cal|bul|izle)\\p{L}*(?:\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$").find(soz.trim())
        val sarki = Regex("(?i)^(?:bana\\s+)?(.+?)\\s+(?:(?:şarkısını|sarkisini|şarkıları|şarkılarını|sarkilarini|şarkısı|klibini|türküsünü|parçasını)\\s+(?:aç|ac|çal|cal|oynat)|çal|dinlet)\\p{L}*(?:\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$").find(soz.trim())
        val ne = yt?.groupValues?.get(1) ?: sarki?.takeIf { sade(it.groupValues[1]).split(' ').none { s -> s in setOf("alarm", "zil", "bir", "su", "bu") } || "sarki" in t }?.let { s ->
            s.groupValues[1] + if (Regex("sarki|klib|turku").containsMatchIn(t)) " şarkıları" else ""
        } ?: return null
        return acildi(telefon.adresAc("https://www.youtube.com/results?search_query=${kod(ne)}"), "YouTube'da \"$ne\" aramasını açtım.")
    }

    private fun numara(t: String): ElSonucu? {
        val n = Regex("((?:\\+?\\d[ ]?){3,14})(?:yi|i|u|e|ye|numarayi|numarasini)? ?ara\\w*( misin)?").matchEntire(t)?.groupValues?.get(1)?.replace(" ", "") ?: return null
        return acildi(telefon.numaraCevir(n), "$n numarasını yazdım, aramak için yeşil tuşa bas.")
    }

    private fun kisiAra(soz: String, t: String): ElSonucu? {
        val m = Regex("(.+?) ara(r misin|sana|yalim|yabilir misin)?").matchEntire(t) ?: return null
        if (m.groupValues[1].split(' ').size > 3 || m.groupValues[1] in setOf("bir", "su", "bu")) return null
        val ham = soz.trim().replace(Regex("(?i)\\s+ara\\p{L}*(\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$"), "").replace(Regex("(?i)^(tini|lütfen|hadi|bana)[, ]+"), "")
        val kok = ham.substringBefore('\'').substringBefore('’').trim()
        val adaylar = (listOf(kok) + if (kok == ham) hallerden(kok) else emptyList()).distinct()
        for (a in adaylar) {
            val k = telefon.rehber(a) ?: return cevap("Birini aramak için rehber iznine ihtiyacım var. Ayarlar'da Rehber'e izin ver.")
            if (k.isEmpty()) continue
            val tam = k.filter { sade(it.ad) == sade(a) }.ifEmpty { k }
            val kisi = tam.first()
            if (tam.map { it.ad }.distinct().size > 1) return cevap("Birkaç kişi buldum: ${tam.map { it.ad }.distinct().take(4).joinToString()}. Hangisi?")
            return acildi(telefon.numaraCevir(kisi.numara), "${kisi.ad} için numarayı açtım, aramak için yeşil tuşa bas.")
        }
        return cevap("Rehberinde \"$kok\" bulamadım. İnternette aramamı istersen \"internette $kok ara\" de.")
    }

    private fun yapamam(t: String): ElSonucu? = when {
        Regex("\\b(mesaj|sms|whatsapp mesaji|mail|e posta) (at|gonder|yaz|yolla)\\w*").containsMatchIn(t) ->
            cevap("Mesaj gönderemiyorum, senin adına yazmam da doğru olmaz. İstersen \"WhatsApp'ı aç\" de, açayım.")
        Regex("\\b(wifi|wi fi|bluetooth|mobil veri|ucak modu|konum|parlaklig?)\\w*( i| yi| u| nu)? (ac|kapat|kis|artir|azalt)\\w*").containsMatchIn(t) ->
            cevap("Android bunu uygulamalara yaptırmıyor. \"Ayarlar'ı aç\" dersen ayarları açarım.")
        else -> null
    }

    private fun ac(soz: String, t: String): ElSonucu? {
        val m = Regex("(.+?) (ac|acar misin|acsana|acin|acabilir misin|acalim|baslat|baslatir misin|calistir|e gir|ye gir|gir)( bakalim| da| artik| hemen)?").matchEntire(t) ?: return null
        val istenen = m.groupValues[1].replace(Regex(" uygulama\\w*$"), "").replace(Regex("^(bir|su|bu) "), "")
        Regex("([a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.(?:com|net|org|tr|io|dev|app|gov|edu|tv|me|co)(?:/\\S*)?)( ?[a-z]{1,3})?").matchEntire(istenen.replace(" nokta ", "."))?.let {
            return acildi(telefon.adresAc("https://${it.groupValues[1]}"), "${it.groupValues[1]} açıldı.")
        }
        Regex("(?:google|internet|tarayici)\\w*(?: (?:da|de|ta|te))? (.+)").matchEntire(istenen)?.let {
            return acildi(telefon.adresAc("https://www.google.com/search?q=${kod(it.groupValues[1])}"), "Tarayıcıda \"${it.groupValues[1]}\" aramasını açtım.")
        }
        if (istenen.split(' ').size > 4) return null
        val hepsi = telefon.uygulamalar()
        val kok = soz.replace(Regex("['’]\\p{L}+"), "").let { Sayilar.rakamla(sade(it)) }.replace(Regex("^(?:(?:hey|tini|lutfen|hadi|bana|simdi) )+"), "")
            .replace(Regex(" (ac|acar|acsana|acin|acabilir|acalim|baslat|baslatir|calistir|gir).*$"), "").replace(Regex(" uygulama\\w*$"), "")
        val adaylar = (listOf(kok, istenen) + hallerden(kok)).distinct()
        val bulunan = adaylar.firstNotNullOfOrNull { uygulamaBul(it, hepsi) }
        if (bulunan != null) return acildi(telefon.ac(bulunan), "${bulunan.ad} açıldı.", "${bulunan.ad} açılamadı.")
        val ozelAd = Regex("['’]\\p{L}").containsMatchIn(soz) || kok.split(' ').size == 1
        if (!ozelAd || kok in ACILMAZ) return null
        val yakin = hepsi.map { it.ad to uzaklik(sade(it.ad), kok) }.filter { it.second <= if (kok.length <= 4) 1 else 2 }.sortedBy { it.second }.take(2).map { it.first }
        return cevap("Telefonunda \"$kok\" adında bir uygulama yok." + if (yakin.isEmpty()) "" else " Şunu mu demek istedin: ${yakin.joinToString()}?")
    }

    companion object {
        private const val ACILMADI = "Bunu açacak bir uygulama bulamadım."
        private const val ALARM_YOK = "Telefonunun saat uygulaması bunu benden kabul etmedi."
        internal const val INTERNET_KAPALI = "İnterneti Ayarlar'dan kapatmışsın, bu yüzden bakamıyorum."
        internal const val BAGLANTI_YOK = "İnternete ulaşamadım. Bağlantını kontrol edip yine sor."
        private val ACIL = Regex("\\b(intihar|kendimi oldur|olmek istiyorum|yasamak istemiyorum|canima kiy|kendime zarar)")
        internal const val ACIL_CEVAP = "Bunu söylediğin için teşekkür ederim, çok zor bir an yaşıyor olabilirsin. Ben küçük bir uygulamayım; " +
            "şu an gerçek bir insana ihtiyacın var. Lütfen hemen 112'yi ara ya da güvendiğin birine haber ver ve yalnız kalma."
        private val GUNCEL = Regex(
            "\\b(dolar|euro|avro|sterlin|altin|gram altin|ceyrek altin|bitcoin|borsa|benzin|mazot)\\w* (ne kadar|kac|kuru|fiyat|ne oldu)|\\bdoviz|" +
                "\\b(son dakika|haberler\\w*( ne|de ne)?|gundem\\w*) |\\bmac\\w* (kac kac|sonucu|ne zaman|skoru|kim kazandi)|\\bkim kazandi|\\bpuan durumu|" +
                "\\b(vizyonda|deprem (oldu|mu oldu)|fiyati ne|fiyati kac|kac lira) ",
        )
        private val HAVA_SOZU = setOf(
            "hava", "havalar", "havasi", "havalari", "durumu", "durumunu", "nasil", "nasilmis", "kac", "derece", "bugun", "yarin", "yarinki", "bugunku", "simdi", "su", "an", "olacak", "mi",
            "var", "yagmur", "kar", "soguk", "sicak", "soyle", "soyler", "misin", "bana", "tini", "acaba", "disarida", "disarisi", "orada", "burada", "oralarda", "buralarda", "icin", "ne", "peki", "ya", "da", "de",
            "hafta", "sonu", "aksam", "sabah", "bu", "gece", "lutfen", "bak", "bakar", "ogren", "|", "la", "dir", "olur", "cok", "gibi",
        )
        private val SEHIR_DE = setOf("Niğde", "niğde")
        private val ACILMAZ = setOf("isik", "isigi", "kapi", "kapiyi", "konu", "konuyu", "pencere", "sohbet", "sohbeti", "televizyon", "televizyonu", "klima", "klimayi", "beni", "onu", "bunu", "sunu", "arayi", "yolu", "karnim")

        private val ESLER = mapOf(
            "kamera" to listOf("camera", "kamera"), "fotograf" to listOf("kamera", "camera"), "ayarlar" to listOf("settings", "ayarlar"),
            "saat" to listOf("clock", "saat"), "takvim" to listOf("calendar", "google takvim", "takvim"), "galeri" to listOf("gallery", "photos", "fotograflar", "google fotograflar"),
            "fotograflar" to listOf("photos", "google fotograflar", "galeri"), "hesap makinesi" to listOf("calculator", "hesaplayici"), "hesaplayici" to listOf("calculator", "hesap makinesi"),
            "harita" to listOf("maps", "haritalar", "google haritalar"), "haritalar" to listOf("maps", "google haritalar"), "telefon" to listOf("phone", "telefon", "cevirici"),
            "mesajlar" to listOf("messages", "mesajlar", "google mesajlar"), "rehber" to listOf("contacts", "kisiler"), "kisiler" to listOf("contacts", "rehber"),
            "tarayici" to listOf("chrome", "firefox", "samsung internet", "internet", "browser"), "internet" to listOf("chrome", "samsung internet", "firefox"),
            "dosyalar" to listOf("files", "dosyalarim", "my files", "google files"), "magaza" to listOf("play store", "google play store"), "play store" to listOf("google play store"),
            "muzik" to listOf("spotify", "youtube music", "yt music", "yt muzik", "fizy", "samsung music", "music"), "eposta" to listOf("gmail", "email"), "mail" to listOf("gmail", "outlook", "email"),
            "twitter" to listOf("x"), "insta" to listOf("instagram"), "vatsap" to listOf("whatsapp"), "whatsap" to listOf("whatsapp"), "yutub" to listOf("youtube"),
        )

        internal fun uygulamaBul(aranan: String, hepsi: List<Uygulama>): Uygulama? {
            if (aranan.isEmpty()) return null
            val ad = hepsi.map { it to sade(it.ad) }
            ad.firstOrNull { it.second == aranan }?.let { return it.first }
            ESLER[aranan]?.forEach { e -> ad.firstOrNull { it.second == e }?.let { return it.first } }
            val bitisik = aranan.replace(" ", "")
            ad.firstOrNull { it.second.replace(" ", "") == bitisik }?.let { return it.first }
            if (aranan.length < 4) return null
            return ad.filter { it.second.startsWith("$aranan ") || it.second.endsWith(" $aranan") }.minByOrNull { it.second.length }?.first
        }

        /** "kamerayi" -> kamera, "muzigi" -> muzik, "annemi" -> annem: belirtme ve yönelme ekini atar. */
        internal fun hallerden(s: String): List<String> = listOf("yı", "yi", "yu", "yü", "nı", "ni", "nu", "nü", "ya", "ye", "ı", "i", "u", "ü", "a", "e")
            .filter { s.endsWith(it, ignoreCase = true) && s.length > it.length + 1 }.map { s.dropLast(it.length) }
            .flatMap { k -> if (k.last() in "gğ") listOf(k.dropLast(1) + "k", k) else listOf(k) }

        /** Bir süre: "10 dakika", "1 saat 20 dakika", "yarım saat", "1 bucuk saat"; saniye olarak. */
        internal fun sureBul(t: String): Int? {
            var sn = 0
            if (Regex("\\byarim saat").containsMatchIn(t)) sn += 1800
            if (Regex("\\b(ceyrek saat)").containsMatchIn(t)) sn += 900
            Regex("(\\d{1,3}) bucuk (saat|dakika)\\w*").find(t)?.let { m -> sn += (m.groupValues[1].toInt() * 60 + 30) * if (m.groupValues[2] == "saat") 60 else 1 }
            Regex("(\\d{1,3}) (saat|dakika|dk|saniye|sn)\\w*").findAll(t).forEach { m ->
                sn += m.groupValues[1].toInt() * when (m.groupValues[2]) { "saat" -> 3600; "dakika", "dk" -> 60; else -> 1 }
            }
            return sn.takeIf { it in 1..86_400 }
        }

        internal fun sureYaz(sn: Int): String = listOfNotNull(
            (sn / 3600).takeIf { it > 0 }?.let { "$it saat" }, (sn % 3600 / 60).takeIf { it > 0 }?.let { "$it dakika" }, (sn % 60).takeIf { it > 0 }?.let { "$it saniye" },
        ).joinToString(" ")

        /** Söylenen saat: "7.30", "aksam 8 e", "7 bucuga", "8 e ceyrek kala", "9 u 20 gece". */
        internal fun saatBul(t: String): Pair<Int, Int>? {
            val ek = "(?: ?(?:yi|yu|ye|ya|i|u|e|a|de|da|te|ta))?"
            var gecKala = false
            var (s, d) = Regex("\\b(\\d{1,2})$ek (\\d{1,2}|ceyrek) (gece|kala|var)\\b").find(t)?.let { m ->
                gecKala = true
                val dk = m.groupValues[2].toIntOrNull() ?: 15
                val sa = m.groupValues[1].toInt()
                if (m.groupValues[3] == "gece") sa to dk else (sa + 23) % 24 to 60 - dk
            } ?: Regex("\\b(\\d{1,2})[.:](\\d{2})\\b").find(t)?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() }
                ?: Regex("\\b(\\d{1,2}) bucu[kg]\\w*").find(t)?.let { it.groupValues[1].toInt() to 30 }
                ?: Regex("\\bsaat (\\d{1,2}) (\\d{2})\\b").find(t)?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() }
                ?: Regex("\\b(\\d{1,2})\\b").find(t)?.let { it.groupValues[1].toInt() to 0 } ?: return null
            if (s > 24 || d > 59) return null
            val ikindi = Regex("\\b(aksam\\w*|ogleden sonra|ikindi\\w*)\\b").containsMatchIn(t) || !gecKala && s in 8..11 && Regex("\\bgece\\b").containsMatchIn(t) || s in 1..5 && Regex("\\bogle(n|yin)?\\b").containsMatchIn(t)
            if (ikindi && s < 12) s += 12
            return s % 24 to d
        }

        internal fun uzaklik(a: String, b: String): Int {
            var onceki = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val satir = IntArray(b.length + 1)
                satir[0] = i
                for (j in 1..b.length) satir[j] = minOf(satir[j - 1] + 1, onceki[j] + 1, onceki[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                onceki = satir
            }
            return onceki[b.length]
        }

        private fun kod(s: String) = URLEncoder.encode(s, "UTF-8")
    }
}

/** Dört işlem ve parantez; başka hiçbir şey çalışmaz. */
internal class Hesap(metin: String) {
    private val s = metin.replace(" ", "")
    private var i = 0

    fun coz(): Double = topla().also { require(i == s.length) }

    private fun topla(): Double {
        var v = carp()
        while (i < s.length && s[i] in "+-") v = if (s[i++] == '+') v + carp() else v - carp()
        return v
    }

    private fun carp(): Double {
        var v = tek()
        while (i < s.length && s[i] in "*/") v = if (s[i++] == '*') v * tek() else v / tek()
        return v
    }

    private fun tek(): Double {
        require(i < s.length)
        if (s[i] == '-') { i++; return -tek() }
        if (s[i] == '(') {
            i++
            return topla().also { require(i < s.length && s[i++] == ')') }
        }
        val b = i
        while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
        return requireNotNull(s.substring(b, i).toDoubleOrNull())
    }
}
