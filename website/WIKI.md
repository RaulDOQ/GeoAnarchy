# Editing the GeoWiki

The guide for anyone (agent or person) who changes the wiki at `/wiki/` and `/wiki/pais/`. Read it before
any wiki change. What players read is Brazilian Portuguese; this guide is English.

## Where things are

- **Articles**: one Markdown file each, `src/content/wiki/<wiki>/<section>/<article>.md`.
  `jogador/economia/dinheiro.md` is `/wiki/economia/dinheiro/`; `pais/economia/banco.md` is
  `/wiki/pais/economia/banco/`. The menu, the front-page lists, "previous / next" and the search all come from
  the folders: a new file appears everywhere by itself.
- **Facts**: `src/data/fatos.json`, the server's numbers the site repeats (prices, limits, times, VIP counts), each
  once, with the plugin file and key it comes from. Articles write the key, the build writes the number.
- **Everything else players read** (front pages, menu names, home page, store): `src/content/pt.ts`.
- **The wiki's shape**: `src/config/wiki.ts` (section order, the tools tab), `src/content.config.ts` (an article's
  settings), the four small Markdown plugins at the top of `astro.config.mjs` (facts, notes, heading links, tables),
  the search index `src/pages/wiki/busca.json.ts`.
- **The page list**, printed fresh (never written down, so it cannot go stale):
  `node scripts/wiki-fontes.mjs --mapa` gives every article's address, title, summary and the facts it uses.

## The sections

- `jogador/geral` (O básico): joining (AuthMe, Floodgate), first join, missions and newcomer protection
  (GeoAnarchy `onboarding`, `newcomers`), chat (VentureChat), combat (CombatLogX), graves (AxGraves), the daily
  restart, Discord (GeoAnarchy `actions`), achievements (GeoUltra `conquistas.yml`), the rules, the FAQ.
- `jogador/economia`: GeoEconomy (`config.yml`, `items.yml`, `shop.yml`): money, selling, prices, lojinhas.
- `jogador/paises`: countries for players (GeoCountries `config.yml`, `messages.yml` and `docs/REGRAS.md`).
- `jogador/itens`: the heavy weapons and the drinks (BreweryX).
- `jogador/skills`: GeoSkills (`config.yml`, `skills.yml`).
- `jogador/encantamentos`: GeoEnchantments (`enchantments.yml`).
- `jogador/vip`: GeoUltra (`config.yml`, `presets.yml`) and the store (`src/config/store.ts`).
- `pais/paises`: founding and running a country, governments, lotes, alliances, wars: GeoCountries
  `docs/REGRAS.md` (the rules), `config.yml` (the numbers) and `messages.yml` (the command words); GeoAnarchy for
  the Discord alerts and the respawn.
- `pais/economia`: the country's bank, taxes and lojinhas (GeoCountries, GeoEconomy `lojinhas`).

Those files on the live server are the truth. The test server's copies (`smoke-server`) hold test values: never
copy a number from them.

## Changing a number

1. Find its key: search `src/data/fatos.json` for the value or the word, or run `--mapa`.
2. Change `valor` there. Every article, title, summary and `pt.ts` text that uses the key follows.
3. Search the key (`{{pais.fundar` and `fato('pais.fundar'`) and read each sentence: a value going to 1 or 0
   can break the grammar ("1 dias"; a 0 price prints "grátis"). Rewrite those sentences by hand.
4. Read the fact's `nota`: some numbers are written by hand on purpose (singulars like "1 hora", examples with more
   than one factor, the level table) and the note says where.
5. Run `npm run build` (it runs the tests and the link check, and builds with `--force`: otherwise Astro keeps the old page
   text when only `fatos.json` changed). The lead runs the source checks (below) before the push.

**A change with no number** (who can deposit, where you respawn): search the word stem in `src/content` (articles
and `pt.ts`), for example `deposit` or `renasc`, and fix every hit. This is where mistakes hide.

## Writing facts

- In an article (text, tables, `title`, `summary`): `{{pais.fundar}}` is "₲ 1.000";
  `{{pais.manutencao * 30}}` is "₲ 600" (worked examples follow the value); `{{shop.netherita:numero}}` is "50.000"
  (another format: `geos`, `pct`, `numero`, `texto`); `{{guerra.perdaBanco:geos * 500}}` is "₲ 10.000". Only
  "key × numbers". Write ` * ` with spaces.
- In `pt.ts` and components: `fato('pais.fundar')`, `fato('guerra.idadeDias', 24)`.
- Formats: `geos` "₲ 2.000" (0 is "grátis"), `pct` "20%", `numero` "2.000" (the default), `texto` as written.
- **Never in a heading**: a heading's words are its address (`#a-preparação-1-hora`); a fact there would move
  links when it changes. The test fails on it.
