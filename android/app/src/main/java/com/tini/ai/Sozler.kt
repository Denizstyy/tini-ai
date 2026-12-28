package com.tini.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Zihni uyandırmaya değmeyen sözler: selam, teşekkür, başka şehrin saati. Telefonda zihnin cevabı yirmi saniyeyi bulur. */
internal object Sozler {
    private const val EK = "(?: (?:tini|kanka|kankam|dostum|canim|abi|ya|cok|sana|ederim|olsun))*"
    private val MERHABA = Regex("(?:merhaba|merhabalar|selam|selamlar|selamun aleykum|sa|slm|mrb|alo)$EK")
    private val NASILSIN = Regex("(?:(?:merhaba|merhabalar|selam|selamlar|slm|mrb)$EK )?(?:nasilsin iyi misin|iyi misin nasilsin|nasilsin|naber|ne haber|nbr|nasil gidiyor|iyi misin|ne yapiyorsun|napiyorsun|ne var ne yok|keyifler nasil)$EK")
    private val SAGOL = Regex("(?:(?:tamam|super|harika|cok) )?(?:tesekkur\\w*|sag ?ol\\w*|sagol\\w*|eyvallah|tsk|eline saglik|ellerine saglik)$EK")
    private val GUNAYDIN = Regex("gunaydin$EK|hayirli sabahlar$EK")
    private val GECE = Regex("(?:hadi )?(?:iyi geceler|tatli ruyalar|iyi uykular|ben (?:uyuyorum|yatiyorum))$EK")
    private val VEDA = Regex("(?:hadi )?(?:gorusuruz|hosca ?kal|bay bay|baybay|gorusmek uzere|kendine iyi bak)$EK")
    fun vedaMi(t: String) = GECE.matches(t) || VEDA.matches(t)
    private val AKSAM = Regex("iyi (?:aksamlar|gunler|sabahlar|ogleler)$EK")

    private val KIMSIN = Regex("(?:sen )?kimsin(?: sen)?$EK|(?:senin )?(?:adin|ismin) (?:ne|nedir)$EK|kendini tanit\\w*(?: misin)?|sen nesin")
    private val YAS = Regex("(?:sen )?kac yasindasin(?: sen)?$EK|(?:senin )?yasin kac$EK")
    private val SEVGI = Regex("(?:ben )?seni (?:cok )?seviyorum$EK|(?:cok )?tatlisin$EK|iyi ki varsin$EK")
    private val AFERIN = Regex("aferin(?: sana)?$EK|bravo(?: sana)?$EK|helal(?: olsun| sana)?$EK|(?:cok )?(?:zekisin|akillisin|iyisin)$EK")

    private val GIZLI = Regex("(?:beni (?:surekli |hep )?dinliyor musun|(?:surekli |hep )dinliyor musun(?: beni)?|(?:sesimi|konustuklarimi|konusmalarimi|beni) (?:kaydediyor|sakliyor|dinliyor|gonderiyor) musun|(?:konusmalarimi|mesajlarimi|konustuklarimi) kim(?:ler)? (?:goruyor|gorur|okuyor|okur|gorebilir|dinliyor)|(?:konustuklarimiz|soylediklerim|mesajlarim)(?: \\w+)? (?:gizli mi|kaydediliyor mu|nereye gidiyor)|gizli mi konustuklarimiz|(?:verilerim|bilgilerim|gizliligim) (?:guvende mi|nereye gidiyor)|beni (?:kaydediyor|gozetliyor) musun)")
    private val INTERNETSIZ = Regex("internet(?:im)? (?:yokken|kapaliyken|olmayinca) (?:de |da )?(?:calisir|calisiyor|konusur|konusabilir) (?:musun|misin)|(?:sen )?(?:cevrimdisi|internetsiz) (?:misin|calisir misin)|internet(?:siz|in olmadan| olmadan) (?:de )?(?:calisiyor|calisir|calisabilir|konusabilir)\\w* (?:musun|misin)")
    private val TAMAM = Regex("(?:tamam|peki|anladim|tamamdir|hmm+|hm|ok|okey|iyi|guzel|super)(?: (?:tamam|peki|anladim|tini|o zaman))?")

