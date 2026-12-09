// The updates (/atualizacoes/): one Markdown file per version, src/content/atualizacoes/<versao>/index.md, with
// its pictures beside it, written with the update editor (src/editor/). This file turns that text into the page's
// HTML; the editor's preview runs the very same code, so what the owner sees there is what the site shows.
//
// The Markdown is the wiki's (headings, bold, italics, lists, links, notes, dividers, tables, code) plus a few
// effects, each written as a bracketed text with its effects in braces:
//   [texto]{cor=vermelho}  [texto]{cor=#ff8800}  [texto]{brilho}  [texto]{brilho=ciano}
//   [texto]{degrade=vermelho,dourado,amarelo}  [texto]{marca}  [texto]{marca=verde}
//   [NOVO]{selo}  [REMOVIDO]{selo=vermelho}  [F3]{tecla}  [Espada de Diamante]{item}
// Effects combine ({cor=ciano brilho}). Colours are the 16 Minecraft names or #RRGGBB, lightened when too dark.
// Pictures: ![legenda](barco.png){grande} on a line of its own is a picture between paragraphs (pequena, media,
// grande, toda), several on one line sit side by side, and one inside a sentence ({icone}) is an icon in the text.
//
// Safe by construction: every character of the text is escaped and only the tags below are written, so no HTML
// or script in the text reaches the page; links go only to http(s), mail or the site itself; pictures only to
// files of the update's own folder. Tested by atualizacoes.test.ts.
import { PALETTE } from './mc-text.ts';
import { data as dataCurta, legivel, pintura } from './paises.ts';

export const TAMANHOS = ['icone', 'pequena', 'media', 'grande', 'toda'] as const;
export type Tamanho = (typeof TAMANHOS)[number];

/** The 16 Minecraft colours by the names the effects use, in the game's order. */
const NOMES = ['preto', 'azul-escuro', 'verde-escuro', 'ciano-escuro', 'vermelho-escuro', 'roxo', 'dourado', 'cinza',
  'cinza-escuro', 'azul', 'verde', 'ciano', 'vermelho', 'rosa', 'amarelo', 'branco'];
export const CORES: Record<string, string> = Object.fromEntries(PALETTE.map((c, i) => [NOMES[i], c.hex]));

/** "0.5.3": one to four numbers. It is the folder's name and, with dots as dashes, the update's address (#0-5-3). */
export const VERSAO = /^\d{1,4}(?:\.\d{1,4}){0,3}$/;
export const DATA = /^\d{4}-\d{2}-\d{2}$/;
/** A picture's file name inside the update's folder. */
export const NOME_IMAGEM = /^[a-z0-9][a-z0-9_-]*\.(?:png|jpe?g|webp)$/i;

export interface Cabecalho {
  versao: string;
  nome?: string;
  /** YYYY-MM-DD */
  data: string;
}

export const ancora = (versao: string) => versao.replaceAll('.', '-');
export const titulo = (c: Cabecalho) => `GeoAnarchy ${c.versao}${c.nome ? ` - ${c.nome}` : ''}`;

/** Newest first: by date, then by version (0.5.10 after 0.5.9). */
export function maisNovaPrimeiro(a: Cabecalho, b: Cabecalho): number {
  if (a.data !== b.data) return a.data < b.data ? 1 : -1;
  const [x, y] = [a, b].map((c) => c.versao.split('.').map(Number));
  for (let i = 0; i < Math.max(x.length, y.length); i++) if ((x[i] ?? 0) !== (y[i] ?? 0)) return (y[i] ?? 0) - (x[i] ?? 0);
  return 0;
}

/** What is wrong with an update's version or date, in the owner's words; empty when nothing. */
export function problemas(c: Cabecalho): string[] {
  const erros: string[] = [];
  if (!VERSAO.test(c.versao)) erros.push('Escreva a versão só com números e pontos, como 0.5.3.');
  if (!DATA.test(c.data) || Number.isNaN(Date.parse(c.data))) erros.push('Escolha a data da atualização.');
  return erros;
}

/** index.md: the settings between --- lines (quoted, so 0.4 stays text), then the text. */
export function escreverIndex(c: Cabecalho, texto: string): string {
  const linhas = ['---', `versao: ${JSON.stringify(c.versao.trim())}`];
  if (c.nome?.trim()) linhas.push(`nome: ${JSON.stringify(c.nome.trim())}`);
  linhas.push(`data: ${JSON.stringify(c.data)}`, '---');
  return `${linhas.join('\n')}\n\n${texto.replace(/\r\n?/g, '\n').trim()}\n`;
}

