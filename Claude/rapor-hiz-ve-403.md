# Rapor — Yavaş fetch araştırması ve çıkan büyük hata

Tarih: 2026-08-27
Sürüm: 0.1.3 (versionCode 4)

Sen "ilk fetch 10 saniye sürüyor" dedin. Ölçtüm. Yavaşlığın sebebini buldum,
**ama araştırırken çok daha ciddi bir hata çıktı** — onu da düzelttim.

---

## 1) Asıl mesele: temiz kurulumda indirmeler hiç çalışmıyordu

Bu, hız sorunundan önemli.

APK'nın içine gömülü indirme motoru (yt-dlp 2025.11.12) **YouTube tarafından
artık reddediliyor.** Cihazda ölçüldü:

| Motor | Video bilgisi | Dosyayı indirme |
|---|---|---|
| Pakettekli (2025.11.12) | çalışıyor | **HTTP 403 Forbidden** |
| Güncel (2026.08.19) | çalışıyor | **çalışıyor** |

Yani yeni kuran biri: linki yapıştırıyor, kart geliyor (her şey yolunda
görünüyor), indirmeye basıyor → "That didn't work". Uygulama bozuk görünüyor.

Bunu senin telefonunda görmemenin sebebi motoru daha önce elle güncellemiş
olman. Sıfırdan kuran herkes bu duvara çarpardı.

### Düzeltme

Uygulama ilk açılışta motoru **kendi kendine, sessizce** güncelliyor artık
(`Updater.updateOnFirstRunIfNeeded`). Ekranda spinner/mesaj yok.

- Kurulum başına bir kez çalışıyor.
- Başarısız olursa (ilk açılışta internet yoksa) işaretlenmiyor, sonraki
  açılışta tekrar deniyor.
- İndirme, güncelleme sürüyorsa onu bekliyor — yoksa eski motorla başlayıp
  403 alırdı.

**Doğrulandı:** uygulama sıfırlandı → ilk açılışta motor dosyası 3.170.726 →
3.072.469 bayta düştü (yani gerçekten yenilendi) → sonra indirme **başarılı**
(`Music/yt2mp/Katy Perry - Roar.mp3`, 8.6 MB). 403 yok.

---

## 2) Senin sorduğun yavaşlık

Ölçüm (cihazda, her seferinde farklı video — aynı videoda önbellek yanıltıyor):

| Adım | Süre |
|---|---|
| Python'un açılması | 115 ms |
| yt-dlp'nin yüklenmesi | ~1.4 sn (sabit maliyet) |
| YouTube'a sorma | kalan kısım |

Varsayılan ayarla yt-dlp YouTube'a **televizyon** gibi soruyor. YouTube buna
"UNPLAYABLE" diyor, o yüzden ikinci bir istemciyle baştan deniyor; ayrıca
YouTube'un dev **player JavaScript** dosyasını indiriyor. İkisi de boşa gidiyor.

Uygulama artık video bilgisini çekerken `android_vr` istemcisini kullanıyor —
bu iki adımı da atlıyor.

| Video | Önce | Sonra |
|---|---|---|
| 1G4isv_Fylg | 9.6 sn | 5.6 sn |
| 60ItHLz5WEA | 8.5 sn | 6.1 sn |

Yaklaşık **%35 daha hızlı** ve kalite seçenekleri **aynı** (144p–1080p hepsi
duruyor; bunu format listelerini karşılaştırarak doğruladım).

### Denenip elenen yol (önemli)

Önce `android` istemcisini denedim: daha da hızlıydı (5.6 sn) **ama en fazla
360p** veriyordu — 720p/1080p/4K kayboluyordu. Hız için kaliteyi feda etmek
kabul edilemez, o yüzden `android_vr`'de karar kıldım.

Ayrıca bu hızlı istemciyi **indirmeye uygulamadım**: denediğimde indirme 403
alıyordu (bağlantılar istemciye özel imzalı). Yani listeleme ve indirme farklı
yetki istiyor. Kartta yazan boyutun gerçek indirmeyle aynı kaldığını ayrıca
kontrol ettim: aynı format (140), aynı bayt (4.357.281) — tutarsızlık yok.

`--no-update` de eklendi: paketteki motor 90 günden eski olduğu için her
çalıştırmada kullanıcının yapamayacağı bir "güncelle" uyarısı basıyordu.

---

## Neden hâlâ 5-6 saniye, "diğer siteler gibi" anında değil

Dürüst cevap: mimari farkı.

