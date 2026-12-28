package com.tini.ai

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/** Çalışılan süre, çözülen soru, spor, biten kitaplar, günlük hedefler ve günlük yazıları. [Gunluk]'ün dosyasında durur. */
internal class Takip(private val kayit: Gunluk, private val simdi: () -> LocalDateTime) {
    fun yap(soz: String, t: String): String? = gunce(soz, t) ?: if (t.split(' ').size > 9) null else rapor(t) ?: seri(t) ?: hedef(t) ?: calisma(t) ?: soru(t) ?: spor(t) ?: kitap(soz, t)

    private fun toplam(tur: String, aralik: ClosedRange<LocalDate>, uyar: (Gunluk.Kayit) -> Boolean = { true }) = kayit.hepsi().filter { it.tur == tur && it.gun in aralik && uyar(it) }.sumOf { it.miktar.toInt() }
    private fun bugun() = simdi().toLocalDate()
    private fun gun(t: String) = if (Regex("\\bdun\\b").containsMatchIn(t)) bugun().minusDays(1) else bugun()
    private fun dk(n: Int) = Zaman.sureYaz(n * 60)

    /** Bugünkü hedef varsa ne kadar kaldığı. */
    fun hedefYaz(tur: String, gun: LocalDate): String {
        val h = kayit.hepsi().lastOrNull { it.tur == "hedef" && it.ne == tur }?.miktar?.toInt() ?: return ""
        if (gun != bugun() || h == 0) return ""
        val kalan = h - toplam(tur, gun..gun)
        return if (kalan <= 0) " Günlük hedefini tutturdun, bravo!" else " Hedefine ${if (tur == "calisma") dk(kalan) else "$kalan ${if (tur == "soru") "soru" else "sayfa"}"} kaldı."
    }

    /** "Haftalık raporum", "bu ay neler yaptım": yazılan her şeyin toplamı ve önceki haftayla farkı. */
    private fun rapor(t: String): String? {
        if (!Regex("(?:benim )?(?:(?:haftalik|aylik|gunluk|calisma|bu haftaki|bu ayki|bugunku|gecen haftaki) )+(?:raporum\\w*|karnem|raporu\\w*)(?: (?:ne|nedir|soyle\\w*|goster\\w*|ver\\w*|cikar\\w*|hazirla\\w*))?(?: misin)?|(?:bu hafta|bu ay|gecen hafta|bugun) (?:neler|ne) (?:yaptim|calistim|basardim)").matches(t)) return null
        val b = bugun()
        val pazartesi = b.minusDays(b.dayOfWeek.value - 1L)
        val (ad, aralik, once) = when {
            Regex("\\bgecen hafta").containsMatchIn(t) -> Triple("Geçen hafta", pazartesi.minusDays(7)..pazartesi.minusDays(1), null)
            Regex("\\b(?:aylik|bu ay)").containsMatchIn(t) -> Triple("Bu ay", b.withDayOfMonth(1)..b, null)
            Regex("\\b(?:gunluk|bugunku|bugun)\\b").containsMatchIn(t) -> Triple("Bugün", b..b, null)
            // Haftanın aynı gününe kadar olanla karşılaştırılır; yoksa salı günü hep geride görünürdü.
            else -> Triple("Bu hafta", pazartesi..b, pazartesi.minusDays(7)..b.minusDays(7))
        }
        fun fark(tur: String, n: Int, yaz: (Int) -> String): String {
            val o = once?.let { toplam(tur, it) } ?: 0
            return if (o == 0 || o == n) "" else if (n > o) " (geçen haftadan ${yaz(n - o)} fazla)" else " (geçen haftadan ${yaz(o - n)} az)"
        }
        val l = buildList {
            toplam("calisma", aralik).takeIf { it > 0 }?.let { add("${dk(it)} ders${fark("calisma", it, ::dk)}") }
            toplam("soru", aralik).takeIf { it > 0 }?.let { add("$it soru${fark("soru", it) { n -> "$n" }}") }
            toplam("sayfa", aralik).takeIf { it > 0 }?.let { add("$it sayfa kitap${fark("sayfa", it) { n -> "$n" }}") }
            kayit.hepsi().filter { it.tur == "kitap" && it.gun in aralik }.takeIf { it.isNotEmpty() }?.let { add("biten kitap: ${it.joinToString { k -> k.ne }}") }
            kayit.hepsi().filter { it.tur == "spor" && it.gun in aralik }.groupBy { it.ne }.forEach { (ne, x) -> add("${x.sumOf { it.miktar.toInt() }} $ne") }
        }
        return if (l.isEmpty()) "$ad için yazdığım bir çalışma yok. \"2 saat ders çalıştım\" ya da \"40 soru çözdüm\" dedikçe biriktiririm." else "$ad: ${l.joinToString("; ")}."
    }

