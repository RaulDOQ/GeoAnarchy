// @ts-check
import { defineConfig } from 'astro/config';
// Astro's own Markdown processor. The package comes with Astro (it is not in package.json),
// so this is always the version Astro itself uses.
import { satteri, satteriHeadingIdsPlugin } from '@astrojs/markdown-satteri';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { preencher } from './src/scripts/fatos.ts';

// A note in a wiki article is a Markdown quote that starts with a bold label
// ("> **Dica:** ..."). The label picks the note's look (src/styles/wiki.css): a tip, a
// warning or an example; a quote with any other start is a plain note.
const noteKinds = /** @type {const} */ ([
  [/^Dica/, 'tip'],
  [/^Atenção/, 'warning'],
  [/^Exemplo/, 'example'],
]);

/** @type {import('satteri').HastPluginDefinition} */
const wikiNotes = {
  name: 'wiki-notes',
  element: {
    filter: ['blockquote'],
    visit(node, ctx) {
      const paragraph = node.children.find((child) => child.type === 'element');
      const first = paragraph?.type === 'element' ? paragraph.children[0] : undefined;
      const label = first?.type === 'element' && first.tagName === 'strong' ? ctx.textContent(first) : '';
      const kind = noteKinds.find(([start]) => start.test(label))?.[1];
      ctx.setProperty(node, 'className', kind ? ['note', kind] : ['note']);
    },
  },
};

// Every ## and ### heading of an article ends with a link to itself, shown when the heading
// is pointed at, so a reader can share that part of the article. The link is named after its
// heading and holds no text of its own, so the heading's text stays as written.
/** @type {import('satteri').HastPluginDefinition} */
const wikiHeadingLinks = {
  name: 'wiki-heading-links',
  element: {
    filter: ['h2', 'h3'],
    visit(node, ctx) {
      const id = node.properties.id;
      if (typeof id !== 'string') return;
      ctx.appendChild(node, {
        type: 'element',
        tagName: 'a',
        properties: { className: ['anchor'], href: `#${id}`, ariaLabelledBy: [id] },
        children: [],
      });
    },
  },
};

// Every table sits in a box of its own, so one wider than a phone's screen scrolls sideways
// inside that box instead of running off the page.
/** @type {import('satteri').HastPluginDefinition} */
const wikiTables = {
  name: 'wiki-tables',
  element: {
    filter: ['table'],
    visit(node, ctx) {
      ctx.wrapNode(node, { type: 'element', tagName: 'div', properties: { className: ['table-box'] }, children: [] });
    },
  },
};

// The server's numbers (prices, limits, times) live once, in src/data/fatos.json. An article writes the
// key, {{pais.fundar}}, and this writes the number, "₲ 1.000" (src/scripts/fatos.ts). It runs before the
// other plugins see the text, and an unknown key stops the build with the article's name. Keys never go in a
// heading: a heading's words are its address.
/** @type {import('satteri').HastPluginDefinition} */
const wikiFacts = {
  name: 'wiki-facts',
  text(node, ctx) {
    if (!node.value.includes('{{')) return;
    const where = ctx.fileURL ? fileURLToPath(ctx.fileURL) : '';
    return { ...node, value: preencher(node.value, where) };
  },
};

// /api/paises.json is answered by the Worker (worker/paises.ts), which `npm run dev` does not run.
// In dev only, the same address answers the sample file, written a few minutes ago, so the
// /paises/ page can be tried. The build never sees this.
/** @type {import('vite').Plugin} */
const paisesDeExemplo = {
  name: 'paises-de-exemplo',
  apply: 'serve',
  configureServer(server) {
    server.middlewares.use('/api/paises.json', (_request, response) => {
      const file = JSON.parse(readFileSync(new URL('./worker/paises.exemplo.json', import.meta.url), 'utf8'));
      file.atualizado = new Date(Date.now() - 3 * 60_000).toISOString();
      response.setHeader('content-type', 'application/json; charset=utf-8');
      response.end(JSON.stringify(file));
    });
  },
};

// Static site: every page is prerendered to plain HTML, CSS and JS in dist/.
export default defineConfig({
  site: 'https://geoanarchy.net',
  output: 'static',
  trailingSlash: 'always',
  build: {
    format: 'directory',
  },
  // Articles that moved. The founders' country articles were in the players' wiki until
  // 2026-11-25; old links (shared on Discord, say) still lead to them.
  redirects: {
    '/wiki/paises/tutorial': '/wiki/pais/paises/tutorial/',
    '/wiki/paises/fundar-e-evoluir': '/wiki/pais/paises/fundar-e-evoluir/',
    '/wiki/paises/territorio': '/wiki/pais/paises/territorio/',
    '/wiki/paises/guerras': '/wiki/pais/paises/guerras/',
    // The economy pages of before the 2026 redesign (country currencies, exchange, markets).
    '/wiki/economia/vender-e-comprar': '/wiki/economia/vender/',
    '/wiki/economia/mercados': '/wiki/economia/vender/',
    '/wiki/economia/rotas-de-comercio': '/wiki/economia/lojinhas/',
    '/wiki/economia/moedas': '/wiki/economia/dinheiro/',
    '/wiki/economia/cambio': '/wiki/economia/dinheiro/',
    '/wiki/pais/economia/banco-e-tesouro': '/wiki/pais/economia/banco/',
    '/wiki/pais/economia/adocao': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/criar-mercado': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/criar-moeda': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/gerenciar-mercado': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/imprimir-dinheiro': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/itens-do-mercado': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/o-que-o-pais-ganha': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/precos-do-mercado': '/wiki/pais/economia/visao-geral/',
    '/wiki/pais/economia/valor-da-moeda': '/wiki/pais/economia/visao-geral/',
    // The heavy weapons moved to the new "Itens e bebidas" section (2026-11-30).
    '/wiki/geral/armas-pesadas': '/wiki/itens/armas-pesadas/',
  },
  // The sample countries for the dev server (above).
  vite: { plugins: [paisesDeExemplo] },
  // The wiki's articles are Markdown. Their code blocks are commands a player types, so
  // they are left as plain text for the site's own styles (src/styles/wiki.css).
  markdown: {
    syntaxHighlight: false,
    // The headings get their ids first, so the links to them can be written.
    processor: satteri({ hastPlugins: [wikiFacts, satteriHeadingIdsPlugin(), wikiNotes, wikiHeadingLinks, wikiTables] }),
  },
});
