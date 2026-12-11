---
title: Vender ao mercado
summary: O servidor compra os seus itens, de onde você estiver, com /vender. Os preços estão no /mercado.
order: 3
---

## De qualquer lugar

O mercado do servidor compra itens comuns: minérios, comida, madeira, blocos, drops de mobs. Você vende **de onde estiver**, sem viajar, e o dinheiro cai na hora na sua carteira.

Só não dá para vender **em combate**: depois de bater ou apanhar de um jogador, espere o combate acabar.

## O menu de venda

```text
/vender
```

Abre um menu onde você coloca os itens que quer vender. Pode colocar **caixas de shulker cheias**: o que está dentro é vendido e a caixa volta para você.

- O botão mostra **quanto tudo vale** antes de você vender, item por item.
- Clique no botão para vender.
- O que o mercado não compra fica no menu: itens danificados, renomeados ou encantados, itens do Nether e do End, itens proibidos.
- Fechar o menu devolve tudo o que sobrou. Se o inventário estiver cheio, o resto cai aos seus pés.
- Se outro jogador vender o mesmo item enquanto o seu menu está aberto, o preço pode cair um pouco. Aí o botão mostra o valor novo e você clica de novo: o jogo nunca paga menos do que o botão mostrou.

> **Atenção:** se você morrer com o menu aberto, os itens dele caem junto com os seus, como se estivessem no inventário.

## Sem abrir o menu

| Comando | O que vende |
|---|---|
| `/vender mao` | O que está na sua mão |
| `/vender tudo` | Tudo do inventário que o mercado compra |
| `/vender diamond` | Todos os seus diamantes |
| `/vender diamond 32` | 32 diamantes |

O nome do item é o do Minecraft em inglês: `diamond`, `iron_ingot`, `oak_log`. O jogo completa o nome com a tecla Tab.

## Ver os preços

```text
/mercado
```

Mostra quanto o mercado paga **agora** por cada item, em abas por categoria (e a aba **Tudo**), e quanto valem os que você tem. O baú do menu abre o menu de venda. No canto aparece o item **em falta** da semana, que paga mais: veja [A falta da semana](/wiki/economia/precos/#a-falta-da-semana).

Se o seu país cobra imposto sobre vendas, uma parte de cada venda (até 10%) vai para o banco do país, e o chat mostra quanto foi.

O preço de um item cai quando muita gente vende e volta ao normal com o tempo. As **plantações** são o que mais paga. Veja [Como os preços funcionam](/wiki/economia/precos/).

## O que o mercado não compra

- **Itens do Nether e do End.** Eles são vendidos pelo [/shop](/wiki/economia/itens-do-nether-e-do-end/) e não podem ser vendidos de volta.
- **Itens danificados, renomeados ou encantados.** Esses você vende para outros jogadores, numa [lojinha](/wiki/economia/ter-uma-lojinha/).
- **Itens proibidos** no servidor (veja [Itens proibidos](/wiki/geral/itens-proibidos/)).

O mercado **não vende** itens comuns. Para comprar diamantes, ferro ou comida, procure as [lojinhas](/wiki/economia/lojinhas/) dos jogadores.
