"""Generate original 16x16 pixel textures and Minecraft JSON models without external dependencies."""
import json
import random
import struct
import zlib
from pathlib import Path

RESOURCES = Path(__file__).resolve().parents[1] / "src/main/resources"
ROOT = RESOURCES / "assets/vicecity"
YELLOW = (250, 202, 86)
CREAM = (249, 238, 207)
TEAL = (63, 178, 161)
STEEL = (51, 66, 76)
DIRECTIONS = ("north", "south", "east", "west", "up", "down")
CUBES = {
    "asphalt": ((60, 65, 76), "stone"), "paint_white": ((222, 230, 226), "stone"),
    "paint_gold": (YELLOW, "stone"), "paint_blue": ((76, 148, 216), "stone"),
    "sidewalk": ((177, 178, 171), "tile"), "curb": ((214, 207, 186), "trim"),
    "pavers": ((175, 109, 103), "brick"), "terrazzo": ((227, 212, 183), "terrazzo"),
    "stucco_coral": ((223, 136, 127), "stone"), "stucco_mint": ((143, 208, 183), "stone"),
    "stucco_ivory": (CREAM, "stone"), "stucco_lavender": ((173, 159, 200), "stone"),
    "deco_trim": ((246, 232, 190), "trim"), "roof_tar": ((83, 99, 111), "tile"),
    "boardwalk": ((150, 111, 80), "wood"), "palm_bark": ((137, 111, 85), "bark"),
    "fuel_brand": ((215, 83, 64), "trim"), "neon_coral": ((255, 120, 141), "glow"),
    "neon_mint": ((112, 251, 226), "glow"), "neon_gold": (YELLOW, "glow"),
}
DETAILS = {
    "steel": (STEEL, "trim"), "lamp_glass": (CREAM, "glow"),
    "woven_wood": ((173, 112, 62), "wood"), "planter_stone": ((183, 141, 110), "trim"),
    "leaf": ((82, 152, 69), "leaf"), "leaf_dark": ((57, 122, 61), "leaf"),
    "pump_face": ((179, 58, 47), "pump"), "traffic_face": (STEEL, "traffic"),
    "shelf_goods": ((179, 122, 84), "goods"), "upholstery": ((62, 141, 131), "trim"),
    "linen": ((235, 219, 187), "tile"), "ceramic": ((183, 215, 210), "trim"),
}
SIGNS = {
    "hotel": ("#...#", "#...#", "#####", "#...#", "#...#"),
    "apartment": ("..#..", ".#.#.", "#####", "#.#.#", "#####"),
    "shop": (".###.", "#...#", "#####" , "#...#", "#####"),
    "market": ("#....", ".####", ".#..#", ".###.", "..#.#"),
    "fuel": (".###.", ".###.", ".###.", ".#.#.", "###.#"),
    "office": ("####.", "#.#..", "####.", "#.#..", "####."),
    "parking": ("####.", "#...#", "####.", "#....", "#...."),
}

def write(relative, value, root=ROOT):
    target = root / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")

def png(name, colors):
    def chunk(tag, body):
        return struct.pack(">I", len(body)) + tag + body + struct.pack(">I", zlib.crc32(tag + body))
    scanlines = b"".join(b"\x00" + bytes(c for rgb in row for c in rgb) for row in colors)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 2, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(scanlines)) + chunk(b"IEND", b"")
    target = ROOT / "textures/block" / f"{name}.png"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(data)

