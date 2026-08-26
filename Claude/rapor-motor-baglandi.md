# Rapor — Motor Bağlandı, Cihazda Çalıştı

Tarih: 2026-08-26
Commit: `ed76881` ve sonrası

---

## Özet

İndirme motoru gerçekten bağlandı ve uygulama **emülatörde çalıştırılıp
doğrulandı**. Artık gerçek YouTube verisi geliyor: kapak resmi, başlık, süre
ve gerçek dosya boyutları ekranda.

---

## Cihazda kanıtlanan şeyler

Emülatör kurup (API 36, x86_64) uygulamayı gerçekten çalıştırdım.

1. **Paketleme doğru.** Logcat'te python'un kendi `.so` dosyalarını
   çalıştırdığı görülüyor:
   `/data/data/com.albis.yt2mp/no_backup/youtubedl-android/packages/python/usr/lib/...`
   Yani `extractNativeLibs` + `useLegacyPackaging` ikilisi çalışıyor. Bu,
   planın en riskli varsayımıydı ve artık tahmin değil.
2. **Hiçbir depolama izni ekranı çıkmıyor.** minSdk 29 kararının amacı buydu.
3. **Gerçek veri geliyor.** yt-dlp çalıştı, `getInfo` döndü, mapper çalıştı,
   Coil kapak resmini yükledi. Ekran görüntüsü alındı.
4. **Paylaşım (Share) çalışıyor.** Başka uygulamadan link paylaşınca kutuya
   düşüyor ve otomatik aranıyor.
5. **Bildirim izni** yalnızca indirmeye basınca soruluyor — açılışta değil.

