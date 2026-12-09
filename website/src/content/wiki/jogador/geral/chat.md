---
title: Chat e mensagens
summary: O chat Global (/g) e o Local (/l), emojis, mensagens privadas (/msg e /r), o chat do seu país, recados para quem está offline, como ignorar alguém e como chamar a equipe.
order: 6
---

## Global e Local

O chat tem dois canais:

| Canal | Quem lê | Como trocar |
|---|---|---|
| **Global** | Todo mundo online | `/g` |
| **Local** | Só quem está a até **{{chat.localBlocos}} blocos** de você | `/l` |

Você começa no **Global**. Digite `/l` para passar a falar no Local, e `/g` para voltar. Para mandar **uma** mensagem em outro canal sem trocar, escreva a mensagem depois do comando: `/l alguém aí perto?`.

Se você falar no Local e ninguém estiver perto, o jogo avisa que ninguém ouviu.

> **Exemplo:** o Pedro e a Ana estão construindo juntos e não querem encher o chat de todo mundo. Os dois digitam `/l` e conversam só entre eles. Quando o Pedro quer vender diamantes para o servidor inteiro, ele escreve `/g vendo diamantes, chama no privado`.

### Como uma mensagem aparece

```text
[Global] [Brasil] [Geo+] Pedro: oi
```

Primeiro o canal, depois o **país** de quem escreveu (se tiver um), a **tag** (se tiver uma, veja [Tags e mensagens](/wiki/vip/tags-e-mensagens/)) e o nome. Clique no nome de alguém no chat para começar uma mensagem privada para ele.

## Emojis

Escreva o nome de um emoji entre dois-pontos, como `:choro:` ou `:sob:`, ou cole um emoji do teclado do celular: ele aparece colorido, como no Discord. Cada emoji tem nomes em português e os do Discord (`:coracao:`, `:coração:` e `:heart:` dão o mesmo). No máximo **6 por mensagem**.

`/emoji` mostra todos, com os nomes. Clique em um para escrevê-lo no chat. No Java, comece a escrever (`:cho`) e aperte **Tab** para completar.

Quem joga sem o pacote do servidor vê o texto, `:choro:`.

> Os emojis do chat são do Twemoji (github.com/jdecked/twemoji), licença CC-BY 4.0 (creativecommons.org/licenses/by/4.0), © 2022–hoje Jason Sofonia & Justine De Caires, © 2014–2021 Twitter. Redimensionados para o jogo; o coração preto, a bomba e a bandeira preta ganharam um contorno claro.

## Mensagens privadas

| Comando | O que faz |
|---|---|
| `/msg <jogador> <mensagem>` | Manda uma mensagem só para esse jogador (`/tell` também funciona) |
| `/r <mensagem>` | Responde a última pessoa que falou com você no privado |
| `/ignore <jogador>` | Para de ver as mensagens desse jogador. Digite de novo para voltar a ver |

## Outros chats

| Comando | Quem lê |
|---|---|
| `/pais chat <mensagem>` | Só os membros do seu país (`/pais chat` sozinho liga e desliga) |
| `/alianca chat <mensagem>` | Só os países da sua aliança |
| `/marry chat <mensagem>` | Só a pessoa com quem você casou (veja [Casamento](/wiki/geral/casamento/)) |

## Recados para quem está offline

Quer avisar alguém que não está online? Deixe um recado:

| Comando | O que faz |
|---|---|
| `/mail send <jogador> <mensagem>` | Deixa um recado. A pessoa vê quando entrar |
| `/mail read` | Lê os seus recados |

## Chamar a equipe

`/helpop <mensagem>` manda a sua mensagem só para a equipe do servidor: para quem está online e para o canal da equipe no Discord. Use para pedir ajuda ou denunciar algo. Se ninguém da equipe estiver online, fale no [Discord](/wiki/geral/discord/).

## Regras do chat

- **Nada de spam.** Quem manda **5 mensagens em 10 segundos** fica sem poder falar por **10 minutos**.
- **Endereços de IP são escondidos** automaticamente.
- A equipe pode silenciar quem passar dos limites.
- Xingar pode, mas tudo tem um limite: se alguém se ofender de verdade, ou muita gente ficar incomodada, você pode ser mutado. Racismo e qualquer discriminação, ameaças na vida real, expor dados pessoais, conteúdo sexual e divulgar outros servidores são proibidos. Veja as [Regras](/wiki/geral/regras/).

## Quem está online

`/lista` mostra os jogadores online. A lista de jogadores (tecla **Tab** no Java) também mostra o país de cada um.
