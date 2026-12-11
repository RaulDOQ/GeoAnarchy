---
title: O banco do país
summary: "O dinheiro do país: depositar, sacar, o histórico, quem pode mexer, o imposto dos membros e sobre vendas, de onde vem e para onde vai o dinheiro, e quanto custa ter um país."
order: 2
---

## O banco

Cada país tem **um banco**, em Geos. É dele que sai quase tudo o que o país paga. **Ele começa vazio**: o preço da fundação não fica nele.

| Comando | O que faz |
|---|---|
| `/pais banco` | Mostra o saldo, a manutenção do dia e por quantos dias o saldo paga a manutenção (ou só `/banco`) |
| `/pais depositar <valor>` | Deposita no banco (ou só `/depositar <valor>`). `/pais depositar tudo` deposita todo o seu dinheiro |
| `/pais sacar <valor>` | Saca do banco (ou só `/sacar <valor>`). `/pais sacar tudo` saca tudo o que o banco tem |
| `/pais historico [página]` | Quem pôs ou tirou quanto, e quando (também a manutenção, os impostos e os aluguéis) |

Os valores podem ser escritos assim: `1000`, `1.000`, `1.000,50`, `1k`, `2m`.

No Discord, `/depositar` também deposita no banco do seu país, e `/pais` mostra quanto tem (veja [Discord e o bot](/wiki/geral/discord/)).

### Quem pode mexer

- **Depositar:** todo membro.
- **Sacar:** o líder, e os cargos com o interruptor "sacar" (veja [Como um país funciona](/wiki/pais/paises/como-funciona/#os-interruptores)).
- Quando o banco não tem o valor de uma chunk ou de um nível, o aviso traz o botão **[Depositar]** com o que falta.

> **Atenção:** da declaração até o fim de uma guerra, **ninguém saca** do banco do país. Se o país capitular, o vencedor leva **{{guerra.capitulacaoBanco}}** do que estiver lá; se o país se render, **{{guerra.rendicaoBanco}}** (veja [Guerras](/wiki/pais/paises/guerras/)).

## Impostos dos membros

O líder define um imposto **por dia** para cada cargo, cobrado às **{{pais.manutencaoHora}}** e pago ao banco:

```text
/pais imposto <cargo> <valor>
```

- `0` tira o imposto. `/pais imposto` mostra os impostos do país.
- Não há limite; acima de **{{pais.impostoConfirmar}}** por dia, o jogo pergunta "Tem certeza?".
- O líder não paga imposto.
- Quem não tem o dinheiro **fica devendo**: a dívida é cobrada quando ele entra no jogo e em toda cobrança. Ninguém é tirado do país por isso. Quem sai do país deixa a dívida para trás.

> **Exemplo:** o Pedro cobra ₲ 20 por dia dos Civis de Portugal: `/pais imposto civil 20`. Com 10 Civis, o banco ganha ₲ 200 por dia, o bastante para a manutenção de 10 chunks.

### Imposto sobre vendas

O líder também pode ficar com uma parte do que cada membro vende ao mercado com `/vender`: de **0 a 10%**, que vai do vendedor para o banco do país na hora da venda.

```text
/pais imposto venda <porcentagem>
```

- Também dá pelo botão de esmeralda no menu de impostos. `0` tira.
- Todo país começa com 0%.
- O vendedor lê no chat quanto foi: "Imposto do país: ₲ 5,18 (5 %) foi para o banco da Alfa."
- O valor é arredondado para baixo e nunca passa do que o vendedor tem.
- O PIB da semana conta a venda inteira.
- Quando o país cobra, o cartão do país, o `/pais info` e o cartão no mapa ao vivo mostram a porcentagem.

> **Exemplo:** o Pedro põe `/pais imposto venda 5`. Um Civil de Portugal vende ₲ 400 de cana: ₲ 20 vão para o banco e ₲ 380 para ele.

## O que entra

- Os depósitos dos membros.
- Os **impostos** dos membros, se o país cobrar.
- O **imposto sobre vendas**, se o líder cobrar um.
- Os **lotes** comprados e os **aluguéis** (veja [Lotes, áreas e colônias](/wiki/pais/paises/lotes-areas-colonias/)).
- O **imposto das lojinhas**, se o líder cobrar um (veja [O imposto das lojinhas](/wiki/pais/economia/imposto/)).
- O que o país ganha numa guerra: {{guerra.capitulacaoBanco}} do banco de quem capitula, {{guerra.rendicaoBanco}} de quem se rende, e o que os membros deles pagam.

## O que sai

- A **manutenção** do território, todo dia.
- As chunks novas e as colônias.
- A subida de nível.
- Os saques.
- O que o país perde numa guerra: {{guerra.capitulacaoBanco}} do banco se capitular, ou {{guerra.rendicaoBanco}} se se render.
- O que um lote comprado custou, devolvido a quem foi expulso do país.

### Quanto custa ter um país

| | Valor |
|---|---|
| Fundar o país | {{pais.fundar}}, pagos por quem funda. Vem com 1 chunk, a capital |
| Cada chunk a mais | {{pais.chunk}} |
| Manutenção | {{pais.manutencao}} por chunk, **todo dia às {{pais.manutencaoHora}}** (sobe ₲ 1 a cada 50 chunks) |
| Uma colônia | {{colonia.fundar}}, mais as 9 chunks dela |
| Trocar o nome | {{pais.renomear}}, quando quiser |
| Subir de nível | De {{niveis.2.custo}} a {{niveis.10.custo}} (veja [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/)) |

> **Exemplo:** um país com 30 chunks paga {{pais.manutencao * 30}} por dia. Se o banco não tiver esse valor, ele fica negativo; depois de {{pais.manutencaoDividaDias}} dias devendo, o país começa a perder uma chunk por dia. O país em si não é apagado (veja [Território e manutenção](/wiki/pais/paises/territorio/#se-faltar-dinheiro)).

Um país novo não paga manutenção nos primeiros {{pais.semManutencaoDias}} dias: deposite antes da primeira cobrança. Os níveis 5, 7 e 9 deixam a manutenção 10% mais barata cada um.

> **Atenção:** se uma lojinha fica numa chunk que o país perde, ela fecha. Mantenha o banco em dia.

## O que não vai para o banco

O preço que um membro paga para ter uma lojinha ({{lojinha.custo}}) e para aumentá-la **não vai para o país**: esse dinheiro sai da economia. O mesmo vale para o preço de fundar o país.
