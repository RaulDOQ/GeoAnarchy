---
title: Território e manutenção
summary: Anexar chunks, a distância entre países, colônias, a manutenção diária, impostos dos membros, aluguel de terrenos e o que acontece com um país abandonado.
order: 4
---

## Anexar território

Cada chunk novo custa **{{pais.chunk}}**, pago pelo banco do país. Fique no chunk e use:

```text
/pais anexar
```

Ou só `/anexar`. Os comandos desta tabela também funcionam sem o `/pais` na frente, como `/anexar raio 2` e `/desanexar`.

| Comando | O que faz |
|---|---|
| `/pais anexar` | Anexa o chunk onde você está |
| `/pais anexar auto` | Anexa cada chunk em que você entra enquanto anda (para sozinho depois de 2 minutos). Digite de novo para parar |
| `/pais anexar raio <número>` | Anexa os chunks em volta de você |
| `/pais anexar lista` | Lista os chunks do país |
| `/pais desanexar` | Libera o chunk onde você está |

- Se o banco não tiver o bastante, o chunk **não é anexado**. O seu dinheiro não cobre a falta: deposite antes com `/pais banco depositar <valor>` (ou só `/depositar <valor>`).
- **Liberar um chunk não devolve dinheiro.**
- Da declaração até o fim de uma guerra, o país não pode anexar nem liberar chunks.
- O tamanho máximo depende do nível: **{{niveis.1.chunks}} chunks** na Tribo, até **{{niveis.10.chunks}}** na Superpotência (veja [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/)).

### A distância entre países

Entre dois países sempre fica pelo menos **1 chunk livre**. Você não consegue anexar um chunk colado no território de outro país, a não ser que vocês sejam **aliados** (veja [Aliados, inimigos e nações](/wiki/pais/paises/diplomacia/)).

### Colônias

Os chunks novos precisam encostar no território que o país já tem. Um chunk anexado longe de tudo vira uma **parte separada**: uma colônia.

Um país pode ter **até {{pais.partes}} partes separadas**: o território principal e até **{{pais.colonias}} colônias** em qualquer lugar do mapa.

> **Exemplo:** Portugal fica em Lisboa e quer uma base no Brasil. O Pedro viaja até lá de barco e anexa um chunk na Bahia. Esse chunk é uma colônia de Portugal. Os chunks que ele anexar colados nela fazem parte da mesma colônia.

## Manutenção

Todo dia, às **{{pais.manutencaoHora}}** (horário de Brasília), o banco do país paga **{{pais.manutencao}} por chunk**.

> **Exemplo:** um país com 300 chunks paga {{pais.manutencao * 300}} por dia. No nível 9, com 30% de desconto, paga {{pais.manutencao * 210}}.

- Um país novo **não paga** manutenção nos primeiros **{{pais.semManutencaoDias}} dias**.
- Os níveis 5, 7 e 9 deixam a manutenção **10% mais barata** cada um.
- `/pais manutencao` mostra quanto o país vai pagar na próxima cobrança.
- Quando o banco não tem o bastante, o jogo avisa a partir de **6 horas** antes da cobrança, e lembra os membros que podem depositar a cada hora. Quem vinculou o Discord também recebe um aviso.

### Se faltar dinheiro

O país **perde os chunks mais novos**, quantos forem precisos para a conta fechar. Só o banco paga: o dinheiro do Fundador não cobre a falta. Isso se repete todo dia enquanto faltar dinheiro. O país em si não é apagado.

> **Atenção:** se um chunk perdido tinha uma lojinha, ela fecha. Deixe sempre uma reserva no banco com `/depositar <valor>`.

## Impostos dos membros

O país pode cobrar de cada membro um imposto diário de até **{{pais.impostoMembroMax}}**, que vai para o banco. A cobrança é junto com a manutenção, às {{pais.manutencaoHora}}.

- `/impostos` mostra os próximos impostos a pagar.
- O jogo avisa a cada 2 horas o membro que não tem dinheiro para pagar.
- Quem **não tiver o dinheiro** na hora da cobrança é **removido do país**.

> **Dica:** um imposto alto ajuda a pagar a manutenção, mas pode fazer membros novos perderem o lugar no país. Comece com pouco.

## Alugar terrenos

O país pode dividir partes do território em **áreas** e **alugar** ou **vender** cada uma a outros jogadores. O dinheiro do aluguel vai para o banco do país. Quem aluga vira **Inquilino** naquela área.

- Cada país pode ter até **20 áreas**.
- Cada jogador pode alugar até **3 terrenos** ao mesmo tempo.
- `/pais rental list` mostra todas as ofertas de aluguel do servidor.

A área é marcada com a **Ferramenta de seleção** (a enxada de ouro do Lands).

## Países abandonados

O servidor confere todo dia, às **04:00**, se o Fundador de cada país está sumido. Quanto mais ele já jogou, mais tempo pode ficar fora:

| Tempo de jogo do Fundador | Pode ficar sem entrar por |
|---|---|
| Menos de 5 horas | 7 dias |
| 5 horas ou mais | 14 dias |
| 2 dias ou mais | 30 dias |
| 7 dias ou mais | 45 dias |

Passado esse tempo:

1. o país vai para o **membro ativo de cargo mais alto**, que vira o novo Fundador;
2. se nenhum membro estiver ativo, o país é **apagado**, e o território volta a ser Terra de ninguém.

Os membros são avisados **3 dias** antes. Se o Fundador entrar no servidor, o país fica com ele. Um país em guerra nunca é apagado até a guerra acabar.

O que acontece com o banco e as lojinhas de um país apagado está em [Se o país acabar](/wiki/pais/economia/fim-do-pais/).
