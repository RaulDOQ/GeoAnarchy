// The crafting calculator (src/components/wiki/CraftingTool.astro): the counting, without the page.
//
// The data is src/data/crafting.json, made from the game's own files by scripts/crafting-data.py: every
// crafting-table and furnace recipe of the Minecraft version the server runs. An ingredient is a "choice": one item,
// or several that all work ("Qualquer tábua" is any of the 12 planks).
//
// Two questions:
//   - howMany: one recipe and what you have of each of its ingredients; how many times it can be made, and which
//     ingredient runs out first. (A bookshelf takes 3 books and 6 planks: 6 books and 12 planks make 2.)
//   - plan: what you have (any items) and the item you want; it crafts through the steps, as many as it can
//     (1 log -> 4 planks -> 8 sticks), and says which steps it took and what is left.
// `npm test` runs crafting.test.ts on the real data.
import { fold } from './wiki-search.ts';

export type RecipeKind = 'table' | 'furnace' | 'dye';

/** The JSON as the generator writes it: arrays, to keep the file small. */
export interface CraftingData {
  version: string;
  /** [id, Portuguese name, stack size], sorted by name. */
  items: [string, string, number][];
  /** [item indexes] for one item, [item indexes, name] for "any of these". */
  choices: ([number[]] | [number[], string])[];
  /** [result, how many one craft makes, 0 table / 1 furnace / 2 table (dyeing), [[choice, how many per craft]]]. */
  recipes: [number, number, number, [number, number][]][];
}

export interface Item {
  index: number;
  id: string;
  name: string;
  stack: number;
  /** The name folded, for the search. */
  folded: string;
  /** How much recipes use it (an "any of these" ingredient counts in part): the search lists common items first. */
  uses: number;
}

export interface Choice {
  index: number;
  items: number[];
  name: string;
  /** The largest stack among its items. */
  stack: number;
}

export interface Part {
  choice: Choice;
  /** How many one craft takes. */
  n: number;
}

export interface Recipe {
  index: number;
  result: number;
  /** How many one craft (or one furnace run) makes. */
  count: number;
  kind: RecipeKind;
  parts: Part[];
}

export interface Book {
  version: string;
  items: Item[];
  choices: Choice[];
  recipes: Recipe[];
  /** An item's recipes, the usual one first. */
  recipesOf: (item: number) => Recipe[];
  byId: (id: string) => Item | undefined;
}

const KINDS: RecipeKind[] = ['table', 'furnace', 'dye'];

export function openBook(data: CraftingData): Book {
  const items: Item[] = data.items.map(([id, name, stack], index) => ({ index, id, name, stack, folded: fold(name), uses: 0 }));
  const choices: Choice[] = data.choices.map(([members, name], index) => ({
    index,
    items: members,
    name: name ?? items[members[0]].name,
    stack: Math.max(...members.map((member) => items[member].stack)),
  }));
  const recipes: Recipe[] = data.recipes.map(([result, count, kind, parts], index) => ({
    index,
    result,
    count,
    kind: KINDS[kind],
    parts: parts.map(([choice, n]) => ({ choice: choices[choice], n })),
  }));
  const byResult = new Map<number, Recipe[]>();
  for (const recipe of recipes) {
    byResult.set(recipe.result, [...(byResult.get(recipe.result) ?? []), recipe]);
    for (const part of recipe.parts) part.choice.items.forEach((member) => (items[member].uses += 1 / part.choice.items.length));
  }
  const byId = new Map(items.map((item) => [item.id, item]));
  return {
    version: data.version,
    items,
    choices,
    recipes,
    recipesOf: (item) => byResult.get(item) ?? [],
    byId: (id) => byId.get(id),
  };
}

/** Packs (full stacks) and loose items, as one number. Blank or negative counts as 0. */
export function amount(packs: number, loose: number, stack: number): number {
  const whole = (value: number) => (Number.isFinite(value) && value > 0 ? Math.floor(value) : 0);
  return whole(packs) * stack + whole(loose);
}

