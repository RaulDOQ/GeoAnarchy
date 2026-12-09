// The update editor: one HTML file the owner opens from disk, offline (`npm run editor` builds it from editor.html,
// editor.css and this file). The text on the left is the update's index.md; the preview on the right is drawn by
// the site's own code and styles (src/scripts/atualizacoes.ts, src/styles/), so it is what the page will show.
// The toolbar only writes the marks of that text. The draft lives in the browser's storage (IndexedDB);
// "Exportar .zip" writes the folder the site needs (zip.ts).
import './editor.css';
import previaCss from './previa.css?inline';
import { bloco, CORES, cor, fecha, imagemEm, problemas, renderizar, VERSAO, type Cabecalho, type Tamanho } from '../scripts/atualizacoes.ts';
import { abrirPacote, criarZip, imagensUsadas, lerZip, pacote, type Arquivo } from './zip.ts';

const $ = <T extends HTMLElement = HTMLElement>(id: string) => document.getElementById(id) as T;
const ta = $<HTMLTextAreaElement>('texto');
const campos = { versao: $<HTMLInputElement>('versao'), nome: $<HTMLInputElement>('nome'), data: $<HTMLInputElement>('data') };
const previa = $<HTMLIFrameElement>('previa');
const moldura = $('moldura');
const painel = $('painel');
const legenda = $<HTMLInputElement>('painel-legenda');
const menu = $('menu');

interface Foto {
  blob: Blob;
  url: string;
  largura: number;
  altura: number;
}
const fotos = new Map<string, Foto>();
/** Where the picture whose panel is open starts in the text. */
let selecionada: number | null = null;
let largura: 'celular' | 'computador' = 'computador';

const hoje = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};
const cabecalho = (): Cabecalho => ({ versao: campos.versao.value.trim(), nome: campos.nome.value.trim() || undefined, data: campos.data.value });

function aviso(texto: string, erro = false) {
  $('aviso-texto').textContent = texto;
  $('aviso').classList.toggle('erro', erro);
  $('aviso').hidden = false;
}
function estado(texto: string, erro = false) {
  $('estado').textContent = texto;
  $('estado').classList.toggle('erro', erro);
}

// ---------------------------------------------------------------------------------------------------------------
// The preview.

previa.srcdoc = `<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><style>${previaCss}</style></head>`
  + '<body><main class="container folha"><div class="atualizacoes" id="conteudo"></div></main></body></html>';

let quadro = 0;
function desenhar() {
  quadro = 0;
  const alvo = previa.contentDocument?.getElementById('conteudo');
  if (!alvo) return;
  const aberto = alvo.querySelector('details')?.open ?? true;
  const c = cabecalho();
  const corpo = renderizar(ta.value, {
    imagem: (nome) => {
      const f = fotos.get(nome);
      return f ? { src: f.url, largura: f.largura, altura: f.altura } : null;
    },
    fontes: true,
  });
  alvo.innerHTML = bloco({ ...c, versao: c.versao || '?', data: c.data || hoje() }, corpo, aberto);
  if (selecionada !== null) alvo.querySelector(`.prose [data-fonte="${selecionada}"]:is(img, .falta)`)?.classList.add('selecionada');
}
const redesenhar = () => (quadro ||= requestAnimationFrame(desenhar));

previa.addEventListener('load', () => {
  const doc = previa.contentDocument!;
  doc.addEventListener('click', (e) => {
    const alvo = e.target as Element;
    if (alvo.closest('a')) e.preventDefault();
    const foto = alvo.closest('[data-fonte]:is(img, .falta)');
    if (foto) return abrirPainel(Number(foto.getAttribute('data-fonte')));
    fecharPainel();
    const trecho = alvo.closest('summary') ? null : alvo.closest('[data-fonte]');
    if (trecho) {
      // A click on the preview puts the cursor at that place of the text.
      const o = Number(trecho.getAttribute('data-fonte'));
      ta.focus();
      ta.setSelectionRange(o, o);
      ta.blur();
      ta.focus();
    }
  });
  soltarArquivos(doc);
  desenhar();
});

function ajustar() {
  const { clientWidth: w, clientHeight: h } = moldura;
  moldura.classList.toggle('celular', largura === 'celular');
  // The computer view is at least 1024 pixels wide, shrunk to fit; the phone view is 390.
  const escala = largura === 'celular' ? 1 : Math.min(1, w / 1024);
  previa.style.width = `${largura === 'celular' ? 390 : Math.max(w, 1024)}px`;
  previa.style.height = `${h / escala}px`;
  previa.style.transform = escala < 1 ? `scale(${escala})` : '';
}
new ResizeObserver(ajustar).observe(moldura);
document.querySelectorAll<HTMLButtonElement>('[data-largura]').forEach((botao) => botao.addEventListener('click', () => {
  largura = botao.dataset.largura as typeof largura;
  document.querySelectorAll('[data-largura]').forEach((b) => b.setAttribute('aria-pressed', String(b === botao)));
  ajustar();
}));

