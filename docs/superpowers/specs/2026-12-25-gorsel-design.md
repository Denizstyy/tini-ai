# Tini görsel okusun ve resim çizsin

**Niyet.** İstek: "görsellere yönelt görsel okuyabilsin görsel oluşturabilsin". Tini'ye bir resim gösterince ne olduğunu
anlatsın, "bana şunu çiz" deyince resim yapsın. Yeri kullanıcı seçti: kendi bilgisayarında.

## Yollar

| Yol | Artısı | Eksisi |
| --- | --- | --- |
| **Kendi bilgisayarında (seçilen)** | ücretsiz, hiçbir şey dışarı gitmez | 5 GB iner, hızı ekran kartına bağlı |
| İnternetteki bir çizim hizmeti | inmez, hızlı | anahtar ister, ücretli olabilir, tarif dışarı gider |
| Ollama'nın kendi çizimi | ek program gerekmez | Linux desteği doğrulanamadı, bu yüzden elendi |

## Onaylanan davranış

- Yazılı sohbette resim ekleme düğmesi olur. Resim seçilir, soru sorulur, Tini gördüğünü söyler.
- "Uzayda bir kedi çiz" yazıyla da sesle de çalışır. Resim sohbette çıkar ve Resimler/Tini klasörüne kaydedilir.
- Çizim parçaları kurulumda inmez. İlk çizimde Tini sorar, izin verilirse iner.
- Çizerken Tini'nin zihni karttan çıkar; o sırada cevap veremez.
- Yalnızca bilgisayardaki Tini. Telefon sonraya kalır.

## Benim kararlarım

- **Okuma:** seçili model okur (dördünün de görsel parçası var). Resim tarayıcıda en çok 1280 piksele küçültülür.
  Resimli soruda araçlar kapatılır ve kısa bir talimat eklenir: denemede araçlar açıkken modeller fişteki toplamı
  okuyamadı, kapalıyken ikisi de doğru okudu. Yapıştırma ve sürükleyip bırakma da çalışır.
- **Belli çizim istekleri** ("uzayda bir kedi çiz", çizimden sonra "şapka taksın"): Tini isteği cümleden tanır, modele yalnızca
  İngilizce tarif yazdırır ve çizimi kendisi başlatır. Denemede küçük modeller aracı çağırmak yerine "çizdim" deyip
  çizmiyordu. Tanınmayan istekler için model `resim_ciz` aracını kullanır.
- **Eklenen resimler** `~/tini-ai/gorseller` içinde durur, "Yeni sohbet" silince silinir.
- **Çizim:** stable-diffusion.cpp (Vulkan derlemesi, sürümü ve özeti sabit) ve FLUX.2 klein 4B Q4 (Apache 2.0).
  Uygun ekran kartı varsa kartta 768 piksel, yoksa işlemcide 512 piksel.
- **İndirme** arka planda sürer, sohbet etmeye engel olmaz, kapanıp açılınca kaldığı yerden devam eder, özetle doğrulanır.
  Durumu ve silme düğmesi Model penceresinin altındadır.
- **Sesle istenince** resim bitince bilgisayarın resim göstericisinde açılır.
- **API** çizim yapamaz: indirme ekrandan izin ister.

## Sınırlar

- Program glibc 2.38 ister (Ubuntu 24.04, Debian 13, Fedora 39 ve sonrası). Eskisinde Tini bunu söyler, indirmez.
- 4 çekirdekli, kartsız makinede 512 piksellik bir resim 4 ile 8 dakika arasında sürdü. Kartlı makinede ölçülmedi.
- Çizim programı ağa bağlanmamalı (denemede bağlanmadı); kullanıcı veri yollayan bağlantıları istemiyor.

## Kapsam dışı

Var olan resmi düzenleme, ekrana bakma, sesle "şu dosyaya bak", telefon, API'den resim gönderme.
