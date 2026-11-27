"""Author and export the immutable v1 district and its navigation data."""
import json
from pathlib import Path

OUTPUT = Path(__file__).resolve().parents[1] / "src/main/resources/data/vicecity/city/demo_v1.json"
X = [72, 194, 316, 438]
Z = [48, 152, 256, 360, 464]
Y = 65
NAMES_X = ["Lagoon Avenue", "Hibiscus Avenue", "Marina Avenue", "Aster Boulevard"]
NAMES_Z = ["Ibis Street", "Cypress Street", "Gulf Street", "Sunset Street", "Pelican Street"]

# Each row runs west to east. Each pair lists a north-facing and a south-facing parcel.
PLAN = [
    [("coral-court", "Coral Court", "APARTMENT", 3, "coral"),
     ("blue-heron", "Blue Heron Market", "MARKET", 1, "mint"),
     ("tideline", "Tideline Offices", "OFFICE", 4, "ivory"),
     ("sparrow", "Sparrow Books", "SHOP", 1, "lavender"),
     ("aster", "The Aster Hotel", "HOTEL", 5, "coral"),
     ("montego", "Montego Flats", "APARTMENT", 3, "mint")],
    [("sunbird", "Sunbird Fuel", "FUEL", 1, "mint"),
     ("mango-grove", "Mango Grove", "PARK", 0, "mint"),
     ("papaya", "Papaya Grocer", "MARKET", 1, "coral"),
     ("canal", "Canal Square Parking", "PARKING", 0, "ivory"),
     ("marisol", "Hotel Marisol", "HOTEL", 4, "ivory"),
     ("daybreak", "Daybreak Cafe", "SHOP", 1, "mint")],
    [("ibis", "Ibis Residences", "APARTMENT", 4, "lavender"),
     ("shoreline", "Shoreline Records", "SHOP", 2, "coral"),
     ("paloma", "Paloma Exchange", "OFFICE", 5, "mint"),
     ("ribbon", "Ribbon Garden", "PARK", 0, "ivory"),
     ("oceanic", "The Oceanic", "HOTEL", 6, "lavender"),
     ("lido", "Lido Arcade", "SHOP", 2, "coral")],
    [("kingfisher", "Kingfisher Produce", "MARKET", 1, "ivory"),
     ("dune", "Dune Fuel", "FUEL", 1, "coral"),
     ("saffron", "Saffron Apartments", "APARTMENT", 3, "coral"),
     ("fan-palm", "Fan Palm Parking", "PARKING", 0, "mint"),
     ("biscayne", "Biscayne Trade House", "OFFICE", 4, "ivory"),
     ("seaglass", "Seaglass Villas", "APARTMENT", 2, "mint")],
]

def point(x, z, y=Y):
    return {"x": x, "y": y, "z": z}

def node(x, z):
    return f"j-{x}-{z}"

