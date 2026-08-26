# yt2mp-APK

yt2mp'nin Android sürümü. Masaüstü sürüm ayrı repoda: yt2mp-App.
Telefonda çalışır, sunucu yok, hesap yok, reklam yok.
Video ve ses indirir — yt-dlp'nin desteklediği sitelerden.

## Teknik zemin

Kotlin, Jetpack Compose, Material 3.
İndirme işini `io.github.junkfood02.youtubedl-android` yapıyor.
Sadece arm64, minSdk 26. Google Play'e gitmiyoruz, dağıtım GitHub Releases.
Lisans GPL-3.0-or-later (kütüphane ve ffmpeg GPL olduğu için zorunlu).

## Önemsediğim şey

Orta seviye bir telefonda akıcı çalışsın. Amiral gemisi varsayma.
Kullanıcı istediğini indirsin, sorun çekmesin. Kitle çoğunlukla
bilgisayarı olmayan ve teknik bilgisi olmayan insanlar — hata mesajı,
bekleme, ayar kurcalama istemiyorum.

Bunun en somut karşılığı: ses indirirken varsayılan M4A olsun.
YouTube zaten AAC veriyor, olduğu gibi kaydedince dönüştürme hiç
çalışmıyor ve indirme anında bitiyor. MP3 seçeneği dursun ama
varsayılan olmasın — o yeniden dönüştürme demek, yani telefonun
ısınması ve kullanıcının dakikalarca beklemesi demek.

## Görünüm

shadcn/ui tarzı: sade, az renk, yumuşak köşeler, bol boşluk,
belirgin ama gösterişsiz butonlar. Gradient, emoji, dekoratif
animasyon yok. Jenerik "AI yapımı uygulama" görüntüsünden uzak dur.
Masaüstü sürümle akraba dursun — aynı uygulamanın telefon hali gibi.

LICENSE ve .gitignore'ı elle yazma, indir:
`curl -sLo LICENSE https://www.gnu.org/licenses/gpl-3.0.txt`
`curl -sLo .gitignore https://raw.githubusercontent.com/github/gitignore/main/Android.gitignore`

yt2mp-App reposundan referans alacağın yerler:
- public/shots/*.png (masaüstü arayüzün görünümü)
- app-tauri/src/styles.css (renkler, köşe yarıçapları, boşluklar)
Başka bir dosyaya ihtiyacın olursa aç bak, ama repoyu toptan tarama.
Listede olmayan bir bağımlılık eklemeden önce sor.
Yorumlar "niye" anlatsın, "ne" anlatmasın çok değil az anlatsın.
Kod ve commit mesajları İngilizce ve pro olarak yap.