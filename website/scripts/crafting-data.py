"""The crafting calculator's data (/wiki/ferramentas/calculadora/), made from the game's own files on this PC.

Writes what the page uses:
  src/data/crafting.json                       every crafting-table recipe (shaped, shapeless, dyeing) and every
                                               furnace recipe, each item's Portuguese name and stack size
  public/wiki/ferramentas/calculadora/itens/   one picture per item, <item>.webp, 32 x 32; the page loads only the
                                               ones it shows (the folder is emptied first)

Run it after a Minecraft update (Python 3 with Pillow and numpy; Java 21 or newer), from website/:
  python -B scripts/crafting-data.py --server-jar <vanilla server jar, e.g. Paper's cache/mojang_1.21.11.jar>
      --client-jar <the same version's client jar> --names <GeoEconomy's item-names-pt.properties> --java <java.exe>

Nothing is downloaded. The recipes and item tags come from the server jar (data/minecraft/...); the stack sizes from
the game's own data generator, run from that jar (its "items" report); the names from GeoEconomy's list (the game's
own pt_br.json, by material); the pictures from the client jar (item models and textures). Blocks are drawn from
their models as small isometric pictures; a few items the game draws with code (chests, beds, banners, shulker
boxes, heads, the decorated pot) get a simple picture from their textures.

Left out, as the page says: the stonecutter, the smithing table, the furnace's twins (blast furnace, smoker,
campfire: the same results as the furnace) and the special recipes (fireworks, dyed armour, map and book copies,
banner copies, shield patterns, tipped arrows, repairs).
"""
import argparse
import io
import json
import math
import os
import re
import subprocess
import sys
import tempfile
import unicodedata
import zipfile

import numpy as np
from PIL import Image, ImageDraw

ICON = 32  # px per picture in the sheet
SUPER = 4  # blocks are drawn this many times larger, then reduced (smooth edges)

KINDS = {'minecraft:crafting_shaped': 0, 'minecraft:crafting_shapeless': 0, 'minecraft:crafting_transmute': 2,
         'minecraft:smelting': 1}
# Kind 0: crafting table; 1: furnace; 2: crafting table, only changes an item's colour (dyeing). The page never chains
# one dyeing into another, so "a red bed from a blue bed from a green bed..." is not explored.

# Names for the "any of these" ingredients with more than three items (three or fewer are listed: "A, B ou C").
TAG_LABELS = {
    'planks': 'Qualquer tábua',
    'wooden_tool_materials': 'Qualquer tábua',
    'shulker_boxes': 'Qualquer caixa de shulker',
    'bundles': 'Qualquer trouxa',
    'wooden_slabs': 'Qualquer laje de madeira',
    'logs': 'Qualquer tronco ou caule',
    'logs_that_burn': 'Qualquer tronco (não vale caule do Nether)',
    'eggs': 'Qualquer ovo',
    'wool': 'Qualquer lã',
    'leaves': 'Qualquer folha',
    'stone_tool_materials': 'Pedregulho, pedra-negra ou pedregulho de ardosiabissal',
    'stone_crafting_materials': 'Pedregulho, pedra-negra ou pedregulho de ardosiabissal',
}
# Lists written in the recipe itself (not a tag), named by what their items have in common.
LIST_LABELS = [
    (r'_bed$', 'Qualquer cama de outra cor'),
    (r'_wool$', 'Qualquer lã de outra cor'),
    (r'_carpet$', 'Qualquer tapete de outra cor'),
    (r'_harness$', 'Qualquer arreio de outra cor'),
    (r'^golden_', 'Ferramenta, arma ou armadura de ouro'),
    (r'^(iron|chainmail)_', 'Ferramenta, arma ou armadura de ferro ou malha'),
    (r'^copper_', 'Ferramenta, arma ou armadura de cobre'),
]

DYE_RGB = {
    'white': 0xF9FFFE, 'orange': 0xF9801D, 'magenta': 0xC74EBD, 'light_blue': 0x3AB3DA, 'yellow': 0xFED83D,
    'lime': 0x80C71F, 'pink': 0xF38BAA, 'gray': 0x474F52, 'light_gray': 0x9D9D97, 'cyan': 0x169C9C,
    'purple': 0x8932B8, 'blue': 0x3C44AA, 'brown': 0x835432, 'green': 0x5E7C16, 'red': 0xB02E26, 'black': 0x1D1D21,
}


