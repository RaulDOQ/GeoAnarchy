---
title: O banco do país
summary: "O dinheiro do país: de onde vem, para onde vai, quem pode mexer e quanto custa manter o território."
order: 2
---

## O banco

Cada país tem **um banco**, em Geos. É dele que sai quase tudo o que o país paga.

```text
/pais banco depositar 5000
/pais banco
/pais banco sacar 1000
```

`/pais banco` sozinho mostra quanto tem. Os atalhos fazem o mesmo: `/depositar 5000`, `/banco` e `/sacar 1000`.

No Discord, `/depositar` também deposita no banco do seu país, e `/pais` mostra quanto tem (veja [Discord e o bot](/wiki/geral/discord/)).

### Quem pode mexer

Todo membro do país (Civil e Ministro) pode depositar. Sacar, no começo, só o Fundador: ele pode liberar **Sacar dinheiro** para um cargo, no menu de cargos (veja [Como um país funciona](/wiki/pais/paises/como-funciona/)).

> **Atenção:** da declaração até o fim de uma guerra, **ninguém saca** do banco do país. Se o país perder a guerra, o vencedor leva **20%** do que estiver lá; se o país se render, **50%** (veja [Guerras](/wiki/pais/paises/guerras/)).

## O que entra

- Os depósitos dos membros.
- Os **impostos** que os membros pagam todo dia, se o país cobrar (até ₲ 50 por membro).
- Os **aluguéis** de terrenos.
- O **imposto das lojinhas**, se o Fundador cobrar um (veja [O imposto das lojinhas](/wiki/pais/economia/imposto/)).
- O que o país ganha vencendo uma guerra: 20% do banco do perdedor, ou 50% se ele se render.

## O que sai

- A **manutenção** do território, todo dia.
- Os chunks novos.
- A subida de nível, a troca de nome e a troca de Fundador.
- Os saques.
- O que o país perde numa guerra: 20% do banco, ou 50% se ele se render.

### Quanto custa ter um país

| | Valor |
|---|---|
| Fundar o país | ₲ 2.000, pagos por quem funda. Vem com 9 chunks |
| Cada chunk a mais | ₲ 100 |
| Manutenção | ₲ 20 por chunk, **todo dia às 15:00** |
| Trocar o nome | ₲ 1.000 (uma vez por dia) |
| Passar o país para outro Fundador | ₲ 500 |
| Subir de nível | De ₲ 3.000 a ₲ 500.000 (veja [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/)) |

> **Exemplo:** um país com 30 chunks paga ₲ 600 por dia. Se o banco não tiver esse valor, o país perde os chunks mais novos até a conta fechar. O país em si não é apagado.

Um país novo não paga manutenção nos primeiros 2 dias. **O banco começa vazio** (os ₲ 2.000 da fundação não ficam nele): deposite antes da primeira cobrança, porque com o banco a ₲ 0 o país perde **todos** os chunks. Os níveis 5, 7 e 9 deixam a manutenção 10% mais barata cada um.

> **Atenção:** se uma lojinha fica num chunk que o país perde, ela fecha. Mantenha o banco em dia.

## O que não vai para o banco

O preço que um membro paga para ter uma lojinha (₲ 500) e para aumentá-la **não vai para o país**: esse dinheiro sai da economia.
