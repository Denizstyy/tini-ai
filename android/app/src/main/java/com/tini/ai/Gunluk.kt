package com.tini.ai

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/** Söylenen harcamalar, okunan sayfalar, içilen su, borçlar; [Takip] de buraya yazar. Dosyada satır satır: "2026-12-24 para -50 market". */
class Gunluk(internal val dosya: Notlar, private val simdi: () -> LocalDateTime = LocalDateTime::now) {
    data class Kayit(val gun: LocalDate, val tur: String, val miktar: BigDecimal, val ne: String)

    fun hepsi(): List<Kayit> = dosya.oku().mapNotNull { s ->
        SATIR.matchEntire(s)?.destructured?.let { (g, t, m, n) -> try { Kayit(LocalDate.parse(g), t, BigDecimal(m), n.trim()) } catch (e: RuntimeException) { null } }
    }

    internal fun ekle(tur: String, miktar: BigDecimal, ne: String = "", gun: LocalDate = simdi().toLocalDate()) =
        dosya.yaz(buda(dosya.oku() + "$gun $tur ${miktar.toPlainString()} $ne".trim()))

    fun sil(tur: String, ne: (String) -> Boolean = { true }) = dosya.yaz(dosya.oku().filterNot { s -> SATIR.matchEntire(s)?.let { it.groupValues[2] == tur && ne(it.groupValues[4].trim()) } == true })

    /** Tür adı ve kısa özeti; Ayarlar'da görünür. */
    fun ozetler(): List<Triple<String, String, String>> = hepsi().groupBy { it.tur }.map { (t, l) ->
        when (t) {
            "para" -> Triple(t, "Cüzdan", "${l.size} kayıt, kalan ${para(l.toplam())}")
            "borc" -> Triple(t, "Borçlar", borcYaz().ifEmpty { "kapandı" })
            "sayfa" -> Triple(t, "Okuma", "${yaz(l.toplam())} sayfa")
            "yok" -> Triple(t, "Devamsızlık", yokYaz())
            "ilac" -> Triple(t, "İlaç", "${l.size} kez, son ${l.last().let { gunAdi(it.gun) + " " + it.ne }}")
            "calisma" -> Triple(t, "Ders çalışma", Zaman.sureYaz(l.toplam().toInt() * 60))
            "soru" -> Triple(t, "Çözülen soru", yaz(l.toplam()))
            "spor" -> Triple(t, "Spor", l.groupBy { it.ne }.entries.joinToString { (n, x) -> "${yaz(x.toplam())} $n" })
            "kitap" -> Triple(t, "Biten kitaplar", l.joinToString { it.ne })
            "hedef" -> Triple(t, "Günlük hedef", l.joinToString { if (it.ne == "calisma") Zaman.sureYaz(it.miktar.toInt() * 60) else "${yaz(it.miktar)} ${it.ne}" })
            "gunce" -> Triple(t, "Günlük", "${l.size} yazı")
            else -> Triple(t, "Su", "${yaz(l.toplam())} bardak")
        }
    }

    private fun List<Kayit>.toplam(): BigDecimal = fold(BigDecimal.ZERO) { a, k -> a + k.miktar }
    private fun yaz(b: BigDecimal) = b.stripTrailingZeros().toPlainString().replace('.', ',')
    private fun para(b: BigDecimal) = "${yaz(b)} lira"

    /** "bu ay", "bu hafta", "dun", "toplam"; söylenmezse [yoksa]. */
    internal fun ara(t: String, yoksa: String): Pair<String, ClosedRange<LocalDate>> {
        val b = simdi().toLocalDate()
        return when (Regex("\\b(bu ay|bu hafta|bugun|dun|toplam(?:da)?|gecen ay)\\b").find(t)?.value ?: yoksa) {
            "bu ay" -> "Bu ay" to b.withDayOfMonth(1)..b
            "gecen ay" -> "Geçen ay" to b.minusMonths(1).withDayOfMonth(1)..b.withDayOfMonth(1).minusDays(1)
            "bu hafta" -> "Bu hafta" to b.minusDays(b.dayOfWeek.value - 1L)..b
            "bugun" -> "Bugün" to b..b
            "dun" -> "Dün" to b.minusDays(1)..b.minusDays(1)
            else -> "Toplam" to LocalDate.MIN..b
        }
    }

