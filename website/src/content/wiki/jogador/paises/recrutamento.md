---
title: Países recrutando
summary: A lista dos países que procuram gente (/recrutando), como pedir para entrar, e como o Fundador ou um Ministro põe o país na lista e responde os pedidos (/recrutar).
order: 3
---

## Para quem procura um país

```text
/recrutando
```

Abre a lista dos países que estão **procurando gente**. Cada país mostra:

- o nível e quantos cidadãos tem;
- em que continente fica;
- quantos líderes (Fundador e Ministros) estão online agora;
- a mensagem que o país escreveu, como "Procuramos construtores!".

Os países do **seu continente** aparecem primeiro, depois os que têm líder online, depois os maiores.

### Pedir para entrar

**Clique no país.** O pedido vai na hora para os líderes que estão online. Se nenhum estiver, o pedido fica guardado por **3 dias**, e eles veem quando entrarem.

- Você pode pedir para entrar no **mesmo país** uma vez a cada **24 horas**.
- Pode pedir para vários países diferentes.
- O pedido **não te coloca no país sozinho**: um líder ainda precisa te convidar. Quando o convite chegar, aceite com `/pais aceitar <país>` (veja [Entrar num país](/wiki/paises/entrar-num-pais/)).

> **Exemplo:** a Ana acabou de pousar na Europa. Ela digita `/recrutando` e vê Portugal no topo, com a mensagem "Procuramos fazendeiros!" e 1 líder online. Ela clica. O Pedro, Fundador de Portugal, recebe o pedido no chat, clica em **[Convidar]** e aperta Enter. A Ana aceita o convite.

Abrir o `/recrutando` pela primeira vez vale **{{missoes.recrutando}}** nas [missões](/wiki/geral/primeiros-passos/).

## Para quem lidera um país

O **Fundador** e os **Ministros** de um país são os líderes: são eles que usam o `/recrutar` e recebem os pedidos.

| Comando | O que faz |
|---|---|
| `/recrutar ligar <mensagem>` | Põe o país na lista, com uma mensagem de até 80 letras. Sem mensagem, fica "Procuramos novos cidadãos!" |
| `/recrutar desligar` | Tira o país da lista |
| `/recrutar` | Mostra se o país está na lista e a mensagem |
| `/recrutar pedidos` | Mostra os pedidos esperando resposta |
| `/recrutar dispensar <jogador>` | Tira o pedido de um jogador da lista |
| `/recrutar avisos` | Liga ou desliga os avisos de jogadores novos |

> **Exemplo:** `/recrutar ligar Procuramos fazendeiros! Casa e comida de graça.`

### Os pedidos

Quando alguém pede para entrar, aparece no chat dos líderes online, com três botões:

| Botão | O que faz |
|---|---|
| **[Responder]** | Começa uma mensagem privada para o jogador |
| **[Convidar]** | Escreve o convite do país (`/pais convidar <jogador>`) para você só apertar Enter |
| **[Dispensar]** | Tira o pedido da lista |

Nada acontece sozinho: você decide quem entra. Os pedidos que chegaram enquanto você estava offline aparecem quando você entra no jogo.

### Jogadores novos

Enquanto o país está na lista, os líderes online também recebem um aviso quando um **jogador novo** pousa no servidor, com o continente onde ele chegou e os botões **[Responder]** e **[Convidar]**. Não quer esses avisos? `/recrutar avisos` desliga.

> **Dica:** jogadores novos escolhem o continente vendo quantos países estão recrutando em cada um. Ligue o `/recrutar` e deixe uma mensagem que diga o que vocês oferecem.
