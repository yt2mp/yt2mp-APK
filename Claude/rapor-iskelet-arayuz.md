# Rapor — İskelet + Arayüz Aşaması

Tarih: 2026-08-26
Commit'ler: `b2c949a`, `7d97fed` (main'e push edildi)

---

## Ne yapıldı

Boş repodan derlenen, kurulabilir bir APK'ya gelindi. Arayüz masaüstü
sürümün tasarım sistemiyle kuruldu ve ekran görüntüsü olarak render edilip
gözle doğrulandı. İndirme motoru henüz bağlı değil — ekranlar sahte veriyle
sürülüyor.

APK: `app/build/outputs/apk/debug/app-debug.apk` — **118 MB**, sadece arm64.

---

## Doğrulanan teknik gerçekler (ezberden değil, kaynaktan)

### youtubedl-android sürümü
- README **bayat**: `0.16.0` diyor. GitHub tags `0.17.2`'de durmuş.
- Maven Central'daki gerçek son sürüm: **0.18.1** (`lastUpdated 2025-11-16`).
  `library`, `ffmpeg`, `aria2c`, `common` dördü de bu sürümde mevcut.
- Kütüphane Kotlin'e geçmiş; README'deki Java örnekleri geçersiz.
  Gerçek API: `YoutubeDL` bir `object`, `execute()` callback'i
  `DownloadProgressCallback` arayüzü değil **Kotlin lambda**
  (`(Float, Long, String) -> Unit`).
