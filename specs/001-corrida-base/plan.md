# 001 — Plano

## Módulos
- `:core:game` (JVM puro, plugin `kotlin-jvm`): simulação e regras.
- `:app` (Android/Compose): renderização, entrada, telas, persistência.

## `:core:game`
| Arquivo | Papel |
|---|---|
| `GameTuning.kt` | Todos os números de equilíbrio (velocidades, tempos, tamanhos, probabilidades) |
| `World.kt` | Estado da corrida: jogador, veículos, distância, pontos, estado (Rodando, Pausado, Fim) |
| `Player.kt` | Faixa atual, faixa alvo, progresso da troca, fila de 1 comando |
| `Vehicle.kt` | Tipo (Carro, Caminhonete, Ônibus, Carreta…), faixa, z, comprimento, velocidade |
| `TrafficGenerator.kt` | Gera veículos por trechos com `Random(seed)`; aplica a regra de faixa livre |
| `Collision.kt` | Caixas alinhadas aos eixos com fator 0,85 |
| `Simulation.kt` | `step(dt)` com passo fixo de 1/120 s e acumulador; `input(Left/Right)` |
| `Scoring.kt` | Metros → pontos, bônus "por pouco" |

Coordenadas do mundo: x em faixas (−1, 0, 1) × largura da faixa; z em metros, crescendo para trás da câmera; o jogador fica num z fixo e o mundo rola.

## `:app`
| Arquivo | Papel |
|---|---|
| `render/Projector.kt` | Projeção em perspectiva (câmera alta, ângulo e campo de visão em `RenderTuning`) |
| `render/BoxPainter.kt` | Desenha caixa projetada (faces visíveis com sombreado fixo) usando `Path` reaproveitado |
| `render/VehicleArt.kt` | Monta cada tipo de veículo a partir de caixas |
| `render/RoadPainter.kt` | Asfalto, faixas tracejadas, calçadas, neblina no horizonte |
| `render/SceneryPainter.kt` | Decoração lateral (na 001: palmeiras e postes) |
| `ui/game/GameScreen.kt` | `Canvas` + laço `withFrameNanos`, entrada por toque e deslize, HUD |
| `ui/game/GameController.kt` | Kotlin puro: liga a `Simulation` ao `GameUiState` |
| `ui/game/GameViewModel.kt` | Expõe `StateFlow<GameUiState>` |
| `ui/home/HomeScreen.kt`, `ui/over/GameOverScreen.kt` | Telas |
| `ui/Previews.kt` | Previews com mundo falso congelado |

## Decisões
- Ordem de desenho: pintor (z do mais longe ao mais perto); dentro de um veículo, rodas → carroceria → cabine → teto.
- Faces visíveis: teto, traseira e a lateral voltada para o centro da tela.
- Sem alocação por quadro: lista de desenho e `Path` reaproveitados.
- Renderização desacoplada: a simulação não conhece pixels; o desenho interpola entre dois passos.
- Tela sempre em pé (`portrait`).

## Riscos
- Desempenho do `Canvas` com muitos polígonos → limitar a 40 objetos visíveis e medir com o Profiler.
- Leitura de profundidade → garantir sombra e neblina desde a 001.