    /** Üst üste kaç gündür çalışıldığı. Bugün henüz bir şey yazılmadıysa seri bozulmuş sayılmaz. */
    private fun seri(t: String): String? {
        if (!Regex("(?:ben )?kac gun(?:dur)? (?:ust uste |araliksiz |hic ara vermeden )?(?:ders )?calis(?:iyorum|tim|misim)(?: ust uste)?|(?:calisma )?serim (?:kac|ne|kac gun)(?: oldu)?").matches(t)) return null
        val gunler = kayit.hepsi().filter { it.tur in setOf("calisma", "soru", "sayfa") }.map { it.gun }.toSet()
        var g = if (bugun() in gunler) bugun() else bugun().minusDays(1)
        var n = 0
        while (g in gunler) { n++; g = g.minusDays(1) }
        return if (n == 0) "Şu an sürdürdüğün bir seri yok. Bugün başla: \"30 dakika ders çalıştım\" de, saymaya başlayayım." else "$n gündür ${if (n > 1) "üst üste " else ""}çalışıyorsun.${if (bugun() !in gunler) " Bugün de bir şey yaparsan seri sürer." else if (n >= 3) " Bravo, böyle devam!" else ""}"
    }

    /** Açılış ekranı için: hedefin adı, bugün yapılanın yazısı ve oranı. */
    fun hedefler(): List<Triple<String, String, Float>> = kayit.hepsi().filter { it.tur == "hedef" && it.miktar.signum() > 0 }.map { k ->
        val n = k.miktar.toInt(); val yapilan = toplam(k.ne, bugun()..bugun())
        val (ad, yazi) = when (k.ne) {
            "calisma" -> "Ders çalışma" to "${if (yapilan == 0) "0" else dk(yapilan)} / ${dk(n)}"
            "soru" -> "Soru" to "$yapilan / $n"
            else -> "Okuma" to "$yapilan / $n sayfa"
        }
        Triple(ad, yazi, (yapilan.toFloat() / n).coerceIn(0f, 1f))
    }

    /** Son yedi günde en çok gün yazılan iş: çalışma, soru ya da okuma. İki günden az yazıldıysa çizilecek bir şey yoktur. */
    fun hafta(): Hafta? {
        val gunler = (6L downTo 0L).map { bugun().minusDays(it) }
        return listOf("calisma" to "Ders çalışma", "soru" to "Çözülen soru", "sayfa" to "Okunan sayfa")
            .map { (tur, ad) -> Hafta(ad, gunler.map { g -> g to toplam(tur, g..g) }) { n -> if (tur == "calisma" && n > 0) dk(n) else "$n ${if (tur == "calisma") "dakika" else tur}" } }
            .maxBy { h -> h.gunler.count { it.second > 0 } }.takeIf { h -> h.gunler.count { it.second > 0 } >= 2 }
    }
    class Hafta(val ad: String, val gunler: List<Pair<LocalDate, Int>>, val yaz: (Int) -> String)

    /** Akşam hatırlatması: tamamlanmamış hedefler. Hepsi tamamsa ya da hedef yoksa null, bildirim gelmez. */
    fun kalanHedef(): String? = kayit.hepsi().filter { it.tur == "hedef" && it.miktar.signum() > 0 }.mapNotNull { k ->
        val kalan = k.miktar.toInt() - toplam(k.ne, bugun()..bugun())
        if (kalan <= 0) null else when (k.ne) { "calisma" -> "${dk(kalan)} ders"; "soru" -> "$kalan soru"; else -> "$kalan sayfa" }
    }.ifEmpty { null }?.joinToString(", ", HEDEF_KALAN, " kaldı.")