/** The other way round, for the editor's "Abrir": also reads a file written by hand. */
export function lerIndex(arquivo: string): Cabecalho & { texto: string } {
  const topo = /^﻿?---\r?\n([\s\S]*?)\r?\n---[ \t]*(?:\r?\n|$)/.exec(arquivo);
  const campos: Record<string, string> = {};
  for (const linha of (topo?.[1] ?? '').split(/\r?\n/)) {
    const campo = /^(\w+):\s*(.*?)\s*$/.exec(linha);
    if (!campo) continue;
    let valor = campo[2];
    if (valor.startsWith('"')) {
      try {
        valor = JSON.parse(valor);
      } catch {
        valor = valor.replace(/^"|"$/g, '');
      }
    } else if (valor.startsWith("'") && valor.endsWith("'")) valor = valor.slice(1, -1).replaceAll("''", "'");
    campos[campo[1]] = valor;
  }
  const texto = (topo ? arquivo.slice(topo[0].length) : arquivo).replace(/\r\n?/g, '\n').replace(/^\n+/, '').trimEnd();
  return { versao: campos.versao ?? '', nome: campos.nome || undefined, data: campos.data ?? '', texto };
}

/** A picture as the page shows it: the site's optimised copies, or the editor's own file. */
export interface Imagem {
  src: string;
  srcset?: string;
  largura: number;
  altura: number;
}

export interface Opcoes {
  /** The picture with this file name in the update's folder; null when there is none. */
  imagem: (nome: string) => Imagem | null;
  /** The editor's preview: every block and picture says where it starts in the text (data-fonte). */
  fontes?: boolean;
}

/** The update's card: its title and date as the header that opens and closes it, then the text. */
export function bloco(c: Cabecalho, corpo: string, aberto: boolean): string {
  const nome = c.nome ? `<span class="nome"> - ${esc(c.nome)}</span>` : '';
  return `<details class="atualizacao card" id="${esc(ancora(c.versao))}"${aberto ? ' open' : ''}>`
    + `<summary><h2>GeoAnarchy ${esc(c.versao)}${nome}</h2>`
    + `<time datetime="${esc(c.data)}">${esc(dataCurta(c.data))}</time><span class="seta" aria-hidden="true"></span></summary>`
    + `<div class="corpo prose">${corpo}</div></details>`;
}

/** The update's text as HTML. */
export function renderizar(texto: string, opcoes: Opcoes): string {
  let o = 0;
  const linhas = texto.replace(/\r\n?/g, '\n').split('\n').map((t) => {
    const linha = { t, o };
    o += t.length + 1;
    return linha;
  });
  return blocos(linhas, opcoes);
}

// ---------------------------------------------------------------------------------------------------------------

/** A line of the text and where it starts in it. */
interface Linha {
  t: string;
  o: number;
}
/** Text over several lines, and where each of its characters is in the whole text. */
interface Trecho {
  t: string;
  o: (i: number) => number;
}

const esc = (texto: string) => texto.replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]!);
const semAcento = (texto: string) => texto.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
const parte = (l: Linha, desde: number): Linha => ({ t: l.t.slice(desde), o: l.o + desde });
const recuo = (t: string) => t.length - t.trimStart().length;

