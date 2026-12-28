<img src="simge.svg" width="120" alt="Tini">

# Tini AI

Ekranının altında dolaşan, Türkçe sesli konuşan masaüstü maskotu. Yapay zekâ modeli, ses tanıma ve konuşma sesi kendi bilgisayarında çalışır.

## Kurulum

Fedora, Ubuntu veya Debian (64 bit). Terminale şunu yaz:

```bash
curl -fLO https://raw.githubusercontent.com/Denizstyy/tini-ai/main/tini-kur.sh && bash tini-kur.sh
```

Başına `sudo` yazma, gerekince şifreni kendisi sorar. Kurulumda Tini'nin hangi modelle düşüneceğini de sorar ve bilgisayarına uygun olanı önerir. Seçtiğin modele göre 5-10 GB indirir, 11-15 GB boş yer ister. Yarıda kalırsa aynı komutu tekrar çalıştır.

Yeni sürüme geçmek için de aynı komutu çalıştır; seçimlerin, izinlerin ve indirdiğin modeller kalır. Tini açıksa sonra kapatıp yeniden aç.

En az 6 GB bellekli bir NVIDIA ekran kartı ve çalışan sürücüsü önerilir. Uygun kart yoksa işlemcide, daha yavaş çalışır.

Ubuntu 26.04 üzerinde geliştirildi. Testler her değişiklikte Ubuntu'da ve Fedora'da kendiliğinden çalışır; ama gerçek bir Fedora masaüstünde, mikrofonla ve ekran kartıyla henüz denenmedi.

## Kullanım

- Üstüne tıkla ve konuş. Fareyle tutup taşı. Sağ tıkla: yazılı sohbet, durdur, gizle, kapat.
- Yazılı ve sesli sohbet tektir: sesle konuştukların yazılı sohbette görünür, Tini ikisinde de öncekileri hatırlar. Tini'yi kapatsan da kalır; baştan başlamak için yazılı sohbette "Yeni sohbet"e bas. Telefonda eskisi kaybolmaz, boş sohbet ekranındaki "Eski sohbetler"e geçer; dokununca kaldığı yerden sürer.
- Üst çubukta, Discord gibi uygulamaların yanında Tini simgesi durur. Tıkla: konuş, Tini'yi gizle ya da göster, yazılı sohbet, ses seçimi, model seçimi, izinler, API, kapat. Fedora'da simgenin görünmesi için GNOME'un AppIndicator eklentisi açık olmalı.
- Ses menüsünden beş kadın ve beş erkek sesinden birini seç. Tini yeni sesiyle kısa bir cümle söyler, seçimin yeniden kurulumda da kalır.
- Model menüsünden (ya da yazılı sohbetteki Model düğmesinden) Tini'nin hangi modelle düşüneceğini seç. Ayrıntısı aşağıda.
- Yazılı sohbette resim gösterirsin, Tini anlatır; "bana uzayda bir kedi çiz" dersen çizer. Ayrıntısı aşağıda.
- Uygulama, site ve YouTube açar, sesi ve müziği yönetir, dosya bulur, internette arar, hava durumunu ve döviz kurunu söyler.
- Hatırlatır, alarm ve sayaç kurar, not alır, söylediğini aklında tutar. Ayrıntısı aşağıda.
- Menüdeki "Bilgisayar açılınca başla"yı işaretlersen oturum açılınca kendiliğinden gelir.
- Klavyeden konuşmak için bilgisayarının klavye ayarlarında özel bir kısayol oluştur ve komut olarak `/home/KULLANICI_ADIN/tini-ai/tini konus` yaz. Aynı kısayol Tini'yi susturur da.
- Komut çalıştırmadan, dosya yazmadan ve Discord'da birini aramadan önce ekranda izin ister. Komutun ve yazılacak dosyanın tamamını gösterir; okumadan Evet deme.
- İzin sorarken Claude Code gibi «Evet, bir daha sorma» seçeneği de sunar. Bu izin işin türüne verilir: aynı komut (örneğin `ls`, `git status`), aynı klasöre dosya yazma ya da Discord'da aynı kişiyi arama. Komutlarda bu seçenek yalnızca zararsız olduğu bilinenlerin kısa bir listesinde çıkar; geri kalan her komut ve birden çok komutu birleştiren satırlar her seferinde sorulur. Verdiğin izinleri menüdeki İzinler bölümünden tek tek geri alabilirsin.
- Liquid Glass Launcher kuruluysa temasını, simge boyutunu, duvar kağıdını, ana ekran uygulamalarını ve diğer ayarlarını sesle değiştirir. İlk değişiklikten önce eski ayarları `settings.json.tini-yedek` olarak saklar.
- Discord araması deneyseldir.

