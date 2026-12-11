---
title: Reinício e horários
summary: O reinício diário das {{servidor.reinicio}}, os avisos antes dele, e os outros horários fixos do servidor (a cobrança diária dos países, limpeza do chão).
order: 10
---

Todos os horários são de **Brasília**.

## O reinício diário

Todo dia, às **{{servidor.reinicio}}**, o servidor **reinicia**. Todo mundo é desconectado, o servidor desliga, liga de novo e em poucos minutos já dá para entrar outra vez.

Reiniciar todo dia deixa o servidor mais leve e rápido.

### Os avisos

O chat e a barra acima dos itens avisam quanto falta:

**30 minutos** · **10 minutos** · **1 minuto** · **30 segundos** · **3, 2, 1 segundo**

### O que acontece com as suas coisas

- **Nada se perde.** O mundo, os baús, o seu inventário, o seu dinheiro e os países são salvos antes de desligar.
- **Os túmulos continuam** onde estavam. As {{tumulo.horas}} horas de cada túmulo continuam contando enquanto o servidor está desligado (são só alguns minutos).
- **Estar em combate não importa:** ser desconectado pelo reinício não conta como sair em combate. Ninguém morre por isso.

> **Dica:** quando o aviso de 1 minuto aparecer, pare num lugar seguro. Não comece uma viagem de barco ou uma luta.

Quando o servidor volta, o bot avisa no [Discord](/wiki/geral/discord/).

## Os horários do dia

| Horário | O que acontece |
|---|---|
| **{{servidor.reinicio}}** | Reinício diário |
| **{{pais.manutencaoHora}}** | A cobrança diária dos países: cada país paga a **manutenção** do território, e os membros pagam o **imposto** e os **aluguéis** dos lotes (veja [Território e manutenção](/wiki/pais/paises/territorio/#manutenção)) |
| **Segunda-feira, 00:00** | A semana vira: [missões da semana](/wiki/geral/missoes-da-semana/) novas, os [rankings](/wiki/geral/rankings/) da semana começam de novo e, na primeira hora do dia, uma plantação fica [em falta](/wiki/economia/precos/#a-falta-da-semana) |
| **A cada 3 horas, no máximo** | Um baú de [suprimentos](/wiki/geral/suprimentos/) pode cair em terra livre, se houver 5 jogadores online |
| **A cada {{chao.limpezaMinutos}} minutos** | Limpeza dos itens soltos no chão, com um aviso 1 minuto antes (veja [Morrer e túmulos](/wiki/geral/morte-e-tumulos/#a-limpeza-do-chão)) |

## Ficar parado (AFK)

Depois de **5 minutos** sem se mexer, você aparece como **AFK** (longe do teclado). Você **não** é desconectado por isso. Para avisar que vai sair um pouco, digite `/afk`.
