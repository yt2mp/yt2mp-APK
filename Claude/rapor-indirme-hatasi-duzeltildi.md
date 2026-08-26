# Rapor — "That didn't work" hatası: sebep ve çözüm

Tarih: 2026-08-26
Sürüm: 0.1.1 (versionCode 2)

---

## Belirti

MP3 ve M4A — yani **her iki ses formatı da** — "That didn't work. Try again in
a moment." mesajıyla başarısız oluyordu. Video da aynı sebepten etkileniyordu.

## Gerçek sebep

Hata mesajı yanıltıcıydı: indirme aslında **başarılı oluyordu**. Çöken şey son
adım, yani dosyayı düzenleyen ffmpeg'di.

Kütüphane `libffmpeg.so` dosyasını uygulamanın native klasörüne koyuyor, ama
onun ihtiyaç duyduğu yardımcı kitaplıkları (`libavcodec`, `libavdevice`,
`librubberband` …) **bambaşka bir klasöre** açıyor ve o klasörü çalıştırma
yoluna hiç eklemiyor. Sonuç, cihazda birebir doğrulandı:

```
CANNOT LINK EXECUTABLE ".../libffmpeg.so":
library "libavdevice.so.61" not found
```

yt-dlp, ffmpeg'in var olup olmadığını **çalıştırıp sürüm satırını okuyarak**
anlıyor. Başlayamayan bir ikili ile hiç olmayan bir ikili onun için aynı şey.
Bu yüzden şunu yazıp duruyordu:

```
ERROR: Postprocessing: ffmpeg not found.
Please install or provide the path using --ffmpeg-location
```

Yani: dosya iniyordu, son adımda ffmpeg çalışamıyordu, dosya çöpe gidiyordu ve
kullanıcı "olmadı" mesajı görüyordu.

**Neden M4A'da da oldu?** M4A yolu dönüştürme yapmıyor ama yt-dlp yine de
`FixupM4a` ve `--embed-metadata` adımlarını çalıştırıyor; ikisi de ffmpeg
istiyor. Dolayısıyla "hızlı yol" da aynı duvara çarpıyordu.

Not: bu bir kütüphane eksiği, bizim kodumuzun hatası değil. Güncelleme sistemi
ya da format seçimi ile ilgisi yok — ikisi de doğru çalışıyordu.

## Çözüm

`download/FfmpegBridge.kt` eklendi. Her indirmeden önce iki küçük sarmalayıcı
betik yazıyor: eksik klasörleri yola ekleyip gerçek ikiliyi çalıştırıyorlar.
`--ffmpeg-location` bu betiklerin klasörünü gösteriyor.

Betikler her seferinde yeniden yazılıyor — uygulama güncellenince native
klasörün adı değiştiği için eski bir betik olmayan bir yeri gösterirdi.

ffmpeg gerçekten yoksa seçenek hiç eklenmiyor; bozuk bir yol geçirmektense
yt-dlp kendi kararını versin.

## Hata mesajı da düzeltildi

Bu durum artık genel mesaja düşmüyor:

> "The file downloaded but couldn't be converted. Try M4A instead."

Sebebi: dosya inmişti, sadece dönüştürme adımı patlamıştı. "Tekrar dene" demek
yanlış yönlendirmeydi — aynı hata tekrar edecekti.

---

## Doğrulama — emülatörde, gerçek uygulama üzerinden

Uygulama silinip sıfırdan kuruldu, arayüzden tıklanarak test edildi.

| Test | Sonuç |
|---|---|
| M4A | **Saved** |
| MP3 | **Saved** |
| 720p video | **Saved** |

İnen dosyalar `Download/yt2mp/` altında ve içerikleri kontrol edildi:

| Dosya | İçerik | Süre |
|---|---|---|
| `.m4a` | AAC 129 kbps, 44.1 kHz stereo | 213.09 sn |
| `.mp3` | MP3 264 kbps, 48 kHz stereo | 213.04 sn |
| `.mp4` | H.264 720p + AAC | 213.09 sn |

