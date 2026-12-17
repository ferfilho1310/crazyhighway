# 002 — Cones, garagem e recordes

## Resumo
Cones aparecem na pista e viram moeda. Com cones o jogador desbloqueia carros novos na garagem. O jogo guarda os recordes.

## Histórias de usuário

**H1 — Coletar cones**
- A1. Cones nascem em faixas livres, isolados ou em fileiras de 3 a 5.
- A2. Passar por cima coleta (som curto e +1 no contador do HUD, canto superior direito).
- A3. Um cone nunca nasce de forma que pegá-lo obrigue uma batida inevitável.
- A4. Média alvo: cerca de 1 cone a cada 40 m no início.

**H2 — Garagem**
Como jogador, quero ver carros, o preço em cones e escolher o meu.
- A1. Carrossel com setas e deslize; o carro gira devagar sobre um pedestal (falso 3D).
- A2. Carro bloqueado mostra o preço e o botão "Desbloquear"; sem cones suficientes, o botão continua ativo e mostra quantos faltam.
- A3. Carro desbloqueado mostra "Usar"; o carro em uso aparece marcado.
- A4. Carros são cosméticos: mesma velocidade, mesmo tamanho de colisão.

**H3 — Catálogo inicial (8 carros)**
| # | Carro | Preço (cones) |
|---|---|---|
| 1 | Popular vermelho | grátis |
| 2 | Hatch azul | 150 |
| 3 | Picape verde | 300 |
| 4 | Táxi | 500 |
| 5 | Esportivo amarelo | 800 |
| 6 | Viatura (sem marcas reais) | 1.200 |
| 7 | Van retrô (sem marca real) | 1.800 |
| 8 | Supercarro roxo | 2.500 |

**H4 — Recordes**
- A1. Guardar: melhor pontuação, maior distância, mais cones numa corrida, terreno mais longe alcançado (a partir da 003).
- A2. Novo recorde no game over aparece com destaque "Novo recorde!".
- A3. A home mostra o recorde atual.

## Persistência
`ProgressStore` (SharedPreferences): cones totais, carros desbloqueados, carro em uso, recordes, preferências (som, música, vibração).

## Fora do escopo
Lojas com dinheiro real (não haverá compra no app nesta versão).
