---
title: Como um país funciona
summary: As partes de um país, o líder, os cargos e os 19 interruptores, convites, pedidos, banimentos, o PvP entre membros, o chat do país, as configurações, as cores, o lema, o nome da capital, as boas-vindas e as leis.
order: 2
---

## As partes de um país

- **Território:** as chunks (colunas de 16 × 16 blocos, do fundo do mundo até o céu) que o país anexou. Uma delas é a **capital**. Dentro do território, quem é de fora não constrói, não quebra e não abre nada, a não ser numa guerra.
- **Membros:** cada um com um cargo. Um jogador só pode estar em **um país por vez**.
- **Banco:** o dinheiro do país. Dele saem as chunks novas, a manutenção e a subida de nível. Nele entram os depósitos, os impostos, os aluguéis dos lotes e o imposto das lojinhas. Veja [O banco do país](/wiki/pais/economia/banco/).
- **Nível:** de Tribo até Superpotência. Cada nível aumenta o limite de chunks e de membros, e alguns dão prêmios. Veja [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/).
- **Governo:** Monarquia, Império, Ditadura, Junta Militar ou República. Ele dá o título do líder e diz como o líder muda. Veja [Governos e revoluções](/wiki/pais/paises/governo/).

**/pais** sozinho abre o menu do país, e tudo no menu também é um comando. `/pais ajuda` mostra a lista deles no jogo. Para começar do zero, siga o [Tutorial](/wiki/pais/paises/tutorial/). O que o cartão do seu país mostra no jogo também aparece no site, em [Países](/paises/).

## Os cargos

Todo país tem três cargos prontos:

| Cargo | Quem é | O que pode, no começo |
|---|---|---|
| **Líder** | Quem fundou, ou quem assumiu depois. O título vem do governo: Rei ou Rainha, Imperador, Presidente... | Tudo |
| **Ministro** | Quem ajuda a governar | Tudo o que um Civil faz, e também convidar, expulsar e banir, aprovar lotes, mudar os cargos abaixo dele e as configurações do país |
| **Civil** | Membro comum, o cargo de quem acabou de entrar | Construir, quebrar, abrir baús, usar portas e mecanismos, cuidar dos animais e das plantações, negociar com aldeões, usar bancadas e depositar no banco |

Quem não é do país é **visitante**: pode andar pelo território e usar as lojinhas, e nada mais (veja [O que você pode e não pode](/wiki/paises/o-que-pode-e-nao-pode/)).

### Os interruptores

Cada cargo tem **19 interruptores**, cada um ligado ou desligado:

- **Proteção:** construir, quebrar, baús, portas, mecanismos, animais, plantações, aldeões, bancadas.
- **Governo:** convidar, expulsar (expulsar e banir), anexar, depositar, sacar, guerra, lotes, áreas, cargos, configurar.

`/pais cargos` mostra todos. Para mudar um:

```text
/pais cargos <cargo> <interruptor> <ligar|desligar>
```

O cargo dos visitantes se chama `visitante`: o país pode abrir para eles baús, portas, mecanismos, animais, plantações, aldeões e bancadas (construir e quebrar, nunca).

**Aliados.** Quem é de um país da mesma aliança que o seu é *aliado*: por padrão pode só o que os visitantes podem, mas quem tem o interruptor configurar pode liberar para os aliados construir, quebrar, baús, portas, mecanismos, animais, plantações, aldeões e bancadas, com `/pais cargos aliado <interruptor> ligar` ou no menu, em Cargos → Aliados. Nas áreas (como um Armazém) e nos lotes com dono, aliados seguem só as regras dos visitantes, e camas continuam só dos membros. Quem sai da aliança perde tudo isso na hora; países garantidores não contam como aliados.

- `/pais cargo <jogador> <cargo>` dá um cargo a um membro.
- Em **Avançado**, no menu, o líder cria até **10 cargos novos** (`/pais cargos criar <nome>`). Cada novo começa logo acima do Civil.
- Um cargo só mexe nos cargos **abaixo** dele, e só passa adiante o que ele mesmo pode.

Anexar, sacar, guerra e áreas começam **só com o líder**. Algumas coisas são **sempre** do líder: subir de nível, mudar o nome, a cor, a capital e o governo, o imposto dos membros, fundar colônias, encerrar o país e aprovar as lojinhas (veja [Lojinhas no país](/wiki/pais/economia/lojinhas-do-pais/)).

> **Exemplo:** o Pedro, Rei de Portugal, quer que a Ana cuide do território enquanto ele viaja. Ele dá a ela o cargo de Ministro e liga para os Ministros o interruptor "anexar": `/pais cargos ministro anexar ligar`. Ele não liga "sacar": assim ninguém esvazia o banco.

> **Atenção:** só dê "sacar" e "guerra" a quem você confia muito. Um cargo com "sacar" pode esvaziar o banco, e um com "guerra" pode declarar uma guerra em nome do país.

## Membros

| Comando | O que faz |
|---|---|
| `/pais convidar <jogador>` | Convida um jogador. O convite vale 24 horas, e ele aceita com **[Aceitar]** ou `/pais aceitar <país>` |
| `/pais pedidos` | Mostra quem pediu para entrar. `/pais pedidos aceitar <jogador>` ou `recusar <jogador>` responde |
| `/pais expulsar <jogador>` | Tira um jogador de um cargo abaixo do seu |
| `/pais ban <jogador>` | Bane um jogador: ele não entra no território (fora de guerra). Quem já está dentro vai para a borda mais perto |
| `/pais desbanir <jogador>` | Tira o banimento |
| `/pais sair` | Sai do país |

