---
title: Lotes, áreas e colônias
summary: O lote de um membro dentro do país (comprado ou alugado), as áreas com regras próprias (Arena PvP, Armazém, Fazenda pública, Mercado) e as colônias longe de casa.
order: 6
---

Três jeitos de usar o território: um pedaço que fica com um membro (**lote**), um pedaço com regras próprias (**área**) e um pedaço longe do país (**colônia**). Uma chunk fica num lote, numa área ou em nenhum dos dois.

## Lotes

Um lote é um pedaço do território que fica com **um membro**: de 1 a {{lote.maxChunks}} chunks que se encostam pelos lados, nunca a capital. Dentro de um lote com dono, só o **dono e os amigos dele** constroem, quebram e usam qualquer coisa. Todos os outros, os membros e o líder também, são visitantes ali.

### Desenhar um lote

1. `/pais lote criar <nome>` começa o desenho na chunk onde você está. O nome é uma palavra só, de 2 a 16 letras.
2. Ande: cada chunk do país em que você entra entra no lote. No `/pais mapa`, um clique numa chunk coloca ou tira ela do desenho. As chunks do desenho têm parede branca, só para você.
3. O aviso traz **[Concluir]**, **[Desfazer]** (tira a última chunk) e **[Cancelar]**. O desenho acaba sozinho em 15 minutos e quando você sai do jogo.

Concluído, o lote vira um **pedido** para quem tem o interruptor "lotes" (o líder e, no começo, o Ministro). Quem aprova vai até o lote e, lá dentro, aparecem **[Aprovar]**, **[Mudar preços]** e **[Recusar]**. Um pedido sem resposta acaba em 3 dias.

### Comprar ou alugar

- Preços: **{{lote.compra}} por chunk** para comprar e **{{lote.aluguel}} por chunk por dia** para alugar. O líder muda os do país com `/pais lotes precos <compra> <aluguel>` (por chunk); quem aprova muda os de um lote. Cada preço é um valor, 0 (grátis) ou `nao` (não oferecido).
- Aprovado, o membro tem 3 dias para escolher: **[Comprar]**, **[Alugar]** ou **[Recusar]** (`/pais lote comprar <lote>`, `/pais lote alugar <lote>`). O valor sai do dinheiro dele e vai para o banco do país.
- **Lotes à venda:** um lote desenhado por quem aprova lotes já fica à venda, pelos preços do país. Qualquer membro compra ou aluga: ao entrar no lote, o aviso traz os botões.
- **Aluguel:** o primeiro dia é pago na hora; depois, todo dia às {{pais.manutencaoHora}}. Quem não tem o dinheiro fica devendo; depois de 3 dias devendo, o lote volta para o país. O líder encerra um aluguel com 3 dias de aviso: `/pais lote despejar <lote>`.
- Um lote **comprado** é de quem comprou. Quem é expulso do país recebe do banco o que pagou; quem sai por conta própria não recebe nada.

> **Exemplo:** a Ana, de Portugal, desenha um lote de 4 chunks perto do rio, o "Vinhedo". O Pedro aprova. Ela escolhe comprar: paga {{lote.compra * 4}}, que vão para o banco de Portugal. Agora só ela e quem ela chamar mexem no Vinhedo.

### Amigos e outros comandos

| Comando | O que faz |
|---|---|
| `/pais lotes` | Abre a página dos lotes: os seus, os à venda e os pedidos |
| `/pais lote convidar <jogador>` | Chama um amigo para o seu lote (do país ou não). `/pais lote remover <jogador>` tira |
| `/pais lote sair <lote>` | Devolve o lote ao país (um lote comprado volta sem devolver o dinheiro) |
| `/pais lote apagar <lote>` | Tira um lote da venda |
| `/pais lote lista` | A lista dos lotes no chat |

Um lote cujo dono fica **30 dias** sem entrar no jogo volta para o país. Quando um lote acaba, o que foi construído fica onde está, e as chunks voltam a ser território comum.

## Áreas

Uma área é um pedaço do território com **interruptores próprios**. Precisa do interruptor "áreas" (no começo, só o líder). Não há aprovação nem limite de chunks, e a capital pode ficar numa área. Um país tem até **20 áreas**.

`/pais area criar <nome>` começa o desenho, igual ao de um lote. No **[Concluir]** você escolhe o tipo:

| Tipo | O que muda |
|---|---|
| **Arena PvP** | Todo mundo luta ali dentro, membros e visitantes, com ou sem guerra, quando os dois estão na arena |
| **Armazém** | Só o líder e o Ministro abrem baús e usam qualquer coisa ali |
| **Fazenda pública** | Visitantes colhem, replantam e usam portas |
| **Mercado** | Visitantes usam portas, botões e alavancas |
| **Personalizada** | Começa com os interruptores do país |

Depois, cada interruptor de proteção pode ser mudado só naquela área, para cada cargo e para os visitantes: na página da área, em "Quem pode o quê", ou com `/pais area mudar <área> <cargo|visitante> <interruptor> <ligar|desligar>`. O líder sempre pode tudo numa área.

- `/pais areas` abre a página das áreas; `/pais area lista` mostra a lista no chat.
- `/pais area pvp <área> <ligar|desligar>` liga e desliga a luta numa Arena PvP.
- `/pais area apagar <área>` apaga uma área (as chunks voltam a ser território comum).

## Colônias

Uma colônia é um pedaço de território **longe do país**. Só o líder funda, no lugar onde ele está:

```text
/pais colonia criar
```

As **9 chunks em volta** dele (3 × 3) viram território do país de uma vez.

- **Quantas:** nenhuma antes do nível Estado; 1 em Estado, País Emergente e País Desenvolvido; 2 em Potência Regional, Potência e Grande Potência; 3 em Superpotência.
- **Preço:** {{colonia.fundar}} mais as 9 chunks pelo preço de anexar (₲ 2.900 no total), pagos do banco do país. As 9 chunks contam no limite do nível.
- **Onde:** as 9 chunks precisam ser terra livre, dentro da borda do mapa, com pelo menos **{{colonia.distancia}} chunks** de terra livre entre elas e o território de qualquer país, o do próprio país também.
- Uma colônia não tem nome: tem um número e o lugar, como "Colônia 1 · x 1208, z -296".
- Depois, ela é território como qualquer outro: cresce com `/pais anexar`, paga a mesma manutenção e tem a mesma proteção. A capital não pode ficar numa colônia.
- `/pais colonia abandonar` (dentro dela) ou `/pais colonia abandonar <número>` devolve a colônia inteira ao mundo, sem devolver o dinheiro.
- Uma colônia acaba quando perde a última chunk. Depois de perder ou abandonar uma, o país espera **2 dias** para fundar outra.

`/pais colonia` abre a página das colônias.

> **Exemplo:** Portugal chegou ao nível Estado. O Pedro atravessa o mar até a Bahia, num lugar sem país em volta, e digita `/pais colonia criar`. O banco paga ₲ 2.900, e as 9 chunks em volta dele viram a Colônia 1 de Portugal.