    private fun hedef(t: String): String? {
        if ("hede" !in t) return null
        Regex("(?:(?:gunluk|her gun(?:ku)?|gunde) )?(?:(soru|calisma|okuma|kitap|sayfa) )?hedefim(?:i)? (?:(?:gunluk|gunde|her gun) )?(.*?(?:soru|saat|dakika|dk|sayfa))\\w*(?: (?:olsun|coz\\w*|calis\\w*|oku\\w*|yap|ders))*|gunde (.*?(?:soru|saat|dakika|sayfa))(?: (?:ders|calisma|okuma|kitap))* hedef(?:im|liyorum)").matchEntire(t)?.let { m ->
            val ne = m.groupValues[2] + m.groupValues[3]
            val (tur, n) = when {
                "soru" in ne -> "soru" to Regex("\\d{1,4}").find(ne)?.value?.toInt()
                "sayfa" in ne -> "sayfa" to Regex("\\d{1,4}").find(ne)?.value?.toInt()
                else -> "calisma" to Zaman.sureBul(ne)?.div(60)
            }
            if (n == null || n == 0) return null
            kayit.sil("hedef") { it == tur }
            kayit.ekle("hedef", BigDecimal(n), tur)
            return "Tamam, günlük hedefin ${if (tur == "calisma") dk(n) + " çalışmak" else if (tur == "soru") "$n soru" else "$n sayfa okumak"}. Yaptıkça söyle, kalanı sayarım. \"Hedefimi akşam hatırlat\" dersen kalanı akşam bildiririm."
        }
        if (Regex("(?:gunluk )?hedef(?:im|lerim)(?: (?:ne|neler|neydi|ne kadar kaldi|kac kaldi))?|hedefime (?:ne kadar|kac \\w+) (?:var|kaldi)").matches(t)) {
            val l = kayit.hepsi().filter { it.tur == "hedef" }.ifEmpty { return "Günlük bir hedefin yok. \"Günlük hedefim 50 soru\" dersen sayarım." }
            return l.joinToString(" ") { k ->
                val n = k.miktar.toInt(); val yapilan = toplam(k.ne, bugun()..bugun())
                when (k.ne) { "calisma" -> "Çalışma hedefin ${dk(n)}, bugün ${if (yapilan == 0) "henüz yazmadın" else dk(yapilan) + " oldu"}."; "soru" -> "Soru hedefin $n, bugün $yapilan oldu."; else -> "Okuma hedefin $n sayfa, bugün $yapilan oldu." }
            }
        }
        if (Regex("(?:gunluk )?hedef(?:imi|lerimi) (?:sil|kaldir|iptal et)\\w*").matches(t)) { kayit.sil("hedef"); return "Hedeflerini sildim." }
        return null
    }

    private fun calisma(t: String): String? {
        Regex("(?:(?:bugun|dun|ben) )*(?:(\\w+?)(?:ye|ya|e|a)? )??((?:\\d{1,2} (?:bucuk )?saat|yarim saat|\\d{1,3} (?:dakika|dk))(?: \\d{1,2} dakika)?)(?: (?:boyunca|kadar))?(?: (?!ders)(\\w+?))?(?: ders)? calistim").matchEntire(t)?.let { m ->
            val n = Zaman.sureBul(m.groupValues[2])?.div(60)?.takeIf { it in 1..1080 } ?: return null
            val g = gun(t)
            kayit.ekle("calisma", BigDecimal(n), gun = g)
            return "Eline sağlık, yazdım! ${if (g == bugun()) "Bugün" else "Dün"} ${dk(toplam("calisma", g..g))}, bu hafta ${dk(toplam("calisma", kayit.ara("bu hafta", "bu hafta").second))} oldu.${hedefYaz("calisma", g)}"
        }
        if (!Regex("$ARA(?:toplam )?(?:kac saat|kac dakika|ne kadar) (?:ders )?calis(?:tim|misim)(?: $ZAMAN)?").matches(t)) return null
        val (ad, aralik) = kayit.ara(t, "bugun")
        val n = toplam("calisma", aralik)
        return if (n == 0) "$ad için yazdığım bir çalışma yok. \"2 saat ders çalıştım\" dersen sayarım." else "$ad ${dk(n)} çalıştın.${if (ad == "Bugün") hedefYaz("calisma", bugun()) else ""}"
    }

