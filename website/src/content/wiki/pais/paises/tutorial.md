---
title: "Tutorial: o seu primeiro país"
summary: Passo a passo, com os comandos. Fundar, anexar território, chamar membros, subir de nível, fazer alianças e declarar guerra.
order: 1
---

Este tutorial vai do zero até um país funcionando. O exemplo é o **Pedro**, que quer fundar **Portugal** em Lisboa.

O que está entre `< >` você troca pelo que quiser. Não digite os sinais.

## Antes de começar

- **Junte {{pais.fundar}}.** É o preço para fundar um país. Para ganhar dinheiro, veja [Vender ao mercado](/wiki/economia/vender/). Guarde também um pouco para a manutenção dos primeiros dias.
- **Vá até o lugar.** O mapa é a Terra e não existe teleporte, então vá até a região onde quer o país. O [mapa ao vivo](https://mapa.geoanarchy.net/) mostra onde já tem país.
- **Veja se o lugar está livre.** `/pais mapa` mostra no chat um mapa dos chunks em volta, com os que já têm dono. Lembre que entre dois países sempre fica pelo menos 1 chunk livre.
- **Vincule o Discord** com `/vincular`. Assim você fica sabendo na hora se alguém declarar guerra ao seu país (veja [Discord e o bot](/wiki/geral/discord/)).

## 1. Fundar o país

Fique no lugar que vai ser o centro do país e digite:

```
/pais criar Portugal
```

- Custa **{{pais.fundar}}**, tirados do seu dinheiro.
- O país já nasce com os **9 chunks** em volta de você (um quadrado de 3 × 3), sem custo extra.
- Você vira o **Fundador** e pode tudo no país.
- O nome pode ter de {{pais.nomeMin}} a {{pais.nomeMax}} caracteres, com espaços e cores.
- Nas primeiras **{{guerra.idadeDias * 24}} horas**, ninguém pode declarar guerra ao seu país. Nos primeiros **{{pais.semManutencaoDias}} dias**, ele não paga manutenção. Use esse tempo para se organizar.

## 2. Ver as bordas

```
/pais bordas
```

Mostra as bordas do seu país e dos vizinhos com partículas. `/bordas` sozinho faz o mesmo. Para desligar, use `/pais bordas disable`.

## 3. Guardar dinheiro no banco

Quase tudo do país é pago pelo **banco do país**, não pelo seu bolso: território, manutenção e níveis.

```
/pais banco depositar 5000
/pais banco
/pais banco sacar 1000
```

- `depositar` guarda o seu dinheiro no banco, `/pais banco` sozinho mostra quanto tem e `sacar` saca.
- Os atalhos fazem o mesmo: `/depositar 5000`, `/banco` e `/sacar 1000`.
- Todo membro do país (Civil e Ministro) pode depositar. Sacar, no começo, só o Fundador: ele libera para outros cargos no menu de cargos.
- Se o banco não tiver o bastante para anexar um chunk, o chunk não é anexado: o seu dinheiro não cobre a falta. Deposite antes.

## 4. Anexar território

Cada chunk novo custa **{{pais.chunk}}**.

| Comando | O que faz |
|---|---|
| `/pais anexar` | Anexa o chunk onde você está |
| `/pais anexar auto` | Anexa cada chunk em que você entra enquanto anda. Digite de novo para parar |
| `/pais anexar raio <número>` | Anexa os chunks em volta de você |
| `/pais anexar lista` | Lista os chunks do país |
| `/pais desanexar` | Libera o chunk onde você está (sem devolver dinheiro) |

Dá para pular o `/pais`: `/anexar`, `/anexar auto`, `/anexar raio 2` e `/desanexar` fazem o mesmo.

> **Exemplo:** o Pedro digita `/pais anexar raio 2` no centro de Lisboa. Isso pega um quadrado de 5 × 5 chunks em volta dele. Ele só paga pelos chunks que o país ainda não tinha: 25 − 9 = 16 chunks, {{pais.chunk * 16}}.

Antes de anexar muito, lembre que **cada chunk custa {{pais.manutencao}} por dia** de manutenção, cobrados do banco todo dia às {{pais.manutencaoHora}}. Com os 9 chunks iniciais, são {{pais.manutencao * 9}} por dia. Com 25, {{pais.manutencao * 25}}. Veja [Território e manutenção](/wiki/pais/paises/territorio/).

O país começa com até **{{niveis.1.chunks}} chunks** e pode ter até **{{pais.partes}} partes separadas**: o território principal e {{pais.colonias}} colônias.

## 5. Chamar membros

Primeiro, ponha o país na lista dos que procuram gente:

```
/recrutar ligar Procuramos fazendeiros e construtores!
```

Os jogadores veem Portugal no `/recrutando` e pedem para entrar. Você recebe o pedido no chat, com o botão **[Convidar]**. Veja [Países recrutando](/wiki/paises/recrutamento/).

Para convidar alguém direto:

```
/pais convidar Maria
```

A Maria recebe um convite no chat. Para aceitar, ela clica no convite ou digita:

```
/pais aceitar Portugal
```

| Comando | O que faz |
|---|---|
| `/pais convidar <jogador>` | Convida um jogador para o país (ou só `/convidar <jogador>`) |
| `/pais expulsar <jogador>` | Tira um jogador do país (ou só `/expulsar <jogador>`) |
| `/pais aceitar <país>` | Aceita um convite que você recebeu |
| `/pais recusar <país>` | Recusa um convite |
| `/pais sair` | Sai do país |

Para mudar o cargo de alguém (Civil, Ministro), abra o menu do país com `/pais` e vá em membros (ou direto com `/pais membros`). Os cargos estão explicados em [Como um país funciona](/wiki/pais/paises/como-funciona/).

## 6. Subir de nível

```
/pais menu land level
```

O menu de níveis mostra o que o próximo nível custa, o que ele pede e o que ele dá. Quando tudo estiver pronto, clique em **Subir para o nível**. O dinheiro sai do banco do país, e no começo só o Fundador pode subir de nível.

O nível 2 (Território) custa **{{niveis.2.custo}}**, pede **{{niveis.2.membrosPedidos}} membros** e aumenta o limite para {{niveis.2.chunks}} chunks e {{niveis.2.membros}} membros. Os próximos níveis também pedem **tempo**: o nível 3 só libera 1 dia depois do nível 2. A tabela completa está em [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/).

## 7. Aliados e inimigos

| Comando | O que faz |
|---|---|
| `/pais aliado <país>` | Pede aliança. O outro país precisa aceitar |
| `/pais aliado remover <país>` | Desfaz a aliança |
| `/pais inimigo <país>` | Marca um país como inimigo |
| `/pais inimigo remover <país>` | Propõe paz a um inimigo |

Os membros de um país aliado recebem o cargo **Aliado** no seu país, e países aliados podem crescer colados um no outro. Veja [Aliados, inimigos e nações](/wiki/pais/paises/diplomacia/).

## 8. Declarar guerra

Para declarar guerra contra a Espanha, o Pedro precisa de tudo isto:

- ter marcado a Espanha como inimiga (`/pais inimigo Espanha`);
- ter pelo menos **{{guerra.bancoMinimo}}** no banco de Portugal;
- a Espanha existir há **mais de {{guerra.idadeDias * 24}} horas**;
- a Espanha ter **{{guerra.minOnline}} ou mais jogadores online** naquela hora.

Aí ele digita:

```
/pais guerra declarar Espanha
```

| Comando | O que faz |
|---|---|
| `/pais guerra declarar <país>` | Declara guerra |
| `/pais guerra info` | Mostra o placar e o tempo que falta |
| `/pais guerra info captureflag` | Mostra a receita da bandeira de captura |
| `/pais guerra menu` | Abre o menu da guerra, onde também dá para se render |

A luta começa **1 hora** depois de declarada e dura **{{guerra.dias}} dias**. Como se ganha e o que cada lado perde está em [Guerras](/wiki/pais/paises/guerras/). **Render-se é pior do que perder:** custa {{guerra.rendicaoBanco}} do banco e {{guerra.rendicaoNiveis}} níveis; perder custa {{guerra.perdaBanco}} e 1 nível.

## 9. A economia do país

Com o país pronto, os membros podem pedir **lojinhas** nas terras dele, e você escolhe o **imposto** delas, que vai para o banco. Isso está em [Lojinhas no país](/wiki/pais/economia/lojinhas-do-pais/).

## Resumo dos comandos

| Comando | O que faz |
|---|---|
| `/pais` | Abre o menu do seu país |
| `/pais ajuda` | Lista os comandos de país, em português |
| `/pais criar <nome>` | Funda um país ({{pais.fundar}}) |
| `/pais mapa` | Mapa dos chunks em volta |
| `/bordas` | Mostra as bordas |
| `/depositar <valor>` | Guarda dinheiro no banco do país |
| `/banco` | Mostra quanto tem no banco do país |
| `/anexar` | Anexa o chunk onde você está ({{pais.chunk}}) |
| `/convidar <jogador>` | Convida um jogador |
| `/recrutar ligar <mensagem>` | Põe o país na lista dos que procuram gente |
| `/pais menu land level` | Abre o menu de níveis |
| `/pais inimigo <país>` | Marca um país como inimigo |
| `/pais guerra declarar <país>` | Declara guerra |

Todos os comandos do servidor, por assunto, estão em [Comandos](/wiki/geral/comandos/) e no jogo com `/comandos`. Os comandos antigos do Lands, em inglês (`/pais create`, `/lands claim`...), continuam funcionando, mas esta wiki usa os nomes em português.
