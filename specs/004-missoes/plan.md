# 004 — Plano

## `:core:game`
| Arquivo | Papel |
|---|---|
| `RunStats.kt` | Contadores da corrida (metros, cones, ultrapassagens, "por pouco", carretas, maior trecho sem trocar, terrenos atravessados) |
| `Mission.kt` | Tipo, nível, alvo, recompensa, escopo (corrida ou acumulada), progresso |
| `MissionCatalog.kt` | Tabela alvo/recompensa por tipo e nível |
| `MissionBoard.kt` | Mantém 3 ativas, aplica `RunStats`, conclui, sorteia substitutas sem repetir tipo |

## `:app`
- `ProgressStore` guarda as 3 missões e os acumulados.
- `ui/home/MissionsCard.kt`, aviso no HUD e animação de recompensa no game over.

## Decisões
- Missões de corrida reiniciam a cada corrida; as acumuladas guardam progresso.
- O sorteio usa semente salva para não dar para "rerrolar" reabrindo o app.
