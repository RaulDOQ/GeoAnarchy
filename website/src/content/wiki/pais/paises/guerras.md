---
title: Guerras
summary: Como declarar, a hora de aviso, os lados e quem entra junto, a bandeira de guerra e a captura de chunks, a capitulação aos 30%, a rendição, a paz, o fim em 72 horas, o escudo, o limite de quem está offline, a trégua, o tratado de paz e o reforço da defesa.
order: 8
---

> **Render-se é pior do que capitular.** Quem capitula paga **{{guerra.capitulacaoBanco}} do banco** e cai **1 nível**. Quem se rende paga **{{guerra.rendicaoBanco}} do banco** e cai **{{guerra.rendicaoNiveis}} níveis**. Nos dois casos, cada membro também paga parte do próprio dinheiro: **{{guerra.capitulacaoMembros}}** ao capitular, **{{guerra.rendicaoMembros}}** ao se render.

## A guerra em 5 passos

1. Um país **declara guerra** a outro. O servidor inteiro fica sabendo, e o Discord também.
2. Vem **1 hora de aviso**. Ninguém luta ainda.
3. A guerra **começa**: os dois lados lutam e podem fazer no território do outro tudo o que um membro pode.
4. Cada lado **toma chunks** do outro com a **bandeira de guerra**: ela precisa ficar de pé **{{guerra.bandeiraMinutos}} minutos**. Uma chunk tomada fica com quem tomou, também depois da guerra.
5. A guerra acaba quando um país **capitula** (perdeu {{guerra.capitulacaoTerritorio}} do território), **se rende**, os dois fazem a **paz** ou um **tratado de paz**, ou passam **{{guerra.horas}} horas**.

`/pais guerra` abre a página das guerras do país (no menu: Governo, Guerra), e `/pais guerra status` mostra as guerras no chat.

## Declarar

```text
/pais guerra declarar <país>
```

Tudo isto precisa ser verdade:

| O que | Detalhe |
|---|---|
| Você é o líder, ou tem o interruptor **guerra** | No começo, só o líder tem (veja [Como um país funciona](/wiki/pais/paises/como-funciona/#os-interruptores)) |
| Os dois países têm pelo menos **{{guerra.idadeDias}} dias** de fundados | Um país novo não declara nem recebe guerra |
| O banco do **seu** país tem pelo menos **{{guerra.bancoMinimo}}** | Nada é cobrado: o dinheiro só precisa estar lá |
| O outro país tem **{{guerra.minOnline}} membros online** | 1, se ele tem um membro só |
| O outro país não está se defendendo de outra guerra | Um país se defende de uma guerra por vez. Atacar, pode mais de uma |
| Os dois não lutaram nos últimos **{{guerra.entreGuerrasDias}} dias** | Depois de uma guerra, os mesmos dois esperam |
| O outro país não tem **escudo** | Quem capitulou ou se rendeu ganha escudo por {{guerra.escudoHoras}} horas |
| O outro país não é da sua aliança, nem um país que você garante | Veja [Diplomacia](/wiki/pais/paises/diplomacia/) |

Quem declara guerra **perde o próprio escudo**. Dá para declarar em qualquer dia e a qualquer hora.

Declarar guerra a um país com quem o seu tem um **pacto de não agressão** é trair o pacto: o comando pergunta antes, e o banco do seu país paga **₲ 20.000** ao país traído. Um **ultimato** recusado ou sem resposta também declara a guerra sozinho. Veja [Pactos de não agressão](/wiki/pais/paises/diplomacia/#pactos-de-não-agressão) e [Ultimatos](/wiki/pais/paises/diplomacia/#ultimatos).

> **Atenção:** a conta dos membros online é feita **só na hora da declaração**. Depois, a guerra segue mesmo que os defensores saiam do jogo (mas veja [Sem ninguém online](#sem-ninguém-online)).

## A hora de aviso

A guerra começa **1 hora** depois da declaração. Nessa hora ainda não há luta: sem PvP, sem invasão, sem bandeiras. É a hora de:

- **chamar os membros** que estão offline (o Discord ajuda);
- **guardar os itens valiosos** longe das bordas;
- **fazer bandeiras de guerra** e juntar armas e comida;
- pedir ajuda a outros países.

Desde a declaração, os dois países **não podem** sacar do banco, mudar a capital ou o governo, nem encerrar o país. E ninguém troca de lado: quem sai de um país em guerra, ou é expulso dele, só entra num país do outro lado depois que a guerra acabar.

## Os lados

Cada lado é liderado pelo seu país principal (quem declarou e quem recebeu a guerra). Outros países entram como aliados:

- os países da **aliança do atacado**, se a defesa mútua estiver ligada;
- os países da **aliança de quem declarou**, se o ataque conjunto estiver ligado;
- os países que **garantem** o atacado;
- quem **pede para apoiar**.

Os aliados e os que garantem entram **na hora da declaração**. Um país nunca entra contra um país da própria aliança, nem contra um país que ele garante: ele fica fora, e o líder dele fica sabendo.

### Apoiar uma guerra

```text
/pais guerra apoiar <país>
```

O líder, ou um cargo com "guerra", pede para lutar do lado desse país. O líder do país principal responde com **[Aceitar]** ou **[Recusar]** (ou `/pais guerra aceitar <país>`). O pedido vale 10 minutos. Quem apoia precisa do mesmo que quem declara: {{guerra.idadeDias}} dias de fundado e {{guerra.bancoMinimo}} no banco.

Cada país de um lado luta como os principais: toma chunks do outro lado para si, perde as suas e quebra as bandeiras inimigas no território de qualquer país do seu lado. A luta é só no território dos países dessa guerra e na terra livre, **nunca dentro de um país de fora**.

## A guerra começada

No território dos países da guerra, os inimigos podem fazer **tudo o que um membro pode**: lutar, construir, quebrar, abrir baús (também os das lojinhas). Só não usam as **camas**. Explosões não quebram blocos em lugar nenhum, nem numa guerra.

Quem morre perde os itens para um túmulo, como em qualquer morte.

## A bandeira de guerra

### Fazer

Na bancada: **1 graveto + 1 bloco de ferro**, em qualquer posição. O estandarte sai na cor do seu país. Todo jogador já conhece a receita.

### Colocar

- Só com a guerra **começada**, não na hora de aviso.
- Numa chunk da **borda** do território inimigo: uma chunk que encosta, por um lado, em terra livre, no território do seu país ou no de um país do seu lado.
- Uma bandeira por chunk. Cada país pode ter um número de bandeiras **de pé ao mesmo tempo**, pelo nível:

| Nível | Bandeiras |
|---|---|
| Tribo | {{guerra.bandeirasTribo}} |
| Território | 7 |
| Microestado | 8 |
| Estado | 10 |
| País Emergente | 12 |
| País Desenvolvido | 13 |
| Potência Regional | 15 |
| Potência | 17 |
| Grande Potência | 18 |
| Superpotência | {{guerra.bandeirasSuper}} |

### Capturar

A bandeira precisa ficar de pé por **{{guerra.bandeiraMinutos}} minutos**. Nesse tempo a chunk tem paredes vermelhas, aparece em vermelho no [mapa ao vivo](https://mapa.geoanarchy.net/), e os membros dos dois países veem no alto da tela uma barra com o lugar e o tempo que falta.

- Só **quem defende** a chunk quebra a bandeira; quebrada, a captura para. Nada mais tira a bandeira do lugar: pistões, água, lava, fogo, explosões. A bandeira não volta como item.
- Passados os {{guerra.bandeiraMinutos}} minutos, a chunk é do país que colocou a bandeira: sem custo, sem precisar encostar no território dele e mesmo acima do limite de chunks do nível. Ela sai do lote, da área ou da colônia de que fazia parte. Se havia uma lojinha nela, a lojinha fecha.
- A **última chunk** de um país nunca é capturada: uma guerra não acaba com um país (menos a [guerra civil](/wiki/pais/paises/governo/#guerra-civil)).
- Os membros dos dois países são avisados de cada bandeira e de cada captura: "Portugal capturou uma chunk da Espanha em x 1200, z -340. Faltam 4 para a capitulação."

> **Exemplo:** três portugueses colocam uma bandeira na borda da Espanha, numa chunk com uma fazenda. A Ana, da Espanha, vê a barra no alto da tela e corre até lá. Se ela quebrar a bandeira antes dos {{guerra.bandeiraMinutos}} minutos, a captura para. Se não chegar a tempo, a chunk passa a ser de Portugal, com a fazenda.

## Sem ninguém online

Um país sem **nenhum membro online** perde, por dia de guerra, no máximo **{{guerra.offlinePorDia}} do território** que tinha no começo dela (arredondado para cima, pelo menos 1 chunk). Um dia de guerra são 24 horas contadas do começo da guerra.

- Quem sai do jogo ainda conta como online por **{{guerra.toleranciaMinutos}} minutos**.
- Todas as capturas do dia contam, também as feitas com o país online. Com o limite atingido e ninguém online, bandeiras novas são recusadas; as que já estão de pé terminam.

## Como a guerra acaba

| Como | O que acontece |
|---|---|
| **Capitulação:** o inimigo capturou **{{guerra.capitulacaoTerritorio}} do território** que o país tinha no começo da guerra | Quem capitula paga ao vencedor **{{guerra.capitulacaoBanco}} do banco**, cada membro paga **{{guerra.capitulacaoMembros}} do dinheiro** que tinha quando a guerra começou, o país cai **1 nível** e ganha **escudo** por {{guerra.escudoHoras}} horas |
| **Rendição:** `/pais guerra render`, depois de confirmar (só com a guerra começada) | O banco paga **{{guerra.rendicaoBanco}}**, cada membro **{{guerra.rendicaoMembros}}**, o país cai **{{guerra.rendicaoNiveis}} níveis** e ganha escudo por {{guerra.escudoHoras}} horas |
| **Paz:** `/pais guerra paz` propõe; o outro lado aceita com o mesmo comando ou com **[Aceitar]** em 10 minutos | Ninguém paga nada, ninguém ganha escudo. Vale também na hora de aviso |
| **Tratado de paz:** um país principal propõe termos (chunks, um valor, dias sem guerra); o outro aceita em 10 minutos | Tudo vale na hora: o valor passa de banco para banco, as chunks mudam de dono, os dias viram um pacto. Sem escudo. Veja [O tratado de paz](#o-tratado-de-paz) |
| **Fim do prazo:** passaram **{{guerra.horas}} horas** desde o começo | Ninguém paga nada, sem escudo |

- Os 30% são arredondados para cima, com pelo menos **{{guerra.capitulacaoMinimo}} chunks** (e nunca mais que todas menos uma). Vale para os dois lados: o defensor também pode fazer o atacante capitular. Um país que começou a guerra com uma chunk só não capitula.
- Em todos os casos, as chunks capturadas **ficam com quem capturou**, e o servidor inteiro é avisado do fim.
- Com outros países na guerra, cada um capitula sozinho, aos 30% do território que ele mesmo tinha, sai da guerra e paga. A guerra acaba para todos quando um país **principal** capitula ou se rende, ou quando os dois principais fazem a paz.
- Com mais de uma guerra, escreva o país: `/pais guerra paz <país>`, `/pais guerra render <país>`. `/paz <país>` é um atalho.

### A dívida de guerra

O membro que não tem o dinheiro todo fica **devendo** ao país vencedor. A dívida é cobrada quando ele entra no jogo e a cada 5 minutos, e ele é avisado ("Você deve ₲ 300 de guerra ao Japão."). `/pais guerra status` mostra a dívida. Se o país vencedor acaba, a dívida acaba. Sair do país não apaga a dívida: quem era membro na declaração paga também.

## A trégua

```text
/pais guerra tregua <horas> [país]
```

- O líder de um dos dois países **principais** (ou um cargo com o interruptor **guerra**) propõe parar a guerra por **1 a 12 horas**. O outro país principal responde com **[Aceitar]** ou **[Recusar]** em 10 minutos (ou `/pais guerra tregua aceitar [país]` e `recusar`). A página da guerra também tem o botão.
- Só com a guerra começada, e **uma trégua por guerra**. Os países que entraram em um lado não propõem nem respondem, mas a trégua vale para a guerra inteira.
- Aceita, ela começa na hora: as bandeiras de pé caem sem capturar nada e, até ela acabar, não há bandeiras, capturas, PvP nem invasão entre os lados, nem reforço da defesa (como na hora de aviso).
- O fim da guerra anda junto: uma trégua de 8 horas faz a guerra acabar 8 horas mais tarde.
- Os membros de todos os países da guerra são avisados quando a trégua começa e quando acaba. `/pais guerra status` e a página da guerra mostram quanto falta.

## O tratado de paz

```text
/pais guerra tratado [país]
```

Os dois países **principais** de uma guerra começada acabam com ela num tratado, com qualquer mistura de três termos:

- **chunks** que um país dá ao outro (dos dois lados, se quiserem);
- **um valor** pago do banco de um país ao banco do outro, uma vez, na hora;
- **7, 14 ou 30 dias sem guerra** entre os dois: um [pacto de não agressão](/wiki/pais/paises/diplomacia/#pactos-de-não-agressão), que se quebra como qualquer pacto (o traidor paga ₲ 20.000).

Quem pode: o líder ou um cargo com o interruptor **guerra** de um dos dois países principais. Os países que entraram em um lado não fazem tratado, e as chunks deles não entram em um.

Cada país monta o seu **rascunho**. `/pais guerra tratado` mostra o rascunho, os botões e os tratados enviados e recebidos (também pelo botão **Tratado de paz** da página da guerra e por **[Tratado de paz]** em `/pais guerra status`):

| Comando | O que faz |
|---|---|
| `/pais guerra tratado chunk` | Põe no tratado a chunk onde você está; de novo na mesma chunk, tira. Uma chunk do seu país o seu país dá; uma do inimigo, o inimigo dá. Até 20 chunks |
| `/pais guerra tratado pagar <valor>` | O seu país paga esse valor (até ₲ 100.000; 0 tira) |
| `/pais guerra tratado cobrar <valor>` | O inimigo paga esse valor |
| `/pais guerra tratado dias <dias>` | 7, 14 ou 30 dias sem guerra (0 tira) |
| `/pais guerra tratado limpar` | Começa o rascunho de novo |
| `/pais guerra tratado propor` | Envia o rascunho ao outro país |

O outro país principal responde com **[Aceitar]** ou **[Recusar]** em 10 minutos (ou `/pais guerra tratado aceitar` e `recusar`). Quem decide as guerras e estava fora do jogo vê a proposta ao entrar, se ela ainda vale. Um reinício do servidor apaga as propostas e os rascunhos.

As chunks seguem as regras de [dar uma chunk](/wiki/pais/paises/diplomacia/) (`/pais transferir`):

- a **capital** nunca entra, nem a chunk de um **lote**;
- o que um país dá não pode **dividir** o território dele (comece pelas pontas);
- cada chunk dada precisa **encostar** no território de quem recebe, direto ou por outra chunk que o tratado dá a ele;
- quem recebe não pode passar do **limite de chunks** do nível dele.

O tratado é conferido ao propor e de novo ao aceitar. Ele é recusado, e nada muda, se o banco de quem paga não tem o valor ou se uma chunk não pode mais ser dada.

Aceito, **tudo vale na hora e de uma vez**: o valor passa de banco para banco, a guerra acaba como uma paz (ninguém perde nada além do tratado, e ninguém ganha escudo), as chunks mudam de dono com as proteções do novo país, e o pacto começa. O servidor inteiro fica sabendo dos termos:

> "O Japão e a Coreia assinaram um tratado de paz, e a guerra acabou: a Coreia dá 2 chunks ao Japão, a Coreia paga ₲ 5.000 ao Japão e 14 dias sem guerra entre os dois (um pacto de não agressão)."

## O reforço da defesa

Os membros de um país ganham o reforço enquanto estão no território do **próprio país**, ou no de um país do seu lado, e o outro lado tem online **pelo menos 60% a mais** de jogadores que o seu lado (todos os países de cada lado contam). Quem saiu do jogo há menos de 10 minutos ainda conta para o lado que ganharia o reforço, para ninguém sair de propósito para ganhá-lo; um inimigo que sai do jogo deixa de contar na hora.

| Nível do país dono do território | Reforço |
|---|---|
| Tribo e Território | +2 corações, Resistência I, Força I, Regeneração I |
| Microestado | +3 corações, Resistência I, Força I, Regeneração I |
| Estado | O mesmo, e a fome não desce |
| País Emergente | O mesmo, mais Velocidade I |
| País Desenvolvido | +4 corações, Resistência I, Força I, Regeneração I, Velocidade I, a fome não desce |
| Potência Regional | O mesmo, com Resistência II |
| Potência | O mesmo, com Resistência II e Força II |
| Grande Potência e Superpotência | +5 corações, Resistência II, Força II, Regeneração I, Velocidade I, a fome não desce |

Um aviso em cima da barra de itens diz quando o reforço liga e desliga. Ele acaba quando o jogador sai do território, quando a conta de jogadores muda, no fim da guerra e ao sair do jogo.

> **Exemplo:** dois países de 3 jogadores contra um país de 8: são 6 contra 8, e ninguém ganha o reforço. Se só um deles, com 3 jogadores, enfrenta 5, os 3 ganham o reforço dentro do próprio território; contra 4, ninguém ganha.

## Um exemplo do começo ao fim

1. O Pedro, Rei de Portugal, quer atacar a Espanha, fundada há 5 dias. Portugal tem ₲ 8.000 no banco, e a Espanha tem 10 chunks.
2. A Ana e mais um espanhol estão online. O Pedro digita `/pais guerra declarar Espanha`. Todo o servidor vê "Começa em 1 hora."
3. A Ana chama os outros espanhóis pelo Discord e esconde os diamantes.
4. A guerra começa. Os portugueses colocam bandeiras na borda da Espanha. A Espanha quebra duas, mas Portugal captura **3 chunks**: 30% de 10.
5. A Espanha **capitula**. Ela tinha ₲ 20.000 no banco: entrega {{guerra.capitulacaoBanco:geos * 200}} a Portugal. A Ana tinha ₲ 1.000 na carteira no começo da guerra e paga ₲ 300. A Espanha cai 1 nível e ganha escudo por {{guerra.escudoHoras}} horas. As 3 chunks ficam com Portugal.
6. Se a Espanha tivesse se rendido logo, teria entregado {{guerra.rendicaoBanco:geos * 200}} e caído {{guerra.rendicaoNiveis}} níveis. Se os dois tivessem feito a paz, ninguém pagaria nada.

## Comandos

| Comando | O que faz |
|---|---|
| `/pais guerra` | Abre a página das guerras do país |
| `/pais guerra declarar <país>` | Declara guerra |
| `/pais guerra apoiar <país>` | Pede para lutar do lado de um país |
| `/pais guerra aceitar <país>` | Aceita quem pediu para apoiar |
| `/pais guerra status` | As guerras no chat, os países de cada lado e a sua dívida de guerra |
| `/pais guerra paz [país]` | Propõe a paz, ou aceita a que o outro propôs (ou só `/paz <país>`) |
| `/pais guerra render [país]` | Rende-se, depois de confirmar |
| `/pais guerra tregua <horas> [país]` | Propõe uma trégua de 1 a 12 horas |
| `/pais guerra tratado [país]` | O tratado de paz: o rascunho, os botões e as propostas |

Pactos de não agressão e ultimatos: veja [Diplomacia](/wiki/pais/paises/diplomacia/).

No Discord, `/guerra` mostra as guerras do seu país, quando começam e quando acabam sozinhas (veja [Discord e o bot](/wiki/geral/discord/)).
