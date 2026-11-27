package dev.vicecity.world;

import dev.vicecity.building.MetroBuildings;
import dev.vicecity.city.CityLayout.Point;
import dev.vicecity.city.CityLayout;
import dev.vicecity.city.MetroLayout;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static dev.vicecity.content.CityBlocks.state;

final class MetroWorld {
    private final District original;
    private final MetroTerrain terrain;
    private final Pieces pieces = new Pieces();
    private final BlockState air = Blocks.AIR.defaultBlockState();

    MetroWorld(MetroLayout city, District original) {
        this.original = original;
        terrain = new MetroTerrain(original);
        new MetroRoads(city, terrain, pieces);
        addWalkways(city);
        for (var lot : CityLayout.demo().parcels()) {
            if (lot.kind() != CityLayout.Kind.HOTEL) continue;
            pieces.add(lot.minX() - 5, lot.minZ() - 5, lot.maxX() + 5, lot.maxZ() + 5,
                    canvas -> MetroBuildings.refitOceanBeach(lot, canvas));
        }
        for (var lot : city.lots()) {
            pieces.add(lot.minX() - 5, lot.minZ() - 5, lot.maxX() + 5, lot.maxZ() + 5,
                    canvas -> MetroBuildings.paint(lot, canvas));
        }
        for (var stop : city.busStops()) {
            var road = city.streets().stream().filter(s -> s.id().equals(stop.streetId())).findFirst().orElseThrow();
            var route = new StreetGeometry(road.points());
            var hit = route.nearest(stop.position().x(), stop.position().z());
            var site = route.at(hit.along(), road.half() + 4);
            pieces.add(site.x() - 3, site.z() - 4, site.x() + 4, site.z() + 4,
                    canvas -> shelter(canvas, site, hit.eastWest()));
        }
        var plaza = city.network().mapLayers().get("metroArrival");
        pieces.add(plaza.get(0), plaza.get(1), plaza.get(2), plaza.get(3),
                canvas -> arrivalPlaza(canvas, plaza));
        shore();
    }

    void ground(ChunkCanvas canvas, int x, int z) {
        terrain.column(canvas, x, z);
    }

    void details(ChunkCanvas canvas, int x, int z) {
        original.details(canvas, x, z);
        pieces.paint(x, z, canvas);
    }

    private void addWalkways(MetroLayout metro) {
        for (var path : metro.network().footpaths()) {
            var b = path.points().getLast();
            if (path.kind().equals("waterfront_walk")) {
                stroke(new StreetGeometry(path.points()), state("boardwalk"), 2.1);
            } else if (path.kind().equals("entrance") && path.points().size() >= 3
                    && (b.x() > 515 || b.z() > 545)) {
                var start = path.points().get(path.points().size() - 2);
                if (!start.equals(b)) stroke(new StreetGeometry(java.util.List.of(start, b)), state("pavers"), 1.7);
            }
        }
    }

    private void arrivalPlaza(ChunkCanvas canvas, java.util.List<Integer> bounds) {
        int left = bounds.get(0), front = bounds.get(1), right = bounds.get(2), back = bounds.get(3);
        for (int x = Math.max(left, canvas.minX()); x <= Math.min(right, canvas.maxX()); x++) {
            for (int z = Math.max(front, canvas.minZ()); z <= Math.min(back, canvas.maxZ()); z++) {
                int ground = terrain.height(x, z);
                canvas.fill(x, Math.min(ground, 61), z, x, 63, z, state("road_concrete"));
                canvas.set(x, 64, z, (z - front) % 5 == 0 ? state("deco_trim") : state("pavers"));
                canvas.fill(x, 65, z, x, Math.max(67, ground + 1), z, air);
            }
        }
        canvas.fill(left, 65, front, right, 65, front, state("guardrail"));
        for (int x : new int[]{left + 5, right - 5}) {
            Streetscape.lamp(canvas, x, 65, front + 3, 5);
            canvas.set(x, 65, front + 7, state("promenade_bench"));
            canvas.set(x, 65, back - 4, state("planter_tropical"));
        }
    }

