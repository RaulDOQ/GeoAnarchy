---
title: Como entrar
summary: O endereço do servidor no Java e no Bedrock, as versões aceitas, a senha, o pacote de recursos e quantas contas cada conexão pode ter.
order: 1
---

## O endereço

| | Endereço | Porta |
|---|---|---|
| **Java Edition** | `jogar.geoanarchy.net` | não precisa |
| **Bedrock Edition** (celular, tablet, Windows) | `jogar.geoanarchy.net` | `10109` |

No Java, o servidor roda a versão **1.21.11**, e só entra quem joga na **1.21.11 ou numa versão mais nova**. Quem tenta entrar com uma versão mais antiga recebe uma mensagem pedindo para trocar a versão no launcher.

Quem joga no celular, no tablet ou no Minecraft do Windows usa o Bedrock. O que muda para eles está em [Jogar no Bedrock](/wiki/geral/bedrock/).

## A primeira vez

1. **Aceite o pacote de recursos.** O jogo pergunta enquanto conecta. É ele que mostra a lista de jogadores, o painel da direita, os menus desenhados, as skins dos itens e os [veleiros](/wiki/itens/veleiros/) em 3D. Ele só baixa uma vez.
2. **Crie uma senha.** Na primeira entrada, digite `/register <senha> <senha>` (a mesma senha duas vezes). A senha precisa ter de **8 a 64** caracteres, e senhas fáceis demais, como `12345678`, são recusadas.
3. **Entre com a senha.** Das próximas vezes, digite `/login <senha>`. O servidor não lembra de você: a senha é pedida em toda entrada.
4. **Escolha o seu continente.** Logo depois do login, abre um mapa para você escolher onde começar. Tudo sobre isso está em [A primeira entrada](/wiki/geral/primeira-entrada/).

> **Atenção:** você tem **{{login.segundos}} segundos** para digitar o `/register` ou o `/login`. Depois disso, o jogo te desconecta e você precisa entrar de novo.

> **Apareceu "Invalid session" (sessão inválida)?** O seu nick é de uma conta original de outra pessoa: entre com outro nick.

### Quem não precisa de senha

- **Conta original do Java** (comprada): você entra direto, sem `/register` nem `/login`.
- **Bedrock**: você entra direto com a sua conta da Microsoft (Xbox).

### O pacote de recursos é obrigatório

No Java, quem **recusa** o pacote do GeoAnarchy é desconectado. Se recusou sem querer, entre de novo e aceite. Se o pacote só falhar ao baixar (internet ruim), você entra mesmo assim, e a lista de jogadores e o painel aparecem em texto simples.

## A sua senha

| Comando | O que faz |
|---|---|
| `/register <senha> <senha>` | Cria a senha na primeira entrada |
| `/login <senha>` | Entra com a senha |
| `/changepassword <senha antiga> <senha nova>` | Troca a senha |

- **Errou a senha 10 vezes?** A sua conexão fica bloqueada por **30 minutos**.
- **Esqueceu a senha?** Não dá para recuperar sozinho. Fale com a equipe no [Discord](/wiki/geral/discord/), pelo nick da conta.
- **Não use a mesma senha** de outros jogos ou do seu e-mail.

## O seu nick

O nick precisa ter de **3 a 17** caracteres: letras sem acento, números e `_`. No Bedrock, o nick aparece com um ponto na frente: `.SeuNome`. Use esse nome com o ponto quando alguém precisar do seu nick (numa compra na [Loja](/loja/), por exemplo).

## Contas por conexão

Cada conexão de internet pode criar até **{{contas.porConexao}} contas**, e até **{{contas.porConexao}} pessoas** da mesma conexão podem jogar ao mesmo tempo. Irmãos ou amigos na mesma casa podem jogar juntos, cada um com a sua conta.

> **Atenção:** é **uma conta por pessoa**. Ter mais de uma conta é proibido. Veja as [Regras](/wiki/geral/regras/).
