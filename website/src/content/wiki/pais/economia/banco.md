---
title: O banco do país
summary: "O dinheiro do país: de onde vem, para onde vai e quanto custa manter o território."
order: 2
---

## O banco

Cada país tem **um banco**, em Geos. É o mesmo banco que paga a **manutenção** do território.

```text
/pais bank deposit 50000
/pais bank withdraw 10000
```

Por padrão, só o Fundador deposita e saca. Ele pode liberar isso para um cargo (veja [Como um país funciona](/wiki/pais/paises/como-funciona/)).

## O que entra

- Os depósitos dos membros.
- O **imposto das lojinhas**, se o Fundador cobrar um (veja [O imposto das lojinhas](/wiki/pais/economia/imposto/)).

## O que sai

- A manutenção do território.
- Os chunks a mais que o país compra.
- Os saques.

### Quanto custa ter um país

| | Valor |
|---|---|
| Fundar o país | 20.000 Geos, pagos por quem funda. Vem com 9 chunks |
| Cada chunk a mais | 1.000 Geos |
| Manutenção | 200 Geos por chunk, **todo dia às 15:00** |

> **Exemplo:** um país com 30 chunks paga 6.000 Geos por dia. Se o banco não tiver esse valor, o país perde os chunks mais novos até a conta fechar. O país em si não é apagado.

Um país novo não paga manutenção nos primeiros 2 dias. Os níveis 5, 7 e 9 do país deixam a manutenção 10% mais barata cada um.

> **Atenção:** se uma lojinha fica num chunk que o país perde, ela fecha. Mantenha o banco em dia.

## O que não vai para o banco

O preço que um membro paga para ter uma lojinha (5.000 Geos) e para aumentá-la **não vai para o país**: esse dinheiro sai da economia.