Üçü de tam uzunlukta, yani kırpılmış ya da yarım dosya yok. MP3 gerçekten
yeniden kodlanmış (ffmpeg'in LAME desteği çalışıyor), M4A ise hiç dokunulmadan
kaydedilmiş — tasarlandığı gibi.

Ayrıca cihazda doğrulandı:
- ffmpeg 7.1.1 ve ffprobe artık sorunsuz çalışıyor
- yt-dlp 2026.08.19 ve JS motoru (quickjs) çalışıyor
- Lint temiz

---

## Yeni APK

- `C:/Users/Albis/Desktop/yt2mp-APK/yt2mp-0.1.1.apk`
- Sürüm 0.1.1 (versionCode 2), sadece arm64
- İmza **eskisiyle aynı** (`adb564d2…`) → mevcut kurulumun üstüne yüklenir,
  silmeye gerek yok
- İçinde API anahtarı yok (tarandı, temiz)

Eskisi (bozuk olan) masaüstünden kaldırıldı, yedeği burada:
`…/scratchpad/backup-before-ffmpeg-fix/yt2mp-0.1.0-BROKEN.apk`

---

## Değişmeyenler

- Anahtarlar hâlâ APK'ya gömülü değil, sunucuda kalıyor
- Güncelleme sistemi aynı, çalışıyor
- Format seçimi (H.264 tercihi, M4A varsayılanı) aynı

## Hâlâ yapılmadı

- Geçmiş (history) listesi
- Playlist
- AI proxy'sinin Render'a kurulması
- Groq anahtarlarının iptal edilip yenilenmesi

---

# Ek — Güncelleme sistemi kontrolü (0.1.1 üzerinde)

Soru: "app içinden update çalışır mı?" Yanıt: **evet, çalışıyor.** Emülatörde
0.1.1 kurulup arayüzden test edildi.

## Sonuç

| Adım | Sonuç |
|---|---|
| Ayarlar → Check | Çalıştı |
| İndirilen motor dosyası değişti mi | **Evet** (3.170.726 → 3.072.469 bayt) |
| Ekranda yazan | "Version 2026.08.19. Updated." |
| Güncellemeden **sonra** video bilgisi çekme | Çalıştı |
| Güncellemeden **sonra** MP3 indirme | **Saved** — 213.04 sn, 264 kbps, stereo |

Yani güncelleme gerçekten yeni motoru indiriyor (dosya boyutunun değişmesi
bunun kanıtı) ve indirdiği yeni motorla indirme yapmak da sorunsuz.

Bu ikisinin ayrı ayrı doğrulanması gerekiyordu çünkü ffmpeg düzeltmesi
uygulamanın kendi dosyalarına dokunuyor, güncelleme ise motoru değiştiriyor.
Birbirlerini bozmuyorlar: güncelleme sadece motoru değiştiriyor, ffmpeg
köprüsü her indirmede yeniden kuruluyor.

## Yol boyunca fark edilen bir tuhaflık

Uygulamayı silip yeniden kurduğumda, hiçbir şeye basmadan önce ekranda zaten
"Version 2026.08.19. Updated." yazıyordu — oysa diskteki motor eski olan
paketten gelendi.

Sebep: Android'in otomatik yedekleme özelliği, uygulama silinip tekrar
kurulduğunda ayar dosyalarını geri yüklüyor. Kütüphane motor sürümünü orada
saklıyor. Motorun kendisi geri gelmiyor (o yedeklenmeyen bir klasörde), ama
sürüm bilgisi geliyor. Sonuç: numara doğru görünüyor, dosya eski.

**Bu sadece "sil ve yeniden kur" durumunda oluyor**, normal kullanımda ya da
üstüne güncelleme yüklemede olmuyor. Etkisi de sınırlı: yanlış bir sürüm
numarası gösteriliyor, indirme bozulmuyor; Check'e basınca kendini düzeltiyor.

Şimdilik dokunmadım çünkü bu davranış kütüphanenin kendi sayaç mantığında ve
düzeltmesi güncelleme akışını değiştirmeyi gerektiriyor — bugünkü asıl hatayla
ilgisi yok. Not olarak duruyor; istersen ayrıca ele alırız.

---

# Ek 2 — Mix ve playlist davranışı (0.1.1'de test edildi)

## Kısa cevap

- **Mix linkleri (`list=RD…`) düzgün çalışıyor.**
- **Playlist linkleri düzgün çalışmıyor** — çökmüyor ama yanlış davranıyor.

## Test sonuçları

| Link tipi | Sonuç |
|---|---|
| Normal video (`watch?v=…`) | Doğru |
| **Mix** (`watch?v=…&list=RD…`) | **Doğru** — sadece o videoyu alıyor |
| Playlist içindeki video (`watch?v=…&list=PL…`) | Doğru — sadece o videoyu alıyor |
| **Sadece playlist** (`playlist?list=PL…`) | **Yanlış** — aşağıya bak |

## Playlist'te ne oluyor

19 videoluk bir playlist linki denendi. İki sorun var:

**1. Sessizce yanlış videoyu veriyor.** Uygulama playlist'in
**ilk videosunu** çekip sanki sen onu istemişsin gibi gösteriyor. Ekranda
playlist olduğuna dair hiçbir işaret yok; kullanıcı 19 şarkılık listeyi
indirdiğini sanıp tek video alıyor. Yanlış cevabı doğru cevap gibi
göstermek, hata vermekten daha kötü.

**2. Çok uzun sürüyor.** 19 videoluk listede ~3 dakika döndü. Sebep:
uygulama `--no-playlist` diyor ama YouTube'un playlist sayfası için bu
yeterli olmuyor; motor listedeki videoları **tek tek** açıyor. 200 videoluk
bir listede bu pratikte hiç bitmiyor (yerelde denendi, zaman aşımına uğradı).
Bu sırada ekranda sadece dönen bir halka var.

## Ayrıca: arayüz yalan söylüyor

Giriş kutusunun altında şu yazıyor:

> "youtube.com/watch?v=…  ·  **or a playlist link**"
> "Paste a video **or playlist** link to pull the audio or the video."

Yani arayüz playlist desteklediğini **söylüyor**, ama kod her istekte
`--no-playlist` gönderiyor. Bu ikisi çelişiyor. Planda playlist zaten
"sonraya bırakıldı" diye işaretliydi; metin ondan kalmış.

## Öneri (senin kararın, ben dokunmadım)

Sırasıyla, en ucuzdan en pahalıya:

1. **Metni düzelt** — playlist vaadini kaldır. Beş dakikalık iş, yalanı bitirir.
2. **Playlist linkini tanı ve düz dille söyle** — "Bu bir liste linki. Şimdilik
   tek tek video indirebiliyorum." Kullanıcı ne olduğunu anlar, 3 dakika
   boşuna beklemez.
3. **Gerçek playlist desteği** — liste ekranı, seçim, sıraya alma. Asıl iş bu
   ve zaten planda "sonraya" denmişti.

En azından 1 ve 2 yapılmalı; şu anki hali kullanıcıyı yanıltıyor.