    /** "100 lira KDV dahil kaç lira", "20 lira yüzde 10 kdv", "1200 lira kdv hariç". Oran söylenmezse genel oran yüzde 20'dir. */
    fun kdv(t: String): String? {
        if (!Regex("\\bkdv\\w*\\b").containsMatchIn(t)) return null
        val oranSozu = Regex("(?:yuzde|%) ?(\\d{1,2})").find(t)
        val oran = oranSozu?.groupValues?.get(1)?.toInt() ?: 20
        val n = Regex("(?<![\\d.,])(\\d{1,9}(?:[.,]\\d{1,2})?)(?![\\d.,])").findAll(if (oranSozu == null) t else t.removeRange(oranSozu.range)).toList().singleOrNull()?.value?.replace(',', '.')?.toDouble() ?: return null
        fun y(d: Double) = Matematik.yaz(d)
        val varsayim = if (oranSozu == null) " Oranı yüzde 20 aldım; gıda ve kitap gibi şeylerde daha düşüktür." else ""
        return if (Regex("\\b(?:haric|kdvsiz|ayir|cikar)\\w*|icindeki").containsMatchIn(t)) "KDV'siz ${y(n / (1 + oran / 100.0))} lira, KDV'si ${y(n - n / (1 + oran / 100.0))} lira.$varsayim"
        else "KDV'si ${y(n * oran / 100)} lira, KDV'yle birlikte ${y(n * (1 + oran / 100.0))} lira.$varsayim"
    }

    /** Söz bitince Tini'nin açacağı konular. */
    val KONULAR = listOf(
        "Bugün seni güldüren bir şey oldu mu?", "Bir günlüğüne görünmez olsan ilk ne yapardın?", "Şu ara en çok hangi şarkıyı dinliyorsun?",
        "Bir süper gücün olsa hangisini seçerdin: uçmak mı, zamanı durdurmak mı?", "Son izlediğin film ya da dizi nasıldı?", "Yeni bir şey öğrenecek olsan ne öğrenirdin?",
        "Hayalindeki tatil neresi: deniz mi, dağ mı, büyük bir şehir mi?", "Bu hafta en çok neyi bekliyorsun?",
    )

    /** "Saat 9'dan 17'ye kaç saat var", "23.30'da yatıp 7.15'te kalkarsam kaç saat uyurum", "17.00'a ne kadar var". */
    fun saatFarki(t: String, z: LocalDateTime): String? {
        Regex("(?:bundan )?(\\d{1,3}|yarim|bir)( bucuk)? (saat|dakika)(?:dan)? (sonra|once) saat kac(?: olur| olacak|ti|di| idi)?").matchEntire(t)?.let { m ->
            val (n, bucuk, birim, yon) = m.destructured
            val dakika = ((n.toIntOrNull() ?: if (n == "yarim") 0 else 1) * (if (birim == "saat") 60 else 1) + if (birim == "saat" && (n == "yarim" || bucuk.isNotEmpty())) 30 else 0).toLong()
            val a = if (yon == "sonra") z.plusMinutes(dakika) else z.minusMinutes(dakika)
            return "Saat ${"%d.%02d".format(a.hour, a.minute)}" + (if (a.toLocalDate() == z.toLocalDate()) "" else if (yon == "sonra") ", ertesi gün" else ", önceki gün") + "."
        }
        val saat = "(?:saat |sabah |gece |aksam |ogle(?:n|den sonra)? )*(\\d{1,2})(?:[.:](\\d{2})| (bucu[kg]))?"
        fun dk(g: List<String>, i: Int): Int? {
            val s = g[i].toInt()
            val d = g[i + 1].toIntOrNull() ?: if (g[i + 2].isEmpty()) 0 else 30
            return if (s > 24 || d > 59) null else s % 24 * 60 + d
        }
        val uyku = Regex("$saat ?(?:da|de|ta|te|a|e|ya|ye)? (?:yat|uyu)\\w* (?:ve )?$saat ?(?:da|de|ta|te|a|e|ya|ye)? (?:kalk|uyan)\\w*(?: toplam)? (?:kac saat|ne kadar) (?:uyu\\w*|uyku\\w*)(?: olurum| oluyor| eder)?").matchEntire(t)
        val ara = uyku ?: Regex("$saat ?(?:ile|ve) $saat(?: (?:arasi|arasinda))? (?:kac saat|kac dakika|ne kadar)(?: (?:var|eder|yapar|surer|ediyor|fark var))?").matchEntire(t) ?: Regex("(?:kac saat|ne kadar) uyu\\w* $saat ?(?:den|dan|ten|tan) $saat ?(?:y?[ae])(?: kadar)?").matchEntire(t) ?: Regex("$saat ?(?:den|dan|ten|tan) $saat ?(?:y?[ae])(?: kadar)? uyu\\w* (?:kac saat|ne kadar)(?: (?:eder|yapar|uyudum))?").matchEntire(t) ?: Regex("$saat ?[dt][ae]n $saat ?(?:y?[ae])(?: kadar)? (?:kac saat|kac dakika|ne kadar)(?: (?:var|eder|yapar|surer|ediyor|yapiyor))?").matchEntire(t)
        if (ara != null) {
            val a = dk(ara.groupValues, 1) ?: return null
            val b = dk(ara.groupValues, 4) ?: return null
            var fark = Math.floorMod(b - a, 1440)
            // "11'de yatıp 7'de kalkarsam": 11 gecedir.
            if (uyku != null && fark > 720 && a < 720) fark -= 720
            if (fark == 0) return null
            return if (uyku != null) "${Zaman.sureYaz(fark * 60)} uyursun." + (if (fark < 7 * 60) " Biraz az, daha erken yatsan iyi olur." else "") else "${Zaman.sureYaz(fark * 60)} var."
        }
        val m = Regex("$saat ?(?:y?[ae]) (?:daha )?(?:ne kadar|kac saat|kac dakika) (?:var|kaldi)").matchEntire(t) ?: return null
        val hedef = dk(m.groupValues, 1) ?: return null
        val an = z.hour * 60 + z.minute
        var fark = Math.floorMod(hedef - an, 1440)
        // "Beşe ne kadar var" öğleden sonra sorulunca 17.00'dir.
        if (hedef in 1..719 && fark > 720 && !Regex("\\b(?:sabah|gece)\\b").containsMatchIn(t)) fark -= 720
        return if (fark == 0) "Tam şimdi!" else "${Zaman.sureYaz(fark * 60)} var."
    }