const CERCA = /^ {0,3}```/;
const TITULO = /^ {0,3}(#{1,3})[ \t]+(.*?)[ \t]*$/;
const DIVISOR = /^ {0,3}([-*_])(?:[ \t]*\1){2,}[ \t]*$/;
const CITACAO = /^ {0,3}> ?/;
const ITEM = /^([ \t]*)([-*+]|\d{1,9}[.)])(?:[ \t]+|$)/;
const SEPARADOR = /^[ \t]*\|?[ \t]*:?-+:?[ \t]*(?:\|[ \t]*:?-+:?[ \t]*)*\|?[ \t]*$/;
const NOTAS: Record<string, string> = { dica: 'tip', atencao: 'warning', exemplo: 'example' };

const tabela = (ls: Linha[], i: number) => ls[i].t.includes('|') && i + 1 < ls.length && ls[i + 1].t.includes('|') && SEPARADOR.test(ls[i + 1].t);
const comecaBloco = (ls: Linha[], i: number) => {
  const t = ls[i].t;
  return CERCA.test(t) || TITULO.test(t) || DIVISOR.test(t) || CITACAO.test(t) || ITEM.test(t) || tabela(ls, i) || soImagens(t) !== null;
};

function juntar(ls: Linha[]): Trecho {
  const inicios: number[] = [];
  let p = 0;
  for (const l of ls) {
    inicios.push(p);
    p += l.t.length + 1;
  }
  return {
    t: ls.map((l) => l.t).join('\n'),
    o: (i) => {
      let k = 0;
      while (k + 1 < inicios.length && inicios[k + 1] <= i) k++;
      return ls[k].o + i - inicios[k];
    },
  };
}

function blocos(ls: Linha[], op: Opcoes): string {
  const fonte = (o: number) => (op.fontes ? ` data-fonte="${o}"` : '');
  let html = '';
  let i = 0;
  while (i < ls.length) {
    const { t, o } = ls[i];
    if (!t.trim()) {
      i++;
      continue;
    }
    if (CERCA.test(t)) {
      let fim = i + 1;
      while (fim < ls.length && !CERCA.test(ls[fim].t)) fim++;
      html += `<pre${fonte(o)}><code>${esc(ls.slice(i + 1, fim).map((l) => l.t).join('\n'))}</code></pre>`;
      i = fim + 1;
      continue;
    }
    const titulo = TITULO.exec(t);
    if (titulo) {
      // The update's own title is the card's h2, so its headings start at h3.
      const tag = titulo[1].length === 3 ? 'h4' : 'h3';
      html += `<${tag}${fonte(o)}>${linha(parte(ls[i], t.indexOf(titulo[2], titulo[1].length)), op)}</${tag}>`;
      i++;
      continue;
    }
    if (DIVISOR.test(t)) {
      html += `<hr${fonte(o)}>`;
      i++;
      continue;
    }
    if (CITACAO.test(t)) {
      const dentro: Linha[] = [];
      for (; i < ls.length && CITACAO.test(ls[i].t); i++) dentro.push(parte(ls[i], CITACAO.exec(ls[i].t)![0].length));
      // A note like the wiki's: "> **Dica:** ..." green, "> **Atenção:**" amber, "> **Exemplo:**" blue.
      const rotulo = /^\s*\*\*([^*:]+)/.exec(dentro.find((l) => l.t.trim())?.t ?? '')?.[1];
      const tipo = rotulo ? NOTAS[semAcento(rotulo.trim())] : undefined;
      html += `<blockquote class="note${tipo ? ` ${tipo}` : ''}"${fonte(o)}>${blocos(dentro, op)}</blockquote>`;
      continue;
    }
    if (ITEM.test(t)) {
      const [lista, fim] = listar(ls, i, op);
      html += lista;
      i = fim;
      continue;
    }
    if (tabela(ls, i)) {
      const celulas = (l: Linha, tag: string) => `<tr>${dividir(l).map((c) => `<${tag}>${linha(c, op)}</${tag}>`).join('')}</tr>`;
      let corpo = '';
      let fim = i + 2;
      for (; fim < ls.length && ls[fim].t.includes('|') && ls[fim].t.trim(); fim++) corpo += celulas(ls[fim], 'td');
      html += `<div class="table-box"${fonte(o)}><table><thead>${celulas(ls[i], 'th')}</thead><tbody>${corpo}</tbody></table></div>`;
      i = fim;
      continue;
    }
    const imagens = soImagens(t);
    if (imagens) {
      html += figuras(imagens, o, op);
      i++;
      continue;
    }
    const paragrafo: Linha[] = [];
    for (; i < ls.length && ls[i].t.trim() && !(paragrafo.length && comecaBloco(ls, i)); i++) paragrafo.push(ls[i]);
    html += `<p${fonte(o)}>${trecho(juntar(paragrafo), op)}</p>`;
  }
  return html;
}

/** A list from line i: its items, each with what is indented under it (more text, a list inside). */
function listar(ls: Linha[], i: number, op: Opcoes): [string, number] {
  const primeiro = ITEM.exec(ls[i].t)!;
  const margem = primeiro[1].length;
  const numerada = /\d/.test(primeiro[2]);
  let itens = '';
  while (i < ls.length) {
    const item = ITEM.exec(ls[i].t);
    if (!item || item[1].length !== margem || /\d/.test(item[2]) !== numerada) break;
    const dele: Linha[] = [parte(ls[i], item[0].length)];
    const inicio = ls[i].o;
    for (i++; i < ls.length; i++) {
      const l = ls[i];
      if (!l.t.trim()) {
        let j = i;
        while (j < ls.length && !ls[j].t.trim()) j++;
        if (j === ls.length || recuo(ls[j].t) <= margem) break;
        dele.push({ t: '', o: l.o });
      } else if (recuo(l.t) > margem) {
        dele.push(parte(l, Math.min(recuo(l.t), item[0].length)));
      } else if (ITEM.test(l.t) || comecaBloco(ls, i)) {
        break;
      } else {
        dele.push(l);
      }
    }
    // The item's first lines are its text; a list or note under them is laid out as blocks.
    let k = 1;
    while (k < dele.length && dele[k].t.trim() && !comecaBloco(dele, k)) k++;
    itens += `<li${op.fontes ? ` data-fonte="${inicio}"` : ''}>${trecho(juntar(dele.slice(0, k)), op)}${blocos(dele.slice(k), op)}</li>`;
  }
  const inicio = numerada ? parseInt(primeiro[2], 10) : 1;
  return [numerada ? `<ol${inicio !== 1 ? ` start="${inicio}"` : ''}>${itens}</ol>` : `<ul>${itens}</ul>`, i];
}

/** A table row's cells; "\|" is a | inside a cell. */
function dividir(l: Linha): Linha[] {
  const celulas: Linha[] = [];
  let inicio = 0;
  for (let k = 0; k <= l.t.length; k++) {
    if (k < l.t.length && (l.t[k] !== '|' || l.t[k - 1] === '\\')) continue;
    celulas.push({ t: l.t.slice(inicio, k), o: l.o + inicio });
    inicio = k + 1;
  }
  if (!celulas[0].t.trim()) celulas.shift();
  if (celulas.length && !celulas[celulas.length - 1].t.trim()) celulas.pop();
  return celulas;
}

// ---------------------------------------------------------------------------------------------------------------
// Inside a paragraph.

interface Img {
  alt: string;
  nome: string;
  tamanho: Tamanho;
  /** Where its "!" is in the text. */
  ini: number;
  fim: number;
}

/** The "]" that closes the "[" at i, or -1. */
export function fecha(t: string, i: number, ate = t.length): number {
  let fundo = 0;
  for (let k = i; k < ate; k++) {
    if (t[k] === '\\') k++;
    else if (t[k] === '[') fundo++;
    else if (t[k] === ']' && --fundo === 0) return k;
  }
  return -1;
}

/** The picture written at i, ![legenda](nome){tamanho}, or null. */
export function imagemEm(t: string, i: number, ate = t.length): Img | null {
  if (t[i] !== '!' || t[i + 1] !== '[') return null;
  const j = fecha(t, i + 1, ate);
  if (j < 0 || t[j + 1] !== '(') return null;
  const k = t.indexOf(')', j + 2);
  if (k < 0 || k >= ate) return null;
  let fim = k + 1;
  let tamanho: Tamanho = 'media';
  if (t[fim] === '{') {
    const z = t.indexOf('}', fim);
    if (z > 0 && z < ate && !t.slice(fim, z).includes('\n')) {
      const pedido = t.slice(fim + 1, z).split(/\s+/).map(semAcento).find((p): p is Tamanho => (TAMANHOS as readonly string[]).includes(p));
      if (pedido) tamanho = pedido;
      fim = z + 1;
    }
  }
  return { alt: t.slice(i + 2, j).replace(/\\(.)/g, '$1'), nome: t.slice(j + 2, k).trim(), tamanho, ini: i, fim };
}

/** The pictures of a line that holds nothing else, unless they are all icons (those stay in the text). */
function soImagens(t: string): Img[] | null {
  const achadas: Img[] = [];
  let i = recuo(t);
  while (i < t.length) {
    const img = imagemEm(t, i);
    if (!img) return null;
    achadas.push(img);
    i = img.fim + recuo(t.slice(img.fim));
  }
  return achadas.some((img) => img.tamanho !== 'icone') ? achadas : null;
}

// How wide each size is on the page (atualizacoes.css), for the browser to pick the right copy.
const LARGURAS: Record<Tamanho, string> = {
  icone: '48px',
  pequena: '256px',
  media: '(max-width: 480px) 100vw, 416px',
  grande: '(max-width: 640px) 100vw, 576px',
  toda: '(max-width: 900px) 100vw, 800px',
};

function img(i: Img, classe: string, sizes: string, op: Opcoes, o: number): string {
  const achada = NOME_IMAGEM.test(i.nome) ? op.imagem(i.nome) : null;
  const fonte = op.fontes ? ` data-fonte="${o}"` : '';
  if (!achada) return `<span class="falta"${fonte}>Imagem não encontrada: ${esc(i.nome)}</span>`;
  const srcset = achada.srcset ? ` srcset="${esc(achada.srcset)}" sizes="${sizes}"` : '';
  return `<img${classe} src="${esc(achada.src)}"${srcset} alt="${esc(i.alt)}" width="${achada.largura}" height="${achada.altura}" loading="lazy" decoding="async"${fonte}>`;
}

/** One picture between paragraphs, or a few side by side; the text under a picture is its caption. */
function figuras(imagens: Img[], o: number, op: Opcoes): string {
  const galeria = imagens.length > 1;
  const uma = (i: Img) => {
    const tamanho = i.tamanho === 'icone' ? 'pequena' : i.tamanho;
    const legenda = i.alt.trim() ? `<figcaption>${esc(i.alt.trim())}</figcaption>` : '';
    return `<figure class="imagem ${tamanho}">${img(i, '', galeria ? '(max-width: 560px) 50vw, 400px' : LARGURAS[tamanho], op, o + i.ini)}${legenda}</figure>`;
  };
  return galeria ? `<div class="galeria">${imagens.map(uma).join('')}</div>` : uma(imagens[0]);
}

/** A link only to the web, mail or a page of the site; anything else (javascript:, data:...) stays plain text. */
function seguro(url: string): string | null {
  return /^(?:https?:\/\/|mailto:)[^\s]+$/i.test(url) || /^(?:\/(?!\/)|#)[^\s]*$/.test(url) ? url : null;
}

interface Efeitos {
  cor?: string;
  degrade?: string[];
  brilho?: string | true;
  marca?: string | true;
  selo?: string | true;
  tecla?: boolean;
  item?: boolean;
}

/** A Minecraft colour's name or #RRGGBB (#RGB), made readable on the dark page; null for anything else. */
export function cor(valor: string): string | null {
  const v = semAcento(valor.trim());
  const hex = CORES[v] ?? (/^#[0-9a-f]{6}$/.test(v) ? v : /^#[0-9a-f]{3}$/.test(v) ? `#${[...v.slice(1)].map((c) => c + c).join('')}` : null);
  return hex ? legivel(hex) : null;
}

