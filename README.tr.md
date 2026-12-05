<div align="center">

<img src="docs/icon.png" alt="yt2mp" width="96" height="96">

# Android için yt2mp

**Linki yapıştır, dosyayı al, telefonunda.**
[yt2mp](https://github.com/yt2mp/yt2mp)'nin Android sürümü: YouTube, Spotify, TikTok,
Instagram, X ve Twitch'ten indirir, dosya çevirir; hesap yok, reklam yok.

[![sürüm](https://img.shields.io/github/v/release/yt2mp/yt2mp?style=flat-square&labelColor=15131a&color=ff4a1c)](https://github.com/yt2mp/yt2mp/releases/latest)
[![lisans](https://img.shields.io/badge/lisans-GPL--3.0-ff4a1c?style=flat-square&labelColor=15131a)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-15131a?style=flat-square&logo=android&logoColor=3ddc84)
![Kotlin, Compose](https://img.shields.io/badge/Kotlin-Compose-15131a?style=flat-square&logo=kotlin&logoColor=white)
![arm64-v8a](https://img.shields.io/badge/arm64--v8a-15131a?style=flat-square)

[English](README.md) | **Türkçe** | [Español](README.es.md) | [Português](README.pt-BR.md) | [Русский](README.ru.md)

[APK'yı indir](https://github.com/yt2mp/yt2mp/releases/latest) | [Masaüstü uygulaması](https://github.com/yt2mp/yt2mp) | [Web sitesi](https://yt2mp.onrender.com)

</div>

## Kurulum

1. **[Son sürümden](https://github.com/yt2mp/yt2mp/releases/latest)** `yt2mp_x.y.z_android.apk` dosyasını indir.
2. Aç. Android bir kez tarayıcından veya dosya yöneticinden kuruluma izin vermeni ister; izin ver.
3. Uygulama aynı sürüm sayfasından kendini günceller.

Android 10 veya üstü ve 64 bit ARM işlemcili telefon gerekir (son yıllarda üretilen
neredeyse her telefon). Sürüm numarası her zaman masaüstü uygulamasıyla aynıdır.

## Ne yapar

- Yapıştırılan linkten **indirir**. MP3 ya da video kalitesini seç; her birinin boyutu görünür.
- **Başka uygulamalardan link açar.** Bir linki yt2mp'ye paylaş ya da bir YouTube, Spotify,
  TikTok, Instagram, X veya Twitch linkine dokunup yt2mp'yi seç.
- Telefondaki video, ses ve resimleri başka formatlara **çevirir**.
- **Ekran kapalıyken de çalışır.** İndirme ve dönüştürme bildirimli bir ön plan
  servisinde yürür; dosya hazır olunca "Kaydedildi" bildirimi gelir.
- **AI arama** ile bir şarkıyı veya videoyu anlatarak bulursun.
- **Başparmağa göre.** Yapıştır/Temizle düğmesi, 48 dp dokunma alanları, beklediğin gibi
  çalışan geri tuşu, alanı kapatmayan klavye.

## Gizlilik

Hesap, analitik, takip yok. Yapıştırdığın link ait olduğu siteye gider, güncelleme kontrolü
GitHub'dan en yeni sürümü sorar, AI arama yalnızca yazdığın kelimeleri bu projenin
sunucusuna ([`server/`](server/README.md)) gönderir; sunucu bunları Groq'a iletir, kopya
tutmaz. İndirmeler ve geçmiş telefonda kalır.

## Derleme

```bash
./gradlew :app:assembleDebug      # x86_64, emülatör için
./gradlew :app:assembleRelease    # arm64-v8a, kendi imza anahtarın gerekir
```

Sürüm derlemeleri `zipalign -P 16 4` ile hizalanır ve `apksigner` ile imzalanır. İmza
anahtarı depoda yoktur. `tools/emulator.sh` test emülatörünü başlatır.

## Lisans

[GNU Genel Kamu Lisansı v3.0](LICENSE), masaüstü uygulamasıyla aynı. Şu araçlar
[youtubedl-android](https://github.com/yausername/youtubedl-android) kütüphanesi (GPL-3.0)
üzerinden gelir: yt-dlp (Unlicense), FFmpeg (GPL) ve Python (PSF).

Güvenlik sorunları için [SECURITY](.github/SECURITY.md). Diğer her şey için
[issues](https://github.com/yt2mp/yt2mp/issues).
