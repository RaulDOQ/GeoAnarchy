---
title: Entrar num país
summary: Como achar um país, pedir para entrar, aceitar o convite e sair. Os comandos que um membro usa no dia a dia.
order: 2
---

## 1. Ache um país

Três jeitos:

- **`/recrutando`** mostra os países que estão procurando gente, com uma mensagem de cada um. Dá para pedir para entrar ali mesmo. Veja [Países recrutando](/wiki/paises/recrutamento/).
- **`/paises`** mostra todos os países do servidor.
- O [mapa ao vivo](https://mapa.geoanarchy.net/) mostra onde cada país fica.

Para ver de quem é o lugar onde você está, ande por ele: o nome do país aparece na tela quando você entra no território. `/bordas` mostra as bordas dos países em volta.

## 2. Peça para entrar

Fale com o **Fundador** ou com um **Ministro** do país: só eles podem convidar. Use o `/recrutando`, o chat (`/msg <jogador>`) ou o Discord.

## 3. Aceite o convite

Quando te convidam, aparece um aviso no chat. Clique nele, ou digite:

```
/pais aceitar <país>
```

> **Exemplo:** a Ana quer entrar em Portugal. Ela abre o `/recrutando`, clica em Portugal e pede para entrar. O Pedro, que é o Fundador, recebe o pedido e digita `/convidar Ana`. A Ana aceita com `/pais aceitar Portugal`. Pronto: agora ela é Civil de Portugal, e ganha {{missoes.pais}} nas missões.

Para recusar um convite, use `/pais recusar <país>`. `/pais convites` mostra os convites que você recebeu.

### Bom saber

- Você só pode estar em **um país por vez**. Se já estiver num, saia antes.
- Um país **em guerra** não pode aceitar membros novos. Espere a guerra acabar.
- Entrar num país **termina a sua proteção de novato**, se ela ainda estiver valendo.
- Se você vinculou o Discord, o bot também te avisa dos convites (veja [Discord e o bot](/wiki/geral/discord/)).

## O que muda depois de entrar

- Você constrói, quebra blocos e abre baús no território do país. O que cada cargo pode fazer está em [O que você pode e não pode](/wiki/paises/o-que-pode-e-nao-pode/).
- O nome do país aparece antes do seu nome no chat.
- Você pode pedir uma [lojinha](/wiki/economia/ter-uma-lojinha/) ao Fundador.
- O país pode cobrar um **imposto diário** de até {{pais.impostoMembroMax}}. Se você não tiver o dinheiro na hora da cobrança, é **removido do país**.

## Sair de um país

```
/pais sair
```

O que você construiu continua no território do país, que segue sendo dele. As suas lojinhas nesse país fecham.

## Comandos do dia a dia

| Comando | O que faz |
|---|---|
| `/pais` | Abre o menu do seu país |
| `/pais chat <mensagem>` | Fala só com os membros do seu país |
| `/paises` | Lista todos os países |
| `/bordas` | Mostra as bordas dos países em volta |
| `/pais mapa` | Mapa dos chunks em volta, no chat |
| `/pais aceitar <país>` | Aceita um convite |
| `/banco` | Mostra quanto tem no banco do país |
| `/depositar <valor>` | Guarda dinheiro no banco do país, se o seu cargo deixar |
| `/impostos` | Mostra os próximos impostos a pagar |
| `/pais sair` | Sai do país |
| `/pais ajuda` | Mostra todos os comandos de país, em português |

Todos os comandos do servidor estão em [Comandos](/wiki/geral/comandos/). Os comandos antigos do Lands, em inglês (`/pais leave`, `/lands`...), continuam funcionando.
