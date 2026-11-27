package dev.vicecity.world;

import dev.vicecity.city.MetroLayout;
import dev.vicecity.city.MetroLayout.Street;
import dev.vicecity.world.StreetGeometry.Hit;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static dev.vicecity.content.CityBlocks.state;

final class MetroRoads {
    private final MetroTerrain terrain;
    private final Pieces pieces;
    private final List<Road> roads;
    private final BlockState asphalt = state("asphalt"), concrete = state("road_concrete");
    private final BlockState gold = state("paint_gold"), white = state("paint_white"), sidewalk = state("sidewalk");
    private final BlockState curb = state("curb"), air = Blocks.AIR.defaultBlockState();

    MetroRoads(MetroLayout map, MetroTerrain terrain, Pieces pieces) {
        this.terrain = terrain;
        this.pieces = pieces;
        roads = map.streets().stream().map(section -> new Road(section, new StreetGeometry(section.points()))).toList();
        for (Road road : roads) {
            StreetGeometry path = road.path;
            int span = road.street.half() + 4;
            pieces.add(path.minX() - span, path.minZ() - span, path.maxX() + span, path.maxZ() + span,
                    canvas -> paint(road, canvas));
        }
        for (Road road : roads) installFurniture(road);
        for (var node : map.network().junctions()) {
            var p = node.position();
            if (p.x() < 460 && p.z() < 511 || p.y() != 65) continue;
            int count = (int) roads.stream().filter(road -> road.street.style().equals("avenue")
                    && (road.street.startJunction().equals(node.id()) || road.street.endJunction().equals(node.id()))).count();
            if (count < 2) continue;
            int x = p.x() + 13, z = p.z() - 13;
            pieces.add(x - 4, z, x, z, canvas -> Streetscape.signal(canvas, x, p.y(), z, true));
        }
        pieces.add(305, 670, 337, 700, this::island);
    }

