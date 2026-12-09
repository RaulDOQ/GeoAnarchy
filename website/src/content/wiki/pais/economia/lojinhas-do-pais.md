---
title: Lojinhas no país
summary: Aprovar ou recusar os pedidos de lojinha, o que conferir antes, e quando uma lojinha fecha.
order: 3
---

## Os pedidos

Um membro pede uma lojinha com `/lojinha criar <nome>`: uma área de 10×10 blocos nas terras do país. Ele também pode pedir para aumentar a dele, para 15×15 e depois 20×20. Todo pedido passa pelo **líder** do país.

- Se você estiver online, o pedido chega no chat com os botões **[Aprovar]** e **[Recusar]**.
- Se estiver offline, você recebe um aviso ao entrar.
- Todos os pedidos esperando ficam em:

```text
/lojinha pedidos
```

O menu mostra quem pediu, o nome, o tamanho, as coordenadas, o preço e há quanto tempo o pedido está esperando. Um pedido que você não responde em **{{lojinha.diasPedido}} dias** é apagado.

## Quanto custa e quem paga

Quem paga é **o membro que pediu**, só quando você aprova: {{lojinha.custo}} por uma lojinha nova, {{lojinha.ampliar15}} para ir a 15×15 e {{lojinha.ampliar20}} para ir a 20×20. Se ele não tiver o dinheiro na hora, o pedido é apagado. O país não paga nem recebe nada por isso.

Os seus próprios pedidos são aprovados na hora.

## O que conferir antes de aprovar

- **O lugar.** A lojinha ocupa a área do fundo do mundo até o céu. Lá dentro, só o dono e você mexem nos blocos.
- **O nome.** Ele aparece no `/lojinhas` e no mapa ao vivo para todo mundo.
- **Quem pediu.** Cada membro pode ter até {{lojinha.porJogador}} lojinhas.

O jogo já recusa sozinho uma área que sai das terras do país, que encosta em outra lojinha ou que tem baús ou barris dentro, e confere tudo de novo no momento da aprovação.

## O que o líder pode fazer numa lojinha

- **Abrir os baús, quebrar e colocar blocos** em qualquer lojinha do país, como o dono.
- **Fechar uma lojinha**, dentro dela:

```text
/lojinha fechar
```

As ofertas são apagadas, os baús ficam onde estão com tudo dentro, e o dono não recebe nada de volta. Ele recebe um aviso dizendo que o líder fechou.

## Quando uma lojinha fecha sozinha

- O dono sai do país ou é removido dele.
- Parte da área deixa de ser terra do país: abandonada, perdida por falta de manutenção, ou tomada numa guerra.
- O país acaba.

## Guerras

Numa guerra começada, os inimigos podem fazer no território tudo o que um membro pode: também saquear os baús das lojinhas. A regra de que só o dono mexe na área vale para os **membros do próprio país**.