`/convidar <jogador>` e `/expulsar <jogador>` também funcionam sem o `/pais`. `/pais info` mostra os membros e os dados do país no chat.

- O país começa com até **{{niveis.1.membros}} membros**, e o limite sobe com o nível.
- O líder não sai com `/pais sair`: antes ele deixa de ser líder (veja [Governos e revoluções](/wiki/pais/paises/governo/)) ou encerra o país com `/pais fim`.

### Entrada aberta ou só convite

Todo país começa **só convite**: quem quer entrar digita `/pais entrar <país>`, e o país recebe um pedido. Com `/pais entrada aberta`, qualquer um que não tem país entra na hora com `/pais entrar`. `/pais entrada convite` volta ao começo. Precisa do interruptor "configurar".

Para achar gente, ponha o país na lista dos que procuram membros com `/pais recrutar <mensagem>`. Veja [Países recrutando](/wiki/paises/recrutamento/).

## PvP entre os membros

```text
/pais pvp
```

Liga ou desliga a luta entre os membros do país (começa **desligado**; precisa de "configurar"). Ligado, os membros podem lutar entre si na terra livre e no território do próprio país, nunca no de outro país. Desligado, não se machucam em lugar nenhum.

Com visitantes, só há luta dentro de um país numa **guerra** ou numa **Arena PvP** (veja [Lotes, áreas e colônias](/wiki/pais/paises/lotes-areas-colonias/)). Na terra livre, fora dos países, o PvP vale sempre. Veja [Combate e PvP](/wiki/geral/combate/).

## O chat do país

- `/pais chat <mensagem>` manda uma mensagem só para os membros online.
- `/pais chat` sozinho liga o chat do país: tudo o que você escreve vai só para o país. Digite de novo para desligar.
- `/alianca chat` faz o mesmo para todos os países da sua aliança.

## Nome, cor e aparência

Só o líder muda:

| Comando | O que faz |
|---|---|
| `/pais nome <nome>` | Muda o nome. É {{pais.renomear}}, quantas vezes quiser |
| `/pais nomecurto <nome>` | Um nome curto, de 2 a 15 letras, com cores e degradê, que o chat e o tab mostram no lugar do nome. Sem ele, um nome maior aparece ali cortado depois de 15 letras, com "…" (como "República Feder…"). `/pais nomecurto apagar` tira |
| `/pais cor <cor>` | Muda a cor das bordas, do país no mapa ao vivo e do nome na borda. Veja as cores abaixo |
| `/pais frase <de\|do\|da\|dos\|das>` | Como o nome aparece numa frase: "do Japão", "da França", "de Portugal" |
| `/pais capital` | Muda a capital para a chunk onde você está (uma vez a cada 7 dias, nunca numa guerra). Na própria chunk da capital, muda só o ponto onde os membros renascem, na hora |

As cores do `/pais cor`: azul, azul-escuro, ciano, turquesa, verde, verde-escuro, lima, laranja, marrom, vermelho-escuro, rosa, magenta, roxo, violeta, cinza e preto. O **vermelho** forte fica para as chunks sendo capturadas numa guerra, e o **amarelo** e o **branco** ficam para as bordas especiais.

O nome tem de {{pais.nomeMin}} a {{pais.nomeMax}} letras, com cores, negrito e degradê. Monte as cores no [Gerador de cores](/wiki/ferramentas/), na aba **Nome de país**.

### Lema, nome da capital e boas-vindas

O líder, ou um cargo com o interruptor "configurar", escolhe também:

| Comando | O que faz |
|---|---|
| `/pais lema <texto>` | O lema do país, até 60 letras. Aparece no cartão do país, no jogo e no mapa ao vivo |
| `/pais capital nome <nome>` | O nome da capital, até 24 letras. No mapa ao vivo, a torre mostra o nome ("Lisboa" em vez de "Capital de Portugal"), e os cartões e menus dizem "Capital: Lisboa" |
| `/pais boas-vindas <texto>` | Uma frase de até 80 letras. Um visitante que entra no território vê a frase em cinza no chat, no máximo uma vez a cada 10 minutos por país. Os membros nunca veem |

- Digitado sozinho, cada comando mostra o texto de agora; com a palavra `limpar`, apaga (`/pais lema limpar`).
- Os três também têm botões em **Configurações**, no menu do país.
- As palavras proibidas valem também aqui.

> **Exemplo:** o Pedro digita `/pais capital nome Lisboa` e `/pais boas-vindas Bem-vindo a Portugal! Compre vinho na praça.` A Ana, da Espanha, entra em Portugal e lê a frase no chat; o Pedro, que é membro, não vê nada.

## As leis

As leis do país são um **livro**. O líder, ou um cargo com o interruptor "configurar", escreve um livro e pena, assina e usa **`/pais leis`** com o livro na mão. O título e as páginas viram as leis do país, até **50 páginas**. Um livro novo troca as leis antigas, e `/pais leis limpar` tira as leis.

- **Qualquer um lê** as leis de um país com `/pais leis <país>` (sozinho, as do seu país) ou no botão **Leis** do cartão do país.
- No Java, as leis abrem como um livro; no Bedrock, numa janela com o texto.
- As palavras proibidas valem também nas leis.

As leis são só texto: o jogo não obriga ninguém a cumprir. Quem quebra as leis de um país não é punido pelo servidor, mas o líder pode expulsar quem é membro.

> **Exemplo:** o Pedro escreve no livro "Leis de Portugal: 1. Não roube das plantações da praça. 2. Quem desmatar, replanta.", assina e usa `/pais leis`. A Ana, da Espanha, lê com `/pais leis Portugal` antes de visitar.
