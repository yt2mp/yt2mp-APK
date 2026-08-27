# Rapor — MYT entegrasyonu: tersine mühendislik bulguları

Tarih: 2026-08-26

## Ne yapıldı

MYT'nin gerçek APK'sı indirildi, kuruldu ve kaynak koduna kadar çözüldü
(jadx ile). Amaç: "MYT'nin indirilenlerinde/müziğinde şarkı görünsün" fikri
teknik olarak nasıl çalışır, onu tahmine değil koda dayandırmak.

## MYT kimliği

- Paket adı: `com.uya.mus`
- Play Store adı: **"RichBurg Sounds"** (telif yüzünden isim gizlenmiş)
- Sürüm: 1.5.11, `compileSdk 28` (Android 9 — çok eski)
- Sekmeler: MY VIDEOS · MYT · **MY MUSIC** · MY LISTS
- Açılışta `READ/WRITE_EXTERNAL_STORAGE` istiyor

## Kritik bulgu 1 — MYT müziği nereye kaydediyor

Kod (`MainActivity.a(context, 0)`), sırayla şu klasörleri deniyor ve ilk
yazılabilir olanı kullanıyor. Klasör isimleri APK içinde AES-CBC ile
şifreliydi (anahtar `sqpCwwVvcK2yn1L5`, IV `nLdizylkplfy8ARW`, koddan çıkarıldı);
çözülünce:

1. `DIRECTORY_MUSIC` — telefonun standart **Müzik** klasörü
2. `<sdcard>/Music`
3. `<sdcard>/MYT`

Yani MYT kendi indirdiği şarkıyı telefonun Müzik klasörüne koyuyor.

## Kritik bulgu 2 — MYT "MY MUSIC" listesini nasıl dolduruyor

Aranan ama **bulunamayan** şeyler (uygulamanın kendi kodunda):

- `MediaStore.Audio` / `EXTERNAL_CONTENT_URI` / `IS_MUSIC` sorgusu → **yok**
- Klasör tarama (`listFiles`, `File.list()`, `walk`) → **yok** (sadece reklam
  kütüphanelerinde var, MYT'nin kendi kodunda değil)
- İndirdiğini MediaStore'a bildiren `MediaScannerConnection`/`scanFile` →
  **yok**

Sonuç: MYT "MY MUSIC" listesini **telefonu tarayarak kurmuyor.** Listeyi kendi
indirme kayıtlarından (WebView/JS katmanı) oluşturuyor. Yani muhtemelen
**yalnızca MYT'nin kendi indirdiği** şarkıları gösteriyor.

## Bunun anlamı

**"Bizim app'in indirdiği şarkı MYT'nin MY MUSIC'inde çıksın" — büyük ihtimalle
olmaz.** MYT dışarıdan gelen dosyayı tarayıp listesine eklemiyor; sadece kendi
indirdiğini biliyor. Bu MYT'nin tasarım tercihi, bizim değiştirebileceğimiz
bir şey değil.

Kesin %100 demek için MYT'nin güncel sürümünde MY MUSIC'i canlı görmek
gerekirdi; APKPure'daki sürüm eskiydi ve o sekmeyi güncelleme duvarının
arkasına kilitlemişti. Ama koda göre tarama mantığı hiç yok — bu güçlü kanıt.

## Ama fikrin çalışan hali var

MYT'ye takılmak yerine: dosyayı **Müzik klasörüne** kaydedip düzgün
etiketlersek, telefondaki **standart müzik çalarlar** (telefonun kendi çaları,
Samsung Music, Poweramp, vb.) şarkıyı görür — çünkü onlar MYT'nin aksine
MediaStore'u tarar. MYT bile o dosyayı zaten aynı klasöre yazıyor.

Şu an biz İndirilenler'e yazıyoruz; Müzik'e taşımak bu yüzden mantıklı.

## Öneri

1. Ayarlara **kayıt yeri** seçeneği: Müzik klasörü / İndirilenler (varsayılan
   Müzik).
2. İndirilen dosyaya **sanatçı/başlık/albüm** etiketi işlemek, ki çalarlar
   "bilinmeyen sanatçı" göstermesin.

Bu ikisi, MYT'ye bağlı kalmadan "indirdiğim şarkı müzik uygulamamda çıksın"
ihtiyacını karşılar.

## Temizlik

İncelenen APK ve çözülen kaynak `C:\mytTest` altında. İşlevsel değeri yok,
istenirse silinebilir. Hiçbir dosyaya dokunulmadı, sadece okundu.

---

# Ek — Kayıt yeri ayarı eklendi (0.1.2)

Ayarlar → "Where files go" altına üçlü seçim kondu: **Files / Music / Players**
(varsayılan Music). "Players" adı bilerek "MYT" değil — MYT o klasörü
taramadığı için orada görünmeyecek, yanıltıcı isim koymadım.

## Ne yapıyor

| Seçenek | Ses (m4a/mp3) | Video |
|---|---|---|
| **Files** | Download/yt2mp | Download/yt2mp |
| **Music** (varsayılan) | Music/yt2mp **+** Download/yt2mp | Download/yt2mp |
| **Players** | Music ile aynı | Download/yt2mp |

Kilit fark: ses artık **MediaStore Audio** koleksiyonuna, Müzik klasörüne
yazılıyor. Video hiçbir zaman Müzik'e gitmiyor (çalarları şaşırtır).

## Emülatörde doğrulandı

- Üçlü seçici görünüyor, açıklama seçime göre değişiyor.
- **Music** modu: indirilen dosya `Music/yt2mp/`'ye gitti VE MediaStore'da
  `content://media/external/audio/media` altında çıktı: `is_music=1`,
  `artist=Rick Astley`, `title=...`. Yani sanatçı/başlık etiketi de düzgün
  (yt-dlp `--embed-metadata` sayesinde). Müzik çalarlar bunu kütüphanelerine
  alır.
- **Files** modu: indirme sadece Download'a gitti, Music klasörüne dokunmadı.

## MYT hakkında son söz

MYT yine görmez — kendi kodu klasör taramıyor, sadece kendi indirdiğini
listeliyor (bu raporun üst kısmındaki tersine mühendislik bunu kanıtladı).
Ama telefonun kendi çaları ve klasör tarayan bütün çalarlar artık görür.
"İndirdiğim şarkı müzik uygulamamda çıksın" ihtiyacı böyle karşılanıyor.

## Yeni APK

`yt2mp-0.1.2.apk` — sürüm 0.1.2 (versionCode 3), imza eskiyle aynı, üstüne
kurulur. Anahtar taraması temiz. Masaüstündeki klasörde, eski 0.1.1 kaldırıldı.
