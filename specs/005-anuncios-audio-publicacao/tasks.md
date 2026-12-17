# 005 — Tarefas

## Anúncios
- [x] T401 Dependências `play-services-ads` e `user-messaging-platform`; meta-data no manifest
- [x] T402 IDs de teste/reais no `build.gradle.kts` + `checkAdMobIds`
- [x] T403 `AdsConsent` (UMP) e inicialização em IO
- [x] T404 `InterstitialPolicy` — testes (A1–A5)
- [x] T405 `Simulation.revive` + `GameController.revive` — testes (1 por corrida, cones não contam em dobro)
- [x] T406 Premiados: continuar e dobrar cones (trocar missão entra com a feature 004)
- [x] T407 Botão "Opções de privacidade"

## Áudio
- [x] T410 Música gerada em `tools/music/` e `res/raw/`
- [x] T411 Efeitos sonoros
- [x] T412 Interruptores de música, sons e vibração

## Build
- [x] T420 Ajuste do R8 (`packageScope` removido e `rules.keep`)
- [ ] T421 APK release testado no celular

## Loja
- [x] T430 Logo e ícone adaptativo em `tools/logo/`
- [x] T431 Política de privacidade e `docs/` (falta ativar o GitHub Pages: Settings → Pages → master /docs)
- [x] T432 Feature graphic e capturas pt/en
- [x] T433 Textos da ficha em `store/listing/`
- [ ] T434 Play Console (com confirmação do usuário em cada termo e no envio)
- [x] T426 Premiados que rendem mais: 2ª continuação depois de 1 km, aviso de quanto faltou para o recorde, cones extras em toda corrida (mínimo 25), baú do dia (+60) — testes no GameControllerTest

## Depois do lançamento
- [ ] T440 Acompanhar memória (P90) e tamanho do DEX no Android vitals (exigência do Google a partir de 15/02/2027)
- [ ] T441 Vincular o app no AdMob e publicar `app-ads.txt`
