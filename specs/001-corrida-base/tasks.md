# 001 — Tarefas

## Projeto
- [x] T001 Projeto vazio no Android Studio ("Empty Activity"), pacote `com.games.crazyhighway`, pasta conectada
- [x] T002 Version catalog, módulo `:core:game` (kotlin-jvm) com `.gitignore` próprio, `buildConfig = true`, `portrait`
- [x] T003 Strings em `values` e `values-pt-rBR`, tema claro padrão

## Core
- [x] T010 `GameTuning` com valores iniciais
- [x] T011 `Player`: troca de faixa, limite nas pontas, fila de 1 comando — testes
- [x] T012 `Vehicle` e tipos (Carro, Caminhonete, Ônibus) com comprimentos
- [x] T013 Colisão com fator 0,85 — testes (raspão não conta, sobreposição real conta)
- [x] T014 `TrafficGenerator` com semente, respiro inicial de 3 s, faixa livre garantida — testes
- [x] T015 `Simulation.step` com passo fixo e acumulador — teste de determinismo
- [x] T016 Pontuação: metros e bônus "por pouco" — testes
- [x] T017 Teste de simulação: bot que segue a faixa livre nunca morre

## App
- [x] T020 `Projector` + `Painter` (caixas, pirâmides, sombras, neblina) no core, testados em JVM
- [x] T021 `VehicleArt` para os tipos de trânsito e os carros do jogador
- [x] T022 Asfalto, tracejado rolando, calçadas, meio-fio e neblina
- [x] T023 Decoração (palmeiras, guarda-sóis, postes)
- [x] T024 `GameScreen`: laço `withFrameNanos`, troca de faixa por deslize (64 dp por faixa na sensibilidade média, multi-dedo; sensibilidade ajustável na home)
- [x] T025 HUD: pontos, cones e pausa
- [x] T026 `GameController` + `GameViewModel` — testes do controller
- [x] T027 Pausa automática em `ON_STOP` e contagem de 3 s
- [x] T028 Game over com tremor de câmera e vibração opcional
- [x] T029 Home com corrida de demonstração no fundo
- [x] T030 `ui/Previews.kt`: home, corrida por terreno, pausa, game over, garagem

## Verificação (no aparelho)
- [ ] T040 Compilar no Android Studio e rodar `:core:game:test` e `:app:testDebugUnitTest`
- [ ] T041 60 fps no celular do usuário (Profiler)
- [ ] T042 APK release assinado instalado e aberto no celular
