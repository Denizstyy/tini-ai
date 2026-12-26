# Tini telefonda da resme baksın ve resim çizsin

**Niyet.** İstek: "Android versiyonunda ekle". Bilgisayardaki Tini'nin iki yeni becerisi telefona gelir: gösterilen resmi
anlatmak ve isteneni çizmek. Kullanıcının önceki kararları geçerli: her şey telefonun içinde çalışır, dışarı veri gitmez,
ekranda gezen maskot, sesli konuşma ve sohbet ekranı eskisi gibi sürer.

## Yollar

| Yol | Artısı | Eksisi |
| --- | --- | --- |
| **Telefonun içinde, küçük modellerle (seçilen)** | ücretsiz, internetsiz, hiçbir şey dışarı gitmez | 0,6 + 0,7 GB iner; çizim basit |
| Bilgisayardaki çizim modeli (FLUX.2 klein) | güzel resim | 5 GB, telefonda dakikalar sürer, belleğe sığmaz |
| İnternetteki bir hizmet | inmez, hızlı | resim ve tarif dışarı gider; kullanıcı bunu istemiyor |

Çizim için denenenler (4 çekirdekli bilgisayarda, 512 piksel):

| Model | Süre | Bellek | Karar |
| --- | --- | --- | --- |
| **SDXS-512, 1 adım, Q8 (683 MB)** | 7 sn | 0,24 GB (dosyadan okunanla 0,60) | seçildi: canlı, temiz resim |
| DreamShaper 8 LCM, 4 adım (2,1 GB) | 40-66 sn | 2 GB | telefona ağır |

## Davranış

**Resme bakma**
- Sohbette yazı alanının solunda resim düğmesi: "Fotoğraf çek" ya da "Galeriden seç". Başka uygulamadan "Paylaş → Tini"
  de olur. Seçilen resim yazı alanının üstünde küçük görünür, kaldırılabilir.
- Soru yazılmazsa "Bu resimde ne var?" sayılır. Sonraki üç soru boyunca Tini resmi görmeye devam eder ("peki rengi ne?"),
  bunlar sesle de sorulabilir. Yalnızca son resmi görür.
- Gözler ayrı bir dosyadır (zihne göre 0,56 ile 0,67 GB arası). İlk resim eklenince kart çıkar: boyu söyler, mobil veride ayrıca sorar.

**Çizme**
- "Uzayda bir kedi çiz" yazıyla da sesle de çalışır. Çizimden sonra "şapka taksın", "arka plan mavi olsun", "yeniden çiz" olur.
  "Resim çizebilir misin?" denirse Tini "Ne çizeyim?" diye sorar.
- Fırça ayrı bir dosyadır (0,7 GB). Yoksa Tini söyler ve kart çıkar; inince bekleyen istek kendiliğinden çizilir.
- Çizerken ne yaptığı yazar, "Sus/Durdur" hemen durdurur. Resim sohbette çıkar; dokununca büyür, altında
  "Galeriye kaydet" ve "Paylaş" vardır. Kendiliğinden galeriye yazılmaz: galerinin istenmeyen resimlerle dolmasını istemeyiz.
- Ekranda gezen Tini'den istenirse resim konuşma balonunda çıkar; balona dokununca sohbet açılır.

**Ayarlar**da "Resimler" bölümü: gözlerin ve fırçanın durumu, indirme ve silme. "Tini'yi sına" ikisini de dener ve süresini yazar;
kullanıcının telefonundaki hız ancak böyle öğrenilebilir.

## Kararlarım

- **Gözler:** llama.cpp'nin `--mmproj` parçası. Motor gözsüz açılır; resimli soruda gözle yeniden başlar, böylece düz sohbet
  fazladan bellek harcamaz. Resim en çok 1024 piksele küçültülür ve yeniden JPEG yapılır: konum gibi gizli bilgiler silinir.
- **Fırça:** kendi küçük programımız `tini-ciz` (stable-diffusion.cpp). Ayrı süreçtir: çökerse uygulama kapanmaz, bitince belleği
  geri verir, "dur" deyince öldürülür. llama.cpp ile aynı ggml'i paylaşır (`android/motor/CMakeLists.txt`).
- **Tarif:** çizim modeli yalnızca İngilizce anlar. Zihin, istenen biçimde (`main_subject`, `english_description`) tarif yazar;
  ana konu `(konu:1.3)` diye öne çıkarılır, yoksa küçük model ikinci nesneyi unutuyor. Tarif bozuksa Türkçe söz çizdirilmez,
  "anlayamadım" denir. Zihnin karıştırdığı Türkçe adlar (kaz, yunus, papatya) için küçük bir sözlük ipucu olarak eklenir.
- **Uygunluk:** tarifte insanlar giyinik, çıplaklık ve kan yok; Tini'yi çocuklar da kullanabilir.
- **İstek tanıma** `Eller`in ilk işidir: "kapıyı açan bir köpek çiz" uygulama açmaya kalkmasın. Resimli soruda eller hiç çalışmaz.
- **Bellek:** boş bellek 1,5 GB'ın altındaysa çizmeden önce zihin kapatılır.
- **Resimlerin yeri:** uygulamanın kendi klasörü, `files/resimler`. "Yeni sohbet" ve 200 mesajı aşınca düşenler silinir.
- **İndirme:** zihin, göz ve fırça ayrı paketlerdir; her biri kendi durumunu tutar, aynı denetimden (boy ve sha256) geçer.
  Zihin değişince o zihnin gözü gerekir.

## Sınırlar

- Çizim modeli küçüktür: el, yazı, birden çok nesne ve belli kişiler iyi çıkmaz. Resim 512×512'dir.
- Süreler bilgisayarda ölçüldü; kullanıcının telefonunda ölçülemedi.
- Eski "Zeki" zihnin (Qwen3.5-4B) gözü yoktur; yenisi inince bakabilir.
- Android arka plandaki uygulamayı dondurabilir: maskot kapalıyken uygulamadan çıkılırsa çizim dönünce sürer.

## Kapsam dışı

Var olan fotoğrafı değiştirme, ekranda görünene bakma, video, birden çok resmi karşılaştırma, resmi duvar kağıdı yapma.
