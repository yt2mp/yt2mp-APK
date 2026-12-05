<div align="center">

<img src="docs/icon.png" alt="yt2mp" width="96" height="96">

# yt2mp для Android

**Вставьте ссылку, сохраните файл, прямо на телефоне.**
Версия [yt2mp](https://github.com/yt2mp/yt2mp) для Android: скачивает с YouTube, Spotify,
TikTok, Instagram, X и Twitch и конвертирует файлы, без аккаунта и без рекламы.

[![версия](https://img.shields.io/github/v/release/yt2mp/yt2mp?style=flat-square&labelColor=15131a&color=ff4a1c)](https://github.com/yt2mp/yt2mp/releases/latest)
[![лицензия](https://img.shields.io/badge/лицензия-GPL--3.0-ff4a1c?style=flat-square&labelColor=15131a)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-15131a?style=flat-square&logo=android&logoColor=3ddc84)
![Kotlin, Compose](https://img.shields.io/badge/Kotlin-Compose-15131a?style=flat-square&logo=kotlin&logoColor=white)
![arm64-v8a](https://img.shields.io/badge/arm64--v8a-15131a?style=flat-square)

[English](README.md) | [Türkçe](README.tr.md) | [Español](README.es.md) | [Português](README.pt-BR.md) | **Русский**

[Скачать APK](https://github.com/yt2mp/yt2mp/releases/latest) | [Приложение для компьютера](https://github.com/yt2mp/yt2mp) | [Сайт](https://yt2mp.onrender.com)

</div>

## Установка

1. Скачайте `yt2mp_x.y.z_android.apk` из **[последнего релиза](https://github.com/yt2mp/yt2mp/releases/latest)**.
2. Откройте файл. Android один раз спросит разрешение на установку из браузера или файлового менеджера; разрешите.
3. Приложение обновляется само с той же страницы релизов.

Нужен Android 10 или новее и 64-битный ARM-телефон (почти любой телефон последних лет).
Номер версии всегда совпадает с версией приложения для компьютера.

## Что умеет

- **Скачивает** по вставленной ссылке. Выберите MP3 или качество видео; рядом указан размер.
- **Открывает ссылки прямо из других приложений.** Поделитесь ссылкой с yt2mp или нажмите
  ссылку YouTube, Spotify, TikTok, Instagram, X или Twitch и выберите yt2mp.
- **Конвертирует** видео, аудио и изображения на телефоне в другие форматы.
- **Работает с выключенным экраном.** Загрузки и конвертация идут в фоновой службе с
  уведомлением, а уведомление «Сохранено» сообщает, что файл готов.
- **ИИ-поиск**: найдите песню или видео, описав его.
- **Для большого пальца.** Кнопка Вставить/Очистить, области нажатия 48 dp, кнопка «назад»,
  которая делает ожидаемое, и клавиатура, не закрывающая поле.

## Конфиденциальность

Нет аккаунта, аналитики и слежки. Вставленная ссылка уходит на сайт, которому принадлежит;
проверка обновлений спрашивает у GitHub последнюю версию; ИИ-поиск отправляет только набранные
слова на сервер проекта (см. [`server/`](server/README.md)), который передаёт их в Groq и не
хранит копий. Загрузки и история остаются на телефоне.

## Сборка

```bash
./gradlew :app:assembleDebug      # x86_64, для эмулятора
./gradlew :app:assembleRelease    # arm64-v8a, нужен ваш собственный ключ подписи
```

Релизные сборки выравниваются через `zipalign -P 16 4` и подписываются `apksigner`. Ключа
подписи в репозитории нет. `tools/emulator.sh` запускает тестовый эмулятор.

## Лицензия

[GNU General Public License v3.0](LICENSE), как и у приложения для компьютера. Через
библиотеку [youtubedl-android](https://github.com/yausername/youtubedl-android) (GPL-3.0)
подключены: yt-dlp (Unlicense), FFmpeg (GPL) и Python (PSF).

Проблемы безопасности: см. [SECURITY](.github/SECURITY.md). Всё остальное:
[issues](https://github.com/yt2mp/yt2mp/issues).