/**
 * Items whose name has every typed word at the start of one of its words. First the name that is exactly what was
 * typed, then names that start with it, then plainer names ("Tronco de Abeto" before "Tronco de Abeto Descascado"),
 * then the items more recipes use ("estante" lists the bookshelf before the shelves), then shorter names.
 */
export function findItems(items: readonly Item[], query: string, limit = 10): Item[] {
  const typed = fold(query.normalize('NFC')).trim();
  const words = typed.split(/[^a-z0-9]+/).filter(Boolean);
  if (!words.length) return [];
  const starts = (name: string, word: string) => name.startsWith(word) || name.includes(' ' + word) || name.includes('-' + word);
  const plain = (name: string) => name.split(/[ -]/).filter((word) => !/^(de|da|do|das|dos|e|com)$/.test(word)).length;
  return items
    .filter((item) => words.every((word) => starts(item.folded, word)))
    .sort((a, b) =>
      Number(b.folded === typed) - Number(a.folded === typed) ||
      Number(b.folded.startsWith(typed)) - Number(a.folded.startsWith(typed)) ||
      plain(a.folded) - plain(b.folded) ||
      b.uses - a.uses ||
      a.folded.length - b.folded.length)
    .slice(0, limit);
}

// ---------------------------------------------------------------------------------------------------------------
// "Quantos posso fazer?": one recipe, what you have of each ingredient.

export interface Count {
  /** How many times the recipe can be made. */
  times: number;
  /** How many items that makes. */
  made: number;
  /** The ingredients that run out first (indexes into recipe.parts); none when nothing is entered. */
  first: number[];
  /** What is missing to make it once more: [index into recipe.parts, how many]. */
  missing: [number, number][];
}

export function howMany(recipe: Recipe, have: readonly number[]): Count {
  const each = recipe.parts.map((part, i) => Math.floor((have[i] ?? 0) / part.n));
  const times = Math.min(...each);
  const missing = recipe.parts
    .map((part, i): [number, number] => [i, part.n * (times + 1) - (have[i] ?? 0)])
    .filter(([, n]) => n > 0);
  const first = times > 0 || have.some((n) => n > 0) ? each.flatMap((t, i) => (t === times ? [i] : [])) : [];
  return { times, made: times * recipe.count, first, missing };
}

// ---------------------------------------------------------------------------------------------------------------
// "Fazer em etapas": what you have, the item you want; crafts through the steps.

export interface Step {
  recipe: Recipe;
  /** How many times the recipe is made. */
  times: number;
  /** The items it used: item index -> how many. */
  used: Map<number, number>;
}

export interface Plan {
  /** How many of the item can be made. */
  made: number;
  /** The crafts, in an order that works: each step's ingredients are made before it. */
  steps: Step[];
  /** What is left afterwards: item index -> how many. */
  left: Map<number, number>;
  /** True when the answer reached the most this counts (`limit`). */
  capped: boolean;
}

/** Raised when a plan would take too long to work out (very large or tangled inventories). */
export class TooBig extends Error {}

interface State {
  have: Map<number, number>;
  steps: Map<number, Step>;
}

const copy = (state: State): State => ({
  have: new Map(state.have),
  steps: new Map([...state.steps].map(([key, step]) => [key, { ...step, used: new Map(step.used) }])),
});

const add = (map: Map<number, number>, key: number, n: number) => map.set(key, (map.get(key) ?? 0) + n);

/**
 * How many of `target` can be made from `have`. It uses what is in hand first; what is missing it crafts, trying each
 * item's recipes in order (the usual one first) and, for "any of these" ingredients, each item in turn, splitting
 * between them when one alone is not enough (some oak planks and some birch planks). An item is never used to make
 * itself, and a dyeing recipe never feeds another dyeing recipe. The furnace's fuel is not counted.
 */
