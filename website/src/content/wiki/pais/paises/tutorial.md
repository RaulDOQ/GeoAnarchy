---
title: "Tutorial: o seu primeiro país"
summary: Passo a passo, com os comandos. Fundar, guardar dinheiro no banco, anexar território, chamar membros, subir de nível, fazer alianças e declarar guerra.
order: 1
---

Este tutorial vai do zero até um país funcionando. O exemplo é o **Pedro**, que quer fundar **Portugal** em Lisboa.

O que está entre `< >` você troca pelo que quiser. Não digite os sinais. Quase tudo também está no menu: digite **`/pais`** e clique.

## Antes de começar

- **Junte {{pais.fundar}}.** É o preço para fundar um país. Para ganhar dinheiro, veja [Vender ao mercado](/wiki/economia/vender/). Guarde também um pouco para o banco do país: é dele que saem as chunks novas e a manutenção.
- **Vá até o lugar.** O mapa é a Terra e não existe teleporte, então vá até a região onde quer o país. O [mapa ao vivo](https://mapa.geoanarchy.net/) mostra, na camada **Países**, onde já tem país.
- **Veja se o lugar está livre.** `/pais mapa` abre um mapa das chunks em volta de você: preto é terra livre.
- **Vincule o Discord** com `/vincular`. Assim você fica sabendo na hora se alguém declarar guerra ao seu país (veja [Discord e o bot](/wiki/geral/discord/)).

## 1. Fundar o país

Fique na chunk que vai ser a capital e digite:

```
/pais criar Portugal
```

- Custa **{{pais.fundar}}**, tirados do seu dinheiro.
- A chunk onde você está vira a **primeira chunk** do país e a **capital**.
- Você vira o **líder**. Todo país nasce como **Monarquia**, então o Pedro vira **Rei** de Portugal (veja [Governos e revoluções](/wiki/pais/paises/governo/)).
- O jogo pergunta a **cor** do país: ela pinta as bordas, o mapa e o nome. Para mudar depois: `/pais cor <cor>`.
- O nome tem de {{pais.nomeMin}} a {{pais.nomeMax}} letras e pode ter cores e degradê (as cores não contam).
- Nos primeiros **{{pais.semManutencaoDias}} dias**, o país não paga manutenção. Nos primeiros **{{guerra.idadeDias}} dias**, ninguém declara guerra a ele, e ele também não declara. Use esse tempo para se organizar.

## 2. Ver as bordas

As bordas aparecem sozinhas, para todo mundo: no Java, uma parede listrada e transparente na cor do país, para quem está perto; no Bedrock, uma linha de partículas. Ao entrar num país, o nome dele aparece em cima da barra de itens. Veja [Bordas e mapas](/wiki/pais/paises/bordas-e-mapas/).

## 3. Guardar dinheiro no banco

Quase tudo do país é pago pelo **banco do país**, não pelo seu bolso: as chunks, a manutenção e os níveis. **O banco começa vazio**: os {{pais.fundar}} da fundação não ficam nele.

```
/pais depositar 5000
/pais banco
/pais sacar 1000
```

- `depositar` guarda o seu dinheiro no banco, `/pais banco` mostra quanto tem e por quantos dias ele paga a manutenção, e `sacar` saca.
- Os atalhos fazem o mesmo: `/depositar 5000`, `/banco` e `/sacar 1000`. `/pais depositar tudo` deposita tudo o que você tem.
- Todo membro pode depositar. Sacar, só o líder e quem ele deixar.

## 4. Anexar território

Cada chunk nova custa **{{pais.chunk}}**, pagos do banco do país. Ela precisa encostar no território por um dos lados (as quinas não contam).

| Comando | O que faz |
|---|---|
| `/pais anexar` | Anexa a chunk onde você está |
| `/pais anexar auto` | Anexa cada chunk livre em que você entra enquanto anda. Digite de novo para parar |
| `/pais abandonar` | Devolve a chunk onde você está ao mundo (sem devolver o dinheiro) |

Dá para pular o `/pais`: `/anexar` e `/anexar auto` fazem o mesmo.

> **Exemplo:** o Pedro deposita ₲ 2.000 e digita `/pais anexar auto`. Ele anda em volta de Lisboa, e cada chunk em que entra vira de Portugal. Depois de 20 chunks ({{pais.chunk * 20}}), o banco acaba e o modo automático desliga sozinho, dizendo o motivo.

Antes de anexar muito, lembre que **cada chunk custa {{pais.manutencao}} por dia** de manutenção, cobrados do banco todo dia às {{pais.manutencaoHora}}. Com 21 chunks, são {{pais.manutencao * 21}} por dia. Veja [Território e manutenção](/wiki/pais/paises/territorio/).

## 5. Chamar membros

Primeiro, ponha o país na lista dos **Países recrutando**:

```
/pais recrutar Procuramos fazendeiros e construtores!
```

Quem não tem país vê Portugal no `/recrutando` (ou no botão **Países recrutando** do `/pais`) e pede para entrar. O pedido chega para você com **[Aceitar]** e **[Recusar]**. Veja [Países recrutando](/wiki/paises/recrutamento/).

Para convidar alguém direto:

```
/pais convidar Maria
```

A Maria recebe o convite no chat e clica em **[Aceitar]**, ou digita `/pais aceitar Portugal`. O convite vale 24 horas.

| Comando | O que faz |
|---|---|
| `/pais convidar <jogador>` | Convida um jogador (ou só `/convidar <jogador>`) |
| `/pais pedidos` | Mostra quem pediu para entrar |
| `/pais entrada aberta` | Deixa qualquer um entrar com `/pais entrar Portugal`, sem convite |
| `/pais expulsar <jogador>` | Tira um jogador do país (ou só `/expulsar <jogador>`) |
| `/pais cargo <jogador> <cargo>` | Dá um cargo, como `/pais cargo Maria ministro` |

Os cargos e o que cada um pode fazer estão em [Como um país funciona](/wiki/pais/paises/como-funciona/).

## 6. Subir de nível

```
/pais nivel
```

Mostra o próximo nível, o preço, o que falta e o que ele dá. Quando tudo estiver pronto, `/pais nivel subir` (ou o botão no menu). O dinheiro sai do banco, e só o líder sobe o nível.

O nível 2 (Território) custa **{{niveis.2.custo}}**, pede **{{niveis.2.membrosPedidos}} membros** e 4 chunks, e aumenta o limite para {{niveis.2.chunks}} chunks e {{niveis.2.membros}} membros. A tabela completa está em [Fundar e evoluir](/wiki/pais/paises/fundar-e-evoluir/).

## 7. Alianças

```
/alianca criar Pacto Ibérico
/alianca convidar Espanha
```

Países da mesma aliança nunca lutam entre si, podem entrar juntos nas guerras e têm um chat só deles. Veja [Alianças e garantias](/wiki/pais/paises/diplomacia/).

## 8. Declarar guerra

Para declarar guerra contra a França, o Pedro precisa de tudo isto:

- os dois países terem pelo menos **{{guerra.idadeDias}} dias** de fundados;
- ter pelo menos **{{guerra.bancoMinimo}}** no banco de Portugal (nada é cobrado);
- a França ter **{{guerra.minOnline}} membros online** naquela hora, e não estar se defendendo de outra guerra.

Aí ele digita:

```
/pais guerra declarar França
```

A guerra começa **1 hora** depois e acaba sozinha em **{{guerra.horas}} horas**. Cada lado toma chunks do outro com a **bandeira de guerra** (1 graveto + 1 bloco de ferro). Quem perde {{guerra.capitulacaoTerritorio}} do território **capitula** e paga. Tudo isso está em [Guerras](/wiki/pais/paises/guerras/).

## 9. A economia do país

Com o país pronto, os membros podem pedir **lojinhas** nas terras dele, e você escolhe o **imposto** delas, que vai para o banco. Você também pode cobrar um imposto diário dos membros e vender ou alugar **lotes**. Veja [Lojinhas no país](/wiki/pais/economia/lojinhas-do-pais/) e [Lotes, áreas e colônias](/wiki/pais/paises/lotes-areas-colonias/).

## Resumo dos comandos

| Comando | O que faz |
|---|---|
| `/pais` | Abre o menu do seu país |
| `/pais ajuda` | Lista os comandos de país |
| `/pais criar <nome>` | Funda um país ({{pais.fundar}}) |
| `/pais mapa` | Mapa das chunks em volta |
| `/depositar <valor>` | Guarda dinheiro no banco do país |
| `/banco` | Mostra o banco do país |
| `/pais anexar` | Anexa a chunk onde você está ({{pais.chunk}}) |
| `/pais convidar <jogador>` | Convida um jogador |
| `/pais recrutar <mensagem>` | Põe o país na lista dos Países recrutando |
| `/pais nivel` | Mostra o próximo nível |
| `/alianca` | Abre a página da aliança |
| `/pais guerra declarar <país>` | Declara guerra |

Todos os comandos do servidor, por assunto, estão em [Comandos](/wiki/geral/comandos/) e no jogo com `/comandos`.
