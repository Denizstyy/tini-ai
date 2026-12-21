<img src="simge.svg" width="120" alt="Tini">

# Tini AI

Ekranının altında dolaşan, Türkçe sesli konuşan masaüstü maskotu. Yapay zekâ modeli, ses tanıma ve konuşma sesi kendi bilgisayarında çalışır.

## Kurulum

Fedora, Ubuntu veya Debian (64 bit). Terminale şunu yaz:

```bash
curl -fLO https://raw.githubusercontent.com/Denizstyy/tini-ai/main/tini-kur.sh && bash tini-kur.sh
```

Başına `sudo` yazma, gerekince şifreni kendisi sorar. Yaklaşık 6 GB indirir, 12 GB boş yer ister. Yarıda kalırsa aynı komutu tekrar çalıştır.

En az 6 GB bellekli bir NVIDIA ekran kartı ve çalışan sürücüsü önerilir. Uygun kart yoksa işlemcide, daha yavaş çalışır.

Ubuntu 26.04 üzerinde geliştirildi. Fedora'da henüz denenmedi.

## Kullanım

- Üstüne tıkla ve konuş. Fareyle tutup taşı. Sağ tıkla: yazılı sohbet, durdur, gizle, kapat.
- Üst çubukta, Discord gibi uygulamaların yanında Tini simgesi durur. Tıkla: konuş, Tini'yi gizle ya da göster, yazılı sohbet, ses seçimi, izinler, kapat. Fedora'da simgenin görünmesi için GNOME'un AppIndicator eklentisi açık olmalı.
- Ses menüsünden beş kadın ve beş erkek sesinden birini seç. Tini yeni sesiyle kısa bir cümle söyler, seçimin yeniden kurulumda da kalır.
- Uygulama, site ve YouTube açar, sesi ve müziği yönetir, dosya bulur, internette arar, hava durumunu söyler.
- Komut çalıştırmadan, dosya yazmadan ve Discord'da birini aramadan önce ekranda izin ister. Komutu okumadan Evet deme.
- İzin sorarken Claude Code gibi «Evet, bir daha sorma» seçeneği de sunar. Bu izin işin türüne verilir: aynı komut (örneğin `ls`, `git status`), aynı klasöre dosya yazma ya da Discord'da aynı kişiyi arama. `sudo`, `rm` gibi her işi yapabilen komutlarda ve birden çok komutu birleştiren satırlarda bu seçenek çıkmaz, hep sorulur. Verdiğin izinleri menüdeki İzinler bölümünden tek tek geri alabilirsin.
- Liquid Glass Launcher kuruluysa temasını, simge boyutunu, duvar kağıdını, ana ekran uygulamalarını ve diğer ayarlarını sesle değiştirir. İlk değişiklikten önce eski ayarları `settings.json.tini-yedek` olarak saklar.
- Discord araması deneyseldir.

Küçük bir model kullandığı için yanlış bilgi verebilir.

## Gizlilik

Konuşmaların bilgisayarında kalır. İnternet araması DuckDuckGo'ya, hava durumu sorgusu Open-Meteo'ya gider.

## Ayarlar

`~/tini-ai/ayarlar.json`: kişilik, konuşma hızı, maskot boyu. `derin_dusunme`: `"otomatik"` yalnızca gerçek sorularda düşünür, `false` hep hemen cevap verir.

## Geliştirme

Dosyaları değiştirdikten sonra `./paketle.sh` ile `tini-kur.sh` yeniden üretilir. Kaynaktaki `@ISIM@` yerine kurulumda kullanıcının adı yazılır.

## Kullanılanlar

[Ollama](https://ollama.com), [Qwen 3.5](https://ollama.com/library/qwen3.5), [faster-whisper](https://github.com/SYSTRAN/faster-whisper), [Supertonic](https://github.com/supertone-inc/supertonic), [Open-Meteo](https://open-meteo.com). Bunlar kurulumda kendi kaynaklarından iner ve kendi lisanslarına bağlıdır.