def fold(text):
    return ''.join(c for c in unicodedata.normalize('NFD', text.lower()) if unicodedata.category(c) != 'Mn')


def short(ref):
    return ref.split(':', 1)[-1]


class Game:
    def __init__(self, server_jar, client_jar):
        outer = zipfile.ZipFile(server_jar)
        inner = [n for n in outer.namelist() if re.fullmatch(r'META-INF/versions/[^/]+/server-[^/]+\.jar', n)]
        self.server = zipfile.ZipFile(io.BytesIO(outer.read(inner[0]))) if inner else outer
        self.client = zipfile.ZipFile(client_jar)
        self.client_names = set(self.client.namelist())
        self.version = json.loads(self.server.read('version.json'))['id']
        self._tags, self._models, self._textures = {}, {}, {}

    def tag(self, name):
        if name not in self._tags:
            data = json.loads(self.server.read(f'data/minecraft/tags/item/{name}.json'))
            members = []
            for value in data['values']:
                value = value['id'] if isinstance(value, dict) else value
                members += self.tag(short(value[1:])) if value.startswith('#') else [short(value)]
            self._tags[name] = members
        return self._tags[name]

    def recipes(self):
        for name in sorted(self.server.namelist()):
            if name.startswith('data/minecraft/recipe/') and name.endswith('.json'):
                yield name.rsplit('/', 1)[1][:-5], json.loads(self.server.read(name))

    def model(self, ref):
        path = short(ref)
        if path not in self._models:
            name = f'assets/minecraft/models/{path}.json'
            self._models[path] = json.loads(self.client.read(name)) if name in self.client_names else None
        return self._models[path]

    def texture(self, ref):
        """A texture, RGBA, only its first frame (animated textures are strips)."""
        path = short(ref)
        if path not in self._textures:
            name = f'assets/minecraft/textures/{path}.png'
            if name not in self.client_names:
                self._textures[path] = None
            else:
                image = Image.open(io.BytesIO(self.client.read(name))).convert('RGBA')
                if image.height > image.width:
                    image = image.crop((0, 0, image.width, image.width))
                self._textures[path] = image
        return self._textures[path]

    def item_definition(self, item):
        name = f'assets/minecraft/items/{item}.json'
        return json.loads(self.client.read(name))['model'] if name in self.client_names else None


def stack_sizes(server_jar, java):
    """Each item's stack size, from the game's own data generator (the "items" report)."""
    with tempfile.TemporaryDirectory() as work:
        run = subprocess.run([java, '-DbundlerMainClass=net.minecraft.data.Main', '-jar', os.path.abspath(server_jar),
                              '--reports', '--output', 'out'], cwd=work, capture_output=True, text=True)
        if run.returncode:
            sys.exit('The data generator failed:\n' + run.stdout[-2000:] + run.stderr[-2000:])
        with open(os.path.join(work, 'out', 'reports', 'items.json'), encoding='utf-8') as f:
            report = json.load(f)
    return {short(item): data['components'].get('minecraft:max_stack_size', 64) for item, data in report.items()}


def read_names(path):
    names = {}
    with open(path, encoding='utf-8') as f:
        for line in f:
            if '=' in line and not line.startswith('#'):
                key, value = line.rstrip('\n').split('=', 1)
                names[key.lower()] = value
    return names


# ---------------------------------------------------------------------------------------------------------------
# Recipes