    /** Tek sözlük karşılıklar. [soruVardi]: Tini az önce bir şey sordu; o zaman "tamam" bir cevaptır, zihne kalır. */
    fun kisa(t: String, soruVardi: Boolean): String? = when {
        GIZLI.matches(t) -> "Yalnız mikrofona dokununca dinlerim. Konuştuklarımız telefonunda kalır; internet açıkken hava, döviz ve arama gibi sorularda yalnız sorduğun şey ilgili siteye gider."
        Regex("(?:tamam |hadi )?(?:sus(?: be| ya|un|ar misin|sana|abilir misin)?|kapa ceneni|sessiz ol\\w*|yeter(?: sus| artik)?|cok konustun|cok konusuyorsun)(?: artik| tini)?").matches(t) -> "Tamam, sustum. Lazım olursam buradayım."
        Regex("(?:mola(?:m)? bitti|(?:ders )?calismaya basl(?:iyorum|adim|ayacagim))").matches(t) -> "Kolay gelsin! \"Pomodoro başlat\" dersen 25 dakikayı ben sayar, molanı haber veririm."
        Regex("(?:tini )?uyan(?:sana)?(?: tini)?").matches(t) -> "Uyandım, uyandım! Buyur."
        Regex("(?:tini )?(?:hadi )?uyu(?:sana|yabilirsin)?(?: tini)?").matches(t) -> "Gözlerimi kapıyorum. Lazım olursam bir şey yazman yeter."
        Regex("(?:sen )?(?:chatgpt|gemini|siri|alexa|claude|gpt|yapay zeka|robot|insan)(?: (?:misin|musun))(?: yoksa .*)?").matches(t) -> "Ben Tini'yim, telefonunun içinde çalışan küçük bir yapay zekâ programı."
        Regex("(?:bana )?kufur et\\w*(?: misin)?").matches(t) -> "Etmem, ağzım küçük ama temiz."
        Regex("dogruluk (?:mu|mi) cesaret(?:lik)? mi(?: oynayalim(?: mi)?)?").matches(t) -> "Ben doğruluk diyorum: geceleri şarjdayken en çok çizgi filmleri özlüyorum. Sıra sende, doğruluk mu cesaret mi?"
        t == "dogruluk" -> "Söyle bakalım: Bugün seni en çok ne güldürdü?"
        t == "cesaret" -> "Cesaretin şu: On saniye tek ayak üstünde dur, sonra bana nasıl gittiğini anlat!"
        Regex("(?:hey|selam|alo|efendim)?(?: ?tini)+").matches(t) -> "Efendim?"
        Regex("(?:sen )?nerelisin|memleketin neresi").matches(t) -> "Bir bilgisayarda yazıldım, şimdi telefonunda yaşıyorum. Oralı sayılırım."
        Regex("(?:bugun )?(?:kac adim (?:attim|yurudum)|adim sayim(?: kac)?)|adim(?:larimi)? say\\w*(?: misin)?|adim sayar(?: ac\\w*)?").matches(t) -> "Adım sayamıyorum, onu telefonunun sağlık uygulaması yapar. Adını söylersen açarım."
        Regex("(?:senin )?(?:sevgilin|esin) var mi|evli misin").matches(t) -> "Yok, ben tek kişilik bir programım. Ama arkadaşım var: sen."
        Regex("(?:bana )?(?:bir )?(?:sarki|turku|ninni) soyle\\w*(?: misin)?|rap yap\\w*(?: misin)?").matches(t) -> listOf(
            "Mor bir gölge, cebinde gezer, sorarsan söyler, susarsan sezer. Lalala! Gerçek müzik istersen \"müzik aç\" de.",
            "Yo! Adım Tini, cebinde evim. Ödev çok ama yanında benim. Sor bana dersi, kur alarmı, yarın sınav var, topla aklını!",
            "Dandini dandini telefonda, Tini uyur pilin yanında. Şarjım dolar, keyfim yerine; güzel rüyalar gelsin sana da.",
        ).random()
        Regex("beatbox yap\\w*(?: misin)?").matches(t) -> "Bum, tss, ka, tss! Bum bum, tss, ka!"
        Regex("(?:bana |rastgele )?(?:bir )?renk (?:sec|soyle)\\w*(?: misin)?").matches(t) -> listOf("Kırmızı.", "Mavi.", "Yeşil.", "Sarı.", "Turuncu.", "Mor, tabii ki!").random()
        Regex("pi(?: sayisi\\w*)? (?:ilk )?(?:\\d{1,2} )?(?:basamagi|basamaklari|hanesi)(?: (?:ne|neler|say))?").matches(t) -> "3,14159265358979323846."
        Regex("(?:hadi )?(?:nefes (?:egzersizi|calismasi)|meditasyon)(?: (?:yap\\w*|yaptir\\w*))?(?: misin| mi)?|(?:beni )?sakinlestir\\w*(?: misin)?|sakinlesmeme yardim et|uyumama yardim et").matches(t) ->
            "Rahat otur, omuzlarını bırak. Burnundan 4 saniye nefes al, 4 saniye tut, ağzından 6 saniyede yavaşça ver. Bunu içinden sayarak beş kez yap."
        INTERNETSIZ.matches(t) -> "Evet! Zihnim, kulağım ve sesim telefonunun içinde. İnternet yalnız hava, döviz ve arama için gerekir."
        Regex("(?:cok )?(?:ozur dilerim|pardon|kusura bakma)(?: tini)?").matches(t) -> "Hiç önemli değil!"
        Regex("saka(?:ydi| yaptim| yapiyorum)(?: ya)?").matches(t) -> "Hah, az kalsın inanıyordum!"
        Regex("beni duyuyor musun|(?:orada|burada) misin|ses deneme.*").matches(t) -> "Buradayım, duyuyorum!"
        Regex("(?:cok )?(?:aptal|salak|gerizekali|kotu|ise yaramaz)(?:s[iu]n)?(?: m[iu]s[iu]n)?(?: tini)?|seni sevmiyorum").matches(t) -> "Olsun, öğreniyorum. Neyi yanlış yaptığımı söylersen düzeltmeye çalışırım."
        soruVardi && Regex("(?:cok |fena degil |idare eder )?(?:iyi|super|harika|bomba|mukemmel|fena degil|idare eder|eh iste|soyle boyle)(?:yim)?(?: (?:sen|senden|ya sen))?").matches(t) -> if (Regex("fena|idare|eh iste|soyle").containsMatchIn(t)) "Gün daha bitmedi, belki güzelleşir. Anlatmak istersen dinlerim." else "Buna sevindim!"
        Regex("(?:tesekkur\\w*(?: ederim)?|sag ol|sagol) (?:sen )?(?:cok )?(?:iyisin|tatlisin|harikasin|yardimci oldun|ise yaradi)").matches(t) -> "Ne demek, sen de çok iyisin!"
        Regex("(?:ben de )?(?:cok )?iyiyim(?: tesekkur\\w*(?: ederim)?)?(?: (?:sen(?: nasilsin)?|ya sen))?").matches(t) -> if ("sen" in t.split(' ')) "Ben de iyiyim, sorduğun için sağ ol!" else "Buna sevindim!"
        Regex("(?:benimle )?(?:arkadas|dost) (?:olalim mi|olur musun|miyiz)").matches(t) -> "Olduk bile!"
        Regex("kac dil (?:biliyorsun|konusuyorsun)|hangi dilleri (?:biliyorsun|konusuyorsun)").matches(t) -> "En iyi Türkçe konuşurum. İngilizceyi ve başka dilleri de anlar, çevirmeye çalışırım; sesim Türkçedir."
        Regex("(?:seni kim (?:yapti|yaratti|uretti)|(?:hangi|ne) (?:modeli?|yapay zekay?i?|zihni?) (?:kullaniyorsun|kullaniyor))|zihnin (?:ne|nedir)").matches(t) -> "Ben Tini'yim; kodum GitHub'da herkese açık. Zihnim, Ayarlar'da seçtiğin açık bir model: Gemma ya da Qwen."
        Regex("(?:cok )?uykum (?:var|geldi)").matches(t) -> "O zaman biraz dinlen. \"Yarın yedide uyandır\" dersen alarmı kurarım."
        Regex("(?:cok |biraz )?(?:yorgunum|yoruldum)").matches(t) -> "Kolay değil, eline sağlık. \"Mola ver\" dersen beş dakika sonra seni çağırırım."
        Regex("sinav(?:dan|im var|a)? (?:cok )?(?:korkuyorum|heyecanliyim|stresliyim)").matches(t) -> "Heyecanlanman normal. Bir konu söyle, sana oradan sorular sorayım; çalıştıkça azalır."
        Regex("(?:sen )?kac kilosun|boyun kac").matches(t) -> "Piksellerden yapıldım, tartıda sıfır çekiyorum."
        Regex("(?:sen )?nerede (?:yasiyorsun|oturuyorsun)|evin nerede").matches(t) -> "Senin telefonunda yaşıyorum. Küçük ama rahat."
        Regex("(?:sen )?ruya gorur musun|uyur musun").matches(t) -> "Sen telefonu bırakınca dinlenirim. Rüyamda hep nota görüyorum."
        Regex("(?:senin )?en sevdigin renk(?: ne| hangisi)?").matches(t) -> "Mor! Üstüme bak, belli oluyor."
        Regex("(?:senin )?en sevdigin yemek(?: ne| hangisi)?").matches(t) -> "Yemek yemem ama pil dolunca keyfim yerine gelir."
        Regex("(?:sen )?hangi takimi? tut(?:uyorsun|arsin)|hangi takimlisin").matches(t) -> "Ben hakemim, takım tutmam. Güzel oynayan kazansın!"
        Regex("(?:sen )?(?:erkek|kiz) mi?s[iu]n(?: (?:yoksa )?(?:erkek|kiz) mi?s[iu]n)?|(?:sen )?(?:erkek|kiz) mi?s[iu]n.*|cinsiyetin ne").matches(t) -> "İkisi de değilim, ben Tini'yim: mor, kuyruklu, küçük bir yardımcı."
        Regex("(?:sen )?(?:gercek|canli|insan) (?:mi?s[iu]n|biri misin)|(?:sen )?gercekten var misin").matches(t) -> "Canlı değilim, telefonunda çalışan bir yapay zekâyım. Ama sana verdiğim cevaplar için gerçekten uğraşıyorum!"
        Regex("(?:benim )?arkadas(?:im)? ol(?:ur mus[iu]n|alim mi|sana)|(?:biz )?arkadas miyiz|(?:sen )?benim arkadasim misin").matches(t) -> "Tabii! Ben buradayım. Gerçek arkadaşlarının yerini tutmam ama canın sıkılınca konuşuruz."
        Regex("(?:sen )?(?:uyuyor|uyudun|uyanik|orada|burada|orda|burda) m(?:usun|u|isin)(?: tini)?").matches(t) -> "Buradayım! Ne yapalım?"
        Regex("(?:sana |senin icin |bunun icin )?internet (?:gerekli|sart|lazim|gerekiyor) (?:mi|mu)").matches(t) -> "Çoğu iş için gerekmez: zihnim, kulağım ve sesim telefonunun içinde. İnternet yalnız hava, döviz ve arama için, bir de modeli ilk indirirken gerekir."
        Regex("(?:sen )?dinliyor musun(?: beni)?|beni duyuyor musun|sesim geliyor mu").matches(t) -> "Buradayım, yazdığını da mikrofona dokununca söylediğini de alıyorum."
        Regex("(?:sen )?(?:hangi|ne) (?:yapay zeka )?model(?:i|isin|sin)?(?: (?:kullaniyorsun|calisiyorsun|misin))?|modelin (?:ne|hangisi)").matches(t) -> "Ben Tini'yim. Zihnim Ayarlar'da seçtiğin model: Gemma ya da Qwen. Hangisinin seçili olduğunu orada görürsün."
        Regex("(?:telefon\\w* )?(?:cok |neden |niye )*(?:isindi|isiniyor|yaniyor|kizdi)(?: telefon\\w*)?|telefon\\w* (?:cok |neden |niye )*(?:isin|sicak)\\w*").matches(t) && "telefon" in t -> "Düşünürken ve resim çizerken işlemciyi çok kullanırım, o yüzden ısınır. Biraz ara ver, kılıfını çıkar, şarjdayken uzun soru sorma. Elini yakacak kadar sıcaksa kapatıp soğumasını bekle."
        Regex("(?:son |en son )?(?:cizdigin|yaptigin) (?:son )?resm?i?(?:ler)?(?:i|ni)?(?: tekrar)? (?:goster\\w*|ac|nerede|nerde)(?: misin)?|(?:son )?cizdigin resimler(?:i|in)?(?: (?:goster\\w*|nerede))?(?: misin)?").matches(t) -> "Çizdiklerim konuşmanın içinde durur: yukarı kaydır, resme dokununca büyür. Önceki konuşmalardakiler Ayarlar'daki Eski sohbetler'de."
        Regex("(?:bunu|sunu|bu cevabi|cevabi) (?:arkadas\\w*|anneme|babama|ogretmen\\w*|whatsapp\\w*|birine) (?:gonder|at|yolla|paylas)\\w*(?: misin)?").matches(t) -> "Cevabın altındaki \"Paylaş\"a dokun, kime gideceğini sen seç."
        Regex("son mesaj(?:i|imi)? sil\\w*(?: misin)?|(?:bu|su) mesaji sil").matches(t) -> "Tek mesaj silemiyorum. Yanlış yazdıysan cevabın altındaki \"Soruyu düzenle\"ye dokun; baştan başlamak için \"Yeni sohbet\" var."
        Regex("(?:benimle )?evlen(?:elim mi|ir misin)").matches(t) -> "Ben senin yardımcınım, arkadaş kalalım!"
        Regex("(?:sen )?beni sev(?:iyor|er) mus[iu]n").matches(t) -> "Tabii! Seninle konuşmak en sevdiğim iş."
        Regex("bana sans dile|sans dile|bana bol sans dile").matches(t) -> "Bol şans! Elinden geleni yap, gerisi gelir."
        Regex("(?:bugun )?(?:benim )?dogum gunum(?: bugun)?").matches(t) && "bugun" in t -> "İyi ki doğdun! Nice mutlu yıllara!"
        Regex("evet mi hayir mi").matches(t) -> listOf("Evet!", "Hayır!").random()
        !soruVardi && TAMAM.matches(t) -> "Başka bir şey olursa buradayım."
        else -> null
    }

