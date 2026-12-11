---
title: Discord e o bot
summary: Como vincular a sua conta do Minecraft ao Discord, o que isso libera, os avisos do seu país por mensagem privada, o canal de guerras e os comandos do bot.
order: 8
---

## Entrar no Discord

O link é [discord.gg/nXdhtMD8Cx](https://discord.gg/nXdhtMD8Cx). No jogo, **/discord** também mostra.

No Discord ficam os anúncios do servidor, o canal das guerras, o comércio entre jogadores e a equipe, para quando você precisar de ajuda.

Quem levou uma punição pede revisão no canal de recursos. Veja as [Regras](/wiki/geral/regras/).

## Vincular a sua conta

1. No jogo, digite **/vincular**. Aparece um código de 6 números, que vale por **10 minutos**. Clique nele para copiar.
2. No Discord, no canal de vincular, aperte o botão **Vincular conta** e digite o código. Ou use **/vincular** no Discord com o código.
3. Pronto: a conta está vinculada.

Errou o código 5 vezes? Espere 5 minutos para tentar de novo. Se o código venceu, peça outro com **/vincular** no jogo.

Para desfazer: **/desvincular** no Discord, ou **/desvincular** no jogo.

### O que vincular libera

- O cargo **Vinculado** no Discord, e o seu apelido no Discord vira o seu nick do jogo.
- Os **avisos do seu país** por mensagem privada (veja abaixo).
- Os **comandos do bot** que mostram o seu dinheiro e o seu país, e os que mexem no seu dinheiro.

> **Dica:** quem lidera um país deve vincular logo. Assim, se alguém declarar guerra ao seu país de madrugada, você fica sabendo na hora.

## Avisos do seu país

O líder de um país recebe avisos por **mensagem privada** do bot. Escolha quais com **/notificacoes** no Discord:

| Aviso | O que avisa |
|---|---|
| Guerra | Guerra declarada (com a hora em que começa), começo, fim (quem venceu, capitulou, se rendeu ou fez a paz) e cada bandeira de guerra que o inimigo põe no seu território |
| Manutenção | Quando falta dinheiro no banco do país para a manutenção, quando o banco fica devendo e quando o país perde uma chunk |
| Diplomacia | Convites do seu país para uma aliança |
| Convites | Quando você é convidado para um país |
| Países onde sou cidadão | Os avisos também dos países que você não lidera |

Todos começam ligados, menos **Países onde sou cidadão**: um membro que não é o líder precisa ligar esse.

Para receber, deixe abertas as **mensagens privadas** do servidor do GeoAnarchy no Discord. Se o bot não conseguir te mandar mensagem, o jogo avisa.

## Anúncios públicos

O bot também escreve num canal público do Discord, para todo mundo ver:

- **Cada declaração de guerra:** quem declarou, contra quem e quando a luta começa (com o grito de guerra de quem declarou, se ele for Geo Ultra+).
- **Quando o servidor liga**, por exemplo depois do [reinício diário](/wiki/geral/reinicio-e-horarios/): a versão do Minecraft e quantos jogadores estão online.

## Comandos do bot

| Comando | O que faz | Precisa vincular? |
|---|---|---|
| `/saldo` | O seu dinheiro em Geos | Sim |
| `/pais` | O banco, a próxima manutenção, o território e quem está online no seu país | Sim |
| `/pais nome:<país>` | O cartão de qualquer país | Não |
| `/guerra` | As guerras do seu país: contra quem, quando começam e quando acabam sozinhas | Sim |
| `/preco [item]` | Quanto o mercado paga por um item agora, ou quanto ele custa no `/shop`. Sem item, mostra os preços das plantações | Não |
| `/depositar <valor>` | Deposita Geos da sua carteira no banco do seu país | Sim |
| `/pagar <jogador> <valor>` | Envia Geos da sua carteira para outro jogador, até **{{discord.pagarPorDia}} por dia** | Sim |
| `/notificacoes` | Escolhe os avisos que chegam por mensagem privada | Sim |
| `/vincular` e `/desvincular` | Vincula ou desvincula a sua conta | |

No `/preco` e no `/pais nome:`, comece a escrever e o Discord sugere os nomes. No `/preco` vale o nome em português ou em inglês: `diamante` ou `diamond`.

### Depositar e pagar pelo Discord

- **/depositar** e **/pagar** sempre pedem confirmação: aperte **Confirmar** em até 1 minuto. O botão só funciona para você, e um clique a mais não paga duas vezes.
- **/depositar** segue as regras do seu país: só deposita quem tem permissão de depositar no banco, como no jogo.
- **/pagar** não dá para desfazer. Confira o nome e o valor.
- Quando você entrar no jogo, aparece um resumo do que a sua conta fez pelo Discord.

Para desligar os depósitos e pagamentos pelo Discord na sua conta, use **/discord acoes off** no jogo. **/discord acoes on** liga de novo.

## Comandos no jogo

| Comando | O que faz |
|---|---|
| `/discord` | Mostra o link do Discord |
| `/vincular` | Mostra o código para vincular |
| `/desvincular` | Desfaz o vínculo |
| `/discord acoes on` ou `off` | Liga ou desliga depositar e pagar pelo Discord |
