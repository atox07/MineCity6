"""Validate the authored 0.2 road, building and compatibility contracts."""
from collections import defaultdict, deque
from itertools import combinations
import json
import math
from pathlib import Path
from make_layout import build as legacy
from make_metro import OUTPUT, build, distance, xy

def indexed(values):
    result = {value["id"]: value for value in values}
    assert len(result) == len(values), "Repeated persistent ID"
    return result

def reachable(edges, start):
    done, queue = {start}, deque([start])
    while queue:
        for link in edges[queue.popleft()] - done:
            done.add(link)
            queue.append(link)
    return done

def verify_metro():
    city = json.loads(OUTPUT.read_text(encoding="utf-8"))
    assert city == build(), "Packaged v2 data differs from the authored map"
    network = city["network"]
    assert network["dimension"] == "vicecity:vice_city_v2" and network["schemaVersion"] == 2
    assert network["mapBounds"] == [0, 0, 1023, 1023]
    resources = Path(__file__).resolve().parents[1] / "src/main/resources/data/vicecity"
    assert json.loads((resources / "dimension_type/metro_coast.json").read_text())["height"] == network["height"]

    tables = {key: indexed(network[key]) for key in (
        "parcels", "junctions", "roads", "lanes", "turns", "pedestrianNodes", "footpaths", "spawns", "pois")}
    previous = legacy()
    for key, values in tables.items():
        assert all(values[item["id"]] == item for item in previous[key]), f"Changed v1 record in {key}"

    streets = indexed(city["streets"])
    lots = indexed(city["lots"])
    districts = indexed(city["districts"])
    assert len(districts) == 8 and len(lots) >= 50
    assert {"tower", "terrace", "garage", "works", "marina", "market", "deco"} == {l["form"] for l in lots.values()}
    assert {"avenue", "bridge", "local", "roundabout", "express", "ramp", "alley"} == {r["style"] for r in streets.values()}
    assert {"metroArrival", "grandCanal", "pelicanInlet", "seabreezeChannel"} <= network["mapLayers"].keys()
    for lot in lots.values():
        a = lot["entrance"]
        assert lot["minX"] < a["x"] < lot["maxX"]
        assert a["z"] == lot["minZ" if lot["north"] else "maxZ"]
        assert a["y"] + 6 * lot["floors"] + 12 < network["height"], lot["id"]
        for d in districts.values():
            x,z,x2,z2 = d["bounds"]
            if x <= a["x"] <= x2 and z <= a["z"] <= z2:
                break
        else:
            raise AssertionError(f"Parcel outside all district boundaries: {lot['id']}")
    for a, b in combinations(lots.values(), 2):
        assert (a["maxX"] < b["minX"] or b["maxX"] < a["minX"]
                or a["maxZ"] < b["minZ"] or b["maxZ"] < a["minZ"]), (a["id"], b["id"])

    nodes, road_records, lanes = tables["junctions"], tables["roads"], tables["lanes"]
    for street in streets.values():
        first, last = street["points"][0], street["points"][-1]
        road = road_records[street["id"]]
        assert nodes[road["fromNode"]]["position"] == first
        assert nodes[road["toNode"]]["position"] == last
        assert road["width"] == 2 * street["half"] + 1
        assert all(abs(a["y"] - b["y"]) <= .55 * math.dist(xy(a), xy(b))
                   for a, b in zip(street["points"], street["points"][1:])), street["id"]

    forward, inverse = defaultdict(set), defaultdict(set)
    for lane in lanes.values():
        road = road_records[lane["roadId"]]
        assert {lane["fromNode"], lane["toNode"]} == {road["fromNode"], road["toNode"]}
        if lane["roadId"] in streets:
            street = streets[lane["roadId"]]
            if street["oneWay"]:
                assert lane["fromNode"] == road["fromNode"]
            for point in lane["points"]:
                sections = list(zip(street["points"], street["points"][1:]))
                (d,t), source, target = min(((distance(xy(point),a,b),a,b) for a,b in sections),
                                             key=lambda match:match[0][0])
                assert d <= street["half"] + 1, lane["id"]
                assert abs(point["y"] - (source["y"] + (target["y"] - source["y"]) * t)) <= 5, lane["id"]
    for turn in tables["turns"].values():
        a, b = lanes[turn["fromLane"]], lanes[turn["toLane"]]
        assert turn["viaNode"] == a["toNode"] == b["fromNode"]
        assert turn["points"][0] == a["points"][-1] and turn["points"][-1] == b["points"][0]
        if city["laneRoles"].get(a["id"]) == "right_turn":
            assert turn["kind"] == "right"
        forward[a["id"]].add(b["id"])
        inverse[b["id"]].add(a["id"])
    for link in (forward, inverse):
        assert reachable(link,next(iter(lanes))) == set(lanes), "Disconnected directed vehicle routes"

    feet, walking = tables["pedestrianNodes"], defaultdict(set)
    for edge in tables["footpaths"].values():
        a, b = edge["fromNode"], edge["toNode"]
        assert feet[a]["position"] == edge["points"][0] and feet[b]["position"] == edge["points"][-1]
        walking[a].add(b)
        walking[b].add(a)
    assert reachable(walking,next(iter(feet))) == set(feet), "Disconnected pedestrian routes"
    for poi in tables["pois"].values():
        assert feet[poi["pedestrianNode"]]["position"] == poi["position"]
        if "parcelId" in poi:
            assert tables["parcels"][poi["parcelId"]]["entrance"] == poi["position"]
    for spawn in tables["spawns"].values():
        if spawn["kind"] == "pedestrian":
            assert feet[spawn["targetId"]]["position"] == spawn["position"]
        else:
            line = lanes[spawn["targetId"]]["points"]
            assert min(distance(xy(spawn["position"]),a,b)[0] for a,b in zip(line,line[1:])) < 2
    for stop in city["busStops"]:
        assert stop["streetId"] in streets and tables["pois"][stop["id"]]["kind"] == "bus_stop"
    assert tables["pois"]["crownline-plaza"]["position"] == network["arrival"]
    print(f"Metro: {len(lots)} new parcels, {len(road_records)} streets, {len(lanes)} directed lanes, "
          f"{len(tables['footpaths'])} pedestrian edges and {len(tables['pois'])} POIs.")

