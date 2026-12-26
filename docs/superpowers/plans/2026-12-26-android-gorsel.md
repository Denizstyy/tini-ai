# Telefondaki Tini'ye resme bakma ve çizme: uygulama planı

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans. Adımlar `- [ ]` ile izlenir.

**Goal:** Android uygulamasında Tini gösterilen resmi anlatır, yazıyla ya da sesle istenen resmi telefonun içinde çizer.

**Architecture:** Resme llama.cpp sunucusu `--mmproj` ile bakar; motor gözle ancak resim varken açılır. Çizimi `tini-ciz` adlı
ayrı program yapar (stable-diffusion.cpp, llama.cpp'nin ggml'iyle birlikte derlenir); İngilizce tarifi önce zihin yazar. Zihin,
göz ve fırça ayrı indirme paketleridir. Resimler `files/resimler` içinde durur, sohbette adları tutulur.

**Tech Stack:** Kotlin, Jetpack Compose, NDK 29, llama.cpp `cbaade73`, stable-diffusion.cpp `master-1307-0a45f1e`, SDXS-512 (tek adım, Q8).

**Spec:** `docs/superpowers/specs/2026-12-26-android-gorsel-design.md`

## Global Constraints

- Yeni Kotlin kitaplığı yok. Bütün yazılar Türkçe, kısa, "sen" diliyle; ad "Tini".
- İnecek her dosyanın adresi sabit sürüme bağlıdır; boyu ve sha256'sı kodda durur, tutmayan dosya kullanılmaz.
- Resim, soru ve tarif telefondan çıkmaz: yalnızca 127.0.0.1 ve kendi programımız.
- Yeni izin istenmez; yalnızca Android 9 ve öncesinde galeriye yazmak için `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion=28`).
- Düzenli ifadeler `sade()` yazısıyla çalışır ve denemeleri `ortakTest`te durur: Android'in ifade motoru JVM'ninkinden farklı.
- minSdk 26; Android 8 ve 9'da da resim eklenir, çizilir, kaydedilir.
- Sürüm 1.2.0, `versionCode` 3; APK eskisiyle aynı anahtarla imzalanır, anahtar depoya girmez.

## Review Focus

- Kullanıcı çizerken susturur, uygulamayı kapatır ya da yeni söz söyler → program en geç 2 saniyede ölür, yarım resim kalmaz. (Görev 4, 5)
- Yan çekilmiş telefon fotoğrafı, saydam PNG, 50 MP resim ya da resim olmayan dosya seçilir → düzgün durur, beyaz zemine oturur,
  bellek taşmaz ya da anlaşılır bir uyarı çıkar. (Görev 2)
- "Telefonu kapatan bir çocuk çiz" → çizer; "resim çizme videosu aç", "çizgi film öner" → çizmez. (Görev 4)
- Zihin değişir, göz eski zihnindir → yanlış gözle açılmaz, yenisi istenir. (Görev 1, 3)
- Sohbetteki resmin dosyası silinmiştir → sohbet açılır, resmin yerinde kısa bir yazı durur, soru hata vermez. (Görev 2, 3)

## Dosyalar

- Yeni `android/motor/{CMakeLists.txt,cizer.cpp,kelimeler.cpp}`, alt modül `android/stable-diffusion.cpp`; `app/build.gradle.kts`.
- Yeni `Resimler.kt` (saklama, küçültme, galeri, paylaşma), `Cizim.kt` (istek tanıma, tarif, `Firca`), `ResimEkranlari.kt` (resimle ilgili ekran parçaları).
- `Indirme.kt` (`Paket`), `Motor.kt`, `Zihin.kt`, `Eller.kt`, `Sohbet.kt`, `TiniApp.kt`, `Ekranlar.kt`, `AnaEkran.kt`, `Maskot.kt`, `MaskotServisi.kt`, `Sinama.kt`, `AndroidManifest.xml`.
- Denemeler: `ortakTest/CizimTest.kt`, `test/ResimTest.kt`, `EkranTest.kt`, `ParcaTest.kt`, `GercekModelTest.kt`, `androidTest/TelefonTest.kt`.

---

### Görev 1: programlar ve indirme paketleri

**Produces:**
- `libllama-server.so`, `libtini-ciz.so` (`motorDerle` görevi). `tini-ciz MODEL ÇIKTI.png TOHUM İŞ_PARÇACIĞI < tarif`; standart çıktıda `aşama biten toplam`.
- `Zihinler.goz: ModelDosyasi`; `FIRCA: ModelDosyasi`
- `open class Paket`: `hal`, `gerekenler()`, `eksikler()`, `basla()`, `indir(kotaliDa)`, `iptal()`, `sil()`, `boy: Long` (inecek bayt), `kotali()`
- `class ModelDeposu : Paket` + `val goz: Paket`, `val firca: Paket`, `fun kullanilan(): Zihinler?`, `fun gozYolu(): File?`, `fun fircaYolu(): File?`

- [ ] Denemeler (`EkranTest`): `bozulan_indirme_yalniz_kendini_yeniler` (hâlâ 11 istek), yeni `goz_ve_firca_ayri_iner` (göz inerken zihin
  `Hazir` kalır; zihin değişince `gozYolu()` null olur; `digerZihniSil` eski gözü de siler), `iptal_yalniz_kendi_paketini_durdurur`.
- [ ] Düştüğünü gör, yaz, geçtiğini gör, işle.

### Görev 2: resimlerin saklanması (`Resimler.kt`, `Mesaj`)

