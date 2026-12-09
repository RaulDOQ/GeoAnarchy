---
title: Morrer e túmulos
summary: Para onde vão os seus itens e o seu XP quando você morre, quanto tempo o túmulo dura, quem pode abrir, onde você renasce e a limpeza dos itens no chão.
order: 5
---

## O túmulo

Quando você morre, os seus itens **não caem no chão**. Eles vão para um **túmulo**: uma cabeça com o seu rosto, no lugar onde você morreu. Em cima dela aparece:

- o seu nome;
- quanto tempo falta para o túmulo sumir;
- quantos itens e quanto XP ele guarda.

O túmulo guarda **todos os seus itens**, mas só **{{tumulo.xp}} do seu XP**: o resto do XP se perde. O seu dinheiro não vai para o túmulo: ele fica na carteira, e ninguém pode roubá-lo.

## Quanto tempo ele dura

O túmulo dura **{{tumulo.horas}} horas**. Depois disso, os itens que sobraram caem no chão, e a [limpeza do chão](#a-limpeza-do-chão) pode apagá-los.

O túmulo continua lá mesmo se o servidor reiniciar.

> **Exemplo:** a Ana morre para um creeper às 14:00, longe de casa. O túmulo dela fica lá até as 14:00 do dia seguinte. Ela volta no mesmo dia, pega tudo e o túmulo some.

## Abrir o túmulo

- **Botão direito** no túmulo abre e mostra os itens.
- **Agachado (Shift) + botão direito** pega tudo de uma vez, e a armadura já volta vestida.
- Quando o túmulo fica vazio, ele some.

> **Atenção:** **qualquer jogador pode abrir o seu túmulo.** Se você morreu longe de casa, volte rápido, antes que alguém passe por lá.

## No máximo 5 túmulos

Cada jogador pode ter até **5 túmulos** ao mesmo tempo. Se você morrer uma sexta vez, o túmulo **mais antigo** some na hora, como se o tempo dele tivesse acabado: os itens e o XP que estavam nele **caem no chão**, onde ele estava, e a [limpeza do chão](#a-limpeza-do-chão) pode apagá-los.

> **Exemplo:** a Ana morre cinco vezes numa tarde e não volta a nenhum túmulo. Na sexta morte, o primeiro túmulo dela some, e os itens dele ficam soltos no chão, lá longe.

## Onde você renasce

1. Na sua **cama**, se dormiu numa.
2. Senão, se você é de um país, no **ponto da capital** do seu país (onde o líder estava ao fundar o país ou ao usar `/pais capital`), mesmo dentro de uma casa.
3. Senão, no lugar onde você **pousou** na [primeira entrada](/wiki/geral/primeira-entrada/).

Se no ponto da capital não dá para ficar (um bloco foi posto ali, ou não há chão), você volta em cima do bloco mais alto daquele lugar. Com a capital capturada numa guerra, volta no meio da chunk do país mais perto dela.

> **Dica:** antes de sair para explorar, durma numa cama perto da sua base. Assim, se morrer, você volta para perto de casa. No Java, aperte **F3** para ver as suas coordenadas e anote onde fica a base.

## Mortes que pedem cuidado

- **Sair do jogo em combate mata você.** Depois de bater ou apanhar de um jogador, espere {{combate.segundos}} segundos antes de sair. Veja [Combate e PvP](/wiki/geral/combate/).
- **Numa guerra, você também perde os itens.** Eles vão para um túmulo como em qualquer morte.
- **O encantamento Memória**, no capacete, guarda uma parte do seu XP quando você morre, uma vez só. Veja [Todos os encantamentos](/wiki/encantamentos/lista/).

## A limpeza do chão

A cada **{{chao.limpezaMinutos}} minutos**, o servidor apaga os itens e as bolinhas de XP que estão soltos no chão, para o jogo não ficar lento. Um minuto antes, aparece um aviso no chat.

Alguns itens valiosos **nunca** são apagados do chão:

- caixas de shulker (de todas as cores) e cascos de shulker;
- lingotes, blocos, molde de melhoria, ferramentas e armaduras de netherita;
- blocos de diamante;
- livros encantados;
- totens da imortalidade.

> **Dica:** não deixe itens no chão de propósito. Guarde num baú dentro de um país.
