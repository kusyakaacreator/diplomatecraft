"""Generates all DiplomateCraft textures (32x32 for blocks/items, custom GUI sheets).
Run from the project root:  python3 tools/generate_textures.py   (requires Pillow)"""
import math, os, random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/diplomatecraft/textures')
for sub in ('block', 'item', 'gui'):
    os.makedirs(os.path.join(TEX, sub), exist_ok=True)

NAVY = (20, 33, 61); NAVY2 = (27, 42, 73); NAVY_L = (46, 74, 122)
GOLD = (201, 164, 76); GOLD_L = (236, 206, 125); GOLD_D = (140, 110, 45)
PARCH = (232, 223, 200); PARCH_D = (206, 195, 165)
RED = (160, 40, 45); WHITE = (245, 245, 240)
WOOD = (92, 58, 38); WOOD_L = (118, 78, 52); WOOD_D = (62, 38, 25)

def clamp(v): return max(0, min(255, int(v)))
def shade(c, d): return tuple(clamp(x + d) for x in c)
def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))
def save(img, *path): img.save(os.path.join(TEX, *path))

def star(d, cx, cy, ro, ri, fill):
    pts = []
    for i in range(10):
        r = ro if i % 2 == 0 else ri
        a = -math.pi / 2 + i * math.pi / 5
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    d.polygon(pts, fill=fill)

def noisy(size, base, amt, seed):
    rng = random.Random(seed)
    img = Image.new('RGBA', size)
    px = img.load()
    for y in range(size[1]):
        for x in range(size[0]):
            px[x, y] = shade(base, rng.uniform(-amt, amt)) + (255,)
    return img

# ------------------------------------------------------------------ block textures
def wood():
    rng = random.Random(3)
    img = Image.new('RGBA', (32, 32)); px = img.load()
    for y in range(32):
        row = math.sin(y * 0.9) * 5 + rng.uniform(-3, 3)
        for x in range(32):
            n = rng.uniform(-4, 4) + math.sin((x + y * 3) * 0.35) * 3
            px[x, y] = shade(WOOD, row + n) + (255,)
    for x in range(32):
        px[x, 0] = shade(WOOD, -30) + (255,)
        px[x, 16] = shade(WOOD, -30) + (255,)
    return img

def top():
    img = noisy((32, 32), WOOD, 5, 5)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 31], outline=WOOD_D)
    d.rectangle([1, 1, 30, 30], outline=WOOD_L)
    leather = noisy((32, 32), (38, 92, 70), 4, 6)
    img.paste(leather.crop((3, 3, 29, 29)), (3, 3))
    d.rectangle([3, 3, 28, 28], outline=GOLD)
    d.rectangle([4, 4, 27, 27], outline=GOLD_D)
    return img

def front():
    img = wood()
    d = ImageDraw.Draw(img)
    for x0 in (3, 17):
        d.rectangle([x0, 21, x0 + 11, 30], fill=WOOD_D)
        d.rectangle([x0 + 1, 22, x0 + 10, 29], fill=WOOD_L)
        d.rectangle([x0 + 2, 23, x0 + 9, 28], outline=shade(WOOD_L, -18))
        cx = x0 + 5
        d.rectangle([cx, 25, cx + 1, 26], fill=GOLD_L)
        d.point((cx, 25), fill=WHITE)
    return img

def screen():
    img = Image.new('RGBA', (32, 32), (36, 38, 44, 255))
    d = ImageDraw.Draw(img)
    for y in range(2, 16):
        d.line([(2, y), (29, y)], fill=lerp((34, 70, 124), (18, 34, 70), (y - 2) / 13) + (255,))
    d.rectangle([2, 2, 29, 3], fill=GOLD_D + (255,))
    star(d, 8, 9, 4, 2, GOLD_L + (255,))
    for i, w in enumerate((11, 8, 10)):
        d.line([(15, 6 + i * 3), (15 + w, 6 + i * 3)], fill=(150, 175, 215, 255))
    d.rectangle([26, 17, 27, 18], fill=(80, 220, 120, 255))
    return img