    /** "Günlüğüme yaz: …" ise yazar; yazının içinde geçen sözler iş yaptırmaz. */
    fun gunceYaz(soz: String): String? = Takip(this, simdi).gunceYaz(soz)

    fun kitaplar(): List<String> = hepsi().filter { it.tur == "kitap" }.map { it.ne }

    fun hedefler() = Takip(this, simdi).hedefler()
    internal fun hafta() = Takip(this, simdi).hafta()
    fun kalanHedef() = Takip(this, simdi).kalanHedef()

    fun yap(soz: String, t: String): String? = Takip(this, simdi).yap(soz, Sayilar.rakamla(t)) ?: if (t.split(' ').size > 9) null else borc(soz, Sayilar.rakamla(t)) ?: cuzdan(soz, Sayilar.rakamla(t)) ?: okuma(Sayilar.rakamla(t)) ?: su(Sayilar.rakamla(t)) ?: ilac(t) ?: devamsizlik(Sayilar.rakamla(t))

    private fun yokYaz(): String = hepsi().filter { it.tur == "yok" }.partition { it.ne == "özürlü" }.let { (o, z) -> "${yaz(z.toplam())} gün özürsüz" + if (o.isEmpty()) "" else ", ${yaz(o.toplam())} gün özürlü" }

    /** "Bugün okula gitmedim", "yarım gün devamsızlık yaptım", "kaç gün devamsızlığım var". */
    private fun devamsizlik(t: String): String? {
        if (!Regex("devamsizli|okula git(?:me|mi)|raporluy|yok yaz|\\bkac gun (?:daha )?hakkim").containsMatchIn(t)) return null
        if (Regex("(?:(?:butun|tum) )?devamsizli\\w+ (?:kayitlarini |kayitlarimi )?(?:sil|sifirla|temizle)\\w*").matches(t)) { sil("yok"); return "Devamsızlık kayıtlarını sildim." }
        val sinir = " Lisede sınır özürsüz 10, toplam 30 gün. Resmî sayı e-Okul'da."
        if (Regex("(?:benim )?(?:(?:toplam )?(?:kac gun|ne kadar) (?:ozursuz |ozurlu )?(?:devamsizligim (?:var|oldu)|devamsizlik (?:yaptim|hakkim (?:var|kaldi))|okula gitmedim)|(?:ozursuz |ozurlu |toplam )?devamsizli(?:gim|k durumum)(?: (?:kac gun|ne kadar|kac|kac oldu|ne durumda))?|(?:kac gun (?:daha )?)?(?:devamsizlik )?hakkim (?:kac gun )?(?:kaldi|var))").matches(t)) {
            return if (hepsi().none { it.tur == "yok" }) "Yazdığım bir devamsızlık yok. \"Bugün okula gitmedim\" dersen sayarım.$sinir" else "Benim yazdığım: ${yokYaz()}.$sinir"
        }
        val m = Regex("(?:ben )?(?:(bugun|dun) )?(?:ben )?(?:(\\d{1,2}|yarim) gun )?(?:(ozurlu|ozursuz|raporlu) )?(?:devamsizlik (?:yaptim|yazildi)|devamsizligim (?:oldu|var)|okula gitmedim|okula gidemedim|raporluydum|yok yazildim)").matchEntire(t) ?: return null
        val (gun, kac, ozur) = m.destructured
        val miktar = when (kac) { "" -> BigDecimal.ONE; "yarim" -> BigDecimal("0.5"); else -> BigDecimal(kac) }
        val g = simdi().toLocalDate().let { if (gun == "dun") it.minusDays(1) else it }
        // Aynı gün ikinci kez söylenirse sayılmasın.
        if (kac.isEmpty() && hepsi().any { it.tur == "yok" && it.gun == g && it.miktar.signum() > 0 }) return "${gunAdi(g).replaceFirstChar { it.titlecase(TR) }} için zaten yazmıştım. ${yokYaz().replaceFirstChar { it.titlecase(TR) }}."
        ekle("yok", miktar, if (ozur == "ozurlu" || ozur == "raporlu" || "raporlu" in t) "özürlü" else "", g)
        return "Yazdım. Şimdiye kadar ${yokYaz()}.$sinir"
    }

