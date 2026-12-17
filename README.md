# Rodovia Maluca (Crazy Highway)

Jogo casual Android: dirija por uma rodovia movimentada desviando do trânsito com dois movimentos (toque na esquerda ou na direita). Visual em falso 3D desenhado no `Canvas` do Compose, sem motor 3D.

## Módulos
- `:core:game` — Kotlin puro (sem Android): simulação, trânsito com regra de faixa livre, dificuldade, terrenos, cones, garagem, recordes e o montador de cena (`render/`), que devolve os polígonos já projetados.
- `:app` — Compose: pinta os polígonos, HUD, home, garagem, pausa e game over.

## Rodar os testes
```
./gradlew :core:game:test :app:testDebugUnitTest
```
O teste `DifficultyCurveBotTest` mede a curva de dificuldade com um jogador casual simulado; se mexer em `GameTuning`, ele avisa se a curva saiu da faixa.

## Specs
Specs no formato do Spec Kit em `specs/` (constituição + uma pasta por feature com spec, plan e tasks).

## Ferramentas
- `tools/music/gerar_audio.py` — gera a música e os efeitos em `app/src/main/res/raw/` (numpy + ffmpeg).
- `tools/logo/gerar_logo.py` — gera o ícone adaptativo, os ícones antigos (.webp) e `store/play_icon_512.png`.

## Loja e site
- `store/` — textos da ficha (pt-BR e en-US), ícone, imagem de destaque, capturas e as respostas da Play Console (`play-console.md`).
- `docs/` — página do jogo e política de privacidade (GitHub Pages em `master` /docs).
