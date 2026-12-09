// Run with `npm test`: the updates' renderer (atualizacoes.ts) and the update folders in src/content/atualizacoes.
import assert from 'node:assert/strict';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { test } from 'node:test';
import { bloco, escreverIndex, lerIndex, maisNovaPrimeiro, NOME_IMAGEM, problemas, renderizar, VERSAO } from './atualizacoes.ts';

const imagem = (nome: string) => (nome === 'falta.png' ? null : { src: `/f/${nome}`, largura: 800, altura: 400 });
const html = (texto: string) => renderizar(texto, { imagem });

test('the wiki\'s Markdown: headings, emphasis, lists, notes, dividers, tables, code', () => {
  assert.equal(html('## Barcos\n### Remos'), '<h3>Barcos</h3><h4>Remos</h4>');
  assert.equal(html('**a** *b* ***c*** ~~d~~ `/barco`'), '<p><strong>a</strong> <em>b</em> <strong><em>c</em></strong> <del>d</del> <code>/barco</code></p>');
  assert.equal(html('**a *b* c**'), '<p><strong>a <em>b</em> c</strong></p>');
  assert.equal(html('5 * 3 * 2'), '<p>5 * 3 * 2</p>');
  assert.equal(html('uma\nduas'), '<p>uma<br>duas</p>');
  assert.equal(html('- a\n- b\n  - c\n\n1. x\n2. y'), '<ul><li>a</li><li>b<ul><li>c</li></ul></li></ul><ol><li>x</li><li>y</li></ol>');
  assert.equal(html('3. x'), '<ol start="3"><li>x</li></ol>');
  assert.equal(html('> **Dica:** use\n> isto'), '<blockquote class="note tip"><p><strong>Dica:</strong> use<br>isto</p></blockquote>');
  assert.equal(html('> **Atenção:** x'), '<blockquote class="note warning"><p><strong>Atenção:</strong> x</p></blockquote>');
  assert.equal(html('> **Exemplo:** x'), '<blockquote class="note example"><p><strong>Exemplo:</strong> x</p></blockquote>');
  assert.equal(html('> nada'), '<blockquote class="note"><p>nada</p></blockquote>');
  assert.equal(html('a\n\n---\n\nb'), '<p>a</p><hr><p>b</p>');
  assert.equal(html('| a | b |\n|---|---|\n| 1 | x \\| y |'), '<div class="table-box"><table><thead><tr><th> a </th><th> b </th></tr></thead><tbody><tr><td> 1 </td><td> x | y </td></tr></tbody></table></div>');
  assert.equal(html('```\n/barco <nome>\n```'), '<pre><code>/barco &lt;nome&gt;</code></pre>');
  assert.equal(html('[Wiki](/wiki/) [Site](https://geoanarchy.net) [#](#0-5-3)'), '<p><a href="/wiki/">Wiki</a> <a href="https://geoanarchy.net" target="_blank" rel="noopener">Site</a> <a href="#0-5-3">#</a></p>');
  assert.equal(html('\\*não\\* é itálico'), '<p>*não* é itálico</p>');
});

