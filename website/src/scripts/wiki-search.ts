// The wiki's search (src/components/wiki/WikiSearch.astro).
//
// The index is one file made when the site is built (src/pages/wiki/busca.json.ts): every
// article of both wikis, cut at its headings, as plain text. The page fetches it the first
// time the field gets focus and does the searching itself:
//   - accents and capitals do not count: "pais" finds "país", "cafe" finds "Café";
//   - every typed word has to start a word somewhere in the article;
//   - an article with the word in its title comes first, then in a heading, then in the
//     summary, then in the text; a word few articles have counts for more.
// `npm test` runs wiki-search.test.ts, which checks these rules.

/** The text under one heading of an article. The text before the first heading has no id and no heading. */
export interface SearchPart {
  /** The heading's anchor in the page. */
  id: string;
  heading: string;
  text: string;
}

export interface SearchDoc {
  title: string;
  href: string;
  /** Which wiki and section, as shown beside the title: "Wiki do Jogador · Economia". */
  where: string;
  summary: string;
  parts: SearchPart[];
}

/** A result: the article, and the part of it the search points to, when it is not the whole article. */
export interface SearchHit {
  doc: SearchDoc;
  part?: SearchPart;
}

/** An article with its texts already folded, so a search does not fold them again. */
interface Entry {
  doc: SearchDoc;
  title: string;
  summary: string;
  parts: { heading: string; text: string }[];
}

/**
 * Lower case without accents. One character comes out for each one that goes in, so a
 * position in the folded text is the same position in the original: that is how a snippet
 * marks "país" when "pais" was typed.
 */
export const fold = (text: string): string =>
  text.replace(/[^\x00-\x7f]/g, (char) => char.normalize('NFD')[0]).toLowerCase();

// Little words that say nothing about what is being looked for (written folded). A search
// that has other words leaves them out, so "como criar um país" looks for "criar" and "país".
const FILLER = new Set(
  'a o e as os de do da dos das em no na nos nas um uma ao aos para pra por com que como onde qual quais quando quanto eu meu minha'.split(' '),
);

/** The words of a search, folded. Anything that is not a letter or a digit separates them, so "/vender" is "vender". */
function searchWords(query: string): string[] {
  const all = fold(query.normalize('NFC')).split(/[^a-z0-9]+/).filter(Boolean);
  const said = all.filter((word) => !FILLER.has(word));
  return said.length ? said : all;
}

/** Finds a word where it starts a word of a folded text. */
const startsWord = (word: string) => new RegExp(`(?:^|[^a-z0-9])${word}`);

export const prepare = (docs: SearchDoc[]): Entry[] =>
  docs.map((doc) => ({
    doc,
    title: fold(doc.title),
    summary: fold(doc.summary),
    parts: doc.parts.map((part) => ({ heading: fold(part.heading), text: fold(part.text) })),
  }));

// What a word is worth by where it was found.
const TITLE = 8;
const HEADING = 4;
const SUMMARY = 2;
const TEXT = 1;

/** The articles that have every word of the search, best first. */
export function search(entries: Entry[], query: string, limit = 8): SearchHit[] {
  const tests = searchWords(query).map(startsWord);
  if (!tests.length) return [];
  const rows = entries.map((entry) => {
    // How well each part answers the words the title does not have: the best one is where the result leads.
    const partScores = entry.parts.map(() => 0);
    // What each word is worth in this article: the best place it was found, 0 when nowhere.
    const worth = tests.map((test) => {
      const inTitle = test.test(entry.title);
      let best = inTitle ? TITLE : test.test(entry.summary) ? SUMMARY : 0;
      entry.parts.forEach((part, i) => {
        const here = test.test(part.heading) ? HEADING : test.test(part.text) ? TEXT : 0;
        if (!inTitle) partScores[i] += here;
        best = Math.max(best, here);
      });
      return best;
    });
    return { doc: entry.doc, partScores, worth };
  });
  // A word few articles have says more than one most of them have, so it counts for more:
  // "guerra país" puts the article on wars before the many with "país" in their title.
  const rarity = tests.map((_, word) => rows.length / rows.filter((row) => row.worth[word]).length);
  return rows
    .filter((row) => row.worth.every(Boolean))
    .map((row) => ({ row, score: row.worth.reduce((sum, worth, word) => sum + worth * rarity[word], 0) }))
    // Equal scores keep the wikis' reading order.
    .sort((a, b) => b.score - a.score)
    .slice(0, limit)
    .map(({ row }) => {
      const top = Math.max(0, ...row.partScores);
      return { doc: row.doc, part: top > 0 ? row.doc.parts[row.partScores.indexOf(top)] : undefined };
    });
}

/** About `size` characters of a text around the first searched word, cut at spaces. */
function excerpt(text: string, tests: RegExp[], size = 150): string {
  const folded = fold(text);
  const first = Math.min(text.length, ...tests.map((test) => folded.search(test)).filter((at) => at >= 0));
  const start = first === text.length ? 0 : text.lastIndexOf(' ', Math.max(0, first - 30)) + 1;
  if (start + size >= text.length) return (start ? '… ' : '') + text.slice(start);
  const end = Math.max(text.lastIndexOf(' ', start + size), start + 1);
  return `${start ? '… ' : ''}${text.slice(start, end)} …`;
}

/** A text as page content, with the searched words inside <mark>. */
function marked(text: string, words: string[]): (string | Node)[] {
  // The longest word first, so "lojinha" is marked whole when "loj" was typed too.
  const longestFirst = [...words].sort((a, b) => b.length - a.length);
  const find = new RegExp(`(^|[^a-z0-9])(${longestFirst.join('|')})`, 'g');
  const out: (string | Node)[] = [];
  let done = 0;
  for (const match of fold(text).matchAll(find)) {
    const start = match.index + match[1].length;
    const mark = document.createElement('mark');
    mark.textContent = text.slice(start, start + match[2].length);
    out.push(text.slice(done, start), mark);
    done = start + match[2].length;
  }
  out.push(text.slice(done));
  return out;
}

