// After `astro build` (npm run build runs it): every link inside the built site leads to a page or file
// that exists, every #anchor to a heading or block on that page, and every wiki article is on its wiki's
// front page and in the search (busca.json). Any problem stops the build. See WIKI.md.
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const dist = new URL('../dist/', import.meta.url);
const wikiDir = new URL('../src/content/wiki/', import.meta.url);
const list = (dir) => readdirSync(dir, { recursive: true, encoding: 'utf8' }).map((file) => file.replaceAll('\\', '/'));
const entities = (text) => text.replace(/&quot;/g, '"').replace(/&#39;/g, "'").replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');

// Each page by its address: dist/wiki/economia/index.html is /wiki/economia/.
const pages = new Map();
for (const file of list(dist).filter((file) => file.endsWith('.html'))) {
  pages.set(`/${file.replace(/(^|\/)index\.html$/, '$1').replace(/\.html$/, '/')}`, readFileSync(new URL(file, dist), 'utf8'));
}
const ids = new Map();
const idsOf = (page) => {
  if (!ids.has(page)) ids.set(page, new Set([...pages.get(page).matchAll(/\sid="([^"]*)"/g)].map((m) => entities(m[1]))));
  return ids.get(page);
};

const problems = [];
let links = 0;
for (const [page, html] of pages) {
  for (const [, raw] of html.matchAll(/\s(?:href|src)="([^"]*)"/g)) {
    const link = entities(raw);
    // Other sites, mail and the worker's /api/ are not pages of the build.
    if (!link || /^(?:[a-z][a-z+.-]*:|\/\/)/i.test(link) || link.startsWith('/api/')) continue;
    links++;
    const url = new URL(link, `https://site${page}`);
    const path = decodeURIComponent(url.pathname);
    const target = pages.has(path) ? path : pages.has(`${path}/`) ? `${path}/` : null;
    if (!target) {
      if (!existsSync(fileURLToPath(new URL(`.${path}`, dist)))) problems.push(`${page}: link quebrado ${link}`);
      continue;
    }
    const anchor = decodeURIComponent(url.hash.slice(1));
    if (anchor && !idsOf(target).has(anchor)) problems.push(`${page}: a âncora #${anchor} não existe em ${target} (${link})`);
  }
}

// Every article: on its wiki's front page and in the search.
const search = new Set(JSON.parse(readFileSync(new URL('wiki/busca.json', dist), 'utf8')).map((doc) => doc.href));
const articles = list(wikiDir).filter((file) => file.endsWith('.md'));
for (const file of articles) {
  const [wiki, section, slug] = file.replace(/\.md$/, '').split('/');
  const href = wiki === 'jogador' ? `/wiki/${section}/${slug}/` : `/wiki/pais/${section}/${slug}/`;
  const front = wiki === 'jogador' ? '/wiki/' : '/wiki/pais/';
  if (!pages.has(href)) problems.push(`${file}: a página ${href} não foi gerada`);
  if (!pages.get(front)?.includes(`href="${href}"`)) problems.push(`${file}: não aparece na página inicial ${front}`);
  if (!search.has(href)) problems.push(`${file}: não aparece na busca (busca.json)`);
}

if (problems.length) {
  console.error(`wiki-links: ${problems.length} problema(s):\n- ${problems.join('\n- ')}`);
  process.exit(1);
}
console.log(`wiki-links: OK, ${links} links em ${pages.size} páginas; os ${articles.length} artigos estão nas páginas iniciais e na busca.`);
