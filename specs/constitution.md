# Constituição — Rodovia Maluca

App: **Rodovia Maluca** (pt-BR) / **Crazy Highway** (en-US)
Pacote: `com.games.crazyhighway`
Desenvolvedor: Quiet Owl Games · fernandofilho1310@gmail.com
Idiomas: pt-BR e en-US

## Princípios

1. **Regras em Kotlin puro e testadas.** Toda a simulação (pista, trânsito, colisão, dificuldade, terrenos, missões, economia) vive em `:core:game`, sem Android, com passo de tempo fixo e semente controlável. A UI só desenha o estado.
2. **Difícil, nunca injusto.** Em todo momento existe pelo menos uma faixa livre alcançável. O tempo de reação mínimo nunca fica abaixo do limite definido na spec 003. Carretas são sempre anunciadas antes de entrar na tela.
3. **Dois movimentos.** O jogador só troca de faixa para a esquerda ou para a direita. Nenhuma feature pode exigir um terceiro controle.
4. **Monetização respeitosa.** Anúncio nunca durante a corrida. Interstitial só no game over, com frequência limitada e testada. O consentimento (UMP) vem antes de inicializar o AdMob. Carros são cosméticos: nada que se compra ou desbloqueia muda a física do jogo.
5. **Leve.** Visual em falso 3D desenhado no `Canvas` do Compose, sem motor 3D nem modelos. APK pequeno, offline, sem coleta além do SDK de anúncios.
6. **Fluido.** Meta de 60 fps num aparelho intermediário. O desenho de um quadro não aloca objetos no laço quente.
7. **Spec antes do código.** Cada feature nasce em spec → plan → tasks. Os números de equilíbrio ficam em uma única tabela de configuração (`GameTuning`) e são validados por testes de simulação.
8. **Acessível.** Retorno por vibração opcional, sons opcionais, cores dos carros distinguíveis também pela forma (carreta, caminhonete, ônibus).

## Ordem das features

| Pasta | Feature |
|---|---|
| `001-corrida-base` | Pista em falso 3D, troca de faixa, trânsito, colisão, pontuação, game over |
| `002-cones-garagem-recordes` | Moeda (cones), garagem com carros desbloqueáveis, recordes |
| `003-terrenos-e-dificuldade` | Troca de terreno, velocidade crescente, depois mais fluxo e carretas |
| `004-missoes` | Missões ativas com recompensa em cones |
| `005-anuncios-audio-publicacao` | AdMob + UMP, música e sons, logo, Play Store |
