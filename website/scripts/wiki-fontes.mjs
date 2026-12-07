// Do the wiki's numbers still match the plugins? Compares every fact in src/data/fatos.json that names a file
// and a key with that file in our plugins' repositories (src/main/resources, or a constant in src/main/java).
// Run it before a wiki push; it reads only the keys it names and prints only their values. Lands and the other
// plugins that are not ours have no repository here: the lead checks those on the live server with
// tools/launch-2026-12-03/wiki_live_values.py (HQ). See WIKI.md, "The checks".
//
//   node scripts/wiki-fontes.mjs --pastas "D:/;C:/Users/<you>/IdeaProjects"
//   node scripts/wiki-fontes.mjs --mapa        every article: address, title, summary and the facts it uses
//
// --pastas (or the WIKI_PASTAS variable) lists the folders that hold the plugin repositories, separated by ";":
// the repository of GeoEconomy is the first <folder>/GeoEconomy that has a src/main folder. At the end it also
// lists money written by hand that equals a fact ("₲ 40" where {{missoes.pais}} may be meant): hints, not errors.
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { parse } from 'yaml';

const fatos = JSON.parse(readFileSync(new URL('../src/data/fatos.json', import.meta.url), 'utf8'));
const wikiDir = new URL('../src/content/wiki/', import.meta.url);
const articles = readdirSync(wikiDir, { recursive: true, encoding: 'utf8' })
  .map((file) => file.replaceAll('\\', '/'))
  .filter((file) => file.endsWith('.md'))
  .sort()
  .map((file) => ({ file, text: readFileSync(new URL(file, wikiDir), 'utf8') }));
