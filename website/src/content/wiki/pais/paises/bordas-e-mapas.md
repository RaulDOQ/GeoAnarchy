---
title: Bordas, mapas e avisos
summary: As bordas na cor do país, o /pais mapa, a lista /paises e o cartão de cada país, a camada Países do mapa ao vivo, os avisos no Discord e os menus em janela do Bedrock.
order: 9
---

## As bordas

- **No Java**, uma parede listrada e transparente, na cor do país, aparece onde o dono da terra muda, para quem está a até 3 chunks. Ela acompanha a sua altura (um pouco abaixo e bem acima de você). Sem o pacote de texturas do servidor, ela é lisa.
- **No Bedrock**, a borda é uma linha de partículas na altura dos seus olhos.
- Entre dois países a borda é **amarela**; uma chunk sendo capturada numa guerra fica **vermelha**; um lote ou uma área sendo desenhado fica **branco**, só para quem desenha (e para quem aprova um pedido de lote).
- As bordas aparecem **sempre**, para todo mundo: não dá para desligar.

Ao entrar num país, o nome dele aparece em cima da barra de itens, na cor do país; ao sair, "Terra livre". Ao entrar num lote ou numa área, aparece do mesmo jeito "Lote de Ana", "Lote à venda: Fazenda" ou "Área: Armazém".

## O /pais mapa

```text
/pais mapa
```

Abre um mapa de 9 × 5 chunks em volta de você, com o norte em cima. Cada chunk é um vidro na cor do país dono (preto é terra livre) e diz de quem é e onde fica; as chunks do seu país brilham, e a cabeça é você. As setas movem o mapa. Nas chunks do seu país, o mapa também diz o lote, a área ou a colônia. Com um desenho de lote ou de área aberto, um clique numa chunk coloca ou tira ela do desenho.

## Os outros países

- `/paises` abre a lista dos países, do nível mais alto para o mais baixo. Um clique num país abre o **cartão** dele. O botão **PIB da semana** (o lingote de ouro), ou `/pais pib`, abre o ranking do que os membros de cada país venderam ao mercado nesta semana, de segunda a segunda, com a semana passada ao lado. Conta para o país em que o vendedor está na hora da venda.
- `/pais ver <país>` abre o cartão: o nome, o lema, o nível, o governo, o líder com o título, os membros (online e total), o território, o **PIB da semana**, a região da capital e, quando valem, a mensagem de recrutamento, a eleição, a aliança, quem garante o país, os pactos de não agressão e a guerra.
- `/pais info [país]` mostra os mesmos dados no chat.

Quem não tem país ganha um botão no cartão: **[Aceitar]** com um convite, **[Entrar]** num país de entrada aberta, **[Pedir para entrar]** num país só convite.

## O mapa ao vivo

O [mapa ao vivo](https://mapa.geoanarchy.net/) abre num **globo**, com os países nas cores deles, os nomes e as capitais (toque numa capital para ver os detalhes). Chegue perto, ou use o botão **Mapa plano**, e ele vira o mapa plano naquele lugar; o botão **Globo** volta. No mapa plano, a camada **Países** mostra cada país na cor dele:

- a borda é uma linha na cor do país, mais escura, que acompanha o território e a costa; onde dois países se encostam, fica uma linha escura só;
- o **nome** do país vai escrito sobre a maior terra dele, curvado pela forma dela, e cresce e diminui com o zoom; de longe, o nome de um país pequeno aparece reto e pequeno sobre o meio dele, e onde dois nomes se cobririam fica o do país maior (o outro aparece mais de perto);
- bem de perto, a **capital** aparece com um ícone de torre, com o nome que o país deu a ela ("Lisboa") ou "Capital de Portugal";
- um clique no país mostra o **cartão** dele, com o lema e o PIB da semana;
- uma chunk sendo capturada numa guerra aparece em **vermelho**.

O desenho muda alguns segundos depois de o país anexar ou perder uma chunk.

### Marcadores

O líder e quem pode anexar põem até 5 **marcadores** no mapa, dentro do território do país: um porto, uma estação, um mercado ou outro lugar, cada um com o seu ícone e um nome de até 24 letras.

```text
/pais marcador criar porto Porto Azul
/pais marcador remover Porto Azul
/pais marcador lista
```

O marcador fica onde você está. Também dá para fazer em `/pais` → Território → **Marcadores no mapa**. Eles aparecem de perto, como a torre da capital, e um marcador some quando a chunk dele sai do país.

## Avisos no Discord

Quem vinculou a conta (`/vincular`) recebe por mensagem privada os avisos do país: guerra declarada, começo e fim, bandeiras de guerra no seu território, falta de dinheiro para a manutenção, banco devendo, chunk perdida, convites para uma aliança e convites para um país. Quando uma guerra acaba num tratado de paz, o aviso diz os termos (as chunks, o valor e os dias sem guerra). O líder recebe todos; os outros membros ligam **Países onde sou cidadão** em `/notificacoes`. Cada declaração de guerra também sai no canal público. Veja [Discord e o bot](/wiki/geral/discord/).

## No Bedrock

No Bedrock (celular, console), todos os menus dos países abrem como **janelas com botões** em vez de baús. Só o `/pais mapa` continua um baú. Os botões dos avisos do chat, como **[Depositar]** ou **[Aceitar]**, também mostram o comando, porque no Bedrock não dá para clicar no chat. Veja [Bedrock](/wiki/geral/bedrock/).
