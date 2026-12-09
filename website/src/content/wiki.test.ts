// Run with `npm test`: the GeoWiki's articles and facts (WIKI.md says what each rule is for).
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { test } from 'node:test';
import { fato, fatos, preencher } from '../scripts/fatos.ts';

const wikiDir = new URL('./wiki/', import.meta.url);
const read = (url: URL) => readFileSync(url, 'utf8');
const articles = readdirSync(wikiDir, { recursive: true, encoding: 'utf8' })
  .map((file) => file.replaceAll('\\', '/'))
  .filter((file) => file.endsWith('.md'));

test('every fact has a value, a known format and where it comes from', () => {
  const formats = ['geos', 'pct', 'numero', 'texto', undefined];
  for (const [key, f] of Object.entries(fatos)) {
    assert.ok(typeof f.valor === 'number' || typeof f.valor === 'string', `${key}: valor`);
    assert.ok(formats.includes(f.formato), `${key}: formato ${f.formato}`);
    assert.ok(f.fonte?.plugin, `${key}: fonte.plugin`);
    if (f.esperado) assert.ok(f.esperado.motivo, `${key}: esperado sem motivo`);
    assert.doesNotThrow(() => fato(key), key);
  }
});

test('facts are written the Brazilian way', () => {
  assert.equal(preencher('{{pais.fundar}} e {{pais.manutencao * 30}}'), '₲ 1.000 e ₲ 600');
  assert.equal(preencher('{{shop.netherita:numero}}'), '50.000');
  assert.equal(preencher('{{guerra.capitulacaoBanco:geos * 500}} ({{guerra.capitulacaoBanco}})'), '₲ 15.000 (30%)');
  assert.equal(preencher('{{pais.renomear}}'), 'grátis');
  assert.throws(() => preencher('{{pais.naoExiste}}'), /Fato desconhecido/);
  assert.throws(() => preencher('{{pais.fundar x 2}}'), /mal escrita/);
});

test('every article uses only known facts, and no heading has one', () => {
  for (const file of articles) {
    const text = read(new URL(file, wikiDir));
    assert.doesNotThrow(() => preencher(text, file), file);
    let fence = false;
    for (const line of text.split(/\r?\n/)) {
      if (line.startsWith('```')) fence = !fence;
      // A heading's words are its address (#a-preparacao-1-hora): a fact there would move the links when it changes.
      if (!fence && /^#{1,6}\s/.test(line)) assert.ok(!line.includes('{{'), `${file}: fato num título: ${line}`);
    }
  }
});

test('every section folder has a name and a place in the menu', () => {
  const pt = read(new URL('./pt.ts', import.meta.url));
  const names = pt.match(/\n {4}sections: \{([^}]*)\}/)?.[1] ?? '';
  const wiki = read(new URL('../config/wiki.ts', import.meta.url));
  for (const file of articles) {
    const [kind, section] = file.split('/');
    assert.match(names, new RegExp(`\\n\\s+${section}:`), `${section}: falta o nome em pt.ts (wiki.sections)`);
    const order = wiki.match(new RegExp(`\\n\\s+${kind}: \\[([^\\]]*)\\]`))?.[1] ?? '';
    assert.ok(order.includes(`'${section}'`), `${kind}/${section}: falta em sectionOrder (src/config/wiki.ts)`);
  }
});
