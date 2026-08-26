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
