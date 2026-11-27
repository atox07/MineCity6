"""Author districts, road sections and route geometry for the 1024-block coast."""
from collections import defaultdict
from copy import deepcopy
import json
import math
from pathlib import Path
from make_layout import build as legacy

OUTPUT = Path(__file__).resolve().parents[1] / "src/main/resources/data/vicecity/city/metro_v2.json"

NORTH = [[(566, 75), (694, 83), (824, 78)], [(550, 251), (682, 256), (816, 249)],
         [(570, 417), (694, 426), (825, 412)]]
SOUTH = [[(80, 575), (194, 571), (316, 570), (462, 582), (600, 577), (737, 567), (845, 583)],
         [(76, 686), (196, 690), (321, 685), (461, 699), (600, 695), (740, 688), (845, 700)],
         [(87, 807), (205, 815), (338, 804), (464, 814), (616, 809), (751, 800), (845, 815)],
         [(91, 929), (224, 930), (343, 912), (480, 935), (625, 919), (749, 927), (842, 928)]]
ISLES = [[(895, 700), (966, 695)], [(898, 809), (978, 811)], [(899, 913), (968, 917)]]
ROUND = {(-1, 0): (298, 685), (0, -1): (321, 662), (1, 0): (344, 685), (0, 1): (321, 708)}
DISTRICTS = [
    ("ocean-beach", "Ocean Beach", [61, 36, 489, 476], "art_deco"),
    ("aster-waterfront", "Aster Waterfront", [449, 56, 510, 477], "boardwalk"),
    ("pelican-key", "Pelican Key", [536, 49, 846, 466], "marina"),
    ("mango-heights", "Mango Heights", [47, 553, 340, 956], "residential"),
    ("downtown", "Downtown", [290, 556, 594, 827], "skyline"),
    ("citrus-exchange", "Citrus Exchange", [589, 553, 854, 807], "commercial"),
    ("shipyard", "Shipyard", [303, 807, 858, 953], "industrial"),
    ("seabreeze-isles", "Seabreeze Isles", [877, 655, 997, 943], "island"),
]

NAMES = {
    "tower": ("Crownline", "Cirrus", "Glasshouse", "Blue Current", "Vista Meridian", "Sunspire"),
    "terrace": ("Terrace", "Veranda", "Court", "Palms", "Bungalows", "Gardens"),
    "market": ("Mercantile", "Supply", "Market Hall", "Exchange", "Galleria", "Arcades"),
    "works": ("Shipworks", "Foundry", "Marine Supply", "Freight House", "Cold Storage", "Fabrication"),
    "marina": ("Harbor Club", "Yacht House", "Sail Loft", "Harbor Inn", "Boat House", "Pier Cafe"),
    "garage": ("Deck Parking", "Parking Tower", "Valet Deck", "Public Garage", "Parkade", "Parking"),
    "deco": ("Pelican Hotel", "Sunset Rooms", "Flamingo Lodge", "Bayside Hotel", "Moonlight Inn", "Coral Hotel"),
}
PREFIX = ("Aster", "Laguna", "Coral", "Cypress", "Gulf", "Ibis", "Citrus", "Seaglass")

def p(x, z, y=65):
    return dict(x=round(x), y=round(y), z=round(z))

def xy(a):
    return a["x"], a["z"]

def jid(a):
    return f'j-{a["x"]}-{a["z"]}' + (f'-{a["y"]}' if a["y"] != 65 else '')

def wid(a):
    return f'w-{a["x"]}-{a["z"]}' + (f'-{a["y"]}' if a["y"] != 65 else '')

def direction(a, b):
    dx, dz = b["x"] - a["x"], b["z"] - a["z"]
    length = math.hypot(dx, dz)
    return dx / length, dz / length

def side(a, dx, dz, offset, length=0):
    return p(a["x"] + dx * length - dz * offset, a["z"] + dz * length + dx * offset, a["y"])

