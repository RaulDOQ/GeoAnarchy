---
title: Rankings
summary: Os rankings da semana e os de sempre (/ranks), os mais ricos (/ricos), os melhores nas skills (/skills top) e a lista dos países (/paises).
order: 13
---

## Os comandos

| Comando | O que mostra |
|---|---|
| `/ranks` | Os rankings **da semana**: os **3** primeiros de cada um, de jogadores e de países |
| `/ranks geral` | Os **5** jogadores que mais jogaram e os **5** que mais mataram jogadores, desde sempre |
| `/ricos` | Os jogadores com mais Geos, **10** por página (`/ricos 2` para a página 2) |
| `/skills top` | Os **10** melhores somando o nível de todas as skills |
| `/skills top <skill>` | Os **10** melhores numa skill só |
| `/paises` | Os países, do nível mais alto para o mais baixo |

`/ranking` é o mesmo que `/ranks`.

## Os rankings da semana

`/ranks` mostra os **3** primeiros da semana em cada ranking:

- **Jogadores:** XP de skills, vendas ao mercado, tempo de jogo e kills. Só conta o que cada um fez nesta semana.
- **Países:** nível e chunks (como estão agora) e guerras vencidas nesta semana.

Empates dividem o lugar. A semana zera toda **segunda-feira às 00:00**. Nessa hora, os 3 primeiros de cada ranking de jogador ganham uma tag até a outra segunda: **[TOP SKILLS]**, **[TOP MERCADO]**, **[TOP ONLINE]** e **[TOP KILLS]**. O resultado sai no [Discord](/wiki/geral/discord/).

## Quem mais jogou e quem mais matou, desde sempre

`/ranks geral` mostra duas listas:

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

`/paises` abre a lista dos países, do nível mais alto para o mais baixo; com o mesmo nível, primeiro os que têm mais membros. Um clique num país abre o cartão dele. O botão **PIB da semana** (o lingote de ouro), ou `/pais pib`, abre o ranking do que os membros de cada país venderam ao mercado nesta semana, de segunda a segunda, com a semana passada ao lado. Conta para o país em que o vendedor está na hora da venda.