- Not inside `code`. An unknown key or a broken `{{` stops the build and names the file.

**A new fact** when a server setting appears on two or more pages (or a page and `pt.ts`), or is worth checking:

```json
"lojinha.custo": { "valor": 500, "formato": "geos", "fonte": { "plugin": "GeoEconomy", "arquivo": "config.yml", "chave": "lojinhas.costs.0" } }
```

- `fonte.arquivo` is the file in the plugin's folder (`src/main/resources` in our repos, `plugins/<Plugin>/` on
  the server; a `.java` path for a constant). `chave` is the dotted path; a number indexes a list.
- `vezes`: the file holds `valor × vezes` (hours stored as seconds: 3600; 10% stored as 0.1: 0.01). Durations like
  `1h` count as seconds.
- `contar`: how many presets a plan gets, counting lower plans (`geoplus`, `ultra`, `ultraplus`); `"*"` counts the
  entries of a map. `soma`: the sum of a map's numbers.
- No key yet (a value made of two settings, a file nobody may read): leave `chave` out and say how in `nota`.
- **A difference on purpose**: `"esperado": { "servidor": 10, "motivo": "..." }` (or `"repo"`). The checks then
  print it as expected, with the reason, never as a problem. Example: `contas.porConexao` (the wiki says 5 accounts
  per connection, the server allows 10 because of CGNAT; the owner's choice of 2026-12-05).
- Never a key whose name looks like a password, token or secret: the checks refuse it.

## Adding pages

- **An article**: a new file with `title`, `summary` and `order` (its place in the section). A summary that contains
  ": " goes in quotes.
- **A section**: a folder, its menu name in `pt.ts` (`wiki.sections`), its place in `src/config/wiki.ts`
  (`sectionOrder`) and a block on the front page (`src/pages/wiki/index.astro` or `pais/index.astro`). The test
  fails without the first two, the link check without the third.
- **A tool**: a page under `src/pages/wiki/ferramentas/`, an entry in `tools` (`src/config/wiki.ts`) and its search
  entry in `busca.json.ts`.
- **Renaming a file or rewording a heading** changes an address. Add the old address to `redirects` in
  `astro.config.mjs` and search for links to it; the link check catches the ones inside the site.

## House rules

- Brazilian Portuguese, plain and short, with in-game examples. The cast: Pedro, Rei of Portugal (in Lisboa),
  Ana, the leader of Espanha.
- Country words (as GeoCountries writes them): país, anexar, abandonar, manutenção, banco, terra livre, a chunk,
  líder (its title comes from the government: Rei, Presidente...) / Ministro / Civil / visitante, interruptor, lote,
  área, colônia, aliança, bandeira de guerra, capitular.
- Portuguese commands first (`/pais criar`, `/depositar`); English ones only as "também funciona".
- Money: `₲ 2.000`, `₲ 0,65`. Times: `15:00`.
- Notes are quotes with a bold label: `> **Exemplo:**` (blue), `> **Dica:**` (green), `> **Atenção:**` (amber).
- Links in full, with the slash: `[Câmbio](/wiki/economia/cambio/)`. In a table, `\|` for a `|` in a command.

## The checks

- `npm test` (also inside every build, here and on Cloudflare): every fact has a value, a format and a source;
  every `{{key}}` exists; no key in a heading; every section has a name and a place (`src/content/wiki.test.ts`).
- `npm run build` ends with `scripts/wiki-links.mjs`: every link and `#anchor` inside the built site leads to a
  page, file or heading, and every article is on its front page and in the search. A problem stops the build.
- `node scripts/wiki-fontes.mjs --pastas "D:/;<folder with the GeoAnarchy repo>"` (the lead, before a wiki push):
  compares each fact with our plugins' repositories (GeoAnarchy, GeoCountries, GeoEconomy, GeoUltra, GeoEnchantments) and prints
  OK / DIFERENTE / ESPERADO, the facts kept by hand, and money written by hand that equals a fact (DICA). Exit 1 on
  a difference: change `fatos.json` or the plugin.
- `tools/launch-2026-12-03/wiki_live_values.py` in HQ (the lead only; read-only): the same for the live server's
  CombatLogX, AxGraves and GeoEconomy files (its Lands checks are out of date since the GeoCountries switch). It never
  opens files with passwords or tokens (AuthMe, VentureChat, GeoAnarchy `config.yml`): those facts stay checked by hand.
