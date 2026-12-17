# Respostas para a Play Console — Rodovia Maluca

## Ficha da loja
- Nome: Rodovia Maluca (pt-BR) / Crazy Highway (en-US) — textos em `listing/`.
- Categoria: Jogo → Corrida (alternativa: Casual).
- Ícone: `play_icon_512.png` (512×512, sem transparência).
- Imagem de destaque: `feature_graphic_pt.png` e `feature_graphic_en.png` (1024×500).
- Capturas: `screenshots/pt_01..06.png` e `screenshots/en_01..06.png` (1080×1920). Enviar uma por vez, na ordem; na tradução en-US, remover as herdadas do pt-BR e enviar as `en_`.
- E-mail: fernandofilho1310@gmail.com · Site: https://ferfilho1310.github.io/crazyhighway/
- Política de privacidade: https://ferfilho1310.github.io/crazyhighway/privacy-policy.html

## Conteúdo do app
- Acesso ao app: sem login, todas as funções liberadas.
- Anúncios: **Sim**.
- ID de publicidade: **Sim**, usado para publicidade e análise (AdMob).
- Público-alvo: **13 anos ou mais** (não é direcionado a crianças).
- Classificação (IARC): jogo; sem violência explícita (batida de carro sem pessoas, sem sangue), sem linguagem imprópria, sem apostas, sem compras, sem interação entre usuários → esperado **Livre**.

## Segurança dos dados (pelo SDK do AdMob)
| Dado | Coletado | Compartilhado | Finalidade |
|---|---|---|---|
| Local aproximado | Sim | Sim | Publicidade, análise, prevenção de fraudes |
| Interações no app | Sim | Sim | Publicidade, análise |
| Registros de falhas e diagnóstico | Sim | Sim | Análise |
| IDs do dispositivo (ID de publicidade) | Sim | Sim | Publicidade, análise, prevenção de fraudes |

- Dados criptografados em trânsito: **Sim**.
- O usuário pode pedir exclusão: não há conta; o progresso fica só no aparelho (apagar o app apaga tudo).
- Coleta obrigatória? Não pode ser desativada no app, exceto pelo consentimento (UMP) onde a lei exige.

## Antes de enviar
1. Preencher os 3 IDs reais do AdMob em `app/build.gradle.kts`.
2. Subir `versionCode` a cada envio e guardar o `mapping.txt`.
3. Gerar o APK release assinado, instalar e abrir no celular.
4. Ativar o GitHub Pages: Settings → Pages → branch `master`, pasta `/docs`.
5. Depois de publicar: vincular o app ao AdMob e criar `app-ads.txt` em https://ferfilho1310.github.io/app-ads.txt com:
   `google.com, pub-2528240545678093, DIRECT, f08c47fec0942fa0`
6. Depois do lançamento: acompanhar memória (P90) e tamanho do DEX no Android vitals.
