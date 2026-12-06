---
title: Como um país funciona
summary: As partes de um país, os seis cargos (Fundador, Ministro, Civil, Inquilino, Aliado e Estrangeiro) e o que cada um pode fazer, o que fica só com o Fundador, membros e PvP.
order: 2
---

## As partes de um país

- **Território:** os chunks (quadrados de 16 × 16 blocos) que o país anexou. Dentro dele, quem é de fora não constrói, não quebra e não abre baús, a não ser durante uma guerra.
- **Membros:** cada um com um cargo. Um jogador só pode estar em **um país por vez**.
- **Banco:** o dinheiro do país. Dele sai a manutenção do território, os chunks novos e a subida de nível. Nele entram os depósitos, os impostos, os aluguéis e o imposto das lojinhas.
- **Nível:** de Tribo até Superpotência. Cada nível aumenta o limite de chunks e de membros, e alguns dão bônus. Veja [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/).

Os comandos de país começam com **/pais**, e **/pais** sozinho abre o menu do seu país. `/pais ajuda` mostra a lista deles no jogo. Os mais usados também têm atalho, sem o `/pais`: `/banco`, `/depositar`, `/anexar`, `/convidar`... (veja [Comandos](/wiki/geral/comandos/)). Para começar do zero, siga o [Tutorial](/wiki/pais/paises/tutorial/).

## Os cargos

O que cada cargo pode fazer quando o país é criado:

| Cargo | Quem é | O que pode |
|---|---|---|
| **Fundador** | Quem criou o país | Tudo. Ninguém pode tirá-lo do país |
| **Ministro** | Quem ajuda a governar | Tudo o que um Civil faz, e também convidar, remover e banir jogadores, mudar o cargo dos membros e mudar as configurações do país e dos cargos |
| **Civil** | Membro comum, o cargo de quem acabou de entrar | Construir, quebrar, abrir baús, usar portas e mecanismos, plantar, colher, cuidar dos animais, negociar com aldeões, usar barcos e pérolas do End, depositar no banco do país |
| **Inquilino** | Quem aluga um terreno no país | O mesmo que um Civil, mas só no terreno alugado. Também pode chamar outras pessoas para o terreno dele |
| **Aliado** | Membro de um país aliado | Entrar, usar portas e mecanismos, negociar com aldeões, usar barcos e pérolas do End. Não constrói nem abre baús |
| **Estrangeiro** | Qualquer outra pessoa | Só entrar, pegar itens do chão e atacar monstros |

Nenhum cargo ataca jogadores dentro do país fora de uma guerra. Veja [Combate](#combate) abaixo.

### O que fica só com o Fundador

Estas permissões começam **só com o Fundador**. Ele pode liberar cada uma para um cargo, no menu de cargos dentro de **/pais**. No menu, elas aparecem com estes nomes:

| Permissão no menu | O que deixa fazer |
|---|---|
| **Anexar e liberar** | Anexar chunks novos e liberar chunks do país |
| **Sacar dinheiro** | Tirar dinheiro do banco do país |
| **Subir de nível** | Pagar a subida para o próximo nível |
| **Gerenciar guerra** | Declarar guerra, se render e cuidar das guerras |

Duas coisas ficam **sempre** com o Fundador e não podem ser passadas: **aprovar as lojinhas** e **escolher o imposto** delas (veja [Lojinhas no país](/wiki/pais/economia/lojinhas-do-pais/)).

> **Exemplo:** o Pedro, Fundador de Portugal, quer que a Ana cuide do território enquanto ele viaja. Ele dá a ela o cargo de Ministro e, no menu de cargos, libera para os Ministros "Anexar e liberar". Ele não libera "Sacar dinheiro": assim ninguém esvazia o banco.

> **Atenção:** só dê permissões de banco e de guerra a quem você confia muito. Um Ministro com "Sacar dinheiro" pode esvaziar o banco, e um com "Gerenciar guerra" pode declarar uma guerra em nome do país.

## Membros

| Comando | O que faz |
|---|---|
| `/pais convidar <jogador>` | Convida um jogador. Ele aceita clicando no convite ou com `/pais aceitar <país>` |
| `/pais expulsar <jogador>` | Tira um jogador do país |
| `/pais banir <jogador>` | Bane um jogador: ele não pode entrar no território |
| `/pais desbanir <jogador>` | Tira o banimento |

`/convidar <jogador>` e `/expulsar <jogador>` também funcionam sem o `/pais`. Para mudar o cargo de alguém, abra `/pais` e vá em membros (ou direto com `/pais membros`).

- O país começa com até **{{niveis.1.membros}} membros**, e o limite sobe com o nível.
- Para achar gente, ponha o país na lista do `/recrutar`. Veja [Países recrutando](/wiki/paises/recrutamento/).
- Durante uma **guerra**, o país não pode aceitar membros novos.

### Passar o país para outra pessoa

O Fundador pode passar o cargo de Fundador para outro **membro** do país:

```text
/pais transferir <jogador>
```

1. O jogo pede para você confirmar.
2. O jogador recebe um **convite** para ser o novo Fundador. Ele aceita clicando no convite ou com `/pais aceitar <país>`. Até ele aceitar, nada muda.

Custa **{{pais.transferir}}**, pagos pelo banco do país.

## Combate

Dentro de um país, **ninguém pode atacar jogadores**: nem os membros, nem os aliados, nem os estrangeiros. A única exceção é uma **guerra**: os dois países em guerra podem lutar nos territórios um do outro. Os **aliados** de cada lado também lutam: atacam os jogadores do outro lado e colocam bandeiras de captura, que contam para o amigo, mas só nos territórios dos dois países em guerra (e fora dos países). O território dos aliados **não** entra na guerra. Um país aliado dos dois lados não luta por nenhum.

Isso vale para todos os países, e o Fundador não pode mudar. Na Terra de ninguém, fora dos países, o PvP vale sempre. Veja [Combate e PvP](/wiki/geral/combate/) e [Guerras](/wiki/pais/paises/guerras/).

## Aliados, inimigos e nações

Países podem ser **aliados** ou **inimigos**. As nações (grupos de países) estão **desligadas**. Veja [Aliados, inimigos e nações](/wiki/pais/paises/diplomacia/).
