# 002 — Plano

## `:core:game`
| Arquivo | Papel |
|---|---|
| `ConeSpawner.kt` | Coloca cones nas faixas livres do trecho gerado; respeita a regra de não forçar batida |
| `Economy.kt` | Saldo, compra (`buy(carId): Result`), catálogo com preços |
| `CarCatalog.kt` | Ids, preços e "receita" visual (cores, proporções, extras como giroflex ou bagageiro) |
| `Records.kt` | Atualiza recordes ao fim da corrida e devolve quais foram batidos |

## `:app`
| Arquivo | Papel |
|---|---|
| `data/ProgressStore.kt` | SharedPreferences; interface para fake nos testes e previews |
| `render/VehicleArt.kt` | Ganha as variações do catálogo (mesmas caixas, cores e acessórios diferentes) |
| `ui/garage/GarageScreen.kt` | Carrossel, pedestal girando, comprar e usar |
| `ui/over/GameOverScreen.kt` | Cones da corrida e "Novo recorde!" |

## Decisões
- Os carros mudam só o desenho; a caixa de colisão é a mesma para todos.
- A rotação no pedestal usa o mesmo `Projector` com a câmera girando em volta do carro.
- Os preços ficam no `CarCatalog` para serem ajustados sem mexer na UI.
