"""Vice City 0.2 palette and fixture models."""
from make_assets import CUBES, DETAILS, OBJECTS, SIGNS, ROOT, texture, write, part

def extend(cubes=CUBES, details=DETAILS, objects=OBJECTS, signs=SIGNS):
    cubes.update({
        "panel_indigo": ((46, 76, 96), "tile"), "panel_sand": ((184, 155, 116), "tile"),
        "cladding_steel": ((125, 146, 147), "trim"), "road_concrete": ((162, 160, 150), "tile"),
        "neon_violet": ((227, 137, 252), "glow"),
    })
    details.update({
        "orange_paint": ((218, 113, 66), "trim"), "red_enamel": ((204, 76, 68), "trim"),
        "canopy_cloth": ((240, 169, 108), "wood"), "fan_grille": ((124, 148, 154), "fan"),
        "dune_leaf": ((136, 155, 87), "leaf"), "meter_face": ((89, 138, 151), "trim"),
        "route_enamel": ((47, 113, 121), "trim"), "dumpster_green": ((62, 104, 81), "trim"),
    })
    signs.update({
        "pelican": ("..##.", ".#..#", "####.", "..##.", ".#..."),
        "marina": ("..#..", ".##..", "..##.", "#####", ".###."),
        "tower": ("..#..", ".###.", ".#.#.", "##.##", "#.#.#"),
        "works": ("#...#", "##.##", "#.#.#", "#...#", "#...#"),
    })
    objects.update({
        "dumpster": [part(1,1,2,15,12,14,"dumpster_green"), part(0,12,1,16,15,15,"steel"),
                     part(2,0,3,5,2,13,"steel"), part(11,0,3,14,2,13,"steel")],
        "promenade_bench": [part(0,5,2,16,8,14,"woven_wood"), part(2,0,4,5,5,12,"steel"),
                           part(11,0,4,14,5,12,"steel"), part(0,8,12,16,13,14,"woven_wood"),
                           part(0,8,3,2,11,13,"steel"), part(14,8,3,16,11,13,"steel")],
        "hydrant": [part(6,0,6,10,13,10,"red_enamel"), part(5,11,5,11,14,11,"red_enamel"),
                    part(3,5,6,13,9,10,"red_enamel"), part(5,0,5,11,2,11,"steel")],
        "barrier": [part(0,0,2,16,5,14,"planter_stone"), part(0,5,5,16,12,11,"orange_paint"),
                    part(1,9,4,4,11,12,"lamp_glass"), part(12,9,4,15,11,12,"lamp_glass")],
        "road_sign": [part(7,0,7,9,16,9,"steel"), part(1,8,5,15,16,11,"route_enamel"),
                      part(3,11,4,13,13,12,"lamp_glass")],
        "electrical_box": [part(2,0,3,14,15,13,"steel"), part(4,4,2,12,12,14,"planter_stone"),
                           part(6,7,1,10,9,15,"orange_paint")],
        "air_conditioner": [part(1,0,2,15,10,14,"fan_grille","fan_grille"), part(2,10,3,14,11,13,"steel"),
                            part(3,0,1,6,2,15,"steel"), part(10,0,1,13,2,15,"steel")],
        "planter_tropical": [part(0,0,2,16,7,14,"planter_stone"), part(1,7,3,15,11,13,"leaf_dark"),
                             part(3,11,4,6,15,9,"leaf"), part(11,11,7,14,15,10,"leaf")],
        "parasol": [part(7,0,7,9,12,9,"steel"), part(0,11,0,16,13,16,"canopy_cloth"),
                    part(2,13,2,14,14,14,"canopy_cloth"), part(5,14,5,11,16,11,"canopy_cloth")],
        "lounger": [part(3,2,0,13,5,16,"canopy_cloth"), part(3,5,11,13,9,16,"canopy_cloth"),
                    part(4,0,2,6,2,14,"steel"), part(10,0,2,12,2,14,"steel")],
        "bus_shelter": [part(1,0,13,3,16,15,"steel"), part(13,0,13,15,16,15,"steel"),
                        part(0,14,0,16,16,16,"route_enamel"), part(3,8,14,13,12,15,"lamp_glass"),
                        part(3,5,11,13,7,15,"woven_wood")],
        "neon_blade": [part(1,2,6,15,14,10,"steel"), part(2,4,5,14,12,11,"neon_violet"),
                       part(5,6,4,11,10,12,"lamp_glass")],
        "parking_meter": [part(7,0,7,9,11,9,"steel"), part(5,10,5,11,16,11,"meter_face"),
                          part(6,12,4,10,14,12,"lamp_glass")],
        "guardrail": [part(6,0,7,10,13,9,"steel"), part(0,7,6,16,13,10,"cladding_steel")],
        "guardrail_cross": [part(7,0,6,9,13,10,"steel"), part(6,7,0,10,13,16,"cladding_steel")],
        "dune_grass": [part(6,0,7,10,13,9,"dune_leaf"), part(1,2,7,8,8,9,"dune_leaf"),
                      part(7,1,3,9,10,13,"leaf_dark"), part(9,3,7,15,11,9,"dune_leaf")],
    })

def catalog():
    palette = {"o": (250, 181, 116), "r": (234, 118, 122), "y": (255, 222, 137),
               "t": (40, 156, 164), "c": (112, 231, 205), "n": (28, 56, 75)}
    icon = [
        "nnnnnnnnnnnnnnnn", "nrrrrrrrrrrrrrrn", "nrroooooooorrrrn", "nrooooooyyooorrn",
        "nrooooyyyyyooorn", "nooooyyyyyyyooon", "noonoyyyyyyyooon", "nonnnyyynnyyooon",
        "nnnonnnyntnyooon", "nonnonnnntnnonnn", "noononttntnnntnn", "nttntnttnttnnttn",
        "nttnnttttttttttn", "nctctctctctctctn", "ntctctctctctcttn", "nnnnnnnnnnnnnnnn",
    ]
    from make_assets import png
    png("city_catalog", [[palette[pixel] for pixel in row] for row in icon])
    target = ROOT / "textures/item"
    target.mkdir(parents=True, exist_ok=True)
    (ROOT / "textures/block/city_catalog.png").replace(target / "city_catalog.png")
    write("models/item/city_catalog.json", {"parent": "minecraft:item/generated",
                                             "textures": {"layer0": "vicecity:item/city_catalog"}})

