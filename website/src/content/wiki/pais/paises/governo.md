---
title: Governos e revoluções
summary: Monarquia, Império, Ditadura, Junta Militar e República (Presidencialista ou Parlamentarista), os títulos, o herdeiro, as eleições, como o líder muda e como um grupo secreto faz uma revolução.
order: 5
---

`/pais governo` (ou o botão **Governo** do menu) abre a página do governo: o tipo e o ramo, o líder, o herdeiro ou a eleição, e os botões do que você pode fazer.

## Os governos

Há dois tipos de governo. Cada tipo tem **ramos**, que têm as mesmas regras: só mudam os nomes e os títulos.

| Tipo | Ramo | Título do líder | Herdeiro |
|---|---|---|---|
| Autoritarismo | **Monarquia** | Rei ou Rainha | Príncipe herdeiro ou Princesa herdeira |
| Autoritarismo | **Império** | Imperador ou Imperatriz | Príncipe ou Princesa |
| Autoritarismo | **Ditadura** | Ditador ou Ditadora | Sucessor ou Sucessora |
| Autoritarismo | **Junta Militar** | General | Coronel |
| República | **Presidencialista** | Presidente ou Presidenta | (eleição) |
| República | **Parlamentarista** | Primeiro-ministro ou Primeira-ministra | (eleição) |

Todo país começa como **Monarquia**. O título do líder aparece no chat, no tab, no `/pais info` e no cartão do país. O líder escolhe entre o masculino e o feminino com `/pais titulo` (o herdeiro escolhe o dele do mesmo jeito).

### Mudar de governo

- **De ramo** (de Monarquia para Império, por exemplo): só o líder, com `/pais governo <ramo>` (como `/pais governo imperio`) ou na página. Uma vez por dia, nunca durante uma guerra.
- **De tipo:** uma vez a cada **7 dias**, nunca durante uma guerra. A primeira mudança de um país não espera.
- **De Autoritarismo para República:** o líder decide (`/pais governo republica`; o jogo pergunta "Tem certeza?"). O país vira República Presidencialista, e a primeira eleição começa na hora.
- **De República para Autoritarismo:** o líder abre uma **votação de 48 horas** (`/pais governo autoritarismo`). Votam os membros que estão no país há 3 dias ou mais, o líder também: `/pais governo votar sim` ou `nao`, ou os botões. Ela passa quando os "sim" chegam a **2/3** de quem pode votar: o país vira Monarquia, e o líder continua.

## Autoritarismo: o herdeiro

- O líder escolhe um membro como herdeiro: `/pais herdeiro <jogador>`. `/pais herdeiro` mostra quem é. Um herdeiro que sai do país ou é expulso deixa de ser herdeiro.
- O herdeiro assume quando o líder **abdica** (`/pais abdicar`) ou fica **14 dias** sem entrar no jogo (só contam os dias com o servidor ligado).
- Sem herdeiro, assume o membro do cargo mais alto (Ministro antes de Civil) e, entre iguais, quem está há mais tempo no país.
- O líder antigo vira Ministro.

> **Exemplo:** o Pedro, Rei de Portugal, vai viajar por um mês. Ele digita `/pais herdeiro Ana` e `/pais abdicar`. A Ana é coroada Rainha, e o Pedro vira Ministro.

## República: as eleições

- A cada **14 dias** há uma eleição de **48 horas**; também quando o país vira República e quando o líder fica 14 dias sem entrar no jogo.
- Votam, e podem ser votados, os membros que estão no país há **3 dias** ou mais, o líder também.
- `/pais eleicao` abre a página de voto, com uma cabeça por candidato: um clique vota (ou `/pais eleicao <jogador>`). O voto pode ser mudado até o fim, e ninguém vê o voto dos outros.
- Ganha quem tem mais votos. Com empate, ou sem nenhum voto, o líder continua. O líder antigo vira Ministro.
- Numa República não há herdeiro nem `/pais abdicar`: o líder só muda por eleição.

## Revoluções

Membros de um país podem se separar dele e fundar um país novo, que entra em **guerra civil** com o antigo.

### O grupo secreto

| Comando | O que faz |
|---|---|
| `/pais revolucao criar` | Cria um grupo secreto. Qualquer membro, menos o líder. Ninguém fica sabendo |
| `/pais revolucao convidar <jogador>` | Convida um membro do mesmo país, com pelo menos 3 dias nele. Só quem criou convida |
| `/pais revolucao aceitar` ou `recusar` | Responde um convite (vale 24 horas) |
| `/pais revolucao sair` | Sai do grupo. O grupo acaba quando quem criou sai dele ou do país |
| `/pais revolucao` | Mostra o grupo, o apoio que ele tem e o que falta |
| `/pais revolucao lancar` | Lança a revolução |

Cada jogador está em um grupo só, e quem vira líder do país sai do grupo. Na página do governo, só quem está num grupo vê o botão Revolução.

### Lançar

Quem criou o grupo lança quando:

- o grupo tem **mais da metade** dos membros do país com 3 dias ou mais, contando o líder no total (num país de 3 membros, 2 no grupo bastam);
- o país tem pelo menos **3 membros**;
- nem o país, nem o país que saiu dele, teve uma revolução nos últimos **7 dias**.

Ele fica numa chunk do país, fora da capital, e escolhe o nome (Revolta do Japão, Japão Livre, Resistência do Japão, Frente de Libertação do Japão, Nova República do Japão, Japão Rebelde, ou um escrito por ele).

O novo país fica com:

- as chunks do país no quadrado de 3 × 3 chunks em volta de quem lançou, menos a capital;
- as chunks dos lotes dos membros do grupo;
- uma parte do banco, do tamanho do apoio: com 2 de 3 membros, 2/3 do banco.

O país antigo fica com o resto do território, a capital, o nível e a aliança. O novo país começa no nível mais baixo, como Monarquia, com quem lançou como líder e os membros do grupo como Civis.

### Guerra civil

Na hora em que a revolução é lançada, o novo país declara guerra ao antigo. Ela começa **1 hora** depois e funciona como qualquer guerra (veja [Guerras](/wiki/pais/paises/guerras/)), com estas diferenças:

- ninguém capitula e ninguém se rende;
- ela acaba em **paz** (`/pais guerra paz`), num [tratado de paz](/wiki/pais/paises/guerras/#o-tratado-de-paz) ou sozinha **4 dias** depois de começar. Fora o que um tratado disser, ninguém paga nada;
- a última chunk e a capital **também** são capturadas: o país que fica sem território acaba, os membros ficam sem país e o banco dele vai para o vencedor;
- nem a aliança nem quem garante um dos dois entra sozinho: outro país só entra pedindo, com `/pais guerra apoiar`;
- nada impede a guerra civil: nem os dias de fundado, nem o banco, nem o escudo.

> **Exemplo:** o Japão tem 6 membros. A Carla cria um grupo secreto e convida mais três. Com 4 de 6, ela fica numa chunk longe da capital e digita `/pais revolucao lancar`. Nasce a Frente de Libertação do Japão, com as chunks em volta dela, os lotes dos quatro e 4/6 do banco. O servidor inteiro é avisado, e a guerra civil começa em 1 hora.