Küçük bir model kullandığı için yanlış bilgi verebilir.

## Hatırlatıcı, alarm ve notlar

Yazarak ya da konuşarak söyle:

- "Yarın dokuzda ilacımı hatırlat", "her pazartesi 8.30'da çöpü hatırlat", "on dakika sonra haber ver", "hafta içi yediye alarm kur". Çalınca "on dakika ertele" diyebilirsin.
- "Not al: süt alınacak", "notlarımı oku", "2 numaralı notu sil".
- "Şunu unutma: kahveyi şekersiz severim". Tini bunu sonraki sohbetlerde de bilir. En fazla 20 şey tutar, sonra en eskisi düşer.
- "Hatırlatıcılarım neler?", "yarınki alarmı sil", "hakkımda ne biliyorsun?"

Hepsini menüdeki "Hatırlatıcılar ve notlar"da ya da yazılı sohbetteki Notlar düğmesinde görüp silebilirsin.

Hatırlatıcılar yalnızca bilgisayar ve Tini açıkken çalar. Kapalıyken zamanı geçeni, Tini açılınca söyler. Alarm, Tini'ye tıklayana kadar bir dakika çalar.

## Resimler

**Resme bakma:** Yazılı sohbetteki resim düğmesine bas ya da resmi yapıştır veya sürükleyip bırak, sonra sorunu yaz: "Bu ne?", "Bu fişte toplam ne kadar?" Seçtiğin model bakar, ek bir şey inmez. Küçük modeller yanılabilir. Eklediğin resimler `~/tini-ai/gorseller` klasöründe durur, "Yeni sohbet" deyince silinir. Telefonda "Yeni sohbet" eskisini saklar (en çok 30 sohbet), oradan "Sil" ile silersin.

**Resim çizme:** Yazarak ya da konuşarak iste. İlk seferde Tini izin ister ve bir kez 5,2 GB indirir. Resimler sohbette çıkar ve Resimler içindeki Tini klasörüne kaydedilir.

- Resimler senin bilgisayarında çizilir. Tini çizerken cevap veremez; durdurmak için Durdur'a bas ya da sesli konuşurken Tini'ye tıkla.
- Ne çizileceğini seçtiğin model anlatır. Hafif model Türkçeyi sık karıştırır, istediğinden farklı bir şey çizdirebilir; resim için diğer modellerden birini seç.
- 6 GB'lık bir ekran kartı önerilir (henüz böyle bir kartta ölçülmedi). Uygun kart yoksa işlemcide, daha küçük çizer: 4 çekirdekli bir sunucuda bir resim 4 ile 8 dakika arasında sürdü.
- En az 8 GB bellek ve Ubuntu 24.04, Debian 13, Fedora 39 ya da daha yenisi gerekir.
- İndirilen parçaları Model penceresinin altındaki "Resim çizme" bölümünden silebilirsin; çizdiğin resimler kalır.

## Model seçimi

