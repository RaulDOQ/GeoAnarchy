---
title: Como os preços funcionam
summary: Por que o preço de um item cai quando muita gente vende, e como ele volta ao normal.
order: 4
---

## A regra

> **Quanto mais um item é vendido, menos ele vale. Com o tempo, o preço volta.**

O mercado é **um só para o servidor inteiro**: o preço é o mesmo de onde você vender. Cada item tem um **preço normal** e um **estoque normal**.

- **No estoque normal:** o mercado paga o preço normal. É o máximo que ele paga.
- **Acima do normal:** paga cada vez menos, até um preço mínimo.

## Um exemplo: diamantes

O preço normal do diamante é 100 Geos e o estoque normal é de 800 diamantes.

| Diamantes no mercado | O mercado paga por 1 |
|---|---|
| 800 (normal) | 100 Geos |
| 1.600 | 60 Geos |
| 2.400 | 43 Geos |
| 4.000 | 27 Geos |
| 5.600 ou mais | 20 Geos (o mínimo) |

## O preço cai enquanto você vende

Cada unidade é paga pelo preço daquele instante. Quando você vende a primeira, o estoque sobe e a segunda já vale um pouco menos. O menu de venda e o `/mercado` já mostram o valor certo para a quantidade que você tem.

Vender tudo de uma vez ou aos poucos dá o mesmo resultado. Não existe truque de dividir a venda.

## Quando o mercado fica cheio

O mercado para de comprar um item quando chega a **10 vezes o estoque normal** dele. Com diamantes, isso é 8.000 unidades. Aparece `Cheio: não está comprando mais agora`. Ele volta a comprar quando o estoque baixar.

## O estoque em excesso some aos poucos

A cada 30 minutos, uma parte do estoque que está **acima do normal** desaparece, como se o mundo estivesse consumindo os itens.

- Itens baratos e comuns somem mais rápido (pedra, terra, areia).
- Itens valiosos somem devagar (diamante, esmeralda).
- A quantidade varia um pouco a cada vez.

> **Exemplo:** com 2.000.000 de pedregulhos no mercado, cerca de 40.000 somem a cada meia hora. Com 1.000 diamantes, cerca de 1.

Por isso o preço volta ao normal com o tempo, mesmo depois que alguém despejou uma montanha de itens.

## Matéria-prima e item processado

Um item que passou por fornalha, defumador ou fogueira vale mais do que a matéria-prima dele:

| Matéria-prima | Processado | Quanto a mais |
|---|---|---|
| Ferro bruto, 8,20 | Lingote de ferro, 10 | 22% |
| Ouro bruto, 16,40 | Lingote de ouro, 20 | 22% |
| Cobre bruto, 2,05 | Lingote de cobre, 2,50 | 22% |
| Carne crua, 1,50 | Carne assada, 1,90 | 27% |
| Tronco de carvalho, 1 | Carvão vegetal, 1,30 | 30% |
| Areia, 0,08 | Vidro, 0,10 | 25% |
| Pedregulho, 0,05 | Pedra, 0,06 | 20% |

## Resumo para ganhar mais

- Funda os minérios e cozinhe a carne antes de vender.
- Se o preço de um item despencou, venda outra coisa e espere: ele se recupera sozinho.
- Itens raros ou encantados valem mais vendidos a outros jogadores, numa [lojinha](/wiki/economia/ter-uma-lojinha/).