**Not:** İndirmenin sonuna kadar gitmesini göremedim; tam o sırada emülatör
grafik hatasıyla çöktü (`bad color buffer handle` — swiftshader yazılım
GPU'sunun sorunu, uygulamayla ilgisi yok). Dosyanın `Download/yt2mp/` altına
düştüğünü **henüz gözle görmedim**; kod yolu yazıldı ama bu adım doğrulanmadı.

---

## yt-dlp seçenekleri — masaüstünde gerçekten test edildi

Ezberden yazmak yerine yt-dlp 2026.08.19 kurup gerçek videoda denedim.

| Seçici | Sonuç |
|---|---|
| `bestaudio[ext=m4a]/bestaudio` | format 140, m4a, `mp4a.40.2` (AAC), 3.4 MB |
| `bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/…` | 399+140, 1080p, mp4 |
| `bestvideo[height<=720]…` | 398+140, 720p, mp4 |
| `--remux-video m4a` | geçerli seçenek, hata vermiyor |

### En önemli bulgu: `-x` kullanmıyoruz
yt-dlp dokümanı `-x --audio-format m4a`'nın **yeniden kodlama** yaptığını
söylüyor. CLAUDE.md "ffmpeg hiç çalışmasın" dediği için o yolu seçmedim.
Bunun yerine doğrudan format seçimi yapıyorum.

Gerçek indirmede ffmpeg günlüğü şunu gösterdi:
```
[VideoRemuxer] Not remuxing media file ...; already is in target format m4a
ffmpeg ... -vn -acodec copy ...
```
Yani remux **atlanıyor**, metadata gömme ise `-acodec copy` ile yapılıyor —
kopyalama, yeniden kodlama değil.

**Ölçtüm:** metadata'sız indirme 3908 ms, bizim seçeneklerle 3683 ms.
Fark yok. Yani M4A yolu gerçekten "indir ve bitir" hızında.
MP3 ise açıkça yeniden kodlama yapıyor ve arayüzde "converts first" yazıyor.

---

## Duraklat (Pause) düğmesi kaldırıldı

Kütüphanenin kaynağını okudum: `execute()` bir alt süreç başlatıyor ve
iptal `destroyProcessById` ile **süreci öldürerek** yapılıyor. Duraklatıp
devam ettirme diye bir şey yok.

Bu yüzden `Progress.Paused` durumunu modelden tamamen sildim. Çalışmayan bir
düğme koymaktansa hiç koymamak doğru. Kalanlar gerçek: **Stop** ve **Retry**.

Masaüstünde duraklatma var; orada indirmeyi Rust tarafı yönetiyor, burada
yönetmiyoruz. Bu bilinçli bir fark.

---

## Hata mesajları

yt-dlp'nin stderr'i terminal kullanıcısı için yazılmış. Kitle teknik
olmadığı için birkaç anlamlı durum düz dile çevriliyor, gerisi tek dürüst
cümleye iniyor:

- ağ hatası → "Couldn't reach the site. Check your connection and try again."
- video yok → "That video isn't available any more."
- özel video → "That one is private, so it can't be downloaded."
- yer yok → "Your phone is out of space."
- diğer → "That didn't work. Try again in a moment."

Hiçbirinde "yt-dlp", "codec", "extractor" geçmiyor.

---

## Emülatör (senin isteğin)

`INSTALL_FAILED_NO_MATCHING_ABIS` çözüldü:
- **debug** → `arm64-v8a` + `x86_64` (168 MB) — emülatöre kuruluyor
- **release** → sadece `arm64-v8a` (101 MB) — dağıtım bundan

Doğrulandı: `adb install` "Success" dedi ve uygulama açıldı.

### Pencerenin ekran dışında kalması
Emülatör penceresi yarısı ekran dışında açılıyordu. `~/.android/emulator-ui-settings.ini`
içine konum yazdım (80,40).

`tools/emulator.sh` bıraktım — emülatörü doğru ayarlarla açıp APK'yı kurup
uygulamayı başlatıyor. İki şeyi sabitliyor:
- `-gpu host` (swiftshader çöküyordu)
- `-window-x 80 -window-y 40` (pencere ekran dışında kalmasın)

Kullanımı: `tools/emulator.sh`

Şu an çalışan emülatör **yok**, hepsini kapattım.

---

## Kurulanlar

Bu aşamada makineye kurulanlar (CLAUDE.md "gerekeni kur" diyor):
- `cmdline-tools` → `Android/Sdk/cmdline-tools/latest`
- `system-images;android-36;google_apis;x86_64`
- AVD: `yt2mp_test`
- yt-dlp (python paketi) — sadece format seçicilerini test etmek için

---

## Yeni eklenen bağımlılık

`androidx.lifecycle:lifecycle-service` — foreground service'in yaşam
döngüsünü yönetmek için. Zaten kullandığımız lifecycle ailesinden, aynı
sürüm. Başka yeni bağımlılık yok.

---

## Hâlâ yapılmayanlar

- **İndirmenin sonu görülmedi.** Dosyanın gerçekten `Download/yt2mp/` altına
  düştüğü emülatör çökmesi yüzünden doğrulanamadı. Sıradaki ilk iş bu.
- Geçmiş (history) listesi — boş hali var, dolusu yok.
- Playlist.
- Logo (yer tutucu duruyor).
- Release imzalama.
- AI proxy'si — uygulama tarafı hazır, sunucu yok.

---

## Sıradaki adım

Emülatörü `tools/emulator.sh` ile açıp bir M4A indirmesini sonuna kadar
götürmek ve dosyanın Download/yt2mp altında oluştuğunu görmek.

---

# Ek — Cihazda tam doğrulama (12:47–12:55)

Emülatörü yeniden açıp indirmeyi **sonuna kadar** götürdüm. Önceki raporda
eksik kalan adım artık tamamlandı.

## Kanıtlanan şeyler

**Ses (M4A) indirmesi bitti.** Ekranda yeşil "Saved" göründü. Dosya:
```
/sdcard/Download/yt2mp/Rick Astley - ... (4K Remaster).m4a   3.452.153 bayt
```
MediaStore'a da kayıtlı (`relative_path=Download/yt2mp/`). Boyut, masaüstünde
yt-dlp ile indirdiğim dosyayla **birebir aynı**.

Dosyayı çekip inceledim: `aac`, stereo, 213,09 sn (3:33 — ekrandaki süreyle
aynı), 129 kbps. Yani **yeniden kodlanmamış**, YouTube'un AAC akışı olduğu
gibi kaydedilmiş. CLAUDE.md'nin asıl istediği buydu.

**Video indirmesi de çalışıyor.** Ses+video birleştirmesi doğru: tek mp4,
içinde hem görüntü hem ses, süre tam.

**Diğer doğrulananlar:** açık/koyu tema geçişi, ayarın kaydedilmesi, ayarlar
ekranı, geri dönüş, paylaşımla gelen linkin otomatik aranması, indirme
bildirimi.

## Bulup düzelttiğim gerçek hata: AV1 codec

İlk video indirmesi **AV1** ile geldi (21 MB). Bu bir hata çünkü:
- `[ext=mp4]` filtresi hem AV1 (398) hem H.264 (136) ile eşleşiyor
- ben "en küçüğü" seçtiğim için AV1 kazanıyordu
- **AV1 orta seviye telefonlarda donanımla çözülmez** — yazılıma düşer,
  görüntü takılır, pil biter

CLAUDE.md "orta seviye telefonda akıcı çalışsın, amiral gemisi varsayma"
diyor. Küçük dosya uğruna oynatılamayan video yanlış takas.

**Düzeltme:** `vcodec^=avc1` (H.264) artık ilk tercih; AV1/VP9 sadece H.264
yoksa. `MediaMapper` de aynı tercihle boyut hesaplıyor, yoksa ekranda yazan
boyut inen dosyayla tutmuyordu.

Doğrulandı — düzeltmeden sonra tekrar indirdim:
```
codec_name=h264   height=720   codec_name=aac   duration=213.09
```
Ekrandaki boyutlar da güncellendi: 720p 20.1 → 28.5 MB, 1080p 32.3 → 80.5 MB.
Bu sayılar artık gerçekten inen dosyanın boyutu.

## Emülatör notu

`-window-x` / `-window-y` bu emülatör sürümünde **geçersiz seçenek** —
`tools/emulator.sh` bu yüzden bir kez başlamadı, düzeltildi. Pencere konumu
`~/.android/emulator-ui-settings.ini` üstünden ayarlanıyor.

`-gpu host` ile çökme yaşanmadı (swiftshader çöküyordu).

## Şu an durum

Emülatör hâlâ açık. Kapatmak istersen pencereden kapatabilirsin.

Kalanlar: geçmiş listesi, playlist, logo, imzalama, AI proxy sunucusu.