    private void paint(Road road, ChunkCanvas canvas) {
        var path = road.path;
        int margin = road.street.half() + (road.street.sidewalk() ? 4 : 1);
        int x0 = Math.max(canvas.minX(), path.minX() - margin), x1 = Math.min(canvas.maxX(), path.maxX() + margin);
        int z0 = Math.max(canvas.minZ(), path.minZ() - margin), z1 = Math.min(canvas.maxZ(), path.maxZ() + margin);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                Hit hit = path.nearest(x, z);
                if (hit.distance() > margin) continue;
                if (hit.distance() > road.street.half() && joinsAnotherLane(road, hit, x, z)) continue;
                int deck = hit.driveY() - 1;
                int ground = terrain.height(x, z);
                if (deck > ground + 3 && road.raised()) {
                    canvas.fill(x, deck - 1, z, x, deck, z, concrete);
                } else {
                    canvas.fill(x, Math.min(ground, deck) - 1, z, x, deck, z, concrete);
                    int cap = road.raised() && terrain.originalGround(x, z) ? ground + 11 : ground + 1;
                    canvas.fill(x, deck + 1, z, x, Math.max(deck + 2, cap), z, air);
                }
                canvas.set(x, deck, z, material(road, hit));
                if (road.raised() && deck > ground + 2 && hit.distance() > margin - 1.4
                        && hit.along() > 10 && hit.along() < path.length() - 10) {
                    canvas.set(x, deck + 1, z, state(hit.eastWest() ? "guardrail" : "guardrail_cross"));
                }
            }
        }
    }

    private boolean joinsAnotherLane(Road own, Hit hit, int x, int z) {
        if (Math.min(hit.along(), own.path.length() - hit.along()) > own.street.half() + 11) return false;
        String junction = hit.along() < own.path.length() / 2 ? own.street.startJunction() : own.street.endJunction();
        for (Road road : roads) {
            if (road == own || !(road.street.startJunction().equals(junction) || road.street.endJunction().equals(junction))) {
                continue;
            }
            Hit overlap = road.path.nearest(x, z);
            if (overlap.driveY() == hit.driveY() && overlap.distance() <= road.street.half()) return true;
        }
        return false;
    }

    private BlockState material(Road road, Hit hit) {
        double lateral = Math.abs(hit.lateral());
        int half = road.street.half();
        if (hit.distance() > half && road.street.sidewalk()) return hit.distance() <= half + 1 ? curb : sidewalk;
        double end = Math.min(hit.along(), road.path.length() - hit.along());
        if (road.street.sidewalk() && !road.street.oneWay() && end >= half + 2 && end < half + 4
                && Math.floorMod((int) Math.floor(hit.lateral()), 3) == 0) return white;
        if (end < half + 5 || road.street.oneWay()) return asphalt;
        if (half == 13) {
            double approach = hit.lateral() > 0 ? road.path.length() - hit.along() : hit.along();
            if (approach >= 19 && approach <= 24 && (Math.abs(lateral - 11) < .42
                    || approach <= 21 && lateral >= 11 && lateral < 13)) return white;
        }
        if (lateral <= .53 && half >= 5) return gold;
        boolean dash = (int) hit.along() % 9 < 4;
        boolean laneLine = Math.abs(lateral - 5.5) <= .57 || half >= 13 && Math.abs(lateral - 9.5) <= .58;
        if (half >= 10 && laneLine && dash
                || road.raised() && lateral >= half - .9 && hit.distance() <= half) return white;
        return asphalt;
    }

    private void installFurniture(Road road) {
        StreetGeometry path = road.path;
        int seed = Math.floorMod(road.street.id().hashCode(), 19);
        for (int distance = 27 + seed; distance < path.length() - 20; distance += 30 + seed % 9) {
            int side = distance % 2 == 0 ? 1 : -1;
            var anchor = path.at(distance, side * (road.street.half() + (road.street.sidewalk() ? 3 : 0)));
            Hit hit = path.nearest(anchor.x(), anchor.z());
            if (road.street.sidewalk() || road.street.style().equals("express")) {
                pieces.add(anchor.x(), anchor.z(), anchor.x(), anchor.z(), canvas ->
                        Streetscape.lamp(canvas, anchor.x(), hit.driveY(), anchor.z(), road.raised() ? 6 : 5));
            }
            if (road.street.sidewalk() && !road.raised()) {
                var detail = path.at(distance + 5, side * (road.street.half() + 3.5));
                String fixture = switch (Math.floorMod(seed + distance, 6)) {
                    case 0 -> "hydrant";
                    case 1 -> "parking_meter";
                    case 2 -> "promenade_bench";
                    case 3 -> "road_sign";
                    default -> "planter_tropical";
                };
                pieces.add(detail.x(), detail.z(), detail.x(), detail.z(), canvas ->
                        canvas.set(detail.x(), detail.y(), detail.z(), state(fixture)));
            }
        }
        if (!road.raised()) return;
        for (int distance = 19; distance < path.length() - 13; distance += 18) {
            var point = path.at(distance, 0);
            if (point.y() <= terrain.height(point.x(), point.z()) + 4 || spansSurfaceRoad(road, point)) continue;
            pieces.add(point.x() - 2, point.z() - 2, point.x() + 2, point.z() + 2, canvas -> {
                int foot = terrain.height(point.x(), point.z());
                canvas.fill(point.x() - 1, foot, point.z() - 1, point.x() + 1, point.y() - 3,
                        point.z() + 1, concrete);
                canvas.fill(point.x() - 2, point.y() - 3, point.z() - 1, point.x() + 2,
                        point.y() - 2, point.z() + 1, concrete);
            });
        }
    }

    private boolean spansSurfaceRoad(Road own, dev.vicecity.city.CityLayout.Point point) {
        for (Road road : roads) {
            if (road == own) continue;
            Hit hit = road.path.nearest(point.x(), point.z());
            if (hit.distance() <= road.street.half() + 7 && hit.driveY() < point.y() - 4) return true;
        }
        return false;
    }

    private void island(ChunkCanvas canvas) {
        for (int x = Math.max(305, canvas.minX()); x <= Math.min(337, canvas.maxX()); x++) {
            for (int z = Math.max(670, canvas.minZ()); z <= Math.min(700, canvas.maxZ()); z++) {
                double d = Math.hypot(x - 321, z - 685);
                if (d > 12) continue;
                canvas.set(x, 64, z, curb);
                if (d < 10) canvas.set(x, 65, z, Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        canvas.fill(319, 65, 683, 323, 65, 687, state("deco_trim"));
        canvas.fill(320, 66, 684, 322, 66, 686, Blocks.WATER.defaultBlockState());
        canvas.set(321, 66, 685, state("street_lamp"));
    }

    private record Road(Street street, StreetGeometry path) {
        boolean raised() {
            return street.style().equals("bridge") || street.style().equals("express") || street.style().equals("ramp");
        }
    }
}

