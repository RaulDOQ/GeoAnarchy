---
title: O que você pode e não pode
summary: O que cada um pode fazer dentro de um país, seja membro, aliado ou estrangeiro, onde vale PvP, o que muda durante uma guerra, e o que um membro paga.
order: 4
---

## No seu país

Como **Civil**, o cargo de quem acabou de entrar, você pode:

- Construir e quebrar blocos.
- Abrir baús, barris, fornalhas e outros blocos com inventário.
- Usar portas, alçapões, botões e alavancas.
- Plantar, colher e cuidar dos animais.
- Negociar com aldeões, usar barcos e carrinhos e jogar pérolas do End.
- Depositar dinheiro no banco do país.

O que um Civil **não** pode: convidar ou expulsar gente, anexar território, sacar do banco do país, mudar as regras do país, subir de nível ou cuidar das guerras. Isso é para o **Ministro** e o **Fundador**. O Fundador pode mudar o que cada cargo faz, então alguns países dão mais ou menos poder aos seus membros. Os cargos estão explicados em [Como um país funciona](/wiki/pais/paises/como-funciona/), na Wiki do País.

## No país dos outros

| | Aliado | Estrangeiro |
|---|---|---|
| Entrar e andar pelo território | Sim | Sim |
| Pegar itens do chão | Sim | Sim |
| Atacar monstros | Sim | Sim |
| Atacar animais | Sim | Não |
| Usar portas, alçapões, botões e alavancas | Sim | Não |
| Negociar com aldeões e usar barcos e carrinhos | Sim | Não |
| Usar pérolas do End | Sim | Não |
| Construir, quebrar blocos ou abrir baús | Não | Não |
| Comprar e vender nas lojinhas | Sim | Sim |
| Atacar jogadores | Só numa guerra | Só numa guerra |

Você é **Aliado** num país quando o seu país e ele fizeram uma aliança. Em qualquer outro país, você é **Estrangeiro**.

> **Exemplo:** Portugal e Espanha são aliados. A Ana, de Portugal, passa por Madri: ela pode abrir as portas e negociar com os aldeões de lá, mas não consegue abrir os baús nem quebrar nada. Na França, que não é aliada, ela nem abre as portas.

Um país também pode **banir** um jogador com `/pais banir <jogador>` (e tirar o banimento com `/pais desbanir <jogador>`). Quem é banido não entra no território desse país.

## PvP: onde dá para lutar

- **Dentro de qualquer país** (o seu, o de um aliado ou o de um estranho), **ninguém ataca jogadores**. A única exceção é uma guerra: aí os dois lados podem lutar nos territórios dos dois países.
- **Na Terra de ninguém**, fora dos países, **vale tudo**.

Tudo sobre luta, o tempo "em combate" e sair do jogo no meio de uma briga está em [Combate e PvP](/wiki/geral/combate/).

## Fora dos países

Fora de qualquer país, **não há proteção nenhuma**: qualquer um pode construir, quebrar, abrir baús e te atacar. Se for guardar algo valioso, guarde dentro de um país.

## Durante uma guerra

Uma guerra é entre **dois países**. Ela só pode ser declarada contra um país que existe há **mais de {{guerra.idadeDias * 24}} horas** e que tem **{{guerra.minOnline}} ou mais jogadores online** na hora da declaração. Depois de declarada, ela começa **1 hora** depois.

Enquanto a guerra acontece, nos territórios dos dois países, os inimigos podem:

- **atacar** os jogadores do outro lado;
- **quebrar qualquer bloco** e **abrir baús**, inclusive os das lojinhas;
- **pegar itens** do chão e **pôr fogo**;
- colocar só **escadas, trepadeiras, andaimes e TNT**;
- usar **TNT**: explosões de TNT e de creeper destroem blocos;
- colocar **bandeiras de captura**, que tiram chunks do território do inimigo.

Os **aliados** de cada lado também lutam: atacam os jogadores do outro lado e colocam bandeiras de captura, que contam para o amigo, mas só nos territórios dos dois países (e fora dos países). Os territórios dos aliados **não** viram campo de batalha. Um país aliado dos dois lados não luta por nenhum.

Matar um inimigo **não dá pontos**: os pontos vêm das bandeiras de captura, e cada chunk capturado passa a ser do país que o capturou (até o país chegar a **{{guerra.chunksMinimos}} chunks**: daí a captura vale os pontos, mas o chunk fica). A guerra dura **{{guerra.dias}} dias**. No fim, quem tem menos pontos entrega **{{guerra.perdaBanco}} do banco** do país ao vencedor e cai **1 nível**; com {{guerra.empatePontos}} pontos ou menos de diferença, é empate. **Render-se é pior do que perder:** custa **{{guerra.rendicaoBanco}} do banco** e **{{guerra.rendicaoNiveis}} níveis**. Os detalhes estão em [Guerras](/wiki/pais/paises/guerras/), na Wiki do País.

> **Dica:** quando o seu país receber uma declaração de guerra, vocês têm 1 hora. Guardem os itens valiosos longe das bordas e avisem quem está offline.

## O que um membro paga

O país pode cobrar de cada membro um **imposto diário de até {{pais.impostoMembroMax}}**, que vai para o banco do país. Cada país decide se cobra e quanto. A cobrança é todo dia às **{{pais.manutencaoHora}}**.

> **Atenção:** se você não tiver o dinheiro na hora da cobrança, você é **removido do país**. O jogo avisa antes, a cada 2 horas, quando falta dinheiro.

## O que ninguém pode

- **Teleportar.** Não existe teleporte no servidor, nem para o seu país. Tudo é a pé, a cavalo ou de barco. O único teleporte é o pouso da [primeira entrada](/wiki/geral/primeira-entrada/), uma vez só.
- **Ir ao Nether ou ao End.** Os dois estão fechados. Veja [Nether e End](/wiki/geral/nether-e-end/).
- **Estar em dois países ao mesmo tempo.**
- **Quebrar as [Regras](/wiki/geral/regras/)** do servidor: ter mais de uma conta, usar hacks, duplicar itens, montar máquinas de lag e mais. Elas dão aviso, ban temporário ou ban.
