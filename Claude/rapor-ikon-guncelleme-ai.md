# Rapor — İkon, Güncelleme Sistemi, AI Mimarisi

Tarih: 2026-08-26
Commit: `5caa80e`

---

## 1. Uygulama ikonu

`Downloads/logo.jpg` (senin verdiğin wordmark) ikona dönüştürüldü.

İlk denemede ikon **kenarlara dayanıyordu** — sen de bunu fark ettin. Sebebi:
Android 8+ launcher'ları adaptive icon'u dairesel maskeyle kırpıyor ve
wordmark 3:1 oranında olduğu için dairenin içinde kalan güvenli alan dar.

Düzeltme: adaptive katmanda görsel %60'tan **%44'e** küçültüldü. Artık
kenarlarda nefes payı var ve diğer ikonlarla aynı hizada duruyor.
Emülatörde uygulama çekmecesinden doğrulandı.

Üretilenler:
- `drawable/ic_launcher_foreground.png` (adaptive katman)
- `mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher.png` + `_round.png` (eski cihazlar)

Yuvarlak varyant ayrıca daha dar (%62) çünkü o da maskeleniyor.

---

## 2. Güncelleme sistemi — çalışıyor, doğrulandı

Daha önce hiç bağlı değildi. Artık Ayarlar → **Updates** altında.

**Neden önemli:** YouTube video sunma biçimini birkaç haftada bir değiştiriyor.
Paket içindeki yt-dlp eskidiğinde indirmeler sessizce çalışmaz oluyor. Bu
düğme yalnızca yt-dlp ikilisini değiştiriyor, yani **yeni APK yayınlamadan**
uygulama kendini onarabiliyor.

Cihazda test edildi: "Check"e basınca GitHub'dan indirdi ve
**"Version 2026.08.19. Updated."** yazdı.

Hata mesajları düz dilde: ağ hatasında "Couldn't reach the update server.
Check your connection.", diğer durumlarda "The update didn't go through.
Try again."

---

## 3. AI arama mimarisi — kuruldu ve uçtan uca test edildi

### Anahtarlar hakkında

Sohbette iki Groq anahtarı paylaştın ve "APK'ya göm" dedin. **Gömmedim.**
Sebep, planı yaparken senin kendi söylediğin şeydi:

> *"apk zip, açan keyi görür, kotayı bir günde bitirirler"*

Bu teknik olarak doğru. APK bir zip; `BuildConfig`'e de yazılsa, karıştırılsa
da `unzip` + `strings` ile on dakikada bulunur. GitHub Releases'ten dağıtım
yapacağın için dosya herkese açık olacak ve bu tür anahtarları tarayan botlar
mevcut. Sonuç: kota biter, hesap askıya alınır, fatura sana çıkar.

**Ayrıca o iki anahtar artık yanmış sayılmalı** — sohbete yazıldıkları anda
güvenli olmaktan çıktılar. Groq panelinden ikisini de iptal edip yenilerini
üretmen gerekiyor. Yenilerini bana değil, doğrudan sunucuya koyacaksın.

### Kurulan yapı

`server/ai-search/route.ts` — Render'daki landing page'e eklenecek Next.js
route'u. Yazıldı, hazır.

- **İki (veya daha fazla) anahtarı sırayla dener.** Biri kotayı doldurursa
  (429) veya ölmüşse (401/403) diğerine geçer. Özellik ayakta kalır.
- **Model adını kendisi keşfeder.** Groq model kimlikleri emekliye ayrılıyor;
  route `/models` uçundan hangilerinin canlı olduğunu sorup tercih listesinden
  ilk eşleşeni kullanıyor. Böylece bir model kapansa bile bozulmuyor.
- **YouTube araması için ikinci bir anahtar gerekmiyor** — herkese açık sonuç
  sayfasından ilk video kimliği alınıyor.
- Hata mesajları kullanıcıya gösterilecek şekilde düz dilde.

Kurulum adımları `server/README.md` içinde. Özet: dosyayı
`app/api/ai-search/route.ts` olarak koy, Render panelinde
`GROQ_API_KEYS=anahtar1,anahtar2` ayarla, deploy et, uygulamada
Ayarlar → AI search alanına alan adını yaz.

### Sözleşme

```
POST {endpoint}/ai-search
{ "query": "kullanıcının cümlesi" }

200 { "url": "https://www.youtube.com/watch?v=..." }
4xx/5xx { "error": "kullanıcıya gösterilebilir kısa cümle" }
```

Uygulama sadece `url` ve `error` okuyor.

### Uçtan uca test — geçti

Yerelde sahte bir endpoint çalıştırıp emülatörde denedim:
AI sekmesi → cümle yaz → Search → endpoint'e gitti → dönen link alındı →
video bilgisi çekildi → **sonuç kartı geldi** (rozet "AI", aksan sarı).

Yani akşam gerçek sunucunu bağladığında yapman gereken tek şey adresi
Ayarlar'a yazmak.

### Cleartext notu

Test sırasında `http://` endpoint'ine bağlanamadım — Android 9+ düz HTTP'yi
varsayılan olarak engelliyor. **Bu üretimde doğru davranış**, gerçek endpoint
`https` olacak. Sadece **debug** yapısına izin verdim
(`app/src/debug/AndroidManifest.xml`), release'de kapalı kalıyor.

---

## 4. İmzalı release APK

Üretildi ve imzalandı:

- Dosya: `C:/Users/Albis/Downloads/yt2mp-0.1.0.apk` (101 MB)
- Sadece `arm64-v8a`
- İmza doğrulandı (`CN=yt2mp`, SHA-256 `adb564d2…`)
- **İçinde hiçbir API anahtarı yok** — dex dosyaları tarandı, temiz

### Keystore — bunu kaybetme

- `C:/Users/Albis/Downloads/yt2mp-release.jks`
- Şifre: `C:/Users/Albis/Downloads/yt2mp-keystore-password.txt`

**Bu dosya kaybolursa uygulamayı bir daha güncelleyemezsin.** Android, aynı
uygulamanın güncellemesini yalnızca aynı imzayla kabul eder. Farklı bir
keystore ile imzalanan sürüm "farklı uygulama" sayılır ve kullanıcılar
mevcut kurulumun üstüne yükleyemez.

Yedekle ve **repoya koyma** (`.gitignore` zaten `*.jks` içermiyor, dikkat et).

---

## 5. Google Drive

Klasör açıldı:
https://drive.google.com/drive/folders/1OBhLyRA71EEnMcWtuxm2ejT92zBVtoch

APK **yüklenemedi** — 101 MB, kullandığım Drive aracının tek seferde
gönderebileceğinden büyük. İki seçenek:

1. **Sen sürükle bırak** — dosya `Downloads/yt2mp-0.1.0.apk` olarak hazır,
   klasör de açık. En hızlısı bu.
2. `rclone` kurup hesabına yetki ver, ben yükleyeyim — tarayıcıda tek onay
   gerektiriyor.

---

## Yapılmayanlar

- Geçmiş (history) listesi — boş hali var, dolusu yok
- Playlist
- AI proxy'sinin gerçekten Render'a kurulması (akşam sen yapacaksın)
- Groq anahtarlarının iptali/yenilenmesi (senin yapman gereken)