| Model | İndirme | Kime göre |
| --- | --- | --- |
| Hafif (Qwen3.5 2B) | 2,7 GB | zayıf bilgisayarlar; Türkçesi zayıf |
| Dengeli (Qwen3.5 4B) | 3,3 GB | Tini'nin eski modeli; Türkçesi bazen tökezler |
| Hızlı (Gemma 4 E2B) | 4,6 GB | 6 GB'lık ekran kartı; çabuk, Türkçesi güzel |
| Zeki (Gemma 4 E4B) | 6,6 GB | 8 GB'lık ekran kartı; Türkçesi en güzeli |

- İnmemiş bir modeli seçersen önce iner; inene kadar eskisiyle konuşabilirsin, inince Tini ona geçer. Tini'yi kapatırsan indirme, açınca kaldığı yerden sürer.
- Menü, bilgisayarında yavaş çalışacak ya da belleğe sığmayacak modeli yazar.
- Kullanmadığın modeli aynı menüden silip yer açabilirsin. Seçimin yeniden kurulumda da kalır.

## Telefon (Android)

Tini'nin telefonda tek başına çalışan hâli `android/` klasöründe. Bilgisayar gerekmez; zihni, kulağı ve sesi telefonun içindedir.

**[Tini AI 1.62.0 APK'sını indir](apk/Tini-AI-1.62.0.apk)**, aç ve kur. Android "bilinmeyen kaynak" izni isterse ver.

**Telefonunda 1.3.2 ya da daha eski Tini varsa:** 1.62.0 yeni bir anahtarla imzalandı, eskisinin üstüne kurulmaz. Önce eski Tini'de **Ayarlar → Yedek al** de ve dosyayı İndirilenler'e kaydet. Sonra eski Tini'yi sil, yenisini kur ve **Ayarlar → Yedekten geri yükle** ile dosyayı seç. Tini'nin çizdiği ve sohbetteki resimler yedeğe girmez; zihin dosyaları yeniden iner.

- Ekranda, diğer uygulamaların üstünde dolaşır. **Dokun:** konuş ya da sustur. **Sürükle:** taşı. **Basılı tut:** menü.
- Uygulamayı açınca sohbet ekranı gelir: yaz ya da mikrofona dokun. Sesli konuşmalar da burada görünür.
- Yapabildikleri:
  - uygulama, site ve YouTube açmak; harita; müzik, ses ve fener; pil durumu; hesap
  - alarm ("hafta içi her sabah yediye alarm kur"), sayaç ve hatırlatıcı ("yarın dokuzda ilacımı hatırlat", "her gün dokuzda ilacımı hatırlat")
  - alışveriş listesi ("listeye süt ve ekmek ekle", "listede ne var"), birim çevirme ("5 mil kaç kilometre"), gün sayma ("yılbaşına kaç gün var")
  - hava durumu, döviz, internette arama, Vikipedi'den bilgi
  - rehberden arama, SMS ve WhatsApp mesajı hazırlamak (arama ve gönderme tuşuna sen basarsın)
  - not almak, söylediğini aklında tutmak ("şunu unutma: kahveyi şekersiz severim"), fıkra ve bilmece
- Resme bakar ve resim çizer; ayrıntısı aşağıda.
- "Neler yapabilirsin?" diye sor, kendisi anlatır. "Gizlen", "dolaşma", "daha yavaş konuş" gibi sözlerle onu da yönetirsin.
- Başka uygulamada seçtiğin ya da paylaştığın yazıyı Tini'ye gönderebilirsin; uzunsa "Özetle", "Türkçeye çevir" ve "Basitçe anlat" düğmeleri çıkar.
- Ayarlar'daki "Yedek al" notlarını, listeni, hatırlatıcılarını, sınav notlarını, ezber kartlarını, ayarlarını ve sohbetlerini seçtiğin dosyaya yazar; yeni telefonda "Yedekten geri yükle" dersin. Resimler dosyaya girmez, dosya şifresizdir. Tini hiçbir şeyi kendiliğinden buluta ya da yeni telefona kopyalatmaz.
- Hızlı ayarlara "Tini ile konuş" kutusu eklenebilir; telefon ayarlarından dijital asistan olarak da seçilebilir.
- Android 8 ve üstü, 64 bit ARM işlemci ister. Üç zihinden birini seçersin, ilk açılışta iner:

| Zihin | İndirme | Bellek | Kime göre |
| --- | --- | --- | --- |
| Hızlı (Gemma 4 E2B) | 3,1 GB | en az 6 GB | çoğu telefon için |
| Zeki (Gemma 4 E4B) | 4,7 GB | en az 8 GB | daha akıllı, biraz yavaş |
| Hafif (Qwen3.5 2B) | 1,8 GB | en az 4 GB | Türkçesi zayıf, resimlerden de az anlar |

- Bir sorun olursa Ayarlar'daki "Tini'yi sına" neyin çalışmadığını ve neyin kaç saniye sürdüğünü söyler.
- Bilgisayardaki komut çalıştırma, dosya, Discord, Launcher ve API özellikleri telefonda yoktur.

**Telefonda resme bakma:** Yazı alanının solundaki resim düğmesinden fotoğraf çek ya da galeriden seç, sonra sorunu yaz: "Bu ne?", "Burada ne yazıyor?", "Bunu Türkçeye çevir." Başka uygulamadaki resmi "Paylaş" deyip Tini'ye de gönderebilirsin. Sonraki üç soruda aynı resmi görmeye devam eder, onları sesle de sorabilirsin. İlk seferde gözleri iner: zihne göre 0,56 ile 0,67 GB arası.

**Telefonda resim çizme:** "Uzayda bir kedi çiz" de, yazarak ya da konuşarak. Ardından "şapka taksın" ya da "yeniden çiz" diyebilirsin. İlk seferde fırçası iner: 0,7 GB. Resme dokununca büyür; galeriye kaydedebilir ya da paylaşabilirsin.

- Çizim modeli küçüktür: elleri, yazıyı, kalabalığı ve belli kişileri iyi çizemez. Resimler 512×512 pikseldir.
- Hızı telefonlarda henüz ölçülmedi. Seninkinde kaç saniye sürdüğünü "Tini'yi sına" yazar.
- Gözleri ve fırçayı Ayarlar'daki Resimler bölümünden silebilirsin.

APK'yı kendin üretmek için Android SDK, NDK 29.0.14206865 ve CMake 3.31.6 gerekir:

```bash
git submodule update --init --depth 1 android/llama.cpp android/stable-diffusion.cpp && cd android && ./gradlew assembleRelease
```

## API

Başka programlar Tini'ye OpenAI uyumlu bir API ile bağlanabilir. Menüdeki API bölümünden anahtarı ve adresi kopyala:

```bash
curl http://127.0.0.1:3939/v1/chat/completions \
  -H "Authorization: Bearer ANAHTARIN" -H "Content-Type: application/json" \
  -d '{"model": "tini", "messages": [{"role": "user", "content": "Merhaba"}]}'
```

OpenAI kütüphaneleri de çalışır: adres olarak `http://127.0.0.1:3939/v1`, anahtar olarak Tini'nin anahtarını ver. `"stream": true` ile cevap parça parça gelir.

- API'den gelen isteklerde komut çalıştırma, dosya yazma ve Discord araması kullanılamaz. Resim gönderme ve çizme de yoktur. Diğer araçlar (internette arama, hava durumu, uygulama açma, müzik...) çalışır.
- Varsayılan olarak API'ye yalnızca bu bilgisayardan ulaşılır. Menüden "Ağdaki cihazlar da bağlanabilsin"i açıp Tini'yi yeniden başlatırsan aynı ağdaki telefon ya da bilgisayarlar da anahtarla bağlanabilir. Fedora'da güvenlik duvarı bunu engeller; izin vermek için: `sudo firewall-cmd --add-port=3939/tcp`
- Anahtarı kimseyle paylaşma. Sızdığını düşünürsen menüden "Yeni anahtar üret"; eskisi hemen geçersiz olur. Anahtar `~/tini-ai/api-anahtari.json` dosyasında durur ve yeniden kurulumda silinmez.

## Gizlilik

Konuşmaların bilgisayarında ya da telefonunda kalır. Bilgisayarda son 200 mesaj `~/tini-ai/sohbet.json` dosyasında durur; "Yeni sohbet" deyince silinir. İnternet araması DuckDuckGo'ya, hava durumu sorgusu Open-Meteo'ya, döviz sorusu Frankfurter'a (Avrupa Merkez Bankası kurları) gider. Telefonda "nedir, kimdir" gibi bilgi soruları Vikipedi'ye gider; Ayarlar'dan hepsi kapatılabilir.

Bilgisayardaki sohbet, notlar, hatırlatıcılar ve Tini'nin aklında tuttukları `~/tini-ai` klasöründe, yalnızca senin okuyabileceğin dosyalarda durur. API ile bağlanan programlar bunları göremez.

Bilgisayardaki sesin kullandığı onnxruntime kitaplığı normalde Microsoft'a kullanım verisi yollar; Tini bunu kapatır.

Gösterdiğin ve çizdirdiğin resimler de bilgisayarından ya da telefonundan çıkmaz. Çizim programının resmin içine yazdığı tarif ve ayarları Tini siler.

## Ayarlar

Kişilik, konuşma hızı, maskot boyu gibi ayarların hepsi `~/tini-ai/ayarlar.json` dosyasındadır, ama bu dosya her güncellemede yenilenir. Değiştirmek istediklerini `~/tini-ai/ayarlarim.json` adlı yeni bir dosyaya yaz; o hep kalır:

```json
{"konusma_hizi": 1.2, "maskot_boyu": 4}
```

Güncellemeden önceki `ayarlar.json`, `ayarlar.eski.json` olarak saklanır. `derin_dusunme`: `"otomatik"` yalnızca gerçek sorularda düşünür, `false` hep hemen cevap verir.

## Geliştirme

Model listesi `zihinler.py`, sohbetin kaydı `defter.py`, hatırlatıcı ve not sözleri `sozler.py`, söylenen zamanı anlama `zaman.py`, çizim parçaları `cizer.py` içindedir. Testler: `/usr/bin/python3 -m unittest discover testler` (ekran yoksa başına `xvfb-run -a` yaz, yoksa pencere testleri atlanır). Dosyaları değiştirdikten sonra `./paketle.sh` ile `tini-kur.sh` yeniden üretilir. Kaynaktaki `@ISIM@` yerine kurulumda kullanıcının adı yazılır.

## Kullanılanlar

[Ollama](https://ollama.com), [Qwen 3.5](https://ollama.com/library/qwen3.5), [Gemma 4](https://ollama.com/library/gemma4), [faster-whisper](https://github.com/SYSTRAN/faster-whisper), [Supertonic](https://github.com/supertone-inc/supertonic), [Open-Meteo](https://open-meteo.com), [stable-diffusion.cpp](https://github.com/leejet/stable-diffusion.cpp), [FLUX.2 klein 4B](https://huggingface.co/black-forest-labs/FLUX.2-klein-4B), [Qwen3 4B](https://huggingface.co/unsloth/Qwen3-4B-GGUF). Android'de: [Gemma 4](https://huggingface.co/google/gemma-4-E2B-it) ([unsloth](https://huggingface.co/unsloth/gemma-4-E2B-it-qat-GGUF) paketi), [llama.cpp](https://github.com/ggml-org/llama.cpp), [stable-diffusion.cpp](https://github.com/leejet/stable-diffusion.cpp), [SDXS-512](https://huggingface.co/concedo/sdxs-512-tinySDdistilled-GGUF), [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), [Whisper](https://github.com/openai/whisper), [Silero VAD](https://github.com/snakers4/silero-vad). Bunlar kurulumda kendi kaynaklarından iner ve kendi lisanslarına bağlıdır.
