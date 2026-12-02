"""Generates textures and JSON models for pen, coup item, suits, flags and the flag block.
Run from the project root:  python3 tools/generate_missing_assets.py   (requires Pillow)"""
import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/diplomatecraft')
TEX = os.path.join(ASSETS, 'textures')
MODELS = os.path.join(ASSETS, 'models')
for sub in ('item', 'block', 'flag', 'models/armor'):
    os.makedirs(os.path.join(TEX, sub), exist_ok=True)
for sub in ('item', 'block'):
    os.makedirs(os.path.join(MODELS, sub), exist_ok=True)
os.makedirs(os.path.join(ASSETS, 'blockstates'), exist_ok=True)


def write_json(path, data):
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2)


# ---------------------------------------------------------------- flags (96x64)
W, H = 96, 64
RED = (206, 32, 41); WHITE = (255, 255, 255); BLUE = (0, 40, 104); GREEN = (0, 146, 70)
BLACK = (20, 20, 20); YELLOW = (255, 213, 0); NAVY = (0, 33, 71); ORANGE = (237, 135, 0)


def stripes(colors, horizontal=True):
    img = Image.new('RGB', (W, H))
    d = ImageDraw.Draw(img)
    n = len(colors)
    for i, c in enumerate(colors):
        if horizontal:
            d.rectangle([0, i * H // n, W, (i + 1) * H // n], fill=c)
        else:
            d.rectangle([i * W // n, 0, (i + 1) * W // n, H], fill=c)
    return img


def usa():
    img = stripes([RED, WHITE] * 6 + [RED])
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 42, 34], fill=(60, 59, 110))
    for y in range(4, 32, 7):
        for x in range(4, 40, 7):
            d.rectangle([x, y, x + 2, y + 2], fill=WHITE)
    return img


def uk():
    img = Image.new('RGB', (W, H), (1, 33, 105))
    d = ImageDraw.Draw(img)
    d.line([(0, 0), (W, H)], fill=WHITE, width=10)
    d.line([(0, H), (W, 0)], fill=WHITE, width=10)
    d.line([(0, 0), (W, H)], fill=RED, width=4)
    d.line([(0, H), (W, 0)], fill=RED, width=4)
    d.rectangle([W // 2 - 8, 0, W // 2 + 8, H], fill=WHITE)
    d.rectangle([0, H // 2 - 8, W, H // 2 + 8], fill=WHITE)
    d.rectangle([W // 2 - 4, 0, W // 2 + 4, H], fill=RED)
    d.rectangle([0, H // 2 - 4, W, H // 2 + 4], fill=RED)
    return img


def spain():
    img = stripes([(170, 21, 27), YELLOW, (170, 21, 27)])
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, W, H // 4], fill=(170, 21, 27))
    d.rectangle([0, 3 * H // 4, W, H], fill=(170, 21, 27))
    d.rectangle([0, H // 4, W, 3 * H // 4], fill=YELLOW)
    return img


def serbia():
    img = stripes([(198, 54, 60), (12, 64, 118), WHITE])
    d = ImageDraw.Draw(img)
    d.rectangle([14, 20, 26, 40], fill=(198, 54, 60), outline=YELLOW)
    return img


def canada():
    img = Image.new('RGB', (W, H), WHITE)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 23, H], fill=(216, 6, 33))
    d.rectangle([72, 0, W, H], fill=(216, 6, 33))
    d.polygon([(48, 12), (54, 28), (64, 24), (59, 40), (66, 44), (50, 48), (50, 56),
               (46, 56), (46, 48), (30, 44), (37, 40), (32, 24), (42, 28)], fill=(216, 6, 33))
    return img


FLAGS = {
    'usa': usa,
    'united_kingdom': uk,
    'france': lambda: stripes([BLUE, WHITE, RED], horizontal=False),
    'italy': lambda: stripes([GREEN, WHITE, RED], horizontal=False),
    'spain': spain,
    'germany': lambda: stripes([BLACK, RED, YELLOW]),
    'poland': lambda: stripes([WHITE, (220, 20, 60)]),
    'ukraine': lambda: stripes([(0, 87, 183), (255, 215, 0)]),
    'russia': lambda: stripes([WHITE, (0, 57, 166), (213, 43, 30)]),
    'serbia': serbia,
    'canada': canada,
}
for name, fn in FLAGS.items():
    img = fn().convert('RGBA')
    img.save(os.path.join(TEX, 'flag', name + '.png'))

# ---------------------------------------------------------------- flag pole + block particle
pole = Image.new('RGBA', (16, 16), (150, 150, 155, 255))
pd = ImageDraw.Draw(pole)
pd.rectangle([0, 0, 15, 3], fill=(190, 190, 195, 255))
pd.rectangle([0, 12, 15, 15], fill=(100, 100, 105, 255))
pole.save(os.path.join(TEX, 'block', 'flag_pole.png'))

# ---------------------------------------------------------------- item icons (32x32)
def canvas():
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def pen_icon():
    img, d = canvas()
    d.line([(6, 26), (24, 8)], fill=(25, 35, 80, 255), width=5)
    d.line([(7, 25), (23, 9)], fill=(60, 80, 150, 255), width=2)
    d.polygon([(3, 29), (6, 22), (9, 26)], fill=(40, 40, 40, 255))
    d.line([(24, 8), (27, 5)], fill=(201, 164, 76, 255), width=3)
    return img


def coup_icon():
    img, d = canvas()
    d.rectangle([5, 5, 26, 26], fill=(30, 30, 34, 255), outline=(160, 40, 45, 255))
    d.polygon([(16, 8), (18, 14), (24, 14), (19, 18), (21, 24), (16, 20), (11, 24), (13, 18), (8, 14), (14, 14)],
              fill=(200, 40, 45, 255))
    return img


def flag_icon():
    img, d = canvas()
    d.rectangle([6, 3, 8, 29], fill=(170, 170, 175, 255))
    d.rectangle([9, 4, 26, 16], fill=(0, 87, 183, 255))
    d.rectangle([9, 10, 26, 16], fill=(255, 215, 0, 255))
    return img


TIE = {'red': (190, 30, 40), 'green': (30, 130, 60), 'black': (15, 15, 15),
       'gray': (120, 120, 125), 'purple': (110, 50, 140)}
JACKET = {'black': (28, 28, 32), 'gray': (115, 118, 125)}
VARIANTS = [(j, t) for j in ('black', 'gray') for t in ('red', 'green', 'black', 'gray', 'purple')]


def suit_icon(jacket, tie):
    img, d = canvas()
    jc = JACKET[jacket] + (255,)
    d.polygon([(10, 4), (22, 4), (28, 10), (25, 28), (7, 28), (4, 10)], fill=jc, outline=(0, 0, 0, 255))
    d.polygon([(13, 4), (19, 4), (16, 14)], fill=(240, 240, 240, 255))
    d.polygon([(15, 8), (17, 8), (18, 22), (16, 24), (14, 22)], fill=TIE[tie] + (255,))
    return img


def suit_armor(jacket, tie):
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    jc = JACKET[jacket] + (255,)
    dark = tuple(max(0, c - 18) for c in JACKET[jacket]) + (255,)
    d.rectangle([16, 16, 39, 31], fill=jc)      # body
    d.rectangle([40, 16, 55, 31], fill=jc)      # arms
    d.rectangle([0, 16, 15, 31], fill=dark)     # legs
    d.rectangle([22, 20, 25, 22], fill=(240, 240, 240, 255))  # shirt collar on front
    d.rectangle([23, 20, 24, 31], fill=(240, 240, 240, 255))
    d.rectangle([23, 22, 24, 29], fill=TIE[tie] + (255,))
    d.line([(20, 20), (27, 31)], fill=dark)
    return img


simple_items = {'pen': pen_icon(), 'coup_item': coup_icon(), 'flag': flag_icon()}
for name, icon in simple_items.items():
    icon.save(os.path.join(TEX, 'item', name + '.png'))
    write_json(os.path.join(MODELS, 'item', name + '.json'),
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'diplomatecraft:item/' + name}})

for jacket, tie in VARIANTS:
    vid = f'{jacket}_{tie}'
    suit_icon(jacket, tie).save(os.path.join(TEX, 'item', f'suit_{vid}.png'))
    suit_armor(jacket, tie).save(os.path.join(TEX, 'models', 'armor', f'suit_{vid}.png'))
    write_json(os.path.join(MODELS, 'item', f'suit_{vid}.json'),
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'diplomatecraft:item/suit_{vid}'}})

# ---------------------------------------------------------------- flag block model + blockstate
write_json(os.path.join(MODELS, 'block', 'flag.json'),
           {'textures': {'particle': 'diplomatecraft:block/flag_pole'}})
write_json(os.path.join(ASSETS, 'blockstates', 'flag.json'),
           {'variants': {'': {'model': 'diplomatecraft:block/flag'}}})
print('done')
