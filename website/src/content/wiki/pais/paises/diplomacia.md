---
title: Aliados, inimigos e nações
summary: Como fazer uma aliança, o que os aliados ganham, como marcar um país como inimigo (o primeiro passo de uma guerra), como fazer as pazes, e por que não existem nações.
order: 5
---

Todo país começa **neutro** com todos os outros. A relação muda quando um país pede aliança ou marca outro como inimigo. Toda mudança de relação é anunciada para o servidor inteiro.

## Aliados

```text
/pais relation ally add <país>
```

Isso manda um **pedido de aliança**. O outro país precisa aceitar, no menu do país (`/pais`). Se o Fundador do outro país vinculou o Discord, ele também recebe o pedido por mensagem privada.

### O que os aliados ganham

- Os membros de um país aliado viram **Aliados** no seu território: abrem portas, usam botões e alavancas, negociam com aldeões, usam barcos e pérolas do End. **Não** constroem, não quebram e não abrem baús.
- Os aliados podem anexar chunks **colados** no território um do outro. Entre países que não são aliados, sempre fica pelo menos **1 chunk livre** no meio.
- Um país **não pode declarar guerra** a um aliado.
- Numa guerra, os **aliados** de cada lado também lutam: atacam os jogadores do outro lado e colocam bandeiras de captura, que contam para o amigo, mas só nos territórios dos dois países em guerra (e fora dos países). O território dos aliados **não** entra na guerra. Um país aliado dos dois lados não luta por nenhum.

Cada país pode ter até **10 aliados**.

Para desfazer a aliança:

```text
/pais relation ally remove <país>
```

> **Exemplo:** Portugal e Espanha são vizinhos. O Pedro, de Portugal, digita `/pais relation ally add Espanha`. A Ana, Fundadora da Espanha, aceita no menu. Agora os dois países podem crescer um colado no outro, e os portugueses abrem as portas de Madri.

## Inimigos

```text
/pais relation enemy add <país>
```

Marcar um país como inimigo **não precisa** de aceite: vale na hora, e todo o servidor fica sabendo. É o primeiro passo para declarar uma guerra contra ele (veja [Guerras](/wiki/pais/paises/guerras/)).

Cada país pode ter até **20 inimigos**.

### Fazer as pazes

```text
/pais relation enemy remove <país>
```

Isso manda uma **proposta de neutralidade**. Se o outro país aceitar, vocês voltam a ser neutros.

Isso muda só a relação: não acaba uma guerra que já foi declarada. Para isso, os dois países precisam aceitar a paz com `/paz <país>` (veja [Guerras](/wiki/pais/paises/guerras/#a-paz)).


## Resumo dos comandos

| Comando | O que faz |
|---|---|
| `/pais relation ally add <país>` | Pede aliança. O outro país precisa aceitar |
| `/pais relation ally remove <país>` | Desfaz a aliança |
| `/pais relation enemy add <país>` | Marca um país como inimigo, na hora |
| `/pais relation enemy remove <país>` | Propõe paz a um inimigo. O outro país precisa aceitar |

## Sem nações

Em outros servidores, vários países podem se juntar numa **nação**, com uma capital. No GeoAnarchy, as nações estão **desligadas**: cada país é independente. Para agir junto com outros países, façam alianças.