    private void stroke(StreetGeometry path, BlockState material, double half) {
        int radius = (int) Math.ceil(half);
        pieces.add(path.minX() - radius, path.minZ() - radius, path.maxX() + radius, path.maxZ() + radius, canvas -> {
            for (int x = Math.max(canvas.minX(), path.minX() - radius);
                 x <= Math.min(canvas.maxX(), path.maxX() + radius); x++) {
                for (int z = Math.max(canvas.minZ(), path.minZ() - radius);
                     z <= Math.min(canvas.maxZ(), path.maxZ() + radius); z++) {
                    var near = path.nearest(x, z);
                    if (near.distance() > half) continue;
                    int deck = near.driveY() - 1;
                    int ground = terrain.height(x, z);
                    if (ground >= deck - 3) {
                        canvas.fill(x, Math.min(ground, deck) - 1, z, x, deck, z, state("road_concrete"));
                    }
                    canvas.set(x, deck, z, material);
                    if (ground > deck) canvas.fill(x, deck + 1, z, x, ground + 1, z, air);
                }
            }
        });
    }

    private void shelter(ChunkCanvas canvas, Point p, boolean xAxis) {
        int x = p.x(), z = p.z(), y = p.y();
        var platform = state("curb");
        var roof = state("panel_indigo");
        var shelter = state("bus_shelter");
        int dx = xAxis ? 1 : 0, dz = xAxis ? 0 : 1;
        canvas.fill(x - 2, y - 1, z - 2, x + 2, y - 1, z + 2, platform);
        canvas.fill(x - dx, y + 2, z - dz, x + dx, y + 2, z + dz, roof);
        for (int i = -1; i <= 1; i++) {
            canvas.set(x + dx * i, y + 1, z + dz * i, shelter);
        }
        canvas.set(x - dx, y, z - dz, state("lamp_post"));
        canvas.set(x + dx, y, z + dz, state("lamp_post"));
        canvas.set(x + dx * 2, y, z + dz * 2, state("road_sign"));
        if (xAxis) canvas.set(x, y, z + 1, state("promenade_bench"));
        else canvas.set(x + 1, y, z, state("promenade_bench"));
    }

    private void shore() {
        for (int z = 306; z <= 399; z += 31) {
            int end = 896 + z % 3 * 6;
            int pier = z;
            pieces.add(834, z - 3, end + 1, z + 3, canvas -> {
                var wood = state("boardwalk");
                for (int x = 836; x <= end; x += 8) {
                    for (int offset : new int[]{-2, 2}) {
                        canvas.fill(x, terrain.height(x, pier + offset), pier + offset,
                                x, 63, pier + offset, Blocks.SPRUCE_LOG.defaultBlockState());
                    }
                }
                canvas.fill(834, 64, pier - 2, end, 64, pier + 2, wood);
                for (int dz : new int[]{-2, 2}) {
                    canvas.fill(844, 65, pier + dz, end, 65, pier + dz, state("guardrail"));
                }
                for (int x : new int[]{845, end - 3}) {
                    Streetscape.lamp(canvas, x, 65, pier + 2, 4);
                }
            });
        }
        for (int index = 62; index <= 449; index += 13) {
            int z = index;
            int x = 846 + Math.floorMod(z * 5, 12);
            int y = terrain.height(x, z) + 1;
            if (MetroTerrain.edge(x, z) < 6 || z >= 290 && z <= 404) continue;
            int offset = Math.floorMod(z, 5);
            pieces.add(x - 4, z - 4, x + 5, z + 4, canvas -> {
                if (offset == 0) Streetscape.palm(canvas, x, y, z, 6);
                else if (offset <= 2) {
                    canvas.fill(x - 1, y, z, x - 1, y + 1, z, state("lamp_post"));
                    canvas.set(x - 1, y + 2, z, state("parasol"));
                    canvas.set(x, y, z, state("lounger"));
                } else canvas.set(x, y, z, state("dune_grass"));
            });
        }
        for (int index = 48; index < 844; index += 19) {
            int x = index;
            int z = 957 + Math.floorMod(x * 7, 10);
            int y = terrain.height(x, z) + 1;
            pieces.add(x - 4, z - 4, x + 6, z + 4, canvas -> {
                if (x % 3 != 1) Streetscape.palm(canvas, x, y, z, 6 + x % 3);
                else canvas.set(x, y, z, state("planter_tropical"));
                if (x % 5 == 0) canvas.set(x + 2, terrain.height(x + 2, z) + 1, z, state("promenade_bench"));
            });
        }
        pieces.add(320, 683, 322, 687, canvas -> canvas.set(321, 67, 685, state("road_sign")));
    }
}

