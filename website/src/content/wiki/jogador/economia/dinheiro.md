---
title: Dinheiro e carteira
summary: O Geo, a sua carteira, como pagar outros jogadores e como escrever valores nos comandos.
order: 2
---

## O Geo

O **Geo** é a única moeda do servidor. É com ele que o mercado paga, que o `/shop` cobra, que as lojinhas negociam e que os outros plugins do servidor funcionam.

Todo jogador começa com **₲ 0**. O seu dinheiro fica na sua carteira, não no inventário: ele não cai no chão quando você morre e ninguém pode roubá-lo.

## A sua carteira

```text
/saldo
```

Mostra quanto você tem, por exemplo `Saldo: ₲ 1.234,50`. Para ver o dinheiro de outro jogador, use `/saldo Nome`. `/dinheiro` faz a mesma coisa.

## Pagar outro jogador

```text
/pagar Maria 250
```

Isso envia ₲ 250 para a Maria.

- Não tem taxa: a Maria recebe exatamente o que você enviou.
- O jogador precisa já ter entrado no servidor alguma vez. Ele não precisa estar online.
- O valor mínimo é 0,01.
- **Não dá para desfazer.** Confira o nome e o valor antes de apertar Enter.

Pelo Discord também dá para pagar, até {{discord.pagarPorDia}} por dia (veja [O Discord](/wiki/geral/discord/)).

## Como escrever valores

| Você digita | Significa |
|---|---|
| `250` | 250 |
| `12,5` ou `12.5` | 12 e 50 centavos |
| `1000`, `1k` ou `1,000` | mil |
| `1.000,00` | mil |
| `1.234,56` ou `1,234.56` | 1.234 e 56 centavos |
| `1.000.000` ou `1m` | um milhão |
| `2,5m` | 2.500.000 |
| `1b` | 1.000.000.000 |

> **Atenção:** `1.000`, com um ponto só e três números depois, **não é aceito**, porque pode querer dizer mil ou um. Escreva `1000` ou `1k`.

O jogo mostra os valores do jeito brasileiro, com o símbolo do Geo, **₲**: `₲ 1.234,50` são mil duzentos e trinta e quatro Geos e cinquenta centavos.

## Como ganhar dinheiro

- **Vendendo itens ao mercado**, com `/vender`. Veja [Vender ao mercado](/wiki/economia/vender/).
- **Vendendo para outros jogadores**, na sua [lojinha](/wiki/economia/ter-uma-lojinha/) ou para as ordens de compra das lojinhas deles.
- **Recebendo de outros jogadores**, por serviços, trocas ou salário do seu país.
- **Cumprindo as missões** de quem acabou de chegar, que pagam {{missoes.total}} no total. Veja [Missões e proteção](/wiki/geral/primeiros-passos/).
- **Cumprindo as [missões da semana](/wiki/geral/missoes-da-semana/)** (`/missoes`): até ₲ 8.500 por semana, para todos.
- **Levando uma [recompensa](/wiki/geral/recompensas/)**: mate quem tem Geos pela cabeça.
- **Vendendo uma plantação em falta**: toda segunda, uma plantação paga 50% a mais. Veja [A falta da semana](/wiki/economia/precos/#a-falta-da-semana).

## Quem tem mais

```text
/ricos
```

Mostra os jogadores mais ricos. Para ver outra página, escreva o número: `/ricos 2`.
