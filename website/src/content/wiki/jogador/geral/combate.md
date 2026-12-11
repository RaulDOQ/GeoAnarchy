---
title: Combate e PvP
summary: Onde dá para atacar outros jogadores e onde não dá, o que muda numa guerra, o tempo "em combate" e por que sair do jogo no meio de uma luta mata você.
order: 4
---

## Onde vale PvP

| Lugar | Pode atacar jogadores? |
|---|---|
| **Terra livre** (fora de qualquer país) | **Sim**, qualquer um, a qualquer hora |
| **Dentro de um país**, seja o seu ou o de outro | **Não** |
| **Dentro dos países de uma guerra**, com ela começada | **Sim**, mas só contra os inimigos dessa guerra |
| **Numa Arena PvP**, uma área que um país marcou para lutar | **Sim**, todo mundo que está dentro da arena |
| **Entre membros do mesmo país**, se o país ligou o `/pais pvp` | **Sim**, no território do próprio país e na terra livre |

Ou seja: **dentro dos países, só tem luta entre jogadores numa guerra, numa arena ou entre membros que combinaram.** Fora deles, vale tudo, menos entre membros do mesmo país: com o `/pais pvp` desligado (o começo de todo país), eles não se machucam em lugar nenhum.

> **Exemplo:** o Pedro está minerando longe de tudo, na terra livre. Um jogador aparece e ataca: isso vale. Ele corre para dentro de Portugal, o país dele: ali ninguém pode atacá-lo. Mas se Portugal estiver em guerra com a Espanha, os espanhóis podem atacá-lo dentro de Portugal (e ele pode atacá-los dentro da Espanha).

Os países e os seus limites aparecem no [mapa ao vivo](https://mapa.geoanarchy.net/). No jogo, o nome do país aparece na tela quando você entra nele.

**Explosões** (TNT, creeper, cama, cristal do End) não quebram blocos em lugar nenhum, nem na terra livre, nem numa guerra. Mas ainda machucam.

> **Dica:** na terra livre, quem tem uma [recompensa](/wiki/geral/recompensas/) pela cabeça vira alvo. E os baús de [suprimentos](/wiki/geral/suprimentos/) caem sempre na terra livre, onde vale tudo.

## Proteção de novato

Nos seus primeiros **{{novato.protecaoMinutos}} minutos** de jogo depois do pouso, ninguém pode te atacar e você não pode atacar ninguém. Veja [Missões e proteção](/wiki/geral/primeiros-passos/).

## Em combate

Quando você bate num jogador ou apanha de um, os dois ficam **em combate** por **{{combate.segundos}} segundos**. Cada golpe novo zera o tempo.

Uma luta que começou na terra livre **para na fronteira**: se um dos dois entra num país, ninguém consegue mais bater (a não ser que estejam em guerra um contra o outro). Um golpe vale onde o atacante está; uma flecha ou poção é parada se quem atirou, ou o lugar onde ela cai, está num país.

Enquanto está em combate:

- você **não pode vender** ao mercado (`/vender`) nem negociar nas lojinhas;
- se você **sair do jogo**, você **morre na hora**, e os seus itens vão para um túmulo. Todo mundo vê no chat que você saiu em combate.

O reinício diário do servidor e a manutenção não contam: ser desconectado por eles não mata ninguém.

> **Atenção:** fechar o jogo, cair a internet ou tirar o celular da tomada no meio de uma luta conta como sair em combate.

`/combat-timer` mostra quanto falta para você sair do combate.

## Numa guerra

Numa guerra, cada lado é liderado por um país, e outros países podem entrar junto (os da aliança, os que garantem um país e os que pedem para apoiar). Com a guerra começada, os inimigos lutam no território de todos os países dessa guerra e na terra livre, nunca dentro de um país de fora. A guerra se ganha tomando chunks com a **bandeira de guerra**, não matando.

No próprio território, quem está em muito menor número ganha o **reforço da defesa**: corações a mais, Resistência, Força e Regeneração, pelo nível do país.

Morrer numa guerra é igual a morrer em qualquer outro lugar: os itens vão para um túmulo. Como funciona uma guerra inteira está em [Guerras](/wiki/pais/paises/guerras/), na Wiki do País.

## Quem mais matou

`/ranks` mostra quem mais matou jogadores nesta semana, e `/ranks geral`, desde sempre. Os outros rankings estão em [Rankings](/wiki/geral/rankings/).