def build(game, names, stacks):
    choices, choice_index = [], {}
    recipes, skipped = [], {}

    def choice(members, label=None):
        members = tuple(dict.fromkeys(members))
        if len(members) == 1:
            label = None
        elif label is None:
            label = list_label(members)
        key = (tuple(sorted(members)), label)
        if key not in choice_index:
            choice_index[key] = len(choices)
            choices.append((members, label))
        return choice_index[key]

    def list_label(members):
        if len(members) <= 3:
            words = [names[m] for m in members]
            return ', '.join(words[:-1]) + ' ou ' + words[-1]
        for pattern, label in LIST_LABELS:
            if all(re.search(pattern, m) for m in members):
                return label
        print(f'  ! no name for the list {members[:4]}...: add one to LIST_LABELS', file=sys.stderr)
        return 'Qualquer um: ' + ', '.join(names[m] for m in members[:3]) + '…'

    def ingredient(value):
        if isinstance(value, str) and value.startswith('#'):
            tag = short(value[1:])
            members = game.tag(tag)
            label = TAG_LABELS.get(tag)
            if label is None and len(members) > 3:
                base = re.match(r'(\w+)_(logs|stems)$', tag)
                if base and f'{base.group(1)}_{base.group(2)[:-1]}' in names:
                    label = 'Qualquer ' + names[f'{base.group(1)}_{base.group(2)[:-1]}'].lower()
                else:
                    print(f'  ! no name for the tag #{tag}: add one to TAG_LABELS', file=sys.stderr)
            return choice(members, label)
        values = [value] if isinstance(value, str) else value
        return choice([short(v) for v in values])

    for rid, data in game.recipes():
        kind = KINDS.get(data['type'])
        if kind is None:
            skipped[data['type']] = skipped.get(data['type'], 0) + 1
            continue
        if data['type'] == 'minecraft:crafting_shaped':
            uses = {}
            for row in data['pattern']:
                for symbol in row:
                    if symbol != ' ':
                        uses[symbol] = uses.get(symbol, 0) + 1
            parts = [(ingredient(data['key'][symbol]), n) for symbol, n in uses.items()]
        elif data['type'] == 'minecraft:crafting_shapeless':
            parts = [(ingredient(value), 1) for value in data['ingredients']]
        elif data['type'] == 'minecraft:crafting_transmute':
            parts = [(ingredient(data['input']), 1), (ingredient(data['material']), 1)]
        else:
            parts = [(ingredient(data['ingredient']), 1)]
        if rid.startswith('dye_'):
            kind = 2
        groups = {}
        for c, n in parts:
            groups[c] = groups.get(c, 0) + n
        result = short(data['result']['id'])
        recipes.append((rid, result, data['result'].get('count', 1), kind, list(groups.items())))

    def rank(recipe):
        rid, result, _, kind, groups = recipe
        if rid == result:
            score = 0
        elif kind == 1 and any(m.startswith('raw_') for c, _ in groups for m in choices[c][0]):
            score = 1  # ingots from raw ore before ingots from ore blocks
        elif kind == 2:
            score = 5
        elif re.search(r'_from_.*(_block|nuggets)$', rid):
            score = 4  # taking a storage block apart
        else:
            score = 2 + kind
        return (score, rid)

    # Items: every result and every ingredient, sorted by name; their index is also their picture's place.
    used = {r[1] for r in recipes} | {m for members, _ in choices for m in members}
    order = sorted(used, key=lambda item: (fold(names[item]), item))
    index = {item: i for i, item in enumerate(order)}
    by_result = {}
    for recipe in recipes:
        by_result.setdefault(recipe[1], []).append(recipe)
    out_recipes = []
    for result in sorted(by_result, key=index.get):
        for rid, _, count, kind, groups in sorted(by_result[result], key=rank):
            out_recipes.append([index[result], count, kind, [[c, n] for c, n in groups]])
    out_choices = [[[index[m] for m in members]] + ([label] if label else []) for members, label in choices]
    items = [[item, names[item], stacks.get(item, 64)] for item in order]
    return order, {'version': game.version, 'items': items, 'choices': out_choices, 'recipes': out_recipes}, skipped


# ---------------------------------------------------------------------------------------------------------------
# Pictures

def argb(value):
    return value & 0xFFFFFF


