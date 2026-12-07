// Run with `npm test`: the crafting calculator's counting, on the real data (src/data/crafting.json).
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { amount, findItems, howMany, openBook, plan, type CraftingData } from './crafting.ts';

const book = openBook(JSON.parse(readFileSync(new URL('../data/crafting.json', import.meta.url), 'utf8')) as CraftingData);
const item = (id: string) => {
  const found = book.byId(id);
  assert.ok(found, `${id} is in the data`);
  return found;
};
const main = (id: string) => book.recipesOf(item(id).index)[0];
/** A plan from { id: how many }. */
const make = (have: Record<string, number>, target: string) =>
  plan(book, new Map(Object.entries(have).map(([id, n]) => [item(id).index, n])), item(target).index);
const used = (have: Record<string, number>, target: string) =>
  make(have, target).steps.map((step) => [item(book.items[step.recipe.result].id).id, step.times]);

test('the data has the usual recipes, Portuguese names and stack sizes', () => {
  assert.equal(item('bookshelf').name, 'Estante de Livros');
  assert.equal(item('oak_planks').stack, 64);
  assert.equal(item('ender_pearl').stack, 16);
  assert.equal(item('diamond_sword').stack, 1);
  const shelf = main('bookshelf');
  assert.equal(shelf.kind, 'table');
  assert.deepEqual(shelf.parts.map((part) => [part.choice.name, part.n]), [['Qualquer tábua', 6], ['Livro', 3]]);
  assert.equal(shelf.parts[0].choice.items.length, 12);
  assert.equal(main('stick').count, 4);
  assert.equal(main('iron_ingot').kind, 'furnace');
  assert.equal(book.items[main('iron_ingot').parts[0].choice.items[0]].id, 'raw_iron');
});

test('the bookshelf: 6 books and 12 planks make 2, with 11 planks only 1', () => {
  const shelf = main('bookshelf');
  const two = howMany(shelf, [12, 6]);
  assert.equal(two.times, 2);
  assert.equal(two.made, 2);
  const one = howMany(shelf, [11, 6]);
  assert.equal(one.times, 1);
  assert.deepEqual(one.first, [0], 'the planks run out first');
  assert.deepEqual(one.missing, [[0, 1]], 'one more plank for a second bookshelf');
  const none = howMany(shelf, [0, 0]);
  assert.deepEqual([none.times, none.first, none.missing], [0, [], [[0, 6], [1, 3]]]);
});

test('a recipe that makes several: sticks come 4 at a time', () => {
  const sticks = howMany(main('stick'), [5]);
  assert.deepEqual([sticks.times, sticks.made], [2, 8]);
});

test('packs and loose items: a pack is a full stack of that item', () => {
  assert.equal(amount(2, 5, 64), 133);
  assert.equal(amount(1, 3, 16), 19);
  assert.equal(amount(Number(''), Number('7'), 64), 7);
  assert.equal(amount(-1, 2.9, 64), 2);
  // 1 pack of planks and 6 books: 64 planks are enough for 10 bookshelves, the books for 2.
  assert.equal(howMany(main('bookshelf'), [amount(1, 0, item('oak_planks').stack), 6]).times, 2);
});

test('in steps: 1 log makes 4 planks, which make 8 sticks', () => {
  const sticks = make({ oak_log: 1 }, 'stick');
  assert.equal(sticks.made, 8);
  assert.deepEqual(used({ oak_log: 1 }, 'stick'), [['oak_planks', 1], ['stick', 2]]);
  assert.equal(sticks.left.size, 0);
  assert.equal(make({ oak_log: 2 }, 'stick').made, 16);
});

test('in steps: the furnace counts, and what is left is said', () => {
  const blocks = make({ raw_iron: 20 }, 'iron_block');
  assert.equal(blocks.made, 2);
  assert.deepEqual(used({ raw_iron: 20 }, 'iron_block'), [['iron_ingot', 18], ['iron_block', 2]]);
  assert.deepEqual([...blocks.left], [[item('raw_iron').index, 2]]);
});

test('in steps: the bookshelf from logs, paper and leather', () => {
  assert.equal(make({ oak_log: 3, book: 6 }, 'bookshelf').made, 2);
  assert.equal(make({ oak_log: 2, book: 6 }, 'bookshelf').made, 1);
  assert.equal(make({ sugar_cane: 9, leather: 3, oak_log: 10 }, 'bookshelf').made, 1);
  // "Any plank": some oak and some birch.
  assert.equal(make({ oak_log: 2, birch_log: 1, book: 6 }, 'bookshelf').made, 2);
});

test('in steps: the best of an item\'s recipes, and a dyeing step', () => {
  assert.equal(make({ bamboo: 10 }, 'stick').made, 5);
  assert.equal(make({ white_wool: 3, red_dye: 3, oak_planks: 3 }, 'red_bed').made, 1);
  assert.equal(make({ white_bed: 2, red_dye: 5 }, 'red_bed').made, 2);
  assert.equal(make({ oak_planks: 64 }, 'iron_block').made, 0);
  // An item is never taken apart to make itself again.
  assert.equal(make({ iron_block: 3 }, 'iron_block').made, 0);
});

test('the search finds items by the start of their words, without accents', () => {
  assert.equal(findItems(book.items, 'estante')[0].id, 'bookshelf');
  assert.equal(findItems(book.items, 'tabua carv')[0].id, 'oak_planks');
  assert.ok(findItems(book.items, 'TÁBUA').every((found) => found.name.startsWith('Tábuas')));
  assert.deepEqual(findItems(book.items, 'stante'), []);
});
