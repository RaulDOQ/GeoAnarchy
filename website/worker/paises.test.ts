// Run with `npm test`: /api/paises.json, with the sample file (paises.exemplo.json) and a
// stand-in for the map's site.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { memoryStore } from './memory-store.ts';
import { EMPTY, handlePaisesRequest, PAISES_FRESH, PAISES_URL, readPaises } from './paises.ts';

const sample = readFileSync(new URL('./paises.exemplo.json', import.meta.url), 'utf8');
const address = new URL('https://site/api/paises.json');
const t = Date.UTC(2026, 11, 9, 7, 15);

/** The map's site: answers with what `next` says, and counts the requests. */
function mapSite() {
  const site = {
    asked: 0,
    next: (): Response => new Response(sample),
    fetch: (async (url: string | URL | Request) => {
      site.asked++;
      assert.equal(String(url), PAISES_URL);
      return site.next();
    }) as typeof fetch,
  };
  return site;
}
const ask = async (store: ReturnType<typeof memoryStore>, map: ReturnType<typeof mapSite>, now: number) => {
  const answer = await handlePaisesRequest(address, store, map.fetch, now);
  assert.equal(answer?.status, 200);
  assert.match(answer!.headers.get('content-type') ?? '', /application\/json/);
  return (await answer!.json()) as { atualizado: string | null; paises: { slug: string }[] };
};

test('the sample file is a good paises.json', () => {
  const file = readPaises(sample);
  assert.ok(file);
  assert.deepEqual(
    file.paises.map((p) => (p as { slug: string }).slug),
    ['portugal', 'espanha', 'sao-paulo-livre', 'nacao-artica'],
  );
});

test('the file is fetched from the map, then kept for 5 minutes', async () => {
  const store = memoryStore();
  const map = mapSite();
  assert.equal((await ask(store, map, t)).paises.length, 4);
  assert.equal(map.asked, 1);
  await ask(store, map, t + PAISES_FRESH - 1);
  assert.equal(map.asked, 1, 'within 5 minutes the map is not asked again');
  assert.equal(store.writes, 1);

  const later = JSON.parse(sample);
  later.paises = later.paises.slice(0, 2);
  map.next = () => new Response(JSON.stringify(later));
  assert.equal((await ask(store, map, t + PAISES_FRESH)).paises.length, 2, 'after 5 minutes the new file');
  assert.equal(map.asked, 2);
});

test('when the map is down, the last good copy stays, and the map is asked only every 5 minutes', async () => {
  const store = memoryStore();
  const map = mapSite();
  await ask(store, map, t);
  map.next = () => {
    throw new TypeError('fetch failed');
  };
  assert.equal((await ask(store, map, t + PAISES_FRESH)).paises.length, 4);
  assert.equal(map.asked, 2);
  await ask(store, map, t + PAISES_FRESH + 60_000);
  assert.equal(map.asked, 2, 'a map that is down is not asked on every visit');

  map.next = () => new Response('Bad gateway', { status: 502 });
  const body = await ask(store, map, t + 2 * PAISES_FRESH);
  assert.equal(body.paises.length, 4);
  assert.equal(body.atualizado, '2026-12-09T04:15:00-03:00', 'the copy keeps its own time');
});

test('a bad file never replaces the last good copy', async () => {
  const bad = [
    '{"versao": 1, "atualizado": "2026-12-09T04:20:00-03:00", "paises": [',
    '<html>Not found</html>',
    JSON.stringify({ versao: 2, atualizado: '2026-12-09T04:20:00-03:00', paises: [] }),
    JSON.stringify({ versao: 1, atualizado: '2026-12-09T04:20:00-03:00', paises: {} }),
    JSON.stringify({ versao: 1, atualizado: '2026-12-09T04:20:00-03:00', paises: [{ nome: 'Sem slug' }] }),
    'null',
  ];
  for (const [i, text] of bad.entries()) {
    assert.equal(readPaises(text), null, text);
    const store = memoryStore();
    const map = mapSite();
    await ask(store, map, t);
    map.next = () => new Response(text);
    assert.equal((await ask(store, map, t + (i + 1) * PAISES_FRESH)).paises.length, 4, text);
  }
});

test('with no good file ever, an empty list (not an error page)', async () => {
  const store = memoryStore();
  const map = mapSite();
  map.next = () => new Response('Not found', { status: 404 });
  assert.deepEqual(await ask(store, map, t), EMPTY);
  // KV full for the day: still an answer.
  store.put = async () => {
    throw new Error('KV put() limit exceeded for the day');
  };
  map.next = () => new Response(sample);
  assert.equal((await ask(store, map, t + PAISES_FRESH)).paises.length, 4);
});

test('other addresses are not this route', async () => {
  const store = memoryStore();
  const map = mapSite();
  assert.equal(await handlePaisesRequest(new URL('https://site/api/map-snapshot.json'), store, map.fetch, t), null);
  assert.equal(await handlePaisesRequest(new URL('https://site/paises/'), store, map.fetch, t), null);
  assert.equal(map.asked, 0);
});
