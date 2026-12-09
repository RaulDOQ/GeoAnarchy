// Run with `npm test`: the /paises/ page's formatting (paises.ts).
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { mapPlaceUrl } from '../config/site.ts';
import { data, geos, haQuanto, legivel, pintura, quantos } from './paises.ts';

test('money in Geos, from cents', () => {
  assert.equal(geos(10367), '₲ 103,67');
  assert.equal(geos(1234567), '₲ 12.345,67');
  assert.equal(geos(200000), '₲ 2.000');
  assert.equal(geos(365), '₲ 3,65');
  assert.equal(geos(5), '₲ 0,05');
  assert.equal(geos(0), '₲ 0');
});

test('counts and dates', () => {
  assert.equal(quantos(1, ['membro', 'membros']), '1 membro');
  assert.equal(quantos(14, ['membro', 'membros']), '14 membros');
  assert.equal(quantos(2500, ['chunk', 'chunks']), '2.500 chunks');
  assert.equal(data('2026-12-03'), '03/12/2026');
  assert.equal(data('ontem'), 'ontem', 'anything else is shown as written');
});

test('how long ago the file was written', () => {
  const atualizado = '2026-12-09T04:15:00-03:00';
  const t = Date.parse(atualizado);
  const min = 60_000;
  assert.equal(haQuanto(atualizado, t + 30_000), 'agora há pouco');
  assert.equal(haQuanto(atualizado, t - 2 * min), 'agora há pouco', 'a clock a little behind');
  assert.equal(haQuanto(atualizado, t + min), 'há 1 minuto');
  assert.equal(haQuanto(atualizado, t + 12 * min), 'há 12 minutos');
  assert.equal(haQuanto(atualizado, t + 60 * min), 'há 1 hora');
  assert.equal(haQuanto(atualizado, t + 5 * 60 * min), 'há 5 horas');
  assert.equal(haQuanto(atualizado, t + 3 * 24 * 60 * min), 'há 3 dias');
  assert.equal(haQuanto('2026-12-09T07:15:00Z', t + 12 * min), 'há 12 minutos', 'the same time written in UTC');
  assert.equal(haQuanto('não é uma data', t), 'agora há pouco');
});

test('name colours are made readable on the dark cards', () => {
  assert.equal(legivel('#F59E0B'), '#F59E0B', 'a light colour stays as it is');
  assert.equal(legivel('#ffffff'), '#FFFFFF');
  const blue = legivel('#1E3A8A')!;
  assert.notEqual(blue, '#1E3A8A', 'a dark blue is lightened');
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(blue.slice(i, i + 2), 16));
  assert.ok(b > r && b > g, `still blue: ${blue}`);
  assert.notEqual(legivel('#000000'), '#000000');
  assert.equal(legivel('red'), null);
  assert.equal(legivel('#12345'), null);
  assert.equal(legivel('#12345g'), null);
});

test('the name is painted in one colour or as a gradient', () => {
  assert.equal(pintura(['#F59E0B']), '--ink: #F59E0B');
  assert.equal(pintura(['#67E8F9', '#FFFFFF']), '--paint: linear-gradient(90deg, #67E8F9, #FFFFFF); --ink: #67E8F9');
  assert.equal(pintura(['#F59E0B', 'url(x)']), '--ink: #F59E0B', 'a bad colour is left out');
  assert.equal(pintura(['javascript:alert(1)']), '');
  assert.equal(pintura([]), '');
});

test('"Ver no mapa" opens the live map at the capital', () => {
  const url = new URL(mapPlaceUrl(-9150, -3870.5));
  assert.equal(url.origin, 'https://mapa.geoanarchy.net');
  const q = url.searchParams;
  assert.deepEqual([q.get('worldname'), q.get('mapname'), q.get('x'), q.get('z')], ['earth', 'flat', '-9150', '-3870']);
  assert.equal(q.get('nogui'), null, 'with the map’s own controls');
});
