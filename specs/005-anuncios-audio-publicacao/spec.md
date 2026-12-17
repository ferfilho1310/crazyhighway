# 005 — Anúncios, áudio e publicação

## Anúncios (AdMob + UMP)
**Ordem:** consentimento UMP na Activity → `MobileAds.initialize` em IO → pré-carregar interstitial e premiado.

**Interstitial**
- A1. Só no game over, nunca durante a corrida. Aparece quando o jogador sai do game over ("Jogar de novo" ou "Início"), depois de ver o resultado.
- A2. A cada 3 game overs, a partir do 3º. Se na hora o anúncio não estiver carregado, tenta de novo no game over seguinte.
- A3. Intervalo mínimo de 90 s entre interstitials.
- A4. Nada de interstitial até 60 s depois de um premiado.
- A5. Corridas com menos de 15 s não contam (evita anúncio para quem bate logo de cara).

**Premiado (sempre opcional)**
- A1. Continuar a corrida depois de bater: até 2 vezes por corrida (a 2ª só depois de andar 1 km desde a 1ª); o carro volta numa faixa livre com 2 s de invencibilidade.
- A1b. Quando o jogador não bateu o recorde de distância, o game over mostra "Faltaram X m para o seu recorde!" acima do botão de continuar.
- A2. Cones extras no game over, em toda corrida: dobra o que ganhou (cones + missões), com mínimo de 25 cones.
- A3. Trocar uma missão (1 vez por dia).
- A4. Baú do dia na home: +60 cones (1 vez por dia).
- Regra: nenhuma batida é forçada para vender o "continuar". O jogo só fica mais difícil com a distância e sempre há uma faixa livre (spec 003).

**Outros**
- Debug usa IDs de teste; release usa os reais via `buildConfigField` e `manifestPlaceholders`, com a task `checkAdMobIds` bloqueando release sem IDs.
- Botão "Opções de privacidade" na home quando o UMP exigir.
- `app-ads.txt` no domínio do desenvolvedor depois de publicar.

## Áudio
- Música de fundo leve em loop (gerada, OGG com `ANDROID_LOOP=true`), volume ~0,25, uma variação por terreno se couber no tamanho do APK.
- Efeitos: troca de faixa (whoosh curto), cone, "por pouco", buzina da carreta, batida, novo recorde.
- Interruptores de música, sons e vibração na home, salvos no `ProgressStore`.

## Logo e loja
- Ícone adaptativo: carrinho vermelho em falso 3D numa faixa de rodovia, foreground escalado ~0,84, versão monocromática.
- `store/`: ícone 512, feature graphic 1024×500 (pt e en), 6 capturas 1080×1920 por idioma (praia, cidade, deserto, neve com carreta, garagem, missões).
- Ficha: nome "Rodovia Maluca" / "Crazy Highway", categoria Jogo → Corrida (ou Casual), público 13+.
- Classificação IARC: jogo, sem violência (batida sem feridos nem sangue) → Livre.
- Política de privacidade em `docs/` (GitHub Pages).
- Notas da versão em `<pt-BR>` e `<en-US>`.