    internal fun gunAdi(g: LocalDate) = when (g) { simdi().toLocalDate() -> "bugün"; simdi().toLocalDate().minusDays(1) -> "dün"; else -> "${g.dayOfMonth}.%02d".format(g.monthValue) }

    /** "İlacımı içtim", "ilacımı içtim mi". Yalnız saati tutar; hangi ilaç, ne kadar, karışmaz. */
    private fun ilac(t: String): String? {
        val ad = "(?:(?:bugun|bu sabah|bu aksam|sabah|aksam|simdi|az once|ben) )*(?:ilac(?:imi|i|larimi)|vitamin(?:imi|i)?|hap(?:imi|i))"
        val vitamin = "vitamin" in t
        fun ayni(k: Kayit) = k.ne.startsWith("vitamin") == vitamin
        if (Regex("$ad (?:ictim|aldim|yuttum)").matches(t)) {
            val saat = simdi().let { "%d.%02d".format(it.hour, it.minute) }
            val once = hepsi().filter { it.tur == "ilac" && it.gun == simdi().toLocalDate() && ayni(it) }
            ekle("ilac", BigDecimal.ONE, if (vitamin) "vitamin $saat" else saat)
            return "Yazdım, saat $saat." + if (once.isEmpty()) "" else " Bugün daha önce de yazmıştın: ${once.joinToString { it.ne.removePrefix("vitamin ") }}."
        }
        if (!Regex("$ad (?:ictim mi|icmis miyim|icmis miydim|aldim mi|almis miyim|en son ne zaman (?:ictim|aldim)|ne zaman (?:ictim|aldim)|kacta (?:ictim|aldim))(?: bugun)?").matches(t)) return null
        val l = hepsi().filter { it.tur == "ilac" && ayni(it) }
        val bugun = l.filter { it.gun == simdi().toLocalDate() }
        return if (bugun.isNotEmpty()) "Evet, bugün yazmışsın: ${bugun.joinToString { it.ne.removePrefix("vitamin ") }}." else "Bugün yazdığın yok" + (l.lastOrNull()?.let { "; son yazdığın ${gunAdi(it.gun)} ${it.ne}" } ?: "") + ". Bana söylemeyi unutmuş olabilirsin, kutusuna da bak."
    }

    /** "Ali'ye", "Ayşe'den", "anneme" → "Ali", "Ayşe", "annem". */
    private fun kisi(soz: String, sade: String): String {
        val ham = soz.split(Regex("\\s+")).firstOrNull { sade(it).substringBefore(' ') == sade.substringBefore(' ') }?.trim(',', '.') ?: sade
        val ad = if (ham.contains('\'') || ham.contains('’')) ham.substringBefore('\'').substringBefore('’')
        else ham.replace(Regex("[dt][ae]n$"), "").let { x -> if (x != ham) x else x.replace(Regex("(?<=[aeıioöuü])y[ae]$"), "").let { y -> if (y != x) y else x.replace(Regex("(?<=[^aeıioöuü])[ae]$"), "") } }
        return (if (ad.length < 2) ham else ad).let { if (sade(it) in AILE) it.lowercase(TR) else it.replaceFirstChar { h -> h.titlecase(TR) } }
    }

