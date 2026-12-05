<div align="center">

<img src="docs/icon.png" alt="yt2mp" width="96" height="96">

# yt2mp para Android

**Cole um link, fique com o arquivo, no seu celular.**
A versão Android do [yt2mp](https://github.com/yt2mp/yt2mp): baixa do YouTube, Spotify,
TikTok, Instagram, X e Twitch e converte arquivos, sem conta e sem anúncios.

[![versão](https://img.shields.io/github/v/release/yt2mp/yt2mp?style=flat-square&labelColor=15131a&color=ff4a1c)](https://github.com/yt2mp/yt2mp/releases/latest)
[![licença](https://img.shields.io/badge/licença-GPL--3.0-ff4a1c?style=flat-square&labelColor=15131a)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-15131a?style=flat-square&logo=android&logoColor=3ddc84)
![Kotlin, Compose](https://img.shields.io/badge/Kotlin-Compose-15131a?style=flat-square&logo=kotlin&logoColor=white)
![arm64-v8a](https://img.shields.io/badge/arm64--v8a-15131a?style=flat-square)

[English](README.md) | [Türkçe](README.tr.md) | [Español](README.es.md) | **Português** | [Русский](README.ru.md)

[Baixar o APK](https://github.com/yt2mp/yt2mp/releases/latest) | [App de desktop](https://github.com/yt2mp/yt2mp) | [Site](https://yt2mp.onrender.com)

</div>

## Instalação

1. Baixe `yt2mp_x.y.z_android.apk` na **[versão mais recente](https://github.com/yt2mp/yt2mp/releases/latest)**.
2. Abra. O Android pede uma vez permissão para instalar pelo navegador ou gerenciador de arquivos; permita.
3. O app se atualiza sozinho pela mesma página de versões.

Requer Android 10 ou superior em um celular ARM de 64 bits (quase todo celular dos últimos
anos). O número da versão sempre acompanha o do app de desktop.

## O que faz

- **Baixa** a partir de um link colado. Escolha MP3 ou uma qualidade de vídeo; cada uma mostra o tamanho.
- **Abre links direto de outros apps.** Compartilhe um link com o yt2mp, ou toque em um link
  do YouTube, Spotify, TikTok, Instagram, X ou Twitch e escolha o yt2mp.
- **Converte** vídeo, áudio e imagens do celular para outros formatos.
- **Continua funcionando com a tela apagada.** Downloads e conversões rodam em um serviço em
  primeiro plano com notificação, e uma notificação "Salvo" avisa quando o arquivo está pronto.
- **Busca com IA** para achar uma música ou vídeo descrevendo-o.
- **Feito para o polegar.** Botão Colar/Limpar, áreas de toque de 48 dp, um botão voltar que
  faz o esperado e um teclado que não cobre o campo.

## Privacidade

Sem conta, sem análise de uso, sem rastreamento. O link que você cola vai para o site a que
pertence, a verificação de atualização pergunta ao GitHub pela versão mais recente, e a busca
com IA envia só as palavras que você digitou ao servidor deste projeto
(veja [`server/`](server/README.md)), que repassa ao Groq e não guarda cópia. Downloads e
histórico ficam no celular.

## Compilar

```bash
./gradlew :app:assembleDebug      # x86_64, para o emulador
./gradlew :app:assembleRelease    # arm64-v8a, precisa da sua própria chave de assinatura
```

As versões de release são alinhadas com `zipalign -P 16 4` e assinadas com `apksigner`. A chave
de assinatura nunca está no repositório. `tools/emulator.sh` inicia o emulador de testes.

## Licença

[GNU General Public License v3.0](LICENSE), igual ao app de desktop. Incluído pela biblioteca
[youtubedl-android](https://github.com/yausername/youtubedl-android) (GPL-3.0): yt-dlp
(Unlicense), FFmpeg (GPL) e Python (PSF).

Problemas de segurança: veja [SECURITY](.github/SECURITY.md). Todo o resto:
[issues](https://github.com/yt2mp/yt2mp/issues).
