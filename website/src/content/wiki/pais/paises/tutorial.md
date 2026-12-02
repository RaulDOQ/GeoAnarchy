---
title: "Tutorial: o seu primeiro país"
summary: Passo a passo, com os comandos. Fundar, anexar território, chamar membros, subir de nível, fazer alianças e declarar guerra.
order: 1
---

Este tutorial vai do zero até um país funcionando. O exemplo é o **Pedro**, que quer fundar **Portugal** em Lisboa.

O que está entre `< >` você troca pelo que quiser. Não digite os sinais.

## Antes de começar

- **Junte ₲ 2.000.** É o preço para fundar um país. Para ganhar dinheiro, veja [Vender ao mercado](/wiki/economia/vender/). Guarde também um pouco para a manutenção dos primeiros dias.
- **Vá até o lugar.** O mapa é a Terra e não existe teleporte, então vá até a região onde quer o país. O [mapa ao vivo](https://mapa.geoanarchy.net/) mostra onde já tem país.
- **Veja se o lugar está livre.** `/pais map` mostra no chat um mapa dos chunks em volta, com os que já têm dono. Lembre que entre dois países sempre fica pelo menos 1 chunk livre.
- **Vincule o Discord** com `/vincular`. Assim você fica sabendo na hora se alguém declarar guerra ao seu país (veja [Discord e o bot](/wiki/geral/discord/)).

## 1. Fundar o país

Fique no lugar que vai ser o centro do país e digite:

```
/pais create Portugal
```

- Custa **₲ 2.000**, tirados do seu dinheiro.
- O país já nasce com os **9 chunks** em volta de você (um quadrado de 3 × 3), sem custo extra.
- Você vira o **Fundador** e pode tudo no país.
- O nome pode ter de 3 a 32 caracteres, com espaços e cores.
- Nas primeiras **24 horas**, ninguém pode declarar guerra ao seu país. Nos primeiros **2 dias**, ele não paga manutenção. Use esse tempo para se organizar.

## 2. Ver as bordas

```
/pais view
```

Mostra as bordas do seu país e dos vizinhos com partículas. Para desligar, use `/pais view disable`.

## 3. Guardar dinheiro no banco

Quase tudo do país é pago pelo **banco do país**, não pelo seu bolso: território, manutenção e níveis.

```
/pais bank deposit 5000
/pais bank balance
/pais bank withdraw 1000
```

- `deposit` guarda o seu dinheiro no banco, `balance` mostra quanto tem e `withdraw` saca.
- No começo, só o Fundador deposita e saca. Ele libera para outros cargos no menu de cargos.
- Se o banco não tiver o bastante para anexar um chunk, o chunk não é anexado: o seu dinheiro não cobre a falta. Deposite antes.

## 4. Anexar território

Cada chunk novo custa **₲ 100**.

| Comando | O que faz |
|---|---|
| `/pais claim` | Anexa o chunk onde você está |
| `/pais claim auto` | Anexa cada chunk em que você entra enquanto anda. Digite de novo para parar |
| `/pais claim radius <número>` | Anexa os chunks em volta de você |
| `/pais claim list` | Lista os chunks do país |
| `/pais unclaim` | Libera o chunk onde você está (sem devolver dinheiro) |

> **Exemplo:** o Pedro digita `/pais claim radius 2` no centro de Lisboa. Isso pega um quadrado de 5 × 5 chunks em volta dele. Ele só paga pelos chunks que o país ainda não tinha: 25 − 9 = 16 chunks, ₲ 1.600.

Antes de anexar muito, lembre que **cada chunk custa ₲ 20 por dia** de manutenção, cobrados do banco todo dia às 15:00. Com os 9 chunks iniciais, são ₲ 180 por dia. Com 25, ₲ 500. Veja [Território e manutenção](/wiki/pais/paises/territorio/).

O país começa com até **100 chunks** e pode ter até **6 partes separadas**: o território principal e 5 colônias.

## 5. Chamar membros

Primeiro, ponha o país na lista dos que procuram gente:

```
/recrutar ligar Procuramos fazendeiros e construtores!
```

Os jogadores veem Portugal no `/recrutando` e pedem para entrar. Você recebe o pedido no chat, com o botão **[Convidar]**. Veja [Países recrutando](/wiki/paises/recrutamento/).

Para convidar alguém direto:

```
/pais trust Maria
```

A Maria recebe um convite no chat. Para aceitar, ela clica no convite ou digita:

```
/pais invites accept Portugal
```

| Comando | O que faz |
|---|---|
| `/pais trust <jogador>` | Convida um jogador para o país |
| `/pais untrust <jogador>` | Tira um jogador do país |
| `/pais invites accept <país>` | Aceita um convite que você recebeu |
| `/pais invites decline <país>` | Recusa um convite |
| `/pais leave` | Sai do país |

Para mudar o cargo de alguém (Civil, Ministro), abra o menu do país com `/pais` e vá em membros. Os cargos estão explicados em [Como um país funciona](/wiki/pais/paises/como-funciona/).

## 6. Subir de nível

```
/pais menu land level
```

O menu de níveis mostra o que o próximo nível custa, o que ele pede e o que ele dá. Quando tudo estiver pronto, clique em **Subir para o nível**. O dinheiro sai do banco do país, e no começo só o Fundador pode subir de nível.

O nível 2 (Território) custa **₲ 3.000**, pede **2 membros** e aumenta o limite para 150 chunks e 22 membros. Os próximos níveis também pedem **tempo**: o nível 3 só libera 1 dia depois do nível 2. A tabela completa está em [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/).

## 7. Aliados e inimigos

| Comando | O que faz |
|---|---|
| `/pais relation ally add <país>` | Pede aliança. O outro país precisa aceitar |
| `/pais relation ally remove <país>` | Desfaz a aliança |
| `/pais relation enemy add <país>` | Marca um país como inimigo |
| `/pais relation enemy remove <país>` | Propõe paz a um inimigo |

Os membros de um país aliado recebem o cargo **Aliado** no seu país, e países aliados podem crescer colados um no outro. Veja [Aliados, inimigos e nações](/wiki/pais/paises/diplomacia/).

## 8. Declarar guerra

Para declarar guerra contra a Espanha, o Pedro precisa de tudo isto:

- ter marcado a Espanha como inimiga (`/pais relation enemy add Espanha`);
- ter pelo menos **₲ 1.000** no banco de Portugal;
- a Espanha existir há **mais de 24 horas**;
- a Espanha ter **2 ou mais jogadores online** naquela hora.

Aí ele digita:

```
/pais war declare Espanha
```

| Comando | O que faz |
|---|---|
| `/pais war declare <país>` | Declara guerra |
| `/pais war info` | Mostra o placar e o tempo que falta |
| `/pais war info captureflag` | Mostra a receita da bandeira de captura |
| `/pais war menu` | Abre o menu da guerra, onde também dá para se render |

A luta começa **1 hora** depois de declarada e dura **3 dias**. Como se ganha e o que cada lado perde está em [Guerras](/wiki/pais/paises/guerras/). **Render-se é pior do que perder:** custa 50% do banco e 2 níveis; perder custa 20% e 1 nível.

## 9. A economia do país

Com o país pronto, os membros podem pedir **lojinhas** nas terras dele, e você escolhe o **imposto** delas, que vai para o banco. Isso está em [Lojinhas no país](/wiki/pais/economia/lojinhas-do-pais/).

## Resumo dos comandos

| Comando | O que faz |
|---|---|
| `/pais` | Abre o menu do seu país |
| `/pais create <nome>` | Funda um país (₲ 2.000) |
| `/pais map` | Mapa dos chunks em volta |
| `/pais view` | Mostra as bordas |
| `/pais bank deposit <valor>` | Guarda dinheiro no banco |
| `/pais claim` | Anexa o chunk onde você está (₲ 100) |
| `/pais trust <jogador>` | Convida um jogador |
| `/recrutar ligar <mensagem>` | Põe o país na lista dos que procuram gente |
| `/pais menu land level` | Abre o menu de níveis |
| `/pais relation enemy add <país>` | Marca um país como inimigo |
| `/pais war declare <país>` | Declara guerra |

`/lands` é o mesmo que `/pais`: o que vem depois é igual nos dois.
