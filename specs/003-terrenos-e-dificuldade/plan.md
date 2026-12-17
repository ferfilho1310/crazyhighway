# 003 — Plano

## `:core:game`
| Arquivo | Papel |
|---|---|
| `Terrain.kt` | Enum dos terrenos e seus modificadores (troca de faixa, campo de visão, pesos de veículos) |
| `TerrainSchedule.kt` | Distância → terreno atual, próximo e progresso da transição (0..1) |
| `DifficultyCurve.kt` | Distância → velocidade alvo, espaço mínimo, chance de carreta, chance de par lado a lado |
| `TrafficGenerator.kt` | Passa a ler `DifficultyCurve` e os pesos do terreno; ganha a regra de justiça completa |
| `FairnessChecker.kt` | Valida um trecho gerado (faixa livre contínua e alcançável); o gerador refaz o trecho se falhar |
| `TruckWarning.kt` | Agenda o aviso 1,5 s antes da carreta ficar visível |

## `:app`
| Arquivo | Papel |
|---|---|
| `render/TerrainPalette.kt` | Cores de chão, calçada, asfalto e céu por terreno; interpolação na transição |
| `render/SceneryPainter.kt` | Conjuntos de decoração por terreno, sorteados com semente |
| `render/VehicleArt.kt` | Os 4 tipos de carreta |
| `ui/game/Hud.kt` | Aviso de terreno e seta de carreta |
| `audio/Sfx.kt` | Buzina grave da carreta |

## Validação por simulação (antes de aceitar os números)
Bot "jogador casual" (reação 0,4 s ± 30%, 15% de distrações em que só percebe o obstáculo a 0,45–0,75 s, 8% de escolhas erradas):
- Mediana por corrida: 1.300–2.000 m.
- Chegam à Neve (1.500 m): 40%–65% das corridas.
- Passam do teto de velocidade (4.000 m): 10%–30%.

*As faixas iniciais (média 1.200–1.800 m, 15–25% na neve) eram estimativas; com o primeiro bot, que nunca se distraía, ninguém morria. O bot ganhou distrações e o tuning foi apertado até chegar aos números acima.*
Bot "perfeito" (sem erros): nunca morre em 20.000 m → prova a regra de justiça.