def trim():
    rng = random.Random(8)
    img = Image.new('RGBA', (32, 32)); px = img.load()
    base = (160, 126, 56)
    for y in range(32):
        row = math.sin(y * 1.7) * 6 + rng.uniform(-3, 3)
        for x in range(32):
            px[x, y] = shade(base, row + rng.uniform(-3, 3)) + (255,)
    for x in range(32):
        px[x, 0] = shade(base, 28) + (255,); px[x, 31] = shade(base, -30) + (255,)
    return img

def paper():
    img = Image.new('RGBA', (32, 32)); px = img.load()
    for y in range(32):
        for x in range(32):
            px[x, y] = ((248, 244, 232) if y % 2 == 0 else (218, 212, 196)) + (255,)
    return img

def flag():
    img = Image.new('RGBA', (32, 32), NAVY_L + (255,))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 21], fill=(26, 46, 96, 255))
    d.rectangle([0, 17, 31, 21], fill=GOLD + (255,))
    d.line([(0, 16), (31, 16)], fill=WHITE + (255,))
    star(d, 16, 8, 7, 3, GOLD_L + (255,))
    return img

for name, fn in (('registry_wood', wood), ('registry_top', top), ('registry_front', front),
                 ('registry_screen', screen), ('registry_trim', trim), ('registry_paper', paper),
                 ('registry_flag', flag)):
    save(fn(), 'block', name + '.png')

# ------------------------------------------------------------------ item textures
def new_item():
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)

def item_document():
    img, d = new_item()
    outline = (58, 42, 28, 255)
    d.rectangle([6, 3, 24, 29], fill=outline)
    d.rectangle([7, 4, 23, 28], fill=PARCH + (255,))
    d.line([(23, 5), (23, 28)], fill=PARCH_D + (255,)); d.line([(8, 28), (23, 28)], fill=PARCH_D + (255,))
    for dy in range(5):                       # folded corner
        for dx in range(5):
            if dx > dy:
                img.putpixel((20 + dx, 3 + dy), (0, 0, 0, 0))
    d.polygon([(20, 3), (20, 8), (25, 8)], fill=PARCH_D + (255,), outline=outline)
    d.rectangle([9, 9, 20, 10], fill=NAVY + (255,))
    for i, w in enumerate((13, 11, 13, 8)):
        d.line([(9, 13 + i * 3), (9 + w, 13 + i * 3)], fill=(120, 98, 70, 255))
    d.ellipse([15, 19, 23, 27], fill=(110, 22, 28, 255))
    d.ellipse([16, 20, 22, 26], fill=RED + (255,))
    d.ellipse([18, 22, 20, 24], outline=(200, 80, 80, 255))
    d.point((17, 21), fill=(230, 130, 120, 255))
    return img

def item_form():
    img, d = new_item()
    outline = (30, 40, 70, 255)
    d.rectangle([5, 3, 26, 30], fill=outline)
    d.rectangle([6, 4, 25, 29], fill=WHITE + (255,))
    d.rectangle([6, 4, 25, 9], fill=NAVY + (255,))
    star(d, 10, 6.5, 3, 1.4, GOLD_L + (255,))
    d.line([(15, 6), (23, 6)], fill=GOLD + (255,)); d.line([(15, 8), (21, 8)], fill=GOLD_D + (255,))
    for i in range(3):
        y = 13 + i * 5
        d.rectangle([8, y, 11, y + 3], outline=NAVY_L + (255,))
        d.line([(14, y + 2), (23, y + 2)], fill=(150, 150, 160, 255))
    d.line([(9, 14), (10, 15)], fill=(30, 140, 70, 255)); d.line([(10, 15), (12, 12)], fill=(30, 140, 70, 255))
    d.rectangle([12, 1, 19, 4], fill=GOLD_D + (255,))
    d.rectangle([13, 2, 18, 3], fill=GOLD_L + (255,))
    d.line([(8, 28), (22, 28)], fill=(60, 60, 80, 255))
    return img

