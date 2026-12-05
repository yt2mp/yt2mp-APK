<div align="center">

<img src="docs/icon.png" alt="yt2mp" width="96" height="96">

# yt2mp para Android

**Pega un enlace, quédate con el archivo, en tu móvil.**
La versión Android de [yt2mp](https://github.com/yt2mp/yt2mp): descarga de YouTube, Spotify,
TikTok, Instagram, X y Twitch y convierte archivos, sin cuenta y sin anuncios.

[![versión](https://img.shields.io/github/v/release/yt2mp/yt2mp?style=flat-square&labelColor=15131a&color=ff4a1c)](https://github.com/yt2mp/yt2mp/releases/latest)
[![licencia](https://img.shields.io/badge/licencia-GPL--3.0-ff4a1c?style=flat-square&labelColor=15131a)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-15131a?style=flat-square&logo=android&logoColor=3ddc84)
![Kotlin, Compose](https://img.shields.io/badge/Kotlin-Compose-15131a?style=flat-square&logo=kotlin&logoColor=white)
![arm64-v8a](https://img.shields.io/badge/arm64--v8a-15131a?style=flat-square)

[English](README.md) | [Türkçe](README.tr.md) | **Español** | [Português](README.pt-BR.md) | [Русский](README.ru.md)

[Descargar el APK](https://github.com/yt2mp/yt2mp/releases/latest) | [App de escritorio](https://github.com/yt2mp/yt2mp) | [Sitio web](https://yt2mp.onrender.com)

</div>

## Instalación

1. Descarga `yt2mp_x.y.z_android.apk` de la **[última versión](https://github.com/yt2mp/yt2mp/releases/latest)**.
2. Ábrelo. Android te pide una vez permiso para instalar desde tu navegador o gestor de archivos; permítelo.
3. La app se actualiza sola desde la misma página de versiones.

Requiere Android 10 o superior en un móvil ARM de 64 bits (casi cualquier móvil de los
últimos años). El número de versión siempre coincide con el de la app de escritorio.

## Qué hace

- **Descarga** desde un enlace pegado. Elige MP3 o una calidad de vídeo; cada una muestra su tamaño.
- **Abre enlaces directamente desde otras apps.** Comparte un enlace con yt2mp, o toca un
  enlace de YouTube, Spotify, TikTok, Instagram, X o Twitch y elige yt2mp.
- **Convierte** vídeo, audio e imágenes del móvil a otros formatos.
- **Sigue funcionando con la pantalla apagada.** Las descargas y conversiones corren en un
  servicio en primer plano con notificación, y una notificación "Guardado" avisa cuando el
  archivo está listo.
- **Búsqueda con IA** para encontrar una canción o un vídeo describiéndolo.
- **Pensada para el pulgar.** Botón Pegar/Borrar, zonas táctiles de 48 dp, un botón atrás
  que hace lo esperado y un teclado que no tapa el campo.

## Privacidad

Sin cuenta, sin analítica, sin seguimiento. El enlace que pegas va al sitio al que pertenece,
la comprobación de actualizaciones pregunta a GitHub por la última versión, y la búsqueda con
IA envía solo las palabras que escribiste al servidor de este proyecto
(ver [`server/`](server/README.md)), que las pasa a Groq y no guarda copia. Las descargas y
el historial se quedan en el móvil.

## Compilar

```bash
./gradlew :app:assembleDebug      # x86_64, para el emulador
./gradlew :app:assembleRelease    # arm64-v8a, necesita tu propia clave de firma
```

Las versiones de release se alinean con `zipalign -P 16 4` y se firman con `apksigner`. La
clave de firma nunca está en el repositorio. `tools/emulator.sh` arranca el emulador de pruebas.

## Licencia

[GNU General Public License v3.0](LICENSE), igual que la app de escritorio. Incluido mediante
la biblioteca [youtubedl-android](https://github.com/yausername/youtubedl-android) (GPL-3.0):
yt-dlp (Unlicense), FFmpeg (GPL) y Python (PSF).

Problemas de seguridad: ver [SECURITY](.github/SECURITY.md). Todo lo demás:
[issues](https://github.com/yt2mp/yt2mp/issues).