    private fun soru(t: String): String? {
        Regex("(?:(?:bugun|dun|ben) )*(?:(\\w+) )??(\\d{1,4}) (?:tane )?(?:(\\w+) )?(?:soru|test sorusu|problem)(?:su)? cozdum").matchEntire(t)?.let { m ->
            val n = m.groupValues[2].toInt().takeIf { it > 0 } ?: return null
            val ders = (m.groupValues[1] + m.groupValues[3]).replace(Regex("(?:ten|tan|den|dan)$"), "").takeIf { it.length > 2 && it !in setOf("tane", "daha") }.orEmpty()
            val g = gun(t)
            kayit.ekle("soru", BigDecimal(n), Karne.dersAdi(ders), g)
            return "Yazdım, eline sağlık! ${if (g == bugun()) "Bugün" else "Dün"} ${toplam("soru", g..g)} soru oldu.${hedefYaz("soru", g)}"
        }
        if (Regex("(?:ben )?(?:bu hafta |bu ay )?(?:en cok|en az) (?:hangi|ne) ders\\w*(?: soru)? (?:cozdum|cozmusum)").matches(t)) {
            val l = kayit.hepsi().filter { it.tur == "soru" && it.ne.isNotEmpty() && ("bu " !in t || it.gun in kayit.ara(t, "bugun").second) }.groupBy { it.ne }.map { (d, x) -> d to x.sumOf { it.miktar.toInt() } }.sortedBy { if ("en az" in t) it.second else -it.second }
            return if (l.isEmpty()) "Ders ders yazdığım soru yok. \"Matematikten 40 soru çözdüm\" dersen sayarım." else l.first().let { (d, n) -> "En ${if ("en az" in t) "az" else "çok"} $d: $n soru." } + if (l.size > 1) " Hepsi: ${l.joinToString { "${it.first} ${it.second}" }}." else ""
        }
        if (!Regex("$ARA(?:toplam )?kac soru coz(?:dum|musum)(?: $ZAMAN)?").matches(t)) return null
        val (ad, aralik) = kayit.ara(t, "bugun")
        val l = kayit.hepsi().filter { it.tur == "soru" && it.gun in aralik }
        if (l.isEmpty()) return "$ad için yazdığım soru yok. \"40 soru çözdüm\" dersen sayarım."
        val dersler = l.filter { it.ne.isNotEmpty() }.groupBy { it.ne }.map { (d, x) -> "$d ${x.sumOf { it.miktar.toInt() }}" }
        return "$ad ${l.sumOf { it.miktar.toInt() }} soru çözdün${if (dersler.isEmpty()) "" else ": ${dersler.joinToString()}"}.${if (ad == "Bugün") hedefYaz("soru", bugun()) else ""}"
    }

