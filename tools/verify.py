"""Validate the authored navigation graph, resource links and CI contract."""
from collections import defaultdict, deque
from itertools import combinations
import json
from pathlib import Path
import re
import struct
import zlib

from make_assets import CUBES, DETAILS, OBJECTS, SIGNS
from make_layout import OUTPUT, build
from metro_assets import extend

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/vicecity"


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def id_map(items):
    by_id = {item["id"]: item for item in items}
    assert len(by_id) == len(items), "Duplicate persistent ID"
    return by_id


def reachable(edges, start):
    seen = {start}
    todo = deque(seen)
    while todo:
        for target in edges[todo.popleft()]:
            if target not in seen:
                todo.append(target)
                seen.add(target)
    return seen


def layout():
    city = read(OUTPUT)
    assert city == build(), "Packaged layout differs from the authored source"
    assert city["mapBounds"] == [0, 0, 511, 511]
    assert city["groundY"] > city["seaY"]
    assert city["axesX"] == sorted(set(city["axesX"]))
    assert city["axesZ"] == sorted(set(city["axesZ"]))
    assert min(city["axesZ"]) > 36 and max(city["axesX"]) < 460

    junctions = id_map(city["junctions"])
    roads = id_map(city["roads"])
    lanes = id_map(city["lanes"])
    turns = id_map(city["turns"])
    pedestrians = id_map(city["pedestrianNodes"])
    footpaths = id_map(city["footpaths"])
    parcels = id_map(city["parcels"])
    pois = id_map(city["pois"])
    spawns = id_map(city["spawns"])

    assert {p["kind"] for p in parcels.values()} == {
        "HOTEL", "APARTMENT", "SHOP", "MARKET", "FUEL", "OFFICE", "PARK", "PARKING"
    }
    for a, b in combinations(parcels.values(), 2):
        assert (a["maxX"] < b["minX"] or b["maxX"] < a["minX"]
                or a["maxZ"] < b["minZ"] or b["maxZ"] < a["minZ"]), (a["id"], b["id"])
    y = city["groundY"] + 1
    for parcel in parcels.values():
        a = parcel["entrance"]
        assert parcel["minX"] < a["x"] < parcel["maxX"]
        assert a["z"] == parcel["minZ" if parcel["north"] else "maxZ"]
        assert a["y"] == y
        assert y + 6 * parcel["floors"] + 10 < city["height"]
    assert all(p["position"] == pedestrians[p["pedestrianNode"]]["position"] for p in pois.values())
    assert all(p["position"] == parcels[p["parcelId"]]["entrance"] for p in pois.values() if "parcelId" in p)
    plaza = city["mapLayers"]["arrivalPlaza"]
    arrival = city["arrival"]
    assert plaza[0] < arrival["x"] < plaza[2] and plaza[1] < arrival["z"] < plaza[3] and arrival["y"] == y

    def street_point(p, margin=5):
        on_x = min(abs(p["x"] - x) for x in city["axesX"]) <= margin
        on_z = min(abs(p["z"] - z) for z in city["axesZ"]) <= margin
        return (on_x or on_z) and p["y"] == y

    lane_paths = defaultdict(set)
    for lane in lanes.values():
        a, b = lane["points"]
        street = roads[lane["roadId"]]
        assert {street["fromNode"], street["toNode"]} == {lane["fromNode"], lane["toNode"]}
        assert street["fromNode"] in junctions and street["toNode"] in junctions
        dx, dz = b["x"] - a["x"], b["z"] - a["z"]
        assert lane["heading"] == {"x": (dx > 0) - (dx < 0), "z": (dz > 0) - (dz < 0)}
        assert (dx == 0) != (dz == 0) and all(street_point(p) for p in lane["points"])

    for turn in turns.values():
        a, b = lanes[turn["fromLane"]], lanes[turn["toLane"]]
        assert a["toNode"] == b["fromNode"] == turn["viaNode"]
        assert turn["points"][0] == a["points"][-1] and turn["points"][-1] == b["points"][0]
        assert all(street_point(p) for p in turn["points"])
        lane_paths[a["id"]].add(b["id"])
    assert all(reachable(lane_paths, lane) == set(lanes) for lane in lanes), "Disconnected directional road graph"

    walk_paths = defaultdict(set)
    for edge in footpaths.values():
        a, b = edge["fromNode"], edge["toNode"]
        assert edge["points"][0] == pedestrians[a]["position"]
        assert edge["points"][-1] == pedestrians[b]["position"]
        assert all(p["y"] == y for p in edge["points"])
        walk_paths[a].add(b)
        walk_paths[b].add(a)
    assert reachable(walk_paths, next(iter(pedestrians))) == set(pedestrians), "Disconnected pedestrian graph"

    for spawn in spawns.values():
        p = spawn["position"]
        if spawn["kind"] == "vehicle":
            a, b = lanes[spawn["targetId"]]["points"]
            for axis in ("x", "z"):
                assert min(a[axis], b[axis]) <= p[axis] <= max(a[axis], b[axis])
            assert street_point(p)
        else:
            assert p == pedestrians[spawn["targetId"]]["position"]
    print(f"Layout: {len(parcels)} parcels, {len(roads)} roads, {len(lanes)} lanes, "
          f"{len(footpaths)} pedestrian edges, {len(pois)} POIs and {len(spawns)} spawn points.")