def build():
    roads, lanes, turns = [], [], []
    junctions = [dict(id=node(x, z), position=point(x, z)) for x in X for z in Z]
    pedestrian_nodes, footpaths, spawns, parcels, pois = {}, [], [], [], []

    def foot_node(x, z):
        name = f"w-{x}-{z}"
        pedestrian_nodes.setdefault(name, dict(id=name, position=point(x, z)))
        return name

    def foot_edge(a, b, kind, path=None):
        ia, ib = foot_node(*a), foot_node(*b)
        footpaths.append(dict(id=f"walk-{len(footpaths):03d}", fromNode=ia, toNode=ib,
                              kind=kind, points=[point(*p) for p in (path or [a, b])]))

    def street(a, b, label):
        ax, az = a
        bx, bz = b
        dx = (bx > ax) - (bx < ax)
        dz = (bz > az) - (bz < az)
        road = f"road-{ax}-{az}-{bx}-{bz}"
        roads.append(dict(id=road, name=label, fromNode=node(*a), toNode=node(*b), width=11, speedKph=40))
        for sign, start, end in [(1, a, b), (-1, b, a)]:
            sx, sz = start
            ex, ez = end
            vx, vz = dx * sign, dz * sign
            lane = f"{road}-{'f' if sign == 1 else 'r'}"
            p1 = point(sx + vx * 7 - vz * 3, sz + vz * 7 + vx * 3)
            p2 = point(ex - vx * 7 - vz * 3, ez - vz * 7 + vx * 3)
            center = point((p1["x"] + p2["x"]) // 2, (p1["z"] + p2["z"]) // 2)
            lanes.append(dict(id=lane, roadId=road, fromNode=node(*start), toNode=node(*end),
                              heading=dict(x=vx, z=vz), width=5, points=[p1, p2]))
            spawns.append(dict(id=f"vehicle-{lane}", kind="vehicle", targetId=lane, position=center))
        for side in [-10, 10]:
            foot_edge((ax + dx * 10 - dz * side, az + dz * 10 + dx * side),
                      (bx - dx * 10 - dz * side, bz - dz * 10 + dx * side), "sidewalk")

    for x, name in zip(X, NAMES_X):
        for z1, z2 in zip(Z, Z[1:]):
            street((x, z1), (x, z2), name)
    for z, name in zip(Z, NAMES_Z):
        for x1, x2 in zip(X, X[1:]):
            street((x1, z), (x2, z), name)
    for x in X:
        for z in Z:
            for side in [-10, 10]:
                foot_edge((x - 10, z + side), (x + 10, z + side), "crossing")
                foot_edge((x + side, z - 10), (x + side, z + 10), "crossing")
            spawns.append(dict(id=f"pedestrian-{x}-{z}", kind="pedestrian",
                               targetId=foot_node(x + 10, z + 10), position=point(x + 10, z + 10)))
    junction_by_id = {j["id"]: j["position"] for j in junctions}
    for lane in lanes:
        outgoing = [other for other in lanes if other["fromNode"] == lane["toNode"]]
        for other in outgoing:
            if lane["roadId"] == other["roadId"]:
                continue
            j = junction_by_id[lane["toNode"]]
            h, o = lane["heading"], other["heading"]
            in_point, out_point = lane["points"][-1], other["points"][0]
            if h == o:
                middle = point(j["x"] - h["z"] * 3, j["z"] + h["x"] * 3)
                kind = "straight"
            else:
                # Intersection of the two offset lane centerlines.
                middle = point(out_point["x"], in_point["z"]) if h["x"] else point(in_point["x"], out_point["z"])
                kind = "right" if h["x"] * o["z"] - h["z"] * o["x"] > 0 else "left"
            turns.append(dict(id=f"{lane['id']}--{other['id']}", viaNode=lane["toNode"],
                              fromLane=lane["id"], toLane=other["id"], kind=kind,
                              points=[in_point, middle, out_point]))
    def poi(id_, name, kind, position, node_id, parcel_id=None):
        found = dict(id=id_, name=name, kind=kind.lower(), position=position, pedestrianNode=node_id)
        if parcel_id:
            found["parcelId"] = parcel_id
        pois.append(found)

    for row, entries in enumerate(PLAN):
        for index, (id_, name, kind, floors, palette) in enumerate(entries):
            col, front = divmod(index, 2)
            x0 = X[col] + 19 + (row * 7 + index * 3) % 14
            width = 56 + (row * 11 + index * 5) % 23
            depth = 26 + (row * 3 + index * 7) % 10
            z0 = Z[row] + 18 if front == 0 else Z[row + 1] - 17 - depth
            z1 = z0 + depth
            street_z = Z[row] + 10 if front == 0 else Z[row + 1] - 10
            entrance = point(x0 + width // 2, z0 if front == 0 else z1)
            # The fuel shop sits at the front of each forecourt.
            if kind == "FUEL":
                entrance["x"] = x0 + 14
            parcels.append(dict(id=id_, name=name, kind=kind, palette=palette, floors=floors,
                                minX=x0, maxX=x0 + width, minZ=z0, maxZ=z1,
                                north=front == 0, entrance=entrance))
            door = (entrance["x"], entrance["z"])
            # Split the existing sidewalk segment at the access point, keeping links on the pavement.
            side = next(edge for edge in footpaths if edge["kind"] == "sidewalk"
                        and edge["points"][0]["z"] == edge["points"][-1]["z"] == street_z
                        and edge["points"][0]["x"] < door[0] < edge["points"][-1]["x"])
            footpaths.remove(side)
            access = (door[0], street_z)
            for p in (side["points"][0], side["points"][-1]):
                foot_edge((p["x"], p["z"]), access, "sidewalk")
            foot_edge(access, door, "entrance")
            poi(id_, name, kind, entrance, foot_node(*door), id_)

    arrival = point(458, 215)
    foot_edge((448, 162), (448, 215), "promenade")
    foot_edge((448, 215), (448, 246), "promenade")
    foot_edge((448, 215), (506, 215), "promenade")
    segment = next(edge for edge in footpaths if edge["kind"] == "promenade"
                   and edge["points"][-1]["x"] == 506)
    footpaths.remove(segment)
    foot_edge((448, 215), (458, 215), "promenade")
    foot_edge((458, 215), (506, 215), "promenade")
    poi("aster-plaza", "Aster Plaza", "landmark", arrival, foot_node(458, 215))
    poi("aster-pier", "Aster Pier", "pier", point(506, 215), foot_node(506, 215))

    # The plaza splits an east-side sidewalk; keep a single route over that interval.
    footpaths = [edge for edge in footpaths
                 if not (edge["kind"] == "sidewalk" and edge["fromNode"] == "w-448-162"
                         and edge["toNode"] == "w-448-246")]
    for path in footpaths:
        a, b = sorted([path["fromNode"], path["toNode"]])
        path["id"] = f"{a}--{b}"
    return dict(schemaVersion=1, dimension="vicecity:vice_city", mapBounds=[0, 0, 511, 511],
                height=192, groundY=64, seaY=62, arrival=arrival,
                axesX=X, axesZ=Z, parcels=parcels, junctions=junctions, roads=roads,
                lanes=lanes, turns=turns, pedestrianNodes=list(pedestrian_nodes.values()),
                footpaths=footpaths, spawns=spawns, pois=pois,
                mapLayers={"promenade": [449, 56, 472, 455],
                           "arrivalPlaza": [449, 202, 488, 229], "pier": [483, 209, 511, 221]})

if __name__ == "__main__":
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(build(), indent=2) + "\n", encoding="utf-8")