test('colour, glow, gradient, highlight, badge, keys and item names', () => {
  assert.equal(html('[a]{cor=vermelho}'), '<p><span class="cor" style="--ink: #FF5555">a</span></p>');
  assert.equal(html('[a]{cor=#ff8800}'), '<p><span class="cor" style="--ink: #FF8800">a</span></p>');
  assert.equal(html('[a]{cor=#f80}'), '<p><span class="cor" style="--ink: #FF8800">a</span></p>');
  // Too dark for the page: lightened, as the country names are.
  assert.equal(html('[a]{cor=azul-escuro}'), '<p><span class="cor" style="--ink: #8080D5">a</span></p>');
  assert.equal(html('[a]{brilho}'), '<p><span class="brilho">a</span></p>');
  assert.equal(html('[a]{cor=ciano brilho}'), '<p><span class="cor brilho" style="--ink: #55FFFF; --brilho: #55FFFF">a</span></p>');
  assert.equal(html('[a]{brilho=dourado}'), '<p><span class="brilho" style="--brilho: #FFAA00">a</span></p>');
  assert.equal(html('[a]{degrade=vermelho,amarelo}'), '<p><span class="degrade" style="--paint: linear-gradient(90deg, #FF5555, #FFFF55); --ink: #FF5555">a</span></p>');
  assert.equal(html('[a]{degrade=vermelho}'), '<p>a</p>');
  assert.equal(html('[a]{marca}'), '<p><mark>a</mark></p>');
  assert.equal(html('[a]{marca=verde}'), '<p><mark style="--marca: #55FF55">a</mark></p>');
  assert.equal(html('[NOVO]{selo}'), '<p><span class="selo">NOVO</span></p>');
  assert.equal(html('[REMOVIDO]{selo=vermelho}'), '<p><span class="selo" style="--selo: #FF5555">REMOVIDO</span></p>');
  assert.equal(html('[F3]{tecla}'), '<p><kbd>F3</kbd></p>');
  assert.equal(html('[Espada de Diamante]{item cor=ciano}'), '<p><span class="cor item" style="--ink: #55FFFF">Espada de Diamante</span></p>');
  assert.equal(html('[**a** [b]{cor=verde}]{brilho}'), '<p><span class="brilho"><strong>a</strong> <span class="cor" style="--ink: #55FF55">b</span></span></p>');
});

test('pictures: sizes, captions, side by side, and icons inside a sentence', () => {
  assert.equal(html('![Um barco](barco.png){grande}'),
    '<figure class="imagem grande"><img src="/f/barco.png" alt="Um barco" width="800" height="400" loading="lazy" decoding="async"><figcaption>Um barco</figcaption></figure>');
  for (const tamanho of ['pequena', 'media', 'grande', 'toda']) assert.match(html(`![](a.png){${tamanho}}`), new RegExp(`^<figure class="imagem ${tamanho}"><img [^>]+></figure>$`));
  assert.match(html('![](a.png)'), /class="imagem media"/);
  // Text, a picture on its own line, and the text goes on under it.
  assert.match(html('Antes\n![](a.png){grande}\nDepois'), /^<p>Antes<\/p><figure class="imagem grande">.*<\/figure><p>Depois<\/p>$/);
  assert.match(html('![](a.png){pequena} ![](b.png){pequena}'), /^<div class="galeria"><figure class="imagem pequena">.*<\/figure><figure class="imagem pequena">.*<\/figure><\/div>$/);
  assert.equal(html('clique em ![engrenagem](gear.png){icone} e vá'),
    '<p>clique em <img class="icone" src="/f/gear.png" alt="engrenagem" width="800" height="400" loading="lazy" decoding="async"> e vá</p>');
  assert.match(html('![](a.png){icone}'), /^<p><img class="icone"/);
  assert.equal(html('![](falta.png){media}'), '<figure class="imagem media"><span class="falta">Imagem não encontrada: falta.png</span></figure>');
  const comSrcset = renderizar('![](a.png){media}', { imagem: () => ({ src: '/a.webp', srcset: '/a-320.webp 320w', largura: 10, altura: 10 }) });
  assert.match(comSrcset, / srcset="\/a-320.webp 320w" sizes="\(max-width: 480px\) 100vw, 416px"/);
  assert.match(renderizar('a\n![x](a.png){grande}', { imagem, fontes: true }), /<p data-fonte="0">a<\/p><figure class="imagem grande"><img [^>]*data-fonte="2">/);
});

