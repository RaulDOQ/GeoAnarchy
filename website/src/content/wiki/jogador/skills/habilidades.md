---
title: Habilidades
summary: A habilidade ativa de cada skill. Como preparar e usar (igual no Java e no Bedrock), o que cada uma faz em cada nível, os estados Sangrando, Exposto e Ferido e como se defender deles.
order: 2
---

## O que são

Cada [skill](/wiki/skills/como-funciona/) tem **uma habilidade** que você mesmo ativa. Ela é uma recompensa da trilha, em cinco níveis:

| Nível da habilidade | I | II | III | IV | V |
|---|---|---|---|---|---|
| Nível da skill | 150 | 450 | 750 | 1100 | 1400 |

Quanto maior o nível, mais tempo ela dura (e, nas de combate, mais vezes ela acontece).

## Como usar

O gesto é o mesmo para todas: **com a ferramenta da skill na mão, agache e use.**

| Onde você joga | O gesto |
|---|---|
| Java | **Shift + botão direito** |
| Bedrock | o botão de **agachar** e o de **usar** (na tela de toque, tocar ou segurar; no controle, **LT**) |

Aparece na tela, por exemplo: **Sangria pronta! Acerte um golpe em até 5 s.** A habilidade está **preparada**: a próxima coisa que você fizer com aquela ferramenta (um golpe, um bloco quebrado) dispara ela.

- Pode fazer o gesto no ar ou olhando para um bloco.
- O clique que prepara **não faz mais nada**: não descasca tronco, não ara a terra, não faz caminho.
- Se a **outra mão** segura um bloco (uma tocha, por exemplo), o gesto não prepara nada, para você poder colocar blocos agachado.
- Depois de usar, a habilidade tem uma **recarga**. Se você tentar preparar antes, a tela mostra quanto falta.
- A recarga é de cada skill, e sair e entrar no jogo não zera.

Três skills não precisam preparar, porque o "usar" delas já é a ação:

- **Arco e besta:** atire **agachado**, com o arco todo puxado.
- **Vara de pesca:** lance a linha **agachado**.
- **Defesa:** leve um golpe **agachado**.

O **machado** serve a duas skills. Preparado, ele vira **Motosserra** se a próxima coisa for cortar um tronco e **Quebra-guarda** se for bater em alguém.

No modo Criativo nada dispara.

## As nove

| Skill | Habilidade | O que faz | Como dispara | Recarga |
|---|---|---|---|---|
| Espadas | **Sangria** | O alvo fica **Sangrando**: perde 1 coração por segundo (a Proteção reduz) | Golpe preparado: sempre. Qualquer golpe forte: por sorte | 45 s |
| Machados | **Quebra-guarda** | O alvo fica **Exposto**: leva 10% a mais de dano de todos os jogadores | Golpe preparado: sempre. Qualquer golpe forte: por sorte | 45 s |
| Arquearia | **Flecha Farpada** | O alvo fica **Ferido**: se cura pela metade | Tiro agachado com o arco todo puxado: sempre. Qualquer flecha com o arco todo puxado: por sorte | 30 s |
| Defesa | **Postura de Guarda** | Você fica **Em guarda**: 30% menos dano, sem repulsão, e deixa de sangrar, de estar exposto e ferido | Levar um golpe agachado | 60 s |
| Mineração | **Britadeira** | Pressa II; agachado, cada minério leva o veio inteiro | Picareta preparada, primeiro bloco minerado | 4 min |
| Lenhador | **Motosserra** | Pressa II; agachado, cada tronco derruba a árvore inteira | Machado preparado, primeiro tronco | 4 min |
| Escavação | **Tatu** | Pressa II; 3 vezes a chance dos Achados, e 1 achado em 10 é um tesouro | Pá preparada, primeiro bloco cavado | 4 min |
| Agricultura | **Colheitadeira** | Cada planta madura que você colhe com a enxada leva junto as maduras em volta (3 × 3) | Enxada preparada, primeira planta madura | 4 min |
| Pesca | **Cardume** | Os peixes mordem bem mais rápido | Lançar a linha agachado | 5 min |

