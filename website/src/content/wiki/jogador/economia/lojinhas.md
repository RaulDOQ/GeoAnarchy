---
title: Comprar nas lojinhas
summary: As lojas dos jogadores, dentro dos países. Como achar uma, comprar dela e vender para ela.
order: 6
---

## O que é uma lojinha

Uma **lojinha** é a loja de um jogador, num pedaço das terras do país dele. O estoque são os **baús e barris de verdade** que estão dentro da área: o que você compra sai deles, e o que você vende entra neles.

Numa lojinha dá para:

- **comprar** os itens que o dono vende, pelo preço que ele escolheu;
- **vender** para as ordens de compra do dono: ele diz que item quer, quanto paga e até quantos.

O preço não muda sozinho: é sempre o que o dono escreveu.

## Achar uma lojinha

```text
/lojinhas
```

Mostra tudo o que as lojinhas vendem e compram, em duas abas: **À venda** e **Comprando**. Cada oferta diz o item, o preço, a lojinha, o dono, o país, as coordenadas e o estoque visto da última vez. Para um item só:

```text
/lojinhas diamond
```

Aí aparece primeiro quem vende mais barato e quem compra mais caro. As lojinhas também aparecem no [mapa ao vivo](https://mapa.geoanarchy.net), na camada **Lojinhas**.

Não existe teleporte: você vai até lá.

## Comprar

Fique **dentro da área** da lojinha e digite:

```text
/lojinha
```

O menu mostra os itens à venda, com o preço e o estoque. Um botão leva às ordens de compra.

- **Clique** compra 1. **Shift + clique** compra uma pilha.
- Se faltar estoque, espaço ou dinheiro para tudo, o jogo compra o que der e avisa quantos foram.
- Acima de **{{compra.confirmarAcima}}**, o jogo pergunta antes, como no [/shop](/wiki/economia/itens-do-nether-e-do-end/).
- Se o dono mudou o preço enquanto o seu menu estava aberto, aparece `Esta oferta mudou` e o menu mostra o preço novo. Você nunca paga um preço que não viu.

Itens encantados ou com nome são vendidos exatamente como o dono os colocou: confira o item no menu.

## Vender para uma ordem de compra

Na página das ordens de compra do menu:

- **Clique** vende 1. **Shift + clique** vende até uma pilha do que você tem.
- Só itens **comuns**: sem nome, encantamento ou dano.
- O pagamento sai do saldo do dono. Se ele não tiver dinheiro, aparece `O dono não tem dinheiro para pagar` e você fica com os seus itens.
- A venda para quando a ordem chega ao limite ou os baús da lojinha enchem.

## O imposto do país

O líder de cada país pode cobrar um imposto de **0 a {{lojinha.impostoMax}}** nas lojinhas das terras dele. Quem **recebe** o dinheiro paga o imposto, e ele vai para o banco do país. O menu da lojinha mostra a taxa.

> **Exemplo, com 10%:** você compra um diamante por ₲ 30. Você paga ₲ 30; o dono recebe 27 e o país 3. Se você vende um diamante para uma ordem de 30, o dono paga 30, você recebe 27 e o país 3.

## Regras

- Ninguém negocia **em combate**.
- Você pode negociar em lojinhas de qualquer país, sendo membro dele ou não.
- Dentro da área, só o dono e o líder do país mexem nos blocos e nos baús. Para negociar, use sempre o `/lojinha`.

Quer ter a sua? Veja [Ter uma lojinha](/wiki/economia/ter-uma-lojinha/).