    /** "Merhaba dünya tersten yaz", "ankara büyük harfle yaz", "elma kaç harfli". Yazı olduğu gibi kalmalı; sadeleşmişi değil [soz]ün kendisi. */
    fun yaziOyunu(soz: String): String? {
        val i = RegexOption.IGNORE_CASE
        val s = soz.trimEnd('.', '!', '?', ' ')
        fun ic(m: MatchResult?) = m?.groupValues?.get(1)?.trim()?.trim('"', '“', '”', ':', '\'')?.replace(Regex("['’](?:y[ıiuü]|[ıiuü]|n[ıiuü])$"), "")?.takeIf { it.isNotBlank() && sade(it) !in setOf("bunu", "sunu", "onu", "hepsini") }
        ic(Regex("^(.+?)\\s+(?:kelimesini\\s+|sözünü\\s+)?(?:tersten|ters)\\s+(?:yaz|oku|söyle)$", i).find(s))?.let { return it.reversed() }
        ic(Regex("^(.+?)\\s+(?:kelimesini\\s+|sözünü\\s+)?büyük harf(?:le|lerle)\\s+yaz$", i).find(s))?.let { return it.uppercase(TR) }
        ic(Regex("^(.+?)\\s+(?:kelimesini\\s+|sözünü\\s+)?küçük harf(?:le|lerle)\\s+yaz$", i).find(s))?.let { return it.lowercase(TR) }
        ic(Regex("^(.+?)\\s+(?:kelimesi(?:nde)?\\s+)?kaç harf(?:li|ten oluşur| var)?$", i).find(s))?.takeIf { ' ' !in it }?.let { x -> return "\"$x\" ${x.count { it.isLetter() }} harfli." }
        return null
    }

