---
title: Entrar num país
summary: Como achar um país, pedir para entrar ou aceitar um convite, e sair. Os comandos que um membro usa no dia a dia.
order: 2
---

## 1. Ache um país

Três jeitos:

- **`/recrutando`** (ou o botão **Países recrutando** do `/pais`) mostra os países que estão procurando gente, com uma mensagem de cada um. Veja [Países recrutando](/wiki/paises/recrutamento/).
- **`/paises`** mostra todos os países do servidor, do nível mais alto para o mais baixo.
- O [mapa ao vivo](https://mapa.geoanarchy.net/) mostra, na camada **Países**, onde cada país fica.

Um clique num país abre o **cartão** dele: o nível, o governo, o líder, os membros, o território e a região da capital. `/pais ver <país>` também abre. Ao andar pelo mundo, o nome do país aparece em cima da barra de itens quando você entra no território dele.

## 2. Peça para entrar

No cartão do país, quem não tem país vê um botão:

- **[Entrar]**, num país de **entrada aberta**: você entra na hora.
- **[Pedir para entrar]**, num país **só convite**: o país recebe o seu pedido, e quem pode convidar responde.
- **[Aceitar]** e **[Recusar]**, quando você tem um convite desse país.

O mesmo pelo chat:

```
/pais entrar <país>
```

- Um pedido vale **72 horas**, e pedir de novo renova. Pode pedir para vários países.
- Aceito, você entra **na hora**, mesmo offline: o aviso "Você entrou em Portugal." aparece quando você entrar no jogo.
- Entrar num país (ou fundar um) apaga os seus outros pedidos.

## 3. Ou aceite um convite

Quando te convidam, aparece um aviso no chat com **[Aceitar]** e **[Recusar]**. Ou digite:

```
/pais aceitar <país>
```

O convite vale **24 horas**. `/pais recusar <país>` recusa, e `/pais convites` mostra os convites que você recebeu.

> **Exemplo:** a Ana quer entrar em Portugal. Ela abre o `/recrutando`, clica em Portugal e, no cartão, em **[Pedir para entrar]**. O Pedro, Rei de Portugal, recebe o pedido com **[Aceitar]** e clica. Pronto: a Ana é Civil de Portugal e ganha {{missoes.pais}} nas missões.

### Bom saber

- Você só pode estar em **um país por vez**. Se já estiver num, saia antes.
- Um país cheio (no limite de membros do nível) não aceita ninguém até subir de nível ou alguém sair.
- Quem foi **banido** de um país não entra nele.
- Quem saiu de um país em guerra, ou foi expulso dele, só entra num país do outro lado depois que a guerra acabar.
- Entrar num país **termina a sua proteção de novato**, se ela ainda estiver valendo.
- Se você vinculou o Discord, o bot também te avisa dos convites (veja [Discord e o bot](/wiki/geral/discord/)).

## O que muda depois de entrar

- Você constrói, quebra blocos e abre baús no território do país. O que cada cargo pode fazer está em [O que você pode e não pode](/wiki/paises/o-que-pode-e-nao-pode/).
- O nome do país aparece antes do seu nome no chat e no tab.
- Quando você morre sem cama, volta no **ponto da capital** do país, o lugar que o líder escolheu.
- Você pode pedir uma [lojinha](/wiki/economia/ter-uma-lojinha/) ao líder, ou um **lote** só seu dentro do país.
- O país pode cobrar um **imposto diário**. Se você não tiver o dinheiro na hora da cobrança, fica devendo, e a dívida é cobrada quando você tiver.

## Sair de um país

```
/pais sair
```

O que você construiu continua no território do país, que segue sendo dele. As suas lojinhas nesse país fecham, e a dívida de imposto fica para trás. Um lote comprado volta para o país sem devolver o dinheiro (quem é **expulso** recebe de volta o que pagou pelo lote).

## Comandos do dia a dia

| Comando | O que faz |
|---|---|
| `/pais` | Abre o menu do seu país |
| `/pais chat <mensagem>` | Fala só com os membros do seu país. `/pais chat` sozinho liga e desliga |
| `/paises` | Lista todos os países |
| `/pais ver <país>` | Abre o cartão de um país |
| `/pais mapa` | Mapa das chunks em volta |
| `/pais entrar <país>` | Entra ou pede para entrar num país |
| `/pais aceitar <país>` | Aceita um convite |
| `/banco` | Mostra o banco do país |
| `/depositar <valor>` | Guarda dinheiro no banco do país |
| `/impostos` | Mostra os impostos do país e a sua dívida |
| `/pais sair` | Sai do país |
| `/pais ajuda` | Mostra todos os comandos de país |

Todos os comandos do servidor estão em [Comandos](/wiki/geral/comandos/).
