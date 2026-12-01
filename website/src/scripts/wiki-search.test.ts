// Run with `npm test`: the wiki's search.
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fold, prepare, search, type SearchDoc } from './wiki-search.ts';

const doc = (title: string, summary: string, ...parts: [heading: string, text: string][]): SearchDoc => ({
  title,
  href: '/wiki/',
  where: '',
  summary,
  parts: parts.map(([heading, text]) => ({ id: heading, heading, text })),
});

// "país" is in most of these articles, "guerra" in two.
const wiki = prepare([
  doc('Bebidas', 'As 20 bebidas do servidor.', ['Como funciona', 'São feitas em quatro passos.'], ['O café', 'O Café não tem álcool.']),
  doc('O que é um país', 'Um país é um território.', ['Durante uma guerra', 'Os inimigos podem saquear.']),
  doc('Entrar num país', 'Como entrar num país.'),
  doc('O banco do país', 'O dinheiro do país.'),
  doc('Guerras', 'Como um país ataca outro.', ['Declarar', 'Use /pais war declare.']),
]);
const titles = (query: string) => search(wiki, query).map((hit) => hit.doc.title);

test('accents and capitals do not count, and folding keeps every position', () => {
  assert.equal(fold('País, CAFÉ e ₲ 1,50'), 'pais, cafe e ₲ 1,50');
  assert.deepEqual(titles('cafe'), ['Bebidas']);
  assert.deepEqual(titles('CAFÉ'), ['Bebidas']);
});

test('every word has to be in the article, at the start of a word', () => {
  assert.deepEqual(titles('cafe guerra'), []);
  assert.deepEqual(titles('afé'), []);
  assert.deepEqual(titles('/pais war'), ['Guerras']);
});

test('the title counts more than a heading, a heading more than the summary', () => {
  assert.deepEqual(titles('guerra'), ['Guerras', 'O que é um país']);
  assert.deepEqual(titles('pais'), ['O que é um país', 'Entrar num país', 'O banco do país', 'Guerras']);
});

test('a word few articles have counts for more than one most of them have', () => {
  assert.deepEqual(titles('guerra pais'), ['Guerras', 'O que é um país']);
});

test('a result leads to the heading the words were found under', () => {
  assert.equal(search(wiki, 'bebidas cafe')[0].part?.heading, 'O café');
  assert.equal(search(wiki, 'bebidas')[0].part, undefined);
});

test('little words are left out of a search that has other words', () => {
  assert.deepEqual(titles('como declarar uma guerra'), ['Guerras']);
  // A search of nothing but little words still looks for them.
  assert.deepEqual(titles('um'), ['O que é um país', 'Guerras']);
});