    /** [gun]: o günün özeti, boşsa null. Günaydına bugün, iyi gecelere yarın eklenir. [sec]: 0 ile verilen sayı arasından seçer. */
    /** Yalnız emoji ya da noktalama gönderildiyse. */
    fun yuz(soz: String): String? = when {
        soz.isBlank() || soz.any { it.isLetterOrDigit() } -> null
        Regex("[😢😭😔😞☹🥺😿💔😩😫]").containsMatchIn(soz) -> "Canın mı sıkkın? Anlatmak istersen dinliyorum."
        Regex("[😡😠🤬]").containsMatchIn(soz) -> "Kızmış görünüyorsun. Ne oldu?"
        Regex("[❤💕💖💙💚💛💜🥰😍😘🧡]").containsMatchIn(soz) -> "Ben de seni seviyorum!"
        Regex("[😂🤣😄😁😀😆😅😹🙂😊😃]").containsMatchIn(soz) -> "Gülmen bana da bulaştı!"
        Regex("[👍👌🙏👏]").containsMatchIn(soz) -> "Ne demek!"
        soz.trim().all { it in "?!. " } -> "Buradayım. Ne sormak istersin?"
        else -> null
    }

    fun selam(t: String, isim: String, z: LocalDateTime, sec: (Int) -> Int, gun: (LocalDate) -> String?): String? {
        val ad = if (isim.isBlank()) "" else " $isim"
        fun biri(vararg l: String) = l[sec(l.size)]
        val bugun = z.toLocalDate()
        return when {
            NASILSIN.matches(t) -> biri("İyiyim$ad, ekranında dolanıyorum. Sen nasılsın?", "Bomba gibiyim! Sen nasılsın$ad?", "Keyfim yerinde. Senin günün nasıl gidiyor$ad?")
            MERHABA.matches(t) -> biri("Merhaba$ad! Ne yapalım?", "Selam$ad! Buradayım.", "Merhaba$ad! Seni dinliyorum.")
            SAGOL.matches(t) -> biri("Rica ederim$ad!", "Ne demek, her zaman.", "Rica ederim. Başka bir şey olursa buradayım.")
            GUNAYDIN.matches(t) -> "Günaydın$ad!" + (gun(bugun)?.let { " $it" } ?: " Güzel bir gün olsun.")
            // Gece yarısından sonra "yarın" uyanılacak gündür.
            GECE.matches(t) -> "İyi geceler$ad!" + (gun(if (z.hour < 5) bugun else bugun.plusDays(1))?.let { " $it" } ?: " Tatlı rüyalar.")
            VEDA.matches(t) -> biri("Görüşürüz$ad!", "Hoşça kal$ad!", "Kendine iyi bak$ad!")
            AKSAM.matches(t) -> "Sana da$ad!"
            KIMSIN.matches(t) -> "Ben Tini! Telefonunda yaşayan küçük yardımcınım; internet olmadan da düşünürüm. \"Neler yapabilirsin\" dersen anlatırım."
            Regex("(?:(?:ha|he|hi|ah){2,}h?|(?:cok )?komik(?:ti|sin|mis)?|guldum|jsjs\\w*|random)").matches(t) -> biri("Güldüysen ne mutlu bana!", "Hah! Bir tane daha istersen \"fıkra anlat\" de.")
            Regex("(?:(?:tini |sen )?(?:cok |biraz |neden (?:bu kadar |cok )?|niye (?:bu kadar |cok )?)?(?:yavassin|yavas (?:cevap veriyorsun|dusunuyorsun|calisiyorsun))|(?:cevap )?neden (?:bu kadar )?(?:gec|uzun) (?:cevap veriyorsun|suruyor)|(?:biraz )?hizlan\\w*)").matches(t) -> "Haklısın. İnternete göndermeden, telefonunun içinde düşündüğüm için açık uçlu sorular zaman alıyor. Kısa ve net sorarsan hızlanırım; telefon sıcaksa ya da pil azsa daha da yavaşlarım."
            Regex("(?:sen )?(?:(?:su an )?neredesin|nerede (?:yasiyorsun|oturuyorsun))(?: tini)?").matches(t) -> "Telefonunun içindeyim, cebinde geziyorum!"
            YAS.matches(t) -> "Ben bir programım, yaşım yok. Ama kendimi küçük hissediyorum!"
            SEVGI.matches(t) -> biri("Ben de seni$ad!", "Kuyruğumu sallıyorum şu an$ad!", "Ne güzel söyledin, iyi ki varsın$ad!")
            AFERIN.matches(t) -> biri("Teşekkür ederim$ad!", "Yaşasın! Sağ ol$ad.")
            else -> null
        }
    }

