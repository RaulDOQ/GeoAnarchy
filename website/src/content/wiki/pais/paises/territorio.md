---
title: Território e manutenção
summary: Anexar e abandonar chunks (também no automático), a capital, a manutenção diária às 15:00, o que acontece com o banco devendo e o resumo da cobrança.
order: 4
---

## Anexar território

Cada chunk nova custa **{{pais.chunk}}**, pagos pelo **banco do país**. Fique na chunk e use:

```text
/pais anexar
```

Ou só `/anexar`. A chunk nova precisa **encostar** no território do país por um dos lados (as quinas não contam). Uma chunk é a coluna inteira, do fundo do mundo até o céu.

| Comando | O que faz |
|---|---|
| `/pais anexar` | Anexa a chunk onde você está |
| `/pais anexar auto` | Liga o modo automático: cada chunk livre em que você entra e que encosta no país é anexada. Digite de novo para desligar |
| `/pais abandonar` | Devolve a chunk onde você está ao mundo |
| `/pais abandonar auto` | Pergunta antes; confirmado, cada chunk do país em que você entra é abandonada. Digite de novo para desligar |
| `/pais mapa` | Mapa de 9 × 5 chunks em volta de você, com o dono de cada uma |

- Anexar precisa do interruptor "anexar" (no começo, só o líder).
- Se o banco não tiver o bastante, a chunk **não é anexada**, e o aviso traz o botão **[Depositar]** com o que falta. O seu dinheiro não cobre a falta.
- O modo automático desliga sozinho quando falta dinheiro no banco ou espaço no limite, dizendo o motivo. Sair do jogo também desliga. Um automático desliga o outro.
- **Abandonar uma chunk não devolve dinheiro.**
- Não dá para abandonar a capital, a chunk de um lote, uma chunk com bandeira de guerra, nem uma chunk que dividiria o território em dois: abandone antes as chunks que ficariam separadas.
- O tamanho máximo depende do nível: **{{niveis.1.chunks}} chunks** na Tribo, até **{{niveis.10.chunks}}** na Superpotência (veja [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/)).

> **Exemplo:** o Pedro quer cercar um lago perto de Lisboa. Ele digita `/pais anexar auto` e nada em volta dele de barco: cada chunk em que entra vira de Portugal. Quando o banco chega a ₲ 50, a próxima chunk não dá, e o modo automático desliga com o aviso "falta dinheiro no banco".

Um território longe do país, do outro lado do mar, é uma **colônia**, a partir do nível Estado. Veja [Lotes, áreas e colônias](/wiki/pais/paises/lotes-areas-colonias/#colônias).

## A capital

- A capital é a chunk onde o país foi fundado. Quem morre volta na sua cama; sem cama, no **ponto da capital**: onde o líder estava ao fundar o país ou ao usar `/pais capital` pela última vez, mesmo dentro de uma casa.
- O líder muda a capital ficando na chunk nova: `/pais capital`. Uma vez a cada **7 dias**, nunca durante uma guerra, nunca para a chunk de um lote, nunca numa colônia.
- Se a capital é capturada numa guerra, a capital passa a ser a chunk do país mais perto da antiga, e o líder pode escolher outra uma vez, na hora, ainda durante a guerra.
- Quem não é do país vê só a região da capital, de 100 em 100 blocos: "perto de x 1.200, z -300".
- A capital pode ter um nome, como "Lisboa": `/pais capital nome <nome>` (veja [Como um país funciona](/wiki/pais/paises/como-funciona/#lema-nome-da-capital-e-boas-vindas)).

## Manutenção

Todo dia, às **{{pais.manutencaoHora}}** (horário de Brasília), o banco do país paga **{{pais.manutencao}} por chunk**. O preço de cada chunk sobe **₲ 1** a cada **50 chunks** que o país tem.

| Chunks do país | Preço de cada chunk | Por dia |
|---|---|---|
| 30 | {{pais.manutencao}} | {{pais.manutencao * 30}} |
| 60 | ₲ 21 | ₲ 1.260 |
| 100 | ₲ 22 | ₲ 2.200 |

- Um país novo **não paga** manutenção nos primeiros **{{pais.semManutencaoDias}} dias**.
- Os níveis 5, 7 e 9 deixam a manutenção **10% mais barata** cada um (30% no nível 9).
- `/pais banco` mostra quanto o país paga por dia e por **quantos dias** o saldo paga a manutenção.
- Se o servidor estava desligado na hora, a cobrança acontece uma vez só, quando ele liga.

### Se faltar dinheiro

O banco **fica negativo**: o país passa a dever. Depois de **{{pais.manutencaoDividaDias}} dias devendo**, todo dia o país **perde uma chunk**, até pagar a dívida:

- a chunk mais longe da capital que não divida o território (as colônias vão antes do território principal);
- nunca a capital;
- as chunks de lotes ficam por último.

O país em si não é apagado. Quem vinculou o Discord recebe um aviso quando falta dinheiro, quando o banco fica devendo e quando o país perde uma chunk (veja [Discord e o bot](/wiki/geral/discord/)).

> **Atenção:** se uma chunk perdida tinha uma lojinha, ela fecha. Deixe sempre uma reserva no banco com `/depositar <valor>`.

### O resumo da cobrança

Depois da cobrança de cada dia, o líder e os Ministros recebem o resumo **COBRANÇA DIÁRIA**: a manutenção, os impostos e os aluguéis do dia, quem ficou devendo imposto e o saldo do banco. Quem estava offline vê o resumo quando entra, com as cobranças que perdeu somadas. Com o banco devendo, o resumo diz em quanto tempo o país começa a perder chunks, com um botão para depositar o que falta.

O imposto que o país cobra dos membros está em [O banco do país](/wiki/pais/economia/banco/#impostos-dos-membros).