def texture(name, color, pattern):
    rng = random.Random(name)
    pixels = []
    for y in range(16):
        row = []
        for x in range(16):
            shade = rng.randint(-7, 7)
            if pattern == "tile" and (x == 0 or y == 0):
                shade -= 22
            if pattern in ("trim", "glow") and (x == 0 or y in (0, 15) or x == 15):
                shade -= 25
            if pattern == "brick" and (y % 4 == 0 or (x + y // 4 * 4) % 8 == 0):
                shade -= 25
            if pattern == "wood":
                shade += -24 if y % 5 == 0 else (y % 3) * 5
            if pattern == "bark":
                shade += -22 if (y + x // 5) % 4 == 0 else 6
            if pattern == "leaf":
                shade += 17 if (x + 2 * y) % 6 < 2 else -6
            if pattern == "terrazzo" and rng.randrange(6) == 0:
                shade -= rng.randrange(18, 42)
            value = tuple(max(0, min(255, c + shade)) for c in color)
            if pattern == "traffic" and 3 <= x <= 12:
                for center, lamp in [(3, (244, 78, 67)), (8, (138, 103, 39)), (13, (42, 104, 73))]:
                    if (x - 7.5) ** 2 + (y - center) ** 2 <= 5:
                        value = lamp
            if pattern == "pump" and 3 <= x <= 12:
                value = ((29, 61, 67) if y in (3, 4, 5, 6, 7) else
                         CREAM if 8 <= y <= 10 else value)
            if pattern == "goods":
                value = [(188, 83, 58), (215, 169, 62), (81, 148, 114), (229, 209, 165)][(x // 3 + y // 5) % 4]
                if x % 3 == 0 or y % 5 == 0:
                    value = (116, 82, 60)
            if pattern == "fan":
                radius = (x - 7.5) ** 2 + (y - 7.5) ** 2
                if radius < 32:
                    value = STEEL if (y % 2 == 0 or radius < 4) else (91, 113, 122)
            if pattern in SIGNS:
                if min(x, y, 15 - x, 15 - y) == 1:
                    value = TEAL
                if 3 <= x <= 12 and 3 <= y <= 12 and SIGNS[pattern][(y - 3) // 2][(x - 3) // 2] == "#":
                    value = CREAM
            row.append(value)
        pixels.append(row)
    png(name, pixels)

def element(low, high, texture_name, front=None):
    faces = {d: {"texture": "#" + texture_name} for d in DIRECTIONS}
    if front:
        for name in ("north", "south", "east", "west"):
            faces[name] = {"texture": "#" + front, "uv": [0, 0, 16, 16]}
    return {"from": low, "to": high, "faces": faces}

def part(x1, y1, z1, x2, y2, z2, tex, front=None):
    return element([x1, y1, z1], [x2, y2, z2], tex, front)

def model(name, elements=None):
    path = f"vicecity:block/{name}"
    if elements is None:
        body = {"parent": "minecraft:block/cube_all", "textures": {"all": path}}
    else:
        textures = {f["texture"][1:] for box in elements for f in box["faces"].values()}
        body = {"parent": "minecraft:block/block", "textures": {
            **{t: "vicecity:block/" + t for t in sorted(textures)},
            "particle": "vicecity:block/" + sorted(textures)[0]}, "elements": elements}
    write(f"models/block/{name}.json", body)
    write(f"blockstates/{name}.json", {"variants": {"": {"model": path}}})
    write(f"models/item/{name}.json", {"parent": path})
    write(f"data/vicecity/loot_table/blocks/{name}.json", {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"vicecity:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, RESOURCES)

OBJECTS = {
    "lamp_post": [part(6,0,6,10,16,10,"steel"), part(5,0,5,11,2,11,"steel")],
    "street_lamp": [part(6,0,6,10,4,10,"steel"), part(2,4,2,14,9,14,"lamp_glass"),
                    part(1,9,1,15,12,15,"steel")],
    "traffic_signal": [part(4,0,4,12,16,12,"steel","traffic_face"), part(3,14,3,13,16,13,"steel")],
    "wall_light": [part(3,3,3,13,13,13,"lamp_glass"), part(2,12,2,14,14,14,"steel")],
    "bench": [part(1,5,3,15,9,13,"woven_wood"), part(2,0,4,4,5,12,"steel"),
              part(12,0,4,14,5,12,"steel"), part(1,9,11,15,15,13,"woven_wood")],
    "planter": [part(1,0,1,15,8,15,"planter_stone"), part(3,8,3,13,13,13,"leaf"),
                part(5,13,5,11,16,11,"leaf_dark")],
    "waste_bin": [part(3,0,3,13,12,13,"steel"), part(2,12,2,14,14,14,"steel")],
    "fuel_pump": [part(3,0,3,13,2,13,"steel"), part(4,2,4,12,15,12,"steel","pump_face"),
                  part(3,15,3,13,16,13,"steel"), part(12,4,7,14,13,9,"steel")],
    "shelf": [part(1,y,2,15,y+1,14,"woven_wood") for y in (0,5,10,15)]
             + [part(1,0,2,2,16,14,"steel"), part(14,0,2,15,16,14,"steel")]
             + [part(3,y,4,13,y+3,12,"shelf_goods","shelf_goods") for y in (1,6,11)],
    "counter": [part(1,0,3,15,11,13,"woven_wood"), part(0,11,2,16,14,14,"ceramic")],
    "sofa": [part(0,0,1,16,4,15,"woven_wood"), part(0,4,1,16,8,15,"upholstery"),
             part(0,8,12,16,15,15,"upholstery")],
    "table": [part(1,10,1,15,13,15,"woven_wood"), part(6,0,6,10,10,10,"steel")],
    "cot": [part(0,0,0,16,4,16,"woven_wood"), part(0,4,0,16,8,16,"linen"),
            part(2,8,10,14,9,15,"ceramic")],
    "sink": [part(4,0,4,12,9,12,"ceramic"), part(2,9,2,14,13,14,"ceramic"),
             part(7,13,11,9,16,13,"steel")],
    "palm_crown": [part(5,2,5,11,13,11,"leaf_dark"), part(0,5,6,16,8,10,"leaf"),
                   part(6,7,0,10,10,16,"leaf"), part(2,8,2,14,10,14,"leaf_dark")],
}

def main():
    from metro_assets import catalog, extend
    extend(CUBES, DETAILS, OBJECTS, SIGNS)
    names = {}
    for name, (rgb, pattern) in {**CUBES, **DETAILS}.items():
        texture(name, rgb, pattern)
    for name in CUBES:
        model(name)
        names[name] = name.replace("_", " ").title()
    for name, elements in OBJECTS.items():
        model(name, elements)
        names[name] = name.replace("_", " ").title()
    for icon in SIGNS:
        name = "sign_" + icon
        texture(name, STEEL, icon)
        model(name, [part(0,0,2,16,16,14,name,name)])
        names[name] = icon.title() + " Sign"
    catalog()
    write("lang/en_us.json", {
        **{f"block.vicecity.{k}": v for k, v in names.items()},
        "item.vicecity.city_catalog": "Vice City Catalog",
        "item_group.vicecity.catalog": "Vice City",
        "command.vicecity.arrived": "Welcome to Vice City. You are at Aster Plaza.",
        "command.vicecity.metro_arrived": "Welcome to Vice City. You are at Crownline Plaza.",
        "command.vicecity.unavailable": "The Vice City dimension is unavailable.",
        "command.vicecity.blocked": "The arrival plaza is obstructed. No safe landing was found.",
    })
    write("data/minecraft/tags/block/mineable/pickaxe.json",
          {"replace": False, "values": ["vicecity:" + name for name in names]}, RESOURCES)

if __name__ == "__main__":
    main()