def tint_colours(game, tints):
    colours = []
    for tint in tints or []:
        kind = short(tint.get('type', ''))
        if 'value' in tint:
            colours.append(argb(tint['value']))
        elif kind == 'grass':
            grass = game.texture('colormap/grass')
            t = max(0.0, min(1.0, tint.get('temperature', 0.5)))
            d = max(0.0, min(1.0, tint.get('downfall', 1.0))) * t
            r, g, b, _ = grass.getpixel((int((1 - t) * 255), int((1 - d) * 255)))
            colours.append((r << 16) | (g << 8) | b)
        elif 'default' in tint:
            colours.append(argb(tint['default']))
        else:
            colours.append(0xFFFFFF)
    return colours


def tinted(image, colour):
    if colour is None or colour == 0xFFFFFF:
        return image
    r, g, b = (colour >> 16) & 255, (colour >> 8) & 255, colour & 255
    pixels = np.asarray(image).astype(np.float32)
    pixels[..., 0] *= r / 255
    pixels[..., 1] *= g / 255
    pixels[..., 2] *= b / 255
    return Image.fromarray(pixels.round().astype(np.uint8), 'RGBA')


def shaded(image, factor):
    pixels = np.asarray(image).astype(np.float32)
    pixels[..., :3] *= factor
    return Image.fromarray(pixels.round().astype(np.uint8), 'RGBA')


def resolve(definition):
    """An item definition's model as shown in an inventory: (kind, model or special data, tints)."""
    kind = short(definition['type'])
    if kind == 'model':
        return 'model', definition['model'], definition.get('tints')
    if kind == 'special':
        return 'special', definition, None
    if kind == 'condition':
        return resolve(definition['on_false'])
    if kind == 'select':
        if short(definition.get('property', '')) == 'display_context':
            for case in definition['cases']:
                when = case['when'] if isinstance(case['when'], list) else [case['when']]
                if 'gui' in when:
                    return resolve(case['model'])
        return resolve(definition.get('fallback') or definition['cases'][0]['model'])
    if kind == 'range_dispatch':
        return resolve(definition.get('fallback') or definition['entries'][0]['model'])
    if kind == 'composite':
        return resolve(definition['models'][0])
    raise ValueError(kind)


def flatten(game, ref):
    """A model with its parents merged: (root, textures, elements, gui display)."""
    textures, elements, gui, root = {}, None, None, None
    while ref:
        model = game.model(ref)
        root = short(ref)
        if model is None:
            break
        for key, value in model.get('textures', {}).items():
            textures.setdefault(key, value)
        if elements is None and 'elements' in model:
            elements = model['elements']
        if gui is None and 'gui' in model.get('display', {}):
            gui = model['display']['gui']
        ref = model.get('parent')
    return root, textures, elements, gui


def texture_ref(textures, ref):
    for _ in range(10):
        if not ref or not ref.startswith('#'):
            return ref
        ref = textures.get(ref[1:])
    return None


def draw_flat(game, textures, tints):
    canvas = Image.new('RGBA', (16, 16))
    for i in range(10):
        ref = textures.get(f'layer{i}')
        if not ref:
            break
        image = game.texture(texture_ref(textures, ref))
        if image is None:
            continue
        if image.size != (16, 16):
            image = image.resize((16, 16), Image.NEAREST)
        canvas.alpha_composite(tinted(image, tints[i] if i < len(tints) else None))
    return canvas.resize((ICON, ICON), Image.NEAREST)


# The face's corners as (top-left, top-right, bottom-left) seen from outside, and the default UV.
CORNERS = {
    'north': lambda f, t: ((t[0], t[1], f[2]), (f[0], t[1], f[2]), (t[0], f[1], f[2])),
    'south': lambda f, t: ((f[0], t[1], t[2]), (t[0], t[1], t[2]), (f[0], f[1], t[2])),
    'east': lambda f, t: ((t[0], t[1], t[2]), (t[0], t[1], f[2]), (t[0], f[1], t[2])),
    'west': lambda f, t: ((f[0], t[1], f[2]), (f[0], t[1], t[2]), (f[0], f[1], f[2])),
    'up': lambda f, t: ((f[0], t[1], f[2]), (t[0], t[1], f[2]), (f[0], t[1], t[2])),
    'down': lambda f, t: ((f[0], f[1], t[2]), (t[0], f[1], t[2]), (f[0], f[1], f[2])),
}
DEFAULT_UV = {
    'north': lambda f, t: (16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]),
    'south': lambda f, t: (f[0], 16 - t[1], t[0], 16 - f[1]),
    'east': lambda f, t: (16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]),
    'west': lambda f, t: (f[2], 16 - t[1], t[2], 16 - f[1]),
    'up': lambda f, t: (f[0], f[2], t[0], t[2]),
    'down': lambda f, t: (f[0], 16 - t[2], t[0], 16 - f[2]),
}
NORMALS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0),
           'down': (0, -1, 0)}


