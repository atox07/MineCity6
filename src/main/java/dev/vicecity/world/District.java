package dev.vicecity.world;

import dev.vicecity.building.CityBuildings;
import dev.vicecity.city.CityLayout;
import dev.vicecity.city.CityLayout.Kind;
import dev.vicecity.city.CityLayout.Point;
import java.util.function.Consumer;
import static dev.vicecity.content.CityBlocks.state;

final class District {
    private final CityLayout layout;
    private final CoastalTerrain terrain;
    private final Pieces pieces = new Pieces();
    private final int y;

    District(CityLayout layout) {
        this.layout = layout;
        terrain = new CoastalTerrain(layout);
        y = layout.groundY() + 1;
        buildPaths();
        for (var parcel : layout.parcels()) {
            pieces.add(parcel.minX() - 5, parcel.minZ() - 5, parcel.maxX() + 5, parcel.maxZ() + 5,
                    canvas -> CityBuildings.paint(parcel, y - 1, canvas));
        }
        var plaza = layout.mapLayers().get("arrivalPlaza");
        var pier = layout.mapLayers().get("pier");
        pieces.add(plaza.get(0), Math.min(plaza.get(1), pier.get(1)), pier.get(2),
                Math.max(plaza.get(3), pier.get(3)), terrain::waterfront);
        streetFixtures();
        greenery();
    }

    void ground(ChunkCanvas canvas, int x, int z) {
        terrain.column(canvas, x, z);
    }

    void details(ChunkCanvas canvas, int chunkX, int chunkZ) {
        pieces.paint(chunkX, chunkZ, canvas);
    }

    private void buildPaths() {
        var paved = state("pavers");
        var asphalt = state("asphalt");
        for (var path : layout.footpaths()) {
            if (!path.kind().equals("entrance")) continue;
            Point a = path.points().getFirst(), b = path.points().getLast();
            int z1 = Math.min(a.z(), b.z()), z2 = Math.max(a.z(), b.z());
            pieces.add(a.x() - 2, z1, a.x() + 2, z2,
                    canvas -> canvas.fill(a.x() - 2, y - 1, z1, a.x() + 2, y - 1, z2, paved));
        }
        for (var parcel : layout.parcels()) {
            if (parcel.kind() != Kind.PARKING && parcel.kind() != Kind.FUEL) continue;
            int x = parcel.kind() == Kind.FUEL ? parcel.minX() + 41 : parcel.entrance().x();
            int door = parcel.entrance().z();
            int roadEdge = parcel.north() ? door - 13 : door + 12;
            int z1 = Math.min(door, roadEdge), z2 = Math.max(door, roadEdge);
            pieces.add(x - 3, z1, x + 3, z2, canvas -> canvas.fill(x - 3, y - 1, z1, x + 3, y - 1, z2, asphalt));
        }
    }

    private void streetFixtures() {
        for (var junction : layout.junctions()) {
            int x = junction.position().x(), z = junction.position().z();
            signal(x + 7, z - 7, true);
            signal(x + 7, z + 7, false);
            addLamp(x - 8, z - 8, 6);
            fixture(x - 8, z + 8, "waste_bin");
        }
        var junctions = CityLayout.navigation().junctions();
        for (var road : layout.roads()) {
            Point a = junctions.get(road.fromNode()).position(), b = junctions.get(road.toNode()).position();
            boolean vertical = a.x() == b.x();
            int start = vertical ? a.z() : a.x(), end = vertical ? b.z() : b.x();
            for (int coordinate = start + 20; coordinate < end - 13; coordinate += 18) {
                int offset = (coordinate - start) % 36 == 20 ? 8 : -8;
                int x = vertical ? a.x() + offset : coordinate;
                int z = vertical ? coordinate : a.z() + offset;
                addLamp(x, z, 6);
                if (offset < 0 && coordinate % 4 == 0) fixture(x, z + 2, "planter");
            }
        }
        for (int z = 66; z < 452; z += 16) {
            addLamp(454, z, 5);
            if (z < 200 || z > 230) {
                palm(468, z, 7 + z % 3);
                fixture(462, z + 3, "bench");
            }
        }
        for (int x : new int[]{454, 466, 478, 495, 505}) {
            addLamp(x, 211, 5);
            fixture(x, 219, "bench");
        }
        for (int x : new int[]{454, 466, 478}) {
            fixture(x, 206, "planter");
            fixture(x, 225, "planter");
        }
    }

    private void greenery() {
        int maxZ = layout.mapBounds().get(3);
        for (int z = 45; z < maxZ - 29; z += 17) {
            int x = 30 + (z * 11 % 22);
            if (terrain.supportsPalm(x, z)) palm(x, z, 7 + z % 4);
            if (terrain.supportsPalm(480, z) && (z < 203 || z > 230)) palm(480, z, 6 + z % 4);
            if (z % 3 == 0) fixture(x + 3, z + 3, "planter");
        }
        for (int x = 80; x < layout.mapBounds().get(2) - 46; x += 25) {
            palm(x, 27 + x % 5, 7 + x % 4);
            palm(x + 6, maxZ - 29, 7 + x % 3);
        }
    }

    private void signal(int x, int z, boolean vertical) {
        pieces.add(x - 4, z - 4, x, z, canvas -> Streetscape.signal(canvas, x, y, z, vertical));
    }

    private void addLamp(int x, int z, int height) {
        single(x, z, canvas -> Streetscape.lamp(canvas, x, y, z, height));
    }

    private void fixture(int x, int z, String id) {
        var block = state(id);
        single(x, z, canvas -> canvas.set(x, y, z, block));
    }

    private void single(int x, int z, Consumer<ChunkCanvas> painter) {
        pieces.add(x, z, x, z, painter);
    }

    private void palm(int x, int z, int height) {
        pieces.add(x - 3, z - 4, x + 5, z + 4, canvas -> Streetscape.palm(canvas, x, y, z, height));
    }
}

