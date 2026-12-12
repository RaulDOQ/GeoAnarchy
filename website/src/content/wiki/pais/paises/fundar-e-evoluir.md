---
title: Fundar e evoluir
summary: Quanto custa criar um país, as regras do nome, os 10 níveis, o que cada um custa e pede, os prêmios, as bandeiras de guerra de cada nível e como um país acaba.
order: 3
---

## Criar um país

Fundar um país custa **{{pais.fundar}}**, tirados do seu dinheiro. Fique na chunk que vai ser a capital e use:

```text
/pais criar <nome>
```

- Você vira o **líder**, e o país nasce como **Monarquia**: o seu título é Rei ou Rainha (veja [Governos e revoluções](/wiki/pais/paises/governo/)).
- A chunk onde você está vira a **primeira chunk** e a **capital**. As outras você anexa depois, com `/pais anexar` ({{pais.chunk}} cada, pagos do banco).
- Ele começa no nível **Tribo**, com até **{{niveis.1.chunks}} chunks** e **{{niveis.1.membros}} membros**.
- Ele não paga manutenção nos primeiros **{{pais.semManutencaoDias}} dias**.
- Nos primeiros **{{guerra.idadeDias}} dias**, ele não recebe nem declara guerra.
- O banco começa **vazio**: o preço da fundação não vai para ele.

Cada jogador pode ter **um** país. O passo a passo completo está no [Tutorial](/wiki/pais/paises/tutorial/).

### O nome

- De **{{pais.nomeMin}} a {{pais.nomeMax}} letras**. As cores e os estilos não contam.
- Pode ter letras, números, espaços, apóstrofo, ponto e hífen, com cores, negrito e degradê. Monte as cores no [Gerador de cores](/wiki/ferramentas/), na aba **Nome de país**.
- Nomes da equipe, palavras proibidas e o nome de outro país são recusados.
- O jogo adivinha como o nome aparece numa frase ("do Japão", "da França", "de Portugal") e o líder corrige com `/pais frase`.

Para trocar o nome: `/pais nome <nome novo>`. É **{{pais.renomear}}** e pode ser feito quantas vezes quiser.

No chat e no tab, um nome com mais de 15 letras aparece cortado, com "…" (como "República Feder…"), a não ser que o líder dê ao país um **nome curto**: `/pais nomecurto <nome>`, de 2 a 15 letras, com as mesmas cores e estilos.

## Os 10 níveis

Subir de nível custa dinheiro, pago **uma vez** pelo banco do país. Cada nível também pede um número de **membros** (o líder conta).

```text
/pais nivel
```

Mostra o próximo nível, o preço, o que falta e o que ele dá. Quando tudo estiver pronto, `/pais nivel subir` ou o botão no menu. Só o líder sobe o nível. Quando falta dinheiro no banco, o aviso traz o botão **[Depositar]** com o que falta.

| Nível | Nome | Custo | Pede | Chunks | Membros | Bandeiras de guerra |
|---|---|---|---|---|---|---|
| 1 | Tribo | grátis | | {{niveis.1.chunks}} | {{niveis.1.membros}} | 5 |
| 2 | Território | {{niveis.2.custo}} | {{niveis.2.membrosPedidos}} membros e 4 chunks | {{niveis.2.chunks}} | {{niveis.2.membros}} | 7 |
| 3 | Microestado | ₲ 5.000 | 3 membros | 225 | 25 | 8 |
| 4 | Estado | ₲ 10.000 | 5 membros | 325 | 30 | 10 |
| 5 | País Emergente | ₲ 15.000 | 7 membros | 450 | 35 | 12 |
| 6 | País Desenvolvido | ₲ 50.000 | 10 membros | 600 | 45 | 13 |
| 7 | Potência Regional | ₲ 80.000 | 13 membros | 775 | 55 | 15 |
| 8 | Potência | ₲ 120.000 | 16 membros | 975 | 65 | 17 |
| 9 | Grande Potência | ₲ 200.000 | 20 membros | 1.200 | 80 | 18 |
| 10 | Superpotência | {{niveis.10.custo}} | 25 membros | {{niveis.10.chunks}} | 100 | 20 |

"Chunks" e "Membros" são o limite do país naquele nível. "Bandeiras de guerra" é quantas bandeiras o país pode ter de pé ao mesmo tempo numa guerra (veja [Guerras](/wiki/pais/paises/guerras/)).

### Os prêmios

| Nível | Nome | Prêmio a mais |
|---|---|---|
| 4 | Estado | A primeira **colônia** |
| 5 | País Emergente | Manutenção **10% mais barata** |
| 6 | País Desenvolvido | Mobs mortos por membros dão **20% mais XP** |
| 7 | Potência Regional | Manutenção mais 10% mais barata, spawners **15% mais rápidos**, a segunda colônia |
| 8 | Potência | **15% de chance** de +1 de cada drop dos mobs, plantas com **10% de chance** de crescer um estágio a mais |
| 9 | Grande Potência | Manutenção mais 10% mais barata |
| 10 | Superpotência | A terceira colônia |

Os prêmios **se somam**: um país no nível 9 paga **30% menos** de manutenção. Os prêmios de fazenda (plantas, spawners, XP e drops) valem só **dentro do território** do país; o XP e os drops, só para os mobs que os **membros** matam. As colônias estão em [Lotes, áreas e colônias](/wiki/pais/paises/lotes-areas-colonias/).

Fora de guerra, os níveis não dão efeitos de poção. Numa guerra, os defensores ganham o **reforço da defesa** do nível (veja [Guerras](/wiki/pais/paises/guerras/#o-reforço-da-defesa)).

Um nível só se perde numa **guerra**: capitular tira **1 nível**, e render-se tira **{{guerra.rendicaoNiveis}}**. Perder membros ou chunks não tira nível. Um país que desce de nível fica com as colônias que tem; só não funda outra.

> **Exemplo:** Portugal tem 4 membros, 10 chunks e ₲ 9.000 no banco. Já pode subir para Território ({{niveis.2.membrosPedidos}} membros e 4 chunks, {{niveis.2.custo}}) e depois para Microestado (3 membros, ₲ 5.000), se tiver o dinheiro. Para Estado, vai precisar de 5 membros e de ₲ 10.000.

Do nível 1 ao 10, o total é **₲ 983.000**.

## O fim de um país

- **O líder encerra:** `/pais fim` (nunca numa guerra). O país acaba em **24 horas**; `/pais fim cancelar` desiste. Uma guerra que começa nesse tempo segura o fim até ela acabar.
- **Sem ninguém:** um país sem **nenhum membro online** por **{{pais.diasSemNinguem}} dias** seguidos acaba do mesmo jeito (só contam os dias com o servidor ligado).
- **Numa guerra civil**, um país que perde todo o território acaba (veja [Governos e revoluções](/wiki/pais/paises/governo/#guerra-civil)).

No fim, o dinheiro do banco é **dividido igualmente** entre todos os membros, o líder também, e o território volta a ser terra livre. O que acontece com as lojinhas está em [Se o país acabar](/wiki/pais/economia/fim-do-pais/).