// ---------------------------------------------------------------------------------------------------------------
// Changing the text. Edits go through the browser's own typing, so Ctrl+Z undoes them.

function trocar(ini: number, fim: number, novo: string, selIni = ini + novo.length, selFim = selIni) {
  ta.focus();
  ta.setSelectionRange(ini, fim);
  const feito = novo ? document.execCommand('insertText', false, novo) : ini === fim || document.execCommand('delete');
  if (!feito) ta.setRangeText(novo, ini, fim);
  ta.setSelectionRange(selIni, selFim);
  mudou();
}
const selecao = () => ({ a: ta.selectionStart, b: ta.selectionEnd, v: ta.value });
/** The selection without the spaces at its ends (a double click also takes the space after a word). */
function aparada() {
  let { a, b, v } = selecao();
  while (a < b && /\s/.test(v[a])) a++;
  while (b > a && /\s/.test(v[b - 1])) b--;
  return { a, b, v };
}
function linhasDaSelecao() {
  const { a, b, v } = selecao();
  const ini = v.lastIndexOf('\n', a - 1) + 1;
  let fim = v.indexOf('\n', b > a && v[b - 1] === '\n' ? b - 1 : b);
  if (fim < 0) fim = v.length;
  return { ini, fim, linhas: v.slice(ini, fim).split('\n') };
}

/** Bold, italics, strike or a command: on, or off when the selection already has it. */
function marcar(m: string) {
  let { a, b, v } = aparada();
  if (b - a > 2 * m.length && v.startsWith(m, a) && v.slice(b - m.length, b) === m) {
    a += m.length;
    b -= m.length;
  }
  let antes = 0;
  while (a - antes > 0 && v[a - antes - 1] === m[0]) antes++;
  let depois = 0;
  while (b + depois < v.length && v[b + depois] === m[0]) depois++;
  const n = Math.min(antes, depois);
  const tem = m === '**' ? n >= 2 : m === '*' ? n % 2 === 1 : n >= m.length;
  if (tem) return trocar(a - m.length, b + m.length, v.slice(a, b), a - m.length, b - m.length);
  const texto = a === b ? 'texto' : v.slice(a, b);
  trocar(a, b, m + texto + m, a + m.length, a + m.length + texto.length);
}

/** Headings, lists and quotes: put on every selected line, or taken off when they all have it. */
function prefixar(prefixo: string) {
  const { ini, fim, linhas } = linhasDaSelecao();
  const marca = prefixo.startsWith('#') ? /^#{1,3} +/ : prefixo === '> ' ? /^> ?/ : /^(?:[-*+]|\d+[.)]) +/;
  const igual = (l: string) => (prefixo === '1. ' ? /^\s*\d+[.)] /.test(l) : prefixo === '- ' ? /^\s*[-*+] /.test(l) : l.startsWith(prefixo));
  const cheias = linhas.filter((l) => l.trim());
  const tirar = cheias.length > 0 && cheias.every(igual);
  let n = 0;
  const novas = linhas.map((l) => {
    if (!l.trim() && linhas.length > 1) return l;
    const recuo = prefixo.endsWith('. ') || prefixo === '- ' ? /^\s*/.exec(l)![0] : '';
    const resto = l.slice(recuo.length).replace(marca, '');
    return tirar ? recuo + resto : recuo + (prefixo === '1. ' ? `${++n}. ` : prefixo) + resto;
  }).join('\n');
  trocar(ini, fim, novas, ini, ini + novas.length);
}

/** A note box like the wiki's: "> **Dica:** ...". */
function caixa(rotulo: string) {
  const { ini, fim, linhas } = linhasDaSelecao();
  const rotuloAntigo = /^\*\*(?:Dica|Atenção|Exemplo|Nota):\*\* ?/;
  const novas = linhas.map((l, i) => {
    const resto = l.replace(/^> ?/, '').replace(rotuloAntigo, '');
    return `> ${i === 0 && rotulo ? `**${rotulo}:** ` : ''}${resto}`;
  }).join('\n');
  trocar(ini, fim, novas, ini + novas.split('\n')[0].length);
}

/** A block of its own (picture, divider, table), with a blank line before and after it. */
function inserirBloco(texto: string) {
  const { a, b, v } = selecao();
  const antes = v.slice(0, a);
  const depois = v.slice(b);
  const pre = !antes.trim() ? '' : antes.endsWith('\n\n') ? '' : antes.endsWith('\n') ? '\n' : '\n\n';
  const pos = depois.startsWith('\n\n') ? '' : depois.startsWith('\n') ? '\n' : '\n\n';
  trocar(a, b, pre + texto + pos, a + pre.length + texto.length + pos.length);
}
function inserir(texto: string) {
  const { a, b, v } = selecao();
  const pre = a > 0 && !/\s/.test(v[a - 1]) ? ' ' : '';
  const pos = b < v.length && !/\s/.test(v[b]) ? ' ' : '';
  trocar(a, b, pre + texto + pos);
}