export function plan(book: Book, have: ReadonlyMap<number, number>, target: number, limit = 10_000_000, budget = 300_000): Plan {
  let work = 0;

  /** Can `times` crafts of `recipe` be made? On success the state holds the result and the step. */
  function make(state: State, recipe: Recipe, times: number, path: readonly number[], dyeing: boolean): boolean {
    if (++work > budget) throw new TooBig();
    const inner = [...path, recipe.result];
    const used = new Map<number, number>();
    for (const part of recipe.parts) {
      const got = take(state, part.choice.items, part.n * times, inner, dyeing || recipe.kind === 'dye', false);
      if (got.short > 0) return false;
      for (const [item, n] of got.used) add(used, item, n);
    }
    add(state.have, recipe.result, times * recipe.count);
    const step = state.steps.get(recipe.index);
    if (step) {
      step.times += times;
      for (const [item, n] of used) add(step.used, item, n);
    } else {
      state.steps.set(recipe.index, { recipe, times, used });
    }
    return true;
  }

  /**
   * Takes `wanted` of any of `items` out of the state, crafting what is not in hand. Returns what it took and how
   * many it could not get. With `asMany`, it makes as many as it can; otherwise a shortfall fails the whole craft,
   * so it does not look for the most it can make with the last way left.
   */
  function take(
    state: State,
    items: readonly number[],
    wanted: number,
    path: readonly number[],
    dyeing: boolean,
    asMany: boolean,
    order?: Recipe[],
  ) {
    const used = new Map<number, number>();
    let short = wanted;
    const grab = () => {
      for (const item of items) {
        const n = path.includes(item) ? 0 : Math.min(state.have.get(item) ?? 0, short);
        if (n > 0) {
          state.have.set(item, state.have.get(item)! - n);
          add(used, item, n);
          short -= n;
        }
      }
    };
    grab();
    const ways = order ?? items
      .filter((item) => !path.includes(item))
      .flatMap((item) => book.recipesOf(item).filter((recipe) => !(dyeing && recipe.kind === 'dye')));
    for (const [i, recipe] of ways.entries()) {
      if (short === 0) break;
      const all = Math.ceil(short / recipe.count);
      const last = i === ways.length - 1 && !asMany;
      if (!asMany) {
        const trial = copy(state);
        if (make(trial, recipe, all, path, dyeing)) {
          Object.assign(state, trial);
          grab();
          continue;
        }
        if (last) break;
      }
      // Not enough for all of it: the most crafts this way allows (try 1, 2, 4... then halve the gap), then the next way.
      const most = asMany ? all : all - 1;
      let best: State | undefined;
      let good = 0;
      let bad = most + 1;
      for (let times = 1; times < bad; times = Math.min(times * 2, most)) {
        const trial = copy(state);
        if (!make(trial, recipe, times, path, dyeing)) {
          bad = times;
          break;
        }
        [best, good] = [trial, times];
        if (times === most) break;
      }
      while (bad - good > 1) {
        const mid = Math.floor((good + bad) / 2);
        const trial = copy(state);
        if (make(trial, recipe, mid, path, dyeing)) [best, good] = [trial, mid];
        else bad = mid;
      }
      if (best) {
        Object.assign(state, best);
        grab();
      }
    }
    return { used, short };
  }

  // Each of the item's recipes gets a turn at going first, and the best wins: 10 bamboo make 5 sticks the bamboo way,
  // but only 4 through a bamboo block and planks.
  const recipes = book.recipesOf(target);
  let best: { state: State; made: number } | undefined;
  for (const first of recipes) {
    const state: State = { have: new Map([...have].filter(([item, n]) => item !== target && n > 0)), steps: new Map() };
    const order = [first, ...recipes.filter((recipe) => recipe !== first)];
    const made = limit - take(state, [target], limit, [], false, true, order).short;
    if (!best || made > best.made) best = { state, made };
  }
  const made = best?.made ?? 0;
  return {
    made,
    steps: best && made > 0 ? [...best.state.steps.values()] : [],
    left: new Map([...(best?.state.have ?? have)].filter(([, n]) => n > 0)),
    capped: made >= limit,
  };
}