    /** Kim kaç lira: artı olan bana borçlu, eksi olana ben borçluyum. */
    private fun borclar(): Map<String, BigDecimal> = hepsi().filter { it.tur == "borc" }.groupBy { sade(it.ne) }.map { (_, l) -> l.last().ne to l.toplam() }.filter { it.second.signum() != 0 }.toMap()
    private fun borcYaz(yon: Int = 0): String = borclar().entries.filter { yon == 0 || it.value.signum() == yon }.joinToString("; ") { (k, m) -> if (m.signum() > 0) "$k sana ${para(m)} borçlu" else "$k adlı kişiye ${para(m.negate())} borcun var" }

    private fun bul(soz: String, ad: String) = borclar().entries.firstOrNull { sade(it.key) == ad || sade(it.key) == sade(kisi(soz, ad)) }

    /** "Ali 20 lira ödedi": bana borcu olan biri ödediyse borcu azalır. */
    private fun kismi(ad: String, miktar: BigDecimal): String? {
        val (k, x) = borclar().entries.firstOrNull { sade(it.key) == ad } ?: return null
        if (x.signum() <= 0 || miktar.signum() == 0) return null
        ekle("borc", miktar.negate(), k)
        return if (x > miktar) "Yazdım. $k sana ${para(x - miktar)} daha borçlu." else if (x.compareTo(miktar) == 0) "Yazdım. $k ile ödeştiniz." else "Yazdım. Şimdi $k adlı kişiye ${para(miktar - x)} borcun var."
    }

