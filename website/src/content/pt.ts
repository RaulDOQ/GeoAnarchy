// Every text on the site, in Brazilian Portuguese. Pages read from here, so the wording
// can change (or another language can be added) without touching the layout.
import { site } from '../config/site';
import { fato, fatos } from '../scripts/fatos';

const n = (value: number) => value.toLocaleString('pt-BR');
const w = site.world;

export const pt = {
  meta: {
    title: 'GeoAnarchy | Geopolítica sem regras',
    description:
      'Um servidor de Minecraft brasileiro que se passa no mapa real da Terra. Crie seu país, forme alianças, declare guerras, conquiste territórios. No GeoAnarchy, quem controla são os jogadores.',
  },

  common: {
    skip: 'Pular para o conteúdo',
    devBanner: 'Prévia do site, ainda em desenvolvimento.',
    navLabel: 'Seções',
    menu: 'Menu',
    // The header tabs: one per page.
    nav: [
      { id: 'home', label: 'Início', href: '/' },
      { id: 'about', label: 'Sobre nós', href: '/sobre/' },
      { id: 'countries', label: 'Países', href: '/paises/' },
      { id: 'updates', label: 'Novidades', href: '/atualizacoes/' },
      { id: 'store', label: 'Loja', href: '/loja/' },
      { id: 'wiki', label: 'GeoWiki', href: '/wiki/' },
    ],
    soon: 'Em breve',
    discord: 'Discord',
    play: 'Jogar',
    copy: 'Copiar',
    copied: 'Copiado',
    copiedToast: 'Endereço copiado: {value}',
    copyFailedToast: 'Não deu para copiar. O endereço é {value}',
  },

  hero: {
    announceTag: 'Ao vivo',
    announce: 'Veja o mapa em tempo real',
    facts: ['Minecraft survival', 'Java e Bedrock', `Terra em escala ${w.scale}`],
    title: ['Geopolítica', 'Sem regras'],
    lead: 'Um servidor de Minecraft brasileiro que se passa no mapa real da Terra. Crie seu país, forme alianças, declare guerras, conquiste territórios. No GeoAnarchy, quem controla são os jogadores.',
    ctaCopy: 'Copiar IP',
    ctaMap: 'Abrir o mapa',
    next: 'O mapa',
    // Under the hero once there is an update: a link to it on /atualizacoes/.
    latestUpdate: 'Última atualização:',
  },

  liveMap: {
    label: 'Mapa ao vivo do servidor GeoAnarchy. Use + e − para dar zoom e as setas para mover.',
    caption: 'Ao vivo: este é o mapa real do servidor',
    // Shown instead of the caption while the live map is down; {time} is when the
    // picture was taken.
    snapshotCaption: 'Mapa ao vivo fora do ar · imagem das {time}',
    offlineCaption: 'Mapa ao vivo fora do ar',
    // Shown while a visitor is zoomed in and the card shows the site's saved copy of
    // the map instead of Dynmap's page (only when the map's tiles could not be used).
    zoomedCaption: 'Ampliado: cópia do mapa guardada pelo site',
    loading: 'Carregando o mapa…',
    offline: 'O mapa está fora do ar no momento.',
    activate: 'Clique para explorar',
    hint: 'Role para dar zoom, arraste para mover',
    touchHint: 'Use dois dedos para dar zoom e mover',
  },

  anarchy: {
    chapter: 'Anarquia',
    title: ['Uma verdadeira', 'anarquia política'],
    countries: 'Ver os países do servidor',
    lead: `Um país pode declarar guerra a outro: basta os dois países terem ${fato('guerra.idadeDias')} dias de fundados e o atacado ter ${fato('guerra.minOnline')} membros online. Cada país pode ter o nome que quiser, onde quiser, ter suas próprias leis e filosofias. O servidor não impõe nenhuma regra de roleplay.`,
    paths: [
      {
        question: 'Quer um país focado em guerra e caos?',
        answer: 'No GeoAnarchy você pode.',
      },
      {
        question: 'Quer estabelecer ordem e paz no servidor inteiro, criando instituições e unindo países?',
        answer: 'No GeoAnarchy tudo isso é possível e permitido.',
      },
    ],
  },

  world: {
    chapter: 'O mapa',
    title: ['Baseado no', 'mundo real'],
    lead: 'O mundo do servidor é uma réplica do mundo real: continentes, terreno, mares e biomas. Cada bloco no servidor representa aproximadamente 1 km.',
    open: 'Abrir o mapa ao vivo',
    figureLabel: 'Mapa-múndi desenhado em blocos, com os limites do mundo do servidor em coordenadas do jogo.',
    sheet: `Terra · ${w.scale}`,
    origin: 'X 0 · Z 0',
    axisX: [n(w.minX), n(w.minX / 2), '0', n((w.maxX + 1) / 2), n(w.maxX)],
    axisZ: [n(w.minZ), '0', n(w.maxZ)],
    facts: [
      { value: `${n(w.width)} × ${n(w.depth)}`, label: 'blocos de leste a oeste e de norte a sul' },
      { value: '1 bloco ≈ 1 km', label: `escala ${w.scale}` },
      { value: n(w.chunks), label: 'chunks jogáveis' },
    ],
  },

  realism: {
    chapter: 'Realismo',
    title: ['Um servidor', 'realista'],
    lead: 'No nosso servidor, a fundação inteira é o próprio mapa e os jogadores.',
    points: [
      {
        label: 'Economia',
        body: 'No GeoAnarchy, o comércio é dos jogadores: o servidor só compra itens comuns e vende os do Nether e do End. O resto se compra de outros jogadores, nas lojinhas.',
      },
      {
        label: 'Viagem',
        body: 'No GeoAnarchy, também não temos nenhum comando de teleporte. Precisa atacar um país longe? Precisará organizar a logística de uma longa viagem, passando por desertos, mares, montanhas e mais.',
      },
    ],
    route: {
      label: 'Uma viagem longa no mapa: do seu país até o alvo, cruzando mar, deserto e montanhas.',
      from: 'Seu país',
      to: 'Alvo',
      sea: 'Mar',
      desert: 'Deserto',
      mountains: 'Montanhas',
    },
    commandsLabel: 'Não existe aqui',
    commands: ['/tpa', '/home', '/warp'],
  },

  vanilla: {
    chapter: 'Vanilla',
    title: ['Servidor sem', '“Modern slop”'],
    lead: 'No GeoAnarchy, a experiência é vanilla: o Minecraft que você já conhece.',
    // The things other servers add and this one does not, shown crossed out.
    goneLabel: 'Não existe aqui',
    gone: ['Tanques', 'Aviões', 'Armas de fogo'],
    goneNote: 'Coisas assim estragam a experiência do Minecraft, então ficam de fora.',
    points: [
      {
        label: 'Vanilla',
        body: 'A jogabilidade é a que você já está acostumado. Quem conhece o Minecraft já sabe jogar aqui.',
      },
      {
        label: 'Plugins',
        body: 'Usamos alguns plugins que melhoram a jogabilidade e acrescentam novidades, mas nada que fuja muito do que você já conhece.',
      },
    ],
  },

  join: {
    chapter: 'Como entrar',
    title: ['Quer participar?'],
    lead: 'O mesmo mundo para quem joga no Java Edition ou no Bedrock Edition. Copie o endereço e conecte.',
    java: {
      name: 'Java Edition',
      note: `Versão ${site.java.minVersion} ou mais nova · recomendada ${site.java.serverVersion}`,
      addressLabel: 'Endereço do servidor',
      steps: ['Abra o Minecraft e vá em Multijogador', 'Clique em Adicionar servidor', 'Cole o endereço e entre'],
    },
    bedrock: {
      name: 'Bedrock Edition',
      note: 'Celular, tablet e Windows',
      addressLabel: 'Endereço do servidor',
      portLabel: 'Porta',
      steps: ['Abra o Minecraft e vá em Jogar, depois Servidores', 'Clique em Adicionar servidor', 'Preencha o endereço e a porta e entre'],
    },
  },

  faq: {
    chapter: 'Dúvidas',
    title: ['Perguntas'],
    lead: 'Não achou a resposta?',
    more: 'Pergunte no Discord',
    items: [
      {
        q: 'O que é o GeoAnarchy?',
        a: 'É um servidor de Minecraft brasileiro que se passa no mapa real da Terra. Os jogadores criam países, formam alianças, declaram guerras e conquistam territórios.',
      },
      {
        q: 'Preciso de permissão para declarar guerra?',
        a: `Não. Um país pode declarar guerra a outro (basta os dois países terem ${fato('guerra.idadeDias')} dias de fundados e o atacado ter ${fato('guerra.minOnline')} membros online), e o servidor não impõe nenhuma regra de roleplay.`,
      },
      {
        q: 'Tem teleporte ou loja do servidor?',
        a: 'Não existe nenhum comando de teleporte. O servidor compra itens comuns e só vende os do Nether e do End, que estão fechados. O resto se compra de outros jogadores, nas lojinhas.',
      },
      {
        q: 'Dá para jogar no celular?',
        a: `Sim. Além do Java Edition, o servidor aceita o Bedrock Edition pelo endereço ${site.bedrock.address}, porta ${site.bedrock.port}.`,
      },
      {
        q: 'Qual é o tamanho do mapa?',
        a: `O mundo tem ${n(w.width)} por ${n(w.depth)} blocos, e cada bloco representa aproximadamente 1 km do mundo real.`,
      },
      {
        q: 'O mapa do site é mesmo ao vivo?',
        a: `Sim. Ele vem direto do servidor e mostra o mundo como está agora. Você também pode abri-lo em tela cheia em ${site.map.host}.`,
      },
    ],
  },

  closing: {
    title: ['A Terra está em jogo', 'Qual país é o seu?'],
    note: 'Servidor brasileiro · Survival · Mapa da Terra',
  },

  // "Sobre nós". The three ideas repeat the home page's own words; then the server's story,
  // told by its founders (Astrum and Drew), from 2024 to its return in 2026.
  about: {
    meta: {
      title: 'Sobre nós | GeoAnarchy',
      description: 'A história do GeoAnarchy: um servidor de geopolítica sem regras no mapa real da Terra, criado em 2024 por Astrum e Drew e de volta em 2026.',
    },
    chapter: 'Sobre nós',
    title: ['Quem controla', 'são os jogadores'],
    lead: 'O GeoAnarchy é um servidor de Minecraft brasileiro que se passa no mapa real da Terra. Crie seu país, forme alianças, declare guerras, conquiste territórios.',
    pillars: [
      {
        title: 'Baseado no mundo real',
        body: 'O mundo do servidor é uma réplica do mundo real: continentes, terreno, mares e biomas. Cada bloco representa aproximadamente 1 km.',
        href: '/#mapa',
      },
      {
        title: 'Uma verdadeira anarquia política',
        body: `Um país pode declarar guerra a outro: basta os dois países terem ${fato('guerra.idadeDias')} dias de fundados e o atacado ter ${fato('guerra.minOnline')} membros online. Cada país pode ter o nome que quiser, onde quiser, ter suas próprias leis e filosofias.`,
        href: '/#anarquia',
      },
      {
        title: 'Um servidor realista',
        body: 'O comércio é feito pelos jogadores, nas lojinhas dos países, e não temos nenhum comando de teleporte.',
        href: '/#realismo',
      },
    ],
    more: 'Ver na página inicial',
    story: {
      chapter: 'Nossa história',
      title: 'De onde veio o GeoAnarchy',
      founders: 'Fundado por Astrum e Drew',
      // The numbers from the first GeoAnarchy, shown above the story.
      stats: [
        { value: '2024', label: 'O ano em que tudo começou' },
        { value: '150', label: 'Jogadores online ao mesmo tempo' },
        { value: '1.500+', label: 'Membros no Discord (em 2024)' },
      ],
      // Each part of the story: a year (or a short tag), a title and its paragraphs.
      parts: [
        {
          tag: '2024',
          title: 'Um servidor sem regras',
          body: [
            'O GeoAnarchy foi fundado em 2024 por nós dois, Astrum e Drew. A gente gostava de política, economia, países e Minecraft, mas todo servidor de geopolítica era a mesma coisa: regras de roleplay para seguir, tanques, armas e aviões para aprender a usar, e um PvP totalmente diferente do jogo. Ainda havia vários níveis de burocracia, quando a gente só queria entrar, criar o nosso país e atacar os outros.',
            'E nada daquilo parecia realista. No mundo real, o que impede um país de atacar outro são as consequências impostas pelos outros países, e não uma força divina, que nesses servidores eram o próprio servidor e as suas regras.',
            'Então decidimos criar o nosso próprio servidor, fugindo de tudo isso: um servidor de geopolítica sem regras, onde cada parte da estrutura é controlada pelos jogadores, igual no mundo real.',
          ],
        },
        {
          tag: 'A ideia',
          title: 'A base é o mundo real',
          body: [
            'Antigamente, o mundo era desorganizado. Países atacavam outros sem motivo, e piratas viviam de atacar quem encontravam e roubar tudo, só porque queriam. Hoje só existe “paz” porque vários países se uniram e criaram instituições.',
            'Essas instituições não são uma lei definitiva. Quando um país ataca outro sem motivo, ele não é banido da existência: os outros países se juntam contra ele, e ele sofre as consequências, inclusive econômicas.',
            'O mesmo pode acontecer no GeoAnarchy. Países que buscam paz podem se unir para se defender de piratas, terroristas e ataques sem motivo. Mas se alguém quiser atacar um país sem motivo, o servidor nunca vai impedir. Quem impede são os próprios jogadores.',
          ],
        },
        {
          tag: '2024',
          title: 'O crescimento',
          body: [
            'Por um bom tempo, o servidor teve uma base estável de jogadores e não parou de crescer. Chegamos a 150 jogadores online ao mesmo tempo e a mais de 1.500 membros no Discord.',
          ],
        },
        {
          tag: '2025',
          title: 'O fim',
          body: [
            'No início de 2025, decidimos fechar o servidor, por vários motivos. A escola tomava o nosso tempo, e o servidor não rendia o suficiente para se manter: só para ficar no ar, gastávamos mais de 200 reais por mês, sem contar a divulgação e as melhorias.',
            'Sem tempo e sem dinheiro, o servidor foi caindo aos poucos, até ficar com uma média de 15 jogadores online. Então decidimos encerrar.',
          ],
        },
        {
          tag: '2025',
          title: 'Outro servidor',
          body: [
            'Logo depois de fechar, vendemos o servidor para novos donos. Ele reabriu com outro nome e outras ideias: era focado em roleplay e queria adicionar coisas como tanques e armas.',
            'Depois de alguns meses, esse servidor morreu de vez, e nunca mais conseguimos trazer de volta o servidor que tínhamos construído.',
          ],
        },
        {
          tag: '2026',
          title: 'A volta',
          body: [
            'Em 2026, com a escola terminada, temos muito mais tempo para melhorar o servidor, administrar e investir nele. Por isso decidimos trazer o GeoAnarchy de volta, com a mesma ideia de sempre e com uma gameplay e uma qualidade muito melhores.',
          ],
        },
      ],
    },
  },

  // "Loja". Nothing is on sale yet, so the page only says so.
  // "Loja". The plans and prices are in src/config/store.ts; this is the text around them.
  store: {
    meta: {
      title: 'Loja | GeoAnarchy',
      description: 'Ajude o GeoAnarchy a continuar e crescer: a meta mensal do servidor, os planos Geo+, Geo Ultra e Geo Ultra+ e as tags.',
    },
    chapter: 'Loja',
    title: ['Ajude o servidor', 'a continuar e crescer'],
    lead: 'Cada plano ajuda a pagar os custos do servidor. Pague por mês, a cada 3 meses ou a cada 6 meses: quanto mais meses, menor o preço.',
    // The monthly goal (the amounts are in src/config/store.ts). {goal} is the goal,
    // {left} what is still missing, {over} what came in beyond it.
    goal: {
      label: 'Meta mensal',
      of: 'de {goal}',
      left: 'Faltam {left} para completar a meta',
      reached: 'Meta do mês completa',
      over: '{over} acima da meta',
      about: 'A meta é o que precisamos por mês para manter o servidor no ar.',
      beyond: 'Se a arrecadação passar da meta, todo o valor a mais será investido de volta no servidor: mais recursos, mais jogadores e mais novidades.',
    },
    // The switch over the plans: how often to pay. One name per period in
    // src/config/store.ts, in the same order.
    periodLabel: 'Forma de pagamento',
    periods: ['Mensal', '3 meses', '6 meses'],
    perMonth: 'por mês',
    // Under the price. {total} is what is charged each time, {months} how many months
    // that pays for, {full} the same months without the discount.
    billedMonthly: 'Cobrado todo mês',
    billed: '{total} a cada {months} meses',
    instead: 'em vez de {full}',
    // What each plan gives, by the plan's id in src/config/store.ts: one line of text
    // per benefit. While a list is empty the card says that the benefits come later.
    // The card shows the first four, so the strongest go first; "Ver todos os benefícios"
    // opens the buy window, which lists them all.
    benefitsLabel: 'Benefícios',
    benefitsSoon: 'Os benefícios deste plano serão anunciados em breve.',
    seeAll: 'Ver todos os benefícios',
    // A plan also gives everything the plans below it give, so a list starts by saying so.
    // {style|words} paints some words (src/pages/loja/index.astro, "Painted words"):
    // accent is the plan's own colour; geo-plus and geo-ultra are those plans' colours;
    // nome is a coloured-name gradient; xp is the colour of experience orbs; the skin
    // packs (silvestre, glacial, draconico, abissal, celestial, cristal) have their own colours.
    // Keep it to a few words per plan: the better the plan, the more colour it gets.
    benefits: {
      'geo-plus': [
        'Sentar, deitar e rastejar onde quiser (/sentar, /deitar, /rastejar)',
        'Brilho colorido em volta do personagem, com arco-íris (/brilho)',
        `{accent|Skins de itens}: até ${fato('vip.skins.geoPlus')} em uso, pacotes {silvestre|Natura} e {glacial|Glacial}`,
        `Tags no lugar da tag do plano: escolha entre ${fato('vip.tags.geoPlus')}, na cor que quiser`,
        `Mensagens de kill: escolha entre ${fato('vip.kills.geoPlus')}`,
      ],
      'geo-ultra': [
        'Tudo do {geo-plus|Geo+}',
        '{nome|Nome colorido}, com degradês e cores RGB (/nome)',
        '{accent|Partículas} em volta do personagem (/particulas)',
        `{accent|Skins de itens}: até ${fato('vip.skins.ultra')} em uso, mais os pacotes {draconico|Caos} e {abissal|Void}`,
        `Mensagens de kill: escolha entre ${fato('vip.kills.ultra')}`,
        `Mensagens de entrada coloridas: escolha entre ${fato('vip.entrada')}`,
        `Efeitos de morte: escolha entre ${fato('vip.efeitosMorte.ultra')}`,
        `Tags: escolha entre ${fato('vip.tags.ultra')}, com cor e negrito`,
      ],
      'geo-ultra-plus': [
        'Tudo do {geo-ultra|Geo Ultra}',
        `{xp|${fato('vip.xp')} a mais de XP}`,
        `{accent|Skins de itens}: até ${fato('vip.skins.ultraPlus')} em uso, mais os pacotes {celestial|Angelical} e {cristal|Cristal}`,
        `Uma vez por mês: {xp|${fato('vip.impulso')} a mais de XP} para o servidor inteiro, por ${fato('vip.impulsoMinutos')} minutos (/impulso)`,
        `{xp|${fato('vip.xpSkills')} a mais de XP} de habilidades`,
        'Nomes coloridos nos itens (/nomeitem)',
        'Mesa de trabalho em qualquer lugar, para craftar sem colocar uma (/craft)',
        'Bigorna em qualquer lugar, para consertar e renomear sem colocar uma (/anvil)',
        'Seu baú de ender em qualquer lugar, sem colocar um (/ec)',
        `Mensagens de kill coloridas: escolha entre ${fato('vip.kills.ultraPlus')}`,
        `Mensagens de morte coloridas: escolha entre ${fato('vip.mensagensMorte')}`,
        `Efeitos de kill: escolha entre ${fato('vip.efeitosKill')}, com raio, fogos de artifício e coroa. Efeitos de morte: escolha entre ${fato('vip.efeitosMorte.ultraPlus')}`,
        `Tags: escolha entre ${fato('vip.tags.ultraPlus')}, com {accent|degradês} e arco-íris`,
      ],
    } as Record<string, readonly string[]>,
    // The card under the goal: "not open yet" while nothing is on sale, then where to get
    // help with a purchase.
    status: {
      title: 'A loja ainda não está aberta',
      body: 'Avisaremos no Discord quando os planos e as tags estiverem à venda.',
    },
    help: {
      title: 'Ajuda com uma compra',
      body: 'Pagou e não recebeu? Fale com a gente no Discord, com o nick usado na compra.',
      payment: 'Pagamento por Pix, processado pela CentralCart.',
    },
    cta: 'Entrar no Discord',
    // The "Comprar" buttons and the window that opens from them (src/components/store/
    // BuyDialog.astro). {price} is a price, {months} a number of months, {nick} the
    // buyer's nick, {terms} the link to the store's terms.
    buy: {
      button: 'Comprar',
      total: 'Total',
      vip: 'Comprar por {price}',
      vipMonths: 'Comprar {months} meses por {price}',
      vipTitle: '{plan}, {period}',
      vipPeriods: ['1 mês', '3 meses', '6 meses'],
      skinTitle: '{option}: {pack}',
      tagTitle: 'Tag {tag}',
      close: 'Fechar',
      loading: 'Carregando…',
      item: 'Qual item?',
      itemMissing: 'Escolha o item.',
      nick: 'Seu nick no jogo',
      nickHint: 'A compra vai para quem tiver este nick. No Bedrock, com o ponto na frente: .Drew',
      nickInvalid: 'Use o nick exato do jogo: de 3 a 16 letras, números ou _ (no Bedrock, com o ponto na frente).',
      name: 'Nome completo',
      nameHint: 'De quem vai pagar o Pix.',
      nameInvalid: 'Escreva o nome completo, só com letras e espaços.',
      email: 'E-mail',
      emailHint: 'Para o recibo da compra.',
      emailInvalid: 'Confira o e-mail.',
      document: 'CPF',
      documentInvalid: 'Confira o CPF: 11 números.',
      coupon: 'Tenho um cupom',
      couponLabel: 'Cupom',
      terms: 'Li e aceito os {terms} da loja.',
      termsLink: 'termos e condições',
      termsMissing: 'Para continuar, aceite os termos.',
      pay: 'Gerar Pix',
      paying: 'Gerando o Pix…',
      notes: {
        vip: 'Se você já tem este plano, os dias se somam aos que faltam.',
        skin: 'A skin comprada é sua para sempre: se outra pessoa pegar o item, ela volta para você. Para aplicar: /vip, Skins, Skins compradas, com o item de netherite na mão.',
        tag: 'A tag comprada fica sua para sempre. Se você já tem esta tag para sempre, não precisa comprar de novo: veja em /vip, Tags.',
      } as Record<string, string>,
      pixTitle: 'Pague com Pix',
      pixSteps: [
        'Abra o app do seu banco e escolha pagar com Pix.',
        'Escaneie o QR code ou use o Pix copia e cola.',
        'Pronto: a confirmação aparece aqui.',
      ],
      pixCode: 'Pix copia e cola',
      pixCopy: 'Copiar código',
      pixCopied: 'Código Pix copiado',
      pixCopyFailed: 'Não deu para copiar: selecione o código e copie.',
      qrAlt: 'QR code do Pix',
      waiting: 'Aguardando o pagamento…',
      deliverTo: 'Entrega para {nick}',
      canClose: 'Pode fechar esta janela: assim que o pagamento for aprovado, você recebe no jogo.',
      doneTitle: 'Pagamento aprovado!',
      done: 'Entre no servidor com o nick {nick}: você recebe na hora. Se já estiver online, já chegou.',
      doneNoNick: 'Entre no servidor: você recebe na hora. Se já estiver online, já chegou.',
      failedTitle: 'O pagamento não foi concluído',
      failed: 'O Pix expirou ou foi cancelado, e nada foi cobrado. Dá para gerar outro.',
      retry: 'Tentar de novo',
      unavailable: 'Isto ainda não está à venda. Volte em breve.',
      error: 'Não deu para falar com a loja. Tente de novo em instantes.',
    },
    note: {
      title: 'E dentro do jogo?',
      body: 'No GeoAnarchy, o comércio de itens é dos jogadores, nas lojinhas dos países.',
    },
    // The category list at the side of every store page and its label, by the ids in src/config/store.ts.
    categoriesLabel: 'Categorias da loja',
    categories: {
      vip: 'VIP',
      skins: 'Skins',
      tags: 'Tags',
    } as Record<string, string>,
    // The Skins page (/loja/skins/). The packs and their prices are in src/config/store.ts.
    // {plan} is a plan's name, {count} a number of items.
    skins: {
      meta: {
        title: 'Skins | Loja | GeoAnarchy',
        description: 'As skins de itens do GeoAnarchy: os pacotes Natura, Glacial, Caos, Void, Angelical e Cristal, que vêm com os planos VIP e, em breve, à venda separados.',
        // Once skins can be bought (src/config/store.ts, checkout).
        descriptionOpen: 'As skins de itens do GeoAnarchy: os pacotes Natura, Glacial, Caos, Void, Angelical e Cristal, que vêm com os planos VIP ou podem ser comprados separados, por Pix.',
      },
      lead: 'Skins mudam a aparência das suas espadas, ferramentas e armaduras de netherite. Só o visual: o item continua igual em tudo o resto.',
      intro: {
        title: 'Seis pacotes, nove itens cada',
        body: [
          'Hoje as skins vêm com os planos: cada plano libera os seus pacotes e os dos planos abaixo dele.',
          'Em breve, as skins também poderão ser compradas separadas, de quatro jeitos:',
        ],
        // Once skins can be bought.
        bodyOpen: [
          'Cada plano libera os seus pacotes e os dos planos abaixo dele.',
          'As skins também podem ser compradas separadas, por Pix, de quatro jeitos:',
        ],
      },
      // The four ways to buy, by the ids in src/config/store.ts (skinOptions).
      options: {
        single: { name: 'Skin avulsa', about: 'A skin de um item, o que você escolher.' },
        tools: { name: 'Espada e ferramentas', about: 'Espada, picareta, machado, pá e enxada.' },
        armour: { name: 'Armadura', about: 'Capacete, peitoral, calça e botas.' },
        pack: { name: 'Pacote inteiro', about: 'Os nove itens do pacote.' },
      } as Record<string, { name: string; about: string }>,
      count: '{count} itens',
      countOne: '1 item',
      // What to know before buying, shown under the four ways.
      rulesLabel: 'Bom saber',
      rules: [
        'As skins só podem ser aplicadas em itens de netherite.',
        'A skin do plano vale enquanto o plano durar. Se outra pessoa pegar o item, a skin sai dele.',
        'A skin comprada é sua para sempre, mesmo sem plano. Se outra pessoa pegar o item, a skin sai dele e volta para você, para usar em outro item.',
      ],
      // What each item is called, by the names GeoUltra uses.
      items: {
        sword: 'Espada',
        pickaxe: 'Picareta',
        axe: 'Machado',
        shovel: 'Pá',
        hoe: 'Enxada',
        helmet: 'Capacete',
        chestplate: 'Peitoral',
        leggings: 'Calça',
        boots: 'Botas',
      } as Record<string, string>,
      toolsLabel: 'Espada e ferramentas',
      armourLabel: 'Armadura',
      included: 'Vem com o {plan}',
      pricesLabel: 'Comprar separado',
      screenshotsSoon: 'Imagens do jogo em breve',
      screenshot: 'O pacote {pack} no jogo',
    },
    // The Tags page (/loja/tags/). The tags themselves are in src/config/store.ts.
    // {plan} is a plan's name, {count} a number of tags.
    tags: {
      meta: {
        title: 'Tags | Loja | GeoAnarchy',
        description: 'As tags do GeoAnarchy, como CRIA, AURA e SIGMA: as que vêm com cada plano VIP e as que dá para comprar separadas, por Pix, e ter para sempre.',
      },
      lead: 'Cada plano traz as suas tags, que aparecem no lugar da tag do plano: no chat, no TAB e acima da cabeça.',
      intro: {
        title: 'Tags para sempre',
        body: [
          'Hoje as tags vêm com os planos: cada plano libera as suas e as dos planos abaixo dele.',
          'Cada tag também pode ser comprada separada, por Pix. Uma tag comprada fica sua para sempre, mesmo sem plano, e dá para pintá-la com /tagcor: uma cor no Geo+, negrito no Geo Ultra, degradês no Geo Ultra+.',
        ],
      },
      group: 'Com o {plan}',
      groupMore: 'Com o {plan}, além das de cima',
      count: '{count} tags',
      included: 'Vem com o {plan}',
      price: 'Comprar separada',
    },
  },

  // "GeoWiki". Two wikis: one for players (this text, plus the articles in
  // src/content/wiki/jogador) and one for country founders (`country` below, plus
  // src/content/wiki/pais). The long articles are Markdown files; the texts around them
  // are here.
  wiki: {
    meta: {
      title: 'GeoWiki | GeoAnarchy',
      description: 'O guia do GeoAnarchy: como entrar, o mundo do servidor, as regras, a economia, os países, os encantamentos e o VIP.',
    },
    chapter: 'GeoWiki',
    title: ['O guia do', 'GeoAnarchy'],
    lead: 'O essencial para jogar: como entrar, as regras do mundo, a economia, os países, os encantamentos e o VIP.',
    // The side menu.
    indexLabel: 'Nesta wiki',
    // The number beside each section of the side menu, read aloud as "12 artigos".
    groupCount: '{n} artigos',
    // The search field, which looks in both wikis: over the side menu of an article, in the
    // head of a front page. {query} is what was typed.
    search: {
      label: 'Buscar na GeoWiki',
      placeholder: 'Buscar na wiki',
      results: 'Resultados da busca',
      hint: 'Procura nas duas wikis: um comando, um item, uma regra…',
      loading: 'Carregando a busca…',
      failed: 'Não deu para carregar a busca. Tente de novo.',
      none: 'Nenhum resultado para “{query}”',
      noneHint: 'Tente outra palavra, ou menos palavras.',
    },
    // The switch between the two wikis and the tools, at the top of every wiki page.
    switchLabel: 'Escolha a wiki',
    wikis: {
      jogador: { label: 'Wiki do Jogador', note: 'Para quem joga' },
      pais: { label: 'Wiki do País', note: 'Para fundadores de países' },
      ferramentas: { label: 'Ferramentas', note: 'Cores e receitas' },
    },
    // The side menu's groups. `start` is the front page's own articles; the others are the
    // folders in src/content/wiki/<wiki>/.
    sections: {
      start: 'Começando',
      geral: 'O básico',
      economia: 'Economia',
      paises: 'Países',
      itens: 'Itens e bebidas',
      skills: 'Skills',
      encantamentos: 'Encantamentos',
      vip: 'VIP e skins',
    },
    // An article page: its browser title, the list of its headings, and the links at its end.
    articleTitle: '{title} | GeoWiki',
    tocLabel: 'Nesta página',
    previous: 'Anterior',
    next: 'Próximo',
    // The list of economy articles on each wiki's front page.
    economy: {
      id: 'economia',
      title: 'Economia',
      intro: 'O Geo, o mercado que compra os seus itens, o /shop e as lojinhas: como o dinheiro funciona no servidor.',
    },
    // The other sections listed on the players' front page, after the economy.
    countries: {
      id: 'paises',
      title: 'Países',
      intro: 'O que é um país, como achar um que esteja recrutando e entrar nele, e o que você pode e não pode fazer no seu país e no dos outros. Para fundar um país, veja a Wiki do País.',
    },
    items: {
      id: 'itens',
      title: 'Itens e bebidas',
      intro: 'O que só existe no GeoAnarchy: as armas pesadas, que batem mais forte e mais devagar, os veleiros, os sete pratos brasileiros e as 22 bebidas do BreweryX, do café brasileiro à vodka russa.',
    },
    skills: {
      id: 'skills',
      title: 'Skills',
      intro: 'Nove skills do nível 0 ao 1500, cada uma com a sua trilha de recompensas e uma habilidade para usar.',
    },
    enchantments: {
      id: 'encantamentos',
      title: 'Encantamentos',
      intro: `${fato('totais.encantamentos')} encantamentos novos, comprados com XP em Tomos Selados: como abrir, aplicar e juntar.`,
    },
    vip: {
      id: 'vip',
      title: 'VIP e skins',
      intro: 'Os planos Geo+, Geo Ultra e Geo Ultra+, o Menu VIP (/vip), o nome colorido, as skins de itens, as tags e as mensagens de kill e de entrada.',
    },
    // The founders' wiki.
    // The tools tab (src/pages/wiki/ferramentas). Each tool is a page of its own.
    tools: {
      meta: {
        title: 'Ferramentas | GeoWiki',
        description: 'Ferramentas do GeoAnarchy: gerador de textos coloridos com degradê, cores RGB, negrito e sublinhado, nos formatos que o servidor usa.',
      },
      title: ['Ferramentas', 'do GeoAnarchy'],
      lead: 'Monte textos coloridos para o nome do seu país, o seu apelido e o chat, e calcule quantos itens dá para fazer com o que você tem.',
      menu: 'Ferramentas',
      colors: {
        menu: 'Gerador de cores',
        title: 'Gerador de cores',
        intro: 'Escreva o texto, escolha as cores e os estilos de cada parte, e copie o código no formato de onde você vai usar.',
        segment: 'Parte {n}',
        text: 'Texto',
        placeholder: 'Digite aqui',
        mode: 'Cor',
        modes: { solid: 'Uma cor', gradient: 'Degradê', rainbow: 'Arco-íris' },
        stop: 'Cor {n} do degradê',
        addStop: 'Mais uma cor',
        removeStop: 'Tirar a última cor',
        palette: 'Cores do Minecraft (aplica na cor selecionada)',
        styles: { bold: 'Negrito', italic: 'Itálico', underline: 'Sublinhado', strike: 'Riscado', obfuscated: 'Embaralhado' },
        addSegment: 'Adicionar parte',
        removeSegment: 'Remover esta parte',
        preview: 'Como fica no jogo',
        code: 'Código',
        copy: 'Copiar código',
        length: '{n} caracteres',
        countryMax: fatos['pais.nomeMax'].valor as number,
        countryLimit: `Nomes de país têm de ${fato('pais.nomeMin')} a ${fato('pais.nomeMax')} letras. As cores e os estilos não contam.`,
        countryOver: `Passou de ${fato('pais.nomeMax')} letras: o nome do país não vai caber. Use um nome mais curto (as cores e os estilos não contam).`,
        formats: [
          { id: 'mini', label: 'Nome de país', note: 'Para /pais criar e /pais nome (formato MiniMessage)' },
          { id: 'amp', label: 'Chat e apelido', note: 'Para o /nome dos VIP e o chat (códigos & e &#RRGGBB)' },
          { id: 'bukkit', label: 'Outros plugins', note: 'Para plugins que só aceitam &x&R&R&G&G&B&B' },
        ],
        tips: [
          `Mudar o nome de um país é ${fato('pais.renomear')} e pode ser feito quantas vezes quiser.`,
          'O /nome é dos planos VIP e só aceita o seu próprio nome: as cores mudam, as letras (e as maiúsculas) não.',
          'Quem joga pelo Bedrock (celular e console) vê as cores RGB um pouco diferentes.',
        ],
      },
      // The crafting calculator (components/wiki/CraftingTool.astro). {n}, {item}, {list}... are filled in by the page.
      crafting: {
        menu: 'Calculadora de receitas',
        title: 'Calculadora de receitas',
        meta: {
          title: 'Calculadora de receitas | GeoWiki',
          description: 'Quantos itens dá para fazer com o que você tem? Escolha o item, diga quanto tem de cada material e a calculadora conta, passando pelas etapas (tronco, tábuas, gravetos) e pela fornalha.',
        },
        intro: 'Escolha o item e diga quanto você tem de cada material: a calculadora conta quantos dá para fazer. No modo em etapas, ela também fabrica os materiais no caminho, como tábuas a partir de troncos.',
        modesLabel: 'Tipo de conta',
        modes: { count: 'Quantos posso fazer?', chain: 'Fazer em etapas' },
        modeNotes: {
          count: 'Uma receita: diga quanto você tem de cada ingrediente.',
          chain: 'Diga o que você tem, até troncos e minérios: a calculadora faz cada etapa.',
        },
        pick: 'Item que você quer fazer',
        pickPlaceholder: 'Busque um item, ex.: estante',
        noMatch: 'Nenhum item com esse nome.',
        kinds: { table: 'Bancada de trabalho', furnace: 'Fornalha', dye: 'Bancada de trabalho (tingir)' },
        where: { table: 'na bancada', furnace: 'na fornalha', dye: 'na bancada' },
        perCraft: 'Cada vez faz {n}',
        recipes: 'Este item tem mais de uma receita:',
        recipe: 'Receita {n}',
        have: 'Quanto você tem',
        each: '{n} por vez',
        packs: 'Packs de {n}',
        loose: 'Itens',
        calculate: 'Calcular',
        canMake: 'Dá para fazer',
        once: '1 vez',
        times: '{n} vezes',
        madeBy: 'Fazendo a receita {times} {where}.',
        // How many items, in packs, beside a result: "(2 packs e 5)".
        packCount: { one: '1 pack', many: '{n} packs' },
        andLoose: '{packs} e {n}',
        first: 'Acaba primeiro: {list}.',
        together: 'Acabam juntos: {list}.',
        more: 'Para fazer mais uma vez, faltam: {list}.',
        none: 'Ainda não dá para fazer nenhum. Para fazer uma vez, faltam: {list}.',
        and: ' e ',
        target: 'Item que você quer fazer',
        materials: 'O que você tem',
        materialsHint: 'Adicione o que você tem: troncos, minérios, o que for. A calculadora usa o que já está pronto e fabrica o resto.',
        addPlaceholder: 'Adicionar material, ex.: tronco',
        remove: 'Tirar {item}',
        needTarget: 'Escolha o item que você quer fazer.',
        needMaterials: 'Adicione pelo menos um material que você tem.',
        noneMade: 'Com esses materiais não dá para fazer nenhum.',
        orMore: 'ou mais',
        steps: 'Passo a passo',
        stepWhere: '{kind}, {times}',
        left: 'Sobra',
        nothingLeft: 'Não sobra nada.',
        tooBig: 'Essa conta ficou grande demais para o navegador. Tente com menos materiais.',
        chainNote: 'Quando um item tem mais de uma receita, a calculadora usa a mais comum e só passa para outra quando falta material. O passo a passo mostra o que ela escolheu.',
        tips: [
          'Um pack é uma pilha cheia: 64 da maioria dos itens, 16 de alguns (ovos, placas, baldes, pérolas de Ender) e 1 de ferramentas e armaduras. A calculadora já sabe o tamanho de cada um.',
          'O combustível da fornalha não entra na conta.',
          'São as receitas do Minecraft {version}, a versão do servidor. Ficam de fora o cortador de pedras, a bancada de ferraria e as receitas especiais (fogos de artifício, armaduras tingidas, cópias de mapas, livros e estandartes, desenhos no escudo e flechas com efeito).',
          'Os itens próprios do servidor, como as armas pesadas, têm as receitas nos artigos da wiki.',
        ],
      },
    },
    country: {
      meta: {
        title: 'Wiki do País | GeoWiki',
        description: 'O guia para quem funda e governa um país no GeoAnarchy: o passo a passo, cargos, níveis, território, governos, lotes e colônias, alianças, guerras, o banco, as lojinhas e o imposto delas.',
      },
      title: ['O guia do', 'fundador'],
      lead: 'Para quem fundou um país ou quer fundar um: o passo a passo, território, governos, alianças, guerras, o banco e as lojinhas.',
      intro: {
        id: 'para-quem',
        title: 'Para quem é esta wiki',
        body: 'Esta wiki é para quem quer fundar um país e para quem ajuda a governar um. Se você só quer entrar num país, comprar e vender, a Wiki do Jogador tem tudo o que você precisa.',
        needsLabel: 'Antes de começar',
        needs: [
          `Fundar um país custa ${fato('pais.fundar')}. O Tutorial mostra cada passo, de /pais criar até a primeira guerra.`,
          'Anexar território, sacar do banco e declarar guerras ficam só com o líder até ele ligar esse interruptor para um cargo (/pais cargos). Subir de nível, mudar o governo e aprovar as lojinhas ficam sempre com ele.',
          'O Geo do país fica no banco do país, que começa vazio. Use /depositar (ou /pais depositar) para guardar dinheiro lá.',
        ],
      },
      countries: {
        id: 'paises',
        title: 'Seu país',
        intro: 'Fundar, os cargos, os 10 níveis, território e manutenção, os governos, lotes e colônias, alianças, as guerras, as bordas e os mapas.',
      },
      economy: {
        id: 'economia',
        title: 'Economia do país',
        intro: 'Do banco do país até um mercado funcionando: leia na ordem se for a sua primeira vez.',
      },
    },
    join: {
      id: 'como-entrar',
      title: 'Como entrar',
      intro: 'O mesmo mundo para quem joga no Java Edition ou no Bedrock Edition. Copie o endereço e conecte.',
    },
    world: {
      id: 'o-mundo',
      title: 'O mundo',
      intro: 'O mundo do servidor é uma réplica do mundo real: continentes, terreno, mares e biomas.',
      rows: [
        { label: 'Tamanho', value: `${n(w.width)} × ${n(w.depth)} blocos` },
        { label: 'Escala', value: '1 bloco ≈ 1 km' },
        { label: 'Limites em X', value: `${n(w.minX)} a ${n(w.maxX)}` },
        { label: 'Limites em Z', value: `${n(w.minZ)} a ${n(w.maxZ)}` },
        { label: 'Mapa ao vivo', value: site.map.host },
      ],
    },
    rules: {
      id: 'como-funciona',
      title: 'Como o servidor funciona',
      intro: 'No GeoAnarchy, quem controla são os jogadores.',
      items: [
        'Fora dos países vale tudo: nada é protegido e qualquer um pode te atacar.',
        'Dentro dos países, ninguém ataca jogadores, a não ser numa guerra entre os dois lados, numa Arena PvP ou entre membros do mesmo país que ligou o PvP.',
        `Um país pode declarar guerra a outro que tenha pelo menos ${fato('guerra.idadeDias')} dias de fundado e ${fato('guerra.minOnline')} membros online.`,
        'O servidor não impõe nenhuma regra de roleplay.',
        'Cada país pode ter o nome que quiser, onde quiser, e ter suas próprias leis e filosofias.',
        'O comércio é dos jogadores: o servidor só compra itens comuns e vende os do Nether e do End.',
        'Não existe nenhum comando de teleporte.',
        'O Nether e o End estão fechados: os itens deles são vendidos no /shop.',
        'Cristais do End e âncoras de renascimento são proibidos.',
      ],
    },
  },

  notFound: {
    meta: {
      title: 'Página não encontrada | GeoAnarchy',
      description: 'Este endereço não existe.',
    },
    chapter: 'Erro 404',
    title: ['Página não', 'encontrada'],
    lead: 'Este endereço não existe no site.',
    back: 'Voltar ao início',
  },

  // The countries (/paises/): the list and one country's own view (/paises/#<slug>), from
  // the file GeoCountries writes every 5 minutes (worker/paises.ts). Only what the in-game
  // card shows. {n}, {name}, {pais}, {ago} and {data} are filled in by the page.
  countries: {
    meta: {
      title: 'Países | GeoAnarchy',
      description: 'Todos os países do GeoAnarchy: nível, governo, líder, membros, capital, alianças e guerras.',
    },
    chapter: 'Países',
    title: ['Os países', 'do servidor'],
    lead: 'Todos os países do GeoAnarchy, com o que o cartão do país mostra no jogo. A lista se atualiza a cada 5 minutos.',
    loading: 'Carregando os países…',
    updated: 'Atualizado {ago}',
    none: 'Nenhum país foi fundado ainda.',
    noData: 'A lista de países não chegou do servidor. Tente de novo em alguns minutos.',
    notFound: 'Este país não está na lista. Ele pode ter mudado de nome ou deixado de existir.',
    back: 'Todos os países',
    level: 'Nível {n} · {name}',
    members: ['membro', 'membros'],
    chunks: ['chunk', 'chunks'],
    online: '{n} online',
    labels: {
      leader: 'Líder',
      members: 'Membros',
      land: 'Território',
      founded: 'Fundado em',
      capital: 'Capital',
      gdp: 'PIB da semana',
      tax: 'Imposto de venda',
      alliance: 'Aliança',
      wars: 'Guerras',
    },
    // A capital with no name: where it is, never broken between a letter and its number.
    capitalAt: 'X {x} · Z {z}',
    seeOnMap: 'Ver no mapa',
    warAttack: 'Atacando {pais} desde {data}',
    warDefense: 'Defendendo-se de {pais} desde {data}',
    laws: 'Tem livro de leis',
    learn: 'Como funciona um país',
  },

  // The updates (/atualizacoes/): one card per version, newest first, written with the update editor (src/editor/).
  updates: {
    meta: {
      title: 'Atualizações | GeoAnarchy',
      description: 'O que mudou no GeoAnarchy, versão por versão: novidades, mudanças e correções do servidor.',
    },
    chapter: 'Atualizações',
    title: ['Atualizações', 'do servidor'],
    lead: 'O que mudou no GeoAnarchy, versão por versão. A mais recente vem primeiro.',
    none: 'Nenhuma atualização publicada ainda.',
  },

  // The store's terms (/termos/), which every "Comprar" window links to; the text itself is src/legal/termos.md.
  terms: {
    meta: {
      title: 'Termos da loja | GeoAnarchy',
      description: 'Os termos e condições da loja do GeoAnarchy: entrega, duração, reembolso em até 7 dias, contestação e contato.',
    },
    chapter: 'Loja',
    title: ['Termos', 'da loja'],
    lead: 'O que vale para toda compra na loja do GeoAnarchy.',
  },

  footer: {
    tagline: 'Um servidor de Minecraft brasileiro no mapa real da Terra. Quem controla são os jogadores.',
    siteTitle: 'Site',
    serverTitle: 'Servidor',
    communityTitle: 'Comunidade',
    liveMap: 'Mapa ao vivo',
    terms: 'Termos da loja',
    status: 'Mapa ao vivo em',
    disclaimer: 'Não é um produto oficial do Minecraft. Não é aprovado nem associado à Mojang ou à Microsoft.',
  },
} as const;

export type Content = typeof pt;
