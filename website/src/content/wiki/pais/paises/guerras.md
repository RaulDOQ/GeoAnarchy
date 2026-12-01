---
title: Guerras
summary: As regras de guerra, o que é preciso para declarar, a 1 hora de preparação, o que vale durante a luta, as bandeiras de captura, os pontos, como uma guerra termina e o que o vencedor leva.
order: 6
---

## A guerra em 5 passos

1. Um país marca o outro como **inimigo**.
2. O país **declara guerra**. Todo o servidor fica sabendo, e o Discord também.
3. Começa **1 hora de preparação**. Ninguém luta ainda.
4. A **luta** começa: os dois países podem atacar os jogadores, os blocos e os baús um do outro. Cada morte e cada bandeira de captura vale pontos.
5. A guerra **termina** quando alguém chega aos pontos para vencer, quando alguém se rende, ou depois de **3 dias**. O vencedor leva parte do banco do perdedor, ou o território dele fica sem dono.

## As regras

- **Dentro dos países, só tem PvP numa guerra.** Fora de guerra, ninguém ataca jogadores dentro de um país. Numa guerra, os dois lados podem lutar nos territórios dos dois países.
- **Só se declara guerra contra um país que existe há mais de 24 horas.** Todo país novo também nasce com um **escudo de guerra** de 1 dia.
- **Só se declara guerra contra um país que tem 2 ou mais jogadores online** na hora da declaração.

> **Atenção:** a conta dos jogadores online é feita **só na hora da declaração**. Depois, a guerra segue mesmo que os defensores saiam do jogo.

## Antes de declarar

Para declarar guerra, tudo isto precisa ser verdade:

| O que | Por quê |
|---|---|
| Você tem a permissão **Gerenciar guerra** | No começo, só o Fundador tem (veja [Como um país funciona](/wiki/pais/paises/como-funciona/#o-que-fica-só-com-o-fundador)) |
| O seu país marcou o outro como **inimigo** | Com `/pais relation enemy add <país>` (veja [Aliados, inimigos e nações](/wiki/pais/paises/diplomacia/)) |
| O banco do **seu** país tem pelo menos **₲ 1.000** | Sem isso, a declaração é recusada. O dinheiro não é gasto, só precisa estar lá |
| O outro país existe há **mais de 24 horas** e não tem escudo | Regra do servidor |
| O outro país tem **2 ou mais jogadores online** | Regra do servidor |
| Nenhum dos dois países está em outra guerra | Cada país luta **uma guerra por vez** |
| Os dois países **não são aliados** | Não dá para atacar um aliado |

Dá para declarar em qualquer dia e a qualquer hora.

### O seu próprio escudo

Se o **seu** país ainda tem o escudo de guerra de país novo e declara uma guerra, ele **perde o escudo**. O jogo avisa e pergunta antes.

## Declarar

```text
/pais war declare <país>
```

O jogo pede para você confirmar. Ao declarar, você escolhe o **objetivo** da guerra:

| Objetivo | O que o vencedor ganha |
|---|---|
| **Escaramuça** (o normal) | Leva **30%** do banco do perdedor. Se o perdedor se render, leva **20%** |
| **Conquista** | Todo o território do perdedor é **liberado**: os chunks ficam sem dono, como Terra de ninguém. Render-se dá no mesmo |

A declaração é anunciada no chat de todo mundo e no canal de guerras do [Discord](/wiki/geral/discord/). Os Fundadores dos dois países recebem um aviso por mensagem privada, se vincularam o Discord.

## A preparação: 1 hora

Depois da declaração, a luta só começa **1 hora** depois. Ninguém pode atacar ainda. É a hora de:

- **chamar os membros** que estão offline (o Discord ajuda);
- **guardar os itens valiosos** longe das bordas, ou em caixas de shulker;
- **fazer bandeiras de captura** e juntar TNT, armas e comida;
- combinar onde cada um vai estar.

Durante a guerra, os dois países **não podem** anexar nem liberar chunks, aceitar membros novos, sacar do banco nem apagar o país.

## A luta

A luta dura **no máximo 3 dias** (72 horas). Nos territórios dos **dois** países em guerra, os inimigos podem:

- **atacar** os jogadores do outro lado;
- **quebrar qualquer bloco**;
- **abrir baús**, barris e outros blocos com inventário, inclusive os das lojinhas;
- **pegar itens** do chão e **pôr fogo**;
- colocar só **escadas, trepadeiras, andaimes e TNT**;
- acender **TNT**: as explosões de TNT e de creeper destroem blocos;
- colocar **bandeiras de captura**.

O território dos **aliados** de cada lado **não** entra na guerra. Quem morre perde os itens para um túmulo, como em qualquer morte.

Durante a guerra, os jogadores dos dois lados veem **INIMIGO** em cima da cabeça uns dos outros, e o chat lembra da guerra a cada 15 minutos. `/pais war info` mostra o placar e o tempo que falta.

## Bandeiras de captura

A bandeira de captura serve para **tirar chunks** do inimigo.

### Fazer

Na bancada, coloque **3 blocos de ferro** na **linha de baixo**:

```text
. . .
. . .
F F F
```

(F = bloco de ferro, o ponto é um espaço vazio.) `/pais war info captureflag` mostra a receita no jogo.

### Colocar

- Só durante a **luta**, não na preparação.
- **Dentro** do território inimigo, perto da **borda** dele.
- Entre as alturas **Y 30** e **Y 127**.
- Uma bandeira por chunk. Cada país pode ter até **10 bandeiras** colocadas ao mesmo tempo, sem espera entre uma e outra.

### Capturar

A bandeira captura **o chunk onde ela está**. Os atacantes precisam ficar **dentro desse chunk**, a até **16 blocos** acima ou abaixo da bandeira, durante **10 minutos**.

- Mais atacantes que defensores ali: a captura **avança**.
- Número igual: a captura **para**.
- Mais defensores: a captura **volta**.

Uma barra no topo da tela mostra a porcentagem. Quando chega a 100%, o chunk **fica sem dono** (não passa para o atacante) e o atacante ganha **5 pontos**. Se havia uma lojinha nesse chunk, ela fecha.

Os defensores podem **quebrar** a bandeira, mas só quando não há mais nenhum inimigo na área.

> **Exemplo:** três portugueses colocam uma bandeira na borda da Espanha, num chunk com uma fazenda. Só um espanhol está por perto: a captura avança. Depois de 10 minutos, o chunk fica sem dono e Portugal ganha 5 pontos. Se dois espanhóis tivessem chegado a tempo, seriam 3 contra 2, e a captura continuaria. Com quatro espanhóis, ela voltaria.

## Os pontos

| O que aconteceu | Pontos |
|---|---|
| Matar um inimigo | 1 |
| Capturar um chunk com uma bandeira | 5 |
| Quebrar uma bandeira do inimigo | 3 |
| Explodir uma bandeira do inimigo | 5 |

Para vencer na hora, um país precisa de **5 pontos por membro do país menor**, e **nunca menos de 100**.

> **Exemplo:** Portugal tem 8 membros e a Espanha tem 30. O menor tem 8, então seriam 40 pontos, mas o mínimo é 100: vence quem chegar a 100 primeiro. Se fossem 25 contra 30, seriam 125 pontos.

## Como a guerra termina

| Como | Resultado |
|---|---|
| Um país chega aos pontos para vencer | Ele vence na hora |
| Passam **3 dias** de luta | Vence quem tem mais pontos. Pontos iguais: **empate** |
| Um país **se rende** (no menu `/pais war menu`) | O outro vence. Na Escaramuça, quem se rende perde só 20% do banco, em vez de 30% |

Num empate, ninguém ganha nada.

**Não existe proteção depois de uma guerra.** Um país que acabou de perder pode receber outra declaração logo depois, se cumprir as regras de cima.

## Um exemplo do começo ao fim

1. O Pedro, Fundador de Portugal, quer atacar a Espanha, fundada há 5 dias. O banco de Portugal tem ₲ 8.000.
2. Ele digita `/pais relation enemy add Espanha`.
3. A Ana e mais dois espanhóis estão online. O Pedro digita `/pais war declare Espanha`, confirma e escolhe **Escaramuça**.
4. Todo o servidor vê o anúncio. A Ana chama os outros espanhóis pelo Discord e esconde os diamantes.
5. Uma hora depois, a luta começa. Portugal mata 40 espanhóis (40 pontos) e captura 12 chunks (60 pontos): chega a 100 pontos no segundo dia.
6. Portugal vence. A Espanha tinha ₲ 50.000 no banco: Portugal leva **₲ 15.000** (30%).

## Comandos

| Comando | O que faz |
|---|---|
| `/pais relation enemy add <país>` | Marca um país como inimigo |
| `/pais war declare <país>` | Declara guerra |
| `/pais war info` | Mostra o placar e o tempo que falta |
| `/pais war info captureflag` | Mostra a receita da bandeira de captura |
| `/pais war menu` | Abre o menu da guerra, onde também dá para se render |

No Discord, `/guerra` mostra as guerras do seu país, quando começam e o placar.
