---
title: Guerras
summary: As regras de guerra, o que é preciso para declarar, a 1 hora de preparação, o que vale durante a luta, as bandeiras de captura, os pontos, como uma guerra termina e o que cada lado perde.
order: 6
---

> **Render-se é pior do que perder.** Quem se rende entrega **{{guerra.rendicaoBanco}} do banco** do país ao inimigo e cai **{{guerra.rendicaoNiveis}} níveis**. Quem perde a guerra no fim dos {{guerra.dias}} dias entrega **{{guerra.perdaBanco}}** e cai **1 nível**.

## A guerra em 5 passos

1. Um país marca o outro como **inimigo**.
2. O país **declara guerra**. Todo o servidor fica sabendo, e o Discord também.
3. Começa **1 hora de preparação**. Ninguém luta ainda.
4. A **luta** dura **{{guerra.dias}} dias**: os dois países podem atacar os jogadores, os blocos e os baús um do outro. Os pontos vêm das **bandeiras de captura**: cada chunk tomado do inimigo vale {{guerra.pontosCaptura}} pontos e passa a ser de quem o tomou (mas um país nunca fica com menos de **{{guerra.chunksMinimos}} chunks**). Matar não dá pontos.
5. No fim dos {{guerra.dias}} dias, vence quem tem **mais pontos**. Quem perde entrega **{{guerra.perdaBanco}} do banco** do país ao vencedor e cai **1 nível**. Com **{{guerra.empatePontos}} pontos ou menos** de diferença, é empate, e ninguém perde nada.

## As regras

- **Dentro dos países, só tem PvP numa guerra.** Fora de guerra, ninguém ataca jogadores dentro de um país. Numa guerra, os dois lados podem lutar nos territórios dos dois países.
- **Só se declara guerra contra um país que existe há mais de {{guerra.idadeDias * 24}} horas.** Todo país novo também nasce com um **escudo de guerra** de 1 dia.
- **Só se declara guerra contra um país que tem {{guerra.minOnline}} ou mais jogadores online** na hora da declaração.

> **Atenção:** a conta dos jogadores online é feita **só na hora da declaração**. Depois, a guerra segue mesmo que os defensores saiam do jogo.

## Antes de declarar

Para declarar guerra, tudo isto precisa ser verdade:

| O que | Por quê |
|---|---|
| Você tem a permissão **Gerenciar guerra** | No começo, só o Fundador tem (veja [Como um país funciona](/wiki/pais/paises/como-funciona/#o-que-fica-só-com-o-fundador)) |
| O seu país marcou o outro como **inimigo** | Com `/pais inimigo <país>` (veja [Aliados, inimigos e nações](/wiki/pais/paises/diplomacia/)) |
| O banco do **seu** país tem pelo menos **{{guerra.bancoMinimo}}** | Sem isso, a declaração é recusada. O dinheiro não é gasto, só precisa estar lá |
| O outro país existe há **mais de {{guerra.idadeDias * 24}} horas** e não tem escudo | Regra do servidor |
| O outro país tem **{{guerra.minOnline}} ou mais jogadores online** | Regra do servidor |
| Nenhum dos dois países está em outra guerra | Cada país luta **uma guerra por vez** |
| Os dois países **não são aliados** | Não dá para atacar um aliado |

Dá para declarar em qualquer dia e a qualquer hora.

### O seu próprio escudo

Se o **seu** país ainda tem o escudo de guerra de país novo e declara uma guerra, ele **perde o escudo**. O jogo avisa e pergunta antes.

## Declarar

```text
/pais guerra declarar <país>
```

O jogo pede para você confirmar. Toda guerra é do mesmo tipo, a **Escaramuça**: nenhuma guerra toma um país inteiro de uma vez. O menu da declaração mostra quanto do banco cada lado perde se for derrotado.

A declaração é anunciada no chat de todo mundo e no canal de guerras do [Discord](/wiki/geral/discord/). Os Fundadores dos dois países recebem um aviso por mensagem privada, se vincularam o Discord.

## A preparação: 1 hora

Depois da declaração, a luta só começa **1 hora** depois. Ninguém pode atacar ainda. É a hora de:

- **chamar os membros** que estão offline (o Discord ajuda);
- **guardar os itens valiosos** longe das bordas, ou em caixas de shulker;
- **fazer bandeiras de captura** e juntar TNT, armas e comida;
- combinar onde cada um vai estar.

Da declaração até o fim da guerra, os dois países **não podem** anexar nem liberar chunks, aceitar membros novos, sacar do banco nem apagar o país. Quem quer reforços precisa aceitar os membros **antes** da declaração.

## A luta

A luta dura **{{guerra.dias}} dias** ({{guerra.dias * 24}} horas), sempre até o fim. Nos territórios dos **dois** países em guerra, os inimigos podem:

- **atacar** os jogadores do outro lado;
- **quebrar qualquer bloco**;
- **abrir baús**, barris e outros blocos com inventário, inclusive os das lojinhas;
- **pegar itens** do chão e **pôr fogo**;
- colocar só **escadas, trepadeiras, andaimes e TNT**;
- acender **TNT**: as explosões de TNT e de creeper destroem blocos;
- colocar **bandeiras de captura**.

Os **aliados** de cada lado também lutam: atacam os jogadores do outro lado e colocam bandeiras de captura, que contam para o amigo, mas só nos territórios dos dois países em guerra (e fora dos países). O território dos aliados **não** entra na guerra. Um país aliado dos dois lados não luta por nenhum. Quem morre perde os itens para um túmulo, como em qualquer morte.

Durante a guerra, os jogadores dos dois lados veem **INIMIGO** em cima da cabeça uns dos outros, e o chat lembra da guerra a cada 15 minutos. `/pais guerra info` mostra o placar e o tempo que falta.

## Bandeiras de captura

A bandeira de captura serve para **tomar chunks** do inimigo.

### Fazer

Na bancada, coloque **1 bloco de ferro** no **meio** e **1 graveto** logo abaixo dele:

```text
. . .
. F .
. G .
```

(F = bloco de ferro, G = graveto, o ponto é um espaço vazio.) `/pais guerra info captureflag` mostra a receita no jogo.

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

Uma barra no topo da tela mostra a porcentagem. Quando chega a 100%, o chunk **passa a ser do país que o capturou**, e ele ganha **{{guerra.pontosCaptura}} pontos**. Se havia uma lojinha nesse chunk, ela fecha. O chunk capturado **não volta** quando a guerra acaba.

Um país nunca fica com menos de **{{guerra.chunksMinimos}} chunks** por causa de uma guerra: a partir daí, a captura ainda vale os {{guerra.pontosCaptura}} pontos, mas o chunk continua do país. Assim, uma guerra pode tirar terra de um país, mas nunca o deixa sem nada.

Os defensores podem **quebrar** a bandeira, mas só quando não há mais nenhum inimigo na área.

> **Exemplo:** três portugueses colocam uma bandeira na borda da Espanha, num chunk com uma fazenda. Só um espanhol está por perto: a captura avança. Depois de 10 minutos, o chunk passa a ser de Portugal, com a fazenda, e Portugal ganha {{guerra.pontosCaptura}} pontos. Se dois espanhóis tivessem chegado a tempo, seriam 3 contra 2, e a captura continuaria. Com quatro espanhóis, ela voltaria.

## Os pontos

| O que aconteceu | Pontos |
|---|---|
| Matar um inimigo | **0**: matar não dá pontos |
| Capturar um chunk com uma bandeira | {{guerra.pontosCaptura}} |
| Quebrar uma bandeira do inimigo | {{guerra.pontosQuebrar}} |
| Explodir uma bandeira do inimigo | {{guerra.pontosExplodir}} |

Os pontos só contam **no fim**: não existe vitória antes do prazo. Toda guerra dura os {{guerra.dias}} dias inteiros, a não ser que um país se renda ou que os dois façam a paz.

O **defensor** também pode vencer: cada bandeira do atacante que ele quebra ou explode vale pontos para ele.

## Como a guerra termina

| Como | Resultado |
|---|---|
| Passam os **{{guerra.dias}} dias**, e um país tem **mais de {{guerra.empatePontos}} pontos** de vantagem | Ele vence. O perdedor entrega **{{guerra.perdaBanco}} do banco** do país ao vencedor e cai **1 nível** |
| Passam os {{guerra.dias}} dias, e a diferença é de **{{guerra.empatePontos}} pontos ou menos** | **Empate**: ninguém perde banco nem nível |
| Um país **se rende** (no menu `/pais guerra menu`) | O outro vence. Quem se rende entrega **{{guerra.rendicaoBanco}} do banco** do país e cai **{{guerra.rendicaoNiveis}} níveis** |
| Os dois países aceitam a **paz** (veja abaixo) | **Empate**: ninguém perde banco nem nível |

Os pontos feitos nos **últimos 5 segundos** da guerra não contam para a regra do empate.

> **Render-se é pior do que perder:** custa {{guerra.rendicaoBanco}} do banco e {{guerra.rendicaoNiveis}} níveis; perder a guerra no fim do prazo custa {{guerra.perdaBanco}} e 1 nível. Para parar uma guerra sem perder nada, proponha a paz.

O dinheiro sai sempre do **banco do país**, nunca do bolso dos jogadores. Os chunks capturados durante a guerra continuam com quem os capturou, seja qual for o resultado. Veja o que cada nível dá em [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/).

**Não existe proteção depois de uma guerra.** Um país que acabou de perder pode receber outra declaração logo depois, se cumprir as regras de cima.

### A paz

Os dois países podem combinar de parar a guerra:

```text
/paz <país>
```

(`/peace <país>` também funciona.) O país é o **inimigo**. O Fundador, ou quem tem a permissão **Gerenciar guerra**, propõe a paz; o outro lado aceita com o **mesmo comando** em até **5 minutos**. A guerra acaba em **empate**: ninguém perde banco nem nível. Durante a hora de preparação, a paz simplesmente cancela a guerra.

## Um exemplo do começo ao fim

1. O Pedro, Fundador de Portugal, quer atacar a Espanha, fundada há 5 dias. O banco de Portugal tem ₲ 8.000.
2. Ele digita `/pais inimigo Espanha`.
3. A Ana e mais dois espanhóis estão online. O Pedro digita `/pais guerra declarar Espanha` e confirma.
4. Todo o servidor vê o anúncio. A Ana chama os outros espanhóis pelo Discord e esconde os diamantes.
5. Uma hora depois, a luta começa. Os portugueses matam muitos espanhóis, mas isso não dá pontos. Em {{guerra.dias}} dias, Portugal captura **12 chunks** ({{guerra.pontosCaptura * 12}} pontos), que passam a ser de Portugal. A Espanha quebra **4 bandeiras** portuguesas ({{guerra.pontosQuebrar * 4}} pontos).
6. Fim do prazo: {{guerra.pontosCaptura * 12}} a {{guerra.pontosQuebrar * 4}}, mais de {{guerra.empatePontos}} pontos de vantagem. Portugal vence. A Espanha tinha ₲ 50.000 no banco: entrega **{{guerra.perdaBanco:geos * 500}}** ({{guerra.perdaBanco}}) a Portugal e cai **1 nível**.
7. Se a Espanha tivesse se rendido no primeiro dia, teria entregado **{{guerra.rendicaoBanco:geos * 500}}** ({{guerra.rendicaoBanco}}) e caído **{{guerra.rendicaoNiveis}} níveis**. Se as duas tivessem feito a paz, ninguém perderia banco nem nível.

## Comandos

| Comando | O que faz |
|---|---|
| `/pais inimigo <país>` | Marca um país como inimigo |
| `/pais guerra declarar <país>` | Declara guerra |
| `/pais guerra info` | Mostra o placar e o tempo que falta |
| `/pais guerra info captureflag` | Mostra a receita da bandeira de captura |
| `/pais guerra menu` | Abre o menu da guerra, onde também dá para se render |
| `/paz <país>` | Propõe a paz ao inimigo, ou aceita a paz que ele propôs (em até 5 minutos) |

No Discord, `/guerra` mostra as guerras do seu país, quando começam e o placar.