def item_gov():
    img, d = new_item()
    outline = (10, 16, 34, 255)
    d.rectangle([4, 3, 27, 29], fill=outline)
    d.rectangle([5, 4, 26, 28], fill=NAVY_L + (255,))
    for y in range(5, 28):
        d.line([(6, y), (25, y)], fill=lerp((34, 56, 104), (20, 33, 61), (y - 5) / 23) + (255,))
    d.rectangle([7, 6, 24, 26], outline=GOLD + (255,))
    d.ellipse([10, 8, 21, 19], outline=GOLD_L + (255,))
    star(d, 15.5, 13.5, 4.5, 1.9, GOLD_L + (255,))
    for i, w in enumerate((10, 7)):
        d.line([(16 - w // 2, 22 + i * 2), (16 + w // 2, 22 + i * 2)], fill=GOLD + (255,))
    d.rectangle([21, 3, 24, 11], fill=RED + (255,))
    d.polygon([(21, 11), (22.5, 9), (24, 11)], fill=(20, 33, 61, 255))
    return img

save(item_document(), 'item', 'political_document.png')
save(item_form(), 'item', 'party_registration_form.png')
save(item_gov(), 'item', 'government_document.png')

# ------------------------------------------------------------------ GUI background (256x232 used of 256x256)
def gui_background():
    W, H = 256, 232
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, W - 1, H - 1], fill=GOLD_D + (255,))
    d.rectangle([1, 1, W - 2, H - 2], fill=GOLD + (255,))
    d.rectangle([2, 2, W - 3, H - 3], fill=GOLD_D + (255,))
    for y in range(3, H - 3):
        d.line([(3, y), (W - 4, y)], fill=lerp(NAVY2, NAVY, (y - 3) / (H - 6)) + (255,))
    for y in range(3, 20):                      # title bar
        d.line([(3, y), (W - 4, y)], fill=lerp((44, 72, 120), (24, 40, 74), (y - 3) / 17) + (255,))
    d.line([(3, 20), (W - 4, 20)], fill=GOLD + (255,))
    d.line([(3, 21), (W - 4, 21)], fill=(8, 14, 28, 255))
    for cx in (14, 241):
        d.ellipse([cx - 6, 5, cx + 6, 17], outline=GOLD + (255,))
        star(d, cx, 11, 4.5, 2, GOLD_L + (255,))

    rng = random.Random(11)
    def parchment(x, y, w, h):
        d.rectangle([x - 1, y - 1, x + w, y + h], fill=GOLD_D + (255,))
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                img.putpixel((xx, yy), shade(PARCH, rng.uniform(-5, 3)) + (255,))
        d.line([(x, y), (x + w - 1, y)], fill=(120, 105, 70, 255))
        d.line([(x, y), (x, y + h - 1)], fill=(150, 135, 95, 255))
    parchment(8, 36, 124, 120)
    parchment(150, 36, 98, 120)

    d.rectangle([134, 36, 143, 155], fill=(10, 18, 36, 255))     # scroll track
    d.rectangle([134, 36, 143, 155], outline=GOLD_D + (255,))
    d.rectangle([8, 164, 143, 179], fill=(10, 18, 36, 255), outline=GOLD_D + (255,))   # name field
    d.rectangle([8, 214, 247, 227], fill=(10, 18, 36, 255), outline=GOLD_D + (255,))   # status strip
    return img

save(gui_background(), 'gui', 'registry.png')

# ------------------------------------------------------------------ buttons (3 states, 200x20 each)
def button_sheet():
    img = Image.new('RGBA', (256, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    styles = [  # border, top fill, bottom fill, highlight
        (GOLD, (44, 72, 120), (26, 44, 82), (90, 124, 178)),
        (GOLD_L, (64, 100, 160), (40, 66, 116), (130, 164, 220)),
        ((84, 90, 102), (54, 58, 68), (40, 44, 52), (74, 78, 90)),
    ]
    for i, (border, top, bottom, hi) in enumerate(styles):
        y0 = i * 20
        d.rectangle([0, y0, 199, y0 + 19], fill=(10, 16, 32, 255))
        d.rectangle([1, y0 + 1, 198, y0 + 18], fill=border + (255,))
        for y in range(2, 18):
            d.line([(2, y0 + y), (197, y0 + y)], fill=lerp(top, bottom, (y - 2) / 15) + (255,))
        d.line([(2, y0 + 2), (197, y0 + 2)], fill=hi + (255,))
        for x, y in ((0, 0), (199, 0), (0, 19), (199, 19)):
            img.putpixel((x, y0 + y), (0, 0, 0, 0))
    return img

save(button_sheet(), 'gui', 'buttons.png')
print('textures generated')