def rotation_matrix(degrees):
    x, y, z = (math.radians(a) for a in degrees)
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rx @ ry @ rz


def draw_elements(elements, face_image, gui):
    """Blocks: each box of the model, its visible faces, far ones first. `face_image(face)` gives the face's
    picture already cut to its UV (or None)."""
    gui = gui or {'rotation': [30, 225, 0], 'scale': [0.625] * 3}
    rot = rotation_matrix(gui.get('rotation', [0, 0, 0]))
    scale = np.array(gui.get('scale', [1, 1, 1]), dtype=float)
    move = np.array(gui.get('translation', [0, 0, 0]), dtype=float)
    size = ICON * SUPER
    unit = size / 16

    def screen(point):
        p = rot @ ((np.array(point, dtype=float) - 8) * scale) + move
        return np.array([size / 2 + p[0] * unit, size / 2 - p[1] * unit]), p[2]

    faces = []
    for element in elements:
        f, t = element['from'], element['to']
        for side, face in element.get('faces', {}).items():
            normal = rot @ (np.array(NORMALS[side], dtype=float) * np.sign(scale))
            if normal[2] <= 1e-6:
                continue
            image = face_image(face, side, f, t)
            if image is None:
                continue
            corners = CORNERS[side](f, t)
            points = [screen(c) for c in corners]
            depth = sum(z for _, z in points) / 3
            brightness = 1.0 if normal[1] > 0.5 else (0.82 if normal[0] < 0 else 0.62)
            faces.append((depth, image, [p for p, _ in points], brightness))
    canvas = Image.new('RGBA', (size, size))
    for _, image, (tl, tr, bl), brightness in sorted(faces, key=lambda face: face[0]):
        w, h = image.size
        # Screen point = tl + (u / w) * (tr - tl) + (v / h) * (bl - tl); PIL wants the inverse.
        m = np.array([[(tr - tl)[0] / w, (bl - tl)[0] / h], [(tr - tl)[1] / w, (bl - tl)[1] / h]])
        if abs(np.linalg.det(m)) < 1e-6:
            continue
        inv = np.linalg.inv(m)
        offset = -inv @ tl
        layer = shaded(image, brightness).transform(
            (size, size), Image.AFFINE, (inv[0, 0], inv[0, 1], offset[0], inv[1, 0], inv[1, 1], offset[1]),
            resample=Image.NEAREST)
        mask = Image.new('L', (size, size))
        br = tr + bl - tl
        ImageDraw.Draw(mask).polygon([tuple(tl), tuple(tr), tuple(br), tuple(bl)], fill=255)
        alpha = Image.fromarray(np.minimum(np.asarray(layer)[..., 3], np.asarray(mask)), 'L')
        layer.putalpha(alpha)
        canvas.alpha_composite(layer)
    return canvas.resize((ICON, ICON), Image.BOX)


def cut(image, uv, rotation=0):
    """The part of a texture a face shows. `uv` in texture pixels; a reversed range flips the picture."""
    u1, v1, u2, v2 = uv
    left, right, top, bottom = (int(round(a)) for a in (min(u1, u2), max(u1, u2), min(v1, v2), max(v1, v2)))
    if right <= left or bottom <= top:
        return None
    part = image.crop((left, top, right, bottom))
    if u1 > u2:
        part = part.transpose(Image.FLIP_LEFT_RIGHT)
    if v1 > v2:
        part = part.transpose(Image.FLIP_TOP_BOTTOM)
    if rotation:
        part = part.rotate(-rotation, expand=True)
    return part