function line(tag: string, className: string, ...content: (string | Node)[]): HTMLElement {
  const element = document.createElement(tag);
  element.className = className;
  element.append(...content);
  return element;
}

export function initWikiSearch(): void {
  const root = document.querySelector<HTMLElement>('[data-wiki-search]');
  const input = root?.querySelector<HTMLInputElement>('input');
  const panel = root?.querySelector<HTMLElement>('[data-panel]');
  const status = root?.querySelector<HTMLElement>('[data-status]');
  const list = root?.querySelector<HTMLElement>('[role="listbox"]');
  if (!root || !input || !panel || !status || !list) return;
  // The wording comes from data attributes on the field's box (pt.ts, through WikiSearch.astro).
  const text = root.dataset;

  let entries: Entry[] | undefined;
  let state: 'idle' | 'loading' | 'failed' = 'idle';
  let active = -1;

  const open = () => {
    panel.hidden = false;
    input.setAttribute('aria-expanded', 'true');
  };
  const close = () => {
    panel.hidden = true;
    input.setAttribute('aria-expanded', 'false');
  };

  /** Marks one result as the chosen one: Enter opens it. */
  const select = (index: number, scroll = false) => {
    active = index;
    [...list.children].forEach((option, i) => option.setAttribute('aria-selected', String(i === index)));
    const option = list.children[index];
    if (!option) return input.removeAttribute('aria-activedescendant');
    input.setAttribute('aria-activedescendant', option.id);
    if (scroll) option.scrollIntoView({ block: 'nearest' });
  };

  const say = (message = '', hint = '') => {
    status.textContent = message;
    if (hint) status.append(line('span', '', hint));
    status.hidden = !message;
  };

  const option = (hit: SearchHit, index: number, tests: RegExp[], words: string[]): HTMLElement => {
    const link = document.createElement('a');
    link.href = hit.doc.href + (hit.part?.id ? `#${hit.part.id}` : '');
    // The field keeps the focus; the arrows and Enter choose a result.
    link.tabIndex = -1;
    link.append(
      line('span', 'top', line('span', 'title', ...marked(hit.doc.title, words)), line('span', 'where', hit.doc.where)),
    );
    if (hit.part?.heading) link.append(line('span', 'heading', ...marked(hit.part.heading, words)));
    const body = hit.part?.text || hit.doc.summary;
    if (body) link.append(line('span', 'snippet', ...marked(excerpt(body, tests), words)));
    const item = line('li', '', link);
    item.id = `wiki-search-${index}`;
    item.setAttribute('role', 'option');
    return item;
  };

  /** Fills the list for what is typed now. */
  const show = () => {
    const query = input.value.trim();
    const words = searchWords(query);
    list.replaceChildren();
    select(-1);
    if (state === 'failed') return say(text.failed);
    if (!entries) return say(text.loading);
    if (query.length < 2 || !words.length) return say(text.hint);
    const hits = search(entries, query);
    if (!hits.length) return say((text.none ?? '').replace('{query}', () => query), text.noneHint);
    say();
    const tests = words.map(startsWord);
    list.append(...hits.map((hit, i) => option(hit, i, tests, words)));
    select(0);
  };

  /** Fetches the index, once. After a failure the next focus or keystroke tries again. */
  const load = async () => {
    if (entries || state === 'loading') return;
    state = 'loading';
    try {
      const reply = await fetch(text.index ?? '');
      if (!reply.ok) throw new Error(`${reply.status}`);
      entries = prepare((await reply.json()) as SearchDoc[]);
      state = 'idle';
    } catch {
      state = 'failed';
    }
    show();
  };

  const refresh = () => {
    void load();
    show();
    open();
  };
  input.addEventListener('focus', refresh);
  input.addEventListener('input', refresh);

  input.addEventListener('keydown', (event) => {
    const count = list.children.length;
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      if (panel.hidden) return open();
      if (count) select((active + (event.key === 'ArrowDown' ? 1 : count - 1)) % count, true);
    } else if (event.key === 'Enter' && !panel.hidden) {
      list.children[active]?.querySelector('a')?.click();
    } else if (event.key === 'Escape' && !panel.hidden) {
      // The first Escape closes the list; the browser's own second one empties the field.
      event.preventDefault();
      close();
    }
  });

  // The result under the pointer is the chosen one, so there are never two highlights.
  list.addEventListener('pointermove', (event) => {
    const index = [...list.children].indexOf((event.target as Element).closest('li') as Element);
    if (index >= 0 && index !== active) select(index);
  });
  // A press on a result must not take the focus from the field: the list would close before the click arrived.
  panel.addEventListener('mousedown', (event) => event.preventDefault());
  // A result on this same page only scrolls, so the list has to be put away by hand.
  list.addEventListener('click', () => {
    close();
    input.blur();
  });
  root.addEventListener('focusout', (event) => {
    if (!root.contains(event.relatedTarget as Node | null)) close();
  });

  // "/" and Ctrl+K (Cmd+K on a Mac) go to the field from anywhere on the page.
  document.addEventListener('keydown', (event) => {
    const typing = (event.target as Element | null)?.closest?.('input, textarea, select, [contenteditable]');
    const slash = event.key === '/' && !typing && !event.ctrlKey && !event.metaKey && !event.altKey;
    const k = event.key.toLowerCase() === 'k' && (event.ctrlKey || event.metaKey) && !event.altKey && !event.shiftKey;
    if (!slash && !k) return;
    event.preventDefault();
    input.focus();
    input.select();
  });
}