    /** "Ali'ye 50 lira borç verdim", "Ayşe'den 20 lira borç aldım", "Ali bana 50 lira borçlu", "Ali borcunu ödedi", "kime borcum var". */
    private fun borc(soz: String, t: String): String? {
        Regex("(\\w{2,20}) (?:bana )?(\\d{1,6}) lira(?:sini)? (?:geri )?(?:odedi|verdi|getirdi)").matchEntire(t)?.let { m -> kismi(m.groupValues[1], BigDecimal(m.groupValues[2]))?.let { return it } }
        // "Ali'ye 20 lira ödedim": Ali'ye borcum varsa borçtan düşer, yoksa harcamadır.
        Regex("(\\w{2,20})(?: (?:ye|ya|e|a))? (\\d{1,6}) lira(?:sini)? (?:geri )?(?:odedim|verdim)").matchEntire(t)?.let { m ->
            val (k, x) = bul(soz, m.groupValues[1])?.takeIf { it.value.signum() < 0 } ?: return@let
            val miktar = BigDecimal(m.groupValues[2]).takeIf { it.signum() > 0 } ?: return@let
            ekle("borc", miktar, k)
            val kalan = x + miktar
            return if (kalan.signum() < 0) "Yazdım. $k adlı kişiye ${para(kalan.negate())} borcun kaldı." else if (kalan.signum() == 0) "Yazdım. $k ile ödeştiniz." else "Yazdım. Şimdi $k sana ${para(kalan)} borçlu."
        }
        if (Regex("(?:kimden|kimlerden) (?:ne kadar )?alacagim (?:var|kaldi)|(?:ne kadar )?alacagim var mi").matches(t)) return borcYaz(1).ifEmpty { "Sana borcu olan kimseyi yazmamışım" } + "."
        if (!Regex("\\bborc").containsMatchIn(t)) return null
        val ad = "(\\w{2,20}(?: (?:ye|ya|e|a|den|dan|ten|tan))?)"
        val verdim = Regex("(?:bugun |dun )?$ad $PARA borc (?:verdim|vermistim)|(?:bugun |dun )?$ad borc $PARA (?:verdim)|$ad (?:bana|benden) $PARA (?:borclu|borc aldi|borcu var)|$ad(?: (?:nin|nun|in|un))? bana $PARA borcu var").matchEntire(t)
        val aldim = if (verdim != null) null else Regex("(?:bugun |dun )?$ad $PARA borc (?:aldim|almistim)|$ad $PARA (?:borcum var|borcluyum)").matchEntire(t)
        (verdim ?: aldim)?.let { m ->
            val g = m.groupValues.drop(1).filter { it.isNotEmpty() }
            val miktar = BigDecimal(g[1].replace(',', '.'))
            // "Ayşe bana 100 lira borçlu": ad yalındır, sonundaki "e" ek değil.
            val kim = if (Regex("(?:bugun |dun )?\\w+ (?:bana|benden)\\b.*").matches(t)) kisi(soz, g[0]).let { k -> soz.split(Regex("\\s+")).firstOrNull { sade(it) == g[0] }?.let { ad -> if (g[0] in AILE) ad.lowercase(TR) else ad.replaceFirstChar { h -> h.titlecase(TR) } } ?: k } else kisi(soz, g[0])
            if (sade(kim) in setOf("ben", "sen", "ona", "o", "bana", "birine", "bir", "biri", "birinden")) return "Kime olduğunu söyle: \"Ali'ye 50 lira borç verdim\" gibi."
            if (miktar.signum() == 0) return null
            ekle("borc", if (verdim != null) miktar else -miktar, kim)
            return "Yazdım. " + (borclar().entries.firstOrNull { sade(it.key) == sade(kim) }?.let { (k, x) -> if (x.signum() > 0) "$k sana ${para(x)} borçlu." else "$k adlı kişiye ${para(x.negate())} borcun var." } ?: "$kim ile ödeştiniz.")
        }
        Regex("(?:(\\w{2,20})(?: (?:ye|ya|e|a))?) (?:olan )?borcu(?:mu|nu) (?:tamamen )?(?:odedim|odedi|verdi|kapattim|kapatti|getirdi|sil\\w*)").matchEntire(t)?.let { m ->
            val kim = kisi(soz, m.groupValues[1])
            val (k, x) = borclar().entries.firstOrNull { sade(it.key) == sade(kim) || sade(it.key) == m.groupValues[1] } ?: return "Öyle bir borç yazmamışım."
            ekle("borc", x.negate(), k)
            return "Tamam, $k ile ödeştiniz."
        }
        Regex("(\\w{2,20})(?: (?:nin|nun|in|un|ye|ya|e|a))? (?:(?:bana )?(?:ne kadar|kac lira) borclu|bana borcu (?:ne kadar|kac lira|var mi)|borcu (?:ne kadar|kac lira)|(?:ne kadar |kac lira )?borcum (?:ne kadar|kac lira|var mi)|(?:ne kadar|kac lira) borcum (?:var|kaldi))").matchEntire(t)?.takeIf { it.groupValues[1] !in setOf("kime", "benim", "kac", "toplam", "bana") }?.let { m ->
            val (k, x) = bul(soz, m.groupValues[1]) ?: return "Aranızda yazdığım bir borç yok."
            return if (x.signum() > 0) "$k sana ${para(x)} borçlu." else "$k adlı kişiye ${para(x.negate())} borcun var."
        }
        if (Regex("(?:kimlere|kime|kimin|kim bana|kim|kimler|kimler bana) (?:bana )?(?:ne kadar )?(?:borcum|borcu|borclu\\w*|borc)(?: (?:var|verdim|aldim))?|(?:benim )?(?:borclarim|borc listesi|borclar|alacaklarim)(?: (?:ne|neler|ne kadar|goster|soyle))?|(?:ne kadar |kac lira )?borcum (?:var|ne kadar|kac lira)(?: mi)?").matches(t)) {
            return borcYaz(if (Regex("\\b(?:borcum|borclarim)\\b").containsMatchIn(t)) -1 else if (Regex("\\bbana\\b|alacak").containsMatchIn(t)) 1 else 0).ifEmpty { "Yazdığım bir borç yok. \"Ali'ye 50 lira borç verdim\" dersen aklımda tutarım." }.trimEnd('.') + "."
        }
        if (Regex("(?:butun |tum )?borclar(?:imi|i) (?:sil|temizle|sifirla)\\w*").matches(t)) { sil("borc"); return "Borç kayıtlarını sildim." }
        return null
    }