**Produces:**
- `Mesaj(ben, metin, hata = false, resim: String? = null, tarif: String? = null)`; `SohbetDosyasi` ikisini de yazar ve okur, eski dosyayı da okur.
- `class Resimler(context)`: `yol(ad): File`, `varMi(ad): Boolean`, `ekle(uri: Uri): String` (olmazsa `ResimHatasi`), `yeni(uzanti): File`,
  `kucuk(ad, enCok): Bitmap?`, `temizle(kalanlar: Set<String>)`, `galeriyeKaydet(ad): Boolean`, `paylas(ad): Intent`

- [ ] Denemeler (`ResimTest`): EXIF ile yan duran JPEG dik olur ve ≤1024 pikseldir; saydam PNG'nin zemini beyazdır; `<html>` ve 0 bayt
  `ResimHatasi` verir; sonuçta EXIF yoktur; `temizle` yalnızca listede olmayanı siler; `../x` gibi ad okunmaz; `SohbetDosyasi` gidiş dönüş.
- [ ] Düştüğünü gör, yaz, geçtiğini gör, işle.

### Görev 3: göz (`Motor.kt`, `Zihin.kt`)

**Produces:**
- `Motor.ensureRunning(modelFile: File, goz: File? = null, isActive)`: göz istenip açık motorda yoksa yeniden başlatır; istenmezse gözlü motoru kullanır.
- `Zihin(adres: (goz: Boolean, aktif: () -> Boolean) -> MotorAdresi, hafiza, resimOku: (String) -> ByteArray?, bitti)`
- `Zihin.cevapla(isim, gecmis, soz, bilgi, aktif, resim: String? = null, parca)`; `Zihin.tarif(soz, eski: String?, aktif): Tarif`
- `data class Tarif(val konu: String, val aciklama: String) { val metin: String; val cizim: String }`

- [ ] Denemeler (`ParcaTest`): resimli istekte yalnızca son resim `image_url` olur, geçmişte 6 mesajdan eski resim gitmez, dosyası olmayan resim
  hata vermez; `Tarif.cizim` = `(orange cat:1.3), An orange cat…` ve parantezler temizlenir; bozuk tarif `ZihinHatasi`; sahte sunucuyla `tarif()`.
- [ ] Düştüğünü gör, yaz, geçtiğini gör, işle.

### Görev 4: istek tanıma ve fırça (`Cizim.kt`, `Eller.kt`)

**Produces:**
- `object Cizim { fun istek(t: String): Istek?; fun degisiklikMi(t: String): Boolean; fun ipucu(t: String): String }` (`t`: `sade` yazı); `Istek.KONULU`, `Istek.KONUSUZ`
- `ElSonucu.Ciz(istek: String, eski: String?)`; `Eller(…, sonCizim: () -> String? = { null })`
- `class Firca(libDir, binary, threads)`: `ciz(model: File, tarif: String, cikis: File, tohum: Long, aktif, asama: (String) -> Unit)`; olmazsa `FircaHatasi`

- [ ] Denemeler (`CizimTest`): bilgisayardaki `test_cizim_istegi_taninir` ve `test_cizimden_sonra_degisiklik` cümleleri + Review Focus cümleleri;
  "Resim çizebilir misin?" → "Ne çizeyim?" → "mor bir kedi" → `Ciz`; eski `EllerTest` aynen geçer.
- [ ] Denemeler (`ResimTest`, sahte kabuk betiği program olarak): çizer ve aşama bildirir; hata kodunda `FircaHatasi`; `aktif` false olunca 2 saniyede ölür ve dosya kalmaz.
- [ ] Düştüğünü gör, yaz, geçtiğini gör, işle.

### Görev 5: sohbet akışı (`Sohbet.kt`, `TiniApp.kt`)

**Produces:**
- `Hal.CIZ`; `Durum(hal, balon, mutlu, resim: String? = null)`
- `Sohbet.yaz(metin: String, resim: String? = null)`, `Sohbet.bekleyenCizim: StateFlow<String?>`, `Sohbet.bekleyeniCiz()`
- `interface Ressam { val hazir: Boolean; fun ciz(istek, eski, aktif, asama): Cizilen }`, `Cizilen(ad: String, tarif: String)`

- [ ] Denemeler (`ResimTest`, sahte ressamla): çizim mesajı resim ve tarif taşır; fırça yoksa söylenir, `bekleyenCizim` dolar, `bekleyeniCiz()` çizer;
  resimli `yaz` elleri çalıştırmaz ve resmi zihne verir; `yeniSohbet` resimleri siler; susturunca mesaj eklenmez.
- [ ] Düştüğünü gör, yaz, geçtiğini gör, işle.

### Görev 6: ekranlar ve maskot

- [ ] `EkranTest` görüntüleri: resimli sohbet (kullanıcının resmi, çizilen resim, çizerken), resim eklenmiş yazı alanı + göz kartı, büyük görünüm,
  Ayarlar'da "Resimler", maskotun resimli balonu; koyu tema. `ACTION_SEND` ile gelen resim yazı alanına düşer, kendi dosyamıza işaret eden adres reddedilir.
- [ ] Yaz, görüntülere tek tek bak, düzelt, işle.

### Görev 7: gerçek modellerle ve sanal telefonda deneme, yayın

- [ ] `GercekModelTest`: gerçek zihin, göz ve fırçayla "Uzayda bir kedi çiz", "şapka taksın", resimdeki yazıyı okuma. Üç zihnin gözü de denenir.
- [ ] Sanal telefonda (`-Pabi=x86_64`) `TelefonTest` ve elle: galeriden seçme, paylaşma, çizme, kaydetme, maskottan çizme.
- [ ] `Sinama`ya göz ve fırça; "Neler yapabilirsin?" cevabı; sürüm 1.2.0; imzalı APK `apk/Tini-AI-1.2.0.apk`, `apk/surum.json`; `README.md`; dala gönder.