Web siteleri isteği **kendi sunucularında** işler — sunucu YouTube'a sorar,
sonucu önbelleğe alır, aynı videoyu bin kişi isteyince bir kez sorar. Bizde
her şey telefonda oluyor: Python başlıyor, yt-dlp yükleniyor, YouTube'a
sorulup cevap çözülüyor. Karşılığında hiçbir şey sunucuya gitmiyor, kayıt
tutulmuyor, kota yok.

Kalan ~1.4 saniye Python+yt-dlp'nin açılışı ve bu paketleme biçiminde
kaçınılmaz. Geri kalanı ağ.

---

## Test edilenler (0.1.3)

- Temiz kurulum → otomatik güncelleme → indirme başarılı (403 yok)
- Fetch: birden fazla videoda ~6.5 sn (önce ~10 sn)
- Sonuç kartı: başlık, süre, M4A/MP3, 1080p–360p hepsi doğru
- M4A indirme → `Music/yt2mp/` altında dosya oluştu
- Kayıt yeri ayarı (Files/Music/Players) bozulmadı
- Lint temiz

## Yeni APK

`yt2mp-0.1.3.apk` — imza eskiyle aynı (`adb564d2…`), üstüne kurulur.
Anahtar taraması temiz. Masaüstündeki klasörde; 0.1.2 kaldırıldı.

## Hâlâ açık

- Playlist (bir önceki raporda anlatıldı — hâlâ ilk videoyu alıyor)
- Geçmiş listesi
- AI proxy'sinin Render'a kurulması
- Groq anahtarlarının iptali

---

# Ek — Uygulamanın kendini güncellemesi (0.1.4)

Sen "update'e basınca insanlar masaüstündeki gibi yeni sürümü alsın" dedin.
Masaüstünün kodunu okudum (`app-tauri/src/lib/updater.ts` +
`tauri.conf.json`): GitHub Releases'e bakıyor, bulursa **soruyor**, kullanıcı
basınca kuruyor. Aynısını kurdum.

## Şimdi Ayarlar'da iki ayrı satır var

| Satır | Ne günceller |
|---|---|
| **yt2mp** | Uygulamanın kendisi (yeni sürüm) |
| **Downloader** | İçindeki indirme motoru (yt-dlp) |

Önceden sadece ikincisi vardı; senin istediğin birincisiydi.

## Nasıl çalışıyor

1. "Check" → GitHub'daki son sürüme bakar.
2. Yenisi varsa satırda *"Version 0.1.4 is available."* yazar ve düğme
   **Update** olur. (Masaüstündeki gibi: bakmak ile kurmak ayrı adım,
   kullanıcı onaylamadan 100 MB inmez.)
3. "Update" → APK'yı indirir, yüzde canlı görünür, sonra Android'in kendi
   kurulum ekranı açılır. Kullanıcı "Update"e basar, biter.

## Android'in getirdiği tek fark

Masaüstü kendini sessizce değiştirebiliyor; **Android bunu yapamaz.** Play
dışından gelen her kurulum kullanıcı onayından geçer, bu sistem kuralı. İlk
seferde ayrıca "bu uygulamanın kurulum yapmasına izin ver" ekranı çıkar.

Buna göre iki şey ekledim:
- İzin verilmemişse satırda düz dille yazıyor: *"Allow yt2mp to install apps,
  then press Update again."* — kullanıcı takılıp kalmıyor.
- İnen dosya sürüm adıyla saklanıyor. İzin ekranından dönünce **aynı dosya
  kullanılıyor**, 100 MB yeniden inmiyor. (İlk denememde iniyordu; testte
  görüp düzelttim.)

## Uçtan uca test edildi

Emülatörde, 0.0.9 kurulu (release imzalı) → Check → *"Version 0.1.3 is
available"* → Update → indirdi → kurulum ekranı → onay → **versionCode 1'den
4'e, versionName 0.0.9'dan 0.1.3'e yükseldi.** Log: "Marking session as
applied", hata yok.

Ara testte bir kez `INSTALL_FAILED_UPDATE_INCOMPATIBLE` aldım: kurulu olan
debug imzalı, inen release imzalıydı. Bu testin kendi kurgusundan kaynaklı;
gerçek kullanıcıda iki taraf da aynı anahtarla imzalı olduğu için çıkmaz —
aynı imzayla tekrarlayınca sorunsuz yükseldi.

## GitHub Releases

Depoda hiç release yoktu, yani güncelleme sisteminin bakacağı yer boştu.
`v0.1.3` yayınlandı ve APK'sı eklendi; `v0.1.4` de yayınlanıyor. Bundan sonra
her yeni sürümü buraya koyman yeterli — uygulamalar orayı okuyor.

## Yeni APK

`yt2mp-0.1.4.apk` — imza aynı, üstüne kurulur, anahtar taraması temiz.