/** "cor=vermelho brilho" as effects. Unknown words, and colours that are not colours, are left out. */
export function efeitos(texto: string): Efeitos {
  const e: Efeitos = {};
  for (const palavra of texto.trim().split(/\s+/)) {
    const igual = palavra.indexOf('=');
    const chave = semAcento(igual < 0 ? palavra : palavra.slice(0, igual));
    const valor = igual < 0 ? '' : palavra.slice(igual + 1);
    const corOuSim = () => (valor ? cor(valor) ?? true : true);
    if (chave === 'cor') e.cor = cor(valor) ?? e.cor;
    else if (chave === 'degrade') {
      const cores = valor.split(',').map(cor).filter((c): c is string => c !== null);
      if (cores.length >= 2) e.degrade = cores.slice(0, 4);
    } else if (chave === 'brilho') e.brilho = corOuSim();
    else if (chave === 'marca') e.marca = corOuSim();
    else if (chave === 'selo') e.selo = corOuSim();
    else if (chave === 'tecla') e.tecla = true;
    else if (chave === 'item') e.item = true;
  }
  return e;
}

function vestir(html: string, e: Efeitos): string {
  const classes: string[] = [];
  const estilo: string[] = [];
  if (e.degrade) {
    classes.push('degrade');
    estilo.push(pintura(e.degrade));
  } else if (e.cor) {
    classes.push('cor');
    estilo.push(`--ink: ${e.cor}`);
  }
  if (e.brilho) {
    classes.push('brilho');
    const de = e.brilho === true ? e.degrade?.[0] ?? e.cor : e.brilho;
    if (de) estilo.push(`--brilho: ${de}`);
  }
  if (e.item) classes.push('item');
  if (e.selo) {
    classes.push('selo');
    if (e.selo !== true) estilo.push(`--selo: ${e.selo}`);
  }
  if (classes.length || e.tecla) {
    const tag = e.tecla ? 'kbd' : 'span';
    html = `<${tag}${classes.length ? ` class="${classes.join(' ')}"` : ''}${estilo.length ? ` style="${esc(estilo.join('; '))}"` : ''}>${html}</${tag}>`;
  }
  return e.marca ? `<mark${e.marca === true ? '' : ` style="--marca: ${esc(e.marca)}"`}>${html}</mark>` : html;
}

