# 005 — Plano

## Anúncios
- Interfaces `InterstitialAds` e `RewardedAds` com implementações AdMob e fakes (`NoInterstitialAds`, `InstantRewardedAds`).
- `InterstitialPolicy` em Kotlin puro (regras A1–A5) com testes.
- `ReviveRule` no `:core:game`: escolhe faixa livre e aplica 2 s de invencibilidade.
- `AdsConsent` com UMP; `AppContainer.onAdsReady()` dispara o pré-carregamento.

## Áudio
- `tools/music/`: gerador numpy + ffmpeg, conferir cliques por espectrograma.
- `audio/MusicPlayer.kt` (MediaPlayer, segue `onStart`/`onStop`) e `audio/Sfx.kt` (SoundPool).

## Build release
- Remover o `packageScope` do bloco `optimization {}` do modelo do AGP 9.
- `src/main/keepRules/rules.keep` com as regras de Room, WorkManager e Startup.
- Antes de cada envio: APK release assinado instalado no celular, `versionCode` incrementado, `mapping.txt` guardado.

## Logo e loja
- `tools/logo/`: SVG → VectorDrawables e `play_icon_512.png`.
- Capturas a partir de uma réplica HTML do renderizador falso 3D (Playwright) com cenas reais de cada terreno.