// The effects: [texto]{cor=vermelho brilho}.
interface Trecho {
  ini: number;
  textoIni: number;
  textoFim: number;
  attrIni: number;
  attrFim: number;
  fim: number;
}
function trechos(v: string): Trecho[] {
  const lista: Trecho[] = [];
  for (let k = v.indexOf('['); k >= 0; k = v.indexOf('[', k + 1)) {
    if (v[k - 1] === '!' || v[k - 1] === '\\') continue;
    const j = fecha(v, k);
    const z = j < 0 || v[j + 1] !== '{' ? -1 : v.indexOf('}', j + 2);
    if (z > 0 && !v.slice(j + 2, z).includes('\n')) lista.push({ ini: k, textoIni: k + 1, textoFim: j, attrIni: j + 2, attrFim: z, fim: z + 1 });
  }
  return lista;
}
const temEfeito = (attrs: string, chave: string) => attrs.split(/\s+/).some((p) => p.split('=')[0] === chave);
/** The innermost [..]{..} around the selection (with this effect, if one is named). */
function trechoEm(a: number, b: number, chave?: string) {
  const v = ta.value;
  return trechos(v)
    .filter((t) => t.ini <= a && b <= t.fim && (!chave || temEfeito(v.slice(t.attrIni, t.attrFim), chave)))
    .sort((x, y) => y.ini - x.ini)[0];
}
function comEfeito(attrs: string, chave: string, valor: string | null) {
  const palavras = attrs.split(/\s+/).filter((p) => p && p.split('=')[0] !== chave);
  if (valor !== null) palavras.push(valor ? `${chave}=${valor}` : chave);
  return palavras.join(' ');
}
function reescrever(t: Trecho, attrs: string) {
  const v = ta.value;
  if (attrs.trim()) return trocar(t.attrIni, t.attrFim, attrs, t.textoIni, t.textoFim);
  const texto = v.slice(t.textoIni, t.textoFim);
  trocar(t.ini, t.fim, texto, t.ini, t.ini + texto.length);
}
/**
 * Puts an effect on the selection (valor '' for one with no colour), or takes it off (valor null). A selection
 * that is a whole effect's text (or just the cursor inside it) changes that effect; part of its text gets an
 * effect of its own inside it.
 */