"Golpe forte" é um golpe com a **barra de ataque cheia** (90% ou mais). Clicar muito rápido não aumenta a sorte: só os golpes carregados contam.

A Sangria e o Quebra-guarda funcionam em mobs e em jogadores. O Ferido da Flecha Farpada só faz diferença em jogadores.

### Os números de cada nível

| | I | II | III | IV | V |
|---|---|---|---|---|---|
| Sangria: chance por golpe / tempo sangrando | 4% / 3 s | 6% / 3,5 s | 8% / 4 s | 10% / 5 s | 12% / 6 s |
| Quebra-guarda: chance por golpe / tempo exposto | 6% / 3 s | 8% / 3,5 s | 10% / 4 s | 12% / 5 s | 15% / 6 s |
| Flecha Farpada: chance por flecha / tempo ferido | 6% / 4 s | 8% / 5 s | 10% / 6 s | 12% / 7 s | 15% / 8 s |
| Postura de Guarda: tempo em guarda | 2 s | 2,5 s | 3 s | 3,5 s | 4 s |
| Britadeira, Motosserra, Tatu, Colheitadeira: duração | 8 s | 10 s | 12 s | 15 s | 20 s |
| Britadeira: minérios por veio | 8 | 12 | 16 | 48 | 64 |
| Motosserra: troncos por árvore | 16 | 24 | 32 | 96 | 128 |
| Cardume: duração | 15 s | 20 s | 25 s | 30 s | 40 s |

## Cada uma, com um exemplo

### Sangria (Espadas)

O alvo perde **1 coração por segundo**. O sangramento ignora os pontos de armadura, mas a **Proteção** reduz. Um sangramento novo em quem já está sangrando **recomeça o tempo**; não soma.

> **Exemplo:** a Ana (Espadas 1100) luta com o Bruno na Terra de ninguém. Cada golpe forte tem 10% de chance de fazer ele sangrar por 5 segundos. Ela agacha e clica com o botão direito ("Sangria pronta!"): o próximo golpe faz ele sangrar com certeza.

### Quebra-guarda (Machados)

Por alguns segundos o alvo leva **10% a mais de dano de todos os jogadores**: espadas, machados, flechas e sangramento. É a habilidade que mais ajuda um grupo numa guerra.

> **Exemplo:** o Caio (Machados 750) prepara o machado e acerta o Bruno. Por 4 segundos, todo mundo que bater no Bruno bate 10% mais forte.

### Flecha Farpada (Arquearia)

O alvo se cura **pela metade**: a regeneração natural, as poções, as maçãs douradas. Só vale flecha com o **arco todo puxado**. O tiro agachado gasta a recarga mesmo se errar.

> **Exemplo:** o Davi (Arquearia 450) atira agachado no Bruno, que está comendo uma maçã dourada para se curar. Por 5 segundos, tudo o que cura o Bruno cura só a metade.

### Postura de Guarda (Defesa)

Não tem clique: esteja **agachado** quando um mob ou um jogador te acertar. Esse golpe já vem reduzido, e você fica alguns segundos **Em guarda**: 30% menos dano, ninguém te empurra, e o que os inimigos deixaram em você (Sangrando, Exposto, Ferido) **acaba na hora**.

> **Exemplo:** o Bruno (Defesa 1400) está sangrando e vê o machado do Caio chegando. Ele agacha: o golpe tira menos vida, o sangramento para e por 4 segundos ele leva 30% menos dano. A próxima só daqui a 60 segundos.

### Britadeira (Mineração) e Motosserra (Lenhador)

São o **Veio inteiro** e o **Derrubar árvore** do nível 1000, mais cedo e por alguns segundos, com **Pressa II** junto. Como neles, você precisa estar **agachado** para levar o veio ou a árvore.

> **Exemplo:** o Edu (Mineração 150) acha diamantes, prepara a picareta e quebra o primeiro minério. Por 8 segundos, cada minério que ele quebrar agachado leva o veio junto, até 8 minérios.

### Tatu (Escavação)