def draw_block(game, textures, elements, gui, tints):
    def face_image(face, side, f, t):
        ref = face.get('texture', '')
        image = game.texture(texture_ref(textures, '#' + ref if ref in textures else ref) or '')
        if image is None:
            return None
        k = image.width / 16
        uv = face.get('uv') or DEFAULT_UV[side](f, t)
        part = cut(image, [a * k for a in uv], face.get('rotation', 0))
        if part is not None and 'tintindex' in face and face['tintindex'] < len(tints):
            part = tinted(part, tints[face['tintindex']])
        return part
    return draw_elements(elements, face_image, gui)


def box(f, t, faces):
    """A box for a hand-made model: `faces` maps a side to (texture, uv in that texture's pixels)."""
    return {'from': f, 'to': t, 'faces': {side: {'pix': value} for side, value in faces.items()}}


def draw_boxes(game, boxes, gui=None, colour=None):
    def face_image(face, side, f, t):
        texture, uv = face['pix']
        image = game.texture(texture)
        part = cut(image, uv) if image is not None else None
        return tinted(part, colour) if part is not None and colour else part
    return draw_elements(boxes, face_image, gui)


def draw_special(game, item, special):
    kind = short(special['model']['type'])
    data = special['model']
    if kind == 'chest':
        tex = 'entity/chest/' + short(data.get('texture', 'normal'))
        lid_side, base_side = (14, 14, 28, 19), (14, 33, 28, 43)
        boxes = [
            box([1, 0, 1], [15, 10, 15], {'up': (tex, (14, 19, 28, 33)), 'north': (tex, base_side),
                                          'south': (tex, base_side), 'east': (tex, base_side), 'west': (tex, base_side)}),
            box([1, 9, 1], [15, 14, 15], {'up': (tex, (14, 0, 28, 14)), 'north': (tex, lid_side),
                                          'south': (tex, lid_side), 'east': (tex, lid_side), 'west': (tex, lid_side)}),
            box([15, 7, 7], [16, 11, 9], {'east': (tex, (1, 1, 3, 5)), 'north': (tex, (0, 1, 1, 5)),
                                          'up': (tex, (1, 0, 3, 1))}),
        ]
        return draw_boxes(game, boxes)
    if kind == 'bed':
        tex = 'entity/bed/' + short(data['texture'])
        side = (0, 6, 6, 22)
        boxes = [box([0, 0, 0], [16, 9, 16], {'up': (tex, (6, 6, 22, 22)), 'north': (tex, (22, 6, 28, 22)),
                                               'east': (tex, side)})]
        # The mattress's sides are drawn standing in the texture; turn them to lie down.
        def face_image(face, s, f, t):
            texture, uv = face['pix']
            part = cut(game.texture(texture), uv)
            return part.rotate(90, expand=True) if s != 'up' else part
        return draw_elements(boxes, face_image, None)
    if kind == 'shulker_box':
        texture = short(data.get('texture', 'shulker'))
        colour = texture[len('shulker_'):] if texture.startswith('shulker_') else ''
        tex = f'block/{colour}_shulker_box' if colour else 'block/shulker_box'
        return draw_boxes(game, [box([0, 0, 0], [16, 16, 16], {s: (tex, (0, 0, 16, 16)) for s in NORMALS})])
    if kind == 'banner':
        cloth = tinted(game.texture('entity/banner/base').crop((1, 1, 21, 41)), DYE_RGB[data['color']])
        base = game.texture('entity/banner_base').crop((1, 1, 21, 41))
        flag = Image.alpha_composite(base, cloth) if base.getbbox() else cloth
        canvas = Image.new('RGBA', (ICON, ICON))
        flag = flag.resize((13, 26), Image.BOX)
        canvas.alpha_composite(flag, ((ICON - 13) // 2, 4))
        bar = Image.new('RGBA', (19, 2), (124, 92, 52, 255))
        canvas.alpha_composite(bar, ((ICON - 19) // 2, 2))
        return canvas
    if kind == 'head':
        tex = {'creeper': 'entity/creeper/creeper', 'wither_skeleton': 'entity/skeleton/wither_skeleton',
               'skeleton': 'entity/skeleton/skeleton', 'zombie': 'entity/zombie/zombie',
               'piglin': 'entity/piglin/piglin', 'dragon': None}.get(short(data.get('kind', '')))
        if tex:
            faces = {'up': (tex, (8, 0, 16, 8)), 'north': (tex, (8, 8, 16, 16)), 'east': (tex, (0, 8, 8, 16)),
                     'south': (tex, (24, 8, 32, 16)), 'west': (tex, (16, 8, 24, 16))}
            return draw_boxes(game, [box([4, 0, 4], [12, 8, 12], faces)], {'rotation': [30, 225, 0], 'scale': [1] * 3})
    if kind == 'decorated_pot':
        side, top = 'entity/decorated_pot/decorated_pot_side', 'entity/decorated_pot/decorated_pot_base'
        faces = {s: (side, (0, 0, 16, 16)) for s in ('north', 'south', 'east', 'west')}
        faces['up'] = (top, (0, 13, 14, 27))
        return draw_boxes(game, [box([1, 0, 1], [15, 16, 15], faces)])
    if kind == 'shield':
        part = game.texture('entity/shield_base_nopattern').crop((1, 1, 13, 23))
        canvas = Image.new('RGBA', (ICON, ICON))
        canvas.alpha_composite(part.resize((12, 22), Image.NEAREST), (10, 5))
        return canvas
    # Anything else: its "base" model, else its particle texture, flat.
    root, textures, elements, gui = flatten(game, special['base'])
    if elements:
        return draw_block(game, textures, elements, gui, [])
    ref = texture_ref(textures, textures.get('particle'))
    image = game.texture(ref) if ref else None
    return image.resize((ICON, ICON), Image.NEAREST) if image else None


def picture(game, item):
    definition = game.item_definition(item)
    if definition is None:
        return None
    kind, model, tints = resolve(definition)
    if kind == 'special':
        return draw_special(game, item, model)
    tints = tint_colours(game, tints)
    root, textures, elements, gui = flatten(game, model)
    if root in ('builtin/generated', 'item/generated') or (elements is None and 'layer0' in textures):
        return draw_flat(game, textures, tints)
    if elements:
        return draw_block(game, textures, elements, gui, tints)
    return None


def pictures(game, order, folder):
    for old in os.listdir(folder):
        if old.endswith('.webp'):
            os.remove(os.path.join(folder, old))
    missing, total = [], 0
    for item in order:
        image = picture(game, item)
        if image is None or not image.getbbox():
            missing.append(item)
            continue
        path = os.path.join(folder, f'{item}.webp')
        image.save(path, 'WEBP', lossless=True, quality=100, method=6)
        total += os.path.getsize(path)
    return missing, total


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--server-jar', required=True)
    parser.add_argument('--client-jar', required=True)
    parser.add_argument('--names', required=True)
    parser.add_argument('--java', default='java')
    parser.add_argument('--out', default='.', help="the website folder (default: here)")
    args = parser.parse_args()

    game = Game(args.server_jar, args.client_jar)
    names = read_names(args.names)
    stacks = stack_sizes(args.server_jar, args.java)
    order, data, skipped = build(game, names, stacks)
    json_path = os.path.join(args.out, 'src', 'data', 'crafting.json')
    folder = os.path.join(args.out, 'public', 'wiki', 'ferramentas', 'calculadora', 'itens')
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    os.makedirs(folder, exist_ok=True)
    with open(json_path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, separators=(',', ':'))
        f.write('\n')
    missing, total = pictures(game, order, folder)
    print(f'Minecraft {game.version}: {len(data["items"])} items, {len(data["recipes"])} recipes, '
          f'{len(data["choices"])} ingredient choices')
    print(f'  {json_path}: {os.path.getsize(json_path) // 1024} KB; '
          f'{len(order) - len(missing)} pictures in {folder}: {total // 1024} KB')
    print('  left out: ' + ', '.join(f'{short(k)} {v}' for k, v in sorted(skipped.items())))
    if missing:
        print(f'  ! no picture for {len(missing)} items: {", ".join(missing)}', file=sys.stderr)


if __name__ == '__main__':
    main()
