# 003 — Terrenos e dificuldade

## Resumo
A corrida atravessa terrenos diferentes. A dificuldade sobe **sem parar**, de forma contínua (como em Subway Surfers):
quanto mais longe, mais rápido e mais cheio. Uma hora todo mundo bate.

> *Revisão (pedido do usuário):* a versão antiga subia em degraus por terreno e parava no teto
> (44 m/s a 3.500 m); depois disso a velocidade ficava constante e o jogo perdia a graça.
> As histórias H2 e H3 abaixo continuam como registro; a seção "Dificuldade contínua" vale no lugar delas.

## Histórias de usuário

**H1 — Troca de terreno**
- A1. O terreno muda a cada 500 m.
- A2. Ordem: Praia → Cidade → Deserto → Neve → Noite, e depois repete o ciclo.
- A3. A transição é contínua: a decoração nova nasce no horizonte enquanto a antiga sai por baixo da tela. As cores do chão e da calçada mudam em degradê ao longo de 60 m.
- A4. Uma placa na beira da pista anuncia o terreno ("Bem-vindo à Cidade"), e um aviso curto aparece no HUD.

| Terreno | Chão | Decoração | Particularidade |
|---|---|---|---|
| Praia | Areia | Palmeiras, postes, guarda-sóis | — |
| Cidade | Calçada cinza | Prédios baixos, semáforos, árvores | Mais ônibus |
| Deserto | Laranja | Cactos, pedras, placas | Mais carretas (na fase de fluxo) |
| Neve | Branco | Pinheiros, montes de neve | Troca de faixa 20% mais lenta (pista escorregadia) |
| Noite | Grama escura | Postes acesos | Faróis acesos, campo de visão 15% menor |

**H2 — Fase de velocidade**
- A1. Velocidade inicial `V0` = 26 m/s (*era 20; o usuário achou o jogo fácil demais*).
- A2. Cada terreno novo: +10% sobre `V0`, com rampa suave de 3 s.
- A3. Teto `Vmax` = 1,7 × `V0` (44 m/s), alcançado no 8º terreno (3.500 m).

**H3 — Fase de fluxo (depois do teto)**
- A1. A velocidade fica fixa em `Vmax`.
- A2. A cada terreno novo, o espaço mínimo entre veículos cai 8%, até o piso definido em `GameTuning`.
- A3. Aumentam os trechos com veículos em duas faixas lado a lado (até 70% das fileiras).
- A3b. *Ajuste de calibração:* pares lado a lado já existem desde o início (40%, +3% por terreno na fase de velocidade); só com fileiras de um veículo o jogo ficava fácil demais no bot casual.
- A4. Carretas entram: chance de 10% por veículo gerado, +5% por terreno, teto de 35%.
- A5. Os pesos por terreno valem: no Deserto as carretas têm peso dobrado; na Cidade, metade.

**H4 — Carretas**
- A1. Tipos: carreta baú, carreta-tanque, cegonha (com carrinhos em cima) e bitrem (o mais longo).
- A2. Comprimento de 3 a 5 vezes o de um carro.
- A3. Sem aviso na tela nem buzina (decisão do usuário: dicas demais atrapalham). A simulação continua marcando a faixa da carreta antes de ela aparecer (`truckWarning`), caso o aviso volte um dia.
- A4. Ultrapassar uma carreta conta para as missões (004).

**H6 — Carro que troca de faixa "do nada"**
- A1. A partir do 2º terreno, alguns carros trocam para a faixa vizinha: 10% das fileiras de um carro só, +4% por terreno, até 35%.
- A2. Só carros e caminhonetes trocam (ônibus e carretas não). Nunca entram na faixa livre (corredor) e nunca pulam duas faixas.
- A3. Sem aviso: não há seta, o carro simplesmente troca (decisão do usuário: dicas demais atrapalham o jogo). A troca leva 0,6 s, com o carro inclinando.
- A4. A troca começa quando o carro está a 1,8 s do jogador, então termina com pelo menos 1,2 s para reagir (o mínimo justo é 0,87 s).
- A5. Testado: com todos os carros elegíveis trocando, o bot que segue a faixa livre não bate em 80 corridas de 8 km.

