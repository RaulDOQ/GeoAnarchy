---
title: Fundar e evoluir
summary: Quanto custa criar um país, as regras do nome, os 10 níveis, o que cada um custa, o que ele pede (membros, tempo) e o que ele dá.
order: 3
---

## Criar um país

Fundar um país custa **{{pais.fundar}}**, tirados do seu dinheiro. Fique no lugar que vai ser o centro do país e use:

```text
/pais criar <nome>
```

- Você vira o **Fundador**.
- O país já nasce com os **9 chunks** em volta de você (um quadrado de 3 × 3), sem custo extra.
- Ele começa no nível **Tribo**, com até **{{niveis.1.chunks}} chunks** e **{{niveis.1.membros}} membros**.
- Ele nasce com um **escudo de guerra** de 1 dia, e nenhum país pode declarar guerra contra ele nas primeiras **{{guerra.idadeDias * 24}} horas**.
- Ele não paga manutenção nos primeiros **{{pais.semManutencaoDias}} dias**.
- Todo o servidor fica sabendo que o país nasceu.

Cada jogador pode ser Fundador de **um** país. O passo a passo completo, com todos os comandos, está no [Tutorial](/wiki/pais/paises/tutorial/).

### O nome

- De **{{pais.nomeMin}} a {{pais.nomeMax}}** caracteres, contando os códigos de cor.
- Pode ter espaços, números, cores e negrito. Monte as cores no [Gerador de cores](/wiki/ferramentas/), na aba **Nome de país**.
- Nomes que imitam a equipe (Admin, Staff, Dono, Moderador, GeoAnarchy e parecidos) são recusados.

Para trocar o nome: `/pais renomear <nome novo>`. É **{{pais.renomear}}** e só pode ser feito **uma vez por dia**.

## Os 10 níveis

Subir de nível custa dinheiro, pago **uma vez** pelo banco do país. Mas não basta ter o dinheiro: cada nível também pede um número de **membros** e um **tempo** no nível anterior. Os níveis altos pedem membros **antigos**, que estão no país há vários dias.

Para ver o que falta e subir:

```text
/pais menu land level
```

O menu mostra o próximo nível, o preço, o que falta e o que ele dá. Quando tudo estiver pronto, clique em **Subir para o nível**. No começo, só o Fundador pode subir de nível.

### O que cada nível pede

"Membros" conta todo mundo do país, o Fundador junto. Inquilinos não contam.

| Nível | Nome | Custo | Membros | Tempo no nível anterior | Membros antigos |
|---|---|---|---|---|---|
| 1 | Tribo | grátis | | | |
| 2 | Território | {{niveis.2.custo}} | {{niveis.2.membrosPedidos}} (e 4 chunks) | | |
| 3 | Microestado | ₲ 5.000 | 3 | 1 dia | |
| 4 | Estado | ₲ 10.000 | 5 | 2 dias | 3 no país há 3 dias ou mais |
| 5 | País Emergente | ₲ 15.000 | 7 | 3 dias | |
| 6 | País Desenvolvido | ₲ 50.000 | 10 | 4 dias | 6 no país há 7 dias ou mais |
| 7 | Potência Regional | ₲ 80.000 | 13 | 5 dias | |
| 8 | Potência | ₲ 120.000 | 16 | 7 dias | 10 no país há 14 dias ou mais |
| 9 | Grande Potência | ₲ 200.000 | 20 | 7 dias | |
| 10 | Superpotência | {{niveis.10.custo}} | 25 | 10 dias | 18 no país há 30 dias ou mais |

### O que cada nível dá

| Nível | Nome | Chunks | Membros | Bônus |
|---|---|---|---|---|
| 1 | Tribo | {{niveis.1.chunks}} | {{niveis.1.membros}} | |
| 2 | Território | {{niveis.2.chunks}} | {{niveis.2.membros}} | |
| 3 | Microestado | 225 | 25 | |
| 4 | Estado | 325 | 30 | |
| 5 | País Emergente | 450 | 35 | Manutenção 10% mais barata |
| 6 | País Desenvolvido | 600 | 45 | 20% mais XP de mobs |
| 7 | Potência Regional | 775 | 55 | Manutenção mais 10% mais barata, spawners 15% mais rápidos |
| 8 | Potência | 975 | 65 | 15% mais drops de mobs, plantações 10% mais rápidas |
| 9 | Grande Potência | 1.200 | 80 | Manutenção mais 10% mais barata |
| 10 | Superpotência | {{niveis.10.chunks}} | 100 | O servidor inteiro fica sabendo |

Os bônus valem **dentro do território** do país e se somam: um país no nível 9 paga **30% menos** de manutenção. O XP e os drops a mais valem para os mobs que os **membros** matam.

Um nível só se perde numa **guerra**: perder uma guerra tira **1 nível**, e render-se tira **{{guerra.rendicaoNiveis}}** (veja [Guerras](/wiki/pais/paises/guerras/)). Perder membros ou chunks não tira nível.

> **Exemplo:** Portugal tem 4 membros e ₲ 6.000 no banco. Já pode subir para Território ({{niveis.2.membrosPedidos}} membros, {{niveis.2.custo}}). Um dia depois, pode ir para Microestado (3 membros, ₲ 5.000), se tiver o dinheiro. Para Estado, vai precisar de 5 membros, 3 deles no país há pelo menos 3 dias.

Do nível 1 ao 10, o total é **₲ 983.000**, e o caminho mais rápido leva pelo menos **39 dias** só de tempo nos níveis.
