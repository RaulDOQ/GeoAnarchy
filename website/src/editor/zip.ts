// The update editor's .zip: what "Exportar .zip" writes and "Abrir .zip" reads. Written by hand (no library): the
// zip only stores its files (pictures are compressed already, the text is small), and reading also takes a zip
// compressed by Windows ("deflate"), which the browser unpacks itself. Tested by zip.test.ts.
import { escreverIndex, lerIndex, NOME_IMAGEM, renderizar, type Cabecalho } from '../scripts/atualizacoes.ts';

export interface Arquivo {
  nome: string;
  dados: Uint8Array;
}

const TABELA = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
export function crc32(dados: Uint8Array): number {
  let c = 0xffffffff;
  for (const byte of dados) c = TABELA[(c ^ byte) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}

function juntar(partes: Uint8Array[]): Uint8Array {
  const tudo = new Uint8Array(partes.reduce((soma, p) => soma + p.length, 0));
  let pos = 0;
  for (const p of partes) {
    tudo.set(p, pos);
    pos += p.length;
  }
  return tudo;
}

/** A .zip holding these files as they are (names in UTF-8). */
export function criarZip(arquivos: Arquivo[], quando = new Date()): Uint8Array {
  const hora = (quando.getHours() << 11) | (quando.getMinutes() << 5) | (quando.getSeconds() >> 1);
  const dia = ((quando.getFullYear() - 1980) << 9) | ((quando.getMonth() + 1) << 5) | quando.getDate();
  const partes: Uint8Array[] = [];
  const indice: Uint8Array[] = [];
  let pos = 0;
  for (const { nome, dados } of arquivos) {
    const n = new TextEncoder().encode(nome);
    const crc = crc32(dados);
    // The same fields twice: before the file, and in the index at the end.
    const cabeca = (tamanho: number, campos: [number, number, number][]) => {
      const bytes = new Uint8Array(tamanho + n.length);
      const v = new DataView(bytes.buffer);
      for (const [onde, valor, largura] of campos) {
        if (largura === 4) v.setUint32(onde, valor, true);
        else v.setUint16(onde, valor, true);
      }
      bytes.set(n, tamanho);
      return bytes;
    };
    const local = cabeca(30, [[0, 0x04034b50, 4], [4, 20, 2], [6, 0x0800, 2], [10, hora, 2], [12, dia, 2], [14, crc, 4],
      [18, dados.length, 4], [22, dados.length, 4], [26, n.length, 2]]);
    indice.push(cabeca(46, [[0, 0x02014b50, 4], [4, 20, 2], [6, 20, 2], [8, 0x0800, 2], [12, hora, 2], [14, dia, 2], [16, crc, 4],
      [20, dados.length, 4], [24, dados.length, 4], [28, n.length, 2], [42, pos, 4]]));
    partes.push(local, dados);
    pos += local.length + dados.length;
  }
  const fim = new Uint8Array(22);
  const v = new DataView(fim.buffer);
  v.setUint32(0, 0x06054b50, true);
  v.setUint16(8, arquivos.length, true);
  v.setUint16(10, arquivos.length, true);
  v.setUint32(12, indice.reduce((soma, p) => soma + p.length, 0), true);
  v.setUint32(16, pos, true);
  return juntar([...partes, ...indice, fim]);
}

async function inflar(dados: Uint8Array): Promise<Uint8Array> {
  const fluxo = new Blob([dados as BlobPart]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
  return new Uint8Array(await new Response(fluxo).arrayBuffer());
}

/** The files of a .zip (folders left out). */
export async function lerZip(zip: Uint8Array): Promise<Arquivo[]> {
  const v = new DataView(zip.buffer, zip.byteOffset, zip.byteLength);
  let fim = zip.length - 22;
  while (fim >= 0 && v.getUint32(fim, true) !== 0x06054b50) fim--;
  if (fim < 0) throw new Error('Este arquivo não é um .zip.');
  const arquivos: Arquivo[] = [];
  let p = v.getUint32(fim + 16, true);
  for (let i = v.getUint16(fim + 10, true); i > 0; i--) {
    if (v.getUint32(p, true) !== 0x02014b50) throw new Error('Este .zip está estragado.');
    const metodo = v.getUint16(p + 10, true);
    const tamanho = v.getUint32(p + 20, true);
    const [nomeLen, extra, comentario] = [28, 30, 32].map((k) => v.getUint16(p + k, true));
    const local = v.getUint32(p + 42, true);
    const nome = new TextDecoder().decode(zip.subarray(p + 46, p + 46 + nomeLen));
    const inicio = local + 30 + v.getUint16(local + 26, true) + v.getUint16(local + 28, true);
    const bruto = zip.subarray(inicio, inicio + tamanho);
    if (!nome.endsWith('/')) {
      if (metodo !== 0 && metodo !== 8) throw new Error(`Não sei abrir ${nome} deste .zip.`);
      arquivos.push({ nome, dados: metodo === 8 ? await inflar(bruto) : bruto.slice() });
    }
    p += 46 + nomeLen + extra + comentario;
  }
  return arquivos;
}

/** The pictures the text shows, in order, each once. */
export function imagensUsadas(texto: string): string[] {
  const usadas = new Set<string>();
  renderizar(texto, { imagem: (nome) => (usadas.add(nome), null) });
  return [...usadas];
}

/**
 * The update as the site needs it: one folder named by the version, with index.md and the pictures the text
 * uses, nothing else. Also says which pictures the text asks for but the editor does not have, and which
 * pictures the editor has but the text no longer uses (those stay out of the zip).
 */
export function pacote(c: Cabecalho, texto: string, imagens: Map<string, Uint8Array>) {
  const usadas = imagensUsadas(texto);
  const arquivos: Arquivo[] = [{ nome: `${c.versao}/index.md`, dados: new TextEncoder().encode(escreverIndex(c, texto)) }];
  for (const nome of usadas) {
    const dados = imagens.get(nome);
    if (dados) arquivos.push({ nome: `${c.versao}/${nome}`, dados });
  }
  return {
    arquivos,
    faltando: usadas.filter((nome) => !imagens.has(nome)),
    sobrando: [...imagens.keys()].filter((nome) => !usadas.includes(nome)),
  };
}

/** The other way round: an update from the files of a zip or folder (its index.md and the pictures beside it). */
export function abrirPacote(arquivos: Arquivo[]) {
  const caminho = (a: Arquivo) => a.nome.replaceAll('\\', '/');
  const index = arquivos
    .filter((a) => /(^|\/)index\.md$/i.test(caminho(a)))
    .sort((a, b) => caminho(a).length - caminho(b).length)[0];
  if (!index) throw new Error('Não achei o index.md da atualização.');
  const pasta = caminho(index).slice(0, -'index.md'.length);
  const imagens = new Map<string, Uint8Array>();
  for (const a of arquivos) {
    const nome = caminho(a).slice(pasta.length);
    if (caminho(a).startsWith(pasta) && NOME_IMAGEM.test(nome)) imagens.set(nome, a.dados);
  }
  return { ...lerIndex(new TextDecoder().decode(index.dados)), imagens };
}
