#!/usr/bin/env python3
"""Generates the cosmetic model catalogue (assets/cubeclient/cosmetics/models.json).

Models are plain data: cuboids and pixel planes in model units (1 unit = 1/16 block, y up, z forward),
relative to an attachment point of the player. The Java client and the web preview read the same file.
Run:  python3 tools/gen_models.py [output.json]
"""
import json, math, random, sys

def box(at, size, color, **kw):
    d = {"t": "box", "at": at, "size": size, "color": color}; d.update(kw); return d

def plane(at, size, rows, pal, **kw):
    d = {"t": "plane", "at": at, "size": size, "rows": rows, "pal": pal}; d.update(kw); return d

def mirror(parts):
    """Mirror parts across x = 0 (right-hand copy of a left-hand part)."""
    out = []
    for p in parts:
        q = json.loads(json.dumps(p))
        q["at"][0] = -q["at"][0]
        if "pivot" in q: q["pivot"][0] = -q["pivot"][0]
        if "rot" in q: q["rot"] = [q["rot"][0], -q["rot"][1], -q["rot"][2]]
        if "rows" in q: q["rows"] = [r[::-1] for r in q["rows"]]
        if "anim" in q and q["anim"].get("axis") in ("y", "z") and "amp" in q["anim"]:
            q["anim"]["amp"] = -q["anim"]["amp"]
        out.append(q)
    return out

def both(parts): return parts + mirror(parts)

# ---------------------------------------------------------------- pixel art helpers
def grid(w, h): return [["." for _ in range(w)] for _ in range(h)]
def rowsof(g): return ["".join(r) for r in g]

def line(g, x0, y0, x1, y1, ch):
    n = int(max(abs(x1 - x0), abs(y1 - y0))) * 2 + 1
    for i in range(n + 1):
        x = round(x0 + (x1 - x0) * i / n); y = round(y0 + (y1 - y0) * i / n)
        if 0 <= y < len(g) and 0 <= x < len(g[0]): g[y][x] = ch

