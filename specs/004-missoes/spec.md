# 004 — Missões

## Resumo
Sempre há 3 missões ativas. Concluir uma dá cones e ela é trocada por outra.

## Histórias de usuário

**H1 — Ver missões**
- A1. A home mostra as 3 missões com barra de progresso.
- A2. A tela de pausa também mostra as missões.

**H2 — Concluir**
- A1. Ao concluir durante a corrida, um aviso discreto aparece no topo, sem pausar.
- A2. A recompensa entra no saldo no game over, com animação.
- A3. A missão concluída é trocada por uma nova do mesmo nível ou do seguinte.

**H3 — Tipos de missão**
| Tipo | Exemplo | Escopo |
|---|---|---|
| Distância | Percorra 1.000 m numa corrida | Corrida |
| Distância total | Percorra 10 km no total | Acumulada |
| Cones | Colete 20 cones numa corrida | Corrida |
| Desvios | Ultrapasse 50 veículos numa corrida | Corrida |
| Por pouco | Faça 5 "por pouco" numa corrida | Corrida |
| Carretas | Ultrapasse 10 carretas | Acumulada |
| Terreno | Chegue à Neve | Corrida |
| Sem trocar | Percorra 300 m sem trocar de faixa | Corrida |
| Terreno limpo | Atravesse o Deserto inteiro | Corrida |

**H4 — Níveis**
- A1. As missões têm níveis 1 a 10; o alvo e a recompensa crescem com o nível (recompensa de 30 a 250 cones).
- A2. O jogador nunca recebe duas missões do mesmo tipo ao mesmo tempo.
- A3. Uma missão pode ser trocada por outra assistindo a um anúncio premiado (feature 005), no máximo 1 vez por dia.
- A4. Missões de carreta só aparecem depois que o jogador já chegou à fase com carretas (terreno 10).
- A5. Se o jogador continuar a corrida (premiado), nada conta em dobro, e as missões sorteadas nesse momento só começam a contar na corrida seguinte.

## Alvos calibrados (bot casual, 300 corridas)
Mediana por corrida: 1.357 m, 20 cones, 42 ultrapassagens, 230 m sem trocar de faixa. Nível 1: 400 m, 8 cones, 15 ultrapassagens, 100 m sem trocar. Cerca de 60% das primeiras corridas já concluem uma missão.

## Fora do escopo
Missões diárias com relógio e conquistas do Google Play Games.
