// Run with `npm test`: the update editor's zip (zip.ts): its shape, and reading it back.
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { crc32 as zlibCrc32, deflateRawSync } from 'node:zlib';
import { abrirPacote, crc32, criarZip, lerZip, pacote } from './zip.ts';

const bytes = (texto: string) => new TextEncoder().encode(texto);
const texto = 'Oi\n![Um barco](barco.webp){grande}\nclique ![](engrenagem.png){icone}\n![](falta.png){media}';
const imagens = new Map([
  ['barco.webp', bytes('BARCO')],
  ['engrenagem.png', bytes('GEAR')],
  ['velha.png', bytes('OLD')],
]);

test('the zip holds exactly the update\'s folder: index.md and the pictures its text uses', async () => {
  const { arquivos, faltando, sobrando } = pacote({ versao: '0.5.3', nome: 'Barcos', data: '2026-12-09' }, texto, imagens);
  assert.deepEqual(arquivos.map((a) => a.nome), ['0.5.3/index.md', '0.5.3/barco.webp', '0.5.3/engrenagem.png']);
  assert.deepEqual(faltando, ['falta.png']);
  assert.deepEqual(sobrando, ['velha.png']);
  const lidos = await lerZip(criarZip(arquivos));
  assert.deepEqual(lidos.map((a) => a.nome), ['0.5.3/index.md', '0.5.3/barco.webp', '0.5.3/engrenagem.png']);
  assert.equal(new TextDecoder().decode(lidos[0].dados), `---\nversao: "0.5.3"\nnome: "Barcos"\ndata: "2026-12-09"\n---\n\n${texto}\n`);
  const aberto = abrirPacote(lidos);
  assert.equal(aberto.versao, '0.5.3');
  assert.equal(aberto.nome, 'Barcos');
  assert.equal(aberto.texto, texto);
  assert.deepEqual([...aberto.imagens.keys()], ['barco.webp', 'engrenagem.png']);
});

test('crc32 and a zip compressed by Windows (deflate)', async () => {
  const dados = bytes('GeoAnarchy '.repeat(50));
  assert.equal(crc32(dados), zlibCrc32(dados));
  // A stored zip turned into a deflated one: method 8 and the unpacked size, before the file and in the index.
  const comprimido = new Uint8Array(deflateRawSync(dados));
  const zip = criarZip([{ nome: 'pasta/index.md', dados: comprimido }]);
  const v = new DataView(zip.buffer);
  const indice = v.getUint32(zip.length - 6, true);
  v.setUint16(8, 8, true);
  v.setUint32(22, dados.length, true);
  v.setUint16(indice + 10, 8, true);
  v.setUint32(indice + 24, dados.length, true);
  assert.deepEqual((await lerZip(zip))[0].dados, dados);
  await assert.rejects(lerZip(bytes('não é zip')), /não é um \.zip/);
});

test('a folder opened by hand: index.md found below other folders, other files left out', () => {
  const aberto = abrirPacote([
    { nome: 'Downloads\\0.5.3\\index.md', dados: bytes('---\nversao: "0.5.3"\ndata: "2026-12-09"\n---\n\nOi') },
    { nome: 'Downloads\\0.5.3\\barco.png', dados: bytes('B') },
    { nome: 'Downloads\\0.5.3\\notas.txt', dados: bytes('x') },
    { nome: 'Downloads\\outra.png', dados: bytes('x') },
  ]);
  assert.deepEqual([...aberto.imagens.keys()], ['barco.png']);
  assert.equal(aberto.texto, 'Oi');
  assert.throws(() => abrirPacote([{ nome: 'a.png', dados: bytes('x') }]), /index\.md/);
});