Pressa II, **3 vezes a chance** dos Achados e, de cada 10 achados, 1 vem da lista de **tesouros**: lingote de ferro (o mais comum), lingote de ouro, esmeralda, etiqueta, sela e diamante.

### Colheitadeira (Agricultura)

Cada planta **madura** que você colhe com a enxada leva junto as maduras do quadrado de 3 × 3 em volta: trigo, cenoura, batata, beterraba, fungo do Nether e cacau. Cada uma conta como colhida por você: dá XP e vale para a Colheita farta e o Replantio. As que não estão maduras ficam onde estão.

> **Exemplo:** a Fabi (Agricultura 450) prepara a enxada na plantação de trigo. Por 10 segundos, cada trigo maduro que ela quebra leva os oito em volta.

### Cardume (Pesca)

Lance a linha agachado: por alguns segundos, em todo lançamento o peixe aparece em 2 a 4 segundos, em vez de 5 a 30, e logo chega à isca (mais 1 a 4 segundos). A regra de pescar parado continua valendo.

## Os estados

| Estado | Em quem | O que faz | Acaba antes da hora quando |
|---|---|---|---|
| **Sangrando** | no alvo | 1 coração por segundo | o alvo morre, sai do jogo, usa um totem ou fica Em guarda; quem causou morre ou sai do jogo; o golpe não é permitido (país, novato) |
| **Exposto** | no alvo | 10% a mais de dano de jogadores | o alvo morre, sai do jogo, usa um totem ou fica Em guarda |
| **Ferido** | no alvo | cura pela metade | o alvo morre, sai do jogo, usa um totem ou fica Em guarda |
| **Em guarda** | em você | 30% menos dano, sem repulsão | você morre, sai do jogo ou usa um totem |

Quem causa e quem recebe um estado vê o aviso na tela ("Bruno está sangrando! (5 s)", "Você está sangrando! (5 s)"), com um som e partículas no alvo.

## Sangramento, países e combate

Cada segundo de sangramento conta como **um golpe de quem causou**. Por isso valem as mesmas regras dos golpes (veja [Combate e PvP](/wiki/geral/combate/)):

- **Dentro de um país o sangramento para**, a não ser que os dois sejam inimigos numa guerra em andamento. Quem está sangrando e entra no próprio país para de sangrar.
- Um **novato protegido** não sangra.
- Se o alvo **morrer sangrando**, o abate é de quem causou. Se quem causou não escolheu uma [mensagem de kill](/wiki/vip/tags-e-mensagens/), o chat mostra, por exemplo: **Bruno sangrou até a morte fugindo de Ana.**
- O sangramento não dá XP de skill para ninguém.

## Encantamentos que combinam

Cinco [encantamentos](/wiki/encantamentos/lista/) reagem aos estados:

| Encantamento | Serve em | O que faz |
|---|---|---|
| **Sanguinário** | Espada | Mais dano em quem está Sangrando |
| **Casca Grossa** | Peitoral | O sangramento tira menos vida de você |
| **Caçador** | Arco, besta | Flechas dão mais dano em quem está Ferido |
| **Contragolpe** | Espada | Enquanto você está Em guarda, seus golpes dão mais dano |
| **Veio Rico** | Picareta | Com a Britadeira ativa, chance de um minério soltar um item a mais |

Quem está **Ferido** também recebe só metade da cura do Vampiro e do Ceifador.

## Dúvidas rápidas

### Preparei sem querer. Perdi a habilidade?

Não. Preparar não gasta nada. A recarga só começa quando a habilidade dispara, e o preparo some sozinho depois de 5 segundos.

### Por que agachar e clicar não arou a terra?

Porque esse clique preparou a Colheitadeira. Para arar, descascar um tronco ou fazer um caminho, clique **sem agachar**. Com a habilidade em recarga, o clique agachado volta a funcionar normalmente.

### A Britadeira funciona junto com o encantamento Escavadeira?

Um de cada vez: a Escavadeira e o Derrubador (os encantamentos) funcionam **em pé**; a Britadeira e a Motosserra, **agachado**.

### Dá para fazer um jogador sangrar dentro do país dele?

Não, a não ser que vocês sejam inimigos numa guerra em andamento.