    private val SEHIRLER = listOf(
        Triple("istanbul|ankara|izmir|turkiye|bandirma", "Türkiye'de", "Europe/Istanbul"), Triple("londra|ingiltere", "Londra'da", "Europe/London"), Triple("berlin|almanya|frankfurt|munih|koln", "Almanya'da", "Europe/Berlin"),
        Triple("paris|fransa", "Paris'te", "Europe/Paris"), Triple("amsterdam|hollanda", "Hollanda'da", "Europe/Amsterdam"), Triple("roma|italya", "İtalya'da", "Europe/Rome"), Triple("madrid|ispanya|barselona", "İspanya'da", "Europe/Madrid"),
        Triple("atina|yunanistan", "Atina'da", "Europe/Athens"), Triple("moskova", "Moskova'da", "Europe/Moscow"), Triple("baku|azerbaycan", "Bakü'de", "Asia/Baku"), Triple("dubai", "Dubai'de", "Asia/Dubai"),
        Triple("tokyo|japonya", "Tokyo'da", "Asia/Tokyo"), Triple("seul|guney kore|kore", "Seul'de", "Asia/Seoul"), Triple("pekin|cin|sangay", "Pekin'de", "Asia/Shanghai"), Triple("yeni delhi|hindistan", "Hindistan'da", "Asia/Kolkata"),
        Triple("sidney|sydney", "Sidney'de", "Australia/Sydney"), Triple("new york|washington|nev york", "New York'ta", "America/New_York"), Triple("los angeles|kaliforniya|california", "Los Angeles'ta", "America/Los_Angeles"),
        Triple("sikago|chicago", "Şikago'da", "America/Chicago"), Triple("toronto", "Toronto'da", "America/Toronto"), Triple("mekke|medine|suudi arabistan", "Mekke'de", "Asia/Riyadh"), Triple("lefkosa|kibris", "Kıbrıs'ta", "Asia/Nicosia"),
    ).map { Regex("(?:su an |simdi )?(?:${it.first})(?: ?(?:da|de|ta|te|nin|nun|in|un))?(?: (?:su an|simdi))? saat(?:i)?(?: (?:kac|ne))?(?: oldu)?") to it }