const keysIn = (text) => [...new Set([...text.matchAll(/\{\{\s*([A-Za-z0-9.]+)/g)].map((m) => m[1]))];

if (process.argv.includes('--mapa')) {
  const pt = readFileSync(new URL('../src/content/pt.ts', import.meta.url), 'utf8');
  const used = new Set([...keysIn(articles.map((a) => a.text).join('\n')), ...[...pt.matchAll(/fatos?\(?\[?'([A-Za-z0-9.]+)'/g)].map((m) => m[1])]);
  for (const { file, text } of articles) {
    const field = (name) => text.match(new RegExp(`^${name}: *(.*)$`, 'm'))?.[1] ?? '';
    const [wiki, section, slug] = file.replace(/\.md$/, '').split('/');
    console.log(`${wiki === 'jogador' ? `/wiki/${section}/${slug}/` : `/wiki/pais/${section}/${slug}/`}  (${file}, order ${field('order')})`);
    console.log(`  ${field('title')}: ${field('summary')}`);
    const keys = keysIn(text);
    if (keys.length) console.log(`  fatos: ${keys.join(', ')}`);
  }
  const unused = Object.keys(fatos).filter((key) => !used.has(key));
  console.log(`\n${articles.length} artigos. Fatos sem uso nas páginas nem no pt.ts (só conferidos): ${unused.join(', ') || 'nenhum'}`);
  process.exit(0);
}

const at = process.argv.indexOf('--pastas');
const roots = (at > 0 ? process.argv[at + 1] : process.env.WIKI_PASTAS ?? '').split(';').filter(Boolean);
if (!roots.length) {
  console.error('Diga onde estão os repositórios dos plugins: --pastas "D:/;C:/Users/<você>/IdeaProjects" (ou WIKI_PASTAS).');
  process.exit(2);
}

// Never a key that could hold a secret, even by mistake in fatos.json.
const secret = /token|secret|senha|password|passwd|api-?key|private/i;
// The VIP plans, lowest first: a preset of rank "ultra" counts for Geo Ultra and Geo Ultra+.
const ranks = ['geoplus', 'ultra', 'ultraplus'];

const repo = (plugin) => roots.map((root) => join(root, plugin)).find((dir) => existsSync(join(dir, 'src', 'main')));
const files = new Map();
function read(dir, name) {
  const path = join(dir, 'src', 'main', name.endsWith('.java') ? 'java' : 'resources', name);
  if (!files.has(path)) files.set(path, existsSync(path) ? readFileSync(path, 'utf8') : null);
  return files.get(path);
}

/** The key's value in the file, as a number when it is one; undefined when the key is not there. */
function valueOf(text, { arquivo, chave, contar, soma }) {
  if (arquivo.endsWith('.java')) {
    const found = text.match(new RegExp(`\\b${chave}\\s*=\\s*(-?[0-9.]+)`));
    return found ? Number(found[1]) : undefined;
  }
  let node = parse(text);
  for (const part of chave ? chave.split('.') : []) node = node?.[part];
  if (node === undefined || node === null) return undefined;
  const entries = Object.values(node);
  if (soma) return entries.reduce((total, n) => total + Number(n), 0);
  if (contar === '*') return entries.filter((entry) => entry && typeof entry === 'object').length;
  if (contar) return entries.filter((entry) => ranks.includes(entry?.rank) && ranks.indexOf(entry.rank) <= ranks.indexOf(contar)).length;
  return node;
}

const show = (value) => (typeof value === 'number' || typeof value === 'string' ? JSON.stringify(value) : '(não é um número)');
const lines = { ok: [], diferente: [], esperado: [], fora: [], mao: [] };
const fora = new Set();

for (const [key, fato] of Object.entries(fatos)) {
  const { plugin, arquivo, chave = '' } = fato.fonte;
  const where = `${plugin} ${arquivo ?? ''} ${chave}`.trim();
  if (secret.test(chave)) {
    lines.diferente.push(`RECUSADO   ${key}: a chave "${chave}" parece guardar um segredo; tire-a do fatos.json`);
    continue;
  }
  if (!arquivo || (chave === '' && !fato.fonte.contar)) {
    lines.mao.push(`À MÃO      ${key} = ${show(fato.valor)}: ${fato.fonte.nota ?? where}`);
    continue;
  }
  const dir = repo(plugin);
  if (!dir) {
    fora.add(plugin);
    const live = fato.esperado?.servidor === undefined ? '' : `; no servidor fica ${show(fato.esperado.servidor)} de propósito`;
    lines.fora.push(`AO VIVO    ${key} = ${show(fato.valor)} (${where}${live})`);
    continue;
  }
  const text = read(dir, arquivo);
  const found = text === null ? undefined : valueOf(text, fato.fonte);
  if (found === undefined) {
    lines.diferente.push(`SUMIU      ${key}: ${text === null ? 'o arquivo' : 'a chave'} não existe mais (${where})`);
    continue;
  }
  const want = typeof fato.valor === 'number' ? Math.round(fato.valor * (fato.fonte.vezes ?? 1) * 1e6) / 1e6 : fato.valor;
  const expected = fato.esperado?.repo;
  if (expected !== undefined && found === expected) lines.esperado.push(`ESPERADO   ${key}: a wiki diz ${show(want)}, o plugin tem ${show(found)}. ${fato.esperado.motivo}`);
  else if (found === want) lines.ok.push(`OK         ${key} = ${show(found)} (${where})`);
  else lines.diferente.push(`DIFERENTE  ${key}: a wiki diz ${show(want)}, o plugin tem ${show(found)} (${where})`);
}

// Money written by hand that equals a fact: maybe the key was meant.
const money = new Map();
for (const [key, fato] of Object.entries(fatos)) {
  if (fato.formato !== 'geos' || typeof fato.valor !== 'number' || !fato.valor) continue;
  const text = `₲ ${fato.valor.toLocaleString('pt-BR')}`;
  money.set(text, [...(money.get(text) ?? []), key]);
}
const hints = [];
for (const { file, text } of articles) {
  const found = new Map();
  text.split(/\r?\n/).forEach((line, i) => {
    for (const [hit] of line.matchAll(/₲ [0-9.]+(?:,[0-9]+)?(?![0-9])/g)) if (money.has(hit)) found.set(hit, [...(found.get(hit) ?? []), i + 1]);
  });
  const parts = [...found].map(([hit, at]) => `${hit} (linha ${at.join(', ')}: {{${money.get(hit).join('}} ou {{')}}}?)`);
  if (parts.length) hints.push(`DICA       ${file}: ${parts.join('; ')}`);
}

for (const group of ['ok', 'esperado', 'mao', 'fora', 'diferente']) for (const line of lines[group]) console.log(line);
for (const line of hints) console.log(line);
console.log(
  `\n${lines.ok.length} iguais, ${lines.esperado.length} diferenças de propósito, ${lines.diferente.length} problema(s).` +
    ` ${lines.mao.length} sem chave (confira à mão).` +
    (fora.size ? ` ${lines.fora.length} de plugins sem repositório aqui (${[...fora].join(', ')}): confira com o wiki_live_values.py.` : '') +
    (hints.length ? ` ${hints.length} página(s) com ₲ escrito à mão igual a um fato (DICA): use a chave se for o mesmo número.` : ''),
);
if (lines.diferente.length) {
  console.log('Para cada problema: mude o valor em src/data/fatos.json (a wiki inteira muda junto) ou corrija o plugin.');
  process.exit(1);
}
