# 001 — Corrida base

## Resumo
O jogador dirige um carro numa rodovia de 3 faixas vista de cima e de trás (falso 3D). O trânsito vem no mesmo sentido, mais devagar. O jogador troca de faixa para desviar. Bateu, acabou.

## Histórias de usuário

**H1 — Começar uma corrida**
Como jogador, quero tocar em "Jogar" na home e começar a dirigir na hora.
- A1. A corrida começa em até 1 s depois do toque, com o carro na faixa do meio.
- A2. Nos primeiros 3 s não nasce nenhum veículo na faixa do jogador (respiro inicial).

**H2 — Trocar de faixa deslizando o dedo**
Como jogador, quero deslizar o dedo para os lados para mudar de faixa.
- A1. *Revisado depois do teste no celular:* o toque na metade da tela foi trocado por deslize. A cada 64 dp de arrasto para um lado (sensibilidade média), o carro troca uma faixa naquele sentido; dá para atravessar duas faixas num arrasto só. Toque parado não faz nada, e arrasto mais vertical que horizontal também não.
- A1b. *Revisado de novo (deslize sensível demais com 44 dp):* sensibilidade ajustável na home, guardada no aparelho: baixa (80 dp), média (64 dp, padrão) e alta (48 dp).
- A2. A troca acontece no meio do arrasto, sem esperar soltar o dedo. Cada dedo conta separado.
- A3. Na faixa da ponta, o toque para fora é ignorado (sem animação de erro).
- A4. A troca leva 0,18 s (padrão, ajustável em `GameTuning`), com leve inclinação do carro.
- A5. Toques durante uma troca entram numa fila de no máximo 1 comando.

**H3 — Desviar do trânsito**
Como jogador, quero carros e caminhões em outras velocidades vindo do horizonte.
- A1. Os veículos se movem no mesmo sentido do jogador, a 35%–75% da velocidade dele.
- A2. Tipos na 001: carro, caminhonete, ônibus (as carretas chegam na 003).
- A3. Todo trecho gerado deixa pelo menos uma faixa livre (ver a regra de justiça na 003).

**H4 — Bater e ver o resultado**
- A1. A colisão usa caixas com 85% do tamanho visual (tolerância a raspões).
- A2. Ao bater: pequeno tremor de câmera, vibração (se ativa) e tela de game over em até 0,8 s.
- A3. O game over mostra pontos, distância, cones da corrida e o recorde, com "Jogar de novo" e "Home".

**H5 — Pontuação**
- A1. Um ponto por metro percorrido; o HUD mostra os pontos no canto superior esquerdo.
- A2. Ultrapassagem por pouco (lado a lado, a menos de 0,3 faixa) dá +10 e um aviso "Por pouco!".

**H6 — Pausar**
- A1. O botão de pausa e a ida do app para o segundo plano pausam a simulação.
- A2. Ao voltar, a corrida retoma com contagem de 3 s.

## Visual (falso 3D)
- Câmera fixa, alta e atrás do carro, olhando a pista (como no protótipo aprovado).
- Cada veículo é desenhado com caixas projetadas: teto claro, laterais e traseira mais escuras, vidros escuros, rodas.
- Sombras pintadas no chão, deslocadas na direção da luz.
- Faixas tracejadas e decoração lateral rolando para dar sensação de velocidade.
- Neblina/degradê no horizonte para esconder o surgimento dos objetos.

## Fora do escopo
Cones, garagem, terrenos, carretas, missões, anúncios (features 002 a 005).