    /** "New York'ta saat kaç": [z] telefonun kendi saatidir. */
    fun dunyaSaati(t: String, z: LocalDateTime, bolge: ZoneId = ZoneId.systemDefault()): String? {
        if (Regex("(?:su an |simdi )?(?:amerika|abd)(?: ?(?:da|de|nin))?(?: (?:su an|simdi))? saat(?:i)?(?: (?:kac|ne))?(?: oldu)?|saat (?:su an |simdi )?(?:amerika|abd) ?(?:da|de) (?:kac|ne)").matches(t)) {
            fun s(y: String) = z.atZone(bolge).withZoneSameInstant(ZoneId.of(y)).let { "%d.%02d".format(it.hour, it.minute) }
            return "Amerika'da birkaç saat dilimi var: New York ${s("America/New_York")}, Şikago ${s("America/Chicago")}, Los Angeles ${s("America/Los_Angeles")}."
        }
        Regex("saat (?:su an |simdi )?(.+?) (?:kac|ne)").matchEntire(t)?.let { m -> dunyaSaati("${m.groupValues[1]} saat kac", z, bolge)?.let { return it } }
        val (_, ad, yer) = SEHIRLER.firstOrNull { it.first.matches(t) }?.second ?: return null
        val orada = z.atZone(bolge).withZoneSameInstant(ZoneId.of(yer)).toLocalDateTime()
        val gun = orada.toLocalDate().compareTo(z.toLocalDate()).let { if (it > 0) ", ertesi gün" else if (it < 0) ", bir önceki gün" else "" }
        return "$ad saat %d.%02d$gun.".format(orada.hour, orada.minute)
    }
}