    private fun cuzdan(soz: String, t: String): String? {
        val gun = simdi().toLocalDate().let { if (Regex("\\bdun\\b").containsMatchIn(t)) it.minusDays(1) else it }
        Regex("(?:(?:bugun|dun|az once|simdi) )*(?:(.{2,30}?) )?$PARA(?: (.{2,30}?))? (?:harcadim|verdim|odedim)").matchEntire(t)?.let { m ->
            val (once, m1, sonra) = m.destructured
            val ad = (once.ifEmpty { sonra }).trim()
            if (Regex("\\bborc").containsMatchIn(t)) return null
            if (Regex("\\b(?:borc|kim|mi|ne|kac|her|gunde|ayda)\\w*").containsMatchIn(ad)) return null
            // "markete" → "market": özgün yazılışı sözden alınır.
            val ne = ad.split(' ').filter { it !in setOf("bugun", "dun", "icin", "az", "once", "ya", "ye", "a", "e") }.lastOrNull()?.let { a -> soz.split(Regex("[\\s'’]+")).firstOrNull { sade(it) == a } ?: a }?.lowercase(TR)?.let(::yalin).orEmpty()
            val miktar = BigDecimal(m1.replace(',', '.'))
            if (miktar.signum() == 0) return null
            ekle("para", -miktar, ne, gun)
            val (ad2, aralik) = ara("bu ay", "bu ay")
            val harcanan = hepsi().filter { it.tur == "para" && it.miktar.signum() < 0 && it.gun in aralik }.toplam().negate()
            return "Yazdım: ${para(miktar)}${if (ne.isEmpty()) "" else ", $ne"}. $ad2 ${para(harcanan)} harcadın.${kalan()}"
        }
        (Regex("(?:bu (?:hafta|ay)(?:ki)? )?(?:harcligim|param|cebimde|cuzdanimda) $PARA(?: (?:var|oldu))?").matchEntire(t) ?: Regex("$PARA (?:harclik|para) (?:aldim|geldi|verdiler|verdi)").matchEntire(t) ?: Regex("(?:harclik )(?:olarak )?$PARA aldim").matchEntire(t) ?: Regex("(?:(?:bugun|dun) )?(?:annem|babam|dedem|ninem|babaannem|anneannem|amcam|dayim|halam|teyzem|abim|ablam) (?:bana )?$PARA (?:harclik |para )?(?:verdi|gonderdi)").matchEntire(t))?.let { m ->
            val miktar = BigDecimal(m.groupValues[1].replace(',', '.'))
            if (Regex("(?:param|cebimde|cuzdanimda).*").matches(t)) {
                // Elindeki parayı söylüyor: kalan o olsun.
                ekle("para", miktar - hepsi().filter { it.tur == "para" }.toplam(), "düzeltme")
                return "Tamam, cüzdanında ${para(miktar)} var. \"Markete 50 lira harcadım\" dersen düşerim."
            }
            ekle("para", miktar, "harçlık", gun)
            return "Yazdım: ${para(miktar)} harçlık.${kalan()}"
        }
        val l = hepsi().filter { it.tur == "para" }
        if (Regex("(?:ne kadar|kac) (?:param|lira(?:m)?) (?:kaldi|var)|(?:kalan )?param (?:ne kadar|kac)(?: kaldi)?|(?:harcligim|param)dan (?:ne|ne kadar|kac lira) kaldi|harcligim (?:ne kadar|kac lira)(?: kaldi)?|cuzdanim(?:da)?(?: (?:ne kadar|kac lira))?(?: (?:var|kaldi))?").matches(t)) {
            return if (l.isEmpty()) "Paranı bilmiyorum. \"Harçlığım 500 lira\" dersen harcadıkça düşerim." else "Kalan ${para(l.toplam())}."
        }
        if (Regex("(?:bugun |dun |bu hafta |bu ay |gecen ay |toplam(?:da)? )?(?:(?:toplam )?(?:ne kadar|kac lira|kac para) (?:para )?harcadim|harcamalarim(?:i)?(?: (?:ne|neler|ne kadar|goster|soyle|listele))?|(?:en cok )?(?:nereye|neye|nelere) (?:en cok )?harcadim)(?: (?:bugun|bu ay|bu hafta))?").matches(t)) {
            val (ad, aralik) = ara(t, "bu ay")
            val h = l.filter { it.miktar.signum() < 0 && it.gun in aralik }
            if (h.isEmpty()) return "$ad yazdığım bir harcama yok. \"Markete 50 lira harcadım\" gibi söyle."
            val neler = h.groupBy { it.ne.ifEmpty { "diğer" } }.map { (n, x) -> n to x.toplam().negate() }.sortedByDescending { it.second }
            return "$ad ${para(h.toplam().negate())} harcadın" + if (neler.size > 1 || neler[0].first != "diğer") ": ${neler.take(6).joinToString { (n, x) -> "$n ${yaz(x)}" }}." else "."
        }
        if (Regex("(?:son harcamami|son harcamayi) (?:sil|geri al)\\w*").matches(t)) {
            val son = l.lastOrNull { it.miktar.signum() < 0 } ?: return "Yazdığım bir harcama yok."
            val satirlar = dosya.oku()
            val i = satirlar.indexOfLast { it == "${son.gun} para ${son.miktar.toPlainString()} ${son.ne}".trim() }
            dosya.yaz(satirlar.filterIndexed { k, _ -> k != i })
            return "Sildim: ${para(son.miktar.negate())}${if (son.ne.isEmpty()) "" else ", ${son.ne}"}.${kalan()}"
        }
        if (Regex("(?:harcamalarimi|cuzdanimi|butun harcamalarimi) (?:sil|temizle|sifirla)\\w*").matches(t)) { sil("para"); return "Cüzdan kayıtlarını sildim." }
        return null
    }