    private fun spor(t: String): String? {
        (Regex("(?:(?:bugun|dun|ben) )*(\\d{1,3}) dakika(?:lik)? (spor|antrenman|egzersiz|kosu|yuruyus|yuzme|basketbol|futbol|voleybol|bisiklet) (?:yaptim|oynadim|surdum)").matchEntire(t)?.let { it.groupValues[1] to it.groupValues[2] }
            ?: Regex("(?:(?:bugun|dun|ben) )*(spor|antrenman|egzersiz|kosu|yuruyus) yaptim (\\d{1,3}) dakika").matchEntire(t)?.let { it.groupValues[2] to it.groupValues[1] })?.let { (n, ne) ->
            if (n.toInt() == 0) return null
            val ad = when (ne) { "kosu" -> "dakika koşu"; "yuruyus" -> "dakika yürüyüş"; else -> "dakika spor" }
            val g = gun(t)
            kayit.ekle("spor", BigDecimal(n), ad, g)
            return "Helal olsun, yazdım! ${if (g == bugun()) "Bugün" else "Dün"} ${toplam("spor", g..g) { it.ne == ad }} $ad oldu."
        }
        Regex("(?:(?:bugun|dun|ben) )*(\\d{1,3}) dakika (kostum|yurudum|yuzdum)").matchEntire(t)?.let { m ->
            return spor("${if ("dun" in t) "dun " else ""}${m.groupValues[1]} dakika ${when (m.groupValues[2]) { "kostum" -> "kosu"; "yurudum" -> "yuruyus"; else -> "yuzme" }} yaptim")
        }
        if (Regex("$ARA(?:ne kadar|kac dakika|hangi) (?:spor|sporlari|antrenman|egzersiz) yaptim(?: $ZAMAN)?").matches(t)) {
            val (zaman, aralik) = kayit.ara(t, "bugun")
            val l = kayit.hepsi().filter { it.tur == "spor" && it.gun in aralik }.groupBy { it.ne }
            return if (l.isEmpty()) "$zaman yazdığım spor yok. \"30 dakika koştum\" dersen yazarım." else "$zaman ${l.entries.joinToString { (ne, x) -> "${x.sumOf { it.miktar.toInt() }} $ne" }} yazmışım."
        }
        Regex("(?:(?:bugun|dun|ben) )*(\\d{1,5}) (?:tane )?(sinav|mekik|barfiks|squat|adim|dakika kosu|dakika yuruyus|kilometre|km)(?: (?:cektim|yaptim|attim|yurudum|kostum))").matchEntire(t)?.let { m ->
            val (n, ne) = m.destructured
            // "3 sınav yaptım" okuldaki sınav olabilir; şınav "çekilir".
            if (ne == "sinav" && !t.endsWith("cektim") || n.toInt() == 0) return null
            val ad = SPOR.getValue(ne)
            val g = gun(t)
            kayit.ekle("spor", BigDecimal(n), ad, g)
            return "Helal olsun, yazdım! ${if (g == bugun()) "Bugün" else "Dün"} ${toplam("spor", g..g) { it.ne == ad }} $ad oldu."
        }
        val ne = Regex("${ARA}kac (?:tane )?(dakika spor yap|sinav cek|mekik cek|barfiks cek|squat yap|adim at|kilometre (?:kos|yuru)|km (?:kos|yuru))(?:tim|tum|dum|dim)(?: $ZAMAN)?").matchEntire(t)?.groupValues?.get(1) ?: return null
        val ad = if (ne.startsWith("dakika")) "dakika spor" else SPOR.getValue(ne.substringBefore(' '))
        val (zaman, aralik) = kayit.ara(t, "bugun")
        val n = toplam("spor", aralik) { it.ne == ad }
        return if (n == 0) "$zaman yazdığım $ad yok." else "$zaman $n $ad yazmışım."
    }

