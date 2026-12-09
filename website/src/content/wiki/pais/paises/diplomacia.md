---
title: Diplomacia
summary: Como criar uma aliança, os tipos Liderada e Democrática, a defesa mútua e o ataque conjunto, o chat da aliança, as garantias a países menores, os pactos de não agressão, os ultimatos e como dar uma chunk a um aliado.
order: 7
---

## Alianças

Uma aliança junta países: eles **nunca lutam entre si**, podem entrar juntos nas guerras, conversam no chat da aliança e podem dar chunks uns aos outros. `/alianca` abre a página da aliança (no menu: Governo, Aliança).

```text
/alianca criar <nome>
```

- Só o líder do país cria; nada é cobrado. O nome segue as regras do nome de um país (pode ter degradê).
- Um país é de **uma aliança só**, e uma aliança não tem limite de países.
- A aliança nasce **Liderada** pelo país que a criou, na cor dele, com a **defesa mútua ligada** e o **ataque conjunto desligado**.

### Os dois tipos

- **Liderada:** o país que lidera convida e expulsa países (nunca durante uma guerra de um membro) e muda o nome (`/alianca nome`) e a cor (`/alianca cor`) na hora.
- **Democrática:** convidar, expulsar, o nome e a cor vão para **votação**. Cada país vota uma vez, pelo líder, e passa com mais da metade dos países. A votação dura 24 horas.

### As regras

- **Defesa mútua** (ligada): quando um país da aliança recebe uma guerra, os outros entram defendendo.
- **Ataque conjunto** (ligado): quando um país da aliança declara guerra, os outros entram atacando.

Mudar o tipo ou uma regra (`/alianca regras tipo`, `defesa` ou `ataque`) abre uma votação que precisa do **sim de todos** os países. Sozinho na aliança, o país muda na hora.

### Comandos

| Comando | O que faz |
|---|---|
| `/alianca` | Abre a página da aliança |
| `/alianca criar <nome>` | Cria uma aliança |
| `/alianca convidar <país>` | Convida um país. O líder dele responde com **[Aceitar]** ou **[Recusar]** (vale 24 horas) |
| `/alianca aceitar <aliança>` | Aceita um convite |
| `/alianca expulsar <país>` | Expulsa um país |
| `/alianca votar <número> sim` ou `nao` | Vota numa votação aberta |
| `/alianca sair` | Sai em 24 horas (nunca durante uma guerra do país). `/alianca sair cancelar` desiste |
| `/alianca chat <mensagem>` | Fala com todos os países da aliança. `/alianca chat` sozinho liga e desliga |
| `/alianca info [aliança]` | Mostra a aliança no chat |

Quando o país que lidera sai, o mais antigo passa a liderar. A aliança acaba quando o último país sai. Um país em guerra com um membro não entra.

> **Exemplo:** o Pedro, Rei de Portugal, digita `/alianca criar Pacto Ibérico` e `/alianca convidar Espanha`. A Ana, líder da Espanha, clica em **[Aceitar]**. Com a defesa mútua ligada, se a França declarar guerra à Espanha, Portugal entra na hora do lado da Espanha.

## Garantias

Uma garantia protege um país, normalmente menor, sem uma aliança.

```text
/pais garantir <país>
```

- O líder oferece a garantia; o líder do outro país responde com **[Aceitar]** ou **[Recusar]** (vale 24 horas).
- Quando alguém declara guerra ao país garantido, quem garante **entra na hora** como defensor (nunca contra um país da própria aliança).
- Quem garante não declara guerra ao país garantido.
- A garantia vai só num sentido, e não há limite: um país pode garantir vários e ser garantido por vários.
- `/pais garantir cancelar <país>`: qualquer um dos dois líderes acaba com a garantia, nunca durante uma guerra do país garantido.
- O cartão do país garantido mostra "Garantido por: Portugal".

## Pactos de não agressão

```text
/pais pacto <país> <dias>
```

- O líder propõe um pacto de **7, 14 ou 30 dias**; o líder do outro país responde com **[Aceitar]** ou **[Recusar]** (vale 24 horas, ou `/pais pacto aceitar <país>` e `recusar`). Nada é cobrado. Não dá entre dois países em guerra.
- O servidor inteiro fica sabendo do pacto. O cartão e o `/pais info` dos dois países mostram "Pacto de não agressão com: Coreia por mais 6 dias"; `/pais pacto` mostra os pactos do seu país.
- O pacto acaba sozinho no fim do prazo, e os dois líderes são avisados. Não dá para cancelar antes.
- Enquanto ele dura, nenhum dos dois entra em uma guerra contra o outro (pela aliança, pela garantia ou com `/pais guerra apoiar`), e o líder fica sabendo.
- **Trair o pacto** é declarar guerra ao outro país enquanto ele dura. `/pais guerra declarar <país>` pergunta antes; confirmando, valem as regras de sempre da declaração e, além delas, o banco de quem trai paga **₲ 20.000** ao país traído na hora. Sem esse dinheiro no banco, a guerra não é declarada. O pacto acaba, e o servidor inteiro fica sabendo: "O Japão traiu o pacto de não agressão com a Coreia e pagou ₲ 20.000 à Coreia."

## Ultimatos

```text
/pais ultimato <país> <horas> <exigência>
```

- O líder exige algo de outro país, com um prazo de **1 a 48 horas**. A exigência tem até 100 letras. Nada é cobrado. O servidor inteiro fica sabendo: "O Japão deu um ultimato à Coreia: "Devolva a ilha". Prazo: 24 horas. Recusado ou sem resposta, é guerra."
- O líder do outro país responde com **[Aceitar]** ou **[Recusar]** (ou `/pais ultimato aceitar <país>` e `recusar`). O aviso chega também quando ele entra no jogo, e `/pais ultimato` mostra os ultimatos abertos do país.
- **Aceito**, o ultimato acaba sem guerra. O que foi exigido os dois países combinam entre si: o servidor não cobra nada.
- **Recusado, ou sem resposta no prazo**, a guerra de quem mandou é declarada na hora, com as regras de sempre (veja [Declarar](/wiki/pais/paises/guerras/#declarar)). Se uma regra impede, não há guerra, o ultimato acaba e o líder de quem mandou fica sabendo o motivo.
- Um ultimato aberto por vez entre os mesmos dois países. Não dá para mandar ao próprio país, a um país da mesma aliança, a um país que o seu garante, a um país do pacto nem a um país com quem já está em guerra.

## Dar uma chunk a um aliado

```text
/pais transferir <país>
```

O líder dá a chunk onde está a um país da **mesma aliança**; o líder dele responde com **[Aceitar]** ou **[Recusar]** (vale 24 horas). Nada é cobrado.

- A chunk precisa encostar, por um lado, no território de quem recebe, e quem recebe precisa ter espaço no limite de chunks do nível.
- Nunca a capital, nunca uma chunk de lote, nunca uma chunk que dividiria o território em dois (comece pelas pontas), nunca durante uma guerra de um dos dois países.