    private fun kalan(): String = hepsi().filter { it.tur == "para" }.let { l -> if (l.none { it.miktar.signum() > 0 }) "" else " Kalan ${para(l.toplam())}." }

    private fun okuma(t: String): String? {
        val gun = simdi().toLocalDate().let { if (t.startsWith("dun ")) it.minusDays(1) else it }
        (Regex("(?:(?:bugun|dun|kitap|kitabimi|kitaptan) )*(\\d{1,4}) sayfa (?:kitap |roman )?okudum").matchEntire(t) ?: Regex("(?:(?:bugun|dun) )?kitap okudum (\\d{1,4}) sayfa").matchEntire(t))?.let { m ->
            ekle("sayfa", BigDecimal(m.groupValues[1]), gun = gun)
            val (_, hafta) = ara("bu hafta", "bu hafta")
            return "Aferin, yazdım! Bu hafta ${yaz(hepsi().filter { it.tur == "sayfa" && it.gun in hafta }.toplam())} sayfa oldu.${Takip(this, simdi).hedefYaz("sayfa", gun)}"
        }
        if (!Regex("(?:bugun |dun |bu hafta |bu ay |toplam(?:da)? )?(?:toplam )?(?:kac|ne kadar) (?:sayfa )?(?:kitap )?okudum(?: (?:bugun|bu hafta|bu ay))?").matches(t)) return null
        val (ad, aralik) = ara(t, "bu hafta")
        val n = hepsi().filter { it.tur == "sayfa" && it.gun in aralik }.toplam()
        return if (n.signum() == 0) "$ad yazdığım bir okuma yok. \"20 sayfa okudum\" gibi söyle." else "$ad ${yaz(n)} sayfa okudun."
    }

