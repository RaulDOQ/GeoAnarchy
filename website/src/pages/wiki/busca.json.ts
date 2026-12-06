// The wiki's search index, written once when the site is built: /wiki/busca.json. It holds
// every article of both wikis as plain text, cut at its ## and ### headings, plus the
// articles that live on the front pages. The search field fetches it the first time it is
// used and does the searching in the browser (src/scripts/wiki-search.ts).
import type { APIRoute } from 'astro';
import { allWikiArticles, articleHref, articleSectionTitle, articleWiki, tools, wikiBase } from '../../config/wiki';
import crafting from '../../data/crafting.json';
import { pt } from '../../content/pt';
import type { SearchDoc, SearchPart } from '../../scripts/wiki-search';

const entities: Record<string, string> = { amp: '&', lt: '<', gt: '>', quot: '"' };

/** The text of a piece of an article's HTML: no tags, a table's cells and rows apart, entities back as characters. */
function plain(html: string): string {
  return html
    .replace(/<\/t[dh]>\s*<t[dh][^>]*>/g, ' · ')
    .replace(/<\/tr>\s*(?:<\/thead>\s*<tbody>\s*)?<tr>/g, ' — ')
    // Bold, links and commands are part of their sentence; every other tag ends a block.
    .replace(/<\/?(?:strong|em|code|a|del)\b[^>]*>/g, '')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&(amp|lt|gt|quot);/g, (_, name: string) => entities[name])
    .replace(/\s+/g, ' ')
    .trim()
    .normalize('NFC');
}

/** An article's HTML as the search's parts: the text before the first heading, then one part per heading. */
function parts(html: string): SearchPart[] {
  return html
    .split(/(?=<h[23][\s>])/)
    .map((piece) => {
      const [whole = '', id = '', heading = ''] = piece.match(/^<h[23][^>]*\sid="([^"]*)"[^>]*>(.*?)<\/h[23]>/s) ?? [];
      return { id, heading: plain(heading), text: plain(piece.slice(whole.length)) };
    })
    .filter((part) => part.heading || part.text);
}

export const GET: APIRoute = async () => {
  const c = pt.wiki;
  const text = (...lines: string[]): SearchPart[] => [{ id: '', heading: '', text: lines.join(' ') }];
  const start = `${c.wikis.jogador.label} · ${c.sections.start}`;
  // The articles written on the front pages themselves (pt.ts), and the tools.
  const docs: SearchDoc[] = [
    { title: c.join.title, href: `${wikiBase.jogador}#${c.join.id}`, where: start, summary: c.join.intro, parts: [] },
    {
      title: c.world.title,
      href: `${wikiBase.jogador}#${c.world.id}`,
      where: start,
      summary: c.world.intro,
      parts: text(...c.world.rows.map((row) => `${row.label}: ${row.value}.`)),
    },
    {
      title: c.rules.title,
      href: `${wikiBase.jogador}#${c.rules.id}`,
      where: start,
      summary: c.rules.intro,
      parts: text(...c.rules.items),
    },
    {
      title: c.country.intro.title,
      href: `${wikiBase.pais}#${c.country.intro.id}`,
      where: c.wikis.pais.label,
      summary: c.country.intro.body,
      parts: text(...c.country.intro.needs),
    },
    {
      title: c.tools.colors.title,
      href: wikiBase.ferramentas,
      where: c.wikis.ferramentas.label,
      summary: c.tools.colors.intro,
      parts: text(...c.tools.colors.tips),
    },
    {
      title: c.tools.crafting.title,
      href: tools.find((tool) => tool.id === 'calculadora')!.href,
      where: c.wikis.ferramentas.label,
      summary: c.tools.crafting.intro,
      parts: text(
        c.tools.crafting.modes.count,
        c.tools.crafting.modes.chain,
        ...c.tools.crafting.tips.map((tip) => tip.replace('{version}', crafting.version)),
      ),
    },
  ];
  for (const article of await allWikiArticles()) {
    docs.push({
      title: article.data.title,
      href: articleHref(article),
      where: `${c.wikis[articleWiki(article)].label} · ${articleSectionTitle(article)}`,
      summary: article.data.summary,
      parts: parts(article.rendered?.html ?? ''),
    });
  }
  return new Response(JSON.stringify(docs), { headers: { 'Content-Type': 'application/json; charset=utf-8' } });
};