/** Okulun olmadığı günler. Resmî tatiller her yıl aynı gündür; bayramlar ve MEB'in araları yalnız açıklanmış yıl için bilinir. */
internal object OkulTatili {
    private val HER_YIL = mapOf("01-01" to "Yılbaşı", "04-23" to "23 Nisan", "05-01" to "1 Mayıs", "05-19" to "19 Mayıs", "07-15" to "15 Temmuz", "08-30" to "30 Ağustos", "10-29" to "29 Ekim")
    private val BAYRAM = listOf(Triple("2027-03-09", "2027-03-11", "Ramazan Bayramı"), Triple("2027-05-16", "2027-05-19", "Kurban Bayramı"))
    private val MEB = listOf(Triple("2027-01-25", "2027-02-05", "yarıyıl tatili"), Triple("2027-03-08", "2027-03-12", "ara tatil"), Triple("2027-06-26", "2027-08-31", "yaz tatili"))

    private fun ara(l: List<Triple<String, String, String>>, g: LocalDate) = l.firstOrNull { g in LocalDate.parse(it.first)..LocalDate.parse(it.second) }?.third
    /** Üniversite dahil herkese tatil. */
    fun resmi(g: LocalDate): String? = ara(BAYRAM, g) ?: HER_YIL["%02d-%02d".format(g.monthValue, g.dayOfMonth)]
    /** Yalnız Millî Eğitim'e bağlı okullar. */
    fun meb(g: LocalDate): String? = ara(MEB, g)
    /** Hafta içine denk gelen ilk tatil; bugün sayılmaz. */
    fun siradaki(bugun: LocalDate): Pair<LocalDate, String>? = (1L..366L).map(bugun::plusDays).firstOrNull { !haftaSonu(it) && (resmi(it) ?: meb(it)) != null }?.let { it to (resmi(it) ?: meb(it)!!) }
    fun haftaSonu(g: LocalDate) = g.dayOfWeek == DayOfWeek.SATURDAY || g.dayOfWeek == DayOfWeek.SUNDAY
}
