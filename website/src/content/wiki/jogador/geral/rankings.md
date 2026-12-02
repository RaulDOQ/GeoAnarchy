---
title: Rankings
summary: Quem mais jogou e quem mais matou (/ranks), os mais ricos (/ricos), os melhores nas skills (/skills top) e o ranking dos países (/pais top).
order: 13
---

## Os comandos

| Comando | O que mostra |
|---|---|
| `/ranks` | Os **5** jogadores que mais jogaram e os **5** que mais mataram jogadores |
| `/ricos` | Os jogadores com mais Geos, **10** por página (`/ricos 2` para a página 2) |
| `/skills top` | Os **10** melhores somando o nível de todas as skills |
| `/skills top <skill>` | Os **10** melhores numa skill só |
| `/pais top` | O ranking dos países |

## Quem mais jogou e quem mais matou

`/ranks` mostra duas listas:

- **Quem mais jogou:** as horas de jogo de cada um, desde a primeira entrada. O tempo de quem está online é atualizado de poucos em poucos minutos.
- **Quem mais matou jogadores:** as kills contra outros jogadores, em qualquer lugar. Cada kill conta na hora.

Logo depois que o servidor liga (como no [reinício diário](/wiki/geral/reinicio-e-horarios/)), o `/ranks` pode avisar que ainda está calculando. A lista completa aparece em pouco tempo.

## Os mais ricos

`/ricos` lista os jogadores com mais Geos, do mais rico para o menos rico, 10 por página. Também funciona como `/baltop`. Como ganhar Geos está em [Visão geral da economia](/wiki/economia/visao-geral/).

## As skills

`/skills top` ordena pelo **nível total**: a soma dos níveis das 9 skills. Com o nome de uma skill depois, mostra só ela:

`mineracao`, `lenhador`, `escavacao`, `agricultura`, `pesca`, `espadas`, `machados`, `arquearia`, `defesa`

> **Exemplo:** `/skills top pesca` mostra os 10 melhores pescadores do servidor.

- Em caso de empate no nível, fica na frente quem tem mais XP.
- Se você não estiver entre os 10, a sua posição aparece no fim da lista.
- `/skills ranking` faz o mesmo que `/skills top`.

## Os países

`/pais top` abre a lista dos países, em ordem. No menu dá para mudar o que conta: banco, nível, chunks, membros, abates/mortes ou vitórias/derrotas.