def wing_dragon(w=20, h=16, fingers=3, seed=1, glow="e"):
    """Bat/dragon wing, tip at column 0, root at column w-1. a=membrane b=membrane dark d=bone e=edge glow"""
    r = random.Random(seed); g = grid(w, h)
    peak = (w // 3, 0)
    root = (w - 1, 3)
    tip = (0, 3)
    # outline top bone: root -> peak -> tip
    bones = [(root, peak), (peak, tip)]
    ends = [(2 + i * (w - 6) // max(1, fingers - 1) // 2, h - 1 - (fingers - 1 - i) * 2) for i in range(fingers)]
    ends = [(int(1 + i * (w // 2.4) / max(1, fingers - 1)), h - 1 - (i % 2)) for i in range(fingers)]
    ends.sort()
    # membrane per column between top bone and scalloped bottom
    def top_y(x):
        if x >= peak[0]: return peak[1] + (root[1] - peak[1]) * (x - peak[0]) / (root[0] - peak[0])
        return peak[1] + (tip[1] - peak[1]) * (peak[0] - x) / peak[0]
    pts = [tip] + ends + [(w - 6, h - 5), root]
    pts.sort()
    def bot_y(x):
        # piecewise scallops through bottom points
        for i in range(len(pts) - 1):
            if pts[i][0] <= x <= pts[i + 1][0]:
                t = (x - pts[i][0]) / max(1, pts[i + 1][0] - pts[i][0])
                base = pts[i][1] + (pts[i + 1][1] - pts[i][1]) * t
                return base - math.sin(t * math.pi) * 2.2
        return h - 1
    for x in range(w):
        t, b = int(round(top_y(x))), int(round(bot_y(x)))
        for y in range(t, min(h, b + 1)):
            g[y][x] = "a" if (y + x) % 5 else "b"
    for (a_, b_) in bones: line(g, a_[0], a_[1], b_[0], b_[1], "d")
    for e in ends: line(g, peak[0] + 1, peak[1] + 1, e[0], e[1] - 1, "d")
    # glowing outer edge pixels
    for y in range(h):
        for x in range(w):
            if g[y][x] in "ab":
                nb = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
                if any(not (0 <= nx < w and 0 <= ny < h) or g[ny][nx] == "." for nx, ny in nb):
                    g[y][x] = glow
    return rowsof(g)

def wing_feather(w=20, h=16, seed=1, tipc="c", step=3):
    """Feathered wing. a=feather b=feather shade c=bright tip d=bone"""
    r = random.Random(seed); g = grid(w, h)
    for x in range(w):
        xx = w - 1 - x  # distance from root
        top = int(round(3 - xx * 0.12 + (x < 5) * (5 - x) * 0.2))
        length = int(h * (0.55 + 0.45 * math.sin(min(1.0, (x + 2) / (w * 0.75)) * math.pi * 0.62)))
        length = max(4, min(h - top, length - (x % step == 0) * 2))
        for y in range(max(0, top), min(h, top + length)):
            g[y][x] = "a" if (y // 2 + x) % 3 else "b"
        yb = min(h - 1, top + length - 1)
        g[yb][x] = tipc
        if x % step == 0:
            for y in range(max(0, top), yb): g[y][x] = "b"
    line(g, w - 1, 4, 3, 1, "d")  # leading bone
    return rowsof(g)

def wing_steam(w=20, h=16, seed=1):
    """Brass frame with gear. a=plate b=dark metal d=frame e=glow"""
    g = wing_dragon(w, h, 3, seed, glow="d")
    g = [list(r) for r in g]
    cx, cy, R = w - 6, 5, 3
    for y in range(h):
        for x in range(w):
            dd = math.hypot(x - cx, y - cy)
            if dd <= R + 0.4 and g[y][x] != ".":
                g[y][x] = "e" if dd < 1.3 else ("b" if dd > R - 0.6 else "a")
    for k in range(8):
        a = k * math.pi / 4
        x, y = round(cx + math.cos(a) * (R + 1)), round(cy + math.sin(a) * (R + 1))
        if 0 <= x < w and 0 <= y < h: g[y][x] = "d"
    return rowsof(g)

def glitchify(rows, seed=3):
    r = random.Random(seed); out = []
    for y, row in enumerate(rows):
        row = list(row)
        if y % 5 == 2:
            sh = r.choice([-2, -1, 1, 2]); row = row[sh:] + row[:sh] if sh > 0 else row[sh:] + row[:sh]
        for x in range(len(row)):
            if row[x] != "." and r.random() < 0.09: row[x] = "e"
        out.append("".join(row))
    return out

def cape_rows(style, w=8, h=14, seed=1):
    r = random.Random(seed); g = grid(w, h)
    for y in range(h):
        for x in range(w):
            if style == "matrix":
                v = (x * 7 + y * 3 + (x * y) % 5) % 6
                g[y][x] = "c" if (r.random() < 0.12) else ("a" if v < 2 else "b")
            elif style == "galaxy":
                g[y][x] = "c" if r.random() < 0.07 else ("a" if (x + y // 2) % 4 else "b")
            elif style == "chroma":
                g[y][x] = "abcde"[min(4, int((y / h) * 5))]
            elif style == "fire":
                tip = h - 1 - ((x * 5 + seed) % 4)
                g[y][x] = "." if y > tip else "abcde"[min(4, int(y / h * 5))]
    for x in range(w): g[0][x] = "d" if style != "chroma" else "f"
    return rowsof(g)

# ---------------------------------------------------------------- catalogue
M = []  # models
def add(id, name, cat, slot, rarity, attach, parts, **kw):
    d = {"id": id, "name": name, "category": cat, "slot": slot, "rarity": rarity, "attach": attach, "parts": parts}
    d.update(kw); M.append(d)

# attach points (player local, y up): head=(0,28,0) back=(0,24,-2) body=(0,18,0) feet=(0,0,0) world=(0,0,0)
HUES = [  # colourways of the violet base: hue shifts in degrees
    {"name": "Void Violet", "hue": 0}, {"name": "Crimson", "hue": 90}, {"name": "Rose", "hue": 60},
    {"name": "Solar Gold", "hue": 150}, {"name": "Toxic Green", "hue": 250}, {"name": "Ember", "hue": 110, "sat": 0.8},
]

def wings(id, name, rarity, rows, pal, size=(20, 16), flap=10, glow=None, variants=None, spread=24):
    w, h = size
    pl = plane([-(w / 2 + 1), -3, 0], [w, h, 0.5], rows, pal, pivot=[0, 0, 0], rot=[0, -spread, 0],
               anim={"axis": "y", "amp": flap, "speed": 3.6}, grp="wing")
    if glow: pl["glow"] = glow
    add(id, name, "wings", "wings", rarity, "back", both([pl]), variants=variants or [], anim={"flapWithSpeed": True})

PAL_DRAGON = lambda c1, c2, bone, edge: {"a": c1, "b": c2, "d": bone, "e": edge}
add_variants = HUES

wings("void_dragon_wings", "Void Dragon Wings", "mythic", wing_dragon(), PAL_DRAGON("#5B3490", "#3B2266", "#1B1030", "#B36BFF"), glow="#B36BFF", variants=HUES)
wings("archangel_wings", "Archangel Wings", "epic", wing_feather(), {"a": "#F4F8FF", "b": "#CBD8F0", "c": "#FFD86B", "d": "#E8C25A"}, size=(20, 16), flap=8)
wings("steampunk_wings", "Steampunk Wings", "legendary", wing_steam(), {"a": "#B07A3A", "b": "#6E4A22", "d": "#3E2A14", "e": "#FFC85A"}, flap=7)
wings("glitch_wings", "Glitch Wings", "mythic", glitchify(wing_dragon(seed=4)), PAL_DRAGON("#2B2E5F", "#1B1D40", "#0F1030", "#27F0FF"), glow="#FF3DDC", flap=14)
wings("pegasus_wings", "Pegasus Wings", "epic", wing_feather(seed=2, step=2), {"a": "#FFFFFF", "b": "#DDE6F5", "c": "#9CC4FF", "d": "#BFD0EA"}, size=(22, 17), flap=9)
wings("phoenix_wings", "Phoenix Wings", "legendary", wing_feather(seed=5, step=3), {"a": "#FF6A1A", "b": "#C8321A", "c": "#FFE04A", "d": "#8E1B1B"}, glow="#FF8A2A", flap=11)

def cape(id, name, rarity, style, pal, seed=1, glow=None):
    pl = plane([0, -8, -0.6], [8, 14, 0.5], cape_rows(style, seed=seed), pal, pivot=[0, 0, 0],
               rot=[8, 0, 0], anim={"axis": "x", "amp": 4, "speed": 2.2}, grp="cape")
    if glow: pl["glow"] = glow
    add(id, name, "capes", "cape", rarity, "back", [pl], anim={"capeSwing": True})
cape("matrix_cape", "Matrix Cape", "rare", "matrix", {"a": "#06240F", "b": "#0A3A18", "c": "#4DFF7A", "d": "#1A6B33"}, glow="#4DFF7A")
cape("galaxy_cape", "Galaxy Cape", "epic", "galaxy", {"a": "#2A1456", "b": "#1A0B38", "c": "#FFFFFF", "d": "#7C4DFF"}, seed=2)
cape("chroma_cape", "Chroma Cape", "legendary", "chroma", {"a": "#FF4D4D", "b": "#FFD84A", "c": "#4DFF7A", "d": "#4CC9F0", "e": "#B36BFF", "f": "#FFD84A"})
cape("fire_cape", "Fire Cape", "rare", "fire", {"a": "#FFE04A", "b": "#FF9A2A", "c": "#FF5A1A", "d": "#C8321A", "e": "#8E1B1B"}, seed=3, glow="#FF6A1A")

# ------------------------------------------------ hats & headwear (origin = head centre, top = +4)
def ring(radius, y, n, size, color, **kw):
    out = []
    for i in range(n):
        a = i * 2 * math.pi / n
        out.append(box([round(math.cos(a) * radius, 2), y, round(math.sin(a) * radius, 2)], size, color, **kw))
    return out

add("neon_crown", "Neon Crown", "hats", "head", "legendary", "head",
    [box([0, 4.6, 0], [8.8, 1.6, 8.8], "#FFC83D")] +
    [box([x, 6.4, z], [1.6, 2.4, 1.6], "#FFC83D") for x, z in [(-3.6, -3.6), (3.6, -3.6), (-3.6, 3.6), (3.6, 3.6), (0, 3.8), (0, -3.8), (3.8, 0), (-3.8, 0)]] +
    [box([x, 8.1, z], [1, 1, 1], c, glow=c) for (x, z, c) in [(-3.6, 3.6, "#FF5CC8"), (3.6, 3.6, "#4CC9F0"), (0, 3.8, "#FFFFFF"), (-3.6, -3.6, "#4CC9F0"), (3.6, -3.6, "#FF5CC8")]] +
    [box([0, 4.8, 4.5], [1.6, 1.6, 0.6], "#FF5CC8", glow="#FF5CC8")])

add("cyber_halo", "Cyber Halo", "hats", "halo", "epic", "head",
    [dict(p, pivot=[0, 0, 0], anim={"axis": "y", "spin": 50}) for p in ring(5.4, 9, 16, [1.5, 0.8, 1.5], "#4CC9F0", glow="#4CC9F0")] +
    [dict(box([round(math.cos(a) * 5.4, 2), 9.8, round(math.sin(a) * 5.4, 2)], [0.8, 0.8, 0.8], "#B36BFF", glow="#B36BFF"), pivot=[0, 0, 0], anim={"axis": "y", "spin": 50}) for a in (0, 2.1, 4.2)],
    bob={"amp": 0.6, "speed": 2.2})

add("valkyrie_helm", "Valkyrie Helm", "hats", "head", "legendary", "head",
    [box([0, 2.2, 0], [8.8, 4.6, 8.8], "#B8C2D6"), box([0, 4.8, 0], [9.2, 1, 9.2], "#E8EDFF"),
     box([0, 6.2, 0], [1.2, 2, 6], "#8E99B0"), box([0, 3, 4.6], [2, 5, 0.8], "#8E99B0"), box([0, 1, 4.7], [1, 2, 0.6], "#4CC9F0", glow="#4CC9F0")] +
    both([plane([-6.6, 5.6, 0], [7, 7, 0.5], wing_feather(7, 7, seed=2, step=2), {"a": "#FFFFFF", "b": "#CBD8F0", "c": "#FFD86B", "d": "#E8C25A"}, pivot=[-4.4, 4, 0], rot=[0, 18, 10], anim={"axis": "z", "amp": 4, "speed": 3})]))

add("wizard_hat", "Wizard Hat", "hats", "head", "epic", "head",
    [box([0, 4.2, 0], [13, 0.8, 13], "#4B2A8E"), box([0, 6, 0], [8, 3, 8], "#6B3FC0"), box([0.4, 8.6, 0], [6, 3, 6], "#6B3FC0"),
     box([0.9, 11.2, 0], [4, 3, 4], "#6B3FC0"), box([1.6, 13.6, 0], [2.4, 2.4, 2.4], "#6B3FC0"), box([2.4, 15.4, 0], [1.2, 1.4, 1.2], "#6B3FC0"),
     box([0, 5.4, 0], [8.4, 1, 8.4], "#FFC83D"), box([0, 6.2, 4.3], [1.6, 1.6, 0.6], "#FFE04A", glow="#FFE04A")])

add("cat_ears", "Cat Ears", "hats", "head", "rare", "head",
    both([box([-2.8, 5.2, 0], [2.4, 1.4, 1.4], "#1B1D2A"), box([-2.8, 6.4, 0], [1.6, 1.2, 1.2], "#1B1D2A"), box([-2.8, 5.2, 0.6], [1.4, 0.8, 0.6], "#FF8FB8"),
          box([-4.2, 4.2, 0], [1.2, 0.8, 1.2], "#1B1D2A")]) + [box([0, 4.3, 0], [8.6, 0.6, 1], "#1B1D2A")])

add("top_hat", "Top Hat", "hats", "head", "rare", "head",
    [box([0, 4.4, 0], [12, 0.8, 12], "#1B1B25"), box([0, 8.4, 0], [7, 7.2, 7], "#1B1B25"), box([0, 5.8, 0], [7.3, 1.4, 7.3], "#C0242E")])

add("demon_horns", "Demon Horns", "hats", "head", "epic", "head",
    both([box([-3, 5, 0], [1.8, 2, 1.8], "#8E1B1B"), box([-3.6, 7, 0], [1.4, 2.2, 1.4], "#C8321A"), box([-4.4, 8.8, 0], [1, 1.8, 1], "#FF5A3A", glow="#FF3A2A")]))

add("fox_mask", "Fox Mask", "face", "face", "rare", "head",
    [box([0, 0, 4.4], [8.4, 8.4, 0.8], "#F4F2EE"), box([-2.4, -1, 4.9], [1.6, 2.6, 0.4], "#D63A2A"), box([2.4, -1, 4.9], [1.6, 2.6, 0.4], "#D63A2A"),
     box([0, -2.4, 5], [1.2, 1.2, 0.6], "#1B1B25"), box([-3, 1.4, 4.9], [1.6, 0.6, 0.4], "#D63A2A"), box([3, 1.4, 4.9], [1.6, 0.6, 0.4], "#D63A2A")] +
    both([box([-3, 5, 0.8], [2.4, 2.6, 1.2], "#F4F2EE"), box([-3, 5.4, 1.3], [1.2, 1.6, 0.4], "#D63A2A")]))

add("bandana", "Bandana", "hats", "head", "common", "head",
    [box([0, 3.2, 0], [8.8, 1.6, 8.8], "#D6282D"), box([0, 3.2, 4.5], [8.8, 1.6, 0.4], "#8E1B1B"), box([-3.4, 3, -4.6], [1.6, 1.8, 1.8], "#D6282D"),
     box([-3.4, 1.8, -5.2], [1.4, 2, 1], "#D6282D"), box([-1.6, 3.2, 4.5], [0.8, 0.8, 0.5], "#FFFFFF"), box([1.6, 3.2, 4.5], [0.8, 0.8, 0.5], "#FFFFFF")])

add("astronaut_helmet", "Astronaut Helmet", "hats", "head", "epic", "head",
    [box([0, 0, 0], [10.4, 10.4, 10.4], "#B8D8FF", alpha=0.28), box([0, -5.4, 0], [10.8, 1.6, 10.8], "#E8EDFF"),
     box([0, 0, 5.3], [8, 6.2, 0.4], "#1B2A55", alpha=0.45), box([4.6, -1.5, 5.2], [1.4, 1.4, 0.5], "#4CC9F0", glow="#4CC9F0")])

add("crown_of_thorns", "Crown of Thorns", "hats", "head", "rare", "head",
    ring(4.6, 4.5, 14, [1.1, 0.9, 1.1], "#3B2A1A") + [box([round(math.cos(a) * 4.8, 2), 5.6, round(math.sin(a) * 4.8, 2)], [0.5, 1.4, 0.5], "#6B4A2A") for a in [i * 0.9 for i in range(7)]])

add("santa_hat", "Santa Hat", "hats", "head", "common", "head",
    [box([0, 4.6, 0], [9, 1.6, 9], "#F5F5F5"), box([0, 6.4, 0], [8, 2, 8], "#D2282D"), box([0, 8.4, 0], [6, 2, 6], "#D2282D"), box([1, 10.4, 0], [4, 2, 4], "#D2282D"), box([2.4, 11.8, 0], [2.2, 2.2, 2.2], "#F5F5F5")])

# ------------------------------------------------ face (origin = head centre, front at z = +4)
add("neon_glasses", "Neon Glasses", "face", "face", "rare", "head",
    [box([-2, 0.5, 4.5], [3, 2, 0.6], "#4CC9F0", glow="#4CC9F0", alpha=0.8), box([2, 0.5, 4.5], [3, 2, 0.6], "#FF5CC8", glow="#FF5CC8", alpha=0.8),
     box([0, 0.9, 4.5], [1, 0.6, 0.6], "#1B1D2A"), box([-3.8, 0.9, 2.2], [0.5, 0.6, 4.4], "#1B1D2A"), box([3.8, 0.9, 2.2], [0.5, 0.6, 4.4], "#1B1D2A")])

add("cyber_visor", "Cyber Visor", "face", "face", "epic", "head",
    [box([0, 0.6, 4.6], [9.2, 2.6, 1], "#1B1D2A"), box([0, 0.6, 5.2], [8.4, 1.2, 0.4], "#4CC9F0", glow="#4CC9F0"), box([-3.6, 0.6, 5.2], [1, 1.2, 0.5], "#FF5CC8", glow="#FF5CC8"),
     box([-4.8, 0.6, 2.4], [0.8, 2.2, 5], "#2A2F4A"), box([4.8, 0.6, 2.4], [0.8, 2.2, 5], "#2A2F4A")])

add("monocle", "Monocle", "face", "face", "rare", "head",
    [box([-2, 0.5, 4.5], [2.6, 0.5, 0.5], "#FFC83D"), box([-2, 2, 4.5], [2.6, 0.5, 0.5], "#FFC83D"), box([-3.3, 1.2, 4.5], [0.5, 1.8, 0.5], "#FFC83D"), box([-0.7, 1.2, 4.5], [0.5, 1.8, 0.5], "#FFC83D"),
     box([-2, 1.2, 4.4], [2, 1.4, 0.3], "#BFE6FF", alpha=0.4), box([-0.6, -1, 4.5], [0.4, 3.4, 0.4], "#FFC83D")])

add("gas_mask", "Gas Mask", "face", "face", "rare", "head",
    [box([0, -2, 4.8], [4.6, 4, 2.6], "#3A3F4A"), box([-2.6, -2.4, 5.6], [1.8, 2.2, 1.8], "#6B7280"), box([2.6, -2.4, 5.6], [1.8, 2.2, 1.8], "#6B7280"),
     box([-2, 1, 4.6], [2.4, 1.8, 0.8], "#9AE6B4", alpha=0.55, glow="#4DFF7A"), box([2, 1, 4.6], [2.4, 1.8, 0.8], "#9AE6B4", alpha=0.55, glow="#4DFF7A"),
     box([0, 1.8, 0], [8.8, 0.8, 8.8], "#1B1D2A")])

# ------------------------------------------------ back accessories (origin = back surface at shoulders)
add("cyber_jetpack", "Cyber Jetpack", "back", "back", "epic", "back",
    [box([-3, -5, -2.4], [3, 9, 3], "#4A5069"), box([3, -5, -2.4], [3, 9, 3], "#4A5069"), box([0, -4, -2], [3, 6, 2], "#2A2F4A"),
     box([-3, -10.2, -2.4], [2, 1.2, 2], "#4CC9F0", glow="#4CC9F0"), box([3, -10.2, -2.4], [2, 1.2, 2], "#4CC9F0", glow="#4CC9F0"),
     box([-3, -2, -0.8], [1, 1, 0.4], "#FF5CC8", glow="#FF5CC8"), box([3, -2, -0.8], [1, 1, 0.4], "#FF5CC8", glow="#FF5CC8")] +
    [box([s * 3, -11.4, -2.4], [1, 1, 1], "#4CC9F0", glow="#4CC9F0", anim={"axis": "x", "amp": 0, "speed": 1}) for s in (-1, 1)],
    emitter={"type": "rise", "color": ["#4CC9F0", "#B36BFF"], "count": 8, "at": [0, -9, -2.4], "radius": 3, "height": 14})

add("katana_sheath", "Katana Sheath", "back", "back", "rare", "back",
    [box([0, -6, -1.6], [1.4, 18, 1.2], "#1B1B25", rot=[0, 0, 40], pivot=[0, -6, -1.6]), box([-4.8, 2.4, -1.6], [1.6, 4, 1.4], "#8E1B1B", rot=[0, 0, 40], pivot=[0, -6, -1.6]),
     box([-3.9, 0.8, -1.6], [3, 0.8, 1.8], "#FFC83D", rot=[0, 0, 40], pivot=[0, -6, -1.6])])

add("quiver", "Quiver", "back", "back", "rare", "back",
    [box([-1, -5, -2.6], [3.4, 9, 3.4], "#6B4A2A", rot=[0, 0, -12], pivot=[-1, -9, -2.6]), box([-1, -0.2, -2.6], [3.8, 1, 3.8], "#3B2A1A", rot=[0, 0, -12], pivot=[-1, -9, -2.6])] +
    [box([-1.6 + i * 0.9, 2.2, -2.6], [0.5, 4, 0.5], "#C8A06B", rot=[0, 0, -12], pivot=[-1, -9, -2.6]) for i in range(3)] +
    [box([-1.6 + i * 0.9, 4.6, -2.6], [0.9, 1.2, 0.9], "#D6282D", rot=[0, 0, -12], pivot=[-1, -9, -2.6]) for i in range(3)] +
    [box([0, -2, -1.1], [9, 0.8, 0.5], "#3B2A1A", rot=[0, 0, 28], pivot=[0, -2, -1.1])])

add("guitar_case", "Guitar Case", "back", "back", "epic", "back",
    [box([0, -8, -2], [7.6, 14, 2.6], "#6B3A1A"), box([0, -8, -3.4], [6, 12, 0.4], "#8A5230"), box([0, -3.6, -3.6], [4, 1, 0.5], "#FFC83D"), box([0, -12, -3.6], [4, 1, 0.5], "#FFC83D"),
     box([0, -1, -2], [2, 5, 2], "#3B2A1A"), box([0, 2.5, -2], [1, 3, 1.2], "#C8A06B")])

add("teddy_backpack", "Teddy Backpack", "back", "back", "rare", "back",
    [box([0, -6, -3], [6.4, 7.4, 3.2], "#A86F3C"), box([0, -1.2, -3], [4.4, 4.2, 3.2], "#B9814A"), box([0, -1, -1.2], [2.2, 1.6, 0.8], "#E8C898"), box([-1.2, -0.6, -0.8], [0.6, 0.6, 0.4], "#1B1B25"), box([1.2, -0.6, -0.8], [0.6, 0.6, 0.4], "#1B1B25"),
     box([-2.4, 1.6, -3], [1.6, 1.6, 1.4], "#A86F3C"), box([2.4, 1.6, -3], [1.6, 1.6, 1.4], "#A86F3C"), box([-4.4, -5, -3], [2, 4, 2], "#A86F3C"), box([4.4, -5, -3], [2, 4, 2], "#A86F3C"),
     box([-2, -10.6, -3], [2.2, 2.6, 2.2], "#A86F3C"), box([2, -10.6, -3], [2.2, 2.6, 2.2], "#A86F3C"), box([0, -5.6, -1.2], [2.8, 2.8, 0.5], "#E8C898")])

add("steampunk_gears", "Steampunk Gears", "back", "back", "legendary", "back",
    [dict(plane([0, -5, -2], [9, 9, 0.8], ["...ddd...", "..daaad..", ".daabbad.", "daabeebad", "daabeebad", "daabeebad", ".daabbad.", "..daaad..", "...ddd..."], {"a": "#B07A3A", "b": "#6E4A22", "d": "#3E2A14", "e": "#FFC85A"}, pivot=[0, -5, -2], anim={"axis": "z", "spin": 40}), grp="gear")] +
    [dict(plane([5.4, -9.6, -2], [5, 5, 0.8], [".ddd.", "daaad", "dabad", "daaad", ".ddd."], {"a": "#C8913F", "b": "#6E4A22", "d": "#3E2A14"}, pivot=[5.4, -9.6, -2], anim={"axis": "z", "spin": -80}))] +
    [box([-3.6, -1, -1.4], [1, 8, 1], "#6E4A22"), box([3.6, -4, -1.4], [1, 5, 1], "#6E4A22")],
    emitter={"type": "rise", "color": ["#E8EDFF"], "count": 5, "at": [-3.6, 3, -1.4], "radius": 1, "height": 8})

add("demon_scythe", "Demon Scythe", "back", "back", "epic", "back",
    [box([0, -5, -1.6], [1, 24, 1], "#3B2A1A", rot=[0, 0, 22], pivot=[0, -5, -1.6]),
     box([-2.4, 8.2, -1.6], [5, 1.4, 1], "#C8321A", rot=[0, 0, 22], pivot=[0, -5, -1.6], glow="#FF3A2A"),
     box([-5.4, 8.8, -1.6], [3.6, 1.2, 1], "#FF5A3A", rot=[0, 0, 22], pivot=[0, -5, -1.6], glow="#FF3A2A"),
     box([-7.6, 8, -1.6], [1.6, 2.4, 1], "#FF8A5A", rot=[0, 0, 22], pivot=[0, -5, -1.6], glow="#FF3A2A")])

add("shield_holder", "Shield Holder", "back", "back", "rare", "back",
    [box([0, -6, -2.4], [9, 10, 1.4], "#6B7280"), box([0, -6, -3.2], [7.4, 8.4, 0.6], "#B8C2D6"), box([0, -6, -3.7], [2.4, 6, 0.5], "#C0242E"), box([0, -6, -3.7], [5.4, 2.2, 0.5], "#C0242E"),
     box([0, -1.4, -3.5], [1, 1, 0.5], "#FFC83D"), box([0, -10.6, -3.5], [1, 1, 0.5], "#FFC83D")])

add("tech_pack", "Tech Pack", "back", "back", "rare", "back",
    [box([0, -6, -2.6], [7.6, 10, 3.4], "#2A2F4A"), box([0, -3, -4.4], [5.4, 3.4, 0.4], "#1B1D2A"), box([-2.4, -3, -4.7], [1, 1, 0.3], "#4CC9F0", glow="#4CC9F0"), box([0, -3, -4.7], [1, 1, 0.3], "#4DFF7A", glow="#4DFF7A"), box([2.4, -3, -4.7], [1, 1, 0.3], "#FF5CC8", glow="#FF5CC8"),
     box([0, -8.6, -4.4], [4, 1.2, 0.4], "#4CC9F0", glow="#4CC9F0"), box([-4.4, -6, -2.6], [1, 7, 2.6], "#1B1D2A"), box([4.4, -6, -2.6], [1, 7, 2.6], "#1B1D2A")])

# ------------------------------------------------ footwear (origin = floor between the feet)
def boots(id, name, rarity, c1, c2, glowc, emitter=None):
    parts = []
    for s in (-2, 2):
        parts += [box([s, 3, 0], [4.6, 6.4, 4.6], c1), box([s, 0.7, 0.8], [4.8, 1.6, 6], c2), box([s, 6.4, 0], [5, 1.2, 5], c2),
                  box([s, 3.4, 2.4], [2.4, 2.4, 0.4], glowc, glow=glowc), box([s, 0.1, 0.8], [4.9, 0.4, 6.1], glowc, glow=glowc)]
    kw = {"emitter": emitter} if emitter else {}
    add(id, name, "auras_shoes", "feet", rarity, "feet", parts, **kw)
boots("lava_boots", "Lava Boots", "legendary", "#2A1A1A", "#1A0E0E", "#FF7A1A",
      {"type": "rise", "color": ["#FF7A1A", "#FFC83D"], "count": 10, "at": [0, 0.5, 0], "radius": 3, "height": 14})
boots("light_trail_shoes", "Light Trail Shoes", "rare", "#E8EDFF", "#B8C2D6", "#4CC9F0",
      {"type": "trail", "color": ["#4CC9F0", "#FF5CC8", "#FFE04A"], "count": 12, "at": [0, 0.5, -1], "radius": 2, "height": 4})

# ------------------------------------------------ auras (origin = floor)
add("particle_aura", "Particle Aura", "auras_shoes", "aura", "mythic", "world", [],
    emitter={"type": "orbit", "color": ["#4CC9F0", "#B36BFF", "#FF5CC8", "#FFE04A"], "count": 14, "at": [0, 14, 0], "radius": 9, "height": 10})
add("flame_trail", "Flame Trail", "auras_shoes", "aura", "legendary", "world", [],
    emitter={"type": "trail", "color": ["#FF4A1A", "#FF9A2A", "#FFE04A"], "count": 16, "at": [0, 1, -2], "radius": 3, "height": 10})

# ------------------------------------------------ pets (own entity; origin = pet's floor point)
def quad(body, head, legc, tail, ear=None, eye="#1B1B25", belly=None, size=1.0, snout=None, glow_eye=None, wings=None, horns=None, spots=None):
    p = []
    p += [box([0, 5, 0], [5, 4, 8], body)]
    if belly: p += [box([0, 3.4, 0.4], [4.6, 1, 6.4], belly)]
    p += [box([0, 7, 5], [4.4, 4.2, 4.4], head)]
    if snout: p += [box([0, 6.2, 7.6], [2.6, 2, 1.8], snout), box([0, 6.9, 8.6], [1, 0.8, 0.5], "#1B1B25")]
    e = glow_eye or eye
    p += [box([-1.2, 7.8, 7.3], [0.9, 0.9, 0.4], e, **({"glow": glow_eye} if glow_eye else {})), box([1.2, 7.8, 7.3], [0.9, 0.9, 0.4], e, **({"glow": glow_eye} if glow_eye else {}))]
    for (x, z, g) in ((-1.6, 2.8, "legA"), (1.6, 2.8, "legB"), (-1.6, -2.8, "legB"), (1.6, -2.8, "legA")):
        p += [dict(box([x, 1.5, z], [1.6, 3, 1.6], legc), pivot=[x, 3, z], grp=g, anim={"axis": "x", "walk": 28 if g == "legA" else -28})]
    t = 0
    for i in range(tail[1]):
        p += [dict(box([0, 6.2 + i * 0.5, -4.8 - i * 1.4], [tail[2] - i * 0.3, tail[2] - i * 0.3, 1.8], tail[0]), pivot=[0, 6, -4], anim={"axis": "y", "amp": 8 + i * 3, "speed": 3 + i * 0.2})]
    if ear == "cat":
        p += [box([-1.5, 9.8, 5], [1.4, 1.6, 1.2], head), box([1.5, 9.8, 5], [1.4, 1.6, 1.2], head)]
    if ear == "round":
        p += [box([-1.9, 9.6, 5], [1.6, 1.6, 1.4], "#1B1B25"), box([1.9, 9.6, 5], [1.6, 1.6, 1.4], "#1B1B25")]
    if ear == "pointy":
        p += [box([-1.5, 10, 5], [1.2, 2.4, 1.2], head), box([1.5, 10, 5], [1.2, 2.4, 1.2], head)]
    if horns:
        p += [box([-1.4, 10, 5.2], [0.9, 1.8, 0.9], horns), box([1.4, 10, 5.2], [0.9, 1.8, 0.9], horns)]
    if wings:
        p += [dict(q, grp="wing") for q in both([plane([-5.5, 8, -0.5], [9, 8, 0.4], wing_dragon(9, 8, 2, 7, glow="d"), {"a": wings[0], "b": wings[1], "d": wings[2]}, pivot=[-1.8, 7, -0.5], rot=[0, 25, 0], anim={"axis": "y", "amp": 18, "speed": 5})])]
    if spots:
        p += [box([-1.2, 7.4, 0.2], [1, 0.4, 1], spots), box([1.4, 7.4, -1.5], [1, 0.4, 1], spots)]
    return p

add("mini_dragon", "Mini Dragon", "pets", "pet", "legendary", "pet",
    quad("#C8321A", "#D6482A", "#8E1B1B", ("#C8321A", 4, 2.6), belly="#FFC85A", snout="#D6482A", horns="#FFE0A0", glow_eye="#FFE04A", wings=("#8E1B1B", "#5E1010", "#FFC85A")),
    pet={"style": "walk", "speed": 3.2}, emitter={"type": "rise", "color": ["#FF8A2A"], "count": 4, "at": [0, 8, 8.5], "radius": 0.6, "height": 5})
add("mecha_kitty", "Mecha Kitty", "pets", "pet", "epic", "pet",
    quad("#B8BCC8", "#D5D9E3", "#7C8294", ("#8E94A8", 4, 1.4), ear="cat", glow_eye="#4CC9F0", belly="#E8EDFF"),
    pet={"style": "walk", "speed": 3.6})
add("phoenix_chick", "Phoenix Chick", "pets", "pet", "legendary", "pet",
    [box([0, 4, 0], [5, 5, 5], "#FF8A1A"), box([0, 7.8, 1.2], [4, 4, 4], "#FFA02A"), box([0, 7.2, 3.8], [1.6, 1, 1.6], "#FFE04A"), box([-1.2, 8.4, 3.2], [0.8, 0.8, 0.4], "#1B1B25"), box([1.2, 8.4, 3.2], [0.8, 0.8, 0.4], "#1B1B25"),
     box([0, 10.4, 1.2], [1.4, 2, 1.4], "#FF3A1A", glow="#FF5A1A"), box([-1, 1, 0.5], [1, 2, 1], "#FFC83D"), box([1, 1, 0.5], [1, 2, 1], "#FFC83D")] +
    [dict(box([0, 5 + i * 0.7, -3.2 - i * 1.2], [2.4 - i * 0.4, 1.4, 1.6], c, glow="#FF5A1A"), pivot=[0, 5, -3], anim={"axis": "x", "amp": 6, "speed": 3 + i}) for i, c in enumerate(["#FF5A1A", "#FF8A2A", "#FFE04A"])] +
    [dict(b, grp="wing") for b in both([dict(box([-3.2, 4.6, 0], [1.4, 3, 3], "#FF6A1A"), pivot=[-2.6, 5, 0], anim={"axis": "z", "amp": 25, "speed": 7})])],
    pet={"style": "hover", "speed": 3.4, "bob": 1.2}, emitter={"type": "rise", "color": ["#FF8A2A", "#FFE04A"], "count": 6, "at": [0, 4, -2], "radius": 2, "height": 9})
add("cyber_wolf", "Cyber Wolf", "pets", "pet", "epic", "pet",
    quad("#2A2F3E", "#343A4C", "#1B1F2B", ("#2A2F3E", 4, 1.8), ear="pointy", glow_eye="#27F0FF", snout="#3E4560", belly="#4CC9F0"),
    pet={"style": "walk", "speed": 4.2})
add("void_eye", "Void Floating Eye", "pets", "pet", "mythic", "pet",
    [box([0, 6, 0], [6, 6, 6], "#F2F0FA"), box([0, 6, 3.1], [3.6, 3.6, 0.5], "#7C3AED", glow="#B36BFF"), box([0, 6, 3.4], [1.6, 1.6, 0.4], "#0B0716"), box([0, 4.8, 3.2], [1, 0.6, 0.4], "#FFFFFF")] +
    [box([x, 6 + y, 2.9], [0.3, 0.3, 0.3], "#C8321A") for x, y in ((-2.4, 2), (2.2, -2.2), (-2, -2.4))] +
    [dict(box([-1.4 + i * 1.4, 2.6, -2.8], [0.8, 3.6, 0.8], "#7C3AED", glow="#B36BFF"), pivot=[-1.4 + i * 1.4, 4.4, -2.8], anim={"axis": "x", "amp": 12, "speed": 2.4 + i * 0.4}) for i in range(3)],
    pet={"style": "hover", "speed": 3.0, "bob": 1.6}, emitter={"type": "rise", "color": ["#B36BFF"], "count": 5, "at": [0, 5, 0], "radius": 3, "height": 9})
add("tiny_robot", "Tiny Robot", "pets", "pet", "rare", "pet",
    [box([0, 4.6, 0], [5, 5, 4], "#D5D9E3"), box([0, 4.6, 2.1], [3, 2.4, 0.4], "#27F0FF", glow="#27F0FF"), box([0, 9, 0], [5.6, 4.4, 4.6], "#E8EDFF"), box([0, 9, 2.4], [4, 2.2, 0.4], "#1B2A55"),
     box([-1.1, 9, 2.7], [0.8, 0.8, 0.3], "#27F0FF", glow="#27F0FF"), box([1.1, 9, 2.7], [0.8, 0.8, 0.3], "#27F0FF", glow="#27F0FF"), box([0, 12, 0], [0.5, 1.6, 0.5], "#B8BCC8"), box([0, 13.2, 0], [1, 1, 1], "#FF5CC8", glow="#FF5CC8")] +
    [dict(box([s * 3.4, 4.6, 0], [1.2, 3.6, 1.2], "#B8BCC8"), pivot=[s * 3.4, 6.4, 0], anim={"axis": "x", "walk": s * 24}) for s in (-1, 1)] +
    [dict(box([s * 1.2, 1, 0], [1.6, 2, 1.8], "#8E94A8"), pivot=[s * 1.2, 2, 0], anim={"axis": "x", "walk": -s * 26}) for s in (-1, 1)],
    pet={"style": "walk", "speed": 3.0})
add("galaxy_fox", "Galaxy Fox", "pets", "pet", "epic", "pet",
    quad("#6B3FC0", "#7C4DD6", "#2A1456", ("#6B3FC0", 5, 3), ear="pointy", glow_eye="#FFE04A", snout="#F4F2EE", belly="#F4F2EE", spots="#FFFFFF"),
    pet={"style": "walk", "speed": 4.0}, emitter={"type": "rise", "color": ["#FFFFFF", "#B36BFF"], "count": 6, "at": [0, 6, -7], "radius": 2, "height": 8})
add("mini_panda", "Mini Panda", "pets", "pet", "rare", "pet",
    quad("#F4F2EE", "#F4F2EE", "#1B1B25", ("#F4F2EE", 1, 2), ear="round", snout="#1B1B25")[:-0 or None] +
    [box([-1.5, 7.6, 7.25], [1.6, 1.8, 0.3], "#1B1B25"), box([1.5, 7.6, 7.25], [1.6, 1.8, 0.3], "#1B1B25"), box([0, 5, 0], [5.2, 2, 4], "#1B1B25")],
    pet={"style": "walk", "speed": 2.6})
add("spirit_wisp", "Spirit Wisp", "pets", "pet", "epic", "pet",
    [box([0, 3, 0], [4, 4, 4], "#27B8FF", glow="#27B8FF"), box([0, 6, 0], [3, 3, 3], "#6BD6FF", glow="#27B8FF"), box([0, 8.4, 0], [2, 2.4, 2], "#B8EEFF", glow="#27B8FF"), box([0, 10.6, 0], [1, 1.8, 1], "#FFFFFF", glow="#27B8FF"),
     box([-1, 4, 2.1], [0.7, 0.9, 0.3], "#0B2A55"), box([1, 4, 2.1], [0.7, 0.9, 0.3], "#0B2A55")],
    pet={"style": "hover", "speed": 3.4, "bob": 1.8}, emitter={"type": "rise", "color": ["#6BD6FF", "#FFFFFF"], "count": 6, "at": [0, 4, 0], "radius": 2, "height": 10})
add("slime_pet", "Floating Slime", "pets", "pet", "common", "pet", [], pet={"style": "hop", "speed": 3.0}, builtin="slime",
    variants=[{"name": "Green", "hue": 0}, {"name": "Pink", "hue": 200}, {"name": "Blue", "hue": 110}, {"name": "Lava", "hue": 320}])

# default variants for models without any
for m in M:
    m.setdefault("variants", [])

# sanity
ids = [m["id"] for m in M]
assert len(ids) == len(set(ids)), "duplicate id"
out = {"version": 1, "units": "1/16 block, y up, z forward; boxes are centred on 'at'", "models": M}
path = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/cubeclient/cosmetics/models.json"
import os
os.makedirs(os.path.dirname(path), exist_ok=True)
with open(path, "w") as f: json.dump(out, f, separators=(",", ":"))
print(len(M), "models,", sum(len(m["parts"]) for m in M), "parts ->", path)