def shifted(points, offset, end_pad=0):
    vectors = [direction(a, b) for a, b in zip(points, points[1:])]
    out = [side(points[0], *vectors[0], offset, end_pad)]
    out[0]["y"] = round(points[0]["y"] + (points[1]["y"]-points[0]["y"])
                        * end_pad / math.dist(xy(points[0]),xy(points[1])))
    for i, point in enumerate(points[1:-1], 1):
        ax, az = vectors[i - 1]
        bx, bz = vectors[i]
        divisor = max(0.25, 1 + ax * bx + az * bz)
        out.append(side(point, (ax + bx) / divisor, (az + bz) / divisor, offset))
    out.append(side(points[-1], *vectors[-1], offset, -end_pad))
    out[-1]["y"] = round(points[-1]["y"] + (points[-2]["y"]-points[-1]["y"])
                         * end_pad / math.dist(xy(points[-1]),xy(points[-2])))
    return out

class Metro:
    def __init__(self):
        self.graph = deepcopy(legacy())
        self.graph.update(schemaVersion=2, dimension="vicecity:vice_city_v2",
                          mapBounds=[0, 0, 1023, 1023], height=256)
        self.graph["mapLayers"].update({key: bounds for key, _, bounds, _ in DISTRICTS})
        self.nodes = {n["id"]: n for n in self.graph["junctions"]}
        self.walk_nodes = {n["id"]: n for n in self.graph["pedestrianNodes"]}
        self.walk_corners = defaultdict(list)
        self.roads = []
        self.styles = {}
        self.lots = []
        self.stops = []

    def walk_node(self, point):
        name = wid(point)
        self.walk_nodes.setdefault(name, dict(id=name, position=point))
        return name

    def walk(self, points, kind):
        a, b = self.walk_node(points[0]), self.walk_node(points[-1])
        if a == b:
            return a
        self.graph["footpaths"].append(dict(id=f"{a}--{b}", fromNode=a, toNode=b, kind=kind, points=points))
        return b

    def road(self, key, label, points, style="local", sidewalk=True, one_way=False):
        lanes_per_direction = {"avenue": 2, "bridge": 2, "express": 2}.get(style, 1)
        half = {"local": 5, "alley": 3, "avenue": 10, "bridge": 10, "express": 10,
                "ramp": 5, "roundabout": 4}[style]
        if key == "gulf-h-2-3":
            half = 13
            lanes_per_direction = 3
        start, end = jid(points[0]), jid(points[-1])
        for node_id, point in [(start, points[0]), (end, points[-1])]:
            self.nodes.setdefault(node_id, dict(id=node_id, position=point))
        self.graph["roads"].append(dict(id=key, name=label, fromNode=start, toNode=end,
                                        width=half * 2 + 1, speedKph=80 if style == "express" else 35))
        section = dict(id=key, style=style, half=half, sidewalk=sidewalk, points=points,
                       startJunction=start, endJunction=end, oneWay=one_way)
        self.roads.append(section)
        for sign in ([1] if one_way else [1, -1]):
            ordered = points if sign == 1 else points[::-1]
            for i in range(lanes_per_direction):
                offset = 0 if one_way else (11 if i == 2 else (2 if style == "alley" else 3) + i * 5)
                pad = 5 if style == "roundabout" else 10 if half >= 10 else 6
                line = shifted(ordered, offset, pad)
                a, b = (start, end) if sign == 1 else (end, start)
                lane_key = f"{key}-{'f' if sign > 0 else 'r'}-{i+1}"
                dx, dz = direction(ordered[0], ordered[1])
                self.graph["lanes"].append(dict(id=lane_key, roadId=key, fromNode=a, toNode=b,
                                               heading=dict(x=round(dx), z=round(dz)), width=4 if half > 3 and i != 2 else 3,
                                               points=line))
                self.styles[lane_key] = ("right_turn" if i == 2 else "outer" if i == 1 else "through")
                mid = len(line) // 2
                anchor = p((line[mid - 1]["x"] + line[mid]["x"]) / 2,
                           (line[mid - 1]["z"] + line[mid]["z"]) / 2,
                           (line[mid - 1]["y"] + line[mid]["y"]) / 2)
                self.graph["spawns"].append(dict(id=f"vehicle-{lane_key}", kind="vehicle",
                                                 targetId=lane_key, position=anchor))
        if sidewalk:
            for sign in (-1, 1):
                walk = shifted(points, (half + 2) * sign, 5)
                for endpoint in (walk[0], walk[-1]):
                    self.walk_node(endpoint)
                self.walk_corners[start].append(walk[0])
                self.walk_corners[end].append(walk[-1])
                self.walk(walk, "bridge_walk" if style == "bridge" else "sidewalk")

    def connect_walks(self):
        old = {node["id"]: node["position"] for node in legacy()["junctions"]}
        for key, starts in self.walk_corners.items():
            center = self.nodes[key]["position"]
            starts = sorted(set(wid(a) for a in starts), key=lambda i: math.atan2(
                self.walk_nodes[i]["position"]["z"] - center["z"], self.walk_nodes[i]["position"]["x"] - center["x"]))
            ring = [self.walk_nodes[i]["position"] for i in starts]
            if key in old:
                ring.append(p(center["x"] + 10, center["z"] + 10, center["y"]))
            if len(ring) < 2:
                continue
            pairs = list(zip(ring, ring[1:]))
            if len(ring) > 2:
                pairs.append((ring[-1], ring[0]))
            for a, b in pairs:
                self.walk([a, b], "crossing" if math.dist(xy(a), xy(b)) > 7 else "corner")
            self.graph["spawns"].append(dict(id=f"pedestrian-metro-{key}", kind="pedestrian",
                                              targetId=wid(ring[0]), position=ring[0]))

    def connect_lanes(self):
        outgoing = defaultdict(list)
        for lane in self.graph["lanes"]:
            outgoing[lane["fromNode"]].append(lane)
        for lane in self.graph["lanes"]:
            others = outgoing[lane["toNode"]]
            h = direction(lane["points"][-2], lane["points"][-1])
            outside_option = any(lane["roadId"] != candidate["roadId"] and
                (h[0] * out[1] - h[1] * out[0] >= -.36)
                for candidate in others for out in [direction(*candidate["points"][:2])])
            for other in others:
                if not (lane["id"] in self.styles or other["id"] in self.styles):
                    continue
                if lane["roadId"] == other["roadId"] and len({a["roadId"] for a in others}) > 1:
                    continue
                a, b = lane["points"], other["points"]
                hx, hz = direction(a[-2], a[-1])
                ox, oz = direction(b[0], b[1])
                cross, dot = hx * oz - hz * ox, hx * ox + hz * oz
                kind = "u_turn" if dot < -.75 else "straight" if abs(cross) < .36 else "right" if cross > 0 else "left"
                # The outside avenue lane carries right-turn routing at interchanges. Keep it
                # available straight through on the local grid for continuous lane connectivity.
                if kind == "left" and self.styles.get(lane["id"]) == "outer" and outside_option:
                    continue
                if self.styles.get(lane["id"]) == "right_turn" and kind != "right":
                    continue
                center = self.nodes[lane["toNode"]]["position"]
                self.graph["turns"].append(dict(id=f"{lane['id']}--{other['id']}", viaNode=lane["toNode"],
                                                fromLane=lane["id"], toLane=other["id"], kind=kind,
                                                points=[a[-1], center, b[0]]))

    def poi(self, key, label, kind, point, route, parcel=None):
        self.walk(route, "entrance")
        item = dict(id=key, name=label, kind=kind, position=point, pedestrianNode=self.walk_node(point))
        if parcel is not None:
            item["parcelId"] = parcel
        self.graph["pois"].append(item)

    def finish(self):
        self.connect_walks()
        self.connect_lanes()
        self.graph["junctions"] = list(self.nodes.values())
        self.graph["pedestrianNodes"] = list(self.walk_nodes.values())
        return dict(network=self.graph, streets=self.roads, lots=self.lots, busStops=self.stops,
                    districts=[dict(id=k, name=n, bounds=b, character=c) for k,n,b,c in DISTRICTS],
                    laneRoles=self.styles)