    /** "Küçük Prens'i bitirdim", "Küçük Prens kitabını okudum": adı özgün yazılışıyla saklanır. */
    private fun kitap(soz: String, t: String): String? {
        if (Regex("(?:ben |simdiye kadar |bu ay |bu yil )?(?:hangi kitaplari (?:okudum|bitirdim)|kac kitap (?:okudum|bitirdim)|(?:okudugum|bitirdigim) kitaplar(?:i)?(?: (?:ne|neler|say\\w*|soyle\\w*|goster\\w*))?)(?: (?:simdiye kadar|bu yil|bu ay))?").matches(t)) {
            val bas = when { "bu ay" in t -> bugun().withDayOfMonth(1); "bu yil" in t -> bugun().withDayOfYear(1); else -> LocalDate.MIN }
            val l = kayit.hepsi().filter { it.tur == "kitap" && it.gun >= bas }
            return if (l.isEmpty()) "Yazdığım biten kitap yok. \"Küçük Prens kitabını bitirdim\" gibi söyle." else "${l.size} kitap: ${l.takeLast(12).joinToString { it.ne }}."
        }
        if (Regex("(?:benim )?(?:en )?son (?:hangi |okudugum |bitirdigim )?kitab\\w*(?: (?:hangisi|ne|neydi|okudum|bitirdim))*").matches(t)) {
            val son = kayit.hepsi().lastOrNull { it.tur == "kitap" } ?: return "Yazdığım biten kitap yok. \"Küçük Prens kitabını bitirdim\" gibi söyle."
            return "En son ${son.ne} kitabını bitirdin."
        }
        // Soru sorarken kitap adı söylenmez: "bu yıl kaç kitabı bitirdim".
        if (Regex("\\b(?:hangi|kac|neden|nicin|ne zaman|mi|mu)\\b").containsMatchIn(t)) return null
        val m = Regex("^(?:(?:bugün|dün|ben|az önce)\\s+)*(.{2,60}?)\\s+(?:adlı\\s+|isimli\\s+)?(?:kitabını|romanını|kitabı|romanı)\\s+(?:okuyup\\s+)?(?:bitirdim|okudum)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim())
            ?: Regex("^(?:(?:bugün|dün|ben|az önce)\\s+)*(.{2,60}?)['’]\\p{L}{1,3}\\s+(?:okudum(?:\\s+bitirdim)?|okuyup\\s+bitirdim)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim()) ?: return null
        val ad = m.groupValues[1].trim('"', '“', '”', ' ').replaceFirstChar { it.titlecase(TR) }
        if (sade(ad) in setOf("bir", "bu", "o", "su", "yeni bir", "hangi", "ders", "matematik", "fizik")) return null
        if (kayit.hepsi().any { it.tur == "kitap" && sade(it.ne) == sade(ad) }) return "$ad zaten listende."
        kayit.ekle("kitap", BigDecimal.ONE, ad.take(60), gun(t))
        return "Tebrikler! $ad listene eklendi; ${kayit.hepsi().count { it.tur == "kitap" }} kitap oldu."
    }

    fun gunceYaz(soz: String): String? {
        val m = Regex("^\\s*(?:günlüğ(?:üme|e)|günlük)\\s+(?:şunu\\s+|bunu\\s+)?(?:yaz|ekle|not et|not al)[\\s:,.]+(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(soz) ?: return null
        val yazi = m.groupValues[1].replace(Regex("\\s+"), " ").trim()
        if (yazi.length < 2) return null
        if (yazi.length > Gunluk.EN_UZUN) return "Bu biraz uzun. En çok ${Gunluk.EN_UZUN} harf yazabiliyorum; ikiye bölüp söyler misin?"
        kayit.ekle("gunce", BigDecimal.ONE, yazi)
        return "Günlüğüne yazdım."
    }

    /** "Günlüğüme yaz: bugün maç yaptık", "günlüğümü oku", "dünkü günlüğüm". */
    private fun gunce(soz: String, t: String): String? {
        if (!Regex("\\bgunlu[gk]\\w*").containsMatchIn(t)) return null
        gunceYaz(soz)?.let { return it }
        if (Regex("gunlugume (?:yaz|ekle)\\w*|gunluk (?:tut\\w*|yaz)(?: (?:istiyorum|misin))?").matches(t)) return "\"Günlüğüme yaz\" deyip ardından ne yazacağımı söyle. Yalnız bu telefonda durur."
        if (Regex("(?:butun |tum )?gunlugumu (?:sil|temizle)\\w*").matches(t)) { kayit.sil("gunce"); return "Günlüğünü sildim." }
        if (!Regex("(?:(?:bugunku|dunku|bu haftaki) )?gunlu(?:gum|gumu|gumde|gume)(?: (?:oku\\w*|goster\\w*|ne var|neler var|ne yazdim|neler yazdim|ne yazmistim))?(?: (?:misin|bugun|dun))?|(?:bugun |dun )?gunlugume (?:ne|neler) yazdim").matches(t)) return null
        val hepsi = kayit.hepsi().filter { it.tur == "gunce" }
        val l = when { Regex("\\bdun").containsMatchIn(t) -> hepsi.filter { it.gun == bugun().minusDays(1) }; Regex("\\bbugun").containsMatchIn(t) -> hepsi.filter { it.gun == bugun() }; "hafta" in t -> hepsi.filter { it.gun in kayit.ara("bu hafta", "bu hafta").second }; else -> hepsi.takeLast(7) }
        if (l.isEmpty()) return if (hepsi.isEmpty()) "Günlüğün boş. \"Günlüğüme yaz: bugün maç yaptık\" gibi söyle." else "O gün için bir şey yazmamışsın."
        return l.groupBy { it.gun }.entries.joinToString("\n") { (g, x) -> "${kayit.gunAdi(g).replaceFirstChar { it.titlecase(TR) }}: ${x.joinToString(" ") { k -> k.ne.trimEnd('.') + "." }}" }
    }

    internal companion object {
        internal const val HEDEF_KALAN = "Hedefine: "
        const val ZAMAN = "(?:bugun|dun|bu hafta|bu ay|gecen ay|toplam(?:da)?)"
        const val ARA = "(?:ben )?(?:$ZAMAN )?"
        val SPOR = mapOf("sinav" to "şınav", "mekik" to "mekik", "barfiks" to "barfiks", "squat" to "squat", "adim" to "adım", "dakika kosu" to "dakika koşu", "dakika yuruyus" to "dakika yürüyüş", "kilometre" to "kilometre", "km" to "kilometre")
    }
}