test('nothing unsafe reaches the page', () => {
  assert.equal(html('<script>alert(1)</script>'), '<p>&lt;script&gt;alert(1)&lt;/script&gt;</p>');
  assert.equal(html('<img src=x onerror=alert(1)>'), '<p>&lt;img src=x onerror=alert(1)&gt;</p>');
  assert.equal(html('[a](javascript:alert)'), '<p>a</p>');
  assert.equal(html('[a](data:text/html,x)'), '<p>a</p>');
  assert.equal(html('[a](//mal.example)'), '<p>a</p>');
  assert.equal(html('[a]{cor=red;background:url(x)}'), '<p>a</p>');
  assert.equal(html('[a]{cor="><script>}'), '<p>a</p>');
  assert.equal(html('[a]{onclick=x style=y}'), '<p>a</p>');
  assert.equal(html('![a" onerror="x](a.png){grande}'), '<figure class="imagem grande"><img src="/f/a.png" alt="a&quot; onerror=&quot;x" width="800" height="400" loading="lazy" decoding="async"><figcaption>a&quot; onerror=&quot;x</figcaption></figure>');
  for (const nome of ['../a.png', 'https://mal.example/a.png', 'data:image/png;base64,AA', 'a.svg', 'a.html']) {
    assert.match(html(`![](${nome}){grande}`), /Imagem não encontrada/, nome);
  }
  assert.equal(html('`<b>`'), '<p><code>&lt;b&gt;</code></p>');
});

test('the card, the order and index.md', () => {
  const card = bloco({ versao: '0.5.3', nome: 'Barcos <b>', data: '2026-12-09' }, '<p>x</p>', true);
  assert.equal(card, '<details class="atualizacao card" id="0-5-3" open><summary><h2>GeoAnarchy 0.5.3<span class="nome"> - Barcos &lt;b&gt;</span></h2><time datetime="2026-12-09">09/12/2026</time><span class="seta" aria-hidden="true"></span></summary><div class="corpo prose"><p>x</p></div></details>');
  assert.doesNotMatch(bloco({ versao: '0.6', data: '2026-12-10' }, '', false), / open| - /);
  const lista = [{ versao: '0.5.9', data: '2026-12-01' }, { versao: '0.5.10', data: '2026-12-01' }, { versao: '0.6', data: '2026-12-20' }];
  assert.deepEqual(lista.sort(maisNovaPrimeiro).map((a) => a.versao), ['0.6', '0.5.10', '0.5.9']);
  assert.ok(VERSAO.test('0.5.3') && VERSAO.test('1') && !VERSAO.test('0.5.3 beta') && !VERSAO.test('../x'));
  assert.deepEqual(problemas({ versao: '0.5.3', data: '2026-12-09' }), []);
  assert.equal(problemas({ versao: '', data: '' }).length, 2);
  const arquivo = escreverIndex({ versao: '0.4', nome: 'Barcos "rápidos"', data: '2026-12-09' }, 'Texto\r\n');
  assert.equal(arquivo, '---\nversao: "0.4"\nnome: "Barcos \\"rápidos\\""\ndata: "2026-12-09"\n---\n\nTexto\n');
  assert.deepEqual(lerIndex(arquivo), { versao: '0.4', nome: 'Barcos "rápidos"', data: '2026-12-09', texto: 'Texto' });
  assert.deepEqual(lerIndex('---\nversao: 0.5.3\ndata: 2026-12-09\n---\nOi'), { versao: '0.5.3', nome: undefined, data: '2026-12-09', texto: 'Oi' });
});

// The folders the lead unzips: exactly what the editor exports, so a hand-made mistake stops the build here.
test('every update folder is as the editor writes it', () => {
  const pasta = new URL('../content/atualizacoes/', import.meta.url);
  if (!existsSync(pasta)) return;
  for (const versao of readdirSync(pasta, { withFileTypes: true }).filter((d) => d.isDirectory()).map((d) => d.name)) {
    const arquivos = readdirSync(new URL(`${versao}/`, pasta));
    assert.ok(arquivos.includes('index.md'), `${versao}: falta o index.md`);
    for (const nome of arquivos) assert.ok(nome === 'index.md' || NOME_IMAGEM.test(nome), `${versao}/${nome}: arquivo que não é do editor`);
    const index = lerIndex(readFileSync(new URL(`${versao}/index.md`, pasta), 'utf8'));
    assert.equal(index.versao, versao, `${versao}: a versão do index.md (${index.versao}) não é o nome da pasta`);
    assert.deepEqual(problemas(index), [], versao);
    renderizar(index.texto, { imagem: (nome) => (arquivos.includes(nome) ? { src: nome, largura: 1, altura: 1 } : assert.fail(`${versao}: a imagem ${nome} não está na pasta`)) });
  }
});