- `aria2c` alınmadı (APK'yı şişirir, tek dosya indirmede kazancı yok).

### Paketleme
`extractNativeLibs="true"` + `jniLibs.useLegacyPackaging = true` ikisi de kondu.
Kütüphane python/ffmpeg/yt-dlp ikililerini `nativeLibraryDir`'den çalıştırıyor.

APK içinde `.so` dosyaları **sıkıştırılmış** görünüyor — bu **doğru** ve
beklenen davranış. `extractNativeLibs=true` iken sistem kurulum anında
dosyaları diske açıyor, yani çalıştırılabilir hale geliyorlar. Sıkıştırılmamış
saklama ancak `useLegacyPackaging=false` seçilirse gerekiyor, ki o zaman da
dosyalar diske açılmıyor ve bu kütüphane çalışmıyor. Google dokümanından
doğrulandı.

### Toolchain — planda yazandan farklı, sebebiyle
Makinede **sadece JDK 25** var (Android Studio'nun kendi JDK'sı, `jbr`).
Ayrı bir JDK 17 kurulu değil.

- Plan AGP 8.13.2 diyordu. AGP 8.x JDK 25 üzerinde çalışmıyor.
- **AGP 9.3.2 + Gradle 9.7.1** kullanıldı; bu ikili JDK 25'te sorunsuz çalışıyor.
- AGP 9'da `org.jetbrains.kotlin.android` eklentisi **kaldırıldı** — Kotlin
  desteği AGP'nin içinde. Sadece Compose derleyici eklentisi ayrı duruyor.
- `compileSdk`/`targetSdk` **36 değil 37** oldu: Compose BOM 2026.08.00
  bağımlılıkları en az API 37'ye derlenmiş olmayı şart koşuyor. Platform 37
  zaten kuruluydu.

`minSdk = 29` planlandığı gibi — depolama izni ekranı hiç çıkmasın diye.

---

## Arayüz — gözle doğrulandı

Cihaz veya emülatör bağlı olmadığı için ekranları tahmin etmek yerine
**Compose Preview Screenshot Testing** kuruldu ve ekranlar PNG olarak
render edildi. Görseller:
`app/src/screenshotTestDebug/reference/.../PreviewsKt/`

Render sonucu masaüstü ekran görüntüsüyle karşılaştırıldı ve tutuyor:
- M4A dolu hap olarak duruyor, MP3 hemen altında sessiz satır
- Boyutlar mono tabular sütunda alt alta hizalı
- Aktif sekme hem aksan renkli hem altı çizili (renk tek sinyal değil)
- Bozuk kaynaklar (TikTok/Instagram) sarı nokta + açıklama notu ile işaretli
- Açık ve koyu tema ikisi de doğru

### Render'ın ortaya çıkardığı iki gerçek hata (düzeltildi)
1. **Boş haldeki "Fetch" butonu bozuk görünüyordu.** Aksan rengini %40
   saydamlıkla basıyordum; koyu zeminde çamurlu bordo bir kutu çıkıyordu ve
   "arızalı" gibi duruyordu. Boş kutu normal açılış hali, hata değil — buton
   artık nötr yüzey renginde sessizce bekliyor.
2. **Boyut sütunu hizasızdı.** MP3 satırıyla video satırlarının sağ kenarı
   farklı yerlere düşüyordu, yani "alt alta karşılaştır" fikri bozuluyordu.
   Not alanı boşluğu emecek şekilde düzeltildi.

Bunları ekranı görmeden fark etmem mümkün değildi.

### Lint'in yakaladığı gerçek hata (düzeltildi)
`clickableNoRipple` her yeniden çizimde yeni bir `MutableInteractionSource`
üretiyordu. `remember` ile sabitlendi. Ayrıca sayı biçimlendirme sabit
locale'e bağlandı (ondalık ayracı telefona göre değişmesin, sütun bozulmasın).

`lintDebug` şu an temiz. İki kontrol bilinçli kapatıldı: `ChromeOsAbiSupport`
(arm64-only kasıtlı) ve `ObsoleteSdkInt` (adaptive icon `-v26` klasör
niteleyicisi olmadan çözülmüyor; lint'in önerisi burada yanlış).

---

## AI sekmesi — anahtar telefonda değil

Senin kararın uygulandı. Uygulama içinde hiçbir sağlayıcı anahtarı yok;
`AiSearchClient` yalnızca senin endpoint'ine `POST {endpoint}/ai-search`
atıyor ve dönen `url`'i normal indirme akışına sokuyor.

- Endpoint URL'i `BuildConfig.AI_ENDPOINT` (şu an boş) + DataStore'da
  değiştirilebilir. Sunucuyu yazınca APK'yı yeniden derlemeden test edilebilir.
- URL boşken sekme açılıyor, giriş pasif, düz dille "henüz açık değil" diyor.
  **Çökmüyor.**
- Ağ katmanı için yeni bağımlılık eklenmedi (`HttpURLConnection` + `org.json`).

**Doğrulandı:** APK'nın dex dosyaları anahtar biçimli dizgiler için tarandı
(`gsk_`, `sk-`, `AIza`), hiçbir eşleşme yok.

Ayrıca doğruladım: masaüstü reposunda `app/api/` route'u gerçekten yok, yani
endpoint henüz yazılmamış. Proxy'yi ayrı konuşacağız, sunucu tarafına
dokunmadım.

---

## Eklenen bağımlılıklar

Listede olmayan tek şey **Coil 3.5.0** idi ve onu sen onayladın (küçük resim).

Buna ek olarak **`com.android.compose.screenshot`** eklentisi eklendi
(`0.0.1-alpha16`). Bu bir test aracı — uygulamanın içine girmiyor, APK'da yer
kaplamıyor. Ekranları görüntü olarak almak için kullanıldı. İstemezsen
kaldırırım, ama cihaz olmadan arayüzü doğrulamanın tek yolu buydu.

---

## Planla arasındaki farklar

| Konu | Plan | Gerçek | Sebep |
|---|---|---|---|
| AGP | 8.13.2 | 9.3.2 | Makinede sadece JDK 25 var, AGP 8 çalışmıyor |
| Gradle | (belirtilmemiş) | 9.7.1 | AGP 9.3 en az 9.5 istiyor |
| compileSdk/targetSdk | 36 | 37 | Compose BOM 2026.08 API 37 şart koşuyor |
| kotlin-android eklentisi | vardı | kaldırıldı | AGP 9'da Kotlin dahili |
| Motor testi | sonraya | sonraya | senin kararın, yapılmadı |
| İkon | yer tutucu | yer tutucu | senin kararın |

---

## Yapılmayanlar (bilerek)

- `YoutubeDL.init()` çağrılmıyor — motor testi sonraya bırakıldı (senin kararın).
  Kütüphane bağımlılık olarak duruyor ve APK'ya giriyor.
- Gerçek indirme, MediaStore'a yazma, foreground service, bildirim.
- Geçmiş (history) listesi — şimdilik sadece boş hali var.
- Ayarlar ekranı — henüz yazılmadı, tema değişimi üst çubuktaki düğmede.
- Playlist.
- Release imzalama.

---

## Sıradaki adım için açık kalanlar

1. **Cihazda görme.** Makinede ne bağlı telefon ne de kurulu emülatör var.
   APK derlendi ve paketlemesi doğrulandı ama gerçek cihazda **açılmadı**.
   Telefonu bağlarsan kurup bakarım.
2. **Logo** — hazır olunca.
3. **AI proxy sözleşmesi** — sunucuyu yazarken `{ "query": ... }` →
   `{ "url": ... }` şeklini netleştiririz.
4. **CLAUDE.md'deki `minSdk 26`** satırı hâlâ eski; 29 olarak güncellemek
   istersen söyle.