    private fun su(t: String): String? {
        Regex("(?:bugun )?(?:(?:(\\d{1,2}|bir) bardak )?su ictim|(\\d{1,2}|bir) bardak daha (?:su )?ictim)").matchEntire(t)?.let { m ->
            ekle("su", BigDecimal(m.groupValues.drop(1).firstOrNull { it.toIntOrNull() != null } ?: "1"))
            return "Afiyet olsun! Bugün ${yaz(bugunSu())} bardak oldu."
        }
        if (!Regex("(?:bugun )?(?:kac bardak|ne kadar) su ictim(?: bugun)?").matches(t)) return null
        val n = bugunSu()
        return if (n.signum() == 0) "Bugün yazdığım su yok. Her bardakta \"su içtim\" de, sayarım." else "Bugün ${yaz(n)} bardak su içtin."
    }

    private fun bugunSu() = simdi().toLocalDate().let { b -> hepsi().filter { it.tur == "su" && it.gun == b }.toplam() }

    /** "markete" → "market", "yemeğe" → "yemek", "kantine" → "kantin". Bilinmeyen söz olduğu gibi kalır. */
    private fun yalin(s: String): String = BILINEN.firstOrNull { b -> sade(s) == sade(b) || Regex("${sade(b).let { if (it.last() == 'k') it.dropLast(1) + "[kg]" else it }}[yn]?[ea]").matches(sade(s)) } ?: s

    companion object {
        private val AILE = setOf("annem", "babam", "abim", "ablam", "kardesim", "dedem", "ninem", "anneannem", "babaannem", "halam", "teyzem", "dayim", "amcam", "arkadasim", "kuzenim")
        internal const val EN_COK = 1000
        /** Sayılıp toplanan türler. Öbürleri (hedef, borç, para, devamsızlık, kitap, günlük yazısı) hiç kendiliğinden silinmez. */
        private val TOPLANAN = listOf("su", "spor", "soru", "calisma", "sayfa", "ilac")

        /** Dosya dolunca önce aynı günün aynı kayıtlarını tek satırda toplar; yetmezse en eski sayımlardan bırakır. */
        internal fun buda(l: List<String>): List<String> {
            if (l.size <= EN_COK) return l
            val toplu = LinkedHashMap<String, BigDecimal>()
            for ((i, s) in l.withIndex()) {
                val (g, t, m, n) = SATIR.matchEntire(s)?.destructured ?: continue
                // Tek kalacak satırın sırası anahtarında durur; ilaç saatiyle yazıldığından toplanmaz.
                val ad = if (t in TOPLANAN && t != "ilac") "$g $t\u0000$n" else "$g $t\u0000$n\u0000$i"
                toplu[ad] = (toplu[ad] ?: BigDecimal.ZERO) + BigDecimal(m)
            }
            val yeni = toplu.map { (ad, m) -> ad.split('\u0000').let { "${it[0]} ${m.toPlainString()}${it[1]}" } }
            var fazla = yeni.size - EN_COK
            return yeni.filterNot { s -> fazla > 0 && s.split(' ', limit = 3)[1] in TOPLANAN && fazla-- > 0 }
        }
        val SATIR = Regex("(\\d{4}-\\d{2}-\\d{2}) (para|sayfa|su|borc|ilac|yok|calisma|soru|spor|kitap|hedef|gunce) (-?\\d{1,9}(?:\\.\\d{1,2})?)( .{1,$EN_UZUN})?")
        const val EN_UZUN = 400
        private const val PARA = "(\\d{1,7}(?:[.,]\\d{1,2})?) ?(?:tl|lira\\w*)(?: (?:yi|i|ya|a))?"
        private val BILINEN = "market yemek kantin otobüs dolmuş taksi yol kitap kırtasiye oyun kahve çay sinema kıyafet ayakkabı simit tost döner berber eczane hediye telefon internet fatura benzin okul defter kalem tatlı çikolata dondurma su meyve ekmek".split(' ')
    }
}