**H7 — Buracos**
- A1. Buracos parados na pista desde o começo (fora do respiro inicial): 35% das fileiras de um carro só, +3% por terreno, até 50%.
- A2. O buraco fica na faixa que sobra (nem a do carro, nem o corredor), no trecho em que a fileira passa. Funciona como uma fileira de dois carros: só o corredor fica livre.
- A3. Cair = o centro do carro passar por cima do buraco (raspar a borda não conta). O carro encolhe e some em 0,35 s e a corrida acaba ("Caiu no buraco!").
- A4. Sem aviso: nada de cone ou placa antes do buraco.
- A5. Continuar com o premiado limpa os buracos próximos.

**H5 — Regra de justiça (vale para todas as features)**
- A1. Em toda janela de geração existe pelo menos uma faixa livre de ponta a ponta.
- A2. A faixa livre é alcançável a partir da faixa em que ela começa no trecho anterior, com no máximo 1 troca por janela de reação.
- A3. Janela de reação mínima: 0,55 s em `Vmax` (distância entre o surgimento visível do obstáculo e o jogador).
- A4. Nunca 3 faixas bloqueadas ao mesmo tempo, nem com carretas.

## Densidade do trânsito (revisão depois do primeiro teste no celular)
Queixa: pouco carro na frente no começo. Medido (média de carros visíveis na tela):

| Trecho | Antes | Depois |
|---|---|---|
| Primeiros 10 m | 1,3 carro (0 na sua faixa) | 3,8 (0,95 na sua faixa, depois do respiro) |
| 60–1.000 m | 3,4 (0,5 na sua faixa) | 4,8 (1,3 na sua faixa) |

O que mudou:
- A pista já começa com trânsito nas outras faixas; só a faixa do jogador fica livre nos primeiros 3 s.
- A neblina começa mais longe (42 m em vez de 28 m) e os carros aparecem a 86 m (antes 68 m).
- O corredor livre muda de faixa em 70% das fileiras, e a fileira fecha justamente a faixa onde ele estava: aparece carro na frente do jogador.
- Comboios: 40% das faixas ocupadas ganham um segundo carro logo à frente. Isso só alonga a fileira, então a regra de justiça continua valendo.

## Calibração medida (bot casual: reação 0,4 s, 15% de distrações, 8% de escolhas erradas; 300 corridas)
*Revisada para deixar o jogo mais difícil (pedido do usuário):* velocidade inicial 26 m/s, intervalo base 1,0 s (+0 a 40%), piso 0,9 s, pares lado a lado 45% (+3% por terreno), buracos 35%.
- Mediana: 966 m (era 1.590 m) · chegam à Neve: 32% · passam do teto de velocidade: 4%.
- Cerca de 4% das corridas terminam num buraco.
- Bot perfeito: 0 batidas em 500 sementes × 20.000 m.
- Cones: cerca de 1 a cada 35 m para quem segue o corredor.

## Dificuldade contínua (substitui H2 e H3)
Tudo em função da distância `d` (código: `DifficultyCurve`, números: `GameTuning`):
- Velocidade: 24 m/s + 8 m/s por km, sem degraus, até 70 m/s (alcançado perto de 5,75 km).
- Intervalo entre fileiras: 0,9 s + 0,25 s × e^(−d/1.500 m); a variação aleatória também encolhe. O piso de 0,9 s fica acima do tempo justo (0,87 s na neve).
- Pares lado a lado: 35% + 12% por km, até 85%.
- Buracos ao lado de fileiras: 30% + 8% por km, até 70%.
- **Buracos no espaço entre fileiras** (a partir de 300 m): numa faixa que a fileira anterior ocupava e que não é nenhum dos dois corredores. 5% + 15% por km, até 55%.
- **Carros no espaço entre fileiras:** enchem as faixas que não são nenhum dos dois corredores. 25% + 25% por km, até 90% por faixa. Assim a tela continua cheia mesmo com a velocidade alta (sem isso, intervalo em segundos com velocidade maior deixava a pista mais vazia).
- Carros que trocam de faixa: a partir de 500 m, 10% + 6% por km, até 45%.
- Carretas: a partir de 1.500 m, 8% + 5% por km, até 35% (× peso do terreno).
- Sem aviso de carreta: o teste agora garante que todo veículo sai da neblina com pelo menos 1,2 s antes de chegar ao jogador, mesmo a 70 m/s.

Calibração (bot casual, 300 corridas): mediana 1.021 m · chegam à Neve 32% · passam de 3 km 4% · **ninguém passa de 4,8 km** (antes 4% passavam do teto e seguiam indefinidamente). Cerca de 9% das corridas terminam num buraco. Bot perfeito: 0 batidas em 120 sementes × 20 km.

## Recordes
Guardar o terreno mais distante alcançado (para a missão "chegue à neve" e para a home).
