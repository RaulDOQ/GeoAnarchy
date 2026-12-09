---
title: Ter uma lojinha
summary: Pedir uma lojinha ao líder do país, montar o estoque, pôr itens à venda, comprar dos outros e aumentar a área.
order: 7
---

## Quem pode ter

Qualquer **membro de um país**, dentro das terras do próprio país. Cada jogador pode ter até **{{lojinha.porJogador}} lojinhas**, contando os pedidos que ainda esperam resposta. O dinheiro das vendas é seu.

## Pedir uma lojinha

Fique onde quer a lojinha e digite:

```text
/lojinha criar Ferro do Zé
```

A área é de **10×10 blocos à sua volta**, do fundo do mundo até o céu. Ela aparece em partículas por alguns segundos (para ver de novo: `/lojinha borda`). Para o pedido valer:

- a área toda precisa estar nas terras do seu país;
- ela não pode encostar em outra lojinha;
- não pode haver **nenhum baú ou barril** dentro dela. Uma lojinha nunca fica com baús que já existiam: os baús da loja você coloca depois;
- o nome tem de 1 a 24 caracteres.

O pedido vai para o **líder** do país, que aprova ou recusa. Ele tem **{{lojinha.diasPedido}} dias** para responder. Quando ele aprova, você paga **{{lojinha.custo}}** na hora, mesmo que esteja offline. Se não tiver o dinheiro nesse momento, o pedido é apagado.

## O estoque

Depois de aprovada, coloque **baús, baús com armadilha e barris** dentro da área: tudo o que estiver neles é o estoque. **Baús de cobre não contam.**

- O que alguém compra sai desses baús.
- O que alguém vende para você entra neles, se houver espaço.
- Para repor ou tirar itens, abra os baús normalmente.

## Vender

Segure o item na mão, fique dentro da lojinha e digite o preço de **cada unidade**:

```text
/lojinha vender 300
```

Pode ser qualquer item, até encantado ou com nome: o cliente recebe exatamente igual ao que você segurou. Para mudar o preço, clique na oferta no menu `/lojinha`. Para tirar a oferta, **Shift + clique** nela.

## Comprar dos outros

Uma **ordem de compra** diz que item você quer, quanto paga por unidade e até quantos:

```text
/lojinha comprar iron_ingot 3 640
```

Isso compra até 640 lingotes de ferro, a ₲ 3 cada. No menu também dá para escolher o item numa lista. Só itens comuns, sem nome, encantamento ou dano.

- O pagamento sai do **seu saldo**, na hora de cada venda. Se você ficar sem dinheiro, ninguém consegue vender e você recebe um aviso.
- O limite diminui a cada venda. Quando chega a zero, a ordem para até você dar um novo limite.
- Os itens comprados entram nos baús da lojinha.

Cada lojinha tem até **27 itens à venda e 27 ordens de compra**.

## A área é só sua

Dentro da área, só **você e o líder do país** podem quebrar ou colocar blocos, abrir baús, usar baldes e mexer em molduras, suportes de armadura e estantes. Os outros membros do país negociam pelo `/lojinha`.

- Funis, carrinhos com funil e liberadores **não tiram nada** dos baús da lojinha.
- Um baú colocado do lado de fora da borda não se junta a um baú de dentro.
- Para quem não é do país valem as regras normais das terras. **Numa guerra, os inimigos podem saquear os baús**, como qualquer outro baú do país.

## Aumentar

Dentro da sua lojinha:

```text
/lojinha expandir
```

| Tamanho | Custo |
|---|---|
| 10×10 → 15×15 | {{lojinha.ampliar15}} |
| 15×15 → 20×20 (o máximo) | {{lojinha.ampliar20}} |

A área cresce em volta do mesmo centro. O líder também precisa aprovar, e a parte nova não pode ter baús nem barris.

## Avisos

Você recebe um aviso quando alguém compra, quando uma ordem enche, quando um item acaba e quando falta saldo para uma ordem. Se estiver offline, recebe um resumo ao entrar.

## Fechar

```text
/lojinha fechar
```

O jogo pergunta antes. As ofertas são apagadas, **os baús ficam onde estão** e **nada do que foi pago volta**. A lojinha também fecha sozinha, do mesmo jeito, quando:

- você sai do país;
- parte da área deixa de ser terra do país (abandonada ou tomada numa guerra);
- o país acaba;
- o líder do país fecha a lojinha.
