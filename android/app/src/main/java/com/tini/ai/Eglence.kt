package com.tini.ai

import kotlin.random.Random

/** Küçük modelin beceremediği şakalar: sözlü gelenekten kısa fıkralar ve bilmeceler. */
class Eglence(private val zar: Random = Random.Default) {
    private var fikra = zar.nextInt(FIKRALAR.size)
    private var bilmece = zar.nextInt(BILMECELER.size)

    fun fikra(): String = FIKRALAR[fikra++ % FIKRALAR.size]

    /** Soru ve cevabı. */
    fun bilmece(): Pair<String, String> = BILMECELER[bilmece++ % BILMECELER.size]

    fun yaziTura() = if (zar.nextBoolean()) "Yazı geldi!" else "Tura geldi!"
    fun zar() = "${zar.nextInt(1, 7)} geldi!"
    /** 1 ile [son] arasında bir sayı. */
    fun sec(son: Int) = zar.nextInt(1, son + 1)
    fun sayi(son: Int) = "${zar.nextInt(1, son + 1)}."

    companion object {
        val FIKRALAR = listOf(
            "Hoca'ya sormuşlar: \"Dünyanın ortası neresi?\" Hoca eşeğinin bastığı yeri göstermiş: \"İşte burası. İnanmayan ölçsün!\"",
            "Nasreddin Hoca göle yoğurt mayası çalıyormuş. \"Göl hiç maya tutar mı?\" demişler. Hoca gülmüş: \"Ya tutarsa!\"",
            "Hoca komşusundan kazan almış, geri verirken içine küçük bir tencere koymuş: \"Kazan doğurdu.\" Komşu sevinmiş. İkinci sefer kazan geri gelmeyince sormuş. Hoca, \"Kazan öldü\" demiş. \"Kazan hiç ölür mü?\" deyince: \"Doğurduğuna inandın da öldüğüne niye inanmıyorsun?\"",
            "Hoca eşeğini kaybetmiş, hem arıyor hem şükrediyormuş. \"Niye şükrediyorsun?\" demişler. \"Üstünde ben olsaydım ben de kaybolacaktım!\"",
            "Hoca'nın evine hırsız girmiş, ne bulduysa sırtlanıp gitmiş. Hoca da yorganını alıp peşine düşmüş. Hırsız \"Nereye?\" deyince: \"Bu eve taşınmıyor muyuz?\"",
            "Bir gün Hoca eşeğe ters binmiş. \"Hocam ters bindin\" demişler. \"Yok\" demiş, \"ben doğru bindim, eşek ters duruyor.\"",
            "Hoca'ya sormuşlar: \"Yeni ay çıkınca eskisini ne yaparlar?\" Hoca hiç düşünmemiş: \"Kırpıp kırpıp yıldız yaparlar!\"",
            "Hoca bir ziyafete eski kürküyle gitmiş, kimse yüzüne bakmamış. Yeni kürkünü giyip dönünce baş köşeye oturtmuşlar. Hoca kürkünün ucunu çorbaya uzatmış: \"Ye kürküm ye, bu ikram sana!\"",
            "Temel otobüse binmiş, şoför \"Arkaya ilerle\" demiş. Temel şaşırmış: \"Uşağum, ben ileri gitmek için bindum!\"",
            "Temel'e sormuşlar: \"Saatin kaç?\" Temel bileğine bakmış: \"Bir tane!\"",
            "Doktor Temel'e, \"Günde üç kez, yemekten sonra\" diye ilaç yazmış. Bir hafta sonra Temel gelmiş: \"Doktor bey, ilaç iyi de günde üç kez yemek bizi batırdı!\"",
            "Öğretmen sormuş: \"Ali, ödevini neden yapmadın?\" Ali: \"Öğretmenim, yapmadığım bir şey için bana kızar mısınız?\" Öğretmen \"Hayır\" deyince: \"Oh! O zaman ödevimi yapmadım.\"",
        )
        val TEKERLEMELER = listOf(
            "Bir berber bir berbere, gel beraber bir berber dükkânı açalım demiş.", "Şu köşe yaz köşesi, şu köşe kış köşesi, ortada su şişesi.", "Kartal kalkar dal sarkar, dal sarkar kartal kalkar.",
            "Al şu takatukaları, takatukacıya takatukalatmaya götür.", "Dal tartar kartal kalkar, kartal kalkar dal tartar.", "Üç tunç tas has hoş hoşaf.",
        )
        /** Atatürk'ün bilinen sözleri ve atasözleri. */
        val SOZLER = listOf(
            "\"Hayatta en hakiki mürşit ilimdir.\" Mustafa Kemal Atatürk", "\"Yurtta sulh, cihanda sulh.\" Mustafa Kemal Atatürk", "Damlaya damlaya göl olur.", "Sakla samanı, gelir zamanı.", "İşleyen demir ışıldar.",
            "Bugünün işini yarına bırakma.", "Ağaç yaşken eğilir.", "Taşıma suyla değirmen dönmez.", "Sabreden derviş muradına ermiş.", "Bir elin nesi var, iki elin sesi var.", "Akıl yaşta değil baştadır.", "Emek olmadan yemek olmaz.",
        )
        val ILGINC = listOf(
            "Ahtapotun üç kalbi vardır.", "Bal, ağzı kapalı ve kuru durursa binlerce yıl bozulmayabilir.", "Venüs'te bir gün, bir yılından uzundur.", "Işığın Güneş'ten bize gelmesi yaklaşık 8 dakika sürer.", "Muz bitkisi ağaç değil, dev bir ottur.",
            "Deniz atlarında yavruyu erkek taşır.", "Yarasalar uçabilen tek memelilerdir.", "Mavi balinanın kalbi bir insandan ağırdır.", "Satürn sudan daha az yoğundur.", "Van Gölü Türkiye'nin en büyük gölüdür.",
            "İstanbul iki kıtada birden kurulu bir şehirdir.", "Zürafanın boynunda da insandaki gibi yedi omur vardır.",
        )
        val BILMECELER = listOf(
            "Çarşıdan aldım bir tane, eve geldim bin tane. Bu nedir?" to "nar",
            "Ben giderim o gider, önümde tin tin eder. Bu nedir?" to "baston",
            "Yer altında sakallı dede. Bu nedir?" to "pırasa",
            "Dağdan gelir taştan gelir, bir kükremiş aslan gelir. Bu nedir?" to "sel",
            "Mavi atlas, iğne batmaz, makas kesmez, terzi biçmez. Bu nedir?" to "gökyüzü",
            "Bir küçücük fıçıcık, içi dolu turşucuk. Bu nedir?" to "limon",
            "Uzaktan baktım hiç yok, yakından baktım pek çok. Bu nedir?" to "karınca",
            "Eli yok, ayağı yok, kapıları açar. Bu nedir?" to "rüzgâr",
            "Kat kat döşek, bunu bilmeyen eşek. Bu nedir?" to "lahana",
            "Gece gündüz yürür, yerinden hiç kımıldamaz. Bu nedir?" to "saat",
        )
    }
}
