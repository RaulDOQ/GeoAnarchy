---
title: O imposto das lojinhas
summary: Uma parte de cada negócio feito nas lojinhas do país vai para o banco. Quem paga e quanto.
order: 4
---

## Como definir

```text
/lojinha imposto 10
```

O valor vai de **0 a {{lojinha.impostoMax}}**. Começa em 0. Vale na hora, para todas as lojinhas das terras do país, e aparece no menu de cada uma.

Só o líder do país pode mudar.

## Quem paga

Paga **quem recebe o dinheiro** do negócio. O imposto sai do que essa pessoa recebe e vai para o banco do país.

| Negócio | Quem recebe | Com 10% sobre ₲ 30 |
|---|---|---|
| Um cliente **compra** de uma lojinha | O dono da lojinha | O cliente paga 30, o dono recebe 27, o país 3 |
| Um cliente **vende** para uma ordem de compra | O cliente | O dono paga 30, o cliente recebe 27, o país 3 |

Os centavos são arredondados para baixo a favor de quem recebe.

## Quanto cobrar

- **0%** deixa as lojinhas do país mais atraentes para quem vende e para quem compra.
- **Um imposto alto** enche o banco, mas os donos podem subir os preços para compensar, e os clientes podem preferir as lojinhas de outro país.

O imposto diário dos membros é outra coisa: veja [O banco do país](/wiki/pais/economia/banco/#impostos-dos-membros).