def link_grid(metro, grid, prefix):
    for row, points in enumerate(grid):
        for col, (a, b) in enumerate(zip(points, points[1:])):
            style = "avenue" if prefix == "gulf" and row in (0, 2) else "local"
            start = ROUND[(1, 0)] if prefix == "gulf" and a == SOUTH[1][2] else a
            end = ROUND[(-1, 0)] if prefix == "gulf" and b == SOUTH[1][2] else b
            ax, az = start
            bx, bz = end
            mid = ((ax + bx) // 2, (az + bz) // 2 + (7 if (row + col) % 3 == 0 else -3))
            metro.road(f"{prefix}-h-{row}-{col}", f"{prefix.title()} {['Coast','Palmetto','Canal','Dover'][row]}",
                       [p(*start), p(*mid), p(*end)], style)
    for row, (top, bottom) in enumerate(zip(grid, grid[1:])):
        for col, (a, b) in enumerate(zip(top, bottom)):
            style = "avenue" if prefix == "gulf" and col in (3, 5) else "local"
            start = ROUND[(0, 1)] if prefix == "gulf" and a == SOUTH[1][2] else a
            end = ROUND[(0, -1)] if prefix == "gulf" and b == SOUTH[1][2] else b
            ax, az = start
            bx, bz = end
            mid = ((ax + bx) // 2 + (-6 if (row + col) % 3 == 0 else 3), (az + bz) // 2)
            points = [p(*start), p(*mid), p(*end)]
            if prefix == "isles" and row == 1:
                style = "bridge"
                points = [p(*start), p(ax, 830, 72), p(bx, 866, 72), p(*end)]
            metro.road(f"{prefix}-v-{row}-{col}", f"{prefix.title()} {['Mango','Coral','Cypress','Crown','Grove','Harbor','Ocean'][col]}",
                       points, style)

def special_streets(m):
    for x, end in ((194, SOUTH[0][1]), (316, SOUTH[0][2])):
        m.road(f"canal-crossing-{x}", "Grand Canal Bridge",
               [p(x,464), p(x,475), p(x,505,72), p(x,542,72), p(*end)], "bridge")
    m.road("ocean-causeway", "Pelican Causeway",
           [p(438,256),p(458,256),p(489,255,72),p(525,253,72),p(*NORTH[1][0])], "bridge")
    for row in range(3):
        start, end = SOUTH[row+1][-1], ISLES[row][0]
        m.road(f"island-bridge-{row}", "Seabreeze Bridge", [p(*start),p(862,start[1],69),
               p(881,end[1],69),p(*end)], "bridge")
    circle = [(298,685), (321,662), (344,685), (321,708)]
    for i, (a,b) in enumerate(zip(circle, circle[1:]+circle[:1])):
        vx = (a[0] + b[0]) // 2 - 321
        vz = (a[1] + b[1]) // 2 - 685
        mid = (321 + (16 if vx > 0 else -16), 685 + (16 if vz > 0 else -16))
        m.road(f"cypress-circle-{i}", "Cypress Circle", [p(*a),p(*mid),p(*b)], "roundabout", True, True)
    junction = p(565,752,81)
    m.road("coastal-express-n", "Coastal Expressway",
           [p(*SOUTH[0][3]),p(506,602,73),p(554,650,81),junction], "express", False)
    m.road("coastal-express-s", "Coastal Expressway",
           [junction,p(563,830,81),p(589,877,73),p(*SOUTH[3][4])], "express", False)
    m.road("coastal-downtown-ramp", "Downtown Interchange",
           [junction,p(533,764,80),p(492,772,73),p(*SOUTH[2][3])], "ramp", False)
    m.road("harbor-mews", "Harbor Mews", [p(*NORTH[0][1]),p(742,142),p(778,183),p(*NORTH[1][2])], "alley")
    m.road("saffron-diagonal", "Saffron Drive",
           [p(*SOUTH[1][0]),p(116,732),p(146,753),p(*SOUTH[2][1])], "local")

def distance(point, a, b):
    dx,dz = b["x"]-a["x"],b["z"]-a["z"]
    t = max(0, min(1, ((point[0]-a["x"])*dx+(point[1]-a["z"])*dz)/(dx*dx+dz*dz)))
    return math.hypot(point[0]-a["x"]-dx*t, point[1]-a["z"]-dz*t), t

def frontage(m, x, z):
    best = None
    for road in m.roads:
        if not road["sidewalk"] or road["style"] in ("bridge", "roundabout"):
            continue
        for sign in (-1, 1):
            walkway = shifted(road["points"], (road["half"] + 2) * sign, 5)
            for index, (a, b) in enumerate(zip(walkway, walkway[1:])):
                d, t = distance((x,z),a,b)
                if best is None or d < best[0]:
                    best = (d, walkway, index, t)
    _, line, index, t = best
    a,b = line[index:index+2]
    access = p(a["x"]+(b["x"]-a["x"])*t, a["z"]+(b["z"]-a["z"])*t)
    return line[0], access, line[:index+1] + [access]

def lots(m, grid, prefix):
    for r in range(len(grid)-1):
        for c in range(len(grid[r])-1):
            left=max(grid[r][c][0], grid[r+1][c][0])+19
            right=min(grid[r][c+1][0],grid[r+1][c+1][0])-19
            top=max(grid[r][c][1],grid[r][c+1][1])+23
            bottom=min(grid[r+1][c][1],grid[r+1][c+1][1])-22
            center=(left+right)//2
            if bottom-top < 44 or right-left < 30:
                continue
            for j in range(3):
                north=j!=2
                w=(right-left-7)//2 if north else min(60,right-left)
                x=left if j==0 else right-w if j==1 else center-w//2
                z=top if north else bottom
                depth=min(24+(r*3+c*5+j*7)%11,(bottom-top)//2-3)
                form = ("marina" if (r+c+j)%3 != 0 else "deco") if prefix == "key" else "terrace"
                if prefix=="gulf":
                    form = ("terrace" if c < 2 else "works" if r == 2 else
                            ("tower","garage","tower")[j] if c < 4 else ("market","market","garage")[j])
                if prefix=="isles":
                    form = "terrace" if j != 2 else "marina"
                # Keep diagonal frontages free and give elevated viaducts a clear easement.
                footprint=(x,z if north else z-depth,x+w,z+depth if north else z)
                if any(too_close(section,footprint) for section in m.roads):
                    continue
                key=f"{prefix}-{r}-{c}-{j}"
                y=65
                door=p(x+w//2,z,y)
                start, access, approach = frontage(m,door["x"],door["z"])
                if math.dist(xy(access),xy(door)) > 80:
                    continue
                floors = (9+(c+r*3+j*2)%10 if form=="tower" else 4+(c+r)%2 if form=="garage"
                          else 3+(c+j)%3 if form=="deco" else 1+(c+j)%3 if form in ("terrace","marina") else 2)
                if w < 24 and form == "tower":
                    floors = 8+(r+c)%4
                palette=("coral","mint","ivory","lavender")[(r+2*c+j)%4]
                label=f"{PREFIX[(r*3+c*2+j)%len(PREFIX)]} {NAMES[form][(r+c+j)%6]}"
                kind={"tower":"OFFICE","terrace":"APARTMENT","market":"MARKET","works":"OFFICE",
                      "marina":"SHOP","garage":"PARKING","deco":"HOTEL"}[form]
                m.lots.append(dict(id=key, name=label, form=form, palette=palette, floors=floors,
                    minX=footprint[0], minZ=footprint[1], maxX=footprint[2], maxZ=footprint[3],
                    north=north, entrance=door, frontage=access))
                m.graph["parcels"].append(dict(id=key,name=label,kind=kind,palette=palette,floors=floors,
                    minX=footprint[0],minZ=footprint[1],maxX=footprint[2],maxZ=footprint[3],north=north,entrance=door))
                m.poi(key,label,kind.lower(),door,approach + [door],key)

def too_close(section, box):
    x,z,x2,z2=box
    for a,b in zip(section["points"],section["points"][1:]):
        steps=max(abs(a["x"]-b["x"]),abs(a["z"]-b["z"]))//3+1
        for step in range(steps+1):
            t=step/steps
            sx=a["x"]+(b["x"]-a["x"])*t
            sz=a["z"]+(b["z"]-a["z"])*t
            dx=max(x-5-sx,0,sx-x2-5)
            dz=max(z-5-sz,0,sz-z2-5)
            if math.hypot(dx,dz)<section["half"]+2:
                return True
    return False

def bus_stops(m):
    for i,key in enumerate(["gulf-h-0-1","gulf-h-2-3","gulf-h-2-5","key-h-1-1","gulf-v-1-0"]):
        road=next(section for section in m.roads if section["id"]==key)
        line=shifted(road["points"],road["half"]+2,5)
        stop=line[1]
        m.stops.append(dict(id=f"bus-stop-{i+1}", position=stop, streetId=key))
        m.poi(f"bus-stop-{i+1}",f"{key.split('-')[0].title()} Bus Stop {i+1}","bus_stop",stop,line[:2])

def waterfront(m):
    pier_heads = []
    for index, z in enumerate(range(306, 400, 31), 1):
        _, access, approach = frontage(m, 834, z)
        head = p(834, z)
        end = p(894 + z % 3 * 6, z)
        m.walk(approach, "sidewalk")
        m.walk([access, head], "waterfront_walk")
        m.walk([head, end], "waterfront_walk")
        pier_heads.append(head)
        m.graph["pois"].append(dict(id=f"pelican-pier-{index}", name=f"Pelican Marina Slip {index}",
                                    kind="marina", position=end, pedestrianNode=wid(end)))
    for a,b in zip(pier_heads,pier_heads[1:]):
        m.walk([a, p(832,(a["z"]+b["z"])//2,66), b], "waterfront_walk")
    m.graph["mapLayers"].update({"grandCanal":[22,501,861,544], "pelicanInlet":[835,298,909,354],
                                 "seabreezeChannel":[879,836,1007,857]})
    arrival = p(375, 553)
    _, access, approach = frontage(m, 375, 559)
    m.walk(approach, "sidewalk")
    m.walk([access, arrival], "waterfront_walk")
    m.graph["arrival"] = arrival
    m.graph["mapLayers"]["metroArrival"] = [357, 543, 393, 564]
    m.graph["pois"].append(dict(id="crownline-plaza", name="Crownline Plaza", kind="landmark",
                                position=arrival, pedestrianNode=wid(arrival)))

def build():
    metro=Metro()
    for grid,prefix in [(NORTH,"key"),(SOUTH,"gulf"),(ISLES,"isles")]:
        link_grid(metro,grid,prefix)
    special_streets(metro)
    for grid,prefix in [(NORTH,"key"),(SOUTH,"gulf"),(ISLES,"isles")]:
        lots(metro,grid,prefix)
    bus_stops(metro)
    waterfront(metro)
    return metro.finish()

if __name__ == "__main__":
    OUTPUT.write_text(json.dumps(build(),separators=(",",":"))+"\n",encoding="utf-8")