const linha = (l: Linha, op: Opcoes) => trecho({ t: l.t, o: (i) => l.o + i }, op);
const trecho = (tr: Trecho, op: Opcoes) => inline(tr.t, 0, tr.t.length, tr.o, op);

/** Where the run of `marca` that closes an emphasis opened before `desde` ends, or -1. */
function fechaEnfase(t: string, desde: number, ate: number, largura: number): number {
  for (let k = desde + 1; k < ate; k++) {
    if (t[k] === '\\') {
      k++;
      continue;
    }
    if (t[k] === '`') {
      const fim = t.indexOf('`', k + 1);
      if (fim > 0 && fim < ate) k = fim;
      continue;
    }
    if (t[k] !== '*') continue;
    let n = 1;
    while (k + n < ate && t[k + n] === '*') n++;
    // A closing run follows a letter; ** closes bold, an odd run closes italics.
    if (!/\s/.test(t[k - 1]) && (largura === 2 ? n >= 2 : n % 2 === 1)) return k + n - largura;
    k += n - 1;
  }
  return -1;
}

function inline(t: string, a: number, b: number, o: (i: number) => number, op: Opcoes): string {
  let html = '';
  let i = a;
  while (i < b) {
    const c = t[i];
    if (c === '\\' && i + 1 < b && /[\\`*_{}[\]()#+\-.!|~>]/.test(t[i + 1])) {
      html += esc(t[i + 1]);
      i += 2;
      continue;
    }
    if (c === '\n') {
      html += '<br>';
      i++;
      continue;
    }
    if (c === '`') {
      const fim = t.indexOf('`', i + 1);
      if (fim > i + 1 && fim < b) {
        html += `<code>${esc(t.slice(i + 1, fim))}</code>`;
        i = fim + 1;
        continue;
      }
    }
    if (c === '*') {
      let n = 1;
      while (i + n < b && t[i + n] === '*') n++;
      const largura = n >= 2 ? 2 : 1;
      const fim = /\s/.test(t[i + largura] ?? ' ') ? -1 : fechaEnfase(t, i + largura, b, largura);
      if (fim > 0) {
        const tag = largura === 2 ? 'strong' : 'em';
        html += `<${tag}>${inline(t, i + largura, fim, o, op)}</${tag}>`;
        i = fim + largura;
      } else {
        html += '*'.repeat(n);
        i += n;
      }
      continue;
    }
    if (c === '~' && t[i + 1] === '~') {
      const fim = t.indexOf('~~', i + 3);
      if (fim > 0 && fim + 2 <= b) {
        html += `<del>${inline(t, i + 2, fim, o, op)}</del>`;
        i = fim + 2;
        continue;
      }
    }
    if (c === '!') {
      const imagem = imagemEm(t, i, b);
      if (imagem) {
        // Inside a sentence every picture is an icon in the line.
        const sizes = '48px';
        html += img(imagem, ' class="icone"', sizes, op, o(i));
        i = imagem.fim;
        continue;
      }
    }
    if (c === '[') {
      const j = fecha(t, i, b);
      const fim = j < 0 ? -1 : t.indexOf(t[j + 1] === '(' ? ')' : '}', j + 2);
      if (j > 0 && fim > 0 && fim < b && (t[j + 1] === '(' || t[j + 1] === '{')) {
        const dentro = inline(t, i + 1, j, o, op);
        if (t[j + 1] === '(') {
          const href = seguro(t.slice(j + 2, fim).trim());
          const fora = href && /^https?:/i.test(href) ? ' target="_blank" rel="noopener"' : '';
          html += href ? `<a href="${esc(href)}"${fora}>${dentro}</a>` : dentro;
        } else {
          html += vestir(dentro, efeitos(t.slice(j + 2, fim)));
        }
        i = fim + 1;
        continue;
      }
    }
    html += esc(c);
    i++;
  }
  return html;
}