function aplicar(chave: string, valor: string | null, textoNovo = 'texto') {
  const { a, b, v } = aparada();
  if (valor === null) {
    const t = trechoEm(a, b, chave);
    if (t) reescrever(t, comEfeito(v.slice(t.attrIni, t.attrFim), chave, null));
    return;
  }
  const t = trechoEm(a, b);
  if (t && (a === b || (a <= t.textoIni && b >= t.textoFim))) {
    let attrs = comEfeito(v.slice(t.attrIni, t.attrFim), chave, valor);
    // A colour and a gradient do not go together: the new one wins.
    if (chave === 'cor') attrs = comEfeito(attrs, 'degrade', null);
    if (chave === 'degrade') attrs = comEfeito(attrs, 'cor', null);
    return reescrever(t, attrs);
  }
  const efeito = valor ? `${chave}=${valor}` : chave;
  if (a === b) {
    const pre = a > 0 && !/\s/.test(v[a - 1]) ? ' ' : '';
    const pos = a < v.length && !/[\s.,;:!?)]/.test(v[a]) ? ' ' : '';
    const ini = a + pre.length + 1;
    return trocar(a, b, `${pre}[${textoNovo}]{${efeito}}${pos}`, ini, ini + textoNovo.length);
  }
  trocar(a, b, `[${v.slice(a, b)}]{${efeito}}`, a + 1, b + 1);
}
function alternar(chave: string) {
  const { a, b } = aparada();
  const t = trechoEm(a, b, chave);
  aplicar(chave, t && (a === b || (a <= t.textoIni && b >= t.textoFim)) ? null : '');
}
function limpar() {
  const { a, b, v } = aparada();
  const t = trechoEm(a, b);
  if (t && (a === b || (a <= t.textoIni && b >= t.textoFim))) return reescrever(t, '');
  let texto = v.slice(a, b);
  for (let antes = ''; antes !== texto;) {
    antes = texto;
    texto = texto.replace(/(?<![!\\])\[([^[\]]*)\]\{[^}\n]*\}/g, '$1');
  }
  texto = texto.replace(/\*\*|~~|`/g, '').replace(/\*(?=\S)|(?<=\S)\*/g, '');
  trocar(a, b, texto, a, a + texto.length);
}

// ---------------------------------------------------------------------------------------------------------------
// Pictures.

const TIPOS: Record<string, string> = { png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', webp: 'image/webp' };
const MAXIMO = 1600;

function nomeLivre(original: string, extensao: string) {
  let base = original.replace(/\.[^.]*$/, '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
    .replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 40);
  if (!base || base === 'image') base = 'imagem';
  let nome = `${base}.${extensao}`;
  for (let n = 2; fotos.has(nome); n++) nome = `${base}-${n}.${extensao}`;
  return nome;
}

/** A picture into the update: big ones shrunk to 1600 pixels wide, other kinds (GIF, BMP) made PNG. */
async function adicionarFoto(arquivo: Blob, nomeOriginal: string): Promise<string> {
  const imagem = await createImageBitmap(arquivo);
  let blob = arquivo;
  let [w, h] = [imagem.width, imagem.height];
  if (w > MAXIMO || !Object.values(TIPOS).includes(arquivo.type)) {
    const escala = Math.min(1, MAXIMO / w);
    [w, h] = [Math.round(w * escala), Math.round(h * escala)];
    const tela = document.createElement('canvas');
    Object.assign(tela, { width: w, height: h });
    const ctx = tela.getContext('2d')!;
    ctx.imageSmoothingQuality = 'high';
    ctx.drawImage(imagem, 0, 0, w, h);
    blob = await new Promise<Blob>((ok, erro) => tela.toBlob((b) => (b ? ok(b) : erro(new Error('canvas'))), escala < 1 ? 'image/webp' : 'image/png', 0.9));
  }
  imagem.close();
  const extensao = Object.keys(TIPOS).find((e) => TIPOS[e] === blob.type) ?? 'png';
  const nome = nomeLivre(nomeOriginal, extensao);
  fotos.set(nome, { blob, url: URL.createObjectURL(blob), largura: w, altura: h });
  return nome;
}

async function novasFotos(arquivos: File[], tipo: 'bloco' | 'icone') {
  const nomes: string[] = [];
  for (const arquivo of arquivos) {
    try {
      nomes.push(await adicionarFoto(arquivo, arquivo.name));
    } catch {
      aviso(`Não deu para abrir "${arquivo.name}" como imagem.`, true);
    }
  }
  if (!nomes.length) return;
  if (tipo === 'icone') inserir(nomes.map((n) => `![${n.replace(/\.\w+$/, '').replace(/-/g, ' ')}](${n}){icone}`).join(' '));
  else inserirBloco(nomes.map((n) => `![](${n}){${nomes.length > 1 ? 'media' : 'grande'}}`).join(' '));
  mostrarFotos();
}

function mostrarFotos() {
  const usadas = new Set(imagensUsadas(ta.value));
  const lista = $('imagens');
  lista.replaceChildren(...[...fotos].map(([nome, f]) => {
    const card = document.createElement('figure');
    card.className = usadas.has(nome) ? 'foto' : 'foto parada';
    card.title = usadas.has(nome) ? nome : `${nome}: não está no texto, fica de fora do .zip`;
    const img = document.createElement('img');
    img.src = f.url;
    img.alt = '';
    const nota = document.createElement('figcaption');
    nota.textContent = `${nome} · ${f.largura}×${f.altura} · ${Math.ceil(f.blob.size / 1024)} KB`;
    const botoes = document.createElement('div');
    const botao = (texto: string, acao: () => void) => {
      const b = document.createElement('button');
      b.type = 'button';
      b.textContent = texto;
      b.addEventListener('click', acao);
      return b;
    };
    botoes.append(
      botao('Inserir', () => inserirBloco(`![](${nome}){grande}`)),
      botao('Na frase', () => inserir(`![](${nome}){icone}`)),
      botao('Apagar', () => {
        if (usadas.has(nome) && !confirm(`"${nome}" ainda está no texto. Apagar a imagem mesmo assim?`)) return;
        URL.revokeObjectURL(f.url);
        fotos.delete(nome);
        mudou();
      }),
    );
    card.append(img, nota, botoes);
    return card;
  }));
  if (!fotos.size) lista.innerHTML = '<p class="dica">As imagens desta atualização aparecem aqui. Arraste imagens para a janela, cole um print (Ctrl+V) ou use o botão Imagem.</p>';
}

/** The picture at o: the panel to change its size and caption. */
function abrirPainel(o: number) {
  const img = imagemEm(ta.value, o);
  if (!img) return fecharPainel();
  selecionada = o;
  painel.hidden = false;
  $('painel-nome').textContent = img.nome;
  const tamanho = naFrase(o) ? 'icone' : img.tamanho;
  painel.querySelectorAll('[data-tamanho]').forEach((b) => b.setAttribute('aria-pressed', String(b.getAttribute('data-tamanho') === tamanho)));
  $('painel-rotulo').textContent = tamanho === 'icone' ? 'Descrição (não aparece; ajuda quem não vê a imagem)' : 'Legenda (aparece embaixo da imagem)';
  if (document.activeElement !== legenda) legenda.value = img.alt;
  redesenhar();
}
function fecharPainel() {
  if (selecionada === null) return;
  selecionada = null;
  painel.hidden = true;
  redesenhar();
}
/** Whether the picture at o shares its line with text (then it shows as an icon). */
function naFrase(o: number) {
  const v = ta.value;
  const ini = v.lastIndexOf('\n', o - 1) + 1;
  const fim = v.indexOf('\n', o) < 0 ? v.length : v.indexOf('\n', o);
  let resto = v.slice(ini, fim);
  for (let k = resto.indexOf('!['); k >= 0; k = resto.indexOf('![')) {
    const img = imagemEm(resto, k);
    if (!img) break;
    resto = resto.slice(0, k) + resto.slice(img.fim);
  }
  return resto.trim() !== '';
}
const escreverImagem = (alt: string, nome: string, tamanho: Tamanho) => `![${alt.replace(/[[\]\\]/g, '\\$&')}](${nome}){${tamanho}}`;

function mudarTamanho(tamanho: Tamanho) {
  const v = ta.value;
  const img = selecionada === null ? null : imagemEm(v, selecionada);
  if (!img) return;
  const novo = escreverImagem(img.alt, img.nome, tamanho);
  if (tamanho !== 'icone' && naFrase(img.ini)) {
    // A picture in a sentence becomes one between paragraphs: the sentence is cut there.
    const ini = v.lastIndexOf('\n', img.ini - 1) + 1;
    const fim = v.indexOf('\n', img.fim) < 0 ? v.length : v.indexOf('\n', img.fim);
    const antes = v.slice(ini, img.ini).trimEnd();
    const depois = v.slice(img.fim, fim).trimStart();
    selecionada = ini + (antes ? antes.length + 2 : 0);
    trocar(ini, fim, [antes, novo, depois].filter(Boolean).join('\n\n'));
  } else {
    trocar(img.ini, img.fim, novo, img.ini);
  }
  abrirPainel(selecionada!);
}

$('painel').addEventListener('click', (e) => {
  const tamanho = (e.target as Element).closest('[data-tamanho]')?.getAttribute('data-tamanho');
  if (tamanho) mudarTamanho(tamanho as Tamanho);
});
legenda.addEventListener('input', () => {
  const img = selecionada === null ? null : imagemEm(ta.value, selecionada);
  if (!img) return;
  // Typed straight into the text (the cursor stays in this field).
  ta.setRangeText(escreverImagem(legenda.value, img.nome, img.tamanho), img.ini, img.fim);
  mudou();
});

// Files dropped on the window, pasted, or chosen.
function soltarArquivos(alvo: Document) {
  // Only files: text dragged inside the writing area moves as usual.
  const comArquivos = (e: DragEvent) => e.dataTransfer?.types.includes('Files');
  alvo.addEventListener('dragover', (e) => comArquivos(e) && e.preventDefault());
  alvo.addEventListener('drop', (e) => {
    if (!comArquivos(e)) return;
    e.preventDefault();
    const arquivos = [...(e.dataTransfer?.files ?? [])];
    const zip = arquivos.find((a) => /\.zip$/i.test(a.name));
    if (zip) abrirZip(zip);
    else novasFotos(arquivos.filter((a) => a.type.startsWith('image/')), 'bloco');
  });
}
soltarArquivos(document);
document.addEventListener('paste', (e) => {
  // A print (Windows' screenshot tool, Print Screen) is only a picture; text copied from elsewhere stays text.
  if (e.clipboardData?.types.includes('text/plain')) return;
  const arquivos = [...(e.clipboardData?.files ?? [])].filter((a) => a.type.startsWith('image/'));
  if (!arquivos.length) return;
  e.preventDefault();
  novasFotos(arquivos, 'bloco');
});
let tipoEscolhido: 'bloco' | 'icone' = 'bloco';
$<HTMLInputElement>('escolher-imagem').addEventListener('change', (e) => {
  const input = e.target as HTMLInputElement;
  novasFotos([...(input.files ?? [])], tipoEscolhido);
  input.value = '';
});

// ---------------------------------------------------------------------------------------------------------------
// Opening, saving and exporting.

const banco = new Promise<IDBDatabase>((ok, erro) => {
  const pedido = indexedDB.open('geoanarchy-editor-atualizacoes', 1);
  pedido.onupgradeneeded = () => pedido.result.createObjectStore('rascunho');
  pedido.onsuccess = () => ok(pedido.result);
  pedido.onerror = () => erro(pedido.error);
});
function guardado<T>(modo: IDBTransactionMode, fazer: (loja: IDBObjectStore) => IDBRequest): Promise<T> {
  return banco.then((db) => new Promise<T>((ok, erro) => {
    const pedido = fazer(db.transaction('rascunho', modo).objectStore('rascunho'));
    pedido.onsuccess = () => ok(pedido.result as T);
    pedido.onerror = () => erro(pedido.error);
  }));
}
interface Rascunho extends Cabecalho {
  texto: string;
  fotos: { nome: string; blob: Blob; largura: number; altura: number }[];
}

let espera = 0;
async function salvar() {
  clearTimeout(espera);
  const rascunho: Rascunho = { ...cabecalho(), texto: ta.value, fotos: [...fotos].map(([nome, f]) => ({ nome, blob: f.blob, largura: f.largura, altura: f.altura })) };
  try {
    await guardado('readwrite', (loja) => loja.put(rascunho, 'atual'));
    estado(`Rascunho salvo às ${new Date().toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}`);
  } catch {
    estado('O rascunho não pôde ser salvo neste navegador: exporte o .zip para não perder nada.', true);
  }
}
function mudou() {
  redesenhar();
  campos.versao.setAttribute('aria-invalid', String(campos.versao.value.trim() !== '' && !VERSAO.test(campos.versao.value.trim())));
  if (selecionada !== null && !imagemEm(ta.value, selecionada)) fecharPainel();
  clearTimeout(espera);
  espera = window.setTimeout(() => {
    salvar();
    mostrarFotos();
  }, 500);
}

function carregar(c: Cabecalho & { texto: string }, novas: [string, Foto][]) {
  for (const f of fotos.values()) URL.revokeObjectURL(f.url);
  fotos.clear();
  for (const [nome, f] of novas) fotos.set(nome, f);
  campos.versao.value = c.versao;
  campos.nome.value = c.nome ?? '';
  campos.data.value = c.data || hoje();
  ta.value = c.texto;
  fecharPainel();
  mostrarFotos();
  mudou();
}
const vazio = () => !ta.value.trim() && !campos.versao.value.trim() && !fotos.size;

async function abrirArquivos(arquivos: Arquivo[]) {
  if (!vazio() && !confirm('Abrir troca o que está no editor agora. Se ainda não exportou, exporte antes. Abrir mesmo assim?')) return;
  try {
    const aberto = abrirPacote(arquivos);
    const novas: [string, Foto][] = [];
    for (const [nome, dados] of aberto.imagens) {
      const blob = new Blob([dados as BlobPart], { type: TIPOS[nome.split('.').pop()!.toLowerCase()] });
      const imagem = await createImageBitmap(blob);
      novas.push([nome, { blob, url: URL.createObjectURL(blob), largura: imagem.width, altura: imagem.height }]);
      imagem.close();
    }
    carregar(aberto, novas);
    aviso(`Aberta: GeoAnarchy ${aberto.versao}${aberto.nome ? ` - ${aberto.nome}` : ''}, com ${novas.length} ${novas.length === 1 ? 'imagem' : 'imagens'}.`);
  } catch (erro) {
    aviso(erro instanceof Error ? erro.message : 'Não deu para abrir.', true);
  }
}
async function abrirZip(arquivo: File) {
  try {
    abrirArquivos(await lerZip(new Uint8Array(await arquivo.arrayBuffer())));
  } catch (erro) {
    aviso(erro instanceof Error ? erro.message : 'Não deu para abrir o .zip.', true);
  }
}
$<HTMLInputElement>('escolher-zip').addEventListener('change', (e) => {
  const input = e.target as HTMLInputElement;
  if (input.files?.[0]) abrirZip(input.files[0]);
  input.value = '';
});
$<HTMLInputElement>('escolher-pasta').addEventListener('change', async (e) => {
  const input = e.target as HTMLInputElement;
  const arquivos = await Promise.all([...(input.files ?? [])].map(async (a) => ({ nome: a.webkitRelativePath || a.name, dados: new Uint8Array(await a.arrayBuffer()) })));
  input.value = '';
  abrirArquivos(arquivos);
});

async function exportar() {
  const c = cabecalho();
  const erros = problemas(c);
  if (!ta.value.trim()) erros.push('Escreva o texto da atualização.');
  const imagens = new Map(await Promise.all([...fotos].map(async ([nome, f]) => [nome, new Uint8Array(await f.blob.arrayBuffer())] as const)));
  const { arquivos, faltando, sobrando } = pacote(c, ta.value, imagens);
  if (faltando.length) erros.push(`Estas imagens estão no texto mas não no editor: ${faltando.join(', ')}. Coloque-as de novo ou tire-as do texto.`);
  if (erros.length) {
    campos.versao.setAttribute('aria-invalid', String(!VERSAO.test(c.versao)));
    return aviso(erros.join('\n'), true);
  }
  const nome = `atualizacao-${c.versao}.zip`;
  const url = URL.createObjectURL(new Blob([criarZip(arquivos) as BlobPart], { type: 'application/zip' }));
  const link = Object.assign(document.createElement('a'), { href: url, download: nome });
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
  const fora = sobrando.length ? `\nFicaram de fora as imagens que não estão no texto: ${sobrando.join(', ')}.` : '';
  aviso(`Pronto: ${nome} está na pasta de downloads. Mande esse arquivo no chat do GeoAnarchy para ele ir para o site.${fora}`);
}

// ---------------------------------------------------------------------------------------------------------------
// The toolbar and its menus.

const TABELA = '| Item | Antes | Agora |\n| --- | --- | --- |\n| Barco | ₲ 100 | ₲ 80 |';
const DEGRADES: [string, string][] = [
  ['Ouro', 'dourado,amarelo'],
  ['Fogo', 'vermelho,dourado,amarelo'],
  ['Oceano', 'azul,ciano'],
  ['Terra', '#5b97fa,#2bb5d8,#34c97f'],
  ['Floresta', 'verde-escuro,verde'],
  ['Magia', 'roxo,rosa'],
  ['Gelo', 'ciano,branco'],
];
const SELOS: [string, string][] = [['NOVO', 'verde'], ['MUDOU', 'azul'], ['CORRIGIDO', 'dourado'], ['REMOVIDO', 'vermelho'], ['EVENTO', 'rosa']];

const botao = (texto: string, acao: () => void, amostra?: string) => {
  const b = document.createElement('button');
  b.type = 'button';
  b.textContent = texto;
  if (amostra) b.style.setProperty('--amostra', amostra);
  b.addEventListener('click', () => {
    menu.hidePopover();
    acao();
  });
  return b;
};
const paragrafo = (texto: string) => Object.assign(document.createElement('p'), { textContent: texto });
const linha = (...filhos: Node[]) => {
  const div = document.createElement('div');
  div.className = 'linha';
  div.append(...filhos);
  return div;
};
function amostras(acao: (nome: string) => void) {
  const grade = document.createElement('div');
  grade.className = 'cores';
  for (const nome of Object.keys(CORES)) {
    const b = botao('', () => acao(nome), cor(nome)!);
    b.title = nome.replace('-', ' ');
    b.setAttribute('aria-label', b.title);
    grade.append(b);
  }
  return grade;
}
function seletor(inicial: string) {
  return Object.assign(document.createElement('input'), { type: 'color', value: inicial });
}

const MENUS: Record<string, () => Node[]> = {
  caixa: () => {
    const opcoes = Object.assign(document.createElement('div'), { className: 'opcoes' });
    opcoes.append(botao('Dica (verde)', () => caixa('Dica')), botao('Atenção (amarelo)', () => caixa('Atenção')),
      botao('Exemplo (azul)', () => caixa('Exemplo')), botao('Nota (cinza)', () => caixa('')), botao('Tirar a caixa', () => prefixar('> ')));
    return [paragrafo('Caixa em volta das linhas selecionadas:'), opcoes];
  },
  cor: () => {
    const outra = seletor('#ff8800');
    return [paragrafo('Cor das letras (as 16 do Minecraft):'), amostras((nome) => aplicar('cor', nome)),
      linha(paragrafo('Outra:'), outra, botao('Usar esta', () => aplicar('cor', outra.value)), botao('Tirar a cor', () => aplicar('cor', null)))];
  },
  brilho: () => [paragrafo('Brilho em volta das letras:'), linha(botao('Da cor do texto', () => aplicar('brilho', ''))),
    amostras((nome) => aplicar('brilho', nome)), linha(botao('Tirar o brilho', () => aplicar('brilho', null)))],
  degrade: () => {
    const [um, dois, tres] = [seletor('#55ffff'), seletor('#5555ff'), seletor('#ff55ff')];
    const usarTres = Object.assign(document.createElement('input'), { type: 'checkbox', title: 'Usar a terceira cor' });
    const opcoes = Object.assign(document.createElement('div'), { className: 'opcoes' });
    for (const [nome, cores] of DEGRADES) {
      const b = botao(nome, () => aplicar('degrade', cores));
      const faixa = document.createElement('span');
      faixa.className = 'faixa';
      faixa.style.setProperty('--amostra', `linear-gradient(90deg, ${cores.split(',').map(cor).join(', ')})`);
      b.prepend(faixa);
      opcoes.append(b);
    }
    return [paragrafo('Degradê, como os nomes de países:'), opcoes,
      linha(paragrafo('Suas cores:'), um, dois, usarTres, tres,
        botao('Usar', () => aplicar('degrade', [um, dois, ...(usarTres.checked ? [tres] : [])].map((c) => c.value).join(',')))),
      linha(botao('Tirar o degradê', () => aplicar('degrade', null)))];
  },
  marca: () => [paragrafo('Marca-texto (fundo colorido):'), linha(botao('Amarelo', () => aplicar('marca', ''), '#ffe14d')),
    amostras((nome) => aplicar('marca', nome)), linha(botao('Tirar o marca-texto', () => aplicar('marca', null)))],
  selo: () => [paragrafo('Selo (escreve o selo no cursor, ou faz do trecho selecionado um selo):'),
    linha(...SELOS.map(([texto, nome]) => botao(texto, () => aplicar('selo', nome, texto)))),
    amostras((nome) => aplicar('selo', nome, 'NOVO')), linha(botao('Tirar o selo', () => aplicar('selo', null)))],
};

function abrirMenu(qual: string, junto: HTMLElement) {
  menu.replaceChildren(...MENUS[qual]());
  menu.showPopover();
  const r = junto.getBoundingClientRect();
  menu.style.top = `${r.bottom + 6}px`;
  menu.style.left = `${Math.max(8, Math.min(r.left, innerWidth - menu.offsetWidth - 8))}px`;
}

const ACOES: Record<string, () => void> = {
  nova: () => {
    if (!vazio() && !confirm('Começar uma atualização nova? O que está no editor agora sai daqui (exporte antes se quiser guardar).')) return;
    carregar({ versao: '', data: hoje(), texto: '' }, []);
  },
  'abrir-zip': () => $('escolher-zip').click(),
  'abrir-pasta': () => $('escolher-pasta').click(),
  ajuda: () => $<HTMLDialogElement>('ajuda').showModal(),
  exportar: () => void exportar(),
  'fechar-aviso': () => ($('aviso').hidden = true),
  'fechar-painel': fecharPainel,
  'tirar-imagem': () => {
    const img = selecionada === null ? null : imagemEm(ta.value, selecionada);
    if (img) trocar(img.ini, img.fim, '');
    fecharPainel();
  },
  link: () => {
    const { a, b, v } = aparada();
    const url = prompt('Endereço do link (por exemplo /wiki/ ou https://...):', '/wiki/');
    if (!url?.trim()) return;
    const texto = a === b ? 'texto do link' : v.slice(a, b);
    trocar(a, b, `[${texto}](${url.trim()})`, a + 1, a + 1 + texto.length);
  },
  divisor: () => inserirBloco('---'),
  tabela: () => inserirBloco(TABELA),
  imagem: () => {
    tipoEscolhido = 'bloco';
    $('escolher-imagem').click();
  },
  icone: () => {
    tipoEscolhido = 'icone';
    $('escolher-imagem').click();
  },
  limpar,
};

document.addEventListener('click', (e) => {
  const b = (e.target as Element).closest<HTMLElement>('button[data-acao], button[data-marca], button[data-linha], button[data-efeito], button[data-menu]');
  if (!b) return;
  const { acao, marca, linha: prefixo, efeito, menu: qual } = b.dataset;
  if (acao) ACOES[acao]?.();
  else if (marca) marcar(marca);
  else if (prefixo) prefixar(prefixo);
  else if (efeito) alternar(efeito);
  else if (qual) abrirMenu(qual, b);
});

ta.addEventListener('input', mudou);
for (const campo of Object.values(campos)) campo.addEventListener('input', mudou);
ta.addEventListener('keydown', (e) => {
  if (e.ctrlKey && !e.altKey && !e.shiftKey) {
    const atalho = ({ b: () => marcar('**'), i: () => marcar('*'), k: ACOES.link } as Record<string, () => void>)[e.key.toLowerCase()];
    if (atalho) {
      e.preventDefault();
      atalho();
    }
    return;
  }
  const { a, b, v } = selecao();
  const ini = v.lastIndexOf('\n', a - 1) + 1;
  const item = /^(\s*)([-*+]|\d+[.)]|>)( +)/.exec(v.slice(ini, a));
  if (e.key === 'Enter' && !e.shiftKey && item && a === b && !v.slice(a, v.indexOf('\n', a) < 0 ? v.length : v.indexOf('\n', a)).trim()) {
    // Enter at the end of a list item starts the next one; on an empty item it ends the list.
    e.preventDefault();
    if (v.slice(ini, a) === item[0]) return trocar(ini, a, '');
    const numero = /\d/.test(item[2]) ? `${parseInt(item[2], 10) + 1}${item[2].slice(-1)}` : item[2];
    trocar(a, a, `\n${item[1]}${numero}${item[3]}`);
  } else if (e.key === 'Tab' && item && item[2] !== '>') {
    // Tab and Shift+Tab move list items in and out (a list inside a list).
    e.preventDefault();
    const { fim, linhas } = linhasDaSelecao();
    const novas = linhas.map((l) => (e.shiftKey ? l.replace(/^ {1,2}/, '') : `  ${l}`));
    const antes = novas[0].length - linhas[0].length;
    trocar(ini, fim, novas.join('\n'), Math.max(ini, a + antes), b + novas.join('\n').length - linhas.join('\n').length);
  }
});
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') fecharPainel();
});
document.addEventListener('visibilitychange', () => {
  if (document.hidden) salvar();
});

// ---------------------------------------------------------------------------------------------------------------
// Start: the draft as it was left, or an empty update dated today (and, the very first time, how to use it).

guardado<Rascunho | undefined>('readonly', (loja) => loja.get('atual'))
  .then((rascunho) => {
    if (!rascunho) {
      carregar({ versao: '', data: hoje(), texto: '' }, []);
      $<HTMLDialogElement>('ajuda').showModal();
      return;
    }
    carregar(rascunho, rascunho.fotos.map(({ nome, blob, largura, altura }) => [nome, { blob, url: URL.createObjectURL(blob), largura, altura }]));
    estado('Rascunho aberto como você deixou.');
  })
  .catch(() => {
    carregar({ versao: '', data: hoje(), texto: '' }, []);
    estado('Este navegador não guarda rascunhos aqui: exporte o .zip antes de fechar.', true);
  });
ajustar();