def assets():
    extend()
    registered = set(CUBES) | set(OBJECTS) | {"sign_" + name for name in SIGNS}
    texture_ids = set(CUBES) | set(DETAILS) | {"sign_" + name for name in SIGNS}
    languages = read(ASSETS / "lang/en_us.json")
    assert set(re.findall(r'^block\.vicecity\.(.+)$', "\n".join(languages), re.M)) == registered
    assert {p.stem for p in (ASSETS / "blockstates").glob("*.json")} == registered
    assert {p.stem for p in (ASSETS / "textures/block").glob("*.png")} == texture_ids
    java = ROOT / "src/main/java"
    content = (java / "dev/vicecity/content/CityBlocks.java").read_text(encoding="utf-8")
    registry_literals = set(re.findall(r'"([a-z_]+)"', content)) - {"sign_", "city_catalog"}
    registry_assets = {name for name in registry_literals if name not in SIGNS}
    assert registry_assets | {"sign_" + name for name in SIGNS} == registered
    assert languages["item_group.vicecity.catalog"] == "Vice City"
    assert read(ASSETS / "models/item/city_catalog.json")["textures"]["layer0"] == "vicecity:item/city_catalog"
    assert (ASSETS / "textures/item/city_catalog.png").read_bytes()[:8] == b"\x89PNG\r\n\x1a\n"
    for source in java.rglob("*.java"):
        for name in re.findall(r'\bstate\("([a-z_]+)"\)', source.read_text(encoding="utf-8")):
            assert name in registered, (source.name, name)
    for name in registered:
        model_id = f"vicecity:block/{name}"
        assert read(ASSETS / f"blockstates/{name}.json")["variants"][""]["model"] == model_id
        assert read(ASSETS / f"models/item/{name}.json")["parent"] == model_id
        model = read(ASSETS / f"models/block/{name}.json")
        for texture in model["textures"].values():
            assert texture.startswith("vicecity:block/") and texture.split("/")[-1] in texture_ids
        for box in model.get("elements", []):
            assert all(0 <= a < b <= 16 for a, b in zip(box["from"], box["to"]))
            assert all(face["texture"][1:] in model["textures"] for face in box["faces"].values())
        loot = read(RES / f"data/vicecity/loot_table/blocks/{name}.json")
        assert loot["pools"][0]["entries"][0]["name"] == f"vicecity:{name}"
    for texture in texture_ids:
        png = (ASSETS / f"textures/block/{texture}.png").read_bytes()
        assert png[:8] == b"\x89PNG\r\n\x1a\n"
        assert struct.unpack(">II", png[16:24]) == (16, 16)
        size = struct.unpack(">I", png[33:37])[0]
        assert png[37:41] == b"IDAT" and len(zlib.decompress(png[41:41+size])) == 16 * (1 + 16 * 3)
    print(f"Resources: {len(registered)} complete block definitions and {len(texture_ids)} PNG textures.")


def config():
    for path in RES.rglob("*.json"):
        read(path)
    read(RES / "pack.mcmeta")
    dimension = read(RES / "data/vicecity/dimension/vice_city.json")
    assert dimension["generator"]["type"] == "vicecity:urban"
    for id_, folder in [(dimension["type"], "dimension_type"),
                        (dimension["generator"]["biome_source"]["biome"], "worldgen/biome")]:
        ns, name = id_.split(":")
        assert (RES / f"data/{ns}/{folder}/{name}.json").is_file()
    assert read(RES / "data/vicecity/dimension_type/coast.json")["height"] == read(OUTPUT)["height"]
    metro = read(RES / "data/vicecity/dimension/vice_city_v2.json")
    assert metro["generator"]["layout_version"] == 2
    assert "layout_version" not in dimension["generator"]
    workflow = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")
    trigger = workflow.split("\non:\n", 1)[1].split("\n\n", 1)[0]
    assert trigger.strip() == "workflow_dispatch:"
    assert len(list((ROOT / ".github/workflows").glob("*.yml"))) == 1
    build_script = (ROOT / "build.gradle").read_text(encoding="utf-8")
    assert "1.21.1-52.1.0" in build_script and "JavaLanguageVersion.of(21)" in build_script
    version = re.search(r"^version = '([^']+)'$", build_script, re.M).group(1)
    jar = f"build/libs/vice-city-{version}.jar"
    assert f"run: python3 tools/verify_jar.py {jar}" in workflow and f"path: {jar}" in workflow
    assert "reobf = false" in build_script and "reobfJar" not in build_script
    metadata = (RES / "META-INF/mods.toml").read_text(encoding="utf-8")
    assert f'version="{version}"' in metadata
    print("Configuration: Forge 52.1.0 / Minecraft 1.21.1 / Java 21, with manual-only CI.")


if __name__ == "__main__":
    from verify_metro import verify_metro
    layout()
    verify_metro()
    assets()
    config()

