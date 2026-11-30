// @ts-check
import { defineConfig } from 'astro/config';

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
  },
  // The wiki's articles are Markdown. Their code blocks are commands a player types, so
  // they are left as plain text for the site's own styles (src/styles/wiki.css).
  markdown: {
    syntaxHighlight: false,
  },
});
